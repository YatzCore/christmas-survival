package com.christmassurvival.thermal;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.network.SyncFrozenMobPayload;
import com.christmassurvival.network.SyncThermalStatePayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEffects;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.phys.AABB;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side orchestrator for Frost Creep, Hearth Glow, Soaked chill, merciful player debuffs,
 * and mob Ice Crystal encasement / shattering / rescue.
 */
public final class ThermalManager {
    public static final ResourceLocation THERMAL_SLOW_ID = ChristmasSurvival.id("thermal_slow");
    public static final ResourceLocation THERMAL_SWING_ID = ChristmasSurvival.id("thermal_swing");

    private static final java.util.Map<java.util.UUID, Long> LAST_HARD_WARNING = new java.util.concurrent.ConcurrentHashMap<>();
    private static final float DT_10_TICKS = 0.5f;
    private static final Map<UUID, ThermalState> PLAYER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, ThermalState> LAST_SYNCED_PLAYER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_FROST_DAMAGE_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, ThermalState> MOB_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MOB_LAST_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> MOB_THAW_HELPER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MOB_LAST_CHILL_DMG = new ConcurrentHashMap<>();

    private ThermalManager() {}

    public static ThermalState getPlayerState(UUID uuid) {
        return PLAYER_STATES.computeIfAbsent(uuid, k -> new ThermalState());
    }

    public static boolean isCrystallized(LivingEntity entity) {
        if (entity == null) return false;
        ThermalState st = MOB_STATES.get(entity.getUUID());
        return st != null && st.crystallized;
    }

    public static boolean hasWarmAura(ServerPlayer player) {
        ThermalState st = PLAYER_STATES.get(player.getUUID());
        return st != null && st.hearthGlow >= 25f;
    }

    /**
     * Called every 10 ticks per player from {@link ChristmasSeasonManager}.
     */
    public static void tickPlayerThermal(ServerLevel level, ServerPlayer player,
                                         WinterWeatherPhase phase, float phaseProgress, long gameTime) {
        if (!ModConfig.get().thermalSystemEnabled || player.isSpectator()) {
            clearPlayerModifiers(player);
            return;
        }
        if (player.getAbilities().instabuild) {
            ThermalState st = PLAYER_STATES.get(player.getUUID());
            if (st != null && !st.isZero()) {
                st.frost = 0f;
                st.soaked = 0f;
                st.hearthGlow = 0f;
                syncPlayer(player, st, true);
            }
            clearPlayerModifiers(player);
            return;
        }

        ProrubManager.onPlayerTick(level, player, gameTime);

        ThermalState state = getPlayerState(player.getUUID());
        ThermalRules.Exposure exp = buildPlayerExposure(level, player, phase, phaseProgress);
        float rawInsulation = InsulationRules.forEntity(player);
        boolean hardened = ModEffects.HARDENED != null && player.hasEffect(ModEffects.HARDENED.get());
        boolean hardMode = ChristmasSeason.isHardMode() && ChristmasSeason.isSnowAndIceActive();
        ThermalRules.stepPlayer(state, exp, rawInsulation, DT_10_TICKS, hardened, hardMode);
        if (hardMode && state.frost >= ThermalState.FrostStage.CHILLED.getMinFrost()) {
            player.causeFoodExhaustion(ThermalRules.HARD_SHIVER_EXHAUSTION_PER_SECOND * DT_10_TICKS);
        }
        if (state.soaked >= 40f) {
            com.christmassurvival.wearable.WetClothes.wetWorn(player, true);
        } else if (player.isInWater()) {
            com.christmassurvival.wearable.WetClothes.wetWorn(player, false);
        } else if (exp.nearHeatSource()) {
            com.christmassurvival.wearable.WetClothes.dryWornSlowly(player, level.random);
        }

        if (exp.inBanyaSteam() && ProrubManager.consumePlungeForBanyaCombo(player, gameTime)) {
            BanyaManager.markContrast(player, gameTime);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            if (ModEffects.HARDENED != null) {
                MobEffectInstance cur = player.getEffect(ModEffects.HARDENED.get());
                if (cur != null) {
                    int ext = Math.round(cur.getDuration() * 1.5f);
                    player.addEffect(new MobEffectInstance(ModEffects.HARDENED.get(), ext, cur.getAmplifier()));
                }
            }
            player.displayClientMessage(Component.translatable("message.christmassurvival.banya_plunge_combo").withStyle(ChatFormatting.GOLD), true);
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BANYA_PRORUB_COMBO);
        }

