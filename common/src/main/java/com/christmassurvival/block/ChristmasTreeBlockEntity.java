package com.christmassurvival.block;

import com.christmassurvival.item.TreeDecorationItem;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.tree.OrnamentStyle;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import com.christmassurvival.world.VillageTreeRestoration;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ChristmasTreeBlockEntity extends BlockEntity implements LinkableLights {
    private TreeStage stage = TreeStage.SMALL;
    private final EnumMap<TreeDecorationSlot, ItemStack> decorations = new EnumMap<>(TreeDecorationSlot.class);
    private boolean masterpieceAwarded = false;
    // Consumed before awarding the celebration. Ordinary, wild and previously saved trees default to false.
    private boolean villagePoorTree;
    @Nullable private java.util.UUID pendingDecorator;
    private boolean fromFlowerPot = false;
    @Nullable
    private java.util.UUID lightGroup;
    private final java.util.Map<java.util.UUID, com.christmassurvival.delivery.WishlistTheme> treeWishes = new java.util.HashMap<>();

    public ChristmasTreeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHRISTMAS_TREE.get(), pos, state);
    }

    public TreeStage getStage() {
        return stage;
    }

    public void setStage(TreeStage stage) {
        this.stage = stage;
        syncToClients();
    }

    /**
     * A village's tree at world generation: dressed with these decorations (one per slot) and counted as already
     * finished (no masterpiece deed) unless it is left half-done for the player. No sync: the chunk is still being made.
     */
    public void dressForVillage(TreeStage stage, java.util.List<ItemStack> decos, boolean finished) {
        this.stage = stage;
        for (ItemStack s : decos) {
            if (s.getItem() instanceof TreeDecorationItem d) decorations.put(d.getSlot(), s.copyWithCount(1));
        }
        this.masterpieceAwarded = finished;
        this.villagePoorTree = !finished;
        setChanged();
    }

    /** A wild tree at world generation (no sync: the chunk is still being made). */
    public void setStageAtWorldgen(TreeStage stage) {
        this.stage = stage;
        setChanged();
    }

    public boolean isFromFlowerPot() {
        return fromFlowerPot;
    }

    public void setFromFlowerPot(boolean fromFlowerPot) {
        this.fromFlowerPot = fromFlowerPot;
        syncToClients();
    }

    public boolean hasDecoration(TreeDecorationSlot slot) {
        ItemStack stack = decorations.get(slot);
        return stack != null && !stack.isEmpty();
    }

    public ItemStack getDecoration(TreeDecorationSlot slot) {
        return decorations.getOrDefault(slot, ItemStack.EMPTY);
    }

    public Map<TreeDecorationSlot, ItemStack> getAllDecorations() {
        return decorations;
    }

    public int getDecorationCount() {
        int count = 0;
        for (ItemStack stack : decorations.values()) {
            if (stack != null && !stack.isEmpty()) count++;
        }
        return count;
    }

    public int getDecorationPercent() {
        return Math.round((getDecorationCount() * 100.0f) / TreeDecorationSlot.values().length);
    }

    public boolean isMasterpiece() {
        return getDecorationCount() >= TreeDecorationSlot.values().length;
    }

    @Nullable
    public StarTier getMountedStarTier() {
        ItemStack star = getDecoration(TreeDecorationSlot.STAR);
        if (star.getItem() instanceof TreeDecorationItem decItem) {
            return decItem.getStarTier();
        }
        return null;
    }

    public OrnamentStyle getOrnamentStyle() {
        return OrnamentStyle.fromStack(getDecoration(TreeDecorationSlot.ORNAMENTS));
    }

    public int getEffectiveDeliveryRadius() {
        int radius = stage.getBaseDeliveryRadius();
        StarTier star = getMountedStarTier();
        if (star != null) {
            radius += star.getDeliveryRadiusBonus(stage);
        }
        return radius;
    }

    public boolean tryAddDecoration(ServerPlayer player, ItemStack handStack) {
        if (!(handStack.getItem() instanceof TreeDecorationItem decItem)) return false;

        if (stage == TreeStage.POTTED) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.tree_potted_no_deco").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        TreeDecorationSlot slot = decItem.getSlot();
        if (hasDecoration(slot)) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.tree_slot_full", Component.translatable(slot.getNameKey())).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        if (slot == TreeDecorationSlot.STAR && (decItem.getStarTier() == null || !decItem.getStarTier().fits(stage))) {
            player.displayClientMessage(
                    Component.translatable("message.christmassurvival.tree_wrong_star",
                            Component.translatable(stage.getTranslationKey()),
                            Component.translatable(stage.getRequiredStarTier().getTranslationKey()))
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }

        ItemStack copy = handStack.copyWithCount(1);
        decorations.put(slot, copy);
        if (!player.getAbilities().instabuild) {
            handStack.shrink(1);
        }

        if (level instanceof ServerLevel serverLevel) {
            double cy = worldPosition.getY() + stage.getHeightBlocks() * 0.55;
            serverLevel.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, cy, worldPosition.getZ() + 0.5, 16, 0.5, stage.getHeightBlocks() * 0.3, 0.5, 0.03);
            serverLevel.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.35f);

            if (isMasterpiece() && !masterpieceAwarded) {
                masterpieceAwarded = true;
                KarmaManager.recordDeed(player, DeedType.DECORATE_TREE);
                serverLevel.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + stage.getHeightBlocks() + 0.3, worldPosition.getZ() + 0.5, 28, 0.6, 0.6, 0.6, 0.08);
                serverLevel.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.3f);
                player.sendSystemMessage(Component.translatable("message.christmassurvival.tree_masterpiece").withStyle(ChatFormatting.GOLD));
            }
        }

        updateLitState();
        if (villagePoorTree && level instanceof ServerLevel serverLevel) {
            // A linked controller may still be switched off when the last decoration goes on.
            pendingDecorator = player.getUUID();
            tryRestore(serverLevel, getBlockState());
        }
        syncToClients();
        return true;
    }

    private void tryRestore(ServerLevel level, BlockState state) {
        if (pendingDecorator == null || !VillageTreeRestoration.ready(villagePoorTree,
                state.getValue(ChristmasTreeBlock.LIT) && state.getValue(LightPower.PROPERTY) != LightPower.OFF,
                this::hasDecoration)) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(pendingDecorator);
        if (player == null) return;
        villagePoorTree = false;
        pendingDecorator = null;
        setChanged();
        VillageTreeRestoration.celebrate(level, worldPosition, player);
    }

    public ItemStack removeDecoration(TreeDecorationSlot slot) {
        ItemStack removed = decorations.remove(slot);
        if (removed == null || removed.isEmpty()) {
            return ItemStack.EMPTY;
        }
        updateLitState();
        syncToClients();
        return removed;
    }

    public List<ItemStack> popAllDecorations() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : decorations.values()) {
            if (stack != null && !stack.isEmpty()) {
                out.add(stack.copy());
            }
        }
        decorations.clear();
        return out;
    }

    public void updateLitState() {
        if (level == null || level.isClientSide()) return;
        boolean lit = hasDecoration(TreeDecorationSlot.LIGHTS);
        BlockState state = level.getBlockState(worldPosition);
        if (state.is(ModBlocks.CHRISTMAS_TREE.get()) && state.getValue(ChristmasTreeBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(ChristmasTreeBlock.LIT, lit), Block.UPDATE_ALL);
        }
        for (int i = 1; i < stage.getHeightBlocks(); i++) {
            BlockPos partPos = worldPosition.above(i);
            BlockState partState = level.getBlockState(partPos);
            if (partState.is(ModBlocks.CHRISTMAS_TREE_PART.get()) && partState.getValue(ChristmasTreePartBlock.LIT) != lit) {
                level.setBlock(partPos, partState.setValue(ChristmasTreePartBlock.LIT, lit), Block.UPDATE_ALL);
            }
        }
    }

    @Nullable
    @Override
    public java.util.UUID lightGroup() {
        return lightGroup;
    }

    @Override
    public int chaseIndex() {
        return 0;
    }

    @Override
    public void setLightLink(@Nullable java.util.UUID group, int chaseIndex) {
        java.util.UUID old = this.lightGroup;
        this.lightGroup = group;
        if (level instanceof ServerLevel sl) com.christmassurvival.lights.LightMembers.move(sl, worldPosition, old, group);
        syncToClients();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel sl) com.christmassurvival.lights.LightMembers.queueLoad(sl, this);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl) com.christmassurvival.lights.LightMembers.move(sl, worldPosition, lightGroup, null);
        super.setRemoved();
    }

    public void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChristmasTreeBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        long time = serverLevel.getGameTime();
        // grown or re-lit trees get new parts: keep them on the controller's power
        if (be.lightGroup != null && time % 20L == 0L) com.christmassurvival.lights.LightApplier.applyMember(serverLevel, pos);
        if (be.pendingDecorator != null && time % 20L == 0L) be.tryRestore(serverLevel, be.getBlockState());
        // a controller switched off (or to brightness 0) means no warmth, aura or sparkles
        boolean lightsOn = be.hasDecoration(TreeDecorationSlot.LIGHTS)
                && !(state.hasProperty(LightPower.PROPERTY) && state.getValue(LightPower.PROPERTY) == LightPower.OFF);

        // Christmas Lights cozy night Regen I aura within 10 blocks
        if (time % 40L == 0L && lightsOn && !serverLevel.isDay()) {
            AABB aura = new AABB(pos).inflate(10.0);
            List<Player> players = serverLevel.getEntitiesOfClass(Player.class, aura, p -> p.isAlive() && !p.isSpectator());
            for (Player player : players) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 65, 0, true, false, true));
            }
        }

        // Gentle holiday sparkles for Masterpiece or Lit trees
        if (time % 30L == 0L && (be.isMasterpiece() || lightsOn)) {
            double spread = 0.45 + be.stage.ordinal() * 0.25;
            double height = be.stage.getHeightBlocks() * 0.85;
            serverLevel.sendParticles(
                    be.isMasterpiece() ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON,
                    pos.getX() + 0.5, pos.getY() + 0.6 + height * 0.45, pos.getZ() + 0.5,
                    be.isMasterpiece() ? 2 : 1,
                    spread, height * 0.35, spread,
                    0.01
            );
        }
    }

    public void setTreeWish(java.util.UUID playerUuid, com.christmassurvival.delivery.WishlistTheme theme) {
        treeWishes.put(playerUuid, theme);
        setChanged();
    }

    @Nullable
    public com.christmassurvival.delivery.WishlistTheme consumeTreeWish(java.util.UUID playerUuid) {
        com.christmassurvival.delivery.WishlistTheme removed = treeWishes.remove(playerUuid);
        if (removed != null) setChanged();
        return removed;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("stage", stage.getId());
        tag.putBoolean("masterpieceAwarded", masterpieceAwarded);
        if (villagePoorTree) tag.putBoolean("villagePoorTree", true);
        if (pendingDecorator != null) tag.putUUID("pendingDecorator", pendingDecorator);
        tag.putBoolean("fromFlowerPot", fromFlowerPot);
        if (lightGroup != null) tag.putUUID("light_group", lightGroup);
        if (!treeWishes.isEmpty()) {
            CompoundTag wishTag = new CompoundTag();
            for (var e : treeWishes.entrySet()) {
                wishTag.putString(e.getKey().toString(), e.getValue().id());
            }
            tag.put("treeWishes", wishTag);
        }

        CompoundTag decTag = new CompoundTag();
        for (Map.Entry<TreeDecorationSlot, ItemStack> entry : decorations.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                decTag.put(entry.getKey().getId(), entry.getValue().save(registries));
            }
        }
        tag.put("decorations", decTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("stage")) {
            this.stage = TreeStage.byId(tag.getString("stage"));
        }
        this.masterpieceAwarded = tag.getBoolean("masterpieceAwarded");
        this.villagePoorTree = tag.getBoolean("villagePoorTree");
        this.pendingDecorator = villagePoorTree && tag.hasUUID("pendingDecorator") ? tag.getUUID("pendingDecorator") : null;
        this.fromFlowerPot = tag.getBoolean("fromFlowerPot");
        this.lightGroup = tag.hasUUID("light_group") ? tag.getUUID("light_group") : null;
        this.treeWishes.clear();
        if (tag.contains("treeWishes")) {
            CompoundTag wishTag = tag.getCompound("treeWishes");
            for (String k : wishTag.getAllKeys()) {
                try {
                    this.treeWishes.put(java.util.UUID.fromString(k),
                            com.christmassurvival.delivery.WishlistTheme.byId(wishTag.getString(k)));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        this.decorations.clear();
        CompoundTag decTag = tag.getCompound("decorations");
        for (TreeDecorationSlot slot : TreeDecorationSlot.values()) {
            if (decTag.contains(slot.getId())) {
                ItemStack stack = ItemStack.parseOptional(registries, decTag.getCompound(slot.getId()));
                if (!stack.isEmpty()) {
                    this.decorations.put(slot, stack);
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
