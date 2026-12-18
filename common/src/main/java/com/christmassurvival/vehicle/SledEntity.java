package com.christmassurvival.vehicle;

import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A two-seat sled. Whoever controls it runs {@link SledPhysics} each tick (the driver's client while a player
 * drives, the server otherwise) and moves it with vanilla collision; everyone else interpolates.
 *
 * <p>Momentum survives a change of simulator: the side that is not simulating keeps the sled's observed
 * per-tick movement, and seeds its velocity from it when it takes over (a driver dismounting mid-run).
 */
public class SledEntity extends Entity implements net.minecraft.world.entity.Leashable {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.INT);
    /** Hitched dogs' entity ids, comma-joined, so the driver's client can place the team. */
    private static final EntityDataAccessor<String> DOGS = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> BELLS = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> INPUT = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> HURT = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HURT_DIR = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DAMAGE = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.FLOAT);

    /** Riders' attachment height and seat positions along the heading (blocks). */
    static final double SEAT_Y = 0.2, FRONT_SEAT = 0.4, REAR_SEAT = -0.45;
    private static final double GROUNDED_GAP = 0.05;

    protected final SledState state = new SledState();
    protected SledControls input = SledControls.NONE;
    protected float deltaRotation;
    protected boolean driverUsingKeySteer;
    protected boolean boostingActive;
    private boolean pendingDriftReadyCue;
    private boolean pendingDriftBoostCue;

    private Vec3 lastPos;
    protected Vec3 observed = Vec3.ZERO;

    /** Client ride effects (sounds, particles), installed by the client entrypoint; null on a dedicated server. */
    public interface ClientEffects {
        void tick(SledEntity sled);

        void land(SledEntity sled, double impactSpeed);

        void crash(SledEntity sled);
    }

    @Nullable
    public static ClientEffects clientEffects;
    @Nullable
    private Object effectState;
    protected boolean effectGrounded;
    /** Last ground sample: the runner ends, not the centre, carry the sled (it spans a hole). */
    private boolean bridged;
    protected Surface effectSurface = Surface.SNOW;
    @Nullable
    private BlockState groundState;
    private static final float BELL_SHAKE_YAW = 4.0F;
    private final BellRhythm bellRhythm = new BellRhythm();
    private final BellMelody bellMelody = createBellMelody();
    private boolean pendingFlourish;
    private double lastObservedY;
    private boolean wasEffectGrounded = true;
    /** Horizontal speeds seen over the last 3 ticks (the server's check on reported crashes). */
    private final double[] recentSpeeds = new double[3];
    private int observedTicks;
    private boolean wasSimulating;

    protected float bodyPitch, bodyPitchO, bodyRoll, bodyRollO;

    @Nullable
    private net.minecraft.world.entity.Leashable.LeashData leashData;
    @Nullable
    private Vec3 lastHolderPos;

    /** Hitched dogs in slot order (server), and the heading the team runs at. */
    private final List<java.util.UUID> dogs = new java.util.ArrayList<>();
    /** The team's line (sled nose -> wheel pair -> lead pair), on the server and the simulating client. */
    private final Gangline gangline;
    private SledControls teamControls = SledControls.NONE;
    private int teamSize;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot, lerpXRot;

    public SledEntity(EntityType<? extends SledEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.gangline = createGangline();
    }

    /** Places a sled from {@code from} (a sled item), copying its colour, bells and name. */
    public static SledEntity place(Level level, Vec3 pos, float yaw, ItemStack from) {
        return place(ModVehicles.SLED.get(), level, pos, yaw, from);
    }

    /** Places a vehicle of {@code type} from {@code from} (its item), copying its colour, bells and name. */
    public static <T extends SledEntity> T place(EntityType<T> type, Level level, Vec3 pos, float yaw, ItemStack from) {
        T sled = java.util.Objects.requireNonNull(type.create(level), "vehicle type disabled");
        sled.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        sled.setYHeadRot(yaw);
        DyedItemColor dyed = from.get(DataComponents.DYED_COLOR);
        if (dyed != null) sled.setColor(dyed.rgb() & 0xFFFFFF);
        sled.setBells(Boolean.TRUE.equals(from.get(ModDataComponents.SLED_BELLS.get())));
        sled.setCustomName(from.get(DataComponents.CUSTOM_NAME));
        return sled;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HURT, 0);
        builder.define(HURT_DIR, 1);
        builder.define(DAMAGE, 0.0F);
        builder.define(COLOR, -1);
        builder.define(BELLS, false);
        builder.define(INPUT, (byte) 0);
        builder.define(DOGS, "");
    }

    // ---- vehicle hooks (the sled's values; a sleigh overrides them) ----------------------------------------

    /** Footprint, grip and step heights for the physics and the ground sample. */
    public VehicleTuning tuning() {
        return VehicleTuning.SLED;
    }

    protected int seatCount() {
        return 2;
    }

    /** Rider {@code index}'s attachment point, unrotated (z along the heading). */
    protected Vec3 seatOffset(int index) {
        return new Vec3(0, SEAT_Y, index <= 0 ? FRONT_SEAT : REAR_SEAT);
    }

    /** The most animals the team holds. */
    protected int maxTeam() {
        return DogTeam.MAX_DOGS;
    }

    /** Whether {@code player} may hitch {@code animal} (the sled: a tamed wolf the player owns). */
    protected boolean canHitch(Player player, Mob animal) {
        return animal instanceof net.minecraft.world.entity.animal.Wolf wolf && wolf.isTame() && wolf.isOwnedBy(player);
    }

    /** The team's line. Called once from the constructor: an override must not read its own class's fields. */
    protected Gangline createGangline() {
        return new Gangline();
    }

    /** Degrees a tick A/D turn the lead pair. */
    protected float teamTurnRate() {
        return DogTeam.TURN_RATE;
    }

    /** The team's acceleration along the line this tick, at speed {@code v} along it. */
    protected double teamPull(double v, Ground g, List<Entity> team, boolean boosting) {
        return DogTeam.pull(v, team.size(), g.surface(), g.pitch(), teamControls, boosting);
    }

    /** Played locally when the vehicle hops / hurdles. */
    protected void playHopSound() {
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.SNOW_FALL, SoundSource.PLAYERS,
                0.35F, 1.35F + random.nextFloat() * 0.15F, false);
    }

    /** The item this vehicle breaks into. */
    protected Item baseItem() {
        return ModVehicles.SLED_ITEM.get();
    }

    /** The driver's keys as the team sees them this tick (none when nobody drives). */
    protected SledControls teamControls() {
        return teamControls;
    }

    /** Called at the end of each team tick that placed the team, with how far the vehicle moved forward. */
    protected void onTeamStep(List<Entity> team, double forward) {
    }

    // ---- data -------------------------------------------------------------------------------------------

    /** The dye colour as 0xRRGGBB, or -1 when undyed (striped slats). */
    public int getColor() { return entityData.get(COLOR); }

    public void setColor(int rgb) { entityData.set(COLOR, rgb); }

    public boolean hasBells() { return entityData.get(BELLS); }

    public void setBells(boolean bells) { entityData.set(BELLS, bells); }

    public SledState state() { return state; }

    public void setInput(SledControls c) {
        this.input = c;
        if (!level().isClientSide) entityData.set(INPUT, c.pack());
    }

    /** The driver's keys: local on the simulating side, synced for everyone else (animations, spray). */
    public SledControls getInput() {
        if (level().isClientSide && !isControlledByLocalInstance()) return SledControls.unpack(entityData.get(INPUT));
        return input;
    }

    /** Server: the keys a driver sent. Ignored unless the sender drives a sled. */
    public static void onInputPacket(ServerPlayer player, byte bits) {
        if (player.getControlledVehicle() instanceof SledEntity sled) sled.setInput(SledControls.unpack(bits));
    }

    public ItemStack toItem() {
        ItemStack stack = new ItemStack(baseItem());
        int color = getColor();
        if (color != -1) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
        if (hasBells()) stack.set(ModDataComponents.SLED_BELLS.get(), true);
        if (hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        return stack;
    }

    public int getHurtTime() { return entityData.get(HURT); }

    public void setHurtTime(int ticks) { entityData.set(HURT, ticks); }

    public int getHurtDir() { return entityData.get(HURT_DIR); }

    public void setHurtDir(int dir) { entityData.set(HURT_DIR, dir); }

    /** Boat-style hit wobble: accumulated hit damage that decays by 1 per tick. */
    public float getDamage() { return entityData.get(DAMAGE); }

    public void setDamage(float damage) { entityData.set(DAMAGE, damage); }

    @Override
    public ItemStack getPickResult() {
        return toItem();
    }

    // ---- breaking ---------------------------------------------------------------------------------------

    /**
     * A sled has no durability: only a player's hits (or /kill) break it. Hits add up like a boat's; a creative
     * player removes it in one hit without a drop.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return true;
        if (isInvulnerableTo(source)) return false;
        if (!(source.getEntity() instanceof Player) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        setHurtDir(-getHurtDir());
        setHurtTime(10);
        markHurt();
        setDamage(getDamage() + amount * 10.0F);
        gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_DAMAGE, source.getEntity());
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild;
        if (creative) {
            discard();
        } else if (getDamage() > 40.0F || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            destroy(source);
        }
        return true;
    }

    /** Broken by hits: the vehicle drops as its item (a chest sleigh also spills its chest). */
    protected void destroy(DamageSource source) {
        kill();
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) spawnAtLocation(toItem());
    }

    @Override
    public void animateHurt(float yaw) {
        setHurtDir(-getHurtDir());
        setHurtTime(10);
        setDamage(getDamage() * 11.0F);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    // ---- collision --------------------------------------------------------------------------------------

    /** Only blocks stop a sled; mobs, boats and other sleds are pushed aside instead. */
    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public float maxUpStep() {
        return teamSize > 0 ? tuning().stepUpWithTeam() : tuning().stepUp();
    }

    // ---- riding -----------------------------------------------------------------------------------------

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < seatCount() && passenger instanceof Player;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return seatOffset(getPassengers().indexOf(passenger)).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        boolean isDriver = passenger == getControllingPassenger();
        // When the driver is steering with their mouse, don't push their camera by deltaRotation (avoids feedback spin).
        if (!isDriver || driverUsingKeySteer) {
            passenger.setYRot(passenger.getYRot() + deltaRotation);
            passenger.setYHeadRot(passenger.getYHeadRot() + deltaRotation);
        }
        clampRotation(passenger, isDriver ? 140.0F : 115.0F);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        clampRotation(passenger, passenger == getControllingPassenger() ? 140.0F : 115.0F);
    }

    private void clampRotation(Entity passenger, float limit) {
        passenger.setYBodyRot(getYRot());
        float rel = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(rel, -limit, limit);
        passenger.yRotO += clamped - rel;
        passenger.setYRot(passenger.getYRot() + clamped - rel);
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        InteractionResult base = super.interact(player, hand);
        if (base != InteractionResult.PASS) return base;
        List<Mob> leashed = level().getEntitiesOfClass(Mob.class,
                getBoundingBox().inflate(10), m -> m.getLeashHolder() == player && canHitch(player, m));
        if (!leashed.isEmpty()) {
            boolean any = level().isClientSide;
            if (!level().isClientSide) for (Mob animal : leashed) any |= hitch(player, animal);
            if (any) return InteractionResult.sidedSuccess(level().isClientSide);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof SledBellsItem && !hasBells()) {
            if (!level().isClientSide) {
                setBells(true);
                stack.consume(1, player);
                level().playSound(null, this, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
                level().playSound(null, this, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.35F, 1.9F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.getItem() instanceof net.minecraft.world.item.ShearsItem && hasBells()) {
            if (!level().isClientSide) {
                setBells(false);
                spawnAtLocation(new ItemStack(com.christmassurvival.wearable.ModWearables.SLED_BELLS.get()), 0.5F);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.getItem() instanceof DyeItem dye) {
            int rgb = dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF;
            if (rgb == getColor()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                setColor(rgb);
                stack.consume(1, player);
                level().playSound(null, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) return interactSneaking(player, stack);
        if (!canAddPassenger(player)) return InteractionResult.PASS;
        if (!level().isClientSide) return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        return InteractionResult.SUCCESS;
    }

    /** Sneak + use (after the lead, bells, shears and dye checks): with an empty hand, unhitch the team. */
    protected InteractionResult interactSneaking(Player player, ItemStack stack) {
        if (stack.isEmpty() && unhitchAll(player)) return InteractionResult.sidedSuccess(level().isClientSide);
        return InteractionResult.PASS;
    }

    /** Sneak + empty hand: unhitch every dog. Returns whether anything was unhitched. */
    protected boolean unhitchAll(Player player) {
        if (level().isClientSide) return !entityData.get(DOGS).isEmpty();
        boolean had = !dogs.isEmpty();
        unhitchAll();
        return had;
    }

    // ---- dog team ---------------------------------------------------------------------------------------

    public boolean hasDog(java.util.UUID id) {
        return dogs.contains(id);
    }

    /** Client: whether this client places {@code dog} itself (it simulates the sled and the dog is in its team). */
    public boolean placesDogHere(Entity dog) {
        return level().isClientSide && isControlledByLocalInstance() && dogEntities().contains(dog);
    }

    /** The lead pair's heading. */
    public float teamYaw() {
        return gangline.headYaw();
    }

    /**
     * Server: hitch an animal {@link #canHitch} allows (up to {@link #maxTeam}). Its lead moves from the player to
     * the sled.
     */
    public boolean hitch(Player player, Mob animal) {
        if (level().isClientSide || !canHitch(player, animal) || dogs.size() >= maxTeam()
                || hasDog(animal.getUUID()) || SledHitch.isHitched(animal)) {
            return false;
        }
        dogs.add(animal.getUUID());
        gangline.invalidate();
        animal.setLeashedTo(this, true);
        animal.getNavigation().stop();
        if (animal instanceof net.minecraft.world.entity.TamableAnimal tamed) {
            tamed.setOrderedToSit(false);
            tamed.setInSittingPose(false);
        }
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + 0.6, animal.getZ(),
                    8, 0.3, 0.3, 0.3, 0.0);
        }
        syncDogs();
        if (this instanceof TroikaEntity) {
            if (dogs.size() >= maxTeam()) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.HITCH_TROIKA);
            }
        } else if (animal instanceof net.minecraft.world.entity.animal.Wolf) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.HITCH_DOG_TEAM);
            if (dogs.size() >= DogTeam.MAX_DOGS) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.HITCH_DOG_TEAM_FULL);
            }
        }
        return true;
    }

    /** Server: let one dog go; its lead drops as an item. */
    public void unhitch(Entity dog) {
        if (level().isClientSide) return;
        dogs.remove(dog.getUUID());
        if (dog instanceof net.minecraft.world.entity.Leashable leashable && leashable.getLeashHolder() == this) {
            leashable.dropLeash(true, true);
        }
        syncDogs();
    }

    /** Server: let one animal go and put its lead in the player's hand (no lead item drops). */
    public void unhitchToHand(Entity animal, Player player) {
        if (level().isClientSide) return;
        dogs.remove(animal.getUUID());
        if (animal instanceof net.minecraft.world.entity.Leashable leashable && leashable.getLeashHolder() == this) {
            leashable.setLeashedTo(player, true);
        }
        syncDogs();
    }

    /** Server: let every dog go (sneak + empty hand, the sled broken). */
    public void unhitchAll() {
        for (Entity dog : dogEntities()) unhitch(dog);
        dogs.clear();
        syncDogs();
    }

    /** The hitched dogs present in this level, in slot order (server: by UUID, client: by synced id). */
    public List<Entity> dogEntities() {
        List<Entity> out = new java.util.ArrayList<>();
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            for (java.util.UUID id : dogs) {
                Entity e = sl.getEntity(id);
                if (e != null) out.add(e);
            }
        } else {
            String ids = entityData.get(DOGS);
            if (!ids.isEmpty()) {
                for (String part : ids.split(",")) {
                    try {
                        Entity e = level().getEntity(Integer.parseInt(part));
                        if (e != null) out.add(e);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return out;
    }

    private void syncDogs() {
        if (level().isClientSide) return;
        StringBuilder ids = new StringBuilder();
        for (Entity e : dogEntities()) {
            if (ids.length() > 0) ids.append(',');
            ids.append(e.getId());
        }
        if (!ids.toString().equals(entityData.get(DOGS))) entityData.set(DOGS, ids.toString());
    }

    /**
     * Every tick: drop dogs that died or lost their lead, unhitch any stuck far from its slot, and set each dog at
     * its slot ahead of the rope point facing the team heading (the server moves them for everyone; the driver's
     * client also places them locally so a fast team doesn't lag on the driver's screen).
     */
    private void tickTeam(boolean simulating) {
        List<Entity> team = dogEntities();
        if (!level().isClientSide) {
            for (Entity e : List.copyOf(team)) {
                net.minecraft.world.entity.Leashable.LeashData lead = e instanceof net.minecraft.world.entity.Leashable l ? l.getLeashData() : null;
                boolean leadPending = lead != null && lead.leashHolder == null;
                if (!e.isAlive() || lead == null || (!leadPending && lead.leashHolder != this)) {
                    dogs.remove(e.getUUID());
                    team.remove(e);
                }
            }
            syncDogs();
        } else if (!simulating) {
            teamSize = team.size();
            return;
        }
        teamSize = team.size();
        if (team.isEmpty()) {
            gangline.invalidate();
            return;
        }
        double yaw = Math.toRadians(getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double halfLength = tuning().length() / 2;
        double noseX = getX() + fx * halfLength, noseZ = getZ() + fz * halfLength;
        if (!gangline.isReady(team.size())) gangline.reset(noseX, noseZ, getYRot(), team.size(), pairCentres(team));
        double signedForward = observed.x * fx + observed.z * fz;
        double forward = Math.max(0, signedForward);
        LivingEntity driver = getControllingPassenger();
        SledControls controls = driver != null ? getInput() : SledControls.NONE;
        if (signedForward < -0.005) {
            gangline.stepReverse(noseX, noseZ, getYRot());
        } else {
            float maxBend = gangline.maxLineAngle() * 0.85F;
            float targetBend = 0F;
            if (controls.steer() != 0) {
                targetBend = controls.steer() * maxBend;
            } else if (driver != null && (controls.forward() || forward > 0.04)) {
                double relLook = SledPhysics.wrapDegrees(driver.getYRot() - getYRot());
                if (Math.abs(relLook) < 120.0) {
                    targetBend = (float) Mth.clamp(relLook * 0.5, -maxBend, maxBend);
                }
            }
            // During a drift, subtly bias the team toward the turn/travel arc while staying cleanly ahead of the nose.
            double hSpeed = observed.horizontalDistance();
            if (hSpeed > 0.18 && Math.abs(state.slipAngle) > 8F) {
                double velYaw = Math.toDegrees(Math.atan2(-observed.x, observed.z));
                double velRel = SledPhysics.wrapDegrees(velYaw - getYRot());
                if (Math.abs(velRel) < 85.0) {
                    targetBend = (float) Mth.clamp(targetBend * 0.65 + velRel * 0.35, -maxBend, maxBend);
                }
            }
            gangline.alignAhead(noseX, noseZ, getYRot(), targetBend);
        }
        boolean airborne = !onGround() && !onSupport();
        for (int i = 0; i < team.size(); i++) {
            Entity dog = team.get(i);
            double[] slot = gangline.dogPos(i);
            float targetYaw = gangline.dogYaw(i);
            if (forward > 0.03) {
                // subtle natural running sway
                double sway = 0.045 * Math.sin(tickCount * 0.45 + i * 1.9) * Math.min(1, forward / 0.3);
                double ty = Math.toRadians(targetYaw);
                slot = new double[]{slot[0] + Math.cos(ty) * sway, slot[1] + Math.sin(ty) * sway};
            }
            double groundY = supportY(slot[0], slot[1], getY() + 1.5, null);
            groundY = Mth.clamp(groundY, getY() - 1.5, getY() + 1.5);
            double y = airborne
                    ? Math.max(groundY, getY() + 0.05)
                    : (Math.abs(groundY - dog.getY()) < 1.0 ? Mth.lerp(0.6, dog.getY(), groundY) : groundY);
            if (!level().isClientSide && DogTeam.tooFar(Math.sqrt(dog.distanceToSqr(slot[0], dog.getY(), slot[1])))) {
                unhitch(dog);
                continue;
            }
            // bodies turn smoothly; heads look slightly into the turn
            float body = Mth.rotLerp(0.45F, dog.getYRot(), targetYaw);
            float head = body + Mth.clamp(Mth.wrapDegrees(targetYaw - body) * 1.8F, -25F, 25F);
            if (level().isClientSide) {
                double[] at = slot;
                float yawNow = body;
                double yNow = y;
                SledHitch.placeLocally(() -> dog.lerpTo(at[0], yNow, at[1], yawNow, 0, 1));
            } else {
                dog.setPos(slot[0], y, slot[1]);
                dog.setDeltaMovement(Vec3.ZERO);
                dog.resetFallDistance();
                dog.setYRot(body);
            }
            if (dog instanceof LivingEntity living) {
                living.setYBodyRot(body);
                living.setYHeadRot(head);
            }
        }
        onTeamStep(team, forward);
    }

    /** Where each pair of dogs is now (for laying the line out without a jump), or null if none are placed. */
    @Nullable
    private static double[][] pairCentres(List<Entity> team) {
        int pairs = Gangline.pairs(team.size());
        double[][] out = new double[pairs][];
        for (int p = 0; p < pairs; p++) {
            Entity a = team.get(2 * p);
            Entity b = 2 * p + 1 < team.size() ? team.get(2 * p + 1) : a;
            out[p] = new double[]{(a.getX() + b.getX()) / 2, (a.getZ() + b.getZ()) / 2};
        }
        return out;
    }

    // ---- ticking ----------------------------------------------------------------------------------------

    @Override
    public void tick() {
        if (!level().isClientSide && getControllingPassenger() instanceof net.minecraft.server.level.ServerPlayer sp
                && tickCount % 5 == 0) {
            BlockPos below = blockPosition().below();
            net.minecraft.world.level.block.state.BlockState under = level().getBlockState(below);
            net.minecraft.world.level.block.state.BlockState at = level().getBlockState(blockPosition());
            if (isGorkaBlock(under) || isGorkaBlock(at)) {
                com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.GORKA_RIDE);
            }
        }
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0.0F) setDamage(getDamage() - 1.0F);
        if (!level().isClientSide && getControllingPassenger() == null && input != SledControls.NONE) setInput(SledControls.NONE);

        deltaRotation = 0;
        super.tick();
        tickLerp();

        boolean simulating = isControlledByLocalInstance();
        if (simulating) {
            if (!wasSimulating && observedTicks >= 2) setDeltaMovement(observed);
            if (!wasSimulating) gangline.invalidate(); // the side taking over lays the line out where the dogs are
            simulate();
        } else {
            lastHolderPos = null;
        }
        wasSimulating = simulating;

        Vec3 pos = position();
        if (lastPos != null) {
            observed = pos.subtract(lastPos);
            recentSpeeds[tickCount % recentSpeeds.length] = observed.horizontalDistance();
            observedTicks = simulating ? 0 : observedTicks + 1;
        }
        lastPos = pos;

        tickTeam(simulating);
        if (level().isClientSide) {
            tickTilt();
            tickBells();
            tickHooves();
            if (clientEffects != null) clientEffects.tick(this);
        }
        checkInsideBlocks();
        pushNearby();
    }

    /**
     * Client: Sled Bells & hitched Harness Bells play gentle, paced winter melodies with breathing rests instead
     * of random high-pitched ping spam. Harness Bells on hitched animals harmonize softly with the melody (or
     * carry the melody themselves if the sled has no Sled Bells).
     */
    private void tickBells() {
        boolean landed = SledPhysics.isLanding(wasEffectGrounded, effectGrounded, lastObservedY);
        if (landed && clientEffects != null) clientEffects.land(this, -lastObservedY);
        lastObservedY = observed.y;
        wasEffectGrounded = effectGrounded;

        boolean hasHarness = hasHitchedHarnessBells();
        if (!hasBells() && !hasHarness) {
            pendingFlourish = false;
            return;
        }
        if (landed) pendingFlourish = true;

        if (pendingFlourish) {
            pendingFlourish = false;
            float[] chord = bellMelody.tryFlourish();
            if (chord != null) {
                level().playLocalSound(getX(), getY() + 0.5, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.NEUTRAL, 0.22F, chord[0], false);
                level().playLocalSound(getX(), getY() + 0.5, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.NEUTRAL, 0.16F, chord[1], false);
            }
        }

        BellMelody.Beat beat = bellMelody.tick(observed.horizontalDistance());
        if (beat == null) return;
        if (beat.hasMelody()) {
            level().playLocalSound(getX(), getY() + 0.5, getZ(), SoundEvents.NOTE_BLOCK_BELL.value(),
                    SoundSource.NEUTRAL, 0.22F, beat.melodyPitch(), false);
        }
        if (hasHarness && beat.hasHarmony()) {
            level().playLocalSound(getX(), getY() + 0.5, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                    SoundSource.NEUTRAL, 0.18F, beat.harmonyPitch(), false);
        }
    }

    protected boolean hasHitchedHarnessBells() {
        for (Entity animal : dogEntities()) {
            if (com.christmassurvival.wearable.PetGear.has(animal, com.christmassurvival.wearable.ModWearables.HARNESS_BELLS)) {
                return true;
            }
        }
        return false;
    }

    /** Musical bell sequencer for this vehicle (sleigh overrides with a warmer lower transpose). */
    protected BellMelody createBellMelody() {
        return new BellMelody(0);
    }

    /** Lowest pitch of the Sled Bells' jingle (kept for compatibility). */
    protected float bellPitch() {
        return 1.7F;
    }

    /** Client, every tick: lets a subclass make sounds from the observed motion. */
    protected void tickHooves() {
    }

    /** Client: ease the drawn pitch/roll toward the ground under the runners (or the flight path) over ~3 ticks. */
    protected void tickTilt() {
        bodyPitchO = bodyPitch;
        bodyRollO = bodyRoll;
        Ground g = sampleGround();
        float pitch, roll;
        boolean grounded = onGround() || onSupport();
        effectGrounded = grounded;
        effectSurface = g.surface();
        if (grounded) {
            pitch = (float) Mth.clamp(g.pitch(), -SledTuning.MAX_HUG_PITCH, SledTuning.MAX_HUG_PITCH);
            float groundRoll = (float) Mth.clamp(g.roll(), -0.6, 0.6);
            // Visual carve/drift body lean: banks smoothly into curves on snow & ice.
            float maxLean = tuning().driftCapable() ? 0.24f : 0.10f;
            float turnSignal = isControlledByLocalInstance()
                    ? (state.slipAngle / 35f + deltaRotation / 10f)
                    : (Mth.wrapDegrees(getYRot() - yRotO) / 6f) * (float) Math.min(1.0, observed.horizontalDistance() / 0.4);
            float carveLean = Mth.clamp(-turnSignal * maxLean, -maxLean, maxLean);
            roll = Mth.clamp(groundRoll + carveLean, -0.65f, 0.65f);
        } else {
            double h = observed.horizontalDistance();
            pitch = h > 0.02 ? (float) Mth.clamp(Math.atan2(-observed.y, h), -0.5, 0.5) : bodyPitch;
            roll = 0;
        }
        bodyPitch += (pitch - bodyPitch) / 3f;
        bodyRoll += (roll - bodyRoll) / 3f;
    }

    /** Current signed runner slip angle in degrees (client simulating side). */
    public float slipAngle() {
        return state.slipAngle;
    }

    /** Current snow-drift charge [0..1] (client simulating side). */
    public float driftCharge() {
        return state.driftCharge;
    }

    /** Whether boost (tuck / Mush sprint / Gallop Spur / carve-exit boost) is active. */
    public boolean isBoosting() {
        return boostingActive || state.driftBoostTicks > 0 || (level().isClientSide && !isControlledByLocalInstance() && getInput().boost());
    }

    /** Consumes the one-tick cue fired when drift charge reaches boost-ready threshold. */
    public boolean consumeDriftReadyCue() {
        boolean ready = pendingDriftReadyCue;
        pendingDriftReadyCue = false;
        return ready;
    }

    /** Consumes the one-tick cue fired when a carve-exit boost launches. */
    public boolean consumeDriftBoostCue() {
        boolean fired = pendingDriftBoostCue;
        pendingDriftBoostCue = false;
        return fired;
    }

    /** Drawn nose-down pitch (radians, positive = front lower), interpolated. */
    public float bodyPitch(float partialTick) {
        return Mth.lerp(partialTick, bodyPitchO, bodyPitch);
    }

    /** Drawn roll (radians, positive = left side higher), interpolated. */
    public float bodyRoll(float partialTick) {
        return Mth.lerp(partialTick, bodyRollO, bodyRoll);
    }

    /** Client: whether the runners are on the ground this tick (as the tilt sees it). */
    public boolean effectGrounded() {
        return effectGrounded;
    }

    /** Client: the surface under the sled this tick. */
    public Surface effectSurface() {
        return effectSurface;
    }

    /** The block the sled's centre rests on (last ground sample), or null. */
    @Nullable
    public BlockState effectGroundState() {
        return groundState;
    }

    /** Client: the effects' per-sled state. */
    @Nullable
    public Object effectState() {
        return effectState;
    }

    public void setEffectState(@Nullable Object state) {
        effectState = state;
    }

    /** The velocity a non-simulating side sees: the sled's last per-tick movement. */
    public Vec3 observedVelocity() {
        return observed;
    }

    /** Hook for subclasses (e.g. reindeer-pulled sleighs) to retain extra momentum on step-ups. */
    protected double adjustBumpKeep(double baseKeep) {
        return baseKeep;
    }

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
        teamControls = controls;

        // Hybrid mouse steering: smoothly guides heading toward driver's look yaw while moving or accelerating.
        float mouseSteer = 0f;
        if (driver != null && !driverUsingKeySteer && (controls.forward() || controls.boost() || state.horizontalSpeed() > 0.04)) {
            double rel = SledPhysics.wrapDegrees(driver.getYRot() - state.yaw);
            if (Math.abs(rel) > 2.5 && Math.abs(rel) < 120.0) {
                double adjusted = rel - Math.signum(rel) * 2.5;
                mouseSteer = (float) Mth.clamp(adjusted / 32.0, -1.0, 1.0);
            }
        }

        double fwdYawRad = Math.toRadians(state.yaw);
        double fwdSpeedNow = state.vx * (-Math.sin(fwdYawRad)) + state.vz * Math.cos(fwdYawRad);
        boolean teamBoosting = teamSize > 0 && state.tickSprint(controls.boost(), controls.forward() || fwdSpeedNow > 0.15);
        boolean soloBoosting = teamSize == 0 && selfPushAllowed() && controls.boost() && (controls.forward() || state.horizontalSpeed() > 0.5);
        boostingActive = teamBoosting || soloBoosting;

        double[] force = externalForce(ground, teamBoosting);
        SledPhysics.step(tuning(), state, ground, controls, mouseSteer, selfPushAllowed(), teamSize > 0,
                force[0], force[1], force[2]);
        if (state.driftChargedCue) pendingDriftReadyCue = true;
        if (state.driftBoostJustFired) {
            pendingDriftBoostCue = true;
            pendingFlourish = true;
            bellRhythm.shake();
        }
        if (state.justJumped && level().isClientSide) {
            pendingFlourish = true;
            playHopSound();
        }

        deltaRotation = state.yaw - yawBefore;
        setYRot(state.yaw);

        if (bridged && state.vy < 0 && getY() >= groundCentreY - GROUNDED_GAP) {
            // Spanning a hole: don't let the (short) collision box dip into it, or the far edge becomes a wall.
            state.vy = Math.max(state.vy, groundCentreY - getY());
        }
        Vec3 intended = new Vec3(state.vx, state.vy, state.vz);
        Vec3 before = position();
        // Resting between the centre's support and the runner bridge (climbing toward a step): on the ground, so
        // vanilla's step-up runs when the box meets the step instead of a wall hit stopping the vehicle dead.
        if (inBand) setOnGround(true);
        boolean wasGrounded = onGround();
        move(MoverType.SELF, intended);
        if (bridged && getY() < groundCentreY && before.y >= groundCentreY - GROUNDED_GAP) {
            // Spanning a hole: the runner ends hold the sled at the bridge height instead of the box dropping in.
            setPos(getX(), groundCentreY, getZ());
            setOnGround(true);
            resetFallDistance();
        }
        Vec3 moved = position().subtract(before);

        double vx = state.vx, vz = state.vz;
        double rise = moved.y - Math.max(intended.y, 0);
        if (wasGrounded && onGround() && rise > 0.01) {
            double keep = adjustBumpKeep(SledPhysics.bumpLoss(rise, maxUpStep()));
            vx *= keep;
            vz *= keep;
        }
        if (horizontalCollision) {
            double[] hit = onWallHit(intended, moved, vx, vz);
            vx = hit[0];
            vz = hit[1];
        }
        double vy = onGround() ? Math.min(moved.y, state.vy) : verticalCollision ? Math.min(0, moved.y) : state.vy;
        setDeltaMovement(vx, vy, vz);
    }

    /**
     * A horizontal collision with a block. Shallow glancing hits slide along the open axis and gently deflect yaw
     * past trees/corners; blunt hits only crash & eject on extreme downhill sled impacts (never on the sleigh).
     */
    protected double[] onWallHit(Vec3 intended, Vec3 moved, double vx, double vz) {
        SledPhysics.WallHit hit = SledPhysics.deflect(tuning(), intended.x, intended.z, moved.x, moved.z, vx, vz, getYRot());
        if (hit.crashed()) {
            if (level().isClientSide) {
                com.christmassurvival.platform.Services.PLATFORM.sendToServer(new com.christmassurvival.network.SledCrashPayload((float) hit.lostSpeed()));
            } else {
                crash(SledPhysics.clampReportedLoss(hit.lostSpeed(), maxRecentSpeed()), intended);
            }
            return new double[]{0, 0};
        }
        if (hit.deflected()) {
            if (hit.yawDelta() != 0f) {
                setYRot(getYRot() + hit.yawDelta());
                deltaRotation += hit.yawDelta();
            }
            if (level().isClientSide && hit.lostSpeed() > 0.08) {
                level().playLocalSound(getX(), getY() + 0.3, getZ(), SoundEvents.SNOW_STEP, SoundSource.NEUTRAL,
                        0.3F, 0.9F + random.nextFloat() * 0.2F, false);
            }
            return new double[]{hit.vx(), hit.vz()};
        }
        if (level().isClientSide && hit.lostSpeed() > 0.20) {
            bellRhythm.shake();
            level().playLocalSound(getX(), getY() + 0.3, getZ(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL,
                    0.35F, 0.85F + random.nextFloat() * 0.15F, false);
        }
        return new double[]{hit.vx(), hit.vz()};
    }

    private double maxRecentSpeed() {
        double max = 0;
        for (double v : recentSpeeds) max = Math.max(max, v);
        return max;
    }

    /** Server: a crash the driver's client reported. Ignored unless the sender drives a sled. */
    public static void onCrashPacket(ServerPlayer player, float lostSpeed) {
        if (player.getControlledVehicle() instanceof SledEntity sled && Float.isFinite(lostSpeed)) {
            Vec3 v = sled.observed;
            sled.crash(SledPhysics.clampReportedLoss(lostSpeed, sled.maxRecentSpeed()), new Vec3(v.x, 0, v.z));
        }
    }

    public static final byte CRASH_EVENT = 60;

    /**
     * Server: the sled stops dead, its riders are thrown off forward with half its momentum and hurt as if they
     * flew into a wall; clients get {@link #CRASH_EVENT} for the snow burst.
     */
    public void crash(double lostSpeed, Vec3 lastVelocity) {
        if (level().isClientSide || !SledPhysics.isCrash(lostSpeed)) return;
        float damage = SledPhysics.crashDamage(lostSpeed);
        Vec3 throwV = new Vec3(lastVelocity.x * 0.5, 0.25, lastVelocity.z * 0.5);
        for (Entity rider : List.copyOf(getPassengers())) {
            rider.stopRiding();
            rider.setDeltaMovement(throwV);
            rider.hurtMarked = true;
            if (damage > 0) rider.hurt(damageSources().flyIntoWall(), damage);
        }
        setDeltaMovement(Vec3.ZERO);
        onCrashed();
        level().broadcastEntityEvent(this, CRASH_EVENT);
    }

    /** Hook for the dog team (stops) and the bells (shake). */
    protected void onCrashed() {
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CRASH_EVENT) {
            setDeltaMovement(Vec3.ZERO);
            onCrashEffects();
            return;
        }
        super.handleEntityEvent(id);
    }

    /** Client: crash burst (effects). */
    protected void onCrashEffects() {
        bellRhythm.shake();
        pendingFlourish = true;
        if (clientEffects != null) clientEffects.crash(this);
    }

    /**
     * Landing from a jump is never a crash: riders take the vanilla fall damage for the sled's fall, halved, and
     * halved again on snow.
     */
    @Override
    protected void checkFallDamage(double dy, boolean onGround, BlockState state, BlockPos pos) {
        if (onGround) {
            if (fallDistance > 0 && !level().isClientSide) {
                float scale = SledPhysics.landingDamageScale(Surface.of(state));
                for (Entity rider : getPassengers()) rider.causeFallDamage(fallDistance * scale, 1.0F, damageSources().fall());
                onLanded(fallDistance);
            }
            resetFallDistance();
        } else if (dy < 0) {
            fallDistance -= (float) dy;
        }
    }

    /** Hook for the bells (shake on landing). */
    protected void onLanded(float fallDistance) {
    }

    /** Rope and dog-team acceleration this tick (x, y, z). */
    protected double[] externalForce(Ground ground, boolean teamBoosting) {
        double[] f = {0, 0, 0};
        Entity holder = getLeashHolder();
        if (holder != null && holder.level() == level()) {
            Vec3 hp = holder.position();
            Vec3 hv = lastHolderPos == null ? Vec3.ZERO : hp.subtract(lastHolderPos);
            lastHolderPos = hp;
            Vec3 v = getDeltaMovement();
            boolean sameVehicle = holder.getRootVehicle() == this;
            double[] rope = RopeForce.pull(getX(), getY(), getZ(), hp.x, hp.y, hp.z, sameVehicle,
                    hv.x - v.x, hv.y - v.y, hv.z - v.z);
            f[0] += rope[0];
            f[1] += rope[1];
            f[2] += rope[2];
        } else {
            lastHolderPos = null;
        }
        if (teamSize > 0) {
            // Pull along the vehicle's heading (blended gently with the gangline when curving) so steering feels immediate.
            double pullYaw = Math.toRadians(getYRot() + SledPhysics.wrapDegrees(gangline.lineYaw() - getYRot()) * 0.25);
            double tx = -Math.sin(pullYaw), tz = Math.cos(pullYaw);
            Vec3 v = getDeltaMovement();
            double a = teamPull(v.x * tx + v.z * tz, ground, dogEntities(), teamBoosting);
            f[0] += tx * a;
            f[2] += tz * a;
        }
        return f;
    }

    /** The driver may push off with their feet: no dogs and no tow rope. */
    protected boolean selfPushAllowed() {
        return getControllingPassenger() != null && !isLeashed() && teamSize == 0;
    }

    // ---- towing (Leashable) -----------------------------------------------------------------------------

    @Nullable
    @Override
    public net.minecraft.world.entity.Leashable.LeashData getLeashData() {
        return leashData;
    }

    @Override
    public void setLeashData(@Nullable net.minecraft.world.entity.Leashable.LeashData data) {
        this.leashData = data;
    }

    /** The rope force comes only from {@link RopeForce} in the physics step, never vanilla's leash tug. */
    @Override
    public void elasticRangeLeashBehaviour(Entity holder, float distance) {
    }

    @Override
    public void closeRangeLeashBehaviour(Entity holder) {
    }

    /** The rope ties on at the front crossbar. */
    @Override
    protected Vec3 getLeashOffset() {
        return new Vec3(0.0, 0.3, 0.75);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            if (isLeashed()) dropLeash(true, true);
            unhitchAll();
        }
        super.remove(reason);
    }

    private void pushNearby() {
        List<Entity> near = level().getEntities(this, getBoundingBox().inflate(0.2, -0.01, 0.2), EntitySelector.pushableBy(this));
        for (Entity other : near) {
            if (!other.hasPassenger(this) && !hasPassenger(other) && !hasDog(other.getUUID())) push(other);
        }
    }

    // ---- ground -----------------------------------------------------------------------------------------

    private double groundCentreY;
    /** The real support under the centre at the last ground sample (groundCentreY is at or above it). */
    private double centreSupportY;

    /** On the runners: between the centre's real support and the runner bridge (see SledPhysics#isGroundedOnSupport). */
    protected boolean onSupport() {
        return SledPhysics.isGroundedOnSupport(getY(), centreSupportY, groundCentreY, GROUNDED_GAP);
    }

    /** Support heights under the runner ends and sides, and the surface under the centre. */
    protected Ground sampleGround() {
        double yaw = Math.toRadians(getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        VehicleTuning t = tuning();
        double halfLength = t.length() / 2, halfWidth = t.width() / 2;
        double from = getY() + maxUpStep() + 0.05;
        double x = getX(), z = getZ();
        double front = supportY(x + fx * halfLength, z + fz * halfLength, from, null);
        double rear = supportY(x - fx * halfLength, z - fz * halfLength, from, null);
        double left = supportY(x - rx * halfWidth, z - rz * halfWidth, from, null);
        double right = supportY(x + rx * halfWidth, z + rz * halfWidth, from, null);
        BlockState[] under = new BlockState[2]; // [support, block above it]
        double centre = supportY(x, z, from, under);
        // The runner ends carry the sled across a hole or dip shorter than itself.
        centreSupportY = centre;
        groundCentreY = SledPhysics.supportHeight(centre, front, rear, maxUpStep());
        bridged = groundCentreY > centre + 1e-6;
        BlockState support = under[0] == null ? Blocks.AIR.defaultBlockState() : under[0];
        BlockState above = under[1] == null ? Blocks.AIR.defaultBlockState() : under[1];
        groundState = above.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock ? above : under[0];
        Surface surface = isInWater() ? Surface.WATER : Surface.of(support, above);
        return new Ground(front, rear, left, right, surface, t.length(), t.width());
    }

    /** Top of the highest collision shape at (x, z) at or below {@code fromY}, searching 4 blocks down. */
    private double supportY(double x, double z, double fromY, BlockState[] stateOut) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(fromY), Mth.floor(z));
        CollisionContext ctx = CollisionContext.of(this);
        for (int i = 0; i < 5; i++) {
            BlockState st = level().getBlockState(pos);
            VoxelShape shape = st.getCollisionShape(level(), pos, ctx);
            if (!shape.isEmpty()) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                if (top <= fromY + 1e-6) {
                    if (stateOut != null) {
                        stateOut[0] = st;
                        if (stateOut.length > 1) stateOut[1] = level().getBlockState(pos.above());
                    }
                    return top;
                }
            }
            pos.move(Direction.DOWN);
        }
        return fromY - 5;
    }

    // ---- interpolation (non-simulating sides) -----------------------------------------------------------

    /** The side driving the sled owns its velocity; ignore the server's motion echoes. */
    @Override
    public void lerpMotion(double x, double y, double z) {
        if (!isControlledByLocalInstance()) super.lerpMotion(x, y, z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpXRot = xRot;
        lerpSteps = steps;
    }

    @Override
    public double lerpTargetX() { return lerpSteps > 0 ? lerpX : getX(); }

    @Override
    public double lerpTargetY() { return lerpSteps > 0 ? lerpY : getY(); }

    @Override
    public double lerpTargetZ() { return lerpSteps > 0 ? lerpZ : getZ(); }

    @Override
    public float lerpTargetXRot() { return lerpSteps > 0 ? (float) lerpXRot : getXRot(); }

    @Override
    public float lerpTargetYRot() { return lerpSteps > 0 ? (float) lerpYRot : getYRot(); }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            float yawBefore = getYRot();
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYRot, lerpXRot);
            deltaRotation = getYRot() - yawBefore;
            lerpSteps--;
        }
    }

    // ---- save -------------------------------------------------------------------------------------------

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", getColor());
        tag.putBoolean("Bells", hasBells());
        writeLeashData(tag, leashData);
        net.minecraft.nbt.ListTag team = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : dogs) team.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Dogs", team);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Color")) setColor(tag.getInt("Color"));
        setBells(tag.getBoolean("Bells"));
        leashData = readLeashData(tag);
        dogs.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("Dogs", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) dogs.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
    }

    private static boolean isGorkaBlock(net.minecraft.world.level.block.state.BlockState st) {
        return st.getBlock() instanceof com.christmassurvival.block.GorkaIceBlock
                || st.getBlock() instanceof com.christmassurvival.block.GorkaIceSlabBlock
                || st.getBlock() instanceof com.christmassurvival.block.GorkaIceStairsBlock;
    }
}
