package com.christmassurvival.season;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.chat.ChatPhrases;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.entity.moroz.DedMorozEntity;
import com.christmassurvival.entity.moroz.MorozFreezeManager;
import com.christmassurvival.entity.moroz.MorozTroikaEntity;
import com.christmassurvival.entity.moroz.MorozkoTest;
import com.christmassurvival.entity.moroz.SnegurochkaEntity;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.lights.YolkaShow;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates Ded Moroz & Snegurochka troika visits (blizzard rolls and 3-call Red Star summons),
 * the 3-round Morozko trial, rewards, frost punishment, and clean non-persisted departure.
 */
public final class MorozVisitManager {
    private static final int SUMMON_TREE_RADIUS = 16;
    private static final int TREE_LIGHT_RADIUS = 24;

    private static final Set<UUID> BLIZZARD_ROLLED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, List<Long>> SUMMON_SHOUTS = new ConcurrentHashMap<>();

    @Nullable
    private static ActiveVisit activeVisit;

    private MorozVisitManager() {}

    private static final class ActiveVisit {
        final UUID subjectUuid;
        final ServerLevel level;
        final MorozTroikaEntity troika;
        @Nullable DedMorozEntity moroz;
        @Nullable SnegurochkaEntity snegurochka;
        @Nullable MorozkoTest test;
        boolean disembarked = false;
        boolean departing = false;
        int departTicks = 0;

        ActiveVisit(UUID subjectUuid, ServerLevel level, MorozTroikaEntity troika) {
            this.subjectUuid = subjectUuid;
            this.level = level;
            this.troika = troika;
        }
    }

    public static void clearBlizzardRolls() {
        BLIZZARD_ROLLED.clear();
    }

    public static void maybeTriggerBlizzardVisit(ServerLevel level, ServerPlayer player) {
        if (level == null || player == null || player.isCreative() || player.isSpectator()) return;
        if (!BLIZZARD_ROLLED.add(player.getUUID())) return;
        if (activeVisit != null) return;
        if (!level.canSeeSky(player.blockPosition())) return;

        PlayerKarmaRecord rec = KarmaManager.getRecord(player);
        long currentDay = level.getDayTime() / 24000L;
        int cd = ModConfig.get().morozSummonCooldownDays;
        if (rec.getLastMorozVisitDay() >= 0 && (currentDay - rec.getLastMorozVisitDay()) < cd) {
            return;
        }

        float chance = MorozVisitRules.blizzardChance(
                ModConfig.get().morozBlizzardChance,
                EasternCalendar.today(level.getServer()));
        if (level.random.nextFloat() < chance) {
            startVisit(player, false);
        }
    }

