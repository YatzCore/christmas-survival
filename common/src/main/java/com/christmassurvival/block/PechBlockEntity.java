package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModRecipeTypes;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ColdClimate;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.thermal.BanyaRoom;
import com.christmassurvival.thermal.ChimneyTrace;
import com.christmassurvival.thermal.PechRooms;
import com.christmassurvival.thermal.PechRules;
import com.christmassurvival.thermal.RoomScan;
import com.christmassurvival.wearable.WetClothes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The stove's fire, its stored warmth, the dishes in its mouth, the things drying in its niches, its draught and the
 * house it heats. Lives on the mouth-left part.
 *
 * <ul>
 *   <li>Slots 0..3: the oven. Food cooks like in a smoker (every smoking recipe works), and the pech recipes bake
 *   nowhere else. A stove that smokes into the room cooks at half speed.</li>
 *   <li>Slot 4: firewood waiting to go on the fire (it is fed in as the fire burns low).</li>
 *   <li>Slots 5..6: the niches (pechurki). Wet valenki and mittens dry there, apples and berries turn into dried
 *   fruit, as long as the stove is warm.</li>
 * </ul>
 * The masonry soaks up heat while the fire burns and stays warm long after; a closed room round it warms up and is a
 * warm zone (see {@link PechRules}).
 */
public class PechBlockEntity extends BlockEntity {
    private static final int MAX_FUEL = 28800; // 24 minutes max stoke
    public static final int OVEN = 4, FUEL = 4, NICHE = 5, NICHES = 2, SLOTS = 7;
    /** Ticks to dry wet felt, fruit, and winter fish. */
    private static final int DRY_CLOTHES = 600, DRY_FRUIT = 800;
    public static final int DRY_FISH = 800;
    /** The niches need at least this much stove warmth. */
    public static final int NICHE_MIN_HEAT = 20;

    private int fuelTicks = 0;
    private int cleanFuelTicks = 0;
    private int heat = 0;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Progress in half-ticks, the job's length in ticks, and whether it is done (per slot; the fuel slot has none). */
    private final int[] progress = new int[SLOTS];
    private final int[] total = new int[SLOTS];
    private final boolean[] done = new boolean[SLOTS];
    private ChimneyTrace.Draught draught = ChimneyTrace.Draught.OUTDOORS;
    private int draughtLength;
    @Nullable
    private RoomScan.Result room, lastSealed;
    private float roomC = Float.NaN;
    private RoomScan.Seal seal = RoomScan.Seal.TOO_BIG;

    /** Set by the client entrypoints: the visible smoke (null on a dedicated server). */
    @Nullable
    public static BlockEntityTicker<PechBlockEntity> clientTicker;
    /** Client-side state for {@link #clientTicker}. */
    @Nullable
    public ChimneyTrace.Result fxTrace;
    public long fxScanTick = Long.MIN_VALUE / 2;
    public long fxLitSince = -1;