        applyPlayerStageModifiers(player, state.stage());

        // Hard winter: frostbite at its worst can kill (warned first, as the frost climbs through RIMED)
        boolean frostHurts = ModConfig.get().frostDamageEnabled;
        if (!frostHurts) {
            // Frost damage off: the cold still builds and slows, but never hurts
        } else if (hardMode && state.frost >= ThermalState.FrostStage.FROSTBOUND.getMinFrost()) {
            long lastDmg = LAST_FROST_DAMAGE_TICK.getOrDefault(player.getUUID(), -9999L);
            if (gameTime - lastDmg >= 60L) {
                LAST_FROST_DAMAGE_TICK.put(player.getUUID(), gameTime);
                player.hurt(level.damageSources().freeze(), ThermalRules.HARD_FROSTBITE_DAMAGE);
            }
        } else if (hardMode && state.frost >= ThermalState.FrostStage.RIMED.getMinFrost()
                && gameTime - LAST_HARD_WARNING.getOrDefault(player.getUUID(), -9999L) >= 100L) {
            LAST_HARD_WARNING.put(player.getUUID(), gameTime);
            player.displayClientMessage(Component.translatable("message.christmassurvival.hardmode.freezing")
                    .withStyle(ChatFormatting.RED), true);
        }
        // Merciful non-lethal frostbite: only at FROSTBOUND (>=95%), stops at 1 heart (2.0 HP)
        else if (ThermalRules.shouldApplyMercyDamage(state.frost, player.getHealth())) {
            long lastDmg = LAST_FROST_DAMAGE_TICK.getOrDefault(player.getUUID(), -9999L);
            if (gameTime - lastDmg >= 60L) {
                float dmg = ThermalRules.mercyDamageAmount(player.getHealth());
                if (dmg > 0f) {
                    LAST_FROST_DAMAGE_TICK.put(player.getUUID(), gameTime);
                    player.hurt(level.damageSources().freeze(), dmg);
                }
            }
        }

