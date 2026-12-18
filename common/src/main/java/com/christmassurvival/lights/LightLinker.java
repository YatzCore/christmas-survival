package com.christmassurvival.lights;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.LightPower;
import com.christmassurvival.block.LinkableLights;
import com.christmassurvival.block.WallLightsBlock;
import com.christmassurvival.block.WallLightsBlockEntity;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.item.GarlandControllerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/** Links garland runs and trees to a controller group. */
public final class LightLinker {
    private LightLinker() {}

    /** Longest run one click takes over; keeps a runaway walk bounded. */
    public static final int MAX_RUN = 512;

    public enum LinkResult { LINKED, UNLINKED, NEEDS_PASSWORD, WRONG_PASSWORD, NOT_A_LIGHT }

    /**
     * Orders a connected chain end to end. The walk first follows each node's first-listed ("left")
     * neighbour to find an end; a closed loop (no end) starts at {@code start}.
     */
    public static List<Long> orderChain(long start, Function<Long, List<Long>> neighbours) {
        // the whole component, with each node's distinct neighbours
        Set<Long> component = new LinkedHashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(start);
        component.add(start);
        boolean hasEnd = false;
        while (!queue.isEmpty() && component.size() < MAX_RUN) {
            long cur = queue.poll();
            List<Long> ns = distinct(cur, neighbours);
            if (ns.size() <= 1) hasEnd = true;
            for (long n : ns) {
                if (component.size() >= MAX_RUN) break;
                if (component.add(n)) queue.add(n);
            }
        }
        long first = start;
        if (hasEnd) {
            Set<Long> seen = new HashSet<>();
            seen.add(first);
            boolean moved = true;
            while (moved) {
                moved = false;
                for (long n : distinct(first, neighbours)) {
                    if (component.contains(n) && seen.add(n)) {
                        first = n;
                        moved = true;
                        break;
                    }
                }
            }
        }
        // depth-first from the end, following neighbours in listed order
        List<Long> order = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        Deque<Long> stack = new ArrayDeque<>();
        stack.push(first);
        while (!stack.isEmpty()) {
            long cur = stack.pop();
            if (!visited.add(cur)) continue;
            order.add(cur);
            List<Long> ns = distinct(cur, neighbours);
            for (int i = ns.size() - 1; i >= 0; i--) {
                long n = ns.get(i);
                if (component.contains(n) && !visited.contains(n)) stack.push(n);
            }
        }
        return order;
    }

    private static List<Long> distinct(long node, Function<Long, List<Long>> neighbours) {
        List<Long> raw = neighbours.apply(node);
        List<Long> out = new ArrayList<>();
        if (raw == null) return out;
        for (Long n : raw) {
            if (n != null && n != node && !out.contains(n)) out.add(n);
        }
        return out;
    }

    /** Every connected wall-lights block of the run containing {@code start}, end to end. */
    public static List<BlockPos> walkRun(Level level, BlockPos start) {
        if (!(level.getBlockState(start).getBlock() instanceof WallLightsBlock)) return List.of();
        List<Long> order = orderChain(start.asLong(), key -> strandNeighbours(level, BlockPos.of(key)));
        List<BlockPos> out = new ArrayList<>(order.size());
        for (long l : order) out.add(BlockPos.of(l));
        return out;
    }

