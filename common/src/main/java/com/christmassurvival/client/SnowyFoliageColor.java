package com.christmassurvival.client;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WorldSnowEngine;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Thread-safe, Sodium 0.8.14 & NeoForge compatible {@link BlockColor} for snowy & frosted leaves.
 * Uses only {@link BlockAndTintGetter} methods (compatible with Sodium's {@code LevelSlice} chunk-meshing
 * worker threads) to produce a realistic 3D tree-canopy gradient:
 * - Direct snow-capped top leaves -> crisp snow white
 * - Upper exposed & outer boughs -> frosted silver-evergreen
 * - Sheltered underside / inner tree -> cool dark evergreen depth
 * - Indoors, near warm torches/campfires, inventory items, and dry biomes -> 100% vanilla green
 */
public final class SnowyFoliageColor implements BlockColor {
    public enum LeafSpecies {
        BIOME_FOLIAGE,
        EVERGREEN,
        BIRCH
    }

    private final LeafSpecies species;

    public SnowyFoliageColor(LeafSpecies species) {
        this.species = species;
    }

    @Override
    public int getColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        int baseRgb = getBaseRgb(level, pos);
        // Inventory items, creative tab, and disabled config always use 100% vanilla green
        if (level == null || pos == null) {
            return baseRgb;
        }
        if (!ChristmasSeason.isClientSnowAndIceActive() || !ModConfig.get().snowyLeavesEnabled) {
            return baseRgb;
        }

        float worldDepth = ChristmasSeason.getClientWorldSnowDepth();

        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        int directSnowLayers = getSnowLayers(aboveState);
        boolean topOpenAir = aboveState.isAir() || directSnowLayers > 0 || !aboveState.canOcclude();

