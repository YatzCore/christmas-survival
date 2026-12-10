package com.christmassurvival.lights;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All garland controller groups of a world, stored with the overworld. */
public class LightGroupsSavedData extends SavedData {
    private static final String DATA_NAME = "christmassurvival_light_groups";
    /** Ticks a player must wait after a wrong password (3 s). */
    public static final long WRONG_PASSWORD_COOLDOWN = 60L;

    private final Map<UUID, LightGroup> groups = new HashMap<>();
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();

    public static final Factory<LightGroupsSavedData> FACTORY = new Factory<>(
            LightGroupsSavedData::new, LightGroupsSavedData::load, null);

    public static LightGroupsSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public LightGroup getOrCreate(UUID id) {
        return groups.computeIfAbsent(id, k -> {
            LightGroup g = new LightGroup(k);
            g.name = "Lights #" + (groups.size() + 1);
            setDirty();
            return g;
        });
    }

    @Nullable
    public LightGroup get(@Nullable UUID id) {
        return id == null ? null : groups.get(id);
    }

    public void put(LightGroup group) {
        groups.put(group.id, group);
        setDirty();
    }

    public Collection<LightGroup> all() {
        return groups.values();
    }

    /** True when the attempt matches; refuses everything during a player's cooldown after a miss. */
    public boolean checkPassword(UUID groupId, UUID player, String attempt, long gameTime) {
        LightGroup g = groups.get(groupId);
        if (g == null || g.passwordHash == null || g.salt == null) return true;
        Long until = cooldownUntil.get(player);
        if (until != null && gameTime < until) return false;
        boolean ok = attempt != null && LightPassword.matches(attempt, g.salt, g.passwordHash);
        if (!ok) cooldownUntil.put(player, gameTime + WRONG_PASSWORD_COOLDOWN);
        return ok;
    }

    public boolean onCooldown(UUID player, long gameTime) {
        Long until = cooldownUntil.get(player);
        return until != null && gameTime < until;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (LightGroup g : groups.values()) list.add(g.save(true));
        tag.put("groups", list);
        return tag;
    }

    public static LightGroupsSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        LightGroupsSavedData data = new LightGroupsSavedData();
        ListTag list = tag.getList("groups", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            LightGroup g = LightGroup.load(list.getCompound(i));
            data.groups.put(g.id, g);
        }
        return data;
    }
}
