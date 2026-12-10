package com.christmassurvival.gift;

import com.christmassurvival.entity.KrampusEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Pure rules governing what can be packed into each GiftBoxTier, how payloads map to Karma,
 * and how mob NBT is sanitized for capture.
 */
public final class GiftCaptureRules {
    public static final float WOODEN_MAX_PASSIVE_HEALTH = 40.0f;

    private GiftCaptureRules() {}

    public enum MobCaptureCheck {
        ALLOWED,
        BOSS_OR_FORBIDDEN,
        NEEDS_WOODEN,
        NEEDS_IRON
    }

    /** Refuses nested gift boxes, Shulker Boxes, Santa's Sack, and other container items. */
    public static boolean canStoreItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        return stack.getItem().canFitInsideContainerItems();
    }

    public static boolean isBossOrForbidden(Mob mob) {
        if (mob == null || !mob.isAlive() || mob.isRemoved()) return true;
        return mob instanceof EnderDragon
                || mob instanceof WitherBoss
                || mob instanceof Warden
                || mob instanceof ElderGuardian
                || mob instanceof KrampusEntity;
    }

    public static boolean isHostileMob(Mob mob) {
        if (mob == null) return false;
        return mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER;
    }

    public static MobCaptureCheck checkMobCapture(GiftBoxTier tier, Mob mob) {
        if (isBossOrForbidden(mob)) {
            return MobCaptureCheck.BOSS_OR_FORBIDDEN;
        }
        boolean hostile = isHostileMob(mob);
        boolean tooToughForWooden = hostile || mob.getMaxHealth() > WOODEN_MAX_PASSIVE_HEALTH;
        return checkMobCapture(tier, tooToughForWooden);
    }

    /** Unit-testable overload without needing a live Mob instance. */
    public static MobCaptureCheck checkMobCapture(GiftBoxTier tier, boolean requiresIron) {
        if (requiresIron) {
            return tier.allowsHostileMobs() ? MobCaptureCheck.ALLOWED : MobCaptureCheck.NEEDS_IRON;
        }
        return tier.allowsPassiveMobs() ? MobCaptureCheck.ALLOWED : MobCaptureCheck.NEEDS_WOODEN;
    }

    /** Resolves which hazard a single catalyst item in the Packing UI can arm as, or null if none. */
    @Nullable
    public static GiftHazardType hazardFromCatalyst(GiftBoxTier tier, ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) return null;
        Item item = stack.getItem();
        GiftHazardType candidate = null;
        if (item == Items.TNT) {
            candidate = tier.allowsExtremeHazards() ? GiftHazardType.SHORT_FUSE_TNT : GiftHazardType.PRIMED_TNT;
        } else if (item == Items.ANVIL || item == Items.CHIPPED_ANVIL || item == Items.DAMAGED_ANVIL) {
            candidate = GiftHazardType.FALLING_ANVIL;
        } else if (item == Items.WATER_BUCKET) {
            candidate = GiftHazardType.WATER;
        } else if (item == Items.POWDER_SNOW_BUCKET) {
            candidate = GiftHazardType.POWDER_SNOW;
        } else if (item == Items.COBWEB) {
            candidate = GiftHazardType.COBWEB;
        } else if (item == Items.LAVA_BUCKET) {
            candidate = GiftHazardType.LAVA;
        } else if (item == Items.FIRE_CHARGE) {
            candidate = GiftHazardType.FIRE_CHARGE;
        }
        if (candidate == null) return null;
        return tier.supportsHazard(candidate) ? candidate : null;
    }

    /** Resolves which hazard a clicked world block corresponds to, or null if not capturable. */
    @Nullable
    public static GiftHazardType hazardFromBlockState(BlockState state) {
        if (state == null) return null;
        if (state.getBlock() instanceof AnvilBlock) return GiftHazardType.FALLING_ANVIL;
        if (state.is(Blocks.COBWEB)) return GiftHazardType.COBWEB;
        if (state.is(Blocks.POWDER_SNOW)) return GiftHazardType.POWDER_SNOW;
        if (state.is(Blocks.WATER) && state.getFluidState().isSource()) return GiftHazardType.WATER;
        if (state.is(Blocks.LAVA) && state.getFluidState().isSource()) return GiftHazardType.LAVA;
        return null;
    }

    /** Sanitizes a captured mob's CompoundTag so it respawns cleanly at a new position/UUID. */
    public static CompoundTag captureMobNbt(Mob mob) {
        CompoundTag tag = new CompoundTag();
        mob.save(tag);
        stripTransientMobTags(tag);
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        tag.putString("id", key.toString());
        return tag;
    }

    public static void stripTransientMobTags(CompoundTag tag) {
        tag.remove("Pos");
        tag.remove("Motion");
        tag.remove("Rotation");
        tag.remove("UUID");
        tag.remove("Passengers");
        tag.remove("leash");
        tag.remove("Leash");
        tag.remove("PortalCooldown");
        tag.remove("Dimension");
    }

    /** Returns true if gifting this payload to another player is a Naughty prank/trap. */
    public static boolean isNaughtyPayload(GiftPayload payload) {
        if (payload == null || !payload.sealed()) return false;
        return switch (payload.kind()) {
            case HAZARD -> true;
            case MOB -> payload.mobHostile();
            case ITEMS, EMPTY -> false;
        };
    }

    /** Returns true if opening this payload counts as stealing someone else's addressed gift. */
    public static boolean isStolenGift(GiftPayload payload, @Nullable UUID openerUuid, @Nullable String openerName) {
        if (payload == null || !payload.sealed()) return false;
        String recipient = payload.recipientName();
        if (recipient == null || recipient.isBlank()) return false;
        if (openerUuid != null && payload.senderUuid().isPresent() && payload.senderUuid().get().equals(openerUuid)) {
            return false; // Sender reclaiming their own gift isn't stealing
        }
        return openerName == null || !recipient.equalsIgnoreCase(openerName.trim());
    }

    public static boolean isSelfOpen(GiftPayload payload, @Nullable UUID openerUuid) {
        return payload != null && openerUuid != null
                && payload.senderUuid().isPresent()
                && payload.senderUuid().get().equals(openerUuid);
    }

    public static boolean isSelfOpen(GiftPayload payload, Player opener) {
        return opener != null && isSelfOpen(payload, opener.getUUID());
    }

    /** Best-effort sound event ID for a captured mob so shaking works without instantiating it. */
    public static String resolveMobSoundId(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return resolveMobSoundId(key.toString());
    }

    public static String resolveMobSoundId(String entityId) {
        if (entityId == null || entityId.isEmpty()) return "";
        return switch (entityId) {
            case "minecraft:creeper" -> "minecraft:entity.creeper.primed";
            case "minecraft:zombie", "minecraft:husk", "minecraft:drowned" -> "minecraft:entity.zombie.ambient";
            case "minecraft:skeleton", "minecraft:stray", "minecraft:bogged" -> "minecraft:entity.skeleton.ambient";
            case "minecraft:spider", "minecraft:cave_spider" -> "minecraft:entity.spider.ambient";
            case "minecraft:enderman" -> "minecraft:entity.enderman.ambient";
            case "minecraft:slime", "minecraft:magma_cube" -> "minecraft:entity.slime.squish_small";
            case "minecraft:witch" -> "minecraft:entity.witch.ambient";
            case "minecraft:blaze" -> "minecraft:entity.blaze.ambient";
            case "minecraft:ghast" -> "minecraft:entity.ghast.ambient";
            case "minecraft:phantom" -> "minecraft:entity.phantom.ambient";
            case "minecraft:pillager" -> "minecraft:entity.pillager.ambient";
            case "minecraft:vindicator" -> "minecraft:entity.vindicator.ambient";
            case "minecraft:evoker" -> "minecraft:entity.evoker.ambient";
            case "minecraft:piglin", "minecraft:piglin_brute" -> "minecraft:entity.piglin.ambient";
            case "minecraft:hoglin" -> "minecraft:entity.hoglin.ambient";
            case "minecraft:silverfish" -> "minecraft:entity.silverfish.ambient";
            case "minecraft:breeze" -> "minecraft:entity.breeze.idle_ground";
            case "minecraft:cow", "minecraft:mooshroom" -> "minecraft:entity.cow.ambient";
            case "minecraft:sheep" -> "minecraft:entity.sheep.ambient";
            case "minecraft:pig" -> "minecraft:entity.pig.ambient";
            case "minecraft:chicken" -> "minecraft:entity.chicken.ambient";
            case "minecraft:wolf" -> "minecraft:entity.wolf.ambient";
            case "minecraft:cat", "minecraft:ocelot" -> "minecraft:entity.cat.ambient";
            case "minecraft:villager" -> "minecraft:entity.villager.ambient";
            case "minecraft:wandering_trader" -> "minecraft:entity.wandering_trader.ambient";
            case "minecraft:iron_golem" -> "minecraft:entity.iron_golem.step";
            case "minecraft:snow_golem" -> "minecraft:block.snow.step";
            case "minecraft:bee" -> "minecraft:entity.bee.loop";
            case "minecraft:fox" -> "minecraft:entity.fox.ambient";
            case "minecraft:rabbit" -> "minecraft:entity.rabbit.ambient";
            case "minecraft:horse", "minecraft:donkey", "minecraft:mule" -> "minecraft:entity.horse.ambient";
            case "minecraft:llama", "minecraft:trader_llama" -> "minecraft:entity.llama.ambient";
            case "minecraft:parrot" -> "minecraft:entity.parrot.ambient";
            case "minecraft:axolotl" -> "minecraft:entity.axolotl.idle_air";
            case "minecraft:frog" -> "minecraft:entity.frog.ambient";
            case "minecraft:goat" -> "minecraft:entity.goat.ambient";
            case "minecraft:panda" -> "minecraft:entity.panda.ambient";
            case "minecraft:polar_bear" -> "minecraft:entity.polar_bear.ambient";
            case "minecraft:bat" -> "minecraft:entity.bat.ambient";
            case "minecraft:squid", "minecraft:glow_squid" -> "minecraft:entity.squid.ambient";
            case "minecraft:pufferfish", "minecraft:cod", "minecraft:salmon", "minecraft:tropical_fish" -> "minecraft:entity.fish.swim";
            case "minecraft:allay" -> "minecraft:entity.allay.ambient_without_item";
            case "minecraft:sniffer" -> "minecraft:entity.sniffer.idle";
            case "minecraft:camel" -> "minecraft:entity.camel.ambient";
            case "minecraft:armadillo" -> "minecraft:entity.armadillo.ambient";
            case "christmassurvival:evil_snowman" -> "minecraft:block.snow.break";
            default -> "";
        };
    }
}
