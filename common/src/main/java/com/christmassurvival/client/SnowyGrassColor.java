package com.christmassurvival.client;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WorldSnowEngine;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;

/**
 * Thread-safe, Sodium 0.8.14 & NeoForge compatible {@link BlockColor} for winter-frosted
 * grass blades, ferns, and exposed grass blocks. Uses only {@link BlockAndTintGetter} methods
 * so chunk-meshing worker threads stay safe, while preserving green turf indoors, near warm
 * light sources, and in dry desert/savanna/badlands biomes.
 */
public final class SnowyGrassColor implements BlockColor {
    public enum GrassKind {
        GRASS_BLADE,
        GRASS_BLOCK
    }

    private final GrassKind kind;

    public SnowyGrassColor(GrassKind kind) {
        this.kind = kind;
    }

    @Override
    public int getColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        int baseRgb = (level != null && pos != null)
                ? BiomeColors.getAverageGrassColor(level, pos)
                : GrassColor.getDefaultColor();
        if (level == null || pos == null) {
            return baseRgb;
        }
        if (!ChristmasSeason.isClientSnowAndIceActive() || !ModConfig.get().snowyLeavesEnabled) {
            return baseRgb;
        }

        float worldDepth = ChristmasSeason.getClientWorldSnowDepth();

        // Double-plant upper halves read snow and light from their base block so both halves match seamlessly
        boolean isUpperDouble = kind == GrassKind.GRASS_BLADE
                && state.getBlock() instanceof DoublePlantBlock
                && state.hasProperty(DoublePlantBlock.HALF)
                && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
        BlockPos samplePos = isUpperDouble ? pos.below() : pos;
        BlockPos lightPos = kind == GrassKind.GRASS_BLOCK ? samplePos.above() : samplePos;

        int directSnowLayers = kind == GrassKind.GRASS_BLOCK
                ? SnowyFoliageColor.getSnowLayers(level.getBlockState(samplePos.above()))
                : SnowyFoliageColor.getSnowLayers(level.getBlockState(samplePos));

