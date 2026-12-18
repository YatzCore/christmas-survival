package com.christmassurvival.entity;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The Winter Peddler (Коробейник): a cheerful folklore merchant in a sheepskin Shuba & fur Ushanka
 * carrying a strapped wooden tray of festive mod goods.
 *
 * <ul>
 *   <li><b>Village Resident:</b> Runs a Peddler's Cottage (Лавка Коробейника) in select villages,
 *   never despawns, stays near his cottage counter, and rotates his 10-offer catalog every 2 winter days.</li>
 *   <li><b>Traveling Peddler:</b> Visits survival players in Calm/Clear winter daylight with sleigh-bell
 *   chimes, departing after ~1.5 days once his journey moves on.</li>
 * </ul>
 */
public class WinterPeddlerEntity extends AbstractVillager {
    public static final int TRAVELER_LIFETIME_TICKS = 36_000; // ~1.5 Minecraft days
    public static final int RESIDENT_RESTOCK_TICKS = 48_000;  // 2 Minecraft days

    private boolean residentShopkeeper = false;
    @Nullable
    private BlockPos homePos = null;
    private int despawnDelay = TRAVELER_LIFETIME_TICKS;
    private int restockCooldown = RESIDENT_RESTOCK_TICKS;
    private int bellStepCooldown = 20;

    public WinterPeddlerEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zombie.class, 8.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, KrampusEntity.class, 12.0f, 0.55, 0.55));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, EvilSnowmanEntity.class, 8.0f, 0.5, 0.5));
        this.goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.42));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.35));
        this.goalSelector.addGoal(8, new InteractGoal(this, Player.class, 4.0f, 1.0f));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Mob.class, 8.0f));
    }

    public void configureAsResident(BlockPos cottageHome) {
        this.residentShopkeeper = true;
        this.homePos = cottageHome.immutable();
        this.despawnDelay = 0;
        this.restockCooldown = RESIDENT_RESTOCK_TICKS;
        this.restrictTo(this.homePos, 7);
        this.setPersistenceRequired();
    }

    public boolean isResidentShopkeeper() {
        return residentShopkeeper;
    }

    @Nullable
    public BlockPos getHomePos() {
        return homePos;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isAlive() && !this.isTrading() && !this.isBaby()) {
            if (!this.level().isClientSide()) {
                if (this.getOffers().isEmpty()) {
                    this.updateTrades();
                }
                this.setTradingPlayer(player);
                this.openTradingScreen(player, this.getDisplayName(), 1);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void updateTrades() {
        WinterPeddlerTrades.populateOffers(this.getOffers(), this.random);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), xp));
        }
        if (this.getTradingPlayer() instanceof ServerPlayer sp) {
            KarmaManager.recordDeed(sp, DeedType.FAIR_TRADE);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide() && source.getEntity() instanceof ServerPlayer sp) {
            KarmaManager.recordDeed(sp, DeedType.HARM_VILLAGER);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource cause) {
        if (!this.level().isClientSide() && cause.getEntity() instanceof ServerPlayer sp) {
            KarmaManager.recordDeed(sp, DeedType.KILL_WANDERING_TRADER);
        }
        super.die(cause);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (residentShopkeeper) {
                if (homePos != null && !this.hasRestriction()) {
                    this.restrictTo(homePos, 7);
                }
                if (--restockCooldown <= 0 && !this.isTrading()) {
                    restockCooldown = RESIDENT_RESTOCK_TICKS;
                    this.updateTrades();
                    if (ModSounds.SLEIGH_BELLS != null) {
                        this.playSound(ModSounds.SLEIGH_BELLS.get(), 0.45f, 1.15f);
                    }
                }
            } else {
                if (despawnDelay > 0 && !this.isTrading()) {
                    despawnDelay--;
                    if (despawnDelay == 0) {
                        this.discard();
                        return;
                    }
                }
            }

            // Gentle sleigh-bell jingle while walking
            if (bellStepCooldown > 0) {
                bellStepCooldown--;
            } else if (this.getDeltaMovement().horizontalDistanceSqr() > 0.0025 && ModSounds.SLEIGH_BELLS != null) {
                this.playSound(ModSounds.SLEIGH_BELLS.get(), 0.22f, 1.18f + (this.random.nextFloat() - 0.5f) * 0.14f);
                bellStepCooldown = 36 + this.random.nextInt(24);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTrading() ? SoundEvents.WANDERING_TRADER_TRADE : SoundEvents.WANDERING_TRADER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WANDERING_TRADER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WANDERING_TRADER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean getYesSound) {
        return getYesSound ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.WANDERING_TRADER_YES;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ResidentShopkeeper", residentShopkeeper);
        tag.putInt("DespawnDelay", despawnDelay);
        tag.putInt("RestockCooldown", restockCooldown);
        if (homePos != null) {
            tag.putInt("HomeX", homePos.getX());
            tag.putInt("HomeY", homePos.getY());
            tag.putInt("HomeZ", homePos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.residentShopkeeper = tag.getBoolean("ResidentShopkeeper");
        if (tag.contains("DespawnDelay")) {
            this.despawnDelay = tag.getInt("DespawnDelay");
        }
        if (tag.contains("RestockCooldown")) {
            this.restockCooldown = tag.getInt("RestockCooldown");
        }
        if (tag.contains("HomeX")) {
            this.homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
            if (this.residentShopkeeper) {
                this.restrictTo(this.homePos, 7);
            }
        }
    }
}
