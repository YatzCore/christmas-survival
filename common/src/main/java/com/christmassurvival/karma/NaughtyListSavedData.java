package com.christmassurvival.karma;

import com.christmassurvival.season.ColdClimate;
import com.christmassurvival.season.SnowRules;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NaughtyListSavedData extends SavedData {
    private static final String DATA_NAME = "christmassurvival_data";
    /** {@link #getPreludeStage()} once winter has arrived. */
    public static final int PRELUDE_DONE = 99;
    public static final float MAX_WORLD_SNOW_DEPTH = 4.2f;

    private final Map<UUID, PlayerKarmaRecord> records = new HashMap<>();
    private WinterWeatherPhase winterPhase = WinterWeatherPhase.LIGHT_SNOW;
    private int phaseTotalDuration = 20 * 60 * 7;
    private int phaseTicksRemaining = 20 * 60 * 7;
    private long lastBlizzardDay = -1L;
    /**
     * Game time the first snow falls in this world. -1: not set yet (a new world: set on the first tick, a few days
     * ahead); 0: winter has been here all along (a world saved before there was a late-autumn prelude).
     */
    private long winterArrivalTime = -1L;
    /** How far the prelude's announcements have got (see ChristmasSeasonManager), so none repeats after a reload. */
    private int preludeStage = 0;
    /** Hard winter survival in this world (see /christmas hardmode). */
    private boolean hardMode = false;
    /** Maslenitsa Grand Spring Thaw active: holds back winter weather & snow until turned off. */
    private boolean springThawed = false;

    /**
     * Global Overworld winter snow cover depth [0.0 .. 4.2]:
     * - 0.0 = bare ground
     * - 0.1..0.9 = organic wind-swept patches across the entire world
     * - 1.0..1.3 = continuous 1-2 layer winter blanket everywhere
     * - 1.4..2.4 = heavy snow blanket (2-4 layers)
     * - 2.5..4.2 = deep blizzard drifts (4-8+ layers, banked against walls/doors)
     */
    private float worldSnowDepth = 0.0f;

    /**
     * Compact per-chunk synced snow epoch (0..45, representing round(worldSnowDepth * 10)).
     * Lets unloaded or far-away chunks catch up seamlessly when sent to clients or swept
     * across Render Distance, preventing chunk-border squares at near-zero CPU & memory cost.
     */
    private final Map<Long, Byte> chunkSnowEpochs = new HashMap<>();

    /** Cold accumulation per temperature band (see ColdClimate); null until first load/seed. */
    private float[] coldBands = null;
    private final float[] driftWind = {1.0f, 0.0f};
    /** Bump when the ice engine expands to new surface types so old worlds re-check settled chunks once. */
    public static final int CURRENT_ICE_FORMAT_VERSION = 2;

    /** Per-chunk ice epoch 0..201, stored unsigned. */
    private final Map<Long, Byte> chunkIceEpochs = new HashMap<>();
    private int iceFormatVersion = CURRENT_ICE_FORMAT_VERSION;

    public static final Factory<NaughtyListSavedData> FACTORY = new Factory<>(
            NaughtyListSavedData::new,
            NaughtyListSavedData::load,
            null
    );

    public static NaughtyListSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public PlayerKarmaRecord getOrCreate(UUID playerId) {
        return records.computeIfAbsent(playerId, id -> {
            setDirty();
            return new PlayerKarmaRecord();
        });
    }

    public long getWinterArrivalTime() {
        return winterArrivalTime;
    }

    public void setWinterArrivalTime(long gameTime) {
        this.winterArrivalTime = gameTime;
        setDirty();
    }

    public boolean isHardMode() {
        return hardMode;
    }

    public void setHardMode(boolean on) {
        this.hardMode = on;
        setDirty();
    }

    public boolean isSpringThawed() {
        return springThawed;
    }

    public void setSpringThawed(boolean thawed) {
        this.springThawed = thawed;
        setDirty();
    }

    public int getPreludeStage() {
        return preludeStage;
    }

    public void setPreludeStage(int stage) {
        this.preludeStage = stage;
        setDirty();
    }

    public WinterWeatherPhase getWinterPhase() {
        return winterPhase;
    }

    public void setWinterPhase(WinterWeatherPhase phase, int durationTicks) {
        this.winterPhase = phase != null ? phase : WinterWeatherPhase.LIGHT_SNOW;
        this.phaseTotalDuration = Math.max(20, durationTicks);
        this.phaseTicksRemaining = this.phaseTotalDuration;
        setDirty();
    }

    public int getPhaseTotalDuration() {
        return Math.max(20, phaseTotalDuration);
    }

    public int getPhaseTicksRemaining() {
        return phaseTicksRemaining;
    }

    public void setPhaseTicksRemaining(int ticks) {
        this.phaseTicksRemaining = Math.max(0, ticks);
        setDirty();
    }

    /** Normalized progress [0.0 .. 1.0] through the current weather phase. */
    public float getPhaseProgress() {
        int total = getPhaseTotalDuration();
        float elapsed = total - Math.min(total, phaseTicksRemaining);
        return Math.max(0.0f, Math.min(1.0f, elapsed / (float) total));
    }

    public long getLastBlizzardDay() {
        return lastBlizzardDay;
    }

    public void setLastBlizzardDay(long day) {
        this.lastBlizzardDay = day;
        setDirty();
    }

    public float getWorldSnowDepth() {
        return worldSnowDepth;
    }

    public void setWorldSnowDepth(float depth) {
        float clamped = Math.max(0.0f, Math.min(MAX_WORLD_SNOW_DEPTH, depth));
        if (Math.abs(clamped - this.worldSnowDepth) > 0.0001f) {
            this.worldSnowDepth = clamped;
            setDirty();
        }
    }

    public int getTargetSnowEpoch() {
        // Revision offset 150 (v3: wind-shaped snow field) fits an unsigned byte; chunks stamped by older
        // revisions (1..45, 101..145) re-evaluate once toward the field on catch-up
        return SnowRules.targetSnowEpoch(worldSnowDepth);
    }

    public int getChunkSnowEpoch(ChunkPos pos) {
        return getChunkSnowEpoch(pos.toLong());
    }

    public int getChunkSnowEpoch(long chunkKey) {
        Byte val = chunkSnowEpochs.get(chunkKey);
        return val != null ? (val & 0xFF) : 0;
    }

    public void setChunkSnowEpoch(ChunkPos pos, int epoch) {
        setChunkSnowEpoch(pos.toLong(), epoch);
    }

    public void setChunkSnowEpoch(long chunkKey, int epoch) {
        int clamped = Math.max(0, Math.min(255, epoch));
        if (clamped == 0) {
            if (chunkSnowEpochs.remove(chunkKey) != null) {
                setDirty();
            }
        } else {
            Byte prev = chunkSnowEpochs.put(chunkKey, (byte) clamped);
            if (prev == null || (prev & 0xFF) != clamped) {
                setDirty();
            }
        }
    }

    /** Live band array (caller must call setDirty() after mutating). */
    public float[] getColdBands() {
        if (coldBands == null) {
            coldBands = ColdClimate.seedBands(worldSnowDepth);
            setDirty();
        }
        return coldBands;
    }

    /** Live drift wind {x, z} (caller must call setDirty() after mutating). */
    public float[] getDriftWind() {
        return driftWind;
    }

    public int getChunkIceEpoch(long key) {
        Byte val = chunkIceEpochs.get(key);
        return val != null ? (val & 0xFF) : 0;
    }

    public void setChunkIceEpoch(long key, int epoch) {
        int clamped = Math.max(0, Math.min(255, epoch));
        if (clamped == 0) {
            if (chunkIceEpochs.remove(key) != null) {
                setDirty();
            }
        } else {
            Byte prev = chunkIceEpochs.put(key, (byte) clamped);
            if (prev == null || (prev & 0xFF) != clamped) {
                setDirty();
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag playersTag = new CompoundTag();
        for (Map.Entry<UUID, PlayerKarmaRecord> entry : records.entrySet()) {
            playersTag.put(entry.getKey().toString(), entry.getValue().save());
        }
        tag.put("players", playersTag);
        tag.putString("winterPhase", winterPhase.getId());
        tag.putInt("phaseTotalDuration", phaseTotalDuration);
        tag.putInt("phaseTicksRemaining", phaseTicksRemaining);
        tag.putLong("lastBlizzardDay", lastBlizzardDay);
        tag.putLong("winterArrivalTime", winterArrivalTime);
        tag.putInt("preludeStage", preludeStage);
        tag.putBoolean("hardMode", hardMode);
        if (springThawed) tag.putBoolean("springThawed", true);
        tag.putFloat("worldSnowDepth", worldSnowDepth);

        int count = chunkSnowEpochs.size();
        if (count > 0) {
            long[] keys = new long[count];
            byte[] vals = new byte[count];
            int idx = 0;
            for (Map.Entry<Long, Byte> entry : chunkSnowEpochs.entrySet()) {
                keys[idx] = entry.getKey();
                vals[idx] = entry.getValue();
                idx++;
            }
            tag.putLongArray("snowChunkKeys", keys);
            tag.putByteArray("snowChunkEpochs", vals);
        }

        if (coldBands != null) {
            int[] bits = new int[coldBands.length];
            for (int i = 0; i < bits.length; i++) {
                bits[i] = Float.floatToIntBits(coldBands[i]);
            }
            tag.putIntArray("coldBands", bits);
        }
        tag.putFloat("driftWindX", driftWind[0]);
        tag.putFloat("driftWindZ", driftWind[1]);

        tag.putInt("iceFormatVersion", iceFormatVersion);
        int iceCount = chunkIceEpochs.size();
        if (iceCount > 0) {
            long[] keys = new long[iceCount];
            byte[] vals = new byte[iceCount];
            int idx = 0;
            for (Map.Entry<Long, Byte> entry : chunkIceEpochs.entrySet()) {
                keys[idx] = entry.getKey();
                vals[idx] = entry.getValue();
                idx++;
            }
            tag.putLongArray("iceChunkKeys", keys);
            tag.putByteArray("iceChunkEpochs", vals);
        }
        return tag;
    }

    public static NaughtyListSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        NaughtyListSavedData data = new NaughtyListSavedData();
        CompoundTag playersTag = tag.getCompound("players");
        for (String key : playersTag.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                data.records.put(uuid, PlayerKarmaRecord.load(playersTag.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (tag.contains("winterPhase")) {
            data.winterPhase = WinterWeatherPhase.byId(tag.getString("winterPhase"));
        }
        if (tag.contains("phaseTicksRemaining")) {
            data.phaseTicksRemaining = Math.max(20, tag.getInt("phaseTicksRemaining"));
        }
        if (tag.contains("phaseTotalDuration")) {
            data.phaseTotalDuration = Math.max(data.phaseTicksRemaining, tag.getInt("phaseTotalDuration"));
        } else {
            data.phaseTotalDuration = Math.max(20 * 60 * 5, data.phaseTicksRemaining);
        }
        if (tag.contains("lastBlizzardDay")) {
            data.lastBlizzardDay = tag.getLong("lastBlizzardDay");
        }
        data.hardMode = tag.getBoolean("hardMode");
        data.springThawed = tag.getBoolean("springThawed");
        if (tag.contains("winterArrivalTime")) {
            data.winterArrivalTime = tag.getLong("winterArrivalTime");
            data.preludeStage = tag.getInt("preludeStage");
        } else {
            data.winterArrivalTime = 0L;          // saved before the prelude existed: winter is already here
            data.preludeStage = PRELUDE_DONE;
        }
        if (tag.contains("worldSnowDepth")) {
            data.worldSnowDepth = Math.max(0.0f, Math.min(MAX_WORLD_SNOW_DEPTH, tag.getFloat("worldSnowDepth")));
        }
        if (tag.contains("snowChunkKeys") && tag.contains("snowChunkEpochs")) {
            long[] keys = tag.getLongArray("snowChunkKeys");
            byte[] vals = tag.getByteArray("snowChunkEpochs");
            int len = Math.min(keys.length, vals.length);
            for (int i = 0; i < len; i++) {
                if (vals[i] != 0) {
                    data.chunkSnowEpochs.put(keys[i], vals[i]);
                }
            }
        }
        int[] bits = tag.contains("coldBands") ? tag.getIntArray("coldBands") : new int[0];
        if (bits.length == ColdClimate.BANDS) {
            float[] bands = new float[ColdClimate.BANDS];
            for (int i = 0; i < bands.length; i++) {
                float v = Float.intBitsToFloat(bits[i]);
                bands[i] = Float.isNaN(v) ? 0.0f : Math.max(0.0f, Math.min(ColdClimate.COLD_MAX, v));
            }
            data.coldBands = bands;
        } else {
            data.coldBands = ColdClimate.seedBands(data.worldSnowDepth);
        }
        if (tag.contains("driftWindX") && tag.contains("driftWindZ")) {
            float dx = tag.getFloat("driftWindX");
            float dz = tag.getFloat("driftWindZ");
            if (Float.isFinite(dx) && Float.isFinite(dz)) {
                data.driftWind[0] = dx;
                data.driftWind[1] = dz;
            }
        }
        int loadedIceFormat = tag.getInt("iceFormatVersion");
        boolean wakeOldIce = loadedIceFormat < CURRENT_ICE_FORMAT_VERSION;
        data.iceFormatVersion = CURRENT_ICE_FORMAT_VERSION;
        if (tag.contains("iceChunkKeys") && tag.contains("iceChunkEpochs")) {
            long[] keys = tag.getLongArray("iceChunkKeys");
            byte[] vals = tag.getByteArray("iceChunkEpochs");
            int len = Math.min(keys.length, vals.length);
            for (int i = 0; i < len; i++) {
                if (vals[i] != 0) {
                    byte epoch = wakeOldIce ? (byte) com.christmassurvival.season.SnowRules.ICE_EPOCH_WAKE : vals[i];
                    data.chunkIceEpochs.put(keys[i], epoch);
                }
            }
        }
        if (wakeOldIce && !data.chunkIceEpochs.isEmpty()) {
            data.setDirty();
        }
        return data;
    }
}
