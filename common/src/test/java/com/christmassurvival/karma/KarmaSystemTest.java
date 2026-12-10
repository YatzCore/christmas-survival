package com.christmassurvival.karma;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.client.EnvironmentAcoustics;
import com.christmassurvival.client.SnowyFoliageColor;
import com.christmassurvival.item.SnowShovelItem;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.SeasonMode;
import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.season.WorldSnowEngine;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.Month;

import static org.junit.jupiter.api.Assertions.*;

class KarmaSystemTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void tierBoundariesAreAccurate() {
        assertEquals(KarmaTier.SAINT, KarmaTier.fromScore(150));
        assertEquals(KarmaTier.SAINT, KarmaTier.fromScore(1000));
        assertEquals(KarmaTier.NICE, KarmaTier.fromScore(149));
        assertEquals(KarmaTier.NICE, KarmaTier.fromScore(30));
        assertEquals(KarmaTier.NEUTRAL, KarmaTier.fromScore(29));
        assertEquals(KarmaTier.NEUTRAL, KarmaTier.fromScore(0));
        assertEquals(KarmaTier.NEUTRAL, KarmaTier.fromScore(-29));
        assertEquals(KarmaTier.NAUGHTY, KarmaTier.fromScore(-30));
        assertEquals(KarmaTier.NAUGHTY, KarmaTier.fromScore(-149));
        assertEquals(KarmaTier.WAR_CRIMINAL, KarmaTier.fromScore(-150));
        assertEquals(KarmaTier.WAR_CRIMINAL, KarmaTier.fromScore(-1000));
    }

    @Test
    void scoreClampingAndCooldownWork() {
        PlayerKarmaRecord record = new PlayerKarmaRecord();
        assertTrue(record.recordDeed(DeedType.FEED_ANIMAL.getId(), 10, 100L, 200));
        assertEquals(10, record.getScore());

        // Second feed within cooldown should be rejected
        assertFalse(record.recordDeed(DeedType.FEED_ANIMAL.getId(), 10, 150L, 200));
        assertEquals(10, record.getScore());

        // After cooldown passes, it records and coalesces with previous entry
        assertTrue(record.recordDeed(DeedType.FEED_ANIMAL.getId(), 10, 350L, 200));
        assertEquals(20, record.getScore());
        assertEquals(1, record.getHistory().size());
        assertEquals(2, record.getHistory().get(0).count());
        assertEquals(20, record.getHistory().get(0).delta());

        // Clamp upper and lower bounds
        record.setScore(5000);
        assertEquals(PlayerKarmaRecord.MAX_SCORE, record.getScore());
        record.setScore(-5000);
        assertEquals(PlayerKarmaRecord.MIN_SCORE, record.getScore());
    }

    @Test
    void historyRingBufferAndNbtRoundTrip() {
        PlayerKarmaRecord record = new PlayerKarmaRecord();
        for (int i = 0; i < 35; i++) {
            record.recordDeed("deed_" + i, -5, i * 5000L, 0);
        }
        assertEquals(PlayerKarmaRecord.MAX_HISTORY, record.getHistory().size());
        assertEquals("deed_34", record.getHistory().get(0).deedId());

        record.setLastDeliveryDay(12L);
        record.setLastTreatDay(14L);
        record.setPendingMorningDelivery(true);

        CompoundTag saved = record.save();
        PlayerKarmaRecord loaded = PlayerKarmaRecord.load(saved);

        assertEquals(record.getScore(), loaded.getScore());
        assertEquals(12L, loaded.getLastDeliveryDay());
        assertEquals(14L, loaded.getLastTreatDay());
        assertTrue(loaded.isPendingMorningDelivery());
        assertEquals(PlayerKarmaRecord.MAX_HISTORY, loaded.getHistory().size());
        assertEquals("deed_34", loaded.getHistory().get(0).deedId());
    }

    @Test
    void expandedDeedsHaveExpectedPolarityAndLookup() {
        DeedType[] newSins = {
                DeedType.KILL_WANDERING_TRADER,
                DeedType.TRAMPLE_CROPS,
                DeedType.ECOLOGICAL_CRIME,
                DeedType.EVICT_VILLAGER,
                DeedType.ARSON,
                DeedType.RECKLESS_TNT
        };
        for (DeedType sin : newSins) {
            assertTrue(sin.getDefaultDelta() < 0, sin.name() + " should be negative");
            assertEquals(sin, DeedType.byId(sin.getId()));
        }

        DeedType[] newGoodDeeds = {
                DeedType.TAME_PET,
                DeedType.BUILD_GOLEM,
                DeedType.HELP_WILDLIFE
        };
        for (DeedType good : newGoodDeeds) {
            assertTrue(good.getDefaultDelta() > 0, good.name() + " should be positive");
            assertEquals(good, DeedType.byId(good.getId()));
        }
    }

    @Test
    void treeStagesAndStarRequirementsAreConsistent() {
        assertEquals(StarTier.SMALL_STAR, TreeStage.POTTED.getRequiredStarTier());
        assertEquals(StarTier.SMALL_STAR, TreeStage.SMALL.getRequiredStarTier());
        assertEquals(StarTier.GOLDEN_STAR, TreeStage.MEDIUM.getRequiredStarTier());
        assertEquals(StarTier.GRAND_STAR, TreeStage.BIG.getRequiredStarTier());
        assertEquals(StarTier.GRAND_STAR, TreeStage.HUGE.getRequiredStarTier());

        assertNull(TreeStage.POTTED.nextBoneMealStage());
        assertEquals(TreeStage.MEDIUM, TreeStage.SMALL.nextBoneMealStage());
        assertEquals(TreeStage.BIG, TreeStage.MEDIUM.nextBoneMealStage());
        assertNull(TreeStage.BIG.nextBoneMealStage());
        assertNull(TreeStage.HUGE.nextBoneMealStage());

        assertEquals(7, TreeDecorationSlot.values().length);
        assertTrue(DeedType.DECORATE_TREE.getDefaultDelta() > 0);

        // Red Star fits every stage and scales delivery/grand bonuses to the tree's stage
        for (TreeStage stage : TreeStage.values()) {
            assertTrue(StarTier.RED_STAR.fits(stage));
            assertEquals(stage.getRequiredStarTier().getDeliveryRadiusBonus(), StarTier.RED_STAR.getDeliveryRadiusBonus(stage));
        }
        assertFalse(StarTier.RED_STAR.countsAsGrandFor(TreeStage.MEDIUM));
        assertTrue(StarTier.RED_STAR.countsAsGrandFor(TreeStage.BIG));
        assertTrue(StarTier.RED_STAR.countsAsGrandFor(TreeStage.HUGE));
    }

    @Test
    void wallStrandLeftAndRightDirectionsMatchModelAxes() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (Direction wallDir : Direction.Plane.HORIZONTAL) {
            Direction left = WallStrandBlock.leftDir(wallDir);
            Direction right = WallStrandBlock.rightDir(wallDir);

            assertTrue(left.getAxis().isHorizontal());
            assertTrue(right.getAxis().isHorizontal());
            assertEquals(left.getOpposite(), right);
            assertNotEquals(wallDir.getAxis(), left.getAxis());
        }
        // For wallDir=SOUTH (mounted on south wall z=16, facing north), JSON x=0 is WEST and x=16 is EAST
        assertEquals(Direction.WEST, WallStrandBlock.leftDir(Direction.SOUTH));
        assertEquals(Direction.EAST, WallStrandBlock.rightDir(Direction.SOUTH));
        assertEquals(Direction.EAST, WallStrandBlock.leftDir(Direction.NORTH));
        assertEquals(Direction.WEST, WallStrandBlock.rightDir(Direction.NORTH));
        assertEquals(Direction.NORTH, WallStrandBlock.leftDir(Direction.WEST));
        assertEquals(Direction.SOUTH, WallStrandBlock.rightDir(Direction.WEST));
        assertEquals(Direction.SOUTH, WallStrandBlock.leftDir(Direction.EAST));
        assertEquals(Direction.NORTH, WallStrandBlock.rightDir(Direction.EAST));

        // Verify StrandFace combinations
        assertEquals(WallStrandBlock.StrandFace.SINGLE, WallStrandBlock.StrandFace.of(false, false));
        assertEquals(WallStrandBlock.StrandFace.LEFT, WallStrandBlock.StrandFace.of(true, false));
        assertEquals(WallStrandBlock.StrandFace.RIGHT, WallStrandBlock.StrandFace.of(false, true));
        assertEquals(WallStrandBlock.StrandFace.BOTH, WallStrandBlock.StrandFace.of(true, true));
    }

    @Test
    void christmasSeasonModesWeatherPhasesSleighAndDiscountsWork() {
        assertEquals(SeasonMode.ALWAYS_ON, SeasonMode.byId("always_on"));
        assertEquals(SeasonMode.DECEMBER_ONLY, SeasonMode.byId("december_only"));
        assertEquals(SeasonMode.OFF, SeasonMode.byId("off"));
        assertEquals(SeasonMode.ALWAYS_ON, SeasonMode.byId("unknown_fallback"));

        LocalDate july = LocalDate.of(2026, Month.JULY, 15);
        LocalDate dec24 = LocalDate.of(2026, Month.DECEMBER, 24);
        assertTrue(SeasonMode.ALWAYS_ON.isActiveOn(july));
        assertFalse(SeasonMode.DECEMBER_ONLY.isActiveOn(july));
        assertTrue(SeasonMode.DECEMBER_ONLY.isActiveOn(dec24));
        assertFalse(SeasonMode.OFF.isActiveOn(dec24));

        // Weather phase parsing
        for (WinterWeatherPhase p : WinterWeatherPhase.values()) {
            assertEquals(p, WinterWeatherPhase.byId(p.getId()));
        }

        // Sleigh schedule: rare Easter egg (~1 in 6 nights, never back-to-back) and every other night on Dec 24-25
        int scheduledInSix = 0;
        for (long d = 1L; d <= 6L; d++) {
            if (ChristmasSeason.isScheduledSleighDay(d, 3, july)) scheduledInSix++;
        }
        assertEquals(1, scheduledInSix);
        assertTrue(ChristmasSeason.isScheduledSleighDay(2L, 3, dec24));
        assertFalse(ChristmasSeason.isScheduledSleighDay(1L, 3, dec24));

        // Villager holiday karma price delta curve
        int saint = ChristmasSeason.villagerPriceDeltaForTier(KarmaTier.SAINT);
        int nice = ChristmasSeason.villagerPriceDeltaForTier(KarmaTier.NICE);
        int neutral = ChristmasSeason.villagerPriceDeltaForTier(KarmaTier.NEUTRAL);
        int naughty = ChristmasSeason.villagerPriceDeltaForTier(KarmaTier.NAUGHTY);
        int warCrim = ChristmasSeason.villagerPriceDeltaForTier(KarmaTier.WAR_CRIMINAL);
        assertTrue(saint < nice && nice < neutral && neutral == 0 && neutral < naughty && naughty < warCrim);
    }

    @Test
    void snowShovelTiersScaleCleanlyFromWoodToNetherite() {
        int woodVol = SnowShovelItem.SWATH_WOOD.volume();
        int stoneVol = SnowShovelItem.SWATH_STONE.volume();
        int ironVol = SnowShovelItem.SWATH_IRON.volume();
        int goldVol = SnowShovelItem.SWATH_GOLD.volume();
        int diamondVol = SnowShovelItem.SWATH_DIAMOND.volume();
        int netheriteVol = SnowShovelItem.SWATH_NETHERITE.volume();

        assertTrue(woodVol < stoneVol && stoneVol < ironVol && ironVol == goldVol
                && ironVol < diamondVol && diamondVol < netheriteVol);
        assertTrue(SnowShovelItem.SWATH_GOLD.bonusSnowballs());
        assertFalse(SnowShovelItem.SWATH_IRON.bonusSnowballs());
        assertEquals(5, SnowShovelItem.SWATH_NETHERITE.width());
        assertEquals(3, SnowShovelItem.SWATH_NETHERITE.depth());
        assertEquals(3, SnowShovelItem.SWATH_NETHERITE.height());
    }

    @Test
    void snowloggedEligibilitySlumpingAndWadingPhysicsAreAccurate() {
        // Flora & fences eligible for snowlogging
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.SHORT_GRASS.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.FERN.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.DANDELION.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.POPPY.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.OAK_SAPLING.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.OAK_FENCE.defaultBlockState()));
        assertTrue(SnowloggedBlock.canSnowlog(Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER)));
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER)));

        // Crops, torches, doors, snow blocks, and full blocks strictly protected
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.WHEAT.defaultBlockState()));
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.TORCH.defaultBlockState()));
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.OAK_DOOR.defaultBlockState()));
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.SNOW_BLOCK.defaultBlockState()));
        assertFalse(SnowloggedBlock.canSnowlog(Blocks.GRASS_BLOCK.defaultBlockState()));

        // Slumping rules
        assertFalse(SnowIcePhysics.shouldSlump(2, 0));
        assertTrue(SnowIcePhysics.shouldSlump(3, 0));
        assertTrue(SnowIcePhysics.shouldSlump(6, 2));
        assertFalse(SnowIcePhysics.shouldSlump(5, 3));

        // Deep snow wading slowdown & Leather Boots snowshoe bonus
        assertEquals(1.0f, SnowIcePhysics.wadingSpeedMultiplier(3, false));
        assertTrue(SnowIcePhysics.wadingSpeedMultiplier(4, false) < 1.0f);
        assertTrue(SnowIcePhysics.wadingSpeedMultiplier(7, false) < SnowIcePhysics.wadingSpeedMultiplier(4, false));
        assertTrue(SnowIcePhysics.wadingSpeedMultiplier(7, true) > SnowIcePhysics.wadingSpeedMultiplier(7, false));
    }

    @Test
    void realisticWeatherProgressionAndWorldSnowContinuityWork() {
        // 1. Blizzards NEVER jump out of CLEAR or LIGHT_SNOW; they build through HEAVY_SNOW
        assertEquals(WinterWeatherPhase.LIGHT_SNOW, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.CLEAR, true, true, 0.0f));
        assertEquals(WinterWeatherPhase.HEAVY_SNOW, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.LIGHT_SNOW, true, true, 0.0f));
        assertEquals(WinterWeatherPhase.CLEAR, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.LIGHT_SNOW, false, false, 0.99f));

        // 2. HEAVY_SNOW may escalate into BLIZZARD OR taper gently back to LIGHT_SNOW
        assertEquals(WinterWeatherPhase.BLIZZARD, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.HEAVY_SNOW, true, false, 0.10f));
        assertEquals(WinterWeatherPhase.LIGHT_SNOW, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.HEAVY_SNOW, false, false, 0.95f));

        // 3. BLIZZARD ALWAYS eases gradually through BLIZZARD_EASING -> AFTER_BLIZZARD_CALM -> CLEAR
        assertEquals(WinterWeatherPhase.BLIZZARD_EASING, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.BLIZZARD, false, false, 0.5f));
        assertEquals(WinterWeatherPhase.AFTER_BLIZZARD_CALM, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.BLIZZARD_EASING, false, false, 0.5f));
        assertEquals(WinterWeatherPhase.CLEAR, ChristmasSeasonManager.pickNextPhase(WinterWeatherPhase.AFTER_BLIZZARD_CALM, true, true, 0.0f));

        // 4. Smooth continuous meteorological fog & wind curves (no abrupt potion-like snap!)
        assertEquals(0.0f, WinterWeatherPhase.CLEAR.targetFog(0.5f));
        assertEquals(0.0f, WinterWeatherPhase.AFTER_BLIZZARD_CALM.targetFog(0.5f));
        assertTrue(WinterWeatherPhase.HEAVY_SNOW.targetFog(0.5f) > WinterWeatherPhase.LIGHT_SNOW.targetFog(0.5f));
        assertTrue(WinterWeatherPhase.BLIZZARD.targetFog(0.5f) > WinterWeatherPhase.HEAVY_SNOW.targetFog(1.0f));
        assertTrue(WinterWeatherPhase.BLIZZARD_EASING.targetFog(0.0f) > WinterWeatherPhase.BLIZZARD_EASING.targetFog(0.5f));
        assertTrue(WinterWeatherPhase.BLIZZARD_EASING.targetFog(0.5f) > WinterWeatherPhase.BLIZZARD_EASING.targetFog(1.0f));
        assertEquals(0.0f, WinterWeatherPhase.BLIZZARD_EASING.targetFog(1.0f), 0.001f);

        // 5. Continuous world-space snow blanket across chunk borders (x=15 vs x=16)
        float n15 = WorldSnowEngine.snowBlanketNoise(15, 24);
        float n16 = WorldSnowEngine.snowBlanketNoise(16, 24);
        assertTrue(Math.abs(n16 - n15) < 0.20f, "Noise must be continuous across chunk borders");

        assertEquals(0, WorldSnowEngine.computeTargetLayers(10, 20, 0.0f, false, false));
        // At depth 1.0, 100% of open terrain has at least 1 layer
        for (int x = 0; x < 32; x++) {
            assertTrue(WorldSnowEngine.computeTargetLayers(x, x * 3, 1.0f, false, false) >= 1);
            assertTrue(WorldSnowEngine.computeTargetLayers(x, x * 3, 4.0f, false, true) <= 2, "Leaves capped at <=2 layers");
        }
        // Banked walls/doors during deep blizzard build 2nd-block drifts (>8 layers)
        assertTrue(WorldSnowEngine.computeTargetLayers(4, 4, 4.0f, true, false) > 8);

        // 6. Real wind speeds per mode & shifting multi-vector storm angles
        float calmSpd = ChristmasSeason.computeWindParticleSpeed(WinterWeatherPhase.AFTER_BLIZZARD_CALM.targetWind(0.5f), 0.0f);
        float lightSpd = ChristmasSeason.computeWindParticleSpeed(WinterWeatherPhase.LIGHT_SNOW.targetWind(0.5f), 0.0f);
        float heavySpd = ChristmasSeason.computeWindParticleSpeed(WinterWeatherPhase.HEAVY_SNOW.targetWind(0.5f), 0.0f);
        float blizzardSpd = ChristmasSeason.computeWindParticleSpeed(WinterWeatherPhase.BLIZZARD.targetWind(0.5f), 0.0f);
        assertTrue(calmSpd < lightSpd && lightSpd < heavySpd && heavySpd < blizzardSpd,
                "Each snow mode must have a clearly distinct wind speed");

        float wx0 = ChristmasSeason.windDirX(0L, 1.0f);
        float wz0 = ChristmasSeason.windDirZ(0L, 1.0f);
        assertEquals(1.0f, (float) Math.hypot(wx0, wz0), 0.001f);
        float wxLater = ChristmasSeason.windDirX(110L, 1.0f);
        float wzLater = ChristmasSeason.windDirZ(110L, 1.0f);
        assertEquals(1.0f, (float) Math.hypot(wxLater, wzLater), 0.001f);
        assertTrue(Math.hypot(wxLater - wx0, wzLater - wz0) > 0.15, "Blizzard wind vector should visibly shift within seconds");

        // 7. Physical blizzard wind push on player (0 indoors / light snow, stronger airborne & on ice, crouching braces)
        assertEquals(0.0f, ChristmasSeason.computePlayerWindPush(0.30f, 1.0f, 0.5f, true, false, false));
        assertEquals(0.0f, ChristmasSeason.computePlayerWindPush(1.0f, 0.0f, 0.5f, true, false, false));
        float groundedPush = ChristmasSeason.computePlayerWindPush(1.0f, 1.0f, 0.5f, true, false, false);
        float airbornePush = ChristmasSeason.computePlayerWindPush(1.0f, 1.0f, 0.5f, false, false, false);
        float sneakingPush = ChristmasSeason.computePlayerWindPush(1.0f, 1.0f, 0.5f, true, true, false);
        float icePush = ChristmasSeason.computePlayerWindPush(1.0f, 1.0f, 0.5f, true, false, true);
        assertTrue(groundedPush > 0.015f);
        assertTrue(airbornePush > groundedPush * 1.4f);
        assertTrue(sneakingPush < groundedPush * 0.4f);
        assertTrue(icePush > groundedPush * 1.2f);

        // 7. 3D environmental acoustics: sealed room < open door < standing beside wall < open field (1.0)
        float sealedRoom = EnvironmentAcoustics.computeAcousticExposure(0.0f, 0, 8, 0.0f);
        float roomWithWindows = EnvironmentAcoustics.computeAcousticExposure(0.0f, 0, 8, 0.5f);
        float openDoorFar = EnvironmentAcoustics.computeAcousticExposure(0.0f, 2, 5, 0.0f);
        float openDoorNear = EnvironmentAcoustics.computeAcousticExposure(0.0f, 2, 1, 0.0f);
        float largeBrokenWall = EnvironmentAcoustics.computeAcousticExposure(0.15f, 10, 2, 0.0f);
        float rightOutsideWall = EnvironmentAcoustics.computeAcousticExposure(0.50f, 12, 1, 0.0f);
        float openField = EnvironmentAcoustics.computeAcousticExposure(1.0f, 16, 1, 0.0f);

        assertEquals(0.0f, sealedRoom, 0.001f);
        assertTrue(roomWithWindows > sealedRoom && roomWithWindows < 0.12f);
        assertTrue(openDoorFar > roomWithWindows && openDoorNear > openDoorFar);
        assertTrue(largeBrokenWall > openDoorNear);
        assertTrue(rightOutsideWall > openDoorNear && rightOutsideWall < 0.85f,
                "Stepping just outside doorway should NOT jump immediately to 100% loudness");
        assertEquals(1.0f, openField, 0.001f);
    }

    @Test
    void snowyLeavesCanopyGradientAndUnderTreeSnowWork() {
        // 1. Exclusions: inactive season, indoors, heated near torch, dry biome
        assertEquals(0.0f, SnowyFoliageColor.computeFrostAmount(false, 2.0f, 2, 2, true, 15, 0, false, 0.5f));
        assertEquals(0.0f, SnowyFoliageColor.computeFrostAmount(true, 2.0f, 0, 0, false, 2, 0, false, 0.5f));
        assertEquals(0.0f, SnowyFoliageColor.computeFrostAmount(true, 2.0f, 2, 1, true, 15, 13, false, 0.5f));
        assertEquals(0.0f, SnowyFoliageColor.computeFrostAmount(true, 2.0f, 0, 0, true, 15, 0, true, 0.5f));

        // 2. Strict 3D canopy frost gradient: directSnowCap > upperExposed > midCanopy > shelteredUnderside > 0
        float cap = SnowyFoliageColor.computeFrostAmount(true, 1.2f, 2, 1, true, 15, 0, false, 0.5f);
        float upper = SnowyFoliageColor.computeFrostAmount(true, 1.2f, 0, 1, true, 14, 0, false, 0.5f);
        float mid = SnowyFoliageColor.computeFrostAmount(true, 1.2f, 0, 1, false, 10, 0, false, 0.5f);
        float under = SnowyFoliageColor.computeFrostAmount(true, 1.2f, 0, 0, false, 4, 0, false, 0.5f);
        assertTrue(cap > upper && upper > mid && mid > under && under > 0.0f,
                "Canopy gradient must satisfy snowCap > upper > mid > underside > 0");

        // 3. Winter frost color blending preserves exact base RGB at 0.0 and approaches winter white at 1.0
        int spruceRgb = 0x619961;
        assertEquals(spruceRgb, SnowyFoliageColor.blendWinterFrost(spruceRgb, 0.0f, true));
        int frosted = SnowyFoliageColor.blendWinterFrost(spruceRgb, 0.92f, true);
        int fr = (frosted >> 16) & 0xFF;
        int fg = (frosted >> 8) & 0xFF;
        int fb = frosted & 0xFF;
        assertTrue(fr >= 210 && fg >= 220 && fb >= 230, "Heavy frosted leaf tint should be crisp winter white");

        // 4. Wind-driven under-tree forest floor snow & strict natural-ground / roof protection
        assertEquals(0, WorldSnowEngine.computeUnderTreeTargetLayers(12, 18, 0.10f, false));
        int forestBlanket = 0;
        for (int x = 0; x < 32; x++) {
            int l = WorldSnowEngine.computeUnderTreeTargetLayers(x * 2, x * 3, 2.0f, false);
            assertTrue(l >= 1 && l <= 4, "Under-tree heavy snow should stay natural (1-4 layers)");
            forestBlanket += l;
        }
        assertTrue(forestBlanket >= 32);
        assertTrue(WorldSnowEngine.computeUnderTreeTargetLayers(4, 4, 4.0f, true) <= 5);

        assertTrue(WorldSnowEngine.isNaturalForestGround(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertTrue(WorldSnowEngine.isNaturalForestGround(Blocks.PODZOL.defaultBlockState()));
        assertTrue(WorldSnowEngine.isNaturalForestGround(Blocks.WATER.defaultBlockState()));
        assertFalse(WorldSnowEngine.isNaturalForestGround(Blocks.OAK_PLANKS.defaultBlockState()));
        assertFalse(WorldSnowEngine.isNaturalForestGround(Blocks.SPRUCE_SLAB.defaultBlockState()));
        assertFalse(WorldSnowEngine.isNaturalForestGround(Blocks.COBBLESTONE.defaultBlockState()));
        assertFalse(WorldSnowEngine.isNaturalForestGround(Blocks.GLASS.defaultBlockState()));
    }
}
