package com.christmassurvival.season;

import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Pure multiblock pyre inspection rules for the Maslenitsa Effigy (Чучело):
 * - Igniting an isolated Effigy runs a safe Festival Bonfire spectacle (keeps winter active).
 * - Igniting a complete Maslenitsa Ritual Pyre (Hay pedestal + 3x3 Hay/Log/Firewood base
 *   + 4 lit corner flames + nearby Bliny feast) performs the Grand Spring Thaw Ritual!
 */
public final class MaslenitsaRitualRules {
    public static final int BASE_BLOCKS_REQUIRED = 9;
    public static final int FLAMES_REQUIRED = 4;

    private MaslenitsaRitualRules() {}

    public record PyreStatus(int baseCount, int flameCount, boolean hasBlinyFeast, boolean readyForSpringThaw) {}

    public static boolean isPyreBaseBlock(BlockState state) {
        if (state == null || state.isAir()) return false;
        if (state.is(Blocks.HAY_BLOCK)) return true;
        if (ModBlocks.FIREWOOD_PILE != null && state.is(ModBlocks.FIREWOOD_PILE.get())) return true;
        return state.is(BlockTags.LOGS);
    }

    public static boolean isRitualFlame(BlockState state) {
        if (state == null || state.isAir()) return false;
        if (state.getBlock() instanceof CampfireBlock && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) {
            return true;
        }
        if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH)) return true;
        if (state.is(Blocks.LANTERN) || state.is(Blocks.SOUL_LANTERN)) return true;
        if (state.getBlock() instanceof AbstractCandleBlock && state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) {
            return true;
        }
        return ModBlocks.ICE_LANTERN != null && state.is(ModBlocks.ICE_LANTERN.get());
    }

    /** Evaluates full 3x3 base (`y - 1`), 4 diagonal corner flames (`y`), and nearby Bliny feast around {@code basePos}. */
    public static PyreStatus inspectPyre(Level level, BlockPos basePos, boolean recentBlinyEaten) {
        BlockPos pedestal = basePos.below();
        boolean centerHay = level.getBlockState(pedestal).is(Blocks.HAY_BLOCK);
        int baseCount = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (isPyreBaseBlock(level.getBlockState(pedestal.offset(dx, 0, dz)))) {
                    baseCount++;
                }
            }
        }

        int flameCount = 0;
        for (int dx : new int[]{-1, 1}) {
            for (int dz : new int[]{-1, 1}) {
                if (isRitualFlame(level.getBlockState(basePos.offset(dx, 0, dz)))) {
                    flameCount++;
                }
            }
        }

        boolean bliny = recentBlinyEaten;
        if (!bliny && ModBlocks.PLACED_BLINY != null) {
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            outer:
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        cursor.set(basePos.getX() + dx, basePos.getY() + dy, basePos.getZ() + dz);
                        if (level.getBlockState(cursor).is(ModBlocks.PLACED_BLINY.get())) {
                            bliny = true;
                            break outer;
                        }
                    }
                }
            }
        }

        boolean ready = isComplete(centerHay, baseCount, flameCount, bliny);
        return new PyreStatus(baseCount, flameCount, bliny, ready);
    }

    public static boolean isComplete(boolean centerHay, int baseCount, int flameCount, boolean hasBliny) {
        return centerHay && baseCount >= BASE_BLOCKS_REQUIRED && flameCount >= FLAMES_REQUIRED && hasBliny;
    }
}
