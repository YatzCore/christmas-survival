package com.christmassurvival.entity.wildlife;

import com.christmassurvival.block.KamenkaBlockEntity;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Tiny, shy Slavic folklore spirit:
 * - Domovoi (Домовой) quietly adopts a warm Pech Stove cabin.
 * - Bannik (Банник) quietly adopts a warm Russian Banya.
 * Befriended spirits stretch stove fuel, knock softly before Blizzards/raids, and repel Evil Snowmen.
 * Neglected/offended spirits play harmless mischief: rattling pots, snuffing candles, or swapping items
 * between adjacent chests.
 */
public class HearthSpiritEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> MOOD =
            SynchedEntityData.defineId(HearthSpiritEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> HOME_STOVE =
            SynchedEntityData.defineId(HearthSpiritEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private long lastWarnTick = -10000L;
    private int placedOfferingCooldown = 0;

    public HearthSpiritEntity(EntityType<? extends HearthSpiritEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    public HearthSpiritRules.Kind spiritKind() {
        return ModEntities.BANNIK != null && getType() == ModEntities.BANNIK.get()
                ? HearthSpiritRules.Kind.BANNIK
                : HearthSpiritRules.Kind.DOMOVOI;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOOD, 25);
        builder.define(HOME_STOVE, Optional.empty());
    }

    public int getMood() {
        return this.entityData.get(MOOD);
    }

    public void setMood(int mood) {
        this.entityData.set(MOOD, HearthSpiritRules.clampMood(mood));
    }

    public void addMood(int delta) {
        setMood(getMood() + delta);
    }

    public boolean isHappy() {
        return HearthSpiritRules.isHappy(getMood());
    }

    @Nullable
    public BlockPos getHomeStove() {
        return this.entityData.get(HOME_STOVE).orElse(null);
    }

    public void setHomeStove(@Nullable BlockPos pos) {
        this.entityData.set(HOME_STOVE, Optional.ofNullable(pos == null ? null : pos.immutable()));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 4.5f, 1.0, 1.25,
                p -> getMood() < 20));
        this.goalSelector.addGoal(2, new StayNearHomeStoveGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7.0f));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;

        if (placedOfferingCooldown > 0) placedOfferingCooldown--;

        BlockPos stove = getHomeStove();
        if (stove == null && this.tickCount % 60 == 0) {
            setHomeStove(this.blockPosition());
            stove = getHomeStove();
        }
        if (stove == null || !sl.isLoaded(stove)) return;

        long now = sl.getGameTime();
        HearthSpiritRules.Kind kind = spiritKind();
        int mood = getMood();

        // 1. Detect placed offerings (Kasha / Milk & Cookies / Honey Steam) every 60 ticks
        if (this.tickCount % 60 == 0 && placedOfferingCooldown <= 0) {
            if (checkNearbyPlacedOffering(sl, stove, kind)) {
                placedOfferingCooldown = 20 * 60 * 4;
                addMood(30);
                sl.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + 0.25, getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.4f, 1.4f);
            }
        }

        // 2. Fuel stretch every 100 ticks when happy
        if (this.tickCount % 100 == 0) {
            BlockEntity be = sl.getBlockEntity(stove);
            if (kind == HearthSpiritRules.Kind.DOMOVOI && be instanceof PechBlockEntity pech) {
                if (HearthSpiritRules.shouldExtendFuel(mood, pech.fuelTicks())) {
                    pech.extendFuelTicks(HearthSpiritRules.FUEL_STRETCH_BONUS);
                } else if (pech.fuelTicks() <= 0 && pech.heat() <= 0 && sl.random.nextFloat() < 0.2f) {
                    addMood(-1);
                }
            } else if (kind == HearthSpiritRules.Kind.BANNIK && be instanceof KamenkaBlockEntity kamenka) {
                if (HearthSpiritRules.shouldExtendFuel(mood, kamenka.fuelTicks())) {
                    kamenka.extendFuelTicks(HearthSpiritRules.FUEL_STRETCH_BONUS);
                } else if (kamenka.fuelTicks() <= 0 && kamenka.stoneHeat() <= 0 && sl.random.nextFloat() < 0.2f) {
                    addMood(-1);
                }
            }
        }

        // 3. Blizzard / Raid warning knocks every 60 ticks when happy
        if (this.tickCount % 60 == 0) {
            WinterWeatherPhase phase = ChristmasSeason.getServerPhase();
            boolean blizzard = phase == WinterWeatherPhase.BLIZZARD;
            AABB threatBox = new AABB(stove).inflate(22.0);
            boolean raidNearby = !sl.getEntitiesOfClass(EvilSnowmanEntity.class, threatBox).isEmpty()
                    || !sl.getEntitiesOfClass(KrampusEntity.class, threatBox).isEmpty();
            if (HearthSpiritRules.shouldWarnOfDanger(mood, blizzard || raidNearby, now - lastWarnTick)) {
                lastWarnTick = now;
                sl.playSound(null, stove, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.NEUTRAL, 0.55f, 1.45f);
                sl.playSound(null, stove, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, 0.5f, 0.85f);
                String key = kind == HearthSpiritRules.Kind.BANNIK
                        ? "message.christmassurvival.bannik_warning"
                        : "message.christmassurvival.domovoi_warning";
                for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(stove).inflate(14.0))) {
                    sp.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
                }
            }
        }

        // 4. Naughty karma drift every 400 ticks
        if (this.tickCount % 400 == 0) {
            for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(stove).inflate(10.0))) {
                KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(sp));
                if (tier.isNaughty()) {
                    addMood(-4);
                    break;
                }
            }
        }

        // 5. Harmless mischief when neglected/offended (every 200 ticks)
        if (this.tickCount % 200 == 0 && HearthSpiritRules.isMischievous(mood) && sl.random.nextFloat() < 0.45f) {
            performHarmlessMischief(sl, stove);
        }
    }

    private boolean checkNearbyPlacedOffering(ServerLevel sl, BlockPos stove, HearthSpiritRules.Kind kind) {
        if (kind == HearthSpiritRules.Kind.BANNIK
                && sl.getBlockEntity(stove) instanceof KamenkaBlockEntity k && k.hasHoneySteam()) {
            return true;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    cursor.set(stove.getX() + dx, stove.getY() + dy, stove.getZ() + dz);
                    BlockState st = sl.getBlockState(cursor);
                    if (ModBlocks.PLACED_KASHA != null && st.is(ModBlocks.PLACED_KASHA.get())) {
                        return true;
                    }
                    if (kind == HearthSpiritRules.Kind.DOMOVOI
                            && ModBlocks.MILK_AND_COOKIES_PLATE != null && st.is(ModBlocks.MILK_AND_COOKIES_PLATE.get())) {
                        return true;
                    }
                    if (kind == HearthSpiritRules.Kind.BANNIK
                            && ((ModBlocks.PLACED_BORSCHT != null && st.is(ModBlocks.PLACED_BORSCHT.get()))
                            || (ModBlocks.PLACED_BLINY != null && st.is(ModBlocks.PLACED_BLINY.get()))
                            || (ModBlocks.PLACED_UZVAR != null && st.is(ModBlocks.PLACED_UZVAR.get())))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void performHarmlessMischief(ServerLevel sl, BlockPos stove) {
        int roll = sl.random.nextInt(3);
        if (roll == 0) {
            // Snuff one nearby lit candle
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = -2; dy <= 3; dy++) {
                        cursor.set(stove.getX() + dx, stove.getY() + dy, stove.getZ() + dz);
                        BlockState st = sl.getBlockState(cursor);
                        if (st.getBlock() instanceof AbstractCandleBlock && st.getValue(AbstractCandleBlock.LIT)) {
                            sl.setBlock(cursor, st.setValue(AbstractCandleBlock.LIT, false), Block.UPDATE_ALL);
                            sl.playSound(null, cursor, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.1f);
                            sl.sendParticles(ParticleTypes.SMOKE,
                                    cursor.getX() + 0.5, cursor.getY() + 0.6, cursor.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.01);
                            return;
                        }
                    }
                }
            }
        } else if (roll == 1) {
            // Non-destructive swap of 1 item stack between two chests in the same room
            List<ChestBlockEntity> chests = new ArrayList<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = -1; dy <= 2; dy++) {
                        cursor.set(stove.getX() + dx, stove.getY() + dy, stove.getZ() + dz);
                        if (sl.getBlockEntity(cursor) instanceof ChestBlockEntity c) {
                            chests.add(c);
                        }
                    }
                }
            }
            if (chests.size() >= 2) {
                ChestBlockEntity a = chests.get(sl.random.nextInt(chests.size()));
                ChestBlockEntity b = chests.get(sl.random.nextInt(chests.size()));
                if (a != b) {
                    for (int slotA = 0; slotA < a.getContainerSize(); slotA++) {
                        ItemStack stackA = a.getItem(slotA);
                        if (!stackA.isEmpty()) {
                            int slotB = sl.random.nextInt(b.getContainerSize());
                            ItemStack stackB = b.getItem(slotB);
                            a.setItem(slotA, stackB.copy());
                            b.setItem(slotB, stackA.copy());
                            a.setChanged();
                            b.setChanged();
                            sl.playSound(null, b.getBlockPos(), SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.35f, 1.35f);
                            return;
                        }
                    }
                }
            }
        }
        // Fallback: rattle clay pots / stove lid with harmless puffs
        sl.playSound(null, stove, SoundEvents.DECORATED_POT_STEP, SoundSource.BLOCKS, 0.8f, 0.85f + sl.random.nextFloat() * 0.3f);
        sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 5, 0.25, 0.2, 0.25, 0.02);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int delta = HearthSpiritRules.offeringMoodDelta(spiritKind(), stack);
        if (delta > 0) {
            if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
                addMood(delta);
                stack.consume(1, player);
                sl.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + 0.2, getZ(), 6, 0.25, 0.2, 0.25, 0.02);
                sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.65f, 1.3f);
                if (player instanceof ServerPlayer sp) {
                    if (isHappy()) {
                        com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.BEFRIEND_HEARTH_SPIRIT);
                    }
                    String key = isHappy()
                            ? "message.christmassurvival.spirit_happy"
                            : "message.christmassurvival.spirit_pleased";
                    sp.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean res = super.hurt(source, amount);
        if (res && source.getEntity() instanceof Player) {
            addMood(-35);
        }
        return res;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Mood", getMood());
        BlockPos home = getHomeStove();
        if (home != null) {
            tag.putInt("HomeX", home.getX());
            tag.putInt("HomeY", home.getY());
            tag.putInt("HomeZ", home.getZ());
        }
        tag.putInt("OfferingCd", placedOfferingCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mood")) setMood(tag.getInt("Mood"));
        if (tag.contains("HomeX") && tag.contains("HomeY") && tag.contains("HomeZ")) {
            setHomeStove(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")));
        }
        if (tag.contains("OfferingCd")) placedOfferingCooldown = Math.max(0, tag.getInt("OfferingCd"));
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.65f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25f;
    }

    private static final class StayNearHomeStoveGoal extends Goal {
        private final HearthSpiritEntity spirit;
        private int timer;

        StayNearHomeStoveGoal(HearthSpiritEntity spirit) {
            this.spirit = spirit;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            BlockPos stove = spirit.getHomeStove();
            return stove != null && spirit.distanceToSqr(stove.getX() + 0.5, stove.getY(), stove.getZ() + 0.5) > 64.0;
        }

        @Override
        public void start() {
            timer = 0;
        }

        @Override
        public void tick() {
            BlockPos stove = spirit.getHomeStove();
            if (stove == null) return;
            if (spirit.distanceToSqr(stove.getX() + 0.5, stove.getY(), stove.getZ() + 0.5) > 196.0) {
                spirit.moveTo(stove.getX() + 0.5, stove.getY() + 1.0, stove.getZ() + 0.5);
                return;
            }
            if (--timer <= 0) {
                timer = 20;
                spirit.getNavigation().moveTo(stove.getX() + 0.5, stove.getY(), stove.getZ() + 0.5, 1.0);
            }
        }
    }
}
