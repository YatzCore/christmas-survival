package com.christmassurvival.lights;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-side index of loaded linked light blocks, per controller group. */
public final class LightMembers {
    private LightMembers() {}

    private static final Map<UUID, Set<GlobalPos>> MEMBERS = new HashMap<>();

    /** First server tick of a loaded block entity: index it and bring its power in line with its group. */
    public static void onLoaded(ServerLevel level, BlockPos pos, @Nullable UUID group) {
        if (group != null) MEMBERS.computeIfAbsent(group, k -> new HashSet<>()).add(GlobalPos.of(level.dimension(), pos.immutable()));
        LightApplier.applyMember(level, pos);
    }

    /**
     * Queues {@link #onLoaded} for the next server task run: chunk loading is no place to change blocks, and
     * block entities in chunks outside simulation distance never tick, so the first tick cannot be used.
     */
    public static void queueLoad(ServerLevel level, net.minecraft.world.level.block.entity.BlockEntity be) {
        net.minecraft.server.MinecraftServer server = level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
            if (!be.isRemoved() && be.getLevel() == level && be instanceof com.christmassurvival.block.LinkableLights l) {
                onLoaded(level, be.getBlockPos(), l.lightGroup());
            }
        }));
    }

    public static void move(ServerLevel level, BlockPos pos, @Nullable UUID from, @Nullable UUID to) {
        GlobalPos gp = GlobalPos.of(level.dimension(), pos.immutable());
        if (from != null) {
            Set<GlobalPos> set = MEMBERS.get(from);
            if (set != null) {
                set.remove(gp);
                if (set.isEmpty()) MEMBERS.remove(from);
            }
        }
        if (to != null) MEMBERS.computeIfAbsent(to, k -> new HashSet<>()).add(gp);
    }

    public static Set<GlobalPos> of(UUID group) {
        Set<GlobalPos> set = MEMBERS.get(group);
        return set == null ? Set.of() : Set.copyOf(set);
    }

    public static void clear() {
        MEMBERS.clear();
    }
}
