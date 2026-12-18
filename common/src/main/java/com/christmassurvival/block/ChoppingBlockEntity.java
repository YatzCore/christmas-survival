package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ChoppingBlockEntity extends BlockEntity {
    private static final String TAG_LOG = "Log";
    private static final String TAG_HAS_LOG = "HasLog";
    private static final String TAG_CHOPS = "Chops";
    private static final String TAG_MAX_CHOPS = "MaxChops";

    private ItemStack logStack = ItemStack.EMPTY;
    private int chops = 0;
    private int maxChops = 2;
    private long lastChopGameTime = -100L;
    private long lastChopClientMs = 0L;

    public ChoppingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHOPPING_BLOCK.get(), pos, state);
    }

    public ItemStack logStack() { return logStack; }
    public int chops() { return chops; }
    public int maxChops() { return maxChops; }
    public long lastChopGameTime() { return lastChopGameTime; }
    public long lastChopClientMs() { return lastChopClientMs; }

    public void setLogStack(ItemStack stack) {
        setState(stack, 0, 2);
    }

    public void setChopProgress(int nextChops, int targetMaxChops, long gameTime) {
        this.lastChopGameTime = gameTime;
        setState(this.logStack, nextChops, targetMaxChops);
    }

    private void setState(ItemStack stack, int nextChops, int targetMaxChops) {
        this.logStack = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        this.chops = this.logStack.isEmpty() ? 0 : Math.max(0, nextChops);
        this.maxChops = Math.max(1, targetMaxChops);
        if (this.logStack.isEmpty()) {
            this.lastChopGameTime = -100L;
        }
        if (level != null) {
            BlockState old = getBlockState();
            BlockState next = old;
            if (old.getBlock() instanceof ChoppingBlock) {
                next = old
                        .setValue(ChoppingBlock.HAS_LOG, !this.logStack.isEmpty())
                        .setValue(ChoppingBlock.CHOPS, Mth.clamp(this.chops, 0, 2));
                if (!next.equals(old)) {
                    level.setBlock(worldPosition, next, Block.UPDATE_ALL);
                }
            }
            setChanged();
            level.sendBlockUpdated(worldPosition, old, next, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // Always write HasLog/Chops so clearing the log never produces an empty update packet!
        tag.putBoolean(TAG_HAS_LOG, !logStack.isEmpty());
        tag.putInt(TAG_CHOPS, chops);
        tag.putInt(TAG_MAX_CHOPS, maxChops);
        if (!logStack.isEmpty()) {
            tag.put(TAG_LOG, logStack.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int prevChops = this.chops;
        boolean hasLog = tag.getBoolean(TAG_HAS_LOG) && tag.contains(TAG_LOG);
        this.logStack = hasLog
                ? ItemStack.parse(registries, tag.getCompound(TAG_LOG)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        this.chops = this.logStack.isEmpty() ? 0 : Math.max(0, tag.getInt(TAG_CHOPS));
        this.maxChops = Math.max(1, tag.contains(TAG_MAX_CHOPS) ? tag.getInt(TAG_MAX_CHOPS) : 2);
        if (level != null && level.isClientSide() && this.chops > prevChops) {
            this.lastChopClientMs = System.currentTimeMillis();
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
