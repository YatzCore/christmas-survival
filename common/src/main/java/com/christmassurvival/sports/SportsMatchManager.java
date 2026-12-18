package com.christmassurvival.sports;

import com.christmassurvival.entity.CurlingStoneEntity;
import com.christmassurvival.entity.HockeyPuckEntity;
import com.christmassurvival.network.SportsMatchActionPayload;
import com.christmassurvival.network.SyncSportsMatchPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-dimension Frozen Lake Pond Hockey & Curling match manager:
 * tracks Red vs Blue teams, scores, timed periods/ends, faceoff drops, curling house scoring,
 * and syncs a live broadcast HUD snapshot to players.
 */
public final class SportsMatchManager {
    public static final int MODE_HOCKEY = 0;
    public static final int MODE_CURLING = 1;

    private static final Map<ResourceKey<Level>, MatchState> STATES = new HashMap<>();

    private SportsMatchManager() {}

    public static final class MatchState {
        public int mode = MODE_HOCKEY;
        public int redScore = 0;
        public int blueScore = 0;
        public int period = 1;
        public int timerTicks = 0;
        public boolean running = false;
        public int faceoffTicks = 0;
        @Nullable public BlockPos rinkCenter = null;
        @Nullable public BlockPos curlingHouse = null;
        public String bannerText = "";
        public int bannerColor = 0xFFFFD868;
        public int bannerTicks = 0;
        public final Map<UUID, IceSportsTeam> explicitTeams = new HashMap<>();
        public boolean dirty = true;
    }

    public static MatchState state(ServerLevel level) {
        return STATES.computeIfAbsent(level.dimension(), k -> new MatchState());
    }

    @Nullable
    public static IceSportsTeam teamOf(ServerPlayer player) {
        if (player == null) return null;
        MatchState st = state(player.serverLevel());
        return IceSportsTeam.resolveTeam(player, st.explicitTeams.get(player.getUUID()));
    }

    @Nullable
    public static IceSportsTeam explicitTeamOf(ServerLevel level, UUID uuid) {
        return state(level).explicitTeams.get(uuid);
    }

    public static void setCurlingHouse(ServerLevel level, BlockPos pos) {
        MatchState st = state(level);
        st.curlingHouse = pos.immutable();
        st.rinkCenter = pos.immutable();
        st.dirty = true;
    }

    public static void serverTick(ServerLevel level) {
        MatchState st = state(level);
        boolean tickSync = false;

        if (st.bannerTicks > 0) {
            st.bannerTicks--;
            if (st.bannerTicks == 0) {
                st.bannerText = "";
                st.dirty = true;
            }
        }

        if (st.faceoffTicks > 0) {
            st.faceoffTicks--;
            if (st.faceoffTicks == 40 || st.faceoffTicks == 20) {
                int sec = st.faceoffTicks / 20;
                broadcastBanner(st, "FACEOFF IN " + sec + "...", 0xFF9BE7FF, 22);
                if (st.rinkCenter != null) {
                    level.playSound(null, st.rinkCenter, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.8f, 1.3f);
                }
            } else if (st.faceoffTicks == 0) {
                spawnFaceoffPuck(level, st);
            }
            tickSync = true;
        }

        if (st.running && st.timerTicks > 0) {
            st.timerTicks--;
            if (st.timerTicks % 20 == 0) tickSync = true;
            if (st.timerTicks == 0) {
                st.running = false;
                if (st.mode == MODE_HOCKEY && st.period < 3) {
                    st.period++;
                    broadcastBanner(st, "END OF PERIOD " + (st.period - 1) + "!", 0xFFFFD868, 90);
                } else {
                    String winner = st.redScore > st.blueScore ? "RED WINS " + st.redScore + "-" + st.blueScore + "!"
                            : (st.blueScore > st.redScore ? "BLUE WINS " + st.blueScore + "-" + st.redScore + "!"
                            : "OVERTIME TIE " + st.redScore + "-" + st.blueScore + "!");
                    int col = st.redScore > st.blueScore ? IceSportsTeam.RED.argb()
                            : (st.blueScore > st.redScore ? IceSportsTeam.BLUE.argb() : 0xFFFFD868);
                    broadcastBanner(st, winner, col, 140);
                }
                if (st.rinkCenter != null) {
                    level.playSound(null, st.rinkCenter, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 0.9f, 0.95f);
                }
                st.dirty = true;
            }
        }

        if (st.dirty || tickSync || (level.getGameTime() % 40 == 0 && !level.players().isEmpty())) {
            st.dirty = false;
            syncAll(level, st);
        }
    }

