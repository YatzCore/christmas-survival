package com.christmassurvival.season;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Late autumn at the start of a new world: a few mild days before the first snow, so there is time to get ready.
 * Counted in days as the players live them (the overworld's day time, so sleeping through a night counts).
 * The air cools day by day ({@link ColdClimate#preludeAirC}); the players hear how long is left when they arrive,
 * two days and one day before, and as the clouds roll in; then winter arrives with the first light snowfall.
 */
public final class WinterPrelude {
    private WinterPrelude() {}

    public static final int DAY = 24000;
    /** The clouds gather this long before the first snow (about two and a half minutes). */
    public static final int CLOUDS_TICKS = 3000;

    public static final int STAGE_NONE = 0, STAGE_INTRO = 1, STAGE_TWO_DAYS = 2, STAGE_ONE_DAY = 3, STAGE_CLOUDS = 4;
    public static final int STAGE_DONE = NaughtyListSavedData.PRELUDE_DONE;

    /** The announcement due with {@code remaining} ticks left to the first snow. */
    public static int stageFor(long remaining) {
        if (remaining <= 0) return STAGE_DONE;
        if (remaining <= CLOUDS_TICKS) return STAGE_CLOUDS;
        if (remaining <= DAY) return STAGE_ONE_DAY;
        if (remaining <= 2L * DAY) return STAGE_TWO_DAYS;
        return STAGE_INTRO;
    }

    /** 0 when the prelude starts, 1 when the snow comes. */
    public static float progress(long remaining, int preludeDays) {
        long total = Math.max(DAY, (long) Math.max(1, preludeDays) * DAY);
        return Math.max(0f, Math.min(1f, 1f - remaining / (float) total));
    }

    /** Russian plural form for a count: "one", "few" or "many" (English uses "one" and "many"). */
    public static String pluralForm(long n) {
        long m10 = n % 10, m100 = n % 100;
        if (m10 == 1 && m100 != 11) return "one";
        if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return "few";
        return "many";
    }

    /** "3 days", "1 day", "less than a day": the time left, rounded up to whole days. */
    public static Component timeLeft(long remaining) {
        if (remaining < DAY) return Component.translatable("message.christmassurvival.prelude.time.less_than_day");
        long days = (remaining + DAY - 1) / DAY;
        return Component.translatable("message.christmassurvival.prelude.time.days." + pluralForm(days), days);
    }

    // ---- server ---------------------------------------------------------------------------------------------

    /**
     * One server tick: sets the prelude up in a new world, keeps {@link ChristmasSeason#getServerPrelude()} current,
     * makes the announcements, and brings the winter when the time comes. True while it is still late autumn.
     */
    public static boolean tick(MinecraftServer server, ServerLevel overworld, NaughtyListSavedData data, long dayTime) {
        int days = Math.max(0, ModConfig.get().winterPreludeDays);
        if (data.getWinterArrivalTime() < 0) {
            data.setWinterArrivalTime(days == 0 ? 0L : dayTime + (long) days * DAY);
            data.setPreludeStage(days == 0 ? STAGE_DONE : STAGE_NONE);
        }
        if (data.getPreludeStage() >= STAGE_DONE) {
            ChristmasSeason.setServerPrelude(1f);
            return false;
        }
        long remaining = data.getWinterArrivalTime() - dayTime;
        boolean announce = ChristmasSeason.isActive() && ModConfig.get().seasonalSnowAndIce;
        if (remaining <= 0) {
            arrive(server, overworld, data, announce);
            return false;
        }
        ChristmasSeason.setServerPrelude(progress(remaining, days));
        if (!announce) return true;

        int due = stageFor(remaining);
        int stage = data.getPreludeStage();
        if (due > stage || stage == STAGE_NONE) {
            // Wait for someone to have settled in before the first word (it would be lost in the join messages)
            boolean anyoneHere = server.getPlayerList().getPlayers().stream().anyMatch(p -> p.tickCount >= 100);
            if (!anyoneHere) return true;
            if (stage == STAGE_NONE) {
                for (ServerPlayer sp : server.getPlayerList().getPlayers()) sendIntro(sp, remaining);
            } else {
                for (ServerPlayer sp : server.getPlayerList().getPlayers()) sendCountdown(sp, due);
            }
            data.setPreludeStage(due);
        }
        return true;
    }

    /** A player joining in late autumn hears how long is left (the first player of a new world gets it from tick). */
    public static void onPlayerJoin(ServerPlayer player, NaughtyListSavedData data) {
        int stage = data.getPreludeStage();
        if (stage == STAGE_NONE || stage >= STAGE_DONE) return;
        if (!ChristmasSeason.isActive() || !ModConfig.get().seasonalSnowAndIce) return;
        long remaining = data.getWinterArrivalTime() - player.server.overworld().getDayTime();
        if (remaining > 0) sendIntro(player, remaining);
    }

    /** Ends the prelude at once (a weather command was given): no announcement. */
    public static void skip(NaughtyListSavedData data, long dayTime) {
        if (data.getPreludeStage() >= STAGE_DONE) return;
        data.setWinterArrivalTime(dayTime);
        data.setPreludeStage(STAGE_DONE);
        ChristmasSeason.setServerPrelude(1f);
    }

    private static void sendIntro(ServerPlayer sp, long remaining) {
        sp.sendSystemMessage(Component.translatable("message.christmassurvival.prelude.intro")
                .withStyle(ChatFormatting.GOLD));
        sp.sendSystemMessage(Component.translatable("message.christmassurvival.prelude.first_snow_in", timeLeft(remaining))
                .withStyle(ChatFormatting.AQUA));
        sp.sendSystemMessage(Component.translatable("message.christmassurvival.prelude.prepare",
                        Component.translatable("block.christmassurvival.pech"),
                        Component.translatable("item.christmassurvival.ushanka"),
                        Component.translatable("item.christmassurvival.valenki"),
                        Component.translatable("item.christmassurvival.shuba"),
                        Component.translatable("item.christmassurvival.thermometer"))
                .withStyle(ChatFormatting.GRAY));
        sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.6f, 0.8f);
    }

    private static void sendCountdown(ServerPlayer sp, int stage) {
        String key = switch (stage) {
            case STAGE_TWO_DAYS -> "two_days";
            case STAGE_ONE_DAY -> "one_day";
            default -> "clouds";
        };
        Component line = Component.translatable("message.christmassurvival.prelude." + key);
        sp.sendSystemMessage(line.copy().withStyle(stage == STAGE_CLOUDS ? ChatFormatting.GRAY : ChatFormatting.AQUA));
        sp.displayClientMessage(line.copy().withStyle(ChatFormatting.AQUA), true);
        if (stage == STAGE_CLOUDS && ModSounds.BLIZZARD_GUST != null) {
            sp.playNotifySound(ModSounds.BLIZZARD_GUST.get(), SoundSource.WEATHER, 0.35f, 1.1f);
        } else {
            sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.5f, 0.7f);
        }
    }

    /** The first snow: winter's weather cycle starts with a light snowfall, the first blizzard a few days off. */
    private static void arrive(MinecraftServer server, ServerLevel overworld, NaughtyListSavedData data, boolean announce) {
        data.setPreludeStage(STAGE_DONE);
        ChristmasSeason.setServerPrelude(1f);
        data.setWinterPhase(WinterWeatherPhase.LIGHT_SNOW, 20 * 60 * (8 + overworld.random.nextInt(4)));
        ChristmasSeason.setServerPhase(WinterWeatherPhase.LIGHT_SNOW);
        data.setLastBlizzardDay(overworld.getDayTime() / DAY - 1);
        ChristmasSeason.syncToAll(server);
        if (!announce) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(20, 70, 30));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.christmassurvival.winter_arrived")
                    .withStyle(ChatFormatting.AQUA)));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.christmassurvival.winter_arrived.sub")
                    .withStyle(ChatFormatting.WHITE)));
            sp.sendSystemMessage(Component.translatable("message.christmassurvival.prelude.arrived").withStyle(ChatFormatting.AQUA));
            if (ModSounds.WINTER_CALM_CHIME != null) {
                sp.playNotifySound(ModSounds.WINTER_CALM_CHIME.get(), SoundSource.AMBIENT, 0.9f, 1.0f);
            }
        }
    }
}
