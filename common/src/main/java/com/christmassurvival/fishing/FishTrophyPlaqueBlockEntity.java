package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores a mounted fish ItemStack (including its {@link FishCatchData} weight, trophy badge, and angler name)
 * on a wall-mounted {@link FishTrophyPlaqueBlock}.
 */
public class FishTrophyPlaqueBlockEntity extends BlockEntity {
    private ItemStack mountedFish = ItemStack.EMPTY;

    public FishTrophyPlaqueBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FISH_TROPHY_PLAQUE.get(), pos, state);
    }

    public ItemStack getMountedFish() {
        return mountedFish;
    }

    public boolean hasFish() {
        return !mountedFish.isEmpty();
    }

    public void setMountedFish(ItemStack stack) {
        this.mountedFish = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState st = getBlockState();
            level.sendBlockUpdated(worldPosition, st, st, Block.UPDATE_ALL);
        }
    }

    public ItemStack removeFish() {
        ItemStack out = mountedFish;
        setMountedFish(ItemStack.EMPTY);
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!mountedFish.isEmpty()) {
            tag.put("fish", mountedFish.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("fish")) {
            mountedFish = ItemStack.parseOptional(registries, tag.getCompound("fish"));
        } else {
            mountedFish = ItemStack.EMPTY;
        }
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
