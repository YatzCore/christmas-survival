package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the dyed canvas color for a Pop-Up 3x3x3 Ice Fishing Tent (held at the roof center master block).
 */
public class IceTentBlockEntity extends BlockEntity {
    public static final int DEFAULT_COLOR = 0xB83232; // Festive winter crimson

    private int dyeColor = DEFAULT_COLOR;
    private boolean packing = false;

    public IceTentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICE_TENT.get(), pos, state);
    }

    public int getDyeColor() {
        return dyeColor;
    }

    public void setDyeColor(int rgb) {
        this.dyeColor = rgb & 0xFFFFFF;
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState st = getBlockState();
            level.sendBlockUpdated(worldPosition, st, st, Block.UPDATE_ALL);
        }
    }

    public boolean isPacking() {
        return packing;
    }

    public void setPacking(boolean packing) {
        this.packing = packing;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("dyeColor", dyeColor);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dyeColor = tag.contains("dyeColor") ? (tag.getInt("dyeColor") & 0xFFFFFF) : DEFAULT_COLOR;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
