package com.christmassurvival.gift;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GiftSoundHintsTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void wrappedBoxesDisguiseContainerSoundAsPaperRustle() {
        RandomSource rng = RandomSource.create(42L);
        // Unwrapped Reinforced sounds like netherite; wrapped Reinforced sounds like paper!
        assertEquals(SoundEvents.NETHERITE_BLOCK_STEP,
                GiftSoundHints.resolveContainerCue(GiftBoxTier.REINFORCED, false, rng).sound());
        assertEquals(SoundEvents.BOOK_PAGE_TURN,
                GiftSoundHints.resolveContainerCue(GiftBoxTier.REINFORCED, true, rng).sound());
        assertEquals(SoundEvents.BOOK_PAGE_TURN,
                GiftSoundHints.resolveContainerCue(GiftBoxTier.IRON, true, rng).sound());
    }

    @Test
    void hazardAndItemAudioCuesAreDistinct() {
        assertEquals(SoundEvents.TNT_PRIMED, GiftSoundHints.resolveHazardCue(GiftHazardType.PRIMED_TNT, 0f).sound());
        assertEquals(SoundEvents.ANVIL_PLACE, GiftSoundHints.resolveHazardCue(GiftHazardType.FALLING_ANVIL, 0f).sound());
        assertEquals(SoundEvents.LAVA_POP, GiftSoundHints.resolveHazardCue(GiftHazardType.LAVA, 0f).sound());
        assertEquals(SoundEvents.BUCKET_EMPTY, GiftSoundHints.resolveHazardCue(GiftHazardType.WATER, 0f).sound());
        assertEquals(SoundEvents.POWDER_SNOW_STEP, GiftSoundHints.resolveHazardCue(GiftHazardType.POWDER_SNOW, 0f).sound());
        assertEquals(SoundEvents.SPIDER_STEP, GiftSoundHints.resolveHazardCue(GiftHazardType.COBWEB, 0f).sound());
        assertEquals(SoundEvents.FIRECHARGE_USE, GiftSoundHints.resolveHazardCue(GiftHazardType.FIRE_CHARGE, 0f).sound());

        assertEquals(SoundEvents.AMETHYST_BLOCK_CHIME,
                GiftSoundHints.resolveItemsCue(List.of(new ItemStack(Items.DIAMOND)), 0f).sound());
        assertEquals(SoundEvents.GLASS_HIT,
                GiftSoundHints.resolveItemsCue(List.of(new ItemStack(Items.POTION)), 0f).sound());
        assertEquals(SoundEvents.BUNDLE_INSERT,
                GiftSoundHints.resolveItemsCue(List.of(new ItemStack(Items.COOKIE)), 0f).sound());
    }

    @Test
    void mobSoundCueResolvesKnownEntityAndFallsBackCleanly() {
        assertEquals(SoundEvents.CREEPER_PRIMED,
                GiftSoundHints.resolveMobCue(GiftCaptureRules.resolveMobSoundId("minecraft:creeper"), true, 0f).sound());
        assertEquals(SoundEvents.SHEEP_AMBIENT,
                GiftSoundHints.resolveMobCue(GiftCaptureRules.resolveMobSoundId("minecraft:sheep"), false, 0f).sound());
        assertEquals(SoundEvents.ZOMBIE_AMBIENT,
                GiftSoundHints.resolveMobCue("", true, 0f).sound());
    }
}
