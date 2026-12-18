package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.thermal.HeatSources;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * Blizz-Wisp / Frost Lantern-Thief: eerie swirling snow-and-blue-ember spirit that materializes
 * on peak blizzard nights, seeks out unsheltered flames to snuff, chills outdoor players, and drops
 * Frostlight Shards.
 */
public class BlizzWispEntity extends Monster {
    private static final DustParticleOptions BLUE_EMBER = new DustParticleOptions(new Vector3f(0.40f, 0.85f, 1.0f), 0.75f);

    private int snuffCooldown;
    private boolean naturalBlizzardSpawn;

    public BlizzWispEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(false);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SnuffExposedFlameGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomFlyingGoal(this, 0.95));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator()));
    }

    public void markNaturalBlizzardSpawn() {
        this.naturalBlizzardSpawn = true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("NaturalBlizzardSpawn", naturalBlizzardSpawn);
        tag.putInt("SnuffCooldown", snuffCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        naturalBlizzardSpawn = tag.getBoolean("NaturalBlizzardSpawn");
        snuffCooldown = tag.getInt("SnuffCooldown");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (random.nextInt(2) == 0) {
                level().addParticle(random.nextInt(3) == 0 ? ParticleTypes.SNOWFLAKE : BLUE_EMBER,
                        getX() + (random.nextDouble() - 0.5) * 0.55,
                        getY() + 0.35 + (random.nextDouble() - 0.5) * 0.45,
                        getZ() + (random.nextDouble() - 0.5) * 0.55,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        if (snuffCooldown > 0) snuffCooldown--;
        if (tickCount % 20 == 0 && (naturalBlizzardSpawn ? tickCount > 40 : (!hasCustomName() && tickCount > 1200))) {
            if (BlizzWispRules.shouldDissolve(ChristmasSeason.getServerPhase(), level().isDay())) {
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.5, getZ(), 20, 0.35, 0.35, 0.35, 0.04);
                }
                discard();
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            if (le.canFreeze()) {
                le.setTicksFrozen(Math.min(le.getTicksRequiredToFreeze() + 40, le.getTicksFrozen() + 50));
            }
            if (le instanceof ServerPlayer sp) {
                ThermalManager.addFrost(sp, BlizzWispRules.FROST_PER_STRIKE);
            }
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE)) {
            amount *= BlizzWispRules.fireDamageMultiplier();
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean causedByPlayer) {
        super.dropCustomDeathLoot(level, source, causedByPlayer);
        if (ModItems.FROSTLIGHT_SHARD != null) {
            spawnAtLocation(new ItemStack(ModItems.FROSTLIGHT_SHARD.get(), 1 + random.nextInt(2)));
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_HURT_FREEZE;
    }

    /** Outdoor check that still catches wall torches under eaves and lanterns hanging beneath porch beams. */
    private static boolean isOutdoorLight(ServerLevel sl, BlockPos pos) {
        if (HeatSources.isWeatherExposed(sl, pos)) return true;
        if (!sl.getBiome(pos).value().hasPrecipitation()) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (sl.canSeeSky(pos.relative(d))) {
                return true;
            }
        }
        return false;
    }

    private static boolean trySnuffLight(ServerLevel sl, BlockPos pos, BlockState state) {
        if (!BlizzWispRules.isSnuffableLight(state) || !isOutdoorLight(sl, pos)) {
            return false;
        }
        if (ChristmasSeasonManager.isExtinguishableOpenFlame(state)) {
            // Re-run extinguish without requiring strict vertical sky column above pos (so eave wall torches snuff too)
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                sl.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            } else if (state.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock) {
                sl.setBlock(pos, state.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), Block.UPDATE_ALL);
            } else if (state.getBlock() instanceof net.minecraft.world.level.block.AbstractCandleBlock) {
                sl.setBlock(pos, state.setValue(net.minecraft.world.level.block.AbstractCandleBlock.LIT, false), Block.UPDATE_ALL);
            } else {
                sl.destroyBlock(pos, true);
            }
        } else {
            // Vanilla lantern / soul lantern
            sl.destroyBlock(pos, true);
        }
        com.christmassurvival.thermal.HeatMelt.markChunkDirty(sl, pos);
        sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.65f, 1.35f);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                6, 0.18, 0.2, 0.18, 0.03);
        sl.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                8, 0.22, 0.22, 0.22, 0.03);
        return true;
    }

    /** Seeks out nearby outdoor torches, candles, campfires, fires, and vanilla lanterns (never Ice Lanterns or sealed indoor lights). */
    private static final class SnuffExposedFlameGoal extends Goal {
        private final BlizzWispEntity wisp;
        private BlockPos targetFlame;
        private int searchCooldown;
        private int chaseTicks;

        SnuffExposedFlameGoal(BlizzWispEntity wisp) {
            this.wisp = wisp;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (wisp.snuffCooldown > 0) return false;
            if (searchCooldown-- > 0) return false;
            searchCooldown = 10;
            if (!(wisp.level() instanceof ServerLevel sl)) return false;

            BlockPos origin = wisp.blockPosition();
            double bestDist = Double.MAX_VALUE;
            BlockPos best = null;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-14, -6, -14), origin.offset(14, 6, 14))) {
                BlockState st = sl.getBlockState(p);
                if (!BlizzWispRules.isSnuffableLight(st)) continue;
                if (!isOutdoorLight(sl, p)) continue;
                double d = p.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = p.immutable();
                }
            }
            targetFlame = best;
            return targetFlame != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (targetFlame == null || wisp.snuffCooldown > 0 || chaseTicks > 140 || !(wisp.level() instanceof ServerLevel sl)) {
                return false;
            }
            return BlizzWispRules.isSnuffableLight(sl.getBlockState(targetFlame));
        }

        @Override
        public void start() {
            chaseTicks = 0;
        }

        @Override
        public void tick() {
            if (targetFlame == null || !(wisp.level() instanceof ServerLevel sl)) return;
            chaseTicks++;
            double tx = targetFlame.getX() + 0.5;
            double ty = targetFlame.getY() + 0.85;
            double tz = targetFlame.getZ() + 0.5;
            double distSq = targetFlame.distToCenterSqr(wisp.position());
            if (distSq > 16.0) {
                if (chaseTicks % 10 == 1) {
                    wisp.getNavigation().moveTo(tx, ty, tz, 1.3);
                }
            } else {
                wisp.getMoveControl().setWantedPosition(tx, ty, tz, 1.35);
            }
            if (distSq <= 6.8) {
                BlockState st = sl.getBlockState(targetFlame);
                if (trySnuffLight(sl, targetFlame, st)) {
                    wisp.snuffCooldown = BlizzWispRules.SNUFF_COOLDOWN_TICKS;
                }
                targetFlame = null;
            }
        }
    }
}
