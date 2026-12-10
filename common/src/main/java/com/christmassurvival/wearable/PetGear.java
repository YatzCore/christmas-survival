package com.christmassurvival.wearable;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.state.BlockState;

/** Pet gear (Jingle Collar, Reindeer Tack, Harness Bells) and winter costumes: who may equip it, what a click does, and what it does while worn. */
public final class PetGear {
    public enum Action { PASS, EQUIP, SWAP, REMOVE }

    public enum SlotAction {
        PASS,
        EQUIP_GEAR,
        SWAP_GEAR,
        EQUIP_COSTUME,
        SWAP_COSTUME,
        REMOVE_COSTUME,
        REMOVE_GEAR
    }

    public static final String NBT_KEY = "christmassurvival:pet_gear";
    public static final String COSTUME_NBT_KEY = "christmassurvival:pet_costume";
    private static final ResourceLocation COLLAR_HEALTH = ChristmasSurvival.id("pet_collar_health");
    private static final ResourceLocation TACK_SPEED = ChristmasSurvival.id("pet_tack_speed");
    private static final ResourceLocation COSTUME_ARMOR = ChristmasSurvival.id("pet_costume_armor");
    private static final ResourceLocation COSTUME_SPEED = ChristmasSurvival.id("pet_costume_speed");

    private PetGear() {}

    public static Action decide(boolean heldIsGear, boolean fits, boolean owner, boolean sneaking,
                                boolean heldIsShears, boolean hasGear) {
        if (!owner) return Action.PASS;
        if (heldIsShears && sneaking && hasGear) return Action.REMOVE;
        if (heldIsGear && fits) return hasGear ? Action.SWAP : Action.EQUIP;
        return Action.PASS;
    }

    public static SlotAction decideSlot(boolean heldIsGear, boolean heldIsCostume, boolean fits, boolean owner,
                                        boolean sneaking, boolean heldIsShears, boolean hasGear, boolean hasCostume) {
        if (!owner) return SlotAction.PASS;
        if (heldIsShears && sneaking) {
            if (hasCostume) return SlotAction.REMOVE_COSTUME;
            if (hasGear) return SlotAction.REMOVE_GEAR;
            return SlotAction.PASS;
        }
        if (heldIsGear && fits) {
            if (heldIsCostume) return hasCostume ? SlotAction.SWAP_COSTUME : SlotAction.EQUIP_COSTUME;
            return hasGear ? SlotAction.SWAP_GEAR : SlotAction.EQUIP_GEAR;
        }
        return SlotAction.PASS;
    }

    public static ItemStack get(Entity entity) {
        return entity instanceof PetGearHolder h ? h.christmassurvival$getPetGear() : ItemStack.EMPTY;
    }

    public static boolean has(Entity entity, ModWearables.Ref<?> gear) {
        return get(entity).is(gear.get());
    }

    public static ItemStack getCostume(Entity entity) {
        return entity instanceof PetGearHolder h ? h.christmassurvival$getPetCostume() : ItemStack.EMPTY;
    }

    public static boolean hasCostume(Entity entity, ModWearables.Ref<?> costume) {
        return getCostume(entity).is(costume.get());
    }

    public static boolean hasAnyCostume(Entity entity) {
        return !getCostume(entity).isEmpty();
    }

