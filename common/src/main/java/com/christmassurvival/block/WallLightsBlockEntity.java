package com.christmassurvival.block;

import com.christmassurvival.lights.LightMembers;
import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class WallLightsBlockEntity extends BlockEntity implements LinkableLights {
    @Nullable
    private UUID group;
    private int chaseIndex;

    public WallLightsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WALL_LIGHTS.get(), pos, state);
    }

    @Nullable
    @Override
    public UUID lightGroup() {
        return group;
    }

    @Override
    public int chaseIndex() {
        return chaseIndex;
    }

    @Override
    public void setLightLink(@Nullable UUID group, int chaseIndex) {
        UUID old = this.group;
        this.group = group;
        this.chaseIndex = Math.max(0, chaseIndex);
        setChanged();
        if (level instanceof ServerLevel sl) {
            LightMembers.move(sl, worldPosition, old, group);
            BlockState state = getBlockState();
            sl.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Loaded or placed: register with the group and apply its power, once the chunk is in place. */
    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel sl) LightMembers.queueLoad(sl, this);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl) LightMembers.move(sl, worldPosition, group, null);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // always non-empty: clients skip empty block entity updates, which would hide an unlink
        tag.putBoolean("linked", group != null);
        if (group != null) {
            tag.putUUID("light_group", group);
            tag.putInt("chase", chaseIndex);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        group = tag.hasUUID("light_group") ? tag.getUUID("light_group") : null;
        chaseIndex = tag.getInt("chase");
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