    public static void onPlayerChat(ServerPlayer player, String raw) {
        if (player == null || raw == null || player.isSpectator()) return;

        if (activeVisit != null && activeVisit.subjectUuid.equals(player.getUUID())
                && activeVisit.test != null && !activeVisit.test.isFinished()) {
            if (ChatPhrases.isMorozWarmAnswer(raw)) {
                handleAnswer(player, true);
                return;
            }
            if (ChatPhrases.isMorozColdAnswer(raw)) {
                handleAnswer(player, false);
                return;
            }
        }

        if (!ChatPhrases.isDedMorozCall(raw)) return;
        ServerLevel level = player.serverLevel();
        boolean nearRedStar = findNearestRedStarTree(level, player.blockPosition(), SUMMON_TREE_RADIUS) != null;
        if (!nearRedStar) return;

        if (activeVisit != null) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.moroz_busy")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        PlayerKarmaRecord rec = KarmaManager.getRecord(player);
        long currentDay = level.getDayTime() / 24000L;
        int cd = ModConfig.get().morozSummonCooldownDays;
        boolean isNight = !level.isDay();
        if (!MorozVisitRules.canSummon(isNight, true, currentDay, rec.getLastMorozVisitDay(), cd)) {
            if (isNight && rec.getLastMorozVisitDay() >= 0 && (currentDay - rec.getLastMorozVisitDay()) < cd) {
                long remaining = Math.max(1L, cd - (currentDay - rec.getLastMorozVisitDay()));
                player.displayClientMessage(Component.translatable("message.christmassurvival.moroz_summon_cooldown", remaining)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return;
        }

        long now = level.getGameTime();
        List<Long> stamps = SUMMON_SHOUTS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
        stamps.removeIf(t -> now - t > MorozVisitRules.SHOUT_WINDOW_TICKS);
        stamps.add(now);

        if (MorozVisitRules.hasThreeShouts(stamps, now, MorozVisitRules.SHOUT_WINDOW_TICKS)) {
            stamps.clear();
            startVisit(player, false);
        } else {
            player.displayClientMessage(Component.translatable("message.christmassurvival.moroz_summon_call", stamps.size())
                    .withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.1f);
        }
    }

    public static boolean startVisit(ServerPlayer player, boolean bypassBusy) {
        if (player == null) return false;
        if (activeVisit != null) {
            if (!bypassBusy) return false;
            cleanupEntities(activeVisit);
            activeVisit = null;
        }

        ServerLevel level = player.serverLevel();
        MorozTroikaEntity troika = ModEntities.MOROZ_TROIKA.get().create(level);
        if (troika == null) return false;

        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double startX = player.getX() + Math.cos(angle) * 24.0;
        double startZ = player.getZ() + Math.sin(angle) * 24.0;
        double startY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(startX), Mth.floor(startZ)) + 0.15;

        double stopX = player.getX() + Math.cos(angle) * 4.5;
        double stopZ = player.getZ() + Math.sin(angle) * 4.5;
        double stopY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(stopX), Mth.floor(stopZ)) + 0.15;

        float initialYaw = (float) (Mth.atan2(-(stopX - startX), stopZ - startZ) * Mth.RAD_TO_DEG);
        troika.moveTo(startX, startY, startZ, initialYaw, 0.0f);
        troika.setTravelTarget(MorozTroikaEntity.TravelPhase.APPROACHING, new Vec3(stopX, stopY, stopZ));
        level.addFreshEntity(troika);

        activeVisit = new ActiveVisit(player.getUUID(), level, troika);
        level.playSound(null, player.blockPosition(), ModSounds.SLEIGH_BELLS.get(), SoundSource.NEUTRAL, 1.0f, 1.05f);
        player.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_arrival")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return true;
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null || activeVisit == null) return;
        ActiveVisit v = activeVisit;
        if (v.troika.isRemoved()) {
            cleanupPassengers(v);
            activeVisit = null;
            return;
        }

        if (v.departing) {
            v.departTicks++;
            if (v.departTicks > 85) {
                v.troika.discard();
                activeVisit = null;
            }
            return;
        }

        ServerPlayer subject = server.getPlayerList().getPlayer(v.subjectUuid);
        if (subject == null || subject.level() != v.level) {
            beginDeparture(v);
            return;
        }

        if (!v.disembarked) {
            if (!v.troika.isMovingPhase()) {
                disembark(v, subject);
            }
            return;
        }

        if (v.moroz == null || v.moroz.isRemoved() || v.test == null) {
            beginDeparture(v);
            return;
        }

