package com.christmassurvival.entity;

import com.christmassurvival.block.HockeyGoalBlock;
import com.christmassurvival.item.HockeyStickItem;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.sports.IceSportsPhysics;
import com.christmassurvival.sports.IceSportsTeam;
import com.christmassurvival.sports.SportsMatchManager;
import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Frozen lake pond hockey puck:
 * - Sub-stepped 3D physics (ice glide, vertical bounce/saucer loft, elastic board & metallic goal-post rebounds)
 * - Direct Left-Click wrist shots + Right-Click charged slapshots + passive stickhandling dribble
 * - Goalie/skater pad deflection & save detection
 */
public class HockeyPuckEntity extends Entity {
    @Nullable
    private UUID lastHitterUuid;
    private String lastHitterName = "";
    private int lastHitterTeamOrd = -1; // -1 none, 0 red, 1 blue
    private int goalCooldownTicks = 0;
    private int strikeImmunityTicks = 0;

    public HockeyPuckEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    /** Left-clicking the puck with a Hockey Stick rips a crisp wrist shot; bare hand/other nudges gently. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved()) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof Player player) {
            if (!level().isClientSide()) {
                boolean hasStick = player.getMainHandItem().getItem() instanceof HockeyStickItem;
                if (hasStick) {
                    HockeyStickItem.strikeSpecificPuck(level(), player, this, player.isShiftKeyDown() ? 0.55 : 0.35, false);
                } else {
                    // Gentle kick/poke with skate or hand
                    Vec3 look = player.getLookAngle();
                    Vec3 dir = new Vec3(look.x, 0.0, look.z);
                    if (dir.lengthSqr() > 1e-4) dir = dir.normalize();
                    strike(player, dir.x * 0.42, 0.05, dir.z * 0.42);
                    level().playSound(null, blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.5f, 1.35f);
                }
            }
            return true;
        }
        return false;
    }

    public void strike(Player hitter, double vx, double vz) {
        strike(hitter, vx, Math.max(0.0, getDeltaMovement().y), vz);
    }

    public void strike(Player hitter, double vx, double vy, double vz) {
        this.lastHitterUuid = hitter.getUUID();
        this.lastHitterName = hitter.getScoreboardName();
        IceSportsTeam t = hitter instanceof ServerPlayer sp
                ? SportsMatchManager.teamOf(sp)
                : IceSportsTeam.detectFromGear(hitter);
        this.lastHitterTeamOrd = t == null ? -1 : t.ordinal();
        this.strikeImmunityTicks = 7;
        setDeltaMovement(vx, vy, vz);
        this.hurtMarked = true;
    }

    public String lastHitterName() {
        return lastHitterName == null || lastHitterName.isEmpty() ? "Player" : lastHitterName;
    }

    @Nullable
    public IceSportsTeam lastHitterTeam() {
        if (lastHitterTeamOrd == 0) return IceSportsTeam.RED;
        if (lastHitterTeamOrd == 1) return IceSportsTeam.BLUE;
        return null;
    }

    public boolean canScore() {
        return goalCooldownTicks <= 0;
    }

    public void markScored() {
        this.goalCooldownTicks = 55;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.getMainHandItem().getItem() instanceof HockeyStickItem) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack stack = ModItems.HOCKEY_PUCK != null ? new ItemStack(ModItems.HOCKEY_PUCK.get()) : ItemStack.EMPTY;
        if (!stack.isEmpty() && !player.getAbilities().instabuild && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.tick();
        if (goalCooldownTicks > 0) goalCooldownTicks--;
        if (strikeImmunityTicks > 0) strikeImmunityTicks--;

        Vec3 prev = getDeltaMovement();
        double hSpeed = Math.hypot(prev.x, prev.z);
        int substeps = hSpeed > 0.48 ? 2 : 1;

        boolean hitX = false;
        boolean hitZ = false;
        double vy = prev.y;

        for (int step = 0; step < substeps; step++) {
            Vec3 cur = getDeltaMovement();
            double stepVy = onGround() ? Math.max(0.0, cur.y) : cur.y;
            if (isInWater()) stepVy += 0.03;

            double moveX = cur.x / substeps;
            double moveY = stepVy / substeps;
            double moveZ = cur.z / substeps;
            double preX = getX();
            double preZ = getZ();
            move(MoverType.SELF, new Vec3(moveX, moveY, moveZ));

            if (horizontalCollision) {
                if (Math.abs(moveX) > 1e-4 && Math.abs((getX() - preX) - moveX) > Math.abs(moveX) * 0.35) {
                    hitX = true;
                }
                if (Math.abs(moveZ) > 1e-4 && Math.abs((getZ() - preZ) - moveZ) > Math.abs(moveZ) * 0.35) {
                    hitZ = true;
                }
            }
            if (hitX || hitZ) break;
        }

        if (level().isClientSide()) {
            if (hSpeed > 0.28 && random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.04, getZ(), 0, 0.015, 0);
            }
            return;
        }

        boolean hitPost = (hitX || hitZ) && isAdjacentToGoalPost();
        if ((hitX || hitZ) && hSpeed > 0.14) {
            if (hitPost) {
                level().playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.45f, 1.85f);
            } else {
                level().playSound(null, blockPosition(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.6f, 1.45f);
            }
        }

        boolean onIce = isOnIceSurface();
        boolean onSnow = !onIce && isOnSnowSurface();
        IceSportsPhysics.Step3D next = IceSportsPhysics.stepPuck3D(
                prev.x, vy, prev.z, onIce, onSnow, onGround(), hitX, hitZ, hitPost);
        setDeltaMovement(next.vx(), next.vy(), next.vz());

        if (next.bouncedVertical() && Math.abs(vy) > 0.16) {
            level().playSound(null, blockPosition(), SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.45f, 1.6f);
        }

        // Player stickhandling dribble & goalie pad saves
        if (strikeImmunityTicks <= 0) {
            handlePlayerInteractions();
        }

        if (level() instanceof ServerLevel sl && Math.hypot(next.vx(), next.vz()) > 0.50 && random.nextInt(3) == 0) {
            sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 0.05, getZ(), 1, 0.05, 0.02, 0.05, 0.01);
        }
    }

    private void handlePlayerInteractions() {
        Vec3 cur = getDeltaMovement();
        double puckSpeed = Math.hypot(cur.x, cur.z);

        AABB search = getBoundingBox().inflate(1.35, 0.85, 1.35);
        List<Player> players = level().getEntitiesOfClass(Player.class, search, p -> !p.isSpectator());
        for (Player p : players) {
            double dist = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
            boolean hasPads = IceSportsTeam.hasHockeyPads(p);
            boolean hasStick = p.getMainHandItem().getItem() instanceof HockeyStickItem;

            // 1. High-speed shot deflection / Goalie Pad Save!
            double saveRadius = hasPads ? 1.08 : 0.52;
            boolean isDifferentPlayer = lastHitterUuid == null || !lastHitterUuid.equals(p.getUUID());
            if (puckSpeed > 0.48 && dist < saveRadius && isDifferentPlayer) {
                double nx = getX() - p.getX();
                double nz = getZ() - p.getZ();
                double len = Math.hypot(nx, nz);
                if (len < 1e-4) {
                    Vec3 look = p.getLookAngle();
                    nx = look.x;
                    nz = look.z;
                    len = Math.max(1e-4, Math.hypot(nx, nz));
                }
                nx /= len;
                nz /= len;
                double rebound = hasPads ? puckSpeed * 0.42 : puckSpeed * 0.58;
                strike(p, nx * rebound, 0.06, nz * rebound);
                level().playSound(null, blockPosition(),
                        hasPads ? SoundEvents.SHIELD_BLOCK : SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                        SoundSource.PLAYERS, 0.85f, hasPads ? 1.15f : 1.0f);
                if (hasPads && p instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.hockey_save")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                }
                return;
            }

            // 2. Smooth stickhandling / dribbling when skating up to a loose puck with a Hockey Stick!
            if (hasStick && puckSpeed < 0.56 && dist < 1.28 && !p.isUsingItem()) {
                Vec3 look = p.getLookAngle();
                double hLen = Math.hypot(look.x, look.z);
                if (hLen > 1e-4) {
                    double fx = look.x / hLen;
                    double fz = look.z / hLen;
                    double targetX = p.getX() + fx * 1.10;
                    double targetZ = p.getZ() + fz * 1.10;
                    Vec3 pv = p.getDeltaMovement();
                    IceSportsPhysics.Step2D d = IceSportsPhysics.dribbleVelocity(
                            getX(), getZ(), targetX, targetZ, pv.x, pv.z);
                    setDeltaMovement(d.vx(), cur.y, d.vz());
                    this.lastHitterUuid = p.getUUID();
                    this.lastHitterName = p.getScoreboardName();
                    if (p instanceof ServerPlayer sp) {
                        IceSportsTeam t = SportsMatchManager.teamOf(sp);
                        this.lastHitterTeamOrd = t == null ? -1 : t.ordinal();
                    }
                    return;
                }
            }
        }
    }

    private boolean isAdjacentToGoalPost() {
        BlockPos p = blockPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level().getBlockState(p.offset(dx, 0, dz)).getBlock() instanceof HockeyGoalBlock) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isOnIceSurface() {
        BlockPos onPos = getOnPos();
        BlockState onState = level().getBlockState(onPos);
        if (WearableEffects.isIce(onState)) return true;
        if (onState.getBlock() instanceof SnowLayerBlock && onState.getValue(SnowLayerBlock.LAYERS) <= 2) {
            return WearableEffects.isIce(level().getBlockState(onPos.below()));
        }
        return false;
    }

    private boolean isOnSnowSurface() {
        BlockState onState = level().getBlockState(getOnPos());
        BlockState atState = level().getBlockState(blockPosition());
        return onState.getBlock() instanceof SnowLayerBlock || atState.getBlock() instanceof SnowLayerBlock;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Hitter")) lastHitterUuid = tag.getUUID("Hitter");
        lastHitterName = tag.getString("HitterName");
        lastHitterTeamOrd = tag.contains("HitterTeam") ? tag.getInt("HitterTeam") : -1;
        goalCooldownTicks = tag.getInt("GoalCooldown");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (lastHitterUuid != null) tag.putUUID("Hitter", lastHitterUuid);
        tag.putString("HitterName", lastHitterName != null ? lastHitterName : "");
        tag.putInt("HitterTeam", lastHitterTeamOrd);
        tag.putInt("GoalCooldown", goalCooldownTicks);
    }
}
