package com.christmassurvival.client;

import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.network.SyncLightGroupsPayload;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client copy of the garland controller groups the server sent (no password hashes). */
public final class LightGroupsClient {
    private LightGroupsClient() {}

    private static final Map<UUID, LightGroup> GROUPS = new HashMap<>();

    @Nullable
    public static LightGroup get(@Nullable UUID id) {
        return id == null ? null : GROUPS.get(id);
    }

    public static void apply(SyncLightGroupsPayload payload) {
        if (payload.replaceAll()) GROUPS.clear();
        for (CompoundTag t : payload.groups()) {
            if (t == null) continue;
            LightGroup g = LightGroup.load(t);
            GROUPS.put(g.id, g);
        }
    }

    /** Live preview while the controller screen is being edited. */
    public static void preview(LightGroup group) {
        GROUPS.put(group.id, group);
    }

    public static void clear() {
        GROUPS.clear();
    }
}
