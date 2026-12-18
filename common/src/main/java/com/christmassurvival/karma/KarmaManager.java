package com.christmassurvival.karma;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.delivery.DeliveryManager;
import com.christmassurvival.network.SniperGlintPayload;
import com.christmassurvival.network.SyncLedgerPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class KarmaManager {
    private KarmaManager() {}

    public static PlayerKarmaRecord getRecord(ServerPlayer player) {
        NaughtyListSavedData data = NaughtyListSavedData.get(player.server);
        return data.getOrCreate(player.getUUID());
    }

    public static boolean recordDeed(ServerPlayer player, DeedType deed) {
        return recordDeed(player, deed, deed.getDefaultDelta());
    }

    public static boolean recordDeed(ServerPlayer player, DeedType deed, int customDelta) {
        if (player.isSpectator()) return false;
        if (!ModConfig.get().karmaSystemEnabled) return false;

        NaughtyListSavedData data = NaughtyListSavedData.get(player.server);
        PlayerKarmaRecord record = data.getOrCreate(player.getUUID());
        long now = player.serverLevel().getGameTime();

        // Worn items scale the deed first (beanie, badge, Krampus Regalia, sweater layers)
        int effectiveDelta = com.christmassurvival.wearable.WearableKarma.adjust(customDelta, deed, player);
        // Tinsel bonus: +20% Nice karma from good deeds performed within 24 blocks of a Tinseled Christmas Tree!
        if (effectiveDelta > 0 && deed != DeedType.DEBT_PAID_COAL && deed != DeedType.DEBT_PAID_RAID && deed != DeedType.DEBT_PAID_KRAMPUS) {
            if (DeliveryManager.hasTinseledTreeNear(player.serverLevel(), player.blockPosition(), 24)) {
                effectiveDelta = Math.max(effectiveDelta + 1, Math.round(effectiveDelta * 1.2f));
            }
        }

        // Paying off a debt always counts in full, or a 0x gain would leave a punished player stuck
        if (deed != DeedType.DEBT_PAID_COAL && deed != DeedType.DEBT_PAID_RAID && deed != DeedType.DEBT_PAID_KRAMPUS) {
            effectiveDelta = scaleKarma(effectiveDelta);
        }

        boolean recorded = record.recordDeed(deed.getId(), effectiveDelta, now, deed.getCooldownTicks());
        if (!recorded) {
            return false;
        }
        data.setDirty();
        KarmaTierSync.onScoreChanged(player);

        // Subtle diegetic feedback (no HUD spam). The Anti-Surveillance Beanie hides you from the sniper.
        boolean hidden = com.christmassurvival.wearable.WearableQuery.wears(player,
                com.christmassurvival.wearable.ModWearables.ANTI_SURVEILLANCE_BEANIE);
        if (effectiveDelta < 0 && deed.isMajorSin()) {
            if (!hidden) maybeSendSniperGlint(player, deed == DeedType.IMPERSONATE_SANTA);
        } else if (effectiveDelta < 0) {
            // Subtle distant click/chime for minor sins so you feel watched
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.AMBIENT, 0.22f, 1.9f);
        } else if (effectiveDelta > 0 && deed != DeedType.DEBT_PAID_COAL && deed != DeedType.DEBT_PAID_RAID && deed != DeedType.DEBT_PAID_KRAMPUS) {
            if (player.getRandom().nextFloat() < 0.45f) {
                playSubtleApprovalCue(player);
            }
        }
        String deedEvent = switch (deed) {
            case FEED_WINTER_BIRDS -> com.christmassurvival.registry.ModCriteriaTriggers.FEED_WINTER_BIRDS;
            case RESTORE_VILLAGE_TREE -> com.christmassurvival.registry.ModCriteriaTriggers.RESTORE_VILLAGE_TREE;
            case MOROZKO_PASSED -> com.christmassurvival.registry.ModCriteriaTriggers.MOROZKO_PASSED;
            case CHRISTMAS_EVE_KUTIA -> com.christmassurvival.registry.ModCriteriaTriggers.KUTIA_EVE;
            case BUILD_SNOWMAN -> com.christmassurvival.registry.ModCriteriaTriggers.BUILD_SNOWMAN;
            case SHARE_CRACKER -> com.christmassurvival.registry.ModCriteriaTriggers.CRACKER_POPPED;
            case RELEASE_SKY_LANTERN -> com.christmassurvival.registry.ModCriteriaTriggers.SKY_LANTERN_RELEASED;
            case NEW_YEAR_TOAST -> com.christmassurvival.registry.ModCriteriaTriggers.MIDNIGHT_CHIMES_TOAST;
            case CELEBRATE_MASLENITSA -> com.christmassurvival.registry.ModCriteriaTriggers.MASLENITSA_IGNITED;
            case SHARE_WARM_DRINK -> com.christmassurvival.registry.ModCriteriaTriggers.SHARE_WARM_DRINK;
            case RESCUE_FROZEN_MOB -> com.christmassurvival.registry.ModCriteriaTriggers.RESCUE_FROZEN_MOB;
            case REGIFT_FRUITCAKE -> com.christmassurvival.registry.ModCriteriaTriggers.REGIFT_FRUITCAKE;
            case IMPERSONATE_SANTA -> com.christmassurvival.registry.ModCriteriaTriggers.IMPERSONATE_SANTA;
            case STEAL_VILLAGE_CROPS, VANDALIZE_VILLAGE, EVICT_VILLAGER, STEAL_GIFT -> com.christmassurvival.registry.ModCriteriaTriggers.PETTY_SIN_RECORDED;
            default -> null;
        };
        if (deedEvent != null) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, deedEvent);
        }
        if (effectiveDelta > 0) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.NICE_DEED_EARNED);
        } else if (effectiveDelta < 0) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.NAUGHTY_DEED_EARNED);
        }
        return true;
    }

    /** The config's karma gain / loss multipliers; a deed that counted still counts at least one point (unless 0x). */
    public static int scaleKarma(int delta) {
        if (delta == 0) return 0;
        float m = delta > 0 ? ModConfig.get().karmaGainMultiplier : ModConfig.get().karmaLossMultiplier;
        if (m <= 0f) return 0;
        int scaled = Math.round(delta * m);
        return scaled == 0 ? Integer.signum(delta) : scaled;
    }

    /** The tier deliveries go by: with the karma system off everyone is treated as nice. */
    public static KarmaTier effectiveTier(PlayerKarmaRecord record) {
        return ModConfig.get().karmaSystemEnabled ? record.getTier() : KarmaTier.NICE;
    }

    public static void setScore(ServerPlayer player, int score) {
        NaughtyListSavedData data = NaughtyListSavedData.get(player.server);
        PlayerKarmaRecord record = data.getOrCreate(player.getUUID());
        record.setScore(score);
        data.setDirty();
        KarmaTierSync.onScoreChanged(player);
    }

    public static void reset(ServerPlayer player) {
        NaughtyListSavedData data = NaughtyListSavedData.get(player.server);
        PlayerKarmaRecord record = data.getOrCreate(player.getUUID());
        record.reset();
        data.setDirty();
        KarmaTierSync.onScoreChanged(player);
    }

    public static void openLedgerFor(ServerPlayer player) {
        PlayerKarmaRecord record = getRecord(player);
        long currentDay = player.serverLevel().getDayTime() / 24000L;
        int interval = ModConfig.get().deliveryIntervalDays;
        int daysUntil = (int) Math.max(0, (record.getLastDeliveryDay() + interval) - currentDay);
        if (record.getLastDeliveryDay() < 0) {
            daysUntil = 0;
        }
        int anchorStatus = DeliveryManager.findAnchorTypeNear(player.serverLevel(), player.blockPosition());
        Services.PLATFORM.sendToPlayer(player, new SyncLedgerPayload(
                record.getScore(),
                daysUntil,
                anchorStatus,
                record.getHistory()
        ));
    }

    public static void maybeSendSniperGlint(ServerPlayer player, boolean intense) {
        if (!ModConfig.get().sniperGlintEnabled) return;
        ServerLevel level = player.serverLevel();
        RandomSource rand = player.getRandom();

        // Pick an elevated vantage point 24..38 blocks away in the player's forward view
        Vec3 look = player.getLookAngle();
        double baseYaw = Math.atan2(look.z, look.x);
        double offsetAngle = (rand.nextDouble() - 0.5) * Math.PI * 0.5; // within +-45 deg of view
        double angle = baseYaw + offsetAngle;
        double dist = 24.0 + rand.nextDouble() * 14.0;

        double tx = player.getX() + Math.cos(angle) * dist;
        double tz = player.getZ() + Math.sin(angle) * dist;
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(tx), (int) Math.floor(tz));
        double ty = Math.max(surfaceY + 2.5, player.getEyeY() + 5.0 + rand.nextDouble() * 7.0);

        Services.PLATFORM.sendToPlayer(player, new SniperGlintPayload(tx, ty, tz, intense));
    }

    public static void playSubtleApprovalCue(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(
                ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.4, player.getZ(),
                4, 0.35, 0.35, 0.35, 0.02
        );
        level.playSound(
                null,
                player.blockPosition(),
                SoundEvents.NOTE_BLOCK_CHIME.value(),
                SoundSource.AMBIENT,
                0.28f,
                1.65f + player.getRandom().nextFloat() * 0.25f
        );
    }

    public static void markDirty(ServerPlayer player) {
        NaughtyListSavedData.get(player.server).setDirty();
    }
}
