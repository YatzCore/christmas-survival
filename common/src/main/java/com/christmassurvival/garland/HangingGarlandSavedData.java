package com.christmassurvival.garland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-dimension SavedData storing all draped holiday strand spans, clipped ornaments, and light links. */
public class HangingGarlandSavedData extends SavedData {
    private static final String DATA_NAME = "christmassurvival_garlands";

    private final Map<UUID, GarlandSpan> spans = new HashMap<>();
    private final Map<BlockPos, Set<UUID>> byAnchor = new HashMap<>();

    public static final Factory<HangingGarlandSavedData> FACTORY = new Factory<>(
            HangingGarlandSavedData::new, HangingGarlandSavedData::load, null);

    public static HangingGarlandSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Collection<GarlandSpan> all() {
        return List.copyOf(spans.values());
    }

    @Nullable
    public GarlandSpan get(@Nullable UUID id) {
        return id == null ? null : spans.get(id);
    }

    public List<GarlandSpan> atAnchor(BlockPos pos) {
        Set<UUID> ids = byAnchor.get(pos);
        if (ids == null || ids.isEmpty()) return List.of();
        List<GarlandSpan> out = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            GarlandSpan span = spans.get(id);
            if (span != null) out.add(span);
        }
        return out;
    }

    public void put(GarlandSpan span) {
        spans.put(span.id, span);
        byAnchor.computeIfAbsent(span.posA, p -> new HashSet<>()).add(span.id);
        byAnchor.computeIfAbsent(span.posB, p -> new HashSet<>()).add(span.id);
        setDirty();
    }

    @Nullable
    public GarlandSpan remove(UUID id) {
        GarlandSpan removed = spans.remove(id);
        if (removed != null) {
            unlinkAnchor(removed.posA, id);
            unlinkAnchor(removed.posB, id);
            setDirty();
        }
        return removed;
    }

    private void unlinkAnchor(BlockPos pos, UUID id) {
        Set<UUID> set = byAnchor.get(pos);
        if (set != null) {
            set.remove(id);
            if (set.isEmpty()) byAnchor.remove(pos);
        }
    }

    public static HangingGarlandSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        HangingGarlandSavedData data = new HangingGarlandSavedData();
        ListTag list = tag.getList("spans", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            data.put(GarlandSpan.load(list.getCompound(i)));
        }
        data.setDirty(false);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (GarlandSpan span : spans.values()) {
            list.add(span.save());
        }
        tag.put("spans", list);
        return tag;
    }
}
