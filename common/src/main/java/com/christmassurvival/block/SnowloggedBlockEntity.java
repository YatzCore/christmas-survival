package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the exact preserved plant/flower/fern/fence BlockState inside a {@link SnowloggedBlock}.
 */
public class SnowloggedBlockEntity extends BlockEntity {
    private BlockState containedState = Blocks.SHORT_GRASS.defaultBlockState();

    public SnowloggedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SNOWLOGGED.get(), pos, state);
    }

    public BlockState getContainedState() {
        return containedState;
    }

    public void setContainedState(BlockState state) {
        this.containedState = state != null ? state : Blocks.SHORT_GRASS.defaultBlockState();
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Contained", NbtUtils.writeBlockState(containedState));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Contained")) {
            BlockState parsed = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("Contained"));
            if (!parsed.isAir() && !(parsed.getBlock() instanceof SnowloggedBlock)) {
                this.containedState = parsed;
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
