package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.thermal.AirTemperature;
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

/** The reading of a placed thermometer: taken every two seconds, sent to clients when the whole degree changes. */
public class ThermometerBlockEntity extends BlockEntity {
    private float c = Float.NaN;
    /** The air's temperature the reading is creeping toward. */
    private float air = Float.NaN;
    private AirTemperature.Source source = AirTemperature.Source.OUTSIDE;
    /** Client-side: the reading as drawn, easing toward the synced one (see {@link #ease}). */
    public float shownC = Float.NaN;
    private long shownAt;

    /** Client-side: moves {@link #shownC} toward the reading, smoothly and the same at any frame rate. */
    public float ease() {
        long now = System.nanoTime();
        float dt = shownAt == 0L ? 1f : Math.min(1f, (now - shownAt) / 1e9f);
        shownAt = now;
        shownC = Float.isNaN(shownC) ? c : shownC + (c - shownC) * (1f - (float) Math.exp(-dt / 0.8f));
        return shownC;
    }

    public ThermometerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.THERMOMETER.get(), pos, state);
    }

    public float c() {
        return c;
    }

    public float air() {
        return air;
    }

    public AirTemperature.Source source() {
        return source;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ThermometerBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || (sl.getGameTime() + (pos.asLong() & 31L)) % 40L != 0L) return;
        AirTemperature.Reading r = AirTemperature.at(sl, pos);
        float next = AirTemperature.lag(be.c, r.c(), 2f);
        // tell clients each time the shown degree or the direction it is heading changes
        boolean changed = Float.isNaN(be.c) || Math.round(next) != Math.round(be.c) || r.source() != be.source
                || Float.isNaN(be.air) || Integer.signum(Math.round(r.c() - next)) != Integer.signum(Math.round(be.air - be.c));
        be.c = next;
        be.air = r.c();
        be.source = r.source();
        if (changed) {
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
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
        if (!Float.isNaN(c)) tag.putFloat("c", c);
        if (!Float.isNaN(air)) tag.putFloat("air", air);
        tag.putString("source", source.name());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        c = tag.contains("c") ? tag.getFloat("c") : Float.NaN;
        air = tag.contains("air") ? tag.getFloat("air") : c;
        try {
            source = AirTemperature.Source.valueOf(tag.getString("source"));
        } catch (IllegalArgumentException e) {
            source = AirTemperature.Source.OUTSIDE;
        }
    }
}
