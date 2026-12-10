package com.christmassurvival.gift;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stores a placed PlayerGiftBoxBlock's GiftPayload and shake cooldown timestamp.
 */
public class PlayerGiftBoxBlockEntity extends BlockEntity {
    private GiftPayload payload = GiftPayload.EMPTY;
    private long lastShakeTick = -100L;
    private boolean unwrapping = false;

    public PlayerGiftBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLAYER_GIFT_BOX.get(), pos, state);
    }

    public GiftPayload getPayload() {
        return payload;
    }

    public void setPayload(GiftPayload payload) {
        this.payload = payload == null ? GiftPayload.EMPTY : payload;
        setChanged();
    }

    public long getLastShakeTick() {
        return lastShakeTick;
    }

    public void setLastShakeTick(long tick) {
        this.lastShakeTick = tick;
    }

    public boolean isUnwrapping() {
        return unwrapping;
    }

    public void setUnwrapping(boolean unwrapping) {
        this.unwrapping = unwrapping;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("GiftPayload", payload.saveToTag(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("GiftPayload")) {
            this.payload = GiftPayload.loadFromTag(tag.getCompound("GiftPayload"), registries);
        } else {
            this.payload = GiftPayload.EMPTY;
        }
    }
}
