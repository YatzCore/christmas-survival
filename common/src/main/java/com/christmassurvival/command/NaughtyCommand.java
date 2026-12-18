package com.christmassurvival.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.delivery.DeliveryManager;
import com.christmassurvival.karma.DeedEntry;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.ColdClimate;
import com.christmassurvival.season.EasternCalendar;
import com.christmassurvival.season.SeasonMode;
import com.christmassurvival.season.WinterWeatherPhase;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class NaughtyCommand {
    private NaughtyCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("christmas")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> showStatus(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("score", IntegerArgumentType.integer(-1000, 1000))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int score = IntegerArgumentType.getInteger(ctx, "score");
                                            KarmaManager.setScore(target, score);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Set " + target.getName().getString() + "'s karma score to " + score + " (" + KarmaTier.fromScore(score).getId() + ")"), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("add")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("delta", IntegerArgumentType.integer(-1000, 1000))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int delta = IntegerArgumentType.getInteger(ctx, "delta");
                                            KarmaManager.recordDeed(target, DeedType.MANUAL_ADJUSTMENT, delta);
                                            int updated = KarmaManager.getRecord(target).getScore();
                                            ctx.getSource().sendSuccess(() -> Component.literal("Adjusted " + target.getName().getString() + " by " + delta + " -> " + updated), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("trigger")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    DeliveryManager.triggerManual(target, "auto");
                                    ctx.getSource().sendSuccess(() -> Component.literal("Triggered automatic delivery for " + target.getName().getString()), true);
                                    return 1;
                                })
                                .then(Commands.argument("mode", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("auto");
                                            builder.suggest("gift");
                                            builder.suggest("coal");
                                            builder.suggest("snowmen");
                                            builder.suggest("krampus");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String mode = StringArgumentType.getString(ctx, "mode");
                                            DeliveryManager.triggerManual(target, mode);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Triggered '" + mode + "' delivery for " + target.getName().getString()), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("reset")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    KarmaManager.reset(target);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Reset Naughty/Nice record for " + target.getName().getString()), true);
                                    return 1;
                                })))
                .then(Commands.literal("hardmode")
                        .executes(ctx -> showHardMode(ctx.getSource()))
                        .then(Commands.literal("on").executes(ctx -> setHardMode(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> setHardMode(ctx.getSource(), false))))
                .then(Commands.literal("peddler")
                        .then(Commands.literal("spawn")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var spawned = com.christmassurvival.world.WinterPeddlerSpawner.spawnNear(
                                            ctx.getSource().getLevel(), player.blockPosition(), player, true);
                                    if (spawned == null) {
                                        ctx.getSource().sendFailure(Component.literal("Could not spawn Winter Peddler here."));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.peddler.spawned"), true);
                                    return 1;
                                }))
                        .then(Commands.literal("cottage")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    net.minecraft.core.Direction facing = player.getDirection().getOpposite();
                                    net.minecraft.core.BlockPos origin = player.blockPosition().relative(player.getDirection(), 6);
                                    int y = ctx.getSource().getLevel().getHeight(
                                            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                            origin.getX(), origin.getZ()) - 1;
                                    net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(origin.getX(), y, origin.getZ());
                                    com.christmassurvival.world.PeddlerCottageBuilder.build(
                                            ctx.getSource().getLevel(), base, facing, net.minecraft.world.level.block.Block.UPDATE_ALL);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.peddler.cottage_built"), true);
                                    return 1;
                                })))
                .then(Commands.literal("season")
                        .then(Commands.literal("status")
                                .executes(ctx -> showSeasonStatus(ctx.getSource())))
                        .then(Commands.literal("mode")
                                .then(Commands.argument("mode", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("always_on");
                                            builder.suggest("december_only");
                                            builder.suggest("winter");
                                            builder.suggest("off");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            SeasonMode mode = SeasonMode.byId(StringArgumentType.getString(ctx, "mode"));
                                            ModConfig.get().seasonMode = mode.name();
                                            ModConfig.saveCurrent();
                                            ChristmasSeason.syncToAll(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.literal("Set Christmas Season mode to " + mode.getId()
                                                    + " (active now: " + ChristmasSeason.isActive() + ")"), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("weather")
                                .then(Commands.argument("phase", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("clear");
                                            builder.suggest("light_snow");
                                            builder.suggest("heavy_snow");
                                            builder.suggest("blizzard");
                                            builder.suggest("blizzard_easing");
                                            builder.suggest("calm");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            WinterWeatherPhase phase = WinterWeatherPhase.byId(StringArgumentType.getString(ctx, "phase"));
                                            ChristmasSeasonManager.forceWeatherPhase(ctx.getSource().getServer(), phase);
                                            ctx.getSource().sendSuccess(() -> Component.literal("Switched winter weather phase to: " + phase.getId()), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("snow")
                                .then(Commands.argument("depth", FloatArgumentType.floatArg(0.0f, NaughtyListSavedData.MAX_WORLD_SNOW_DEPTH))
                                        .executes(ctx -> {
                                            float depth = FloatArgumentType.getFloat(ctx, "depth");
                                            ChristmasSeasonManager.setWorldSnowDepth(ctx.getSource().getServer(), depth);
                                            ctx.getSource().sendSuccess(() -> Component.literal(String.format("Set global winter snow depth to %.2f (sweeping across full render distance)", depth)), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("cold")
                                .then(Commands.argument("value", FloatArgumentType.floatArg(0.0f, ColdClimate.COLD_MAX))
                                        .executes(ctx -> {
                                            float value = FloatArgumentType.getFloat(ctx, "value");
                                            ChristmasSeasonManager.setBandCold(ctx.getSource().getServer(), value);
                                            ctx.getSource().sendSuccess(() -> Component.literal(String.format("Set every cold band to %.0f", value)), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("sleigh")
                                .executes(ctx -> {
                                    ChristmasSeasonManager.triggerSleighFlyover(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal("Launched Santa's Sleigh & Reindeer across the sky!"), true);
                                    return 1;
                                }))
                        .then(Commands.literal("date")
                                .then(Commands.literal("clear")
                                        .executes(ctx -> {
                                            EasternCalendar.clearOverride();
                                            ChristmasSeason.syncToAll(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.literal("Cleared seasonal date override (now: "
                                                    + EasternCalendar.today(ctx.getSource().getServer()) + ")"), true);
                                            return 1;
                                        }))
                                .then(Commands.argument("date", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("2026-12-31");
                                            builder.suggest("2027-01-06");
                                            builder.suggest("2027-01-07");
                                            builder.suggest("2027-01-14");
                                            builder.suggest("2027-01-19");
                                            builder.suggest("clear");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String raw = StringArgumentType.getString(ctx, "date");
                                            if ("clear".equalsIgnoreCase(raw)) {
                                                EasternCalendar.clearOverride();
                                                ChristmasSeason.syncToAll(ctx.getSource().getServer());
                                                ctx.getSource().sendSuccess(() -> Component.literal("Cleared seasonal date override (now: "
                                                        + EasternCalendar.today(ctx.getSource().getServer()) + ")"), true);
                                                return 1;
                                            }
                                            try {
                                                LocalDate parsed = LocalDate.parse(raw);
                                                EasternCalendar.setDateOverride(parsed);
                                                ChristmasSeason.syncToAll(ctx.getSource().getServer());
                                                ctx.getSource().sendSuccess(() -> Component.literal("Set seasonal date override to "
                                                        + parsed + " (season active: " + ChristmasSeason.isActive() + ")"), true);
                                                return 1;
                                            } catch (DateTimeParseException ex) {
                                                ctx.getSource().sendFailure(Component.literal("Invalid date format, expected yyyy-mm-dd or clear"));
                                                return 0;
                                            }
                                        })))
                        .then(Commands.literal("spring_thaw")
                                .then(Commands.literal("on").executes(ctx -> {
                                    ChristmasSeasonManager.triggerSpringThaw(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal("Activated Maslenitsa Spring Thaw."), true);
                                    return 1;
                                }))
                                .then(Commands.literal("off").executes(ctx -> {
                                    ChristmasSeasonManager.resumeWinterAfterThaw(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal("Resumed Winter season after thaw."), true);
                                    return 1;
                                }))))
                .then(Commands.literal("celebrate")
                        .then(Commands.literal("newyear").executes(ctx -> {
                            com.christmassurvival.season.MidnightChimesManager.trigger(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal("Triggered New Year's Midnight Chimes!"), true);
                            return 1;
                        })))
                .then(Commands.literal("moroz")
                        .then(Commands.literal("visit")
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    com.christmassurvival.season.MorozVisitManager.startVisit(sp, true);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.moroz_visit", sp.getName().getString()), true);
                                    return 1;
                                })
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            com.christmassurvival.season.MorozVisitManager.startVisit(target, true);
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.moroz_visit", target.getName().getString()), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("reset")
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    com.christmassurvival.karma.NaughtyListSavedData d = com.christmassurvival.karma.NaughtyListSavedData.get(ctx.getSource().getServer());
                                    d.getOrCreate(sp.getUUID()).setLastMorozVisitDay(-1);
                                    d.setDirty();
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.moroz_reset", sp.getName().getString()), true);
                                    return 1;
                                })
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            com.christmassurvival.karma.NaughtyListSavedData d = com.christmassurvival.karma.NaughtyListSavedData.get(ctx.getSource().getServer());
                                            d.getOrCreate(target.getUUID()).setLastMorozVisitDay(-1);
                                            d.setDirty();
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.christmassurvival.moroz_reset", target.getName().getString()), true);
                                            return 1;
                                        })))));
    }

    private static int showHardMode(CommandSourceStack source) {
        boolean on = NaughtyListSavedData.get(source.getServer()).isHardMode();
        source.sendSuccess(() -> Component.translatable(on ? "command.christmassurvival.hardmode.is_on" : "command.christmassurvival.hardmode.is_off"), false);
        return on ? 1 : 0;
    }

    private static int setHardMode(CommandSourceStack source, boolean on) {
        NaughtyListSavedData data = NaughtyListSavedData.get(source.getServer());
        if (data.isHardMode() == on) {
            source.sendFailure(Component.translatable(on ? "command.christmassurvival.hardmode.already_on" : "command.christmassurvival.hardmode.already_off"));
            return 0;
        }
        data.setHardMode(on);
        ChristmasSeason.setHardMode(on);
        for (ServerPlayer sp : source.getServer().getPlayerList().getPlayers()) {
            if (on) {
                sp.sendSystemMessage(Component.translatable("message.christmassurvival.hardmode.on").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                sp.sendSystemMessage(Component.translatable("message.christmassurvival.hardmode.on.details").withStyle(ChatFormatting.GRAY));
                sp.playNotifySound(net.minecraft.sounds.SoundEvents.WITHER_AMBIENT, net.minecraft.sounds.SoundSource.MASTER, 0.4f, 0.6f);
            } else {
                sp.sendSystemMessage(Component.translatable("message.christmassurvival.hardmode.off").withStyle(ChatFormatting.GREEN));
            }
        }
        source.sendSuccess(() -> Component.translatable(on ? "command.christmassurvival.hardmode.is_on" : "command.christmassurvival.hardmode.is_off"), true);
        return 1;
    }

    private static int showSeasonStatus(CommandSourceStack source) {
        NaughtyListSavedData data = NaughtyListSavedData.get(source.getServer());
        int minsLeft = Math.max(0, data.getPhaseTicksRemaining() / (20 * 60));
        float depth = data.getWorldSnowDepth();
        int pct = Math.min(100, Math.round(Math.min(1.0f, depth) * 100.0f));
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(source.getPosition());
        float baseTemp = source.getLevel().getBiome(pos).value().getBaseTemperature();
        float offset = ColdClimate.localOffsetC(baseTemp, pos.getY());
        boolean seasonOn = ChristmasSeason.isSnowAndIceActive();
        float air = com.christmassurvival.thermal.AirTemperature.outsideC(source.getLevel(), pos);
        float cold = ColdClimate.localCold(data.getColdBands(), offset);
        float[] drift = ColdClimate.unitDrift(data.getDriftWind());
        String[] compass = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
        int sector = Math.floorMod(Math.round((float) (Math.atan2(drift[1], drift[0]) / (Math.PI / 4.0))), 8);
        String climate = String.format(" | Air: %.1f°C | Cold: %.0f | Drift: %s", air, cold, compass[sector]);
        LocalDate date = EasternCalendar.today(source.getServer());
        String dateNote = EasternCalendar.getDateOverride() != null ? date + " [override]" : date.toString();
        source.sendSuccess(() -> Component.literal("=== Christmas Season ===")
                .append(Component.literal(" | Date: " + dateNote))
                .append(Component.literal(" | Mode: " + ChristmasSeason.getMode().getId()))
                .append(Component.literal(" | Active: " + ChristmasSeason.isActive()))
                .append(Component.literal(data.isHardMode() ? " | HARD MODE" : ""))
                .append(Component.literal(ChristmasSeason.isServerPrelude()
                        ? String.format(" | First snow in: %.1f days", Math.max(0L, data.getWinterArrivalTime()
                                - source.getServer().overworld().getDayTime()) / 24000f) : ""))
                .append(Component.literal(" | Weather: " + data.getWinterPhase().getId() + " (~" + minsLeft + "m left)"))
                .append(Component.literal(String.format(" | Snow: %d%% (depth %.2f)", pct, depth)))
                .append(Component.literal(climate)), false);
        return 1;
    }

    private static int showStatus(CommandSourceStack source, ServerPlayer target) {
        PlayerKarmaRecord record = KarmaManager.getRecord(target);
        KarmaTier tier = record.getTier();
        source.sendSuccess(() -> Component.literal("=== " + target.getName().getString() + " ===")
                .append(Component.literal(" | Score: " + record.getScore() + " ["))
                .append(Component.translatable(tier.getTranslationKey()).withStyle(tier.getChatColor()))
                .append(Component.literal("]")), false);

        List<DeedEntry> history = record.getHistory();
        int limit = Math.min(5, history.size());
        for (int i = 0; i < limit; i++) {
            DeedEntry entry = history.get(i);
            String sign = entry.delta() >= 0 ? "+" : "";
            ChatFormatting color = entry.delta() >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
            String suffix = entry.count() > 1 ? " x" + entry.count() : "";
            source.sendSuccess(() -> Component.literal(" - ")
                    .append(Component.translatable(entry.getTranslationKey()))
                    .append(Component.literal(suffix + " (" + sign + entry.delta() + ")").withStyle(color)), false);
        }
        return 1;
    }
}
