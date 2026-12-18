package com.christmassurvival.client;

import com.christmassurvival.block.BrassGramophoneBlock;
import com.christmassurvival.block.BrassGramophoneBlockEntity;
import com.christmassurvival.mixin.LevelRendererAccessor;
import com.christmassurvival.music.MusicTrack;
import com.christmassurvival.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client positional audio manager for Brass Gramophone playback, cleanly stopping audio the instant
 * a roll is ejected, finishes, or the gramophone block is removed/unloaded, and suppressing vanilla
 * background music while a gramophone roll or jukebox record is playing.
 */
public final class GramophoneSoundInstance extends AbstractTickableSoundInstance {
    private static final Map<BlockPos, GramophoneSoundInstance> ACTIVE = new ConcurrentHashMap<>();

    private final BlockPos pos;
    private int ageTicks = 0;

    private GramophoneSoundInstance(SoundEvent event, BlockPos pos, RandomSource random) {
        super(event, SoundSource.RECORDS, random);
        this.pos = pos.immutable();
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.6;
        this.z = pos.getZ() + 0.5;
        this.volume = 1.0f;
        this.pitch = 1.0f;
        this.looping = false;
        this.attenuation = Attenuation.LINEAR;
    }

    @Override
    public void tick() {
        ageTicks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getBlockEntity(pos) instanceof BrassGramophoneBlockEntity)) {
            this.stop();
            ACTIVE.remove(pos, this);
            return;
        }
        BlockState state = mc.level.getBlockState(pos);
        if (state.getBlock() instanceof BrassGramophoneBlock && !state.getValue(BrassGramophoneBlock.PLAYING)) {
            this.stop();
            ACTIVE.remove(pos, this);
            return;
        }
        if (ageTicks > 10 && !mc.getSoundManager().isActive(this)) {
            this.stop();
            ACTIVE.remove(pos, this);
        }
    }

    public static void play(BlockPos pos, MusicTrack track) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getBlockEntity(pos) instanceof BrassGramophoneBlockEntity)) {
            return;
        }
        stopAt(pos);
        SoundEvent event = ModSounds.forTrack(track);
        if (event == null) return;
        // Silence any currently playing vanilla background music immediately (same as vanilla Jukebox)
        mc.getMusicManager().stopPlaying();
        GramophoneSoundInstance inst = new GramophoneSoundInstance(event, pos, mc.level.random);
        ACTIVE.put(pos.immutable(), inst);
        mc.getSoundManager().play(inst);
    }

    public static void stopAt(BlockPos pos) {
        GramophoneSoundInstance prev = ACTIVE.remove(pos);
        if (prev != null) {
            prev.stop();
            Minecraft.getInstance().getSoundManager().stop(prev);
        }
    }

    public static void clearAll() {
        for (GramophoneSoundInstance inst : ACTIVE.values()) {
            inst.stop();
            Minecraft.getInstance().getSoundManager().stop(inst);
        }
        ACTIVE.clear();
    }

    /** True while any Brass Gramophone roll or vanilla Jukebox record is actively playing. */
    public static boolean isRecordOrGramophonePlaying(Minecraft mc) {
        if (mc == null || mc.level == null) return false;
        boolean gramophoneActive = false;
        Iterator<Map.Entry<BlockPos, GramophoneSoundInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            GramophoneSoundInstance inst = it.next().getValue();
            if (inst.isStopped() || (inst.ageTicks > 10 && !mc.getSoundManager().isActive(inst))) {
                it.remove();
            } else {
                gramophoneActive = true;
            }
        }
        if (gramophoneActive) return true;
        if (mc.levelRenderer instanceof LevelRendererAccessor accessor) {
            for (SoundInstance jukeboxSound : accessor.christmassurvival$getPlayingJukeboxSongs().values()) {
                if (jukeboxSound != null && mc.getSoundManager().isActive(jukeboxSound)) {
                    return true;
                }
            }
        }
        return false;
    }
}
