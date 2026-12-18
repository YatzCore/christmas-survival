package com.christmassurvival.vehicle;

import com.christmassurvival.karma.KarmaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Santa's Flying Sleigh: a 4-seat ornate royal sky cruiser with a 54-slot double-chest rear trunk (animated lid),
 * built-in royal sleigh bells, physically swaying glowing lanterns, hybrid stardust-summoned 5-Reindeer V-Team
 * (with glowing-nosed Rudolph at the point), and special Naughty/War Criminal ember flair.
 */
public class SantaSleighEntity extends SledEntity implements HasCustomInventoryScreen, ContainerEntity {
    public static final int CONTAINER_SIZE = 54;
    public static final int SEAT_COUNT = 4;

    private static final EntityDataAccessor<Boolean> SUMMONED =
            SynchedEntityData.defineId(SantaSleighEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OPENERS =
            SynchedEntityData.defineId(SantaSleighEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> NAUGHTY_PILOT =
            SynchedEntityData.defineId(SantaSleighEntity.class, EntityDataSerializers.BOOLEAN);

    /** Four seats on two wide benches; the 54-slot rear trunk sits behind seat 2/3 at z = -1.0 .. -1.75. */
    private static final Vec3[] SEATS = {
            new Vec3(0.42, 0.72, 0.58),
            new Vec3(-0.42, 0.72, 0.58),
            new Vec3(0.42, 0.88, -0.35),
            new Vec3(-0.42, 0.88, -0.35),
    };

    private NonNullList<ItemStack> itemStacks = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    @Nullable
    private ResourceKey<LootTable> lootTable;
    private long lootTableSeed;

    // Smooth client animation state
    private float summonProgress, summonProgressO;
    private float lidOpenness, lidOpennessO;
    private float turnArc, turnArcO;
    private float gallopPhase, gallopPhaseO;
    private boolean wasSummonedClient;
    private boolean pendingSummonCue;
    private boolean pendingDismissCue;

    public SantaSleighEntity(EntityType<? extends SantaSleighEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SUMMONED, false);
        builder.define(OPENERS, 0);
        builder.define(NAUGHTY_PILOT, false);
    }

    @Override
    public VehicleTuning tuning() {
        return VehicleTuning.SANTA_SLEIGH;
    }

    @Override
    protected int seatCount() {
        return SEAT_COUNT;
    }

    @Override
    protected Vec3 seatOffset(int index) {
        return SEATS[index < 0 || index >= SEATS.length ? 0 : index];
    }

    /** Summons its own magical 5-Reindeer V-Team; real mobs are never hitched. */
    @Override
    protected int maxTeam() {
        return 0;
    }

    @Override
    protected boolean canHitch(Player player, Mob animal) {
        return false;
    }

    @Override
    protected boolean selfPushAllowed() {
        return false;
    }

    /** Built-in Royal Sleigh Bells are always fitted (cannot be sheared off). */
    @Override
    public boolean hasBells() {
        return true;
    }

    @Override
    protected boolean hasHitchedHarnessBells() {
        return true; // always plays full harmonic royal chimes
    }

    @Override
    protected BellMelody createBellMelody() {
        return new BellMelody(-2);
    }

    @Override
    protected Item baseItem() {
        return ModVehicles.SANTA_SLEIGH_ITEM.get();
    }

    public boolean isSummoned() {
        return entityData.get(SUMMONED);
    }

    public boolean isNaughtyPilot() {
        return entityData.get(NAUGHTY_PILOT);
    }

    public float summonProgress(float pt) {
        return Mth.lerp(pt, summonProgressO, summonProgress);
    }

    public float lidOpenness(float pt) {
        return Mth.lerp(pt, lidOpennessO, lidOpenness);
    }

    public float turnArc(float pt) {
        return Mth.lerp(pt, turnArcO, turnArc);
    }

    public float gallopPhase(float pt) {
        return Mth.lerp(pt, gallopPhaseO, gallopPhase);
    }

    public boolean consumeSummonCue() {
        boolean c = pendingSummonCue;
        pendingSummonCue = false;
        return c;
    }

    public boolean consumeDismissCue() {
        boolean c = pendingDismissCue;
        pendingDismissCue = false;
        return c;
    }

    // ---- ticking & flight simulation --------------------------------------------------------------------

    @Override
    public void tick() {
        if (!level().isClientSide) {
            LivingEntity driver = getControllingPassenger();
            boolean shouldSummon = driver != null || (!onGround() && !onSupport());
            if (isSummoned() != shouldSummon) {
                entityData.set(SUMMONED, shouldSummon);
            }
            if (driver instanceof ServerPlayer sp) {
                boolean naughty = KarmaManager.effectiveTier(KarmaManager.getRecord(sp)).isNaughty();
                if (isNaughtyPilot() != naughty) entityData.set(NAUGHTY_PILOT, naughty);
                if (tickCount % 5 == 0 && level().noCollision(this, getBoundingBox().move(0.0, -2.0, 0.0))) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.FLY_SANTA_SLEIGH);
                }
            }
        }
        super.tick();
        if (level().isClientSide) {
            tickClientAnimations();
        }
    }

    private void tickClientAnimations() {
        summonProgressO = summonProgress;
        boolean summoned = isSummoned();
        if (summoned && !wasSummonedClient) pendingSummonCue = true;
        if (!summoned && wasSummonedClient) pendingDismissCue = true;
        wasSummonedClient = summoned;
        float targetSummon = summoned ? 1f : 0f;
        float summonStep = summoned ? (1f / 14f) : (1f / 12f);
        if (summonProgress < targetSummon) {
            summonProgress = Math.min(1f, summonProgress + summonStep);
        } else if (summonProgress > targetSummon) {
            summonProgress = Math.max(0f, summonProgress - summonStep);
        }

        lidOpennessO = lidOpenness;
        float targetLid = entityData.get(OPENERS) > 0 ? 1f : 0f;
        lidOpenness += (targetLid - lidOpenness) * 0.25f;
        if (Math.abs(targetLid - lidOpenness) < 0.005f) lidOpenness = targetLid;

        turnArcO = turnArc;
        float yawDelta = Mth.wrapDegrees(getYRot() - yRotO);
        float targetArc = Mth.clamp(yawDelta * 4.5f, -24f, 24f);
        turnArc += (targetArc - turnArc) * 0.22f;

        gallopPhaseO = gallopPhase;
        double hSpeed = observed.horizontalDistance();
        float rate = (!effectGrounded && hSpeed < 0.08)
                ? 0.22f // gentle prancing hover
                : (float) (0.20 + hSpeed * (isBoosting() ? 0.62 : 0.48));
        gallopPhase += rate;
    }

    @Override
    protected void simulate() {
        Ground ground = sampleGround();
        Vec3 v = getDeltaMovement();
        state.vx = v.x;
        state.vy = v.y;
        state.vz = v.z;
        state.yaw = getYRot();
        boolean inBand = onSupport();
        state.onGround = onGround() || inBand;

        LivingEntity driver = getControllingPassenger();
        SledControls controls = driver != null ? input : SledControls.NONE;
        driverUsingKeySteer = controls.steer() != 0;
        float yawBefore = state.yaw;

        float mouseSteer = 0f;
        if (driver != null && !driverUsingKeySteer && (controls.forward() || controls.boost() || state.horizontalSpeed() > 0.04)) {
            double rel = SledPhysics.wrapDegrees(driver.getYRot() - state.yaw);
            if (Math.abs(rel) > 2.5 && Math.abs(rel) < 120.0) {
                double adjusted = rel - Math.signum(rel) * 2.5;
                mouseSteer = (float) Mth.clamp(adjusted / 32.0, -1.0, 1.0);
            }
        }

        boostingActive = driver != null && controls.boost() && (controls.forward() || controls.brake() || controls.jump() || state.horizontalSpeed() > 0.2);

        SantaSleighPhysics.step(state, ground, controls, mouseSteer, driver != null);
        deltaRotation = state.yaw - yawBefore;
        setYRot(state.yaw);

        Vec3 intended = new Vec3(state.vx, state.vy, state.vz);
        Vec3 before = position();
        if (inBand && state.onGround) setOnGround(true);
        move(MoverType.SELF, intended);
        Vec3 moved = position().subtract(before);

        double vx = state.vx, vz = state.vz;
        if (horizontalCollision) {
            double[] hit = onWallHit(intended, moved, vx, vz);
            vx = hit[0];
            vz = hit[1];
        }
        double vy = onGround() ? Math.min(moved.y, state.vy) : (verticalCollision ? Math.min(0, moved.y) : state.vy);
        setDeltaMovement(vx, vy, vz);
        resetFallDistance();
    }

    @Override
    protected void tickTilt() {
        bodyPitchO = bodyPitch;
        bodyRollO = bodyRoll;
        Ground g = sampleGround();
        boolean grounded = onGround() || onSupport();
        effectGrounded = grounded;
        effectSurface = g.surface();

        float targetPitch, targetRoll;
        float yawStep = Mth.wrapDegrees(getYRot() - yRotO);
        double hSpeed = observed.horizontalDistance();
        if (grounded) {
            targetPitch = (float) Mth.clamp(g.pitch(), -SledTuning.MAX_HUG_PITCH, SledTuning.MAX_HUG_PITCH);
            float groundRoll = (float) Mth.clamp(g.roll(), -0.5, 0.5);
            float turnLean = Mth.clamp(-(yawStep / 6f) * 0.12f, -0.12f, 0.12f);
            targetRoll = Mth.clamp(groundRoll + turnLean, -0.55f, 0.55f);
        } else {
            targetPitch = SantaSleighPhysics.targetFlightPitch(hSpeed, observed.y);
            targetRoll = SantaSleighPhysics.targetBankRoll(yawStep, hSpeed);
        }
        bodyPitch += (targetPitch - bodyPitch) * 0.22f;
        bodyRoll += (targetRoll - bodyRoll) * 0.22f;
    }

    /** Magical feather landing: riders never take fall damage on Santa's Flying Sleigh. */
    @Override
    protected void checkFallDamage(double dy, boolean onGround, BlockState state, BlockPos pos) {
        resetFallDistance();
    }

    // ---- interactions & 54-slot trunk -------------------------------------------------------------------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // Prevent shearing built-in royal bells
        if (player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.ShearsItem) {
            return InteractionResult.PASS;
        }
        return super.interact(player, hand);
    }

    @Override
    protected InteractionResult interactSneaking(Player player, ItemStack stack) {
        InteractionResult result = interactWithContainerVehicle(player);
        if (result.consumesAction()) {
            gameEvent(GameEvent.CONTAINER_OPEN, player);
            PiglinAi.angerNearbyPiglins(player, true);
        }
        return result;
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        player.openMenu(this);
        if (!player.level().isClientSide) {
            gameEvent(GameEvent.CONTAINER_OPEN, player);
            PiglinAi.angerNearbyPiglins(player, true);
        }
    }

    @Override
    protected void destroy(DamageSource source) {
        super.destroy(source);
        chestVehicleDestroyed(source, level(), this);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) Containers.dropContents(level(), this, this);
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        addChestVehicleSaveData(tag, registryAccess());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        readChestVehicleSaveData(tag, registryAccess());
    }

    @Override
    public void clearContent() { clearChestVehicleContent(); }

    @Override
    public int getContainerSize() { return CONTAINER_SIZE; }

    @Override
    public ItemStack getItem(int slot) { return getChestVehicleItem(slot); }

    @Override
    public ItemStack removeItem(int slot, int amount) { return removeChestVehicleItem(slot, amount); }

    @Override
    public ItemStack removeItemNoUpdate(int slot) { return removeChestVehicleItemNoUpdate(slot); }

    @Override
    public void setItem(int slot, ItemStack stack) { setChestVehicleItem(slot, stack); }

    @Override
    public SlotAccess getSlot(int slot) { return getChestVehicleSlot(slot); }

    @Override
    public void setChanged() {}

    @Override
    public boolean stillValid(Player player) { return isChestVehicleStillValid(player); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (lootTable != null && player.isSpectator()) return null;
        unpackChestVehicleLootTable(inventory.player);
        return ChestMenu.sixRows(id, inventory, this);
    }

    @Override
    public void startOpen(Player player) {
        if (!level().isClientSide && !player.isSpectator()) {
            int next = entityData.get(OPENERS) + 1;
            entityData.set(OPENERS, next);
            if (next == 1) {
                level().playSound(null, this, SoundEvents.CHEST_OPEN, SoundSource.NEUTRAL, 0.55F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!level().isClientSide && !player.isSpectator()) {
            int next = Math.max(0, entityData.get(OPENERS) - 1);
            entityData.set(OPENERS, next);
            if (next == 0) {
                level().playSound(null, this, SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 0.55F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
        level().gameEvent(GameEvent.CONTAINER_CLOSE, position(), GameEvent.Context.of(player));
    }

    @Nullable
    @Override
    public ResourceKey<LootTable> getLootTable() { return lootTable; }

    @Override
    public void setLootTable(@Nullable ResourceKey<LootTable> table) { lootTable = table; }

    @Override
    public long getLootTableSeed() { return lootTableSeed; }

    @Override
    public void setLootTableSeed(long seed) { lootTableSeed = seed; }

    @Override
    public NonNullList<ItemStack> getItemStacks() { return itemStacks; }

    @Override
    public void clearItemStacks() { itemStacks = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY); }
}
