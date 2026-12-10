package com.christmassurvival.gift;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TieredItem;

import java.util.List;

/**
 * Pure-audio sound hints played when shaking a sealed gift box (placed or in-hand).
 * Zero text spoilers: players must listen closely to distinguish diamonds from primed TNT or lava.
 */
public final class GiftSoundHints {
    public static final int SHAKE_COOLDOWN_TICKS = 20;

    private GiftSoundHints() {}

    public record SoundCue(SoundEvent sound, float volume, float pitch) {}

    public static void playShakeSound(ServerLevel level, double x, double y, double z,
                                      GiftBoxTier tier, GiftPayload payload, RandomSource random) {
        // 1. Container rustle/tap: ALWAYS disguised as soft paper rustle when wrapped!
        SoundCue containerCue = resolveContainerCue(tier, payload.isWrapped(), random);
        level.playSound(null, x, y, z, containerCue.sound(), SoundSource.BLOCKS, containerCue.volume(), containerCue.pitch());

        // 2. Muffled payload audio clue
        SoundCue payloadCue = resolvePayloadCue(payload, random);
        level.playSound(null, x, y, z, payloadCue.sound(), SoundSource.BLOCKS, payloadCue.volume(), payloadCue.pitch());
    }

    public static SoundCue resolveContainerCue(GiftBoxTier tier, boolean wrapped, RandomSource random) {
        float jitter = (random.nextFloat() - 0.5f) * 0.1f;
        if (wrapped) {
            return new SoundCue(SoundEvents.BOOK_PAGE_TURN, 0.55f, 1.15f + jitter);
        }
        return switch (tier) {
            case PAPER -> new SoundCue(SoundEvents.BOOK_PAGE_TURN, 0.55f, 1.2f + jitter);
            case WOODEN -> new SoundCue(SoundEvents.WOOD_STEP, 0.45f, 1.05f + jitter);
            case IRON -> new SoundCue(SoundEvents.CHAIN_STEP, 0.35f, 0.9f + jitter);
            case REINFORCED -> new SoundCue(SoundEvents.NETHERITE_BLOCK_STEP, 0.4f, 0.8f + jitter);
        };
    }

    public static SoundCue resolvePayloadCue(GiftPayload payload, RandomSource random) {
        float jitter = (random.nextFloat() - 0.5f) * 0.12f;
        if (payload == null || !payload.hasContent()) {
            return new SoundCue(SoundEvents.WOOD_HIT, 0.3f, 0.7f + jitter);
        }
        return switch (payload.kind()) {
            case HAZARD -> resolveHazardCue(payload.hazard().orElse(GiftHazardType.PRIMED_TNT), jitter);
            case MOB -> resolveMobCue(payload.mobSoundId(), payload.mobHostile(), jitter);
            case ITEMS -> resolveItemsCue(payload.items(), jitter);
            case EMPTY -> new SoundCue(SoundEvents.WOOD_HIT, 0.3f, 0.7f + jitter);
        };
    }

    public static SoundCue resolveHazardCue(GiftHazardType hazard, float jitter) {
        return switch (hazard) {
            case PRIMED_TNT -> new SoundCue(SoundEvents.TNT_PRIMED, 0.48f, 1.15f + jitter);
            case SHORT_FUSE_TNT -> new SoundCue(SoundEvents.TNT_PRIMED, 0.55f, 1.55f + jitter);
            case FALLING_ANVIL -> new SoundCue(SoundEvents.ANVIL_PLACE, 0.32f, 0.72f + jitter);
            case LAVA -> new SoundCue(SoundEvents.LAVA_POP, 0.6f, 0.9f + jitter);
            case WATER -> new SoundCue(SoundEvents.BUCKET_EMPTY, 0.4f, 1.15f + jitter);
            case POWDER_SNOW -> new SoundCue(SoundEvents.POWDER_SNOW_STEP, 0.55f, 1.0f + jitter);
            case COBWEB -> new SoundCue(SoundEvents.SPIDER_STEP, 0.45f, 1.25f + jitter);
            case FIRE_CHARGE -> new SoundCue(SoundEvents.FIRECHARGE_USE, 0.35f, 1.3f + jitter);
        };
    }

    public static SoundCue resolveMobCue(String mobSoundId, boolean hostile, float jitter) {
        if (mobSoundId != null && !mobSoundId.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(mobSoundId);
            if (id != null && BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
                SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(id);
                if (sound != null) {
                    return new SoundCue(sound, 0.45f, 0.96f + jitter);
                }
            }
        }
        // Fallback muffled creature sound
        return hostile
                ? new SoundCue(SoundEvents.ZOMBIE_AMBIENT, 0.38f, 0.85f + jitter)
                : new SoundCue(SoundEvents.CHICKEN_STEP, 0.45f, 1.0f + jitter);
    }

    public static SoundCue resolveItemsCue(List<ItemStack> items, float jitter) {
        if (items == null || items.isEmpty()) {
            return new SoundCue(SoundEvents.WOOD_HIT, 0.3f, 0.7f + jitter);
        }
        ItemStack first = items.get(0);
        Item item = first.getItem();
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        String path = key.getPath();

        // Festive / Christmas Survival items -> subtle jingle
        if ("christmassurvival".equals(key.getNamespace())) {
            return new SoundCue(SoundEvents.NOTE_BLOCK_BELL.value(), 0.35f, 1.5f + jitter);
        }
        // Potions / glass / ender pearls -> soft glass clink
        if (item instanceof PotionItem || item == Items.GLASS_BOTTLE || item == Items.ENDER_PEARL
                || item == Items.ENDER_EYE || path.contains("glass")) {
            return new SoundCue(SoundEvents.GLASS_HIT, 0.4f, 1.35f + jitter);
        }
        // Gems, ingots, tools, armor -> metallic/crystal clink
        if (item instanceof TieredItem || item instanceof ArmorItem
                || item == Items.DIAMOND || item == Items.EMERALD || item == Items.AMETHYST_SHARD
                || path.contains("ingot") || path.contains("nugget") || path.contains("netherite")) {
            return new SoundCue(SoundEvents.AMETHYST_BLOCK_CHIME, 0.45f, 1.25f + jitter);
        }
        // Food -> soft bundle rustle
        if (first.has(DataComponents.FOOD)) {
            return new SoundCue(SoundEvents.BUNDLE_INSERT, 0.5f, 1.15f + jitter);
        }
        // Blocks -> muted thud
        if (item instanceof BlockItem) {
            return new SoundCue(SoundEvents.WOOD_PLACE, 0.38f, 0.9f + jitter);
        }
        // Default light rattle
        return new SoundCue(SoundEvents.BUNDLE_INSERT, 0.45f, 1.0f + jitter);
    }
}