        // Check nearby 2nd-above snow and horizontal adjacent snow for bough frost continuity
        int nearbySnow = 0;
        if (getSnowLayers(level.getBlockState(abovePos.above())) > 0) {
            nearbySnow++;
        }
        int maxHorizSky = 0;
        int maxNeighborBlockLight = level.getBrightness(LightLayer.BLOCK, abovePos);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            cursor.setWithOffset(pos, dir);
            BlockState adj = level.getBlockState(cursor);
            if (getSnowLayers(adj) > 0 || getSnowLayers(level.getBlockState(cursor.above())) > 0) {
                nearbySnow++;
            }
            // Also sample block light around leaf (torches/campfires placed next to branches melt adjacent frost!)
            int adjBlock = level.getBrightness(LightLayer.BLOCK, cursor);
            if (adjBlock > maxNeighborBlockLight) maxNeighborBlockLight = adjBlock;
            // Sample sky light just outside leaf face so dark inner-tree doesn't hide outer frosted edges
            int adjSky = adj.isAir() || !adj.canOcclude() ? level.getBrightness(LightLayer.SKY, cursor) : 0;
            if (adjSky > maxHorizSky) maxHorizSky = adjSky;
        }

        int aboveSky = aboveState.is(BlockTags.LEAVES) ? 0 : level.getBrightness(LightLayer.SKY, abovePos);
        int skyLight = Math.max(aboveSky, maxHorizSky);
        if (directSnowLayers > 0) {
            // Snow on top of leaves occludes sky light slightly at abovePos; sample sky light above the snow!
            skyLight = Math.max(skyLight, level.getBrightness(LightLayer.SKY, abovePos.above()));
        }
        int blockLight = Math.max(level.getBrightness(LightLayer.BLOCK, pos), maxNeighborBlockLight);

        // Protect naturally bone-dry Desert/Savanna/Badlands biomes unless snow was actually placed nearby
        boolean dryBiomeNoSnow = false;
        if (directSnowLayers == 0 && nearbySnow == 0) {
            int biomeSample = this.species == LeafSpecies.BIOME_FOLIAGE
                    ? baseRgb
                    : BiomeColors.getAverageFoliageColor(level, pos);
            if (isDryBiomeSample(biomeSample)) {
                dryBiomeNoSnow = true;
            }
        }

        float noise = WorldSnowEngine.snowBlanketNoise(pos.getX(), pos.getZ());
        float frost = computeFrostAmount(
                true, worldDepth, directSnowLayers, nearbySnow,
                topOpenAir, skyLight, blockLight, dryBiomeNoSnow, noise
        );
        if (frost <= 0.002f) {
            return baseRgb;
        }
        return blendWinterFrost(baseRgb, frost, this.species == LeafSpecies.EVERGREEN);
    }

    private int getBaseRgb(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        return switch (this.species) {
            case EVERGREEN -> FoliageColor.getEvergreenColor();
            case BIRCH -> FoliageColor.getBirchColor();
            case BIOME_FOLIAGE -> (level != null && pos != null)
                    ? BiomeColors.getAverageFoliageColor(level, pos)
                    : FoliageColor.getDefaultColor();
        };
    }

    static int getSnowLayers(BlockState state) {
        if (state.is(Blocks.SNOW)) return state.getValue(SnowLayerBlock.LAYERS);
        if (state.getBlock() instanceof SnowloggedBlock) return state.getValue(SnowloggedBlock.LAYERS);
        if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) return 8;
        return 0;
    }

    static boolean isDryBiomeSample(int rgb) {
        int br = (rgb >> 16) & 0xFF;
        int bg = (rgb >> 8) & 0xFF;
        return br > bg + 4;
    }

    static float heatMask(int blockLight) {
        if (blockLight <= 9) return 1.0f;
        if (blockLight == 10) return 0.55f;
        if (blockLight == 11) return 0.20f;
        return 0.0f;
    }

    /**
     * Pure deterministic 3D canopy frost formula [0.0 .. 0.96].
     * Produces realistic frosted treetops, silver-green boughs, dark cold undersides,
     * and clean green preservation indoors and near warm torches/campfires.
     */
    public static float computeFrostAmount(boolean featureActive, float worldSnowDepth,
                                           int directSnowLayers, int nearbySnowCount,
                                           boolean topOpenAir, int skyLight, int blockLight,
                                           boolean dryBiomeNoSnow, float columnNoise) {
        if (!featureActive || dryBiomeNoSnow) return 0.0f;
        if (worldSnowDepth <= 0.05f && directSnowLayers == 0 && nearbySnowCount == 0) return 0.0f;

        // Indoor / deep cavern protection
        if (skyLight < 4 && directSnowLayers == 0 && nearbySnowCount == 0) return 0.0f;

        // Warm hearth / torch / lantern melt falloff
        float heatMask = heatMask(blockLight);
        if (heatMask <= 0.0f) return 0.0f;

        float winterRamp = Mth.clamp((worldSnowDepth - 0.05f) / 0.90f, 0.0f, 1.0f);
        if (directSnowLayers > 0) {
            winterRamp = Math.max(winterRamp, 0.72f);
        }

        float frost;
        if (directSnowLayers > 0) {
            // Tier 1: Direct snow cap resting on this leaf -> crisp winter snow-white
            float layerBonus = Math.min(1.0f, directSnowLayers / 4.0f) * 0.09f;
            frost = (0.85f + layerBonus) * Math.max(0.80f, winterRamp);
        } else if (topOpenAir && skyLight >= 12) {
            // Tier 2: Upper exposed crown -> organic frost blanket scaling smoothly with snow depth
            float patch = Mth.clamp(worldSnowDepth * 1.15f - columnNoise * 0.55f, 0.18f, 1.0f);
            float adjBonus = Math.min(0.10f, nearbySnowCount * 0.04f);
            frost = (0.48f + 0.32f * patch) * winterRamp + adjBonus;
        } else if (nearbySnowCount > 0 || skyLight >= 7) {
            // Tier 3: Mid-canopy outer boughs -> frosted silver-sage foliage
            float skyFrac = Mth.clamp((skyLight - 6) / 8.0f, 0.0f, 1.0f);
            float adjBonus = Math.min(0.14f, nearbySnowCount * 0.05f);
            frost = (0.26f + 0.24f * skyFrac + adjBonus) * winterRamp;
        } else {
            // Tier 4: Sheltered underside / interior canopy -> cool dark evergreen depth
            float skyFrac = Mth.clamp(skyLight / 7.0f, 0.0f, 1.0f);
            frost = (0.06f + 0.14f * skyFrac) * winterRamp;
        }

        return Mth.clamp(frost * heatMask, 0.0f, 0.96f);
    }

    /**
     * Blends a vanilla 24-bit foliage RGB color toward crisp frost/snow white,
     * applying subtle chilly evergreen desaturation underneath so winter trees look genuinely cold.
     */
    public static int blendWinterFrost(int baseRgb, float frostAmount, boolean evergreen) {
        float frost = Mth.clamp(frostAmount, 0.0f, 1.0f);
        if (frost <= 0.001f) return baseRgb & 0xFFFFFF;

        float r = (baseRgb >> 16) & 0xFF;
        float g = (baseRgb >> 8) & 0xFF;
        float b = baseRgb & 0xFF;

        // Subtle cool winter undertone before white frosting so shaded undersides look frosty cold, not warm lime
        float cool = Math.min(1.0f, frost * 1.4f) * (evergreen ? 0.24f : 0.18f);
        float luma = r * 0.299f + g * 0.587f + b * 0.114f;
        r = Mth.lerp(cool, r, luma * 0.88f);
        g = Mth.lerp(cool, g, luma * 0.98f);
        b = Mth.lerp(cool, b, Math.min(255.0f, luma * 1.10f));

        // Blend smoothly toward crisp winter frost white (preserving crisp 24-bit color detail)
        float targetR = evergreen ? 234.0f : 239.0f;
        float targetG = evergreen ? 244.0f : 247.0f;
        float targetB = evergreen ? 251.0f : 253.0f;

        int nr = Mth.clamp(Math.round(Mth.lerp(frost, r, targetR)), 0, 255);
        int ng = Mth.clamp(Math.round(Mth.lerp(frost, g, targetG)), 0, 255);
        int nb = Mth.clamp(Math.round(Mth.lerp(frost, b, targetB)), 0, 255);
        return (nr << 16) | (ng << 8) | nb;
    }
}