        int nearbySnow = 0;
        if (kind == GrassKind.GRASS_BLADE && SnowyFoliageColor.getSnowLayers(level.getBlockState(samplePos.above())) > 0) {
            nearbySnow++;
        }
        int maxNeighborBlockLight = level.getBrightness(LightLayer.BLOCK, lightPos);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            cursor.setWithOffset(samplePos, dir);
            if (SnowyFoliageColor.getSnowLayers(level.getBlockState(cursor)) > 0
                    || SnowyFoliageColor.getSnowLayers(level.getBlockState(cursor.above())) > 0) {
                nearbySnow++;
            }
            int adjBlock = level.getBrightness(LightLayer.BLOCK, kind == GrassKind.GRASS_BLOCK ? cursor.above() : cursor);
            if (adjBlock > maxNeighborBlockLight) maxNeighborBlockLight = adjBlock;
        }

        int skyLight = level.getBrightness(LightLayer.SKY, lightPos);
        if (directSnowLayers > 0) {
            skyLight = Math.max(skyLight, level.getBrightness(LightLayer.SKY, lightPos.above()));
        }
        int blockLight = Math.max(level.getBrightness(LightLayer.BLOCK, lightPos), maxNeighborBlockLight);
        boolean dryBiomeNoSnow = directSnowLayers == 0 && nearbySnow == 0 && SnowyFoliageColor.isDryBiomeSample(baseRgb);

        float noise = WorldSnowEngine.snowBlanketNoise(samplePos.getX(), samplePos.getZ());
        float frost = computeGrassFrostAmount(
                this.kind, true, worldDepth, directSnowLayers, nearbySnow,
                skyLight, blockLight, dryBiomeNoSnow, noise
        );
        if (frost <= 0.002f) {
            return baseRgb;
        }
        return blendWinterGrass(baseRgb, frost, this.kind);
    }

    /**
     * Pure deterministic winter grass frost factor:
     * - Grass blades in or beside snow turn rime-frosted winter sage (0.44..0.78).
     * - Exposed outdoor grass blades shift to dormant cool sage with snow depth (0.16..0.50).
     * - Exposed grass blocks get a subtler dormant turf shift (capped at 0.42) without turning snow-white.
     */
    public static float computeGrassFrostAmount(GrassKind kind, boolean featureActive, float worldSnowDepth,
                                                int directSnowLayers, int nearbySnowCount,
                                                int skyLight, int blockLight,
                                                boolean dryBiomeNoSnow, float columnNoise) {
        if (!featureActive || dryBiomeNoSnow) return 0.0f;
        if (worldSnowDepth <= 0.05f && directSnowLayers == 0 && nearbySnowCount == 0) return 0.0f;
        if (skyLight < 4 && directSnowLayers == 0 && nearbySnowCount == 0) return 0.0f;

        float heat = SnowyFoliageColor.heatMask(blockLight);
        if (heat <= 0.0f) return 0.0f;

        float winterRamp = Mth.clamp((worldSnowDepth - 0.05f) / 0.90f, 0.0f, 1.0f);
        if (directSnowLayers > 0) {
            winterRamp = Math.max(winterRamp, 0.72f);
        }

        if (kind == GrassKind.GRASS_BLOCK) {
            float exposure = nearbySnowCount > 0 ? 0.34f : 0.22f;
            float depthScale = 0.70f + 0.30f * Mth.clamp(worldSnowDepth / 1.5f, 0.0f, 1.0f);
            float patch = exposure * depthScale * (0.85f + 0.30f * (1.0f - columnNoise));
            return Mth.clamp(patch * winterRamp * heat, 0.0f, 0.42f);
        }

        float frost;
        if (directSnowLayers > 0) {
            float layerBonus = Math.min(1.0f, directSnowLayers / 4.0f) * 0.12f;
            frost = (0.62f + layerBonus) * Math.max(0.80f, winterRamp);
        } else if (nearbySnowCount > 0) {
            float adjBonus = Math.min(0.14f, nearbySnowCount * 0.04f);
            frost = (0.44f + adjBonus) * Math.max(0.65f, winterRamp);
        } else {
            float patch = Mth.clamp(0.32f + worldSnowDepth * 0.22f - columnNoise * 0.18f, 0.16f, 0.50f);
            frost = patch * winterRamp;
        }
        return Mth.clamp(frost * heat, 0.0f, 0.78f);
    }

    /**
     * Blends a vanilla 24-bit grass RGB color toward cool dormant winter sage / frosted rime,
     * desaturating bright spring greens so grass and ferns harmonize with winter snow.
     */
    public static int blendWinterGrass(int baseRgb, float frostAmount, GrassKind kind) {
        float frost = Mth.clamp(frostAmount, 0.0f, 1.0f);
        if (frost <= 0.001f) return baseRgb & 0xFFFFFF;

        float r = (baseRgb >> 16) & 0xFF;
        float g = (baseRgb >> 8) & 0xFF;
        float b = baseRgb & 0xFF;

        float cool = Math.min(1.0f, frost * 1.45f) * (kind == GrassKind.GRASS_BLOCK ? 0.42f : 0.48f);
        float luma = r * 0.299f + g * 0.587f + b * 0.114f;
        r = Mth.lerp(cool, r, luma * 0.90f);
        g = Mth.lerp(cool, g, luma * 0.96f);
        b = Mth.lerp(cool, b, Math.min(255.0f, luma * 1.04f));

        float targetR = kind == GrassKind.GRASS_BLOCK ? 156.0f : 216.0f;
        float targetG = kind == GrassKind.GRASS_BLOCK ? 170.0f : 228.0f;
        float targetB = kind == GrassKind.GRASS_BLOCK ? 154.0f : 236.0f;

        int nr = Mth.clamp(Math.round(Mth.lerp(frost, r, targetR)), 0, 255);
        int ng = Mth.clamp(Math.round(Mth.lerp(frost, g, targetG)), 0, 255);
        int nb = Mth.clamp(Math.round(Mth.lerp(frost, b, targetB)), 0, 255);
        return (nr << 16) | (ng << 8) | nb;
    }
}
