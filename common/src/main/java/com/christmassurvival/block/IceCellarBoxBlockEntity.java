package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.thermal.IceCellarRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tile entity for the 3x3x3 Ice Cellar Freezer core (`ice_cellar_box`):
 * auto-detects when enclosed by 26 Ice blocks (3x3x3 cube), transforms them into the Freezer
 * vault structure facing the builder, and chills up to 4 parallel racks of Stroganina, Kholodets, and Plombir.
 */
public class IceCellarBoxBlockEntity extends BlockEntity {
    private static final String TAG_FORMED = "Formed";
    private static final String TAG_FACING = "Facing";
    private static final String TAG_RACK = "Rack";
    private static final String TAG_PROGRESS = "Prog";
    private static final String TAG_READY = "Ready";

    private boolean formed = false;
    private boolean unforming = false;
    private Direction facing = Direction.NORTH;
    private int lastShellCount = 0;

    private final ItemStack[] racks = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private final int[] progress = new int[IceCellarRules.MAX_RACKS];
    private final boolean[] ready = new boolean[IceCellarRules.MAX_RACKS];

    public IceCellarBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICE_CELLAR_BOX.get(), pos, state);
    }

    public boolean isFormed() { return formed; }
    public Direction facing() { return facing; }
    public int lastShellCount() { return lastShellCount; }

    public int countShellIce(Level level) {
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!IceCellarRules.isShellOffset(dx, dy, dz)) continue;
                    BlockPos p = worldPosition.offset(dx, dy, dz);
                    if (IceCellarRules.isShellIce(level.getBlockState(p))) {
                        count++;
                    }
                }
            }
        }
        lastShellCount = count;
        return count;
    }

    public boolean tryForm(ServerLevel sl, @Nullable Player preferredBuilder) {
        if (formed || unforming || ModBlocks.ICE_CELLAR_PART == null) return false;
        if (countShellIce(sl) < IceCellarRules.SHELL_BLOCKS) return false;

        Direction chosen = chooseFacing(sl, preferredBuilder);
        this.facing = chosen;
        this.formed = true;

        BlockState coreState = getBlockState();
        if (coreState.hasProperty(IceCellarBoxBlock.FORMED)) {
            sl.setBlock(worldPosition, coreState.setValue(IceCellarBoxBlock.FORMED, true), Block.UPDATE_ALL);
        }

        Block partBlock = ModBlocks.ICE_CELLAR_PART.get();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!IceCellarRules.isShellOffset(dx, dy, dz)) continue;
                    BlockPos p = worldPosition.offset(dx, dy, dz);
                    Block orig = sl.getBlockState(p).getBlock();
                    IceCellarRules.VaultRole role = IceCellarRules.roleForWorldOffset(dx, dy, dz, chosen);
                    BlockState partState = partBlock.defaultBlockState()
                            .setValue(IceCellarPartBlock.FACING, chosen)
                            .setValue(IceCellarPartBlock.ROLE, role);
                    sl.setBlock(p, partState, Block.UPDATE_ALL);
                    if (sl.getBlockEntity(p) instanceof IceCellarPartBlockEntity partBe) {
                        partBe.configure(worldPosition, orig);
                    }
                }
            }
        }

        setChanged();
        sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        if (preferredBuilder != null) {
            com.christmassurvival.advancement.WinterEventTrigger.award(preferredBuilder, com.christmassurvival.registry.ModCriteriaTriggers.ICE_CELLAR_VAULT);
        } else {
            Player nearest = sl.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 10.0, false);
            if (nearest != null) {
                com.christmassurvival.advancement.WinterEventTrigger.award(nearest, com.christmassurvival.registry.ModCriteriaTriggers.ICE_CELLAR_VAULT);
            }
        }

        sl.playSound(null, worldPosition, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.0f, 0.7f);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.55f, 1.45f);
        sl.sendParticles(ParticleTypes.SNOWFLAKE,
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                40, 1.85, 1.85, 1.85, 0.04);

        Player notifyTarget = preferredBuilder != null ? preferredBuilder
                : sl.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 10.0, false);
        if (notifyTarget instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_formed").withStyle(ChatFormatting.AQUA), true);
        }
        return true;
    }

    private Direction chooseFacing(ServerLevel sl, @Nullable Player preferred) {
        Player p = preferred != null ? preferred
                : sl.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 12.0, false);
        if (p == null) return Direction.NORTH;
        double dx = p.getX() - (worldPosition.getX() + 0.5);
        double dz = p.getZ() - (worldPosition.getZ() + 0.5);
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    public void unformFromPartBreak(@Nullable BlockPos brokenPos) {
        if (!formed || unforming || !(level instanceof ServerLevel sl)) return;
        unforming = true;
        try {
            this.formed = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (!IceCellarRules.isShellOffset(dx, dy, dz)) continue;
                        BlockPos p = worldPosition.offset(dx, dy, dz);
                        if (brokenPos != null && p.equals(brokenPos)) continue;
                        if (sl.getBlockState(p).getBlock() instanceof IceCellarPartBlock
                                && sl.getBlockEntity(p) instanceof IceCellarPartBlockEntity part
                                && worldPosition.equals(part.corePos())) {
                            BlockState restore = part.originalBlockState();
                            sl.setBlock(p, restore, Block.UPDATE_ALL);
                        }
                    }
                }
            }
            BlockState core = getBlockState();
            if (core.getBlock() instanceof IceCellarBoxBlock && core.hasProperty(IceCellarBoxBlock.FORMED)) {
                sl.setBlock(worldPosition, core.setValue(IceCellarBoxBlock.FORMED, false), Block.UPDATE_ALL);
            }
            setChanged();
        } finally {
            unforming = false;
        }
    }

    public int occupiedRacks() {
        int n = 0;
        for (ItemStack s : racks) if (!s.isEmpty()) n++;
        return n;
    }

    public int readyCount() {
        int n = 0;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (!racks[i].isEmpty() && ready[i]) n++;
        }
        return n;
    }

    public int highestProgressPercent() {
        int best = 0;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (!racks[i].isEmpty() && !ready[i]) {
                best = Math.max(best, Math.min(99, (progress[i] * 100) / IceCellarRules.FREEZER_CHILL_TICKS));
            }
        }
        return best;
    }

    public boolean insertItem(ServerLevel sl, ItemStack stack) {
        if (!formed || IceCellarRules.matchRecipe(stack) == null) return false;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (racks[i].isEmpty()) {
                racks[i] = stack.copyWithCount(1);
                progress[i] = 0;
                ready[i] = false;
                setChanged();
                sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
                return true;
            }
        }
        return false;
    }

    public List<ItemStack> extractItems(boolean onlyReady) {
        List<ItemStack> out = new ArrayList<>();
        boolean changed = false;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (!racks[i].isEmpty() && (!onlyReady || ready[i])) {
                out.add(racks[i].copy());
                racks[i] = ItemStack.EMPTY;
                progress[i] = 0;
                ready[i] = false;
                changed = true;
            }
        }
        if (changed) {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return out;
    }

    public void dropAllContents(Level level, BlockPos pos) {
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (!racks[i].isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, racks[i]);
                racks[i] = ItemStack.EMPTY;
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IceCellarBoxBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        long time = sl.getGameTime();

        if (!be.formed) {
            if (time % 5L == 0L) {
                be.tryForm(sl, null);
            }
            return;
        }

        // Verify shell stays intact & emit ambient condenser frost mist on roof
        if (time % 20L == 0L) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (!IceCellarRules.isShellOffset(dx, dy, dz)) continue;
                        if (!(sl.getBlockState(pos.offset(dx, dy, dz)).getBlock() instanceof IceCellarPartBlock)) {
                            be.unformFromPartBreak(null);
                            return;
                        }
                    }
                }
            }
            sl.sendParticles(ParticleTypes.SNOWFLAKE,
                    pos.getX() + 0.5, pos.getY() + 2.1, pos.getZ() + 0.5, 2, 0.35, 0.08, 0.35, 0.01);
        }

        boolean anyChanged = false;
        boolean anyFinishedNow = false;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (be.racks[i].isEmpty() || be.ready[i]) continue;
            be.progress[i]++;
            if (be.progress[i] >= IceCellarRules.FREEZER_CHILL_TICKS) {
                IceCellarRules.ChillRecipe recipe = IceCellarRules.matchRecipe(be.racks[i]);
                if (recipe != null) {
                    ItemStack result = recipe.output();
                    if (!result.isEmpty()) {
                        be.racks[i] = result;
                        be.ready[i] = true;
                        anyChanged = true;
                        anyFinishedNow = true;
                    }
                }
            }
        }

        if (anyFinishedNow) {
            sl.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.7f, 1.55f);
        }
        if (anyChanged) {
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean(TAG_FORMED, formed);
        tag.putString(TAG_FACING, facing.getSerializedName());
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            if (!racks[i].isEmpty()) {
                tag.put(TAG_RACK + i, racks[i].save(registries));
            }
            tag.putInt(TAG_PROGRESS + i, progress[i]);
            tag.putBoolean(TAG_READY + i, ready[i]);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        formed = tag.getBoolean(TAG_FORMED);
        Direction f = Direction.byName(tag.getString(TAG_FACING));
        facing = f != null && f.getAxis().isHorizontal() ? f : Direction.NORTH;
        for (int i = 0; i < IceCellarRules.MAX_RACKS; i++) {
            String rk = TAG_RACK + i;
            racks[i] = tag.contains(rk) ? ItemStack.parse(registries, tag.getCompound(rk)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            progress[i] = tag.getInt(TAG_PROGRESS + i);
            ready[i] = tag.getBoolean(TAG_READY + i);
        }
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Nullable @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