    private static List<Long> strandNeighbours(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof WallLightsBlock block)) return List.of();
        List<Long> left = new ArrayList<>();
        List<Long> right = new ArrayList<>();
        for (Direction wall : Direction.Plane.HORIZONTAL) {
            if (!WallStrandBlock.hasFace(state, wall)) continue;
            addEdge(left, block, state, level, pos, wall, WallStrandBlock.leftDir(wall));
            addEdge(right, block, state, level, pos, wall, WallStrandBlock.rightDir(wall));
        }
        left.addAll(right); // left edges first, so the walk finds the left end
        return left;
    }

    private static void addEdge(List<Long> out, WallLightsBlock block, BlockState state, Level level, BlockPos pos,
                                Direction wall, Direction edge) {
        switch (block.getEdgeConnection(state, level, pos, wall, edge)) {
            case STRAIGHT -> out.add(pos.relative(edge).asLong());
            case OUTER_CORNER -> out.add(pos.relative(wall).relative(edge).asLong());
            default -> { } // inner corners stay in this block; NONE is an end
        }
    }

    /** The block whose block entity carries the link: a tree part resolves to its base. */
    public static BlockPos resolve(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChristmasTreePartBlock) {
            return pos.below(state.getValue(ChristmasTreePartBlock.OFFSET));
        }
        return pos;
    }

    /** The positions one click affects: a whole garland run, or one tree. */
    public static List<BlockPos> targetsOf(Level level, BlockPos clicked) {
        BlockPos pos = resolve(level, clicked);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ChristmasTreeBlockEntity) return List.of(pos);
        if (be instanceof WallLightsBlockEntity) return walkRun(level, pos);
        if (be instanceof LinkableLights) return List.of(pos);
        return List.of();
    }

    public static LinkResult toggle(ServerPlayer player, ItemStack controller, BlockPos target, @Nullable String password) {
        ServerLevel level = player.serverLevel();
        List<BlockPos> run = targetsOf(level, target);
        if (run.isEmpty()) return LinkResult.NOT_A_LIGHT;
        BlockPos anchor = resolve(level, target);
        if (!(level.getBlockEntity(anchor) instanceof LinkableLights anchorBe)) return LinkResult.NOT_A_LIGHT;

        UUID mine = GarlandControllerItem.ensureGroup(controller, level, player.getUUID());
        UUID current = anchorBe.lightGroup();
        LightGroupsSavedData data = LightGroupsSavedData.get(level.getServer());

        // Every locked group this click would touch needs its password: the run's other controllers, and
        // this controller's own group when the player is not its owner (a copied controller item).
        Set<UUID> locked = new HashSet<>();
        LightGroup own = data.get(mine);
        if (own != null && !own.mayManage(player.getUUID())) locked.add(mine);
        if (!mine.equals(current)) {
            for (BlockPos p : run) {
                if (level.getBlockEntity(p) instanceof LinkableLights be && be.lightGroup() != null && !mine.equals(be.lightGroup())) {
                    LightGroup other = data.get(be.lightGroup());
                    if (other != null && other.passwordHash != null) locked.add(other.id);
                }
            }
        }
        if (!locked.isEmpty()) {
            if (password == null) return LinkResult.NEEDS_PASSWORD;
            for (UUID g : locked) {
                if (!data.checkPassword(g, player.getUUID(), password, level.getGameTime())) return LinkResult.WRONG_PASSWORD;
            }
        }

        if (mine.equals(current)) {
            for (BlockPos p : run) {
                if (level.getBlockEntity(p) instanceof LinkableLights be && mine.equals(be.lightGroup())) link(level, p, null, 0);
            }
            recountMembers(level, mine);
            return LinkResult.UNLINKED;
        }
        Set<UUID> previous = new HashSet<>();
        for (int i = 0; i < run.size(); i++) {
            if (level.getBlockEntity(run.get(i)) instanceof LinkableLights be && be.lightGroup() != null) {
                previous.add(be.lightGroup());
            }
            link(level, run.get(i), mine, i);
        }
        previous.remove(mine);
        for (UUID g : previous) recountMembers(level, g);
        recountMembers(level, mine);
        return LinkResult.LINKED;
    }

    /** The group a merged run follows: the only group present, or null when none or several are. */
    @Nullable
    public static UUID adoptGroup(List<UUID> groupsInRun) {
        UUID found = null;
        for (UUID g : groupsInRun) {
            if (g == null) continue;
            if (found == null) found = g;
            else if (!found.equals(g)) return null;
        }
        return found;
    }

    /** A block joined or left a run: the run's blocks follow {@code group} again, renumbered. */
    public static void relinkRun(ServerLevel level, BlockPos anyMember, UUID group) {
        int index = 0;
        for (BlockPos p : walkRun(level, anyMember)) {
            if (level.getBlockEntity(p) instanceof LinkableLights be && (be.lightGroup() == null || group.equals(be.lightGroup()))) {
                link(level, p, group, index++);
            }
        }
        recountMembers(level, group);
    }

    private static void link(ServerLevel level, BlockPos pos, @Nullable UUID group, int index) {
        if (level.getBlockEntity(pos) instanceof LinkableLights be) {
            if (!Objects.equals(be.lightGroup(), group) || be.chaseIndex() != index) be.setLightLink(group, index);
            LightApplier.applyMember(level, pos);
        }
    }

    /** Counts loaded members (blocks + draped light spans) of a group, stores the count and tells every client. */
    public static void recountMembers(ServerLevel level, UUID group) {
        LightGroupsSavedData data = LightGroupsSavedData.get(level.getServer());
        LightGroup g = data.get(group);
        if (g == null) return;
        int count = com.christmassurvival.garland.GarlandManager.countSpansInGroup(level.getServer(), group);
        for (GlobalPos gp : LightMembers.of(group)) {
            ServerLevel l = level.getServer().getLevel(gp.dimension());
            if (l != null && l.isLoaded(gp.pos()) && l.getBlockEntity(gp.pos()) instanceof LinkableLights be
                    && group.equals(be.lightGroup())) count++;
        }
        if (g.memberCount != count) {
            g.memberCount = count;
            data.put(g);
            LightNetwork.broadcast(level.getServer(), g);
        }
    }

    /** Links/unlinks a connected chain of draped Christmas Lights spans (plus any adjacent wall lights). */
    public static LinkResult toggleDrapedSpan(ServerPlayer player, ItemStack controller, UUID spanId, @Nullable String password) {
        ServerLevel level = player.serverLevel();
        com.christmassurvival.garland.HangingGarlandSavedData spanData = com.christmassurvival.garland.HangingGarlandSavedData.get(level);
        com.christmassurvival.garland.GarlandSpan anchorSpan = spanData.get(spanId);
        if (anchorSpan == null || anchorSpan.kind != com.christmassurvival.garland.StrandKind.LIGHTS) {
            return LinkResult.NOT_A_LIGHT;
        }
        List<com.christmassurvival.garland.GarlandSpan> spans = com.christmassurvival.garland.GarlandManager.walkConnectedLightSpans(level, spanId);
        if (spans.isEmpty()) return LinkResult.NOT_A_LIGHT;

        List<BlockPos> adjBlocks = collectAdjacentWallLights(level, spans);
        UUID mine = GarlandControllerItem.ensureGroup(controller, level, player.getUUID());
        UUID current = anchorSpan.lightGroup;
        LightGroupsSavedData data = LightGroupsSavedData.get(level.getServer());

        Set<UUID> locked = new HashSet<>();
        LightGroup own = data.get(mine);
        if (own != null && !own.mayManage(player.getUUID())) locked.add(mine);
        if (!mine.equals(current)) {
            for (com.christmassurvival.garland.GarlandSpan s : spans) {
                if (s.lightGroup != null && !mine.equals(s.lightGroup)) {
                    LightGroup other = data.get(s.lightGroup);
                    if (other != null && other.passwordHash != null) locked.add(other.id);
                }
            }
            for (BlockPos p : adjBlocks) {
                if (level.getBlockEntity(p) instanceof LinkableLights be && be.lightGroup() != null && !mine.equals(be.lightGroup())) {
                    LightGroup other = data.get(be.lightGroup());
                    if (other != null && other.passwordHash != null) locked.add(other.id);
                }
            }
        }
        if (!locked.isEmpty()) {
            if (password == null) return LinkResult.NEEDS_PASSWORD;
            for (UUID g : locked) {
                if (!data.checkPassword(g, player.getUUID(), password, level.getGameTime())) return LinkResult.WRONG_PASSWORD;
            }
        }

        if (mine.equals(current)) {
            for (com.christmassurvival.garland.GarlandSpan s : spans) {
                if (mine.equals(s.lightGroup)) {
                    s.lightGroup = null;
                    s.chaseStartIndex = 0;
                    com.christmassurvival.garland.GarlandManager.setSpanPower(level, s, com.christmassurvival.block.LightPower.FULL);
                    com.christmassurvival.garland.GarlandManager.broadcastUpsert(level, s);
                }
            }
            for (BlockPos p : adjBlocks) {
                if (level.getBlockEntity(p) instanceof LinkableLights be && mine.equals(be.lightGroup())) link(level, p, null, 0);
            }
            spanData.setDirty();
            recountMembers(level, mine);
            return LinkResult.UNLINKED;
        }

        Set<UUID> previous = new HashSet<>();
        int chase = 0;
        LightPower targetPower = LightApplier.powerFor(data.get(mine));
        for (com.christmassurvival.garland.GarlandSpan s : spans) {
            if (s.lightGroup != null) previous.add(s.lightGroup);
            s.lightGroup = mine;
            s.chaseStartIndex = chase;
            chase += s.bulbCount();
            com.christmassurvival.garland.GarlandManager.setSpanPower(level, s, targetPower);
            com.christmassurvival.garland.GarlandManager.broadcastUpsert(level, s);
        }
        int blockIdx = 0;
        for (BlockPos p : adjBlocks) {
            if (level.getBlockEntity(p) instanceof LinkableLights be && be.lightGroup() != null) previous.add(be.lightGroup());
            link(level, p, mine, blockIdx++);
        }
        spanData.setDirty();
        previous.remove(mine);
        for (UUID g : previous) recountMembers(level, g);
        recountMembers(level, mine);
        return LinkResult.LINKED;
    }

    /** Adopts a newly placed draped light span into an existing chain's group and renumbers chase indices. */
    public static void relinkDrapedOrBlockRun(ServerLevel level, UUID spanId, UUID group) {
        com.christmassurvival.garland.HangingGarlandSavedData spanData = com.christmassurvival.garland.HangingGarlandSavedData.get(level);
        LightGroup g = LightGroupsSavedData.get(level.getServer()).get(group);
        LightPower power = LightApplier.powerFor(g);
        int chase = 0;
        for (com.christmassurvival.garland.GarlandSpan s : com.christmassurvival.garland.GarlandManager.walkConnectedLightSpans(level, spanId)) {
            if (s.lightGroup == null || group.equals(s.lightGroup)) {
                s.lightGroup = group;
                s.chaseStartIndex = chase;
                chase += s.bulbCount();
                com.christmassurvival.garland.GarlandManager.setSpanPower(level, s, power);
                com.christmassurvival.garland.GarlandManager.broadcastUpsert(level, s);
            }
        }
        spanData.setDirty();
        recountMembers(level, group);
    }

    private static List<BlockPos> collectAdjacentWallLights(ServerLevel level, List<com.christmassurvival.garland.GarlandSpan> spans) {
        Set<BlockPos> seen = new LinkedHashSet<>();
        for (com.christmassurvival.garland.GarlandSpan s : spans) {
            for (BlockPos anchor : new BlockPos[]{s.posA, s.posB}) {
                for (Direction d : Direction.values()) {
                    BlockPos adj = anchor.relative(d);
                    if (!seen.contains(adj) && level.getBlockState(adj).getBlock() instanceof WallLightsBlock) {
                        seen.addAll(walkRun(level, adj));
                    }
                }
            }
        }
        return new ArrayList<>(seen);
    }
}