    public PechBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PECH.get(), pos, state);
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    public boolean done(int slot) {
        return done[slot];
    }

    public int heat() {
        return heat;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public void extendFuelTicks(int bonus) {
        if (bonus > 0 && fuelTicks > 0 && fuelTicks < MAX_FUEL) {
            fuelTicks = Math.min(MAX_FUEL, fuelTicks + bonus);
            setChanged();
        }
    }

    public ChimneyTrace.Draught draught() {
        return draught;
    }

    // ---- fire ----------------------------------------------------------------------------------------------

    public boolean addFuel(int ticks) {
        return addFuel(ticks, false);
    }

    public boolean addFuel(int ticks, boolean seasoned) {
        if (fuelTicks >= MAX_FUEL) return false;
        fuelTicks = Math.min(MAX_FUEL, fuelTicks + ticks);
        if (seasoned) cleanFuelTicks = Math.min(MAX_FUEL, cleanFuelTicks + ticks);
        if (level instanceof ServerLevel sl) traceDraught(sl);
        setLit(fuelTicks > 0);
        setChanged();
        return true;
    }

    private void setLit(boolean lit) {
        if (level == null) return;
        BlockState here = getBlockState();
        if (!(here.getBlock() instanceof PechBlock) || here.getValue(PechBlock.PART) != PechPart.CONTROLLER) return;
        if (here.getValue(PechBlock.LIT) == lit) return;
        Direction f = here.getValue(PechBlock.FACING);
        for (PechPart p : PechPart.values()) {
            BlockPos c = PechBlock.cell(worldPosition, f, p);
            BlockState st = level.getBlockState(c);
            if (st.getBlock() instanceof PechBlock && st.getValue(PechBlock.PART) == p) {
                level.setBlock(c, st.setValue(PechBlock.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        if (level instanceof ServerLevel sl) com.christmassurvival.thermal.HeatMelt.markChunkDirty(sl, worldPosition);
    }

    // ---- cooking -------------------------------------------------------------------------------------------

    /** What this stack cooks into in a pech, with the cook time in ticks; empty if it does not cook here. */
    public static Optional<Cooked> cook(Level level, ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<com.christmassurvival.food.PechRecipe>> own = ModRecipeTypes.PECH == null ? Optional.empty()
                : level.getRecipeManager().getRecipeFor(ModRecipeTypes.PECH.get(), input, level);
        if (own.isPresent()) return Optional.of(cooked(own.get().value(), input, level));
        return level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, input, level)
                .map(h -> cooked(h.value(), input, level));
    }

    private static Cooked cooked(AbstractCookingRecipe r, SingleRecipeInput input, Level level) {
        return new Cooked(r.assemble(input, level.registryAccess()), Math.max(1, r.getCookingTime()));
    }

    public record Cooked(ItemStack result, int ticks) {}

    public static boolean cookable(Level level, ItemStack stack) {
        return cook(level, stack).isPresent();
    }

    /** Fruit that dries in a niche. */
    public static boolean driesToFruit(ItemStack stack) {
        return stack.is(Items.APPLE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES);
    }

    /** Raw winter fish that cures in a niche. */
    public static boolean driesToFish(ItemStack stack) {
        return stack.getItem() instanceof com.christmassurvival.fishing.WinterFishItem;
    }

    /** Split firewood that seasons into hotter, cleaner-burning firewood in a niche. */
    public static boolean driesToWood(ItemStack stack) {
        return com.christmassurvival.thermal.FirewoodRules.isSplitFirewood(stack);
    }

    /** Something a niche can dry: wet felt, fruit, winter fish, or split firewood. */
    public static boolean dryable(ItemStack stack) {
        return WetClothes.isWet(stack) || driesToFruit(stack) || driesToFish(stack) || driesToWood(stack);
    }

    /** Puts one of the stack into a free spot in the mouth. */
    public boolean insert(ItemStack stack) {
        if (level == null || cook(level, stack).isEmpty()) return false;
        for (int i = 0; i < OVEN; i++) {
            if (!items.get(i).isEmpty()) continue;
            put(i, stack.split(1));
            return true;
        }
        return false;
    }

    /** Hangs the stack (felt) or lays it out (fruit) in a free niche. */
    public boolean insertNiche(ItemStack stack) {
        if (!dryable(stack)) return false;
        for (int i = NICHE; i < NICHE + NICHES; i++) {
            if (!items.get(i).isEmpty()) continue;
            put(i, stack.split(WetClothes.isWet(stack) ? 1 : stack.getCount()));
            return true;
        }
        return false;
    }

    /** Takes out the first finished dish, or else the last thing put in. */
    public ItemStack takeOut() {
        int pick = -1;
        for (int i = 0; i < OVEN && pick < 0; i++) if (!items.get(i).isEmpty() && done[i]) pick = i;
        for (int i = OVEN - 1; i >= 0 && pick < 0; i--) if (!items.get(i).isEmpty()) pick = i;
        if (pick < 0) return ItemStack.EMPTY;
        ItemStack out = items.get(pick);
        put(pick, ItemStack.EMPTY);
        return out;
    }

    /** Sets a slot and starts its job afresh. */
    private void put(int slot, ItemStack stack) {
        items.set(slot, stack);
        reset(slot);
        changed();
    }

    private void reset(int slot) {
        progress[slot] = 0;
        done[slot] = false;
        ItemStack s = items.get(slot);
        if (s.isEmpty() || level == null) {
            total[slot] = 1;
        } else if (slot < OVEN) {
            Optional<Cooked> c = cook(level, s);
            total[slot] = c.map(Cooked::ticks).orElse(1);
            done[slot] = c.isEmpty();   // a finished dish put back in just waits
        } else if (slot >= NICHE) {
            total[slot] = WetClothes.isWet(s) ? DRY_CLOTHES : (driesToFish(s) ? DRY_FISH : (driesToWood(s) ? com.christmassurvival.thermal.FirewoodRules.DRY_WOOD_TICKS : DRY_FRUIT));
            done[slot] = !dryable(s);
        }
    }

    // ---- draught and the house -----------------------------------------------------------------------------

    /** Follows the chimney on this stove's flue. */
    public static ChimneyTrace.Result trace(Level level, BlockPos controller, BlockState state) {
        return ChimneyBlock.trace(level, PechBlock.cell(controller, state.getValue(PechBlock.FACING), PechPart.FLUE));
    }

    private void traceDraught(ServerLevel sl) {
        ChimneyTrace.Result r = trace(sl, worldPosition, getBlockState());
        if (fuelTicks > 0) ChimneyBlock.warm(sl, r);
        else if (heat >= 40) ChimneyBlock.warmAtLeast(sl, r, 1);
        if (r.draught() != draught || r.length() != draughtLength) {
            draught = r.draught();
            draughtLength = r.length();
            setChanged();
        }
    }

    /** The room in front of the mouth (the same flood fill as the banya, in a bigger box). */
    private void scanRoom(ServerLevel sl) {
        BlockPos start = PechBlock.cell(worldPosition, getBlockState().getValue(PechBlock.FACING), PechPart.MOUTH_LEFT)
                .relative(getBlockState().getValue(PechBlock.FACING));
        room = BanyaRoom.scan(sl, start, PechRules.RADIUS, PechRules.DOWN, PechRules.UP, PechRules.CAP);
        seal = room.seal;
        if (room.sealed()) lastSealed = room;
        PechRooms.track(sl, worldPosition);
    }

    private static float outsideC(ServerLevel sl, BlockPos pos) {
        return com.christmassurvival.thermal.AirTemperature.outsideC(sl, pos);
    }

    /** Whether {@code pos} (or the cell above it) is inside this stove's warm house. */
    public boolean warms(BlockPos pos) {
        if (Float.isNaN(roomC) || !PechRules.warm(roomC)) return false;
        RoomScan.Result r = room != null && room.sealed() ? room : lastSealed;
        if (r == null) return false;
        return r.contains(pos.getX(), pos.getY(), pos.getZ()) || r.contains(pos.getX(), pos.getY() + 1, pos.getZ());
    }

    /** Whether {@code pos} is in this stove's house (its last closed shape), warm or not. */
    public boolean inside(BlockPos pos) {
        if (Float.isNaN(roomC)) return false;
        RoomScan.Result r = thermalRoom();
        return r != null && r.contains(pos.getX(), pos.getY(), pos.getZ());
    }

    /** Enclosed room shape around the stove (never returns an unsealed outdoor spill). */
    @Nullable
    public RoomScan.Result thermalRoom() {
        return room != null && room.sealed() ? room : lastSealed;
    }

    public float roomC() {
        return roomC;
    }

    // ---- ticking -------------------------------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, PechBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        long time = sl.getGameTime();
        long phase = time + (pos.asLong() & 31L);
        if (be.room == null || phase % 40L == 0L) {
            // A stove missing its parts (an old one-block pech, or one cut by a mod) falls apart and drops itself
            if (!PechBlock.isComplete(sl, pos, state)) {
                sl.destroyBlock(pos, true);
                return;
            }
            be.traceDraught(sl);
            be.scanRoom(sl);
        }
        if (phase % 20L == 0L && be.room != null) {
            float out = outsideC(sl, pos);
            if (Float.isNaN(be.roomC)) be.roomC = out;
            int volume = be.room.sealed() ? be.room.volume() : be.lastSealed != null ? be.lastSealed.volume() : be.room.volume();
            be.roomC = PechRules.stepC(be.roomC, PechRules.targetC(out, be.heat, be.seal, volume), be.seal, 1f);
        }
        // Firewood waiting in the fuel slot goes on as the fire burns low
        ItemStack wood = be.items.get(FUEL);
        if (be.fuelTicks < 100 && !wood.isEmpty()) {
            int value = PechBlock.fuelTicksFor(wood);
            if (value > 0) {
                boolean seasoned = com.christmassurvival.thermal.FirewoodRules.isSeasonedFirewood(wood);
                wood.shrink(1);
                be.fuelTicks = Math.min(MAX_FUEL, be.fuelTicks + value);
                if (seasoned) be.cleanFuelTicks = Math.min(MAX_FUEL, be.cleanFuelTicks + value);
                be.changed();
            }
        }
        if (be.fuelTicks > 0) {
            be.fuelTicks--;
            boolean hotBurn = be.cleanFuelTicks > 0;
            if (be.cleanFuelTicks > 0) be.cleanFuelTicks--;
            // Hard winter: the stove eats half as much firewood again
            if (com.christmassurvival.season.ChristmasSeason.isHardMode() && time % 2L == 0L && be.fuelTicks > 0) be.fuelTicks--;
            be.setChanged();
            int heatStep = hotBurn ? 8 : PechRules.HEAT_UP_TICKS;
            if (time % heatStep == 0L && be.heat < 100) {
                be.heat++;
                if (be.heat == NICHE_MIN_HEAT) be.changed();   // the client shows the niches' steam from here
            }
            int step = be.draught.good ? 2 : 1;
            for (int i = 0; i < OVEN; i++) {
                if (be.items.get(i).isEmpty() || be.done[i]) continue;
                be.progress[i] += step;
                if (be.progress[i] >= be.total[i] * 2) {
                    ItemStack in = be.items.get(i);
                    Optional<Cooked> c = cook(sl, in);
                    be.items.set(i, c.map(k -> k.result().copy()).orElse(in));
                    be.done[i] = true;
                    be.changed();
                    sl.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.9f, 1.2f);
                }
            }
            if (time % 50L == 0L && sl.random.nextInt(3) == 0) {
                sl.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 0.9f);
            }
        } else if (be.heat > 0 && time % PechRules.COOL_TICKS == 0L) {
            be.heat--;
            if (be.heat == NICHE_MIN_HEAT - 1) be.changed();
            else be.setChanged();
        }
        // The niches dry while the masonry is warm (lit or not)
        if (be.heat >= NICHE_MIN_HEAT) {
            int step = be.heat >= 60 ? 2 : 1;
            for (int i = NICHE; i < NICHE + NICHES; i++) {
                ItemStack s = be.items.get(i);
                if (s.isEmpty() || be.done[i]) continue;
                be.progress[i] += step;
                if (be.progress[i] >= be.total[i] * 2) {
                    if (WetClothes.isWet(s)) {
                        WetClothes.setWet(s, false);
                    } else if (driesToFruit(s) && ModItems.DRIED_FRUIT != null) {
                        be.items.set(i, new ItemStack(ModItems.DRIED_FRUIT.get(), s.getCount()));
                    } else if (driesToFish(s) && ModItems.DRIED_WINTER_FISH != null) {
                        ItemStack cured = com.christmassurvival.fishing.CookedWinterFishItem.fromRawFish(s, true);
                        cured.setCount(s.getCount());
                        be.items.set(i, cured);
                    } else if (driesToWood(s) && ModItems.SEASONED_FIREWOOD != null) {
                        be.items.set(i, new ItemStack(ModItems.SEASONED_FIREWOOD.get(), s.getCount()));
                    }
                    be.done[i] = true;
                    be.changed();
                    sl.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6f, 1.3f);
                }
            }
        }
        be.setLit(be.fuelTicks > 0);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PechBlockEntity be) {
        if (clientTicker != null) clientTicker.tick(level, pos, state, be);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) PechRooms.untrack(sl, worldPosition);
    }

    // ---- status --------------------------------------------------------------------------------------------

    public static Component fuelText(int fuelTicks) {
        if (fuelTicks > 0) {
            int s = fuelTicks / 20;
            return Component.translatable("message.christmassurvival.pech_fuel_left", String.format("%d:%02d", s / 60, s % 60))
                    .withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("message.christmassurvival.pech_cold").withStyle(ChatFormatting.GRAY);
    }

    public static Component draughtText(ChimneyTrace.Draught d, int length) {
        String key = "message.christmassurvival.pech_draught." + d.name().toLowerCase(java.util.Locale.ROOT);
        return Component.translatable(key, length).withStyle(d.good ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    public Component status() {
        MutableComponent fire = fuelText(fuelTicks).copy();
        int in = 0, ready = 0;
        for (int i = 0; i < OVEN; i++) {
            if (items.get(i).isEmpty()) continue;
            in++;
            if (done[i]) ready++;
        }
        return Component.translatable("message.christmassurvival.pech_status", fire, draughtText(draught, draughtLength), in, OVEN, ready);
    }

    // ---- the menu's view -----------------------------------------------------------------------------------

    /** Values the menu shows; all fit in a short. */
    public static final int DATA = 6 + 2 * SLOTS + 1;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> fuelTicks;
                case 1 -> heat;
                case 2 -> draught.ordinal();
                case 3 -> draughtLength;
                case 4 -> Float.isNaN(roomC) ? -999 : Math.round(roomC);
                case 5 -> seal.ordinal();
                default -> {
                    int k = i - 6;
                    if (k < SLOTS) yield progress[k];
                    if (k < 2 * SLOTS) yield total[k - SLOTS];
                    int bits = 0;
                    for (int s = 0; s < SLOTS; s++) if (done[s]) bits |= 1 << s;
                    yield bits;
                }
            };
        }

        @Override
        public void set(int i, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    };

    /** The slots as a container for the menu (not for hoppers: the block entity itself is no container). */
    public final Container inventory = new Container() {
        @Override
        public int getContainerSize() {
            return SLOTS;
        }

        @Override
        public boolean isEmpty() {
            return items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack out = ContainerHelper.removeItem(items, slot, amount);
            if (!out.isEmpty()) {
                if (items.get(slot).isEmpty()) reset(slot);
                changed();
            }
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack out = ContainerHelper.takeItem(items, slot);
            reset(slot);
            return out;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ItemStack before = items.get(slot);
            boolean same = !before.isEmpty() && ItemStack.isSameItemSameComponents(before, stack);
            items.set(slot, stack);
            if (!same) reset(slot);
            changed();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (level == null) return false;
            if (slot < OVEN) return cookable(level, stack);
            if (slot == FUEL) return PechBlock.fuelTicksFor(stack) > 0;
            return dryable(stack);
        }

        @Override
        public void setChanged() {
            PechBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && level != null && level.getBlockEntity(worldPosition) == PechBlockEntity.this
                    && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 80;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < SLOTS; i++) {
                items.set(i, ItemStack.EMPTY);
                reset(i);
            }
            changed();
        }
    };

    // ---- sync and save -------------------------------------------------------------------------------------

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuelTicks", fuelTicks);
        tag.putInt("cleanFuelTicks", cleanFuelTicks);
        tag.putInt("heat", heat);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("progress", progress);
        tag.putIntArray("total", total);
        byte[] d = new byte[SLOTS];
        for (int i = 0; i < SLOTS; i++) d[i] = (byte) (done[i] ? 1 : 0);
        tag.putByteArray("done", d);
        tag.putString("draught", draught.name());
        tag.putInt("draughtLength", draughtLength);
        if (!Float.isNaN(roomC)) tag.putFloat("roomC", roomC);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuelTicks = tag.getInt("fuelTicks");
        cleanFuelTicks = tag.getInt("cleanFuelTicks");
        heat = tag.contains("heat") ? tag.getInt("heat") : (fuelTicks > 0 ? 60 : 0);
        for (int i = 0; i < SLOTS; i++) items.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] p = tag.getIntArray("progress"), t = tag.getIntArray("total");
        byte[] d = tag.getByteArray("done");
        for (int i = 0; i < SLOTS; i++) {
            progress[i] = i < p.length ? p[i] : 0;
            total[i] = i < t.length ? Math.max(1, t[i]) : 100;
            done[i] = i < d.length && d[i] != 0;
        }
        try {
            draught = ChimneyTrace.Draught.valueOf(tag.getString("draught"));
        } catch (IllegalArgumentException e) {
            draught = ChimneyTrace.Draught.OUTDOORS;
        }
        draughtLength = tag.getInt("draughtLength");
        roomC = tag.contains("roomC") ? tag.getFloat("roomC") : Float.NaN;
    }
}