        double dist = v.moroz.distanceTo(subject);
        if (v.test.tick(dist)) {
            resolveTrialEnd(v, subject);
        }
    }

    private static void disembark(ActiveVisit v, ServerPlayer subject) {
        v.disembarked = true;
        Vec3 base = v.troika.position();
        DedMorozEntity moroz = ModEntities.DED_MOROZ.get().create(v.level);
        SnegurochkaEntity snegurochka = ModEntities.SNEGUROCHKA.get().create(v.level);

        if (moroz != null) {
            moroz.moveTo(base.x + 1.4, base.y + 0.1, base.z, 0.0f, 0.0f);
            moroz.setVisitTargetUuid(subject.getUUID());
            moroz.getLookControl().setLookAt(subject);
            v.level.addFreshEntity(moroz);
            v.moroz = moroz;
        }
        if (snegurochka != null) {
            snegurochka.moveTo(base.x - 1.4, base.y + 0.1, base.z, 0.0f, 0.0f);
            snegurochka.getLookControl().setLookAt(subject);
            v.level.addFreshEntity(snegurochka);
            v.snegurochka = snegurochka;
        }

        v.test = new MorozkoTest();
        sendQuestionAndChill(v, subject);
    }

    public static boolean handleAnswer(ServerPlayer player, boolean politeWarm) {
        if (player == null || activeVisit == null || activeVisit.test == null || !activeVisit.disembarked) {
            return false;
        }
        if (!activeVisit.subjectUuid.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.moroz_not_yours")
                    .withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        if (activeVisit.test.isFinished()) return false;

        boolean nextRound = activeVisit.test.answer(politeWarm);
        if (nextRound) {
            sendQuestionAndChill(activeVisit, player);
        } else {
            resolveTrialEnd(activeVisit, player);
        }
        return true;
    }

    public static void onMorozAttacked(DedMorozEntity moroz, ServerPlayer attacker) {
        if (attacker == null) return;
        if (activeVisit != null && activeVisit.moroz == moroz && activeVisit.test != null
                && !activeVisit.test.isFinished() && activeVisit.subjectUuid.equals(attacker.getUUID())) {
            activeVisit.test.onSubjectHit();
            resolveTrialEnd(activeVisit, attacker);
            return;
        }
        KarmaManager.recordDeed(attacker, DeedType.RUDE_TO_MOROZ);
        attacker.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_rude_bystander")
                .withStyle(ChatFormatting.RED));
    }

    public static void onMorozInteract(DedMorozEntity moroz, ServerPlayer player) {
        if (activeVisit != null && activeVisit.moroz == moroz && activeVisit.test != null
                && !activeVisit.test.isFinished() && activeVisit.subjectUuid.equals(player.getUUID())) {
            sendQuestionPromptOnly(player, activeVisit.test.round());
        } else {
            player.displayClientMessage(Component.translatable("message.christmassurvival.moroz_not_yours")
                    .withStyle(ChatFormatting.AQUA), true);
        }
    }

    private static void sendQuestionAndChill(ActiveVisit v, ServerPlayer subject) {
        if (v.test == null) return;
        int round = v.test.round();
        if (ModConfig.get().thermalSystemEnabled) {
            ThermalManager.addFrost(subject, 14 + round * 4);
        } else {
            subject.setTicksFrozen(Math.min(subject.getTicksRequiredToFreeze() + (ModConfig.get().frostDamageEnabled ? 40 : -1), subject.getTicksFrozen() + 65));
            subject.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, Math.min(1, round - 1)));
        }
        v.level.playSound(null, subject.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.NEUTRAL, 0.55f, 1.1f);
        sendQuestionPromptOnly(subject, round);
    }

    private static void sendQuestionPromptOnly(ServerPlayer subject, int round) {
        subject.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_question", round)
                .withStyle(ChatFormatting.AQUA));
        MutableComponent buttons = Component.literal("  ")
                .append(Component.translatable("message.christmassurvival.moroz_btn_warm")
                        .withStyle(s -> s.withColor(ChatFormatting.GREEN)
                                .withBold(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/moroz answer warm"))))
                .append(Component.literal("   "))
                .append(Component.translatable("message.christmassurvival.moroz_btn_cold")
                        .withStyle(s -> s.withColor(ChatFormatting.RED)
                                .withBold(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/moroz answer cold"))));
        subject.sendSystemMessage(buttons);
    }

    private static void resolveTrialEnd(ActiveVisit v, ServerPlayer subject) {
        if (v.test == null) return;
        MorozkoTest.Phase result = v.test.phase();
        long currentDay = v.level.getDayTime() / 24000L;
        NaughtyListSavedData data = NaughtyListSavedData.get(v.level.getServer());
        PlayerKarmaRecord rec = data.getOrCreate(subject.getUUID());
        rec.setLastMorozVisitDay(currentDay);

        if (result == MorozkoTest.Phase.PASSED) {
            boolean firstPass = !rec.hasPassedMorozko();
            rec.setHasPassedMorozko(true);
            data.setDirty();
            KarmaManager.recordDeed(subject, DeedType.MOROZKO_PASSED);
            subject.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_pass")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            giveGiftChest(v, subject, KarmaManager.effectiveTier(rec), firstPass);
            BlockPos nearestTree = YolkaShow.findNearestLitCapableTree(v.level, v.troika.blockPosition(), TREE_LIGHT_RADIUS);
            if (nearestTree != null) {
                YolkaShow.triggerShowForTree(v.level, nearestTree, subject);
            }
        } else if (result == MorozkoTest.Phase.TIMED_OUT) {
            data.setDirty();
            subject.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_timeout")
                    .withStyle(ChatFormatting.AQUA));
            dropItemAt(v.level, v.moroz != null ? v.moroz.position() : v.troika.position(),
                    new ItemStack(ModItems.CLEMENTINE.get(), 1));
        } else {
            data.setDirty();
            KarmaManager.recordDeed(subject, DeedType.RUDE_TO_MOROZ);
            subject.sendSystemMessage(Component.translatable("message.christmassurvival.moroz_fail")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            if (ModConfig.get().thermalSystemEnabled) {
                ThermalManager.addFrost(subject, 100);
            } else {
                subject.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 6, 2));
            }
            subject.setTicksFrozen(subject.getTicksRequiredToFreeze() + (ModConfig.get().frostDamageEnabled ? 80 : -1));
            MorozFreezeManager.freeze(subject, MorozFreezeManager.FREEZE_TICKS);
            v.level.sendParticles(ParticleTypes.SNOWFLAKE, subject.getX(), subject.getY() + 1.0, subject.getZ(),
                    45, 0.9, 0.9, 0.9, 0.05);
            v.level.playSound(null, subject.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 0.7f);
        }

        beginDeparture(v);
    }

    private static void giveGiftChest(ActiveVisit v, ServerPlayer subject, KarmaTier tier, boolean firstPass) {
        RandomSource rng = v.level.random;
        List<ItemStack> loot = new ArrayList<>();
        loot.add(new ItemStack(ModItems.CLEMENTINE.get(), 6 + rng.nextInt(5)));
        loot.add(new ItemStack(ModItems.PRYANIKI.get(), 4 + rng.nextInt(4)));
        loot.add(new ItemStack(ModItems.COZONAC.get(), 1 + rng.nextInt(2)));

        float coatChance = tier == KarmaTier.SAINT ? 0.65f : (tier.isNice() ? 0.45f : 0.25f);
        if (rng.nextFloat() < coatChance) {
            loot.add(new ItemStack(rng.nextBoolean() ? ModWearables.SHUBA.get() : ModWearables.VALENKI.get(), 1));
        }
        if (tier.isNice()) {
            loot.add(new ItemStack(Items.EMERALD, tier == KarmaTier.SAINT ? 6 : 3));
        }
        if (firstPass || rng.nextFloat() < 0.15f) {
            loot.add(new ItemStack(ModItems.POSOKH.get(), 1));
        }

        BlockPos spot = v.moroz != null ? v.moroz.blockPosition() : subject.blockPosition().offset(1, 0, 0);
        if (v.level.getBlockState(spot).canBeReplaced()) {
            v.level.setBlockAndUpdate(spot, Blocks.CHEST.defaultBlockState());
            if (v.level.getBlockEntity(spot) instanceof ChestBlockEntity chest) {
                for (int i = 0; i < loot.size() && i < chest.getContainerSize(); i++) {
                    chest.setItem(i, loot.get(i));
                }
                v.level.sendParticles(ParticleTypes.END_ROD, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5,
                        24, 0.6, 0.5, 0.6, 0.04);
                return;
            }
        }
        Vec3 dropPos = Vec3.atCenterOf(spot);
        for (ItemStack stack : loot) {
            dropItemAt(v.level, dropPos, stack);
        }
    }

    private static void dropItemAt(ServerLevel level, Vec3 pos, ItemStack stack) {
        ItemEntity ie = new ItemEntity(level, pos.x, pos.y + 0.4, pos.z, stack);
        ie.setDefaultPickUpDelay();
        level.addFreshEntity(ie);
    }

    private static void beginDeparture(ActiveVisit v) {
        v.departing = true;
        v.departTicks = 0;
        cleanupPassengers(v);
        Vec3 cur = v.troika.position();
        double yawRad = Math.toRadians(v.troika.getYRot());
        double awayX = cur.x - Math.sin(yawRad) * 32.0;
        double awayZ = cur.z + Math.cos(yawRad) * 32.0;
        v.troika.setTravelTarget(MorozTroikaEntity.TravelPhase.DEPARTING, new Vec3(awayX, cur.y, awayZ));
        v.level.playSound(null, v.troika.blockPosition(), ModSounds.SLEIGH_BELLS.get(), SoundSource.NEUTRAL, 0.9f, 1.1f);
    }

    private static void cleanupPassengers(ActiveVisit v) {
        if (v.moroz != null && !v.moroz.isRemoved()) {
            v.moroz.discard();
        }
        if (v.snegurochka != null && !v.snegurochka.isRemoved()) {
            v.snegurochka.discard();
        }
        v.moroz = null;
        v.snegurochka = null;
    }

    private static void cleanupEntities(ActiveVisit v) {
        cleanupPassengers(v);
        if (!v.troika.isRemoved()) {
            v.troika.discard();
        }
    }

    @Nullable
    public static BlockPos findNearestRedStarTree(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - 8);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + 8);
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    if (level.getBlockEntity(cursor) instanceof ChristmasTreeBlockEntity tree
                            && tree.getMountedStarTier() == StarTier.RED_STAR) {
                        double d2 = cursor.distSqr(center);
                        if (d2 <= radius * (double) radius && d2 < bestDistSq) {
                            bestDistSq = d2;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    public static void clear() {
        if (activeVisit != null) {
            cleanupEntities(activeVisit);
            activeVisit = null;
        }
        BLIZZARD_ROLLED.clear();
        SUMMON_SHOUTS.clear();
    }
}
