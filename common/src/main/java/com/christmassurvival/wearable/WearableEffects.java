package com.christmassurvival.wearable;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side worn-item effects. Mob effects are ambient and particle-free, 220 ticks long and topped up
 * before they run out, so they never flicker and lapse on their own once the item comes off. Speed changes
 * are transient attribute modifiers with fixed ids, set or removed by state and never stacked.
 */
public final class WearableEffects {
    public static final ResourceLocation SKATES_SPEED = ChristmasSurvival.id("wearable_skates");
    public static final ResourceLocation FESTIVE_SPEED = ChristmasSurvival.id("wearable_festive_speed");
    private static final int EFFECT_TICKS = 220;
    private static final int REFRESH_BELOW = 40;

    private static final Map<UUID, Long> SANTA_TREAT_DAY = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> SKATES_ON_ICE = new ConcurrentHashMap<>();

    private WearableEffects() {}

    // ------------------------------------------------------------------ tick

    public static void onPlayerTick(ServerPlayer player) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.wearableEffectsEnabled || player.isSpectator()) {
            setModifier(player, SKATES_SPEED, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            setModifier(player, FESTIVE_SPEED, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            return;
        }
        ServerLevel level = player.serverLevel();
        long time = level.getGameTime();
        Vec3 pos = player.position();
        Vec3 last = LAST_POS.put(player.getUUID(), pos);
        double moved = last == null ? 0 : Math.hypot(pos.x - last.x, pos.z - last.z);

        tickSkates(player, level, time, moved);
        tickMovementSounds(player, level, time, moved);

        if ((time + player.getId()) % 10 != 0) return;
        tickWornEffects(player, level, time, cfg);
    }

    private static void tickSkates(ServerPlayer player, ServerLevel level, long time, double moved) {
        if (!WearableQuery.wears(player, ModWearables.ICE_SKATES)) {
            SKATES_ON_ICE.remove(player.getUUID());
            setModifier(player, SKATES_SPEED, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            return;
        }
        boolean onIce = SKATES_ON_ICE.getOrDefault(player.getUUID(), false);
        if (player.onGround()) {
            onIce = IceSkates.isOnIce(level, player);
            SKATES_ON_ICE.put(player.getUUID(), onIce);
        }
        setModifier(player, SKATES_SPEED, onIce ? 0.18 : -0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (onIce && player.onGround() && moved > 0.08) {
            // Skates naturally shave away thin 1-layer frost on ice when sprinting/gliding fast!
            if (player.isSprinting() || moved > 0.35) {
                BlockPos feet = player.blockPosition();
                BlockState feetState = level.getBlockState(feet);
                if (feetState.is(net.minecraft.world.level.block.Blocks.SNOW)
                        && feetState.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 1
                        && isIce(level.getBlockState(feet.below()))) {
                    level.setBlock(feet, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    level.sendParticles(ParticleTypes.SNOWFLAKE, feet.getX() + 0.5, feet.getY() + 0.1, feet.getZ() + 0.5,
                            4, 0.2, 0.05, 0.2, 0.03);
                }
            }
            if (time % 2 == 0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.05, player.getZ(),
                        2, 0.15, 0.02, 0.15, 0.0);
            }
        }
    }

    public static boolean isIce(BlockState state) {
        return state.is(BlockTags.ICE) || state.getBlock() instanceof ThinIceBlock;
    }

    private static void tickMovementSounds(ServerPlayer player, ServerLevel level, long time, double moved) {
        if (!player.isSprinting() || !player.onGround() || moved < 0.1 || time % 7 != 0) return;
        if (WearableQuery.wears(player, ModWearables.SANTA_BOOTS)) {
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS,
                    0.25f, 1.7f + level.random.nextFloat() * 0.3f);
        }
        if (WearableQuery.wears(player, ModWearables.KRAMPUS_PELT_CLOAK)) {
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS,
                    0.5f, 0.8f + level.random.nextFloat() * 0.2f);
        }
    }

    private static void tickWornEffects(ServerPlayer player, ServerLevel level, long time, ModConfig cfg) {
        if (WearableQuery.wears(player, ModWearables.REINDEER_ANTLERS)) keep(player, MobEffects.JUMP, 0);

        if (WearableQuery.wears(player, ModWearables.MISTLETOE_HEADBAND)) tickMistletoe(player, level, time);

        if (WearableQuery.wears(player, ModWearables.ANTI_SURVEILLANCE_BEANIE)) {
            // fixed -10 at most once per in-game day (deed cooldown), never scaled
            KarmaManager.recordDeed(player, DeedType.SUSPICIOUS_BEHAVIOR);
        }

        SweaterPattern pattern = sweaterPattern(player);
        StencilPattern fullSweater = pattern == null ? null : pattern.fullSetPattern();
        boolean onSnow = isOnSnow(player, level);
        boolean festiveSpeed = (WearableQuery.wears(player, ModWearables.KNIT_SCARF) && ChristmasSeason.isBlizzardServer())
                || fullSweater == StencilPattern.REINDEER
                || (fullSweater == StencilPattern.SNOWFLAKE && onSnow);
        setModifier(player, FESTIVE_SPEED, festiveSpeed ? 0.20 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        if (!cfg.wearableSetBonusesEnabled) return;
        if (WearableQuery.fullSet(player, WearableSet.SANTA)) tickSantaSet(player, level, cfg);
        if (WearableQuery.fullSet(player, WearableSet.KRAMPUS)) {
            keep(player, MobEffects.DAMAGE_BOOST, 0);
            if (!level.isDay()) keep(player, MobEffects.DAMAGE_RESISTANCE, 0);
        }
    }

    private static void tickMistletoe(ServerPlayer player, ServerLevel level, long time) {
        keep(player, MobEffects.HERO_OF_THE_VILLAGE, 0);
        List<Player> partners = level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(3.0),
                p -> p != player && !p.isSpectator() && WearableQuery.wears(p, ModWearables.MISTLETOE_HEADBAND));
        if (!partners.isEmpty()) keep(player, MobEffects.REGENERATION, 0);
        if (time % 40 < 10) {
            for (Villager v : level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(6.0, 3.0, 6.0))) {
                if (level.random.nextFloat() < 0.35f) {
                    level.sendParticles(ParticleTypes.HEART, v.getX(), v.getEyeY() + 0.5, v.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
                }
            }
        }
    }

    private static void tickSantaSet(ServerPlayer player, ServerLevel level, ModConfig cfg) {
        KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(player));
        if (tier.isNaughty()) {
            // An impostor: no buffs, and the North Pole notices (-30 once a day, with an intense glint)
            if (cfg.santaImpostorPenalty && KarmaManager.recordDeed(player, DeedType.IMPERSONATE_SANTA)) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.impostor")
                        .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), true);
            }
            return;
        }
        BlockPos pos = player.blockPosition();
        if (level.getBiome(pos).value().coldEnoughToSnow(pos)) keep(player, MobEffects.REGENERATION, 0);

        long day = level.getDayTime() / 24000L;
        if (SANTA_TREAT_DAY.getOrDefault(player.getUUID(), -1L) != day
                && ChristmasSeasonManager.tossVillagerTreat(level, player)) {
            SANTA_TREAT_DAY.put(player.getUUID(), day);
        }
    }

    private static boolean isOnSnow(ServerPlayer player, ServerLevel level) {
        BlockState feet = level.getBlockState(player.blockPosition());
        BlockState below = level.getBlockState(player.getOnPos());
        return feet.is(BlockTags.SNOW) || below.is(BlockTags.SNOW);
    }

    // ------------------------------------------------------------------ events

    /** A Krampus raid was launched against {@code player}: the Krampus Bell warns and shields them. */
    public static void onRaidStart(ServerPlayer player) {
        if (!ModConfig.get().wearableEffectsEnabled) return;
        if (!WearableQuery.wears(player, ModWearables.KRAMPUS_BELL)) return;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0f, 0.6f);
        player.displayClientMessage(Component.translatable("message.christmassurvival.krampus_bell")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 30, 1, false, true, true));
    }

    /** Cozy Slippers: a full heal on waking in a bed. */
    public static void onWakeUp(ServerPlayer player) {
        if (!ModConfig.get().wearableEffectsEnabled) return;
        if (WearableQuery.wears(player, ModWearables.COZY_SLIPPERS)) player.setHealth(player.getMaxHealth());
    }

    /** Scales damage {@code victim} is about to take (Little Krampus Cat fire immunity, Santa set vs Krampus, sweater full-set bonuses). */
    public static float scaleIncomingDamage(LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0 || !ModConfig.get().wearableEffectsEnabled) return amount;
        if (source.is(DamageTypeTags.IS_FIRE) && PetGear.immuneToFire(victim)) return 0.0f;
        if (!(victim instanceof Player)) return amount;
        float scale = 1.0f;
        boolean fromKrampus = source.getEntity() instanceof KrampusEntity;
        if (fromKrampus && ModConfig.get().wearableSetBonusesEnabled && WearableQuery.fullSet(victim, WearableSet.SANTA)
                && victim instanceof ServerPlayer sp && !KarmaManager.effectiveTier(KarmaManager.getRecord(sp)).isNaughty()) {
            scale *= 0.60f;
        }
        SweaterPattern pattern = sweaterPattern(victim);
        StencilPattern full = pattern == null ? null : pattern.fullSetPattern();
        if (full == StencilPattern.KRAMPUS && fromKrampus) scale *= 0.75f;
        if (full == StencilPattern.CREEPER && source.is(DamageTypeTags.IS_EXPLOSION)) scale *= 0.70f;
        return amount * scale;
    }

    /** After {@code victim} took a hit: Cursed Coal Gloves may ignite the target and spark. */
    public static void afterHurt(LivingEntity victim, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker) return;
        if (!source.is(DamageTypes.PLAYER_ATTACK) || !ModConfig.get().wearableEffectsEnabled) return;
        if (!WearableQuery.wears(attacker, ModWearables.CURSED_COAL_GLOVES)) return;
        ServerLevel level = attacker.serverLevel();
        if (level.random.nextFloat() >= 0.15f) return;
        victim.igniteForSeconds(3.0f);
        // a small spark blast that never breaks blocks; an explosion-typed source so it cannot re-trigger
        victim.invulnerableTime = 0;
        victim.hurt(level.damageSources().explosion(attacker, attacker), 4.0f);
        level.sendParticles(ParticleTypes.LAVA, victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.25, 0.25, 0.25, 0.0);
        level.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, victim.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    /** Krampus Hooves: no fall damage from falls under 6 blocks. */
    public static boolean cancelsFallDamage(LivingEntity entity, float fallDistance) {
        if (PetGear.cancelsFallDamage(entity)) return true;
        return fallDistance < 6.0f && ModConfig.get().wearableEffectsEnabled
                && WearableQuery.wears(entity, ModWearables.KRAMPUS_HOOVES);
    }

    /** Scarf, full snowflake sweater, or any pet winter costume keeps the frost off. */
    public static boolean preventsFreezing(LivingEntity entity) {
        if (PetGear.preventsFreezing(entity)) return true;
        if (!ModConfig.get().wearableEffectsEnabled) return false;
        if (WearableQuery.wears(entity, ModWearables.KNIT_SCARF)) return true;
        SweaterPattern p = sweaterPattern(entity);
        return p != null && p.fullSetPattern() == StencilPattern.SNOWFLAKE;
    }

    public static boolean canWalkOnPowderSnow(Entity entity) {
        if (PetGear.walksOnPowderSnow(entity)) return true;
        return entity instanceof LivingEntity living && ModConfig.get().wearableEffectsEnabled
                && (WearableQuery.wears(living, ModWearables.SNOWSHOES)
                || WearableQuery.wears(living, ModWearables.WOODEN_SKIS));
    }

    public static boolean dampensVibrations(Entity entity) {
        return entity instanceof LivingEntity living && ModConfig.get().wearableEffectsEnabled
                && WearableQuery.wears(living, ModWearables.COZY_SLIPPERS);
    }

    /** Evil Snowmen leave you alone (until you hit them) in the horn crown, the disguise, Krampus Regalia, or Snowman/Krampus Cat costumes. */
    public static boolean evilSnowmenIgnore(LivingEntity entity) {
        if (PetGear.evilSnowmenIgnore(entity)) return true;
        if (!ModConfig.get().wearableEffectsEnabled) return false;
        return WearableQuery.wears(entity, ModWearables.KRAMPUS_HORN_CROWN)
                || WearableQuery.wears(entity, ModWearables.SNOWMAN_DISGUISE)
                || (ModConfig.get().wearableSetBonusesEnabled && WearableQuery.fullSet(entity, WearableSet.KRAMPUS));
    }

    public static boolean krampusAllies(LivingEntity entity) {
        return ModConfig.get().wearableEffectsEnabled && ModConfig.get().wearableSetBonusesEnabled
                && WearableQuery.fullSet(entity, WearableSet.KRAMPUS);
    }

    /** Snow golems turn on anyone wearing the Evil Snowman disguise. */
    public static boolean snowGolemsHate(LivingEntity entity) {
        return ModConfig.get().wearableEffectsEnabled && WearableQuery.wears(entity, ModWearables.SNOWMAN_DISGUISE);
    }

    /** Cozy Slippers: Krampus loses you beyond 12 blocks. */
    public static boolean hiddenFromKrampus(LivingEntity target, Entity krampus) {
        return ModConfig.get().wearableEffectsEnabled && WearableQuery.wears(target, ModWearables.COZY_SLIPPERS)
                && target.distanceToSqr(krampus) > 12.0 * 12.0;
    }

    /** How much of an evil (ice-laced) snowball's effect lands: 0 with the evil-snowman sweater or immune pet costumes, ½ with mittens. */
    public static float evilSnowballFactor(Entity target) {
        if (PetGear.immuneToEvilSnowballs(target)) return 0.0f;
        if (!(target instanceof LivingEntity living) || !ModConfig.get().wearableEffectsEnabled) return 1.0f;
        SweaterPattern p = sweaterPattern(living);
        if (p != null && p.fullSetPattern() == StencilPattern.EVIL_SNOWMAN) return 0.0f;
        return WearableQuery.wears(living, ModWearables.MITTENS) ? 0.5f : 1.0f;
    }

    public static boolean throwsWithMittens(Entity owner) {
        return owner instanceof LivingEntity living && ModConfig.get().wearableEffectsEnabled
                && WearableQuery.wears(living, ModWearables.MITTENS);
    }

    /** Valenki distribute weight across thin ice safely (0x); ice skates cut into it when standing still. */
    public static float thinIceCrackMultiplier(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !ModConfig.get().wearableEffectsEnabled) {
            return 1.0f;
        }
        if (WearableQuery.wears(living, ModWearables.VALENKI)) {
            return 0.0f;
        }
        if (WearableQuery.wears(living, ModWearables.WOODEN_SKIS)) {
            return 0.25f;
        }
        if (!WearableQuery.wears(living, ModWearables.ICE_SKATES)) {
            return 1.0f;
        }
        return entity.getDeltaMovement().horizontalDistance() > 0.30 ? 0.5f : 2.0f;
    }

    public static boolean snowshoesIgnoreDeepSnow(LivingEntity entity) {
        if (PetGear.ignoresDeepSnow(entity)) return true;
        return ModConfig.get().wearableEffectsEnabled
                && (WearableQuery.wears(entity, ModWearables.SNOWSHOES)
                || WearableQuery.wears(entity, ModWearables.WOODEN_SKIS));
    }

    // ------------------------------------------------------------------ helpers

    private static SweaterPattern sweaterPattern(LivingEntity entity) {
        var sweater = WearableQuery.find(entity, ModWearables.UGLY_SWEATER);
        return sweater.isEmpty() ? null : sweater.get(ModDataComponents.SWEATER_PATTERN.get());
    }

    /** Applies (or tops up) an ambient, particle-free effect without overriding a stronger one. */
    private static void keep(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && (current.getAmplifier() > amplifier || current.isInfiniteDuration()
                || current.getDuration() >= REFRESH_BELOW)) {
            return;
        }
        player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, true, false, true));
    }

    private static void setModifier(ServerPlayer player, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier current = speed.getModifier(id);
        if (amount == 0) {
            if (current != null) speed.removeModifier(id);
            return;
        }
        if (current != null && current.amount() == amount && current.operation() == op) return;
        speed.removeModifier(id);
        speed.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    public static void onLeave(ServerPlayer player) {
        LAST_POS.remove(player.getUUID());
        SKATES_ON_ICE.remove(player.getUUID());
    }

    public static void clear() {
        SANTA_TREAT_DAY.clear();
        LAST_POS.clear();
        SKATES_ON_ICE.clear();
    }

    /** Krampus-ally evil snowmen help the wearer: the mob that last hurt them, if recent. */
    public static LivingEntity allyTarget(LivingEntity wearer) {
        LivingEntity attacker = wearer.getLastHurtByMob();
        if (attacker == null || !attacker.isAlive() || attacker instanceof com.christmassurvival.entity.EvilSnowmanEntity) return null;
        if (wearer.tickCount - wearer.getLastHurtByMobTimestamp() > 200) return null;
        return attacker;
    }
}