        syncPlayer(player, state, false);
    }

    /**
     * Called every 10 ticks per player from {@link ChristmasSeasonManager}. Deduplicated per mob per tick.
     */
    public static void tickNearbyMobs(ServerLevel level, ServerPlayer player,
                                      WinterWeatherPhase phase, float phaseProgress, long gameTime) {
        if (!ModConfig.get().thermalSystemEnabled || !ModConfig.get().mobCrystalFreezingEnabled) return;

        boolean blizzard = phase == WinterWeatherPhase.BLIZZARD
                || (phase == WinterWeatherPhase.BLIZZARD_EASING && phaseProgress < 0.40f);
        boolean easing = phase == WinterWeatherPhase.BLIZZARD_EASING;
        boolean winterWaterActive = ChristmasSeason.isSnowAndIceActive() && ModConfig.get().realisticIcePhysics
                && ModConfig.get().coldWaterFreezingEnabled;

        AABB area = player.getBoundingBox().inflate(28.0, 12.0, 28.0);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (!mob.isAlive() || mob.isRemoved()) continue;

            Long prevTick = MOB_LAST_TICK.get(mob.getUUID());
            if (prevTick != null && prevTick == gameTime) continue;
            MOB_LAST_TICK.put(mob.getUUID(), gameTime);

            ThermalExemptions.MobFreezeBehavior behavior = ThermalExemptions.classify(mob);
            if (behavior == ThermalExemptions.MobFreezeBehavior.IMMUNE) {
                ThermalState existing = MOB_STATES.remove(mob.getUUID());
                if (existing != null && (existing.crystallized || existing.frost >= 60f)) {
                    broadcastMobSync(level, mob, 0f, false);
                }
                continue;
            }

            BlockPos pos = mob.blockPosition();
            boolean precipBiome = level.getBiome(pos).value().hasPrecipitation();
            boolean skyExposed = level.canSeeSky(pos.above());
            boolean inBlizzard = blizzard && skyExposed && precipBiome;
            boolean inFreezingWater = winterWaterActive && mob.isInWater() && skyExposed && precipBiome;

            if (behavior == ThermalExemptions.MobFreezeBehavior.CHILL_DAMAGE_ONLY) {
                if ((inBlizzard || inFreezingWater) && HeatSources.warmth(HeatSources.liftCached(level, pos)) < 0.5f) {
                    long last = MOB_LAST_CHILL_DMG.getOrDefault(mob.getUUID(), -9999L);
                    if (gameTime - last >= 40L) {
                        MOB_LAST_CHILL_DMG.put(mob.getUUID(), gameTime);
                        mob.hurt(level.damageSources().freeze(), inFreezingWater ? 2.0f : 1.0f);
                    }
                }
                continue;
            }

            ThermalState state = MOB_STATES.get(mob.getUUID());
            if (state == null && !inBlizzard && !inFreezingWater) {
                continue;
            }
            if (state == null) {
                state = new ThermalState();
                MOB_STATES.put(mob.getUUID(), state);
            }

            float warmth = HeatSources.warmth(HeatSources.liftCached(level, pos));
            boolean nearHeat = warmth >= 0.3f;
            ServerPlayer warmHelper = findWarmPlayerNear(level, mob, 3.5);
            boolean nearWarmPlayer = warmHelper != null;
            if (nearWarmPlayer && state.crystallized) {
                MOB_THAW_HELPER.put(mob.getUUID(), warmHelper.getUUID());
            }

            boolean wasCrystallized = state.crystallized;
            float prevFrost = state.frost;

            ThermalRules.Exposure exp = new ThermalRules.Exposure(inBlizzard, easing, inFreezingWater, nearHeat, nearWarmPlayer,
                    false, Float.NaN, warmth);
            ThermalRules.MobStepResult result = ThermalRules.stepMob(state, exp, DT_10_TICKS);

            if (state.crystallized) {
                mob.setNoGravity(false);
                mob.setZza(0.0f);
                mob.setXxa(0.0f);
                mob.setYya(0.0f);
                mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
                mob.getNavigation().stop();
            }

            if (result == ThermalRules.MobStepResult.CRYSTALLIZED) {
                level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.NEUTRAL, 0.85f, 1.35f);
                broadcastMobSync(level, mob, state.frost, true);
            } else if (result == ThermalRules.MobStepResult.THAWED_SAFELY) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.35f, 1.6f);
                level.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY(0.5), mob.getZ(), 4, 0.25, 0.25, 0.25, 0.02);
                broadcastMobSync(level, mob, state.frost, false);
                rewardSafeRescue(level, mob);
            } else if (wasCrystallized != state.crystallized
                    || (prevFrost < 60f && state.frost >= 60f)
                    || (prevFrost >= 60f && state.frost < 60f)
                    || (state.frost > 0f && gameTime % 30L == 0L)) {
                broadcastMobSync(level, mob, state.frost, state.crystallized);
            }

            if (state.isZero()) {
                MOB_STATES.remove(mob.getUUID());
                MOB_THAW_HELPER.remove(mob.getUUID());
                broadcastMobSync(level, mob, 0f, false);
            }
        }

        // Periodic cleanup of stale mob entries
        if (gameTime % 200L == 0L) {
            pruneOldMobEntries(gameTime);
        }
    }

    /**
     * Hooked when a crystallized mob is struck: shatters the Ice Crystal for bonus damage.
     */
    public static float onCrystalStruck(LivingEntity victim, DamageSource source, float baseAmount) {
        ThermalState state = MOB_STATES.get(victim.getUUID());
        if (state == null || !state.crystallized) return baseAmount;

        boolean isPickaxe = false;
        if (source.getEntity() instanceof LivingEntity attacker) {
            ItemStack mainHand = attacker.getMainHandItem();
            isPickaxe = mainHand.getItem() instanceof PickaxeItem || mainHand.is(ItemTags.PICKAXES);
        }

        state.crystallized = false;
        state.frost = 35f;
        state.thawGraceTicks = ThermalRules.MOB_SHATTER_GRACE_TICKS;
        MOB_THAW_HELPER.remove(victim.getUUID());

        if (victim.level() instanceof ServerLevel level) {
            level.playSound(null, victim.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.95f, 1.25f);
            level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.65f, 1.15f);
            level.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), victim.getY(0.5), victim.getZ(), 6, 0.3, 0.35, 0.3, 0.04);
            broadcastMobSync(level, victim, state.frost, false);
        }

        return ThermalRules.shatterDamage(baseAmount, isPickaxe);
    }

    /**
     * Used by warm festive foods &amp; drinks to clear frost, dry soaked clothes, and grant Hearth Glow.
     */
    public static void applyWarmth(LivingEntity entity, float frostClear, float glowGain, float drySoaked) {
        if (entity == null || entity.level().isClientSide()) return;

        if (entity instanceof ServerPlayer player) {
            ThermalState state = getPlayerState(player.getUUID());
            state.frost = ThermalState.clamp0100(state.frost - Math.max(0f, frostClear));
            state.hearthGlow = ThermalState.clamp0100(state.hearthGlow + Math.max(0f, glowGain));
            state.soaked = ThermalState.clamp0100(state.soaked - Math.max(0f, drySoaked));
            applyPlayerStageModifiers(player, state.stage());
            syncPlayer(player, state, true);
            return;
        }

        ThermalState mobState = MOB_STATES.get(entity.getUUID());
        if (mobState != null) {
            boolean wasCrystallized = mobState.crystallized;
            mobState.frost = ThermalState.clamp0100(mobState.frost - Math.max(0f, frostClear));
            mobState.soaked = ThermalState.clamp0100(mobState.soaked - Math.max(0f, drySoaked));
            if (wasCrystallized && mobState.frost <= ThermalRules.MOB_SAFE_THAW_FROST) {
                mobState.crystallized = false;
                mobState.thawGraceTicks = ThermalRules.MOB_THAW_GRACE_TICKS;
                if (entity.level() instanceof ServerLevel level) {
                    broadcastMobSync(level, entity, mobState.frost, false);
                }
            }
        }
    }

    /**
     * Used by Warm Pet Treat to immediately rescue a crystal-frozen mob or warm an animal.
     */
    public static boolean thawMobWithTreat(ServerPlayer helper, LivingEntity target) {
        if (target == null || target.level().isClientSide()) return false;
        ThermalState state = MOB_STATES.get(target.getUUID());
        boolean wasCrystallized = state != null && state.crystallized;
        if (!wasCrystallized && (state == null || state.frost < 10f)) {
            return false;
        }

        state.crystallized = false;
        state.frost = 0f;
        state.soaked = 0f;
        state.thawGraceTicks = 300;
        target.heal(6.0f);

        ServerLevel level = helper.serverLevel();
        level.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.45f, 1.5f);
        level.sendParticles(ParticleTypes.HEART, target.getX(), target.getEyeY() + 0.3, target.getZ(), 5, 0.25, 0.2, 0.25, 0.02);
        broadcastMobSync(level, target, 0f, false);

        if (wasCrystallized) {
            MOB_THAW_HELPER.put(target.getUUID(), helper.getUUID());
            rewardSafeRescue(level, target);
        }
        MOB_LAST_TICK.put(target.getUUID(), level.getGameTime());
        return true;
    }

    /**
     * Called from SnowIcePhysics when a player plunges into freezing winter water.
     */
    public static void addFreezingWaterExposure(ServerPlayer player) {
        if (!ModConfig.get().thermalSystemEnabled || player.getAbilities().instabuild) return;
        ThermalState state = getPlayerState(player.getUUID());
        state.soaked = ThermalState.clamp0100(state.soaked + 15f);
    }

    public static void addFrost(ServerPlayer player, int amount) {
        if (player == null || player.level().isClientSide()) return;
        ThermalState state = getPlayerState(player.getUUID());
        float delta = amount;
        if (delta > 0f && ModEffects.HARDENED != null && player.hasEffect(ModEffects.HARDENED.get())) {
            delta *= ThermalRules.HARDENED_FROST_MULTIPLIER;
        }
        state.frost = ThermalState.clamp0100(state.frost + delta);
        applyPlayerStageModifiers(player, state.stage());
        syncPlayer(player, state, true);
    }

    public static void setHearthGlow(ServerPlayer player, int value, int cap) {
        if (player == null || player.level().isClientSide()) return;
        ThermalState state = getPlayerState(player.getUUID());
        float target = ThermalState.clamp0100(Math.min(value, cap));
        if (target > state.hearthGlow) {
            state.hearthGlow = target;
            syncPlayer(player, state, true);
        }
    }

    public static boolean isSoaked(ServerPlayer player) {
        if (player == null) return false;
        return getPlayerState(player.getUUID()).soaked >= 25f;
    }

    public static void addSoaked(ServerPlayer player, float amount) {
        if (player == null || player.level().isClientSide()) return;
        ThermalState state = getPlayerState(player.getUUID());
        state.soaked = ThermalState.clamp0100(state.soaked + amount);
        syncPlayer(player, state, true);
    }

    public static void syncPlayerOnJoin(ServerPlayer player) {
        ThermalState state = getPlayerState(player.getUUID());
        syncPlayer(player, state, true);
        ServerLevel level = player.serverLevel();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0, 16.0, 32.0))) {
            ThermalState mst = MOB_STATES.get(mob.getUUID());
            if (mst != null && (mst.crystallized || mst.frost >= 60f)) {
                Services.PLATFORM.sendToPlayer(player, new SyncFrozenMobPayload(mob.getId(), mst.frost, mst.crystallized));
            }
        }
    }

    public static void onLeave(ServerPlayer player) {
        PLAYER_STATES.remove(player.getUUID());
        LAST_SYNCED_PLAYER.remove(player.getUUID());
        LAST_FROST_DAMAGE_TICK.remove(player.getUUID());
        ProrubManager.onLeave(player);
        BanyaManager.onLeave(player);
        ThermometerManager.onLeave(player);
        com.christmassurvival.fishing.IceFishingManager.cancel(player);
    }

    public static void clear() {
        ThermometerManager.clear();
        HeatSources.clear();
        HeatMelt.clear();
        PLAYER_STATES.clear();
        LAST_SYNCED_PLAYER.clear();
        LAST_FROST_DAMAGE_TICK.clear();
        MOB_STATES.clear();
        MOB_LAST_TICK.clear();
        MOB_THAW_HELPER.clear();
        MOB_LAST_CHILL_DMG.clear();
        ProrubManager.clear();
        BanyaManager.clear();
        PechRooms.clear();
        com.christmassurvival.fishing.IceFishingManager.clear();
    }

    private static ThermalRules.Exposure buildPlayerExposure(ServerLevel level, ServerPlayer player,
                                                            WinterWeatherPhase phase, float phaseProgress) {
        BlockPos pos = player.blockPosition();
        boolean skyExposed = level.canSeeSky(pos.above());
        boolean precipBiome = level.getBiome(pos).value().hasPrecipitation();
        boolean blizzardActive = (phase == WinterWeatherPhase.BLIZZARD
                || (phase == WinterWeatherPhase.BLIZZARD_EASING && phaseProgress < 0.40f));
        boolean inBlizzard = blizzardActive && skyExposed && precipBiome;
        boolean inFreezingWater = ModConfig.get().realisticIcePhysics && ModConfig.get().coldWaterFreezingEnabled
                && ChristmasSeason.isSnowAndIceActive()
                && player.isInWater() && skyExposed && precipBiome;
        boolean inBanyaSteam = isInBanyaSteam(level, player);
        if (inBanyaSteam) {
            return new ThermalRules.Exposure(inBlizzard, phase == WinterWeatherPhase.BLIZZARD_EASING, inFreezingWater, true, false,
                    true, Float.NaN, 1f);
        }
        // each fire warms by its own heat and reach (HeatSources); a warm stove-heated house warms you through
        AirTemperature.Reading air = AirTemperature.at(level, pos.above());
        float warmth = PechRooms.warmAt(level, pos) ? 1f : HeatSources.warmth(air.lift());
        boolean nearHeat = warmth >= 0.3f;
        return new ThermalRules.Exposure(inBlizzard, phase == WinterWeatherPhase.BLIZZARD_EASING, inFreezingWater, nearHeat, false,
                false, air.c(), warmth);
    }

    public static boolean isInBanyaSteam(ServerLevel level, ServerPlayer player) {
        return BanyaManager.steamAt(level, player.blockPosition()).active();
    }

    private static ServerPlayer findWarmPlayerNear(ServerLevel level, Mob mob, double radius) {
        double maxDistSq = radius * radius;
        for (ServerPlayer sp : level.players()) {
            if (!sp.isSpectator() && hasWarmAura(sp) && sp.distanceToSqr(mob) <= maxDistSq) {
                return sp;
            }
        }
        return null;
    }

    private static void rewardSafeRescue(ServerLevel level, LivingEntity mob) {
        boolean rescuable = mob instanceof Villager
                || mob instanceof Animal
                || (mob instanceof TamableAnimal tame && tame.isTame());
        if (!rescuable) return;

        UUID helperId = MOB_THAW_HELPER.remove(mob.getUUID());
        ServerPlayer helper = helperId != null ? level.getServer().getPlayerList().getPlayer(helperId) : null;
        if (helper == null) {
            helper = (ServerPlayer) level.getNearestPlayer(mob, 6.0);
        }
        if (helper != null) {
            KarmaManager.recordDeed(helper, DeedType.RESCUE_FROZEN_MOB);
            helper.displayClientMessage(
                    Component.translatable("message.christmassurvival.rescued_frozen_mob").withStyle(ChatFormatting.GOLD),
                    true);
        }
    }

    private static void applyPlayerStageModifiers(ServerPlayer player, ThermalState.FrostStage stage) {
        double movePenalty = switch (stage) {
            case NONE -> 0.0;
            case CHILLED -> -0.08;
            case RIMED -> -0.18;
            case FROSTBOUND -> -0.28;
        };
        double swingPenalty = switch (stage) {
            case NONE, CHILLED -> 0.0;
            case RIMED -> -0.15;
            case FROSTBOUND -> -0.25;
        };
        setTransientModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), THERMAL_SLOW_ID, movePenalty);
        setTransientModifier(player.getAttribute(Attributes.ATTACK_SPEED), THERMAL_SWING_ID, swingPenalty);
    }

    private static void clearPlayerModifiers(ServerPlayer player) {
        setTransientModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), THERMAL_SLOW_ID, 0.0);
        setTransientModifier(player.getAttribute(Attributes.ATTACK_SPEED), THERMAL_SWING_ID, 0.0);
    }

    private static void setTransientModifier(AttributeInstance attr, ResourceLocation id, double amount) {
        if (attr == null) return;
        AttributeModifier current = attr.getModifier(id);
        if (amount == 0.0) {
            if (current != null) attr.removeModifier(id);
            return;
        }
        if (current != null && Math.abs(current.amount() - amount) < 0.0001
                && current.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
            return;
        }
        attr.removeModifier(id);
        attr.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void syncPlayer(ServerPlayer player, ThermalState state, boolean force) {
        ThermalState prev = LAST_SYNCED_PLAYER.get(player.getUUID());
        boolean changed = force || prev == null
                || Math.abs(prev.frost - state.frost) >= 1.0f
                || Math.abs(prev.hearthGlow - state.hearthGlow) >= 1.0f
                || Math.abs(prev.soaked - state.soaked) >= 2.0f
                || (prev.frost > 0f && state.frost == 0f)
                || (prev.hearthGlow > 0f && state.hearthGlow == 0f)
                || (prev.soaked > 0f && state.soaked == 0f);
        if (!changed) return;

        LAST_SYNCED_PLAYER.put(player.getUUID(), state.copy());
        Services.PLATFORM.sendToPlayer(player, new SyncThermalStatePayload(state.frost, state.hearthGlow, state.soaked));
    }

    private static void broadcastMobSync(ServerLevel level, LivingEntity mob, float frost, boolean crystallized) {
        SyncFrozenMobPayload payload = new SyncFrozenMobPayload(mob.getId(), frost, crystallized);
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(mob) <= 64.0 * 64.0) {
                Services.PLATFORM.sendToPlayer(sp, payload);
            }
        }
    }

    private static void pruneOldMobEntries(long gameTime) {
        Iterator<Map.Entry<UUID, Long>> it = MOB_LAST_TICK.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (gameTime - entry.getValue() > 600L) {
                UUID id = entry.getKey();
                ThermalState st = MOB_STATES.get(id);
                if (st == null || !st.crystallized) {
                    MOB_STATES.remove(id);
                    MOB_THAW_HELPER.remove(id);
                    MOB_LAST_CHILL_DMG.remove(id);
                    it.remove();
                }
            }
        }
    }
}
