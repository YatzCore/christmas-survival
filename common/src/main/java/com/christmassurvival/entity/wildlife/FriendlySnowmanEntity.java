package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Customizable Friendly Snowman (Снеговик): dress with a Carrot nose, Coal buttons, Stick arms,
 * dyed Knit Scarf, Bucket / Ushanka / Santa Hat, and tiny Broom or Lantern. Waves at passing players,
 * plays harmless snowball fights when you hold a snowball, and defends your cabin from monsters.
 */
public class FriendlySnowmanEntity extends PathfinderMob implements RangedAttackMob {
    private static final EntityDataAccessor<Boolean> HAS_CARROT =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HAS_COAL =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HAS_ARMS =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SCARF_COLOR =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HAT_TYPE =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HELD_PROP =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAVE_TICKS =
            SynchedEntityData.defineId(FriendlySnowmanEntity.class, EntityDataSerializers.INT);

    private int waveCooldown;
    private int playfulThrowCooldown;

    public FriendlySnowmanEntity(EntityType<? extends FriendlySnowmanEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HAS_CARROT, false);
        builder.define(HAS_COAL, false);
        builder.define(HAS_ARMS, false);
        builder.define(SCARF_COLOR, -1);
        builder.define(HAT_TYPE, FriendlySnowmanRules.HatType.NONE.id);
        builder.define(HELD_PROP, FriendlySnowmanRules.HeldProp.NONE.id);
        builder.define(WAVE_TICKS, 0);
    }

    public boolean hasCarrot() { return entityData.get(HAS_CARROT); }
    public boolean hasCoal() { return entityData.get(HAS_COAL); }
    public boolean hasArms() { return entityData.get(HAS_ARMS); }
    public int getScarfColor() { return entityData.get(SCARF_COLOR); }
    public boolean hasScarf() { return getScarfColor() >= 0; }
    public FriendlySnowmanRules.HatType getHat() { return FriendlySnowmanRules.HatType.byId(entityData.get(HAT_TYPE)); }
    public FriendlySnowmanRules.HeldProp getHeldProp() { return FriendlySnowmanRules.HeldProp.byId(entityData.get(HELD_PROP)); }
    public int getWaveTicks() { return entityData.get(WAVE_TICKS); }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 1.0, 24, 14.0f));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 6, true, false,
                FriendlySnowmanRules::isDefenseTarget));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;

        if (waveCooldown > 0) waveCooldown--;
        if (playfulThrowCooldown > 0) playfulThrowCooldown--;

        int wave = getWaveTicks();
        if (wave > 0) entityData.set(WAVE_TICKS, wave - 1);

        // Cheerful wave when a player walks nearby
        if (waveCooldown <= 0 && tickCount % 10 == 0 && getTarget() == null) {
            Player nearby = level().getNearestPlayer(getX(), getY(), getZ(), 6.5, false);
            if (nearby != null && hasArms()) {
                entityData.set(WAVE_TICKS, 36);
                waveCooldown = 140;
                getLookControl().setLookAt(nearby, 30f, 30f);
                level().playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.NEUTRAL, 0.35f, 1.45f);
            }
        }

        // Harmless snowball fight when no hostile threat is active and nearby player holds a Snowball
        if (playfulThrowCooldown <= 0 && getTarget() == null && tickCount % 15 == 0) {
            Player p = level().getNearestPlayer(getX(), getY(), getZ(), 11.0, false);
            if (p != null && FriendlySnowmanRules.isPlayfulTarget(p) && hasLineOfSight(p)) {
                throwSnowball(p, true);
                playfulThrowCooldown = 46;
            }
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        throwSnowball(target, false);
    }

    private void throwSnowball(LivingEntity target, boolean playful) {
        Snowball ball = new Snowball(level(), this);
        if (playful) {
            ball.addTag("PlayfulSnowball");
        }
        double dx = target.getX() - getX();
        double dy = target.getEyeY() - 1.1 - ball.getY();
        double dz = target.getZ() - getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz) * 0.2;
        ball.shoot(dx, dy + horiz, dz, playful ? 1.1f : 1.45f, playful ? 8.0f : 4.0f);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.8f, playful ? 1.25f : 0.95f);
        level().addFreshEntity(ball);
        entityData.set(WAVE_TICKS, 14);
    }

    public boolean applyCustomItem(Player player, ItemStack stack) {
        if (stack.isEmpty()) return false;
        boolean changed = false;

        if (stack.is(Items.CARROT) && !hasCarrot()) {
            entityData.set(HAS_CARROT, true);
            changed = true;
        } else if ((stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) && !hasCoal()) {
            entityData.set(HAS_COAL, true);
            changed = true;
        } else if (stack.is(Items.STICK) && !hasArms()) {
            entityData.set(HAS_ARMS, true);
            changed = true;
        } else if (ModWearables.KNIT_SCARF != null && stack.is(ModWearables.KNIT_SCARF.get())) {
            int color = DyedItemColor.getOrDefault(stack, 0x3C8527);
            entityData.set(SCARF_COLOR, color & 0xFFFFFF);
            changed = true;
        } else if (stack.getItem() instanceof DyeItem dye && hasScarf()) {
            entityData.set(SCARF_COLOR, dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF);
            changed = true;
        } else if (stack.is(Items.BUCKET)) {
            dropPreviousHat(player);
            entityData.set(HAT_TYPE, FriendlySnowmanRules.HatType.BUCKET.id);
            changed = true;
        } else if (ModWearables.USHANKA != null && stack.is(ModWearables.USHANKA.get())) {
            dropPreviousHat(player);
            entityData.set(HAT_TYPE, FriendlySnowmanRules.HatType.USHANKA.id);
            changed = true;
        } else if (ModWearables.SANTA_HAT != null && stack.is(ModWearables.SANTA_HAT.get())) {
            dropPreviousHat(player);
            entityData.set(HAT_TYPE, FriendlySnowmanRules.HatType.SANTA_HAT.id);
            changed = true;
        } else if (stack.is(Items.WHEAT) && getHeldProp() != FriendlySnowmanRules.HeldProp.BROOM) {
            entityData.set(HELD_PROP, FriendlySnowmanRules.HeldProp.BROOM.id);
            changed = true;
        } else if (FriendlySnowmanRules.isLanternItem(stack) && getHeldProp() != FriendlySnowmanRules.HeldProp.LANTERN) {
            entityData.set(HELD_PROP, FriendlySnowmanRules.HeldProp.LANTERN.id);
            changed = true;
        }

        if (changed) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getEyeY(), getZ(), 6, 0.3, 0.3, 0.3, 0.02);
            }
            playSound(SoundEvents.SNOW_PLACE, 0.7f, 1.3f);
        }
        return changed;
    }

    private void dropPreviousHat(Player player) {
        ItemStack old = hatItemStack(getHat());
        if (!old.isEmpty() && !player.getAbilities().instabuild && !player.getInventory().add(old)) {
            spawnAtLocation(old, 0.6f);
        }
    }

    private static ItemStack hatItemStack(FriendlySnowmanRules.HatType hat) {
        return switch (hat) {
            case BUCKET -> new ItemStack(Items.BUCKET);
            case USHANKA -> ModWearables.USHANKA != null ? new ItemStack(ModWearables.USHANKA.get()) : ItemStack.EMPTY;
            case SANTA_HAT -> ModWearables.SANTA_HAT != null ? new ItemStack(ModWearables.SANTA_HAT.get()) : ItemStack.EMPTY;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (stack.is(Items.SHEARS) && player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                stripAll(player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                playSound(SoundEvents.SHEEP_SHEAR, 0.8f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }

        if (stack.is(Items.SNOWBALL) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                heal(4.0f);
                stack.consume(1, player);
                playSound(SoundEvents.SNOW_PLACE, 0.7f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }

        if (!level().isClientSide() && applyCustomItem(player, stack)) {
            return InteractionResult.CONSUME;
        }
        return FriendlySnowmanRules.isBuildCatalyst(stack) || stack.getItem() instanceof DyeItem
                || stack.is(Items.WHEAT) || FriendlySnowmanRules.isLanternItem(stack)
                ? InteractionResult.sidedSuccess(level().isClientSide())
                : super.mobInteract(player, hand);
    }

    private void stripAll(Player player) {
        if (hasCarrot()) {
            entityData.set(HAS_CARROT, false);
            spawnAtLocation(Items.CARROT);
        }
        if (hasCoal()) {
            entityData.set(HAS_COAL, false);
            spawnAtLocation(Items.COAL);
        }
        if (hasArms()) {
            entityData.set(HAS_ARMS, false);
            spawnAtLocation(Items.STICK);
        }
        if (hasScarf() && ModWearables.KNIT_SCARF != null) {
            ItemStack s = new ItemStack(ModWearables.KNIT_SCARF.get());
            s.set(DataComponents.DYED_COLOR, new DyedItemColor(getScarfColor(), true));
            entityData.set(SCARF_COLOR, -1);
            spawnAtLocation(s);
        }
        dropPreviousHat(player);
        entityData.set(HAT_TYPE, FriendlySnowmanRules.HatType.NONE.id);
        if (getHeldProp() == FriendlySnowmanRules.HeldProp.BROOM) {
            entityData.set(HELD_PROP, FriendlySnowmanRules.HeldProp.NONE.id);
            spawnAtLocation(Items.WHEAT);
        } else if (getHeldProp() == FriendlySnowmanRules.HeldProp.LANTERN) {
            entityData.set(HELD_PROP, FriendlySnowmanRules.HeldProp.NONE.id);
            spawnAtLocation(Items.LANTERN);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean causedByPlayer) {
        super.dropCustomDeathLoot(level, source, causedByPlayer);
        spawnAtLocation(new ItemStack(Items.SNOWBALL, 4));
        if (hasCarrot()) spawnAtLocation(Items.CARROT);
        if (hasCoal()) spawnAtLocation(Items.COAL);
        if (hasArms()) spawnAtLocation(Items.STICK);
        if (hasScarf() && ModWearables.KNIT_SCARF != null) {
            ItemStack s = new ItemStack(ModWearables.KNIT_SCARF.get());
            s.set(DataComponents.DYED_COLOR, new DyedItemColor(getScarfColor(), true));
            spawnAtLocation(s);
        }
        ItemStack hat = hatItemStack(getHat());
        if (!hat.isEmpty()) spawnAtLocation(hat);
        if (getHeldProp() == FriendlySnowmanRules.HeldProp.LANTERN) {
            spawnAtLocation(ModBlocks.ICE_LANTERN != null ? ModBlocks.ICE_LANTERN.get().asItem() : Items.LANTERN);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Carrot", hasCarrot());
        tag.putBoolean("Coal", hasCoal());
        tag.putBoolean("Arms", hasArms());
        tag.putInt("Scarf", getScarfColor());
        tag.putInt("Hat", getHat().id);
        tag.putInt("Prop", getHeldProp().id);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(HAS_CARROT, tag.getBoolean("Carrot"));
        entityData.set(HAS_COAL, tag.getBoolean("Coal"));
        entityData.set(HAS_ARMS, tag.getBoolean("Arms"));
        entityData.set(SCARF_COLOR, tag.contains("Scarf") ? tag.getInt("Scarf") : -1);
        entityData.set(HAT_TYPE, tag.getInt("Hat"));
        entityData.set(HELD_PROP, tag.getInt("Prop"));
    }

    @Override public boolean canFreeze() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Nullable @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SNOW_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SNOW_GOLEM_DEATH; }
}
