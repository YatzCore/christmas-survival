package com.christmassurvival.block;

import com.christmassurvival.lights.LightShowOverride;
import com.christmassurvival.music.MusicBeatShow;
import com.christmassurvival.music.MusicTrack;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tile entity for the Brass Gramophone: tracks inserted Music Roll, linkable Garland group ID,
 * active beat ticks, and triggers synchronized tree/garland/antler light shows.
 */
public class BrassGramophoneBlockEntity extends BlockEntity implements LinkableLights {
    @Nullable
    private UUID lightGroup;
    @Nullable
    private MusicTrack activeTrack;
    private int playTicks = 0;

    public BrassGramophoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRASS_GRAMOPHONE.get(), pos, state);
    }

    @Override
    @Nullable
    public UUID lightGroup() {
        return lightGroup;
    }

    @Override
    public int chaseIndex() {
        return 0;
    }

    @Override
    public void setLightLink(@Nullable UUID id, int chaseIndex) {
        this.lightGroup = id;
        setChanged();
        if (level instanceof ServerLevel sl && activeTrack != null) {
            int remaining = Math.max(1, activeTrack.durationTicks() - playTicks);
            LightShowOverride.startMusicShow(sl, lightGroup, worldPosition, activeTrack, remaining);
        }
    }

    @Nullable
    public MusicTrack activeTrack() {
        return activeTrack;
    }

    public boolean isPlaying() {
        return activeTrack != null;
    }

    /** Inserts and starts a new roll, returning any previously inserted roll stack. */
    public ItemStack insertAndPlay(MusicTrack track) {
        ItemStack previous = ejectItemOnly();
        this.activeTrack = track;
        this.playTicks = 0;
        if (level instanceof ServerLevel sl) {
            updatePlayingState(sl, true);
            for (BlockPos target : findSyncTargets(sl)) {
                LightShowOverride.startMusicShow(sl, lightGroup, target, track, track.durationTicks());
            }
        }
        setChanged();
        return previous;
    }

    /** Ejects the active roll cleanly and stops audio + synchronized light shows. */
    public ItemStack stopAndEject() {
        ItemStack previous = ejectItemOnly();
        this.activeTrack = null;
        this.playTicks = 0;
        if (level instanceof ServerLevel sl) {
            updatePlayingState(sl, false);
            LightShowOverride.stopMusicShow(sl, lightGroup, worldPosition);
        }
        setChanged();
        return previous;
    }

    private ItemStack ejectItemOnly() {
        if (activeTrack == null) return ItemStack.EMPTY;
        var sup = ModItems.musicRoll(activeTrack);
        return sup != null ? new ItemStack(sup.get()) : ItemStack.EMPTY;
    }

    private void updatePlayingState(ServerLevel sl, boolean playing) {
        BlockState cur = getBlockState();
        if (cur.getBlock() instanceof BrassGramophoneBlock && cur.getValue(BrassGramophoneBlock.PLAYING) != playing) {
            sl.setBlock(worldPosition, cur.setValue(BrassGramophoneBlock.PLAYING, playing), Block.UPDATE_ALL);
        }
    }

    /** Resolves sync targets: linked group or nearby unlinked Christmas trees within 12 blocks. */
    private List<BlockPos> findSyncTargets(ServerLevel sl) {
        if (lightGroup != null) {
            return List.of(worldPosition);
        }
        List<BlockPos> targets = new ArrayList<>();
        targets.add(worldPosition);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int dy = -4; dy <= 6; dy++) {
                    cursor.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    if (sl.getBlockEntity(cursor) instanceof ChristmasTreeBlockEntity tree && tree.lightGroup() == null) {
                        targets.add(cursor.immutable());
                    }
                }
            }
        }
        return targets;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BrassGramophoneBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || be.activeTrack == null) return;
        be.playTicks++;
        float prevBeat = MusicBeatShow.beatPosition(be.activeTrack, be.playTicks - 1);
        float nowBeat = MusicBeatShow.beatPosition(be.activeTrack, be.playTicks);
        if ((int) Math.floor(nowBeat) > (int) Math.floor(prevBeat)) {
            double hue = ((int) Math.floor(nowBeat) % 12) / 12.0;
            sl.sendParticles(ParticleTypes.NOTE,
                    pos.getX() + 0.5, pos.getY() + 1.12, pos.getZ() + 0.5,
                    1, hue, 0.0, 0.0, 1.0);
        }
        if (be.playTicks >= be.activeTrack.durationTicks()) {
            ItemStack finished = be.stopAndEject();
            if (!finished.isEmpty()) {
                Block.popResource(sl, pos.above(), finished);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel sl && activeTrack != null) {
            LightShowOverride.stopMusicShow(sl, lightGroup, worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (lightGroup != null) tag.putUUID("LightGroup", lightGroup);
        if (activeTrack != null) {
            tag.putString("Track", activeTrack.id());
            tag.putInt("PlayTicks", playTicks);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lightGroup = tag.hasUUID("LightGroup") ? tag.getUUID("LightGroup") : null;
        if (tag.contains("Track")) {
            activeTrack = MusicTrack.byId(tag.getString("Track"));
            playTicks = Math.max(0, tag.getInt("PlayTicks"));
        } else {
            activeTrack = null;
            playTicks = 0;
        }
    }
}