    /** Right-click on a pet. Anything but PASS consumes the click (server does the work, client just swings). */
    public static InteractionResult onInteract(Player player, InteractionHand hand, Entity target) {
        if (!(target instanceof PetGearHolder holder)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean isGear = held.getItem() instanceof PetGearItem;
        boolean isCostume = isGear && ((PetGearItem) held.getItem()).getKind().isCostume();
        boolean fits = isGear && ((PetGearItem) held.getItem()).fits(target);
        ItemStack currentGear = holder.christmassurvival$getPetGear();
        ItemStack currentCostume = holder.christmassurvival$getPetCostume();
        SlotAction action = decideSlot(isGear, isCostume, fits, PetGearItem.isTamedBy(target, player),
                player.isSecondaryUseActive(), held.getItem() instanceof ShearsItem,
                !currentGear.isEmpty(), !currentCostume.isEmpty());
        if (action == SlotAction.PASS) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;

        switch (action) {
            case EQUIP_GEAR, SWAP_GEAR -> {
                holder.christmassurvival$setPetGear(held.copyWithCount(1));
                held.consume(1, player);
                if (!currentGear.isEmpty()) player.getInventory().placeItemBackInInventory(currentGear);
                target.level().playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                        SoundSource.NEUTRAL, 0.8f, 1.2f);
            }
            case EQUIP_COSTUME, SWAP_COSTUME -> {
                holder.christmassurvival$setPetCostume(held.copyWithCount(1));
                held.consume(1, player);
                if (!currentCostume.isEmpty()) player.getInventory().placeItemBackInInventory(currentCostume);
                target.level().playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                        SoundSource.NEUTRAL, 0.8f, 1.35f);
            }
            case REMOVE_COSTUME -> {
                holder.christmassurvival$setPetCostume(ItemStack.EMPTY);
                target.spawnAtLocation(currentCostume, 0.5f);
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                target.level().playSound(null, target.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.8f, 1.0f);
            }
            case REMOVE_GEAR -> {
                holder.christmassurvival$setPetGear(ItemStack.EMPTY);
                target.spawnAtLocation(currentGear, 0.5f);
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                target.level().playSound(null, target.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.8f, 1.0f);
            }
            default -> {}
        }
        return InteractionResult.CONSUME;
    }

    /** Harness Bells musical state per pet when running free (hitched pets harmonize with the sled's melody instead). */
    private static final java.util.Map<LivingEntity, Harness> HARNESSES = new java.util.WeakHashMap<>();

    private static final class Harness {
        final com.christmassurvival.vehicle.BellMelody melody = com.christmassurvival.vehicle.BellMelody.forPet();
        double lastX = Double.NaN, lastZ = Double.NaN;
    }

    /**
     * Harness Bells play a cozy, sparse chime melody when the pet runs freely. When hitched to a sled or sleigh,
     * the vehicle itself weaves the Harness Bells into its melody as warm chord harmonies so a team never clashes.
     */
    private static void tickHarness(LivingEntity pet, ServerLevel level, boolean worn) {
        if (!worn) {
            HARNESSES.remove(pet);
            return;
        }
        if (com.christmassurvival.vehicle.SledHitch.isHitched(pet)) {
            return;
        }
        Harness h = HARNESSES.computeIfAbsent(pet, p -> new Harness());
        double moved = Double.isNaN(h.lastX) ? 0 : Math.min(2, Math.hypot(pet.getX() - h.lastX, pet.getZ() - h.lastZ));
        h.lastX = pet.getX();
        h.lastZ = pet.getZ();
        com.christmassurvival.vehicle.BellMelody.Beat beat = h.melody.tick(moved);
        if (beat != null && beat.hasMelody()) {
            level.playSound(null, pet.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL,
                    0.18f, beat.melodyPitch());
        }
    }

    /** Server tick of a pet that can carry gear or a winter costume. */
    public static void tick(LivingEntity pet) {
        if (!(pet instanceof PetGearHolder holder) || !(pet.level() instanceof ServerLevel level)) return;
        ItemStack gear = holder.christmassurvival$getPetGear();
        ItemStack costume = holder.christmassurvival$getPetCostume();
        boolean enabled = ModConfig.get().wearableEffectsEnabled;
        boolean collar = enabled && gear.is(ModWearables.JINGLE_COLLAR.get());
        boolean tack = enabled && gear.is(ModWearables.REINDEER_TACK.get());

        if (collar && pet.tickCount % 8 == 0 && pet.onGround()
                && Math.abs(pet.getX() - pet.xo) + Math.abs(pet.getZ() - pet.zo) > 0.04) {
            level.playSound(null, pet.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL,
                    0.25f, 1.8f + level.random.nextFloat() * 0.3f);
        }
        tickHarness(pet, level, enabled && gear.is(ModWearables.HARNESS_BELLS.get()));
        if (pet.tickCount % 10 != 0) return;

        setModifier(pet, Attributes.MAX_HEALTH, COLLAR_HEALTH, collar ? 4.0 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (collar) keepEffect(pet, MobEffects.REGENERATION, 0);

        boolean snowOrIce = tack && onSnowOrIce(pet);
        setModifier(pet, Attributes.MOVEMENT_SPEED, TACK_SPEED, snowOrIce ? 0.40 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (snowOrIce && level.random.nextFloat() < 0.5f) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, pet.getX(), pet.getY() + 0.1, pet.getZ(), 2, 0.3, 0.05, 0.3, 0.0);
        }

        tickCostume(pet, level, enabled ? costume : ItemStack.EMPTY);
    }

    private static void tickCostume(LivingEntity pet, ServerLevel level, ItemStack costume) {
        boolean parka = !costume.isEmpty() && costume.is(ModWearables.DOG_WINTER_PARKA.get());
        setModifier(pet, Attributes.ARMOR, COSTUME_ARMOR, parka ? 3.0 : 0, AttributeModifier.Operation.ADD_VALUE);

        boolean reindeer = !costume.isEmpty() && costume.is(ModWearables.DOG_REINDEER_COSTUME.get());
        boolean husky = !costume.isEmpty() && costume.is(ModWearables.DOG_HUSKY_VEST.get());
        boolean elf = !costume.isEmpty() && costume.is(ModWearables.CAT_ELF_COSTUME.get());

        double speedBonus = 0;
        if (onSnowOrIce(pet)) {
            if (husky) speedBonus = 0.30;
            else if (elf) speedBonus = 0.25;
            else if (reindeer) speedBonus = 0.15;
        }
        setModifier(pet, Attributes.MOVEMENT_SPEED, COSTUME_SPEED, speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        if (costume.isEmpty()) return;

        if ((reindeer || husky) && onSnowOrIce(pet) && level.random.nextFloat() < 0.45f) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, pet.getX(), pet.getY() + 0.1, pet.getZ(), 1, 0.25, 0.05, 0.25, 0.0);
        }

        if (costume.is(ModWearables.DOG_SANTA_COSTUME.get())) {
            BlockPos pos = pet.blockPosition();
            if (level.getBiome(pos).value().coldEnoughToSnow(pos) || ChristmasSeason.isActive()) {
                keepEffect(pet, MobEffects.DAMAGE_RESISTANCE, 0);
            }
            warmOwner(pet);
        }

        if (elf) {
            keepEffect(pet, MobEffects.JUMP, 0);
            if (pet.getDeltaMovement().horizontalDistanceSqr() > 0.01 && level.random.nextFloat() < 0.4f) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, pet.getX(), pet.getY() + 0.25, pet.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
        }

        if (costume.is(ModWearables.CAT_KNIT_SWEATER.get())) {
            boolean cozyPose = (pet instanceof TamableAnimal t && t.isInSittingPose())
                    || (pet instanceof Cat c && c.isLying());
            if (cozyPose) {
                keepEffect(pet, MobEffects.DAMAGE_RESISTANCE, 0);
                warmOwner(pet);
            }
        }

        if (costume.is(ModWearables.CAT_SNOWMAN_COSTUME.get()) && level.random.nextFloat() < 0.3f) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, pet.getX(), pet.getY() + 0.4, pet.getZ(), 1, 0.3, 0.2, 0.3, 0.0);
        }

        if (costume.is(ModWearables.CAT_KRAMPUS_COSTUME.get())) {
            if (pet.isOnFire()) pet.clearFire();
            if (level.random.nextFloat() < 0.15f) {
                level.sendParticles(level.random.nextBoolean() ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE,
                        pet.getX(), pet.getY() + 0.35, pet.getZ(), 1, 0.18, 0.12, 0.18, 0.01);
            }
        }
    }

    private static void warmOwner(LivingEntity pet) {
        if (pet instanceof TamableAnimal t) {
            LivingEntity owner = t.getOwner();
            if (owner != null && owner.level() == pet.level() && owner.distanceToSqr(pet) <= 64.0 && owner.getTicksFrozen() > 0) {
                owner.setTicksFrozen(0);
            }
        }
    }

    private static void keepEffect(LivingEntity pet, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        MobEffectInstance current = pet.getEffect(effect);
        if (current == null || (current.getAmplifier() <= amplifier && current.getDuration() < 40)) {
            pet.addEffect(new MobEffectInstance(effect, 220, amplifier, true, false));
        }
    }

    private static boolean onSnowOrIce(LivingEntity pet) {
        BlockState feet = pet.level().getBlockState(pet.blockPosition());
        BlockState below = pet.level().getBlockState(pet.getOnPos());
        return feet.is(BlockTags.SNOW) || below.is(BlockTags.SNOW) || WearableEffects.isIce(below);
    }

    private static void setModifier(LivingEntity pet, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                    ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = pet.getAttribute(attribute);
        if (inst == null) return;
        AttributeModifier current = inst.getModifier(id);
        if (amount == 0) {
            if (current != null) {
                inst.removeModifier(id);
                if (pet.getHealth() > pet.getMaxHealth()) pet.setHealth(pet.getMaxHealth());
            }
            return;
        }
        if (current != null && current.amount() == amount) return;
        inst.removeModifier(id);
        inst.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    /** Drops both pet gear and winter costume (on death). */
    public static void dropOnDeath(Entity pet) {
        if (!(pet instanceof PetGearHolder holder) || pet.level().isClientSide()) return;
        ItemStack gear = holder.christmassurvival$getPetGear();
        if (!gear.isEmpty()) {
            holder.christmassurvival$setPetGear(ItemStack.EMPTY);
            pet.spawnAtLocation(gear);
        }
        ItemStack costume = holder.christmassurvival$getPetCostume();
        if (!costume.isEmpty()) {
            holder.christmassurvival$setPetCostume(ItemStack.EMPTY);
            pet.spawnAtLocation(costume);
        }
    }

    /** Reindeer tack and Reindeer Dog Onesie: no fall damage at all. */
    public static boolean cancelsFallDamage(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled
                && (has(entity, ModWearables.REINDEER_TACK) || hasCostume(entity, ModWearables.DOG_REINDEER_COSTUME));
    }

    public static boolean walksOnPowderSnow(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled
                && (has(entity, ModWearables.REINDEER_TACK) || hasAnyCostume(entity));
    }

    public static boolean preventsFreezing(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled && hasAnyCostume(entity);
    }

    public static boolean evilSnowmenIgnore(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled
                && (hasCostume(entity, ModWearables.CAT_SNOWMAN_COSTUME) || hasCostume(entity, ModWearables.CAT_KRAMPUS_COSTUME));
    }

    public static boolean immuneToEvilSnowballs(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled
                && (hasCostume(entity, ModWearables.DOG_WINTER_PARKA)
                || hasCostume(entity, ModWearables.DOG_HUSKY_VEST)
                || hasCostume(entity, ModWearables.CAT_SNOWMAN_COSTUME));
    }

    public static boolean ignoresDeepSnow(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled && hasCostume(entity, ModWearables.DOG_HUSKY_VEST);
    }

    public static boolean immuneToFire(Entity entity) {
        return ModConfig.get().wearableEffectsEnabled && hasCostume(entity, ModWearables.CAT_KRAMPUS_COSTUME);
    }

    /** Owner-only glow through walls for collared pets while the owner sneaks (client). */
    public static boolean glowsFor(Entity pet, Player viewer) {
        if (viewer == null || !viewer.isShiftKeyDown() || !has(pet, ModWearables.JINGLE_COLLAR)) return false;
        if (!PetGearItem.isTamedBy(pet, viewer)) return false;
        return pet.distanceToSqr(viewer) <= 64.0 * 64.0;
    }
}