    /** Called by HockeyGoalBlockEntity when a puck enters a Red or Blue goal net. */
    public static void recordHockeyGoal(ServerLevel level, BlockPos goalPos, IceSportsTeam goalTeam,
                                        String scorerName, @Nullable IceSportsTeam scorerTeam, int kmh) {
        MatchState st = state(level);
        st.mode = MODE_HOCKEY;
        if (st.rinkCenter == null) st.rinkCenter = goalPos.immutable();

        // Shooting into the BLUE goal awards a point to RED (and vice versa).
        IceSportsTeam scoringTeam = goalTeam.opposite();
        if (scoringTeam == IceSportsTeam.RED) {
            st.redScore++;
        } else {
            st.blueScore++;
        }

        boolean ownGoal = scorerTeam != null && scorerTeam == goalTeam;
        String teamLabel = scoringTeam == IceSportsTeam.RED ? "RED" : "BLUE";
        String banner = ownGoal
                ? "OWN GOAL! " + teamLabel + " SCORES (" + kmh + " km/h)"
                : teamLabel + " GOAL! " + scorerName + " (" + kmh + " km/h)";
        broadcastBanner(st, banner, scoringTeam.argb(), 100);
        st.dirty = true;

        Component chatMsg = goalMessage(st.redScore, st.blueScore, scoringTeam, ownGoal, scorerName, kmh);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.blockPosition().distSqr(goalPos) <= 64.0 * 64.0) {
                viewer.sendSystemMessage(chatMsg);
                if (!ownGoal) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(viewer, com.christmassurvival.registry.ModCriteriaTriggers.HOCKEY_GOAL_SCORED);
                }
            }
        }
        syncAll(level, st);
    }

    static Component goalMessage(int red, int blue, IceSportsTeam scoringTeam, boolean ownGoal, String name, int kmh) {
        return Component.translatable("message.christmassurvival.hockey_score", red, blue)
                .withStyle(scoringTeam.chatColor(), ChatFormatting.BOLD)
                .append(" ")
                .append(Component.translatable(ownGoal ? "message.christmassurvival.hockey_own_goal"
                        : "message.christmassurvival.hockey_goal", name, kmh).withStyle(ChatFormatting.GOLD));
    }

    /** Handles GUI button & Referee Whistle actions on the server. */
    public static void handleAction(ServerPlayer player, int actionId) {
        ServerLevel level = player.serverLevel();
        MatchState st = state(level);
        if (st.rinkCenter == null) st.rinkCenter = player.blockPosition().immutable();

        switch (actionId) {
            case SportsMatchActionPayload.ACTION_JOIN_RED -> {
                st.explicitTeams.put(player.getUUID(), IceSportsTeam.RED);
                player.displayClientMessage(Component.translatable("message.christmassurvival.team_joined_red")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            }
            case SportsMatchActionPayload.ACTION_JOIN_BLUE -> {
                st.explicitTeams.put(player.getUUID(), IceSportsTeam.BLUE);
                player.displayClientMessage(Component.translatable("message.christmassurvival.team_joined_blue")
                        .withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD), true);
            }
            case SportsMatchActionPayload.ACTION_LEAVE_TEAM -> {
                st.explicitTeams.remove(player.getUUID());
                player.displayClientMessage(Component.translatable("message.christmassurvival.team_left")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            case SportsMatchActionPayload.ACTION_TOGGLE_MODE -> {
                st.mode = st.mode == MODE_HOCKEY ? MODE_CURLING : MODE_HOCKEY;
                st.period = 1;
                broadcastBanner(st, st.mode == MODE_HOCKEY ? "MODE: POND HOCKEY" : "MODE: LAKE CURLING", 0xFF9BE7FF, 60);
            }
            case SportsMatchActionPayload.ACTION_START_3M -> {
                st.timerTicks = 3 * 60 * 20;
                st.running = true;
                st.rinkCenter = player.blockPosition().immutable();
                broadcastBanner(st, "MATCH STARTED (3:00)!", 0xFF7BFF9F, 60);
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.85f);
            }
            case SportsMatchActionPayload.ACTION_START_5M -> {
                st.timerTicks = 5 * 60 * 20;
                st.running = true;
                st.rinkCenter = player.blockPosition().immutable();
                broadcastBanner(st, "MATCH STARTED (5:00)!", 0xFF7BFF9F, 60);
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, 1.85f);
            }
            case SportsMatchActionPayload.ACTION_PAUSE_RESUME -> {
                st.running = !st.running;
                broadcastBanner(st, st.running ? "MATCH RESUMED" : "MATCH PAUSED", 0xFFFFD868, 50);
            }
            case SportsMatchActionPayload.ACTION_RESET -> {
                st.redScore = 0;
                st.blueScore = 0;
                st.period = 1;
                st.timerTicks = 0;
                st.running = false;
                st.faceoffTicks = 0;
                broadcastBanner(st, "SCOREBOARD RESET", 0xFFD0E4FF, 50);
            }
            case SportsMatchActionPayload.ACTION_ADD_RED -> {
                st.redScore++;
                broadcastBanner(st, "RED +1", IceSportsTeam.RED.argb(), 45);
            }
            case SportsMatchActionPayload.ACTION_ADD_BLUE -> {
                st.blueScore++;
                broadcastBanner(st, "BLUE +1", IceSportsTeam.BLUE.argb(), 45);
            }
            case SportsMatchActionPayload.ACTION_DROP_PUCK -> startFaceoff(level, player.blockPosition());
            case SportsMatchActionPayload.ACTION_SCORE_CURLING_END -> {
                scoreCurlingEnd(level, player.blockPosition());
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.CURLING_END_SCORED);
            }
            case SportsMatchActionPayload.ACTION_RESURFACE_RINK -> {
                BlockPos center = (st.rinkCenter != null && st.rinkCenter.distSqr(player.blockPosition()) <= 48 * 48)
                        ? st.rinkCenter
                        : player.blockPosition();
                int cleared = RinkZoneTracker.resurfaceIce(level, center, RinkZoneTracker.DEFAULT_RESURFACE_RADIUS);
                player.displayClientMessage(Component.translatable("message.christmassurvival.rink_resurfaced", cleared)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            default -> {
                return;
            }
        }
        st.dirty = true;
        syncAll(level, st);
    }

    public static void startFaceoff(ServerLevel level, BlockPos spot) {
        MatchState st = state(level);
        st.mode = MODE_HOCKEY;
        st.rinkCenter = spot.immutable();
        st.faceoffTicks = 60;
        broadcastBanner(st, "FACEOFF IN 3...", 0xFF9BE7FF, 22);
        level.playSound(null, spot, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.95f, 1.9f);
        st.dirty = true;
        syncAll(level, st);
    }

    private static void spawnFaceoffPuck(ServerLevel level, MatchState st) {
        BlockPos spot = st.rinkCenter;
        if (spot == null || ModEntities.HOCKEY_PUCK == null) return;

        // Clear any stray pucks within 12 blocks and drop a fresh centered puck from waist height
        AABB clearBox = new AABB(spot).inflate(14, 4, 14);
        List<HockeyPuckEntity> nearby = level.getEntitiesOfClass(HockeyPuckEntity.class, clearBox);
        HockeyPuckEntity puck;
        if (!nearby.isEmpty()) {
            puck = nearby.get(0);
            puck.setPos(spot.getX() + 0.5, spot.getY() + 0.85, spot.getZ() + 0.5);
            puck.setDeltaMovement(0, -0.05, 0);
        } else {
            puck = ModEntities.HOCKEY_PUCK.get().create(level);
            if (puck != null) {
                puck.moveTo(spot.getX() + 0.5, spot.getY() + 0.85, spot.getZ() + 0.5, 0f, 0f);
                level.addFreshEntity(puck);
            }
        }
        level.playSound(null, spot, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.BLOCKS, 1.1f, 2.0f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5,
                16, 0.45, 0.25, 0.45, 0.04);
        broadcastBanner(st, "PUCK DROPPED! PLAY!", 0xFF7BFF9F, 45);
        st.dirty = true;
    }

    public static void scoreCurlingEnd(ServerLevel level, BlockPos fallbackPos) {
        MatchState st = state(level);
        st.mode = MODE_CURLING;
        BlockPos house = st.curlingHouse != null ? st.curlingHouse : fallbackPos;
        double cx = house.getX() + 0.5;
        double cz = house.getZ() + 0.5;

        AABB box = new AABB(house).inflate(IceSportsPhysics.CURL_HOUSE_RADIUS + 1.5, 2.5, IceSportsPhysics.CURL_HOUSE_RADIUS + 1.5);
        List<CurlingStoneEntity> stones = level.getEntitiesOfClass(CurlingStoneEntity.class, box);
        List<IceSportsPhysics.StoneSample> samples = new ArrayList<>();
        for (CurlingStoneEntity stone : stones) {
            double dist = Math.hypot(stone.getX() - cx, stone.getZ() - cz);
            samples.add(new IceSportsPhysics.StoneSample(stone.team(), dist));
        }

        IceSportsPhysics.CurlingEndScore res = IceSportsPhysics.scoreCurlingEnd(samples, IceSportsPhysics.CURL_HOUSE_RADIUS);
        if (res.winningTeam() == 0 && res.points() > 0) {
            st.redScore += res.points();
            broadcastBanner(st, "END " + st.period + ": RED +" + res.points() + "!", IceSportsTeam.RED.argb(), 100);
        } else if (res.winningTeam() == 1 && res.points() > 0) {
            st.blueScore += res.points();
            broadcastBanner(st, "END " + st.period + ": BLUE +" + res.points() + "!", IceSportsTeam.BLUE.argb(), 100);
        } else {
            broadcastBanner(st, "END " + st.period + ": BLANK END!", 0xFFD0E4FF, 80);
        }
        st.period++;
        level.playSound(null, house, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.35f);
        level.sendParticles(ParticleTypes.FIREWORK, cx, house.getY() + 1.2, cz, 18, 0.8, 0.4, 0.8, 0.08);
        st.dirty = true;
        syncAll(level, st);
    }

    private static void broadcastBanner(MatchState st, String text, int argb, int ticks) {
        st.bannerText = text;
        st.bannerColor = argb;
        st.bannerTicks = ticks;
    }

    public static void syncAll(ServerLevel level, MatchState st) {
        List<String> redNames = new ArrayList<>();
        List<String> blueNames = new ArrayList<>();
        Map<UUID, Integer> resolved = new HashMap<>();

        for (ServerPlayer p : level.players()) {
            IceSportsTeam t = IceSportsTeam.resolveTeam(p, st.explicitTeams.get(p.getUUID()));
            if (t == IceSportsTeam.RED) {
                redNames.add(p.getScoreboardName());
                resolved.put(p.getUUID(), 0);
            } else if (t == IceSportsTeam.BLUE) {
                blueNames.add(p.getScoreboardName());
                resolved.put(p.getUUID(), 1);
            } else {
                resolved.put(p.getUUID(), -1);
            }
        }
        String redCsv = String.join(",", redNames);
        String blueCsv = String.join(",", blueNames);

        for (ServerPlayer p : level.players()) {
            int localTeam = resolved.getOrDefault(p.getUUID(), -1);
            Services.PLATFORM.sendToPlayer(p, new SyncSportsMatchPayload(
                    st.mode, st.redScore, st.blueScore, st.period,
                    st.timerTicks, st.running, st.faceoffTicks,
                    st.bannerText, st.bannerColor, st.bannerTicks,
                    redCsv, blueCsv, localTeam
            ));
        }
    }
}
