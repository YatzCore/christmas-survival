package com.christmassurvival.worldgen;

import com.mojang.serialization.Codec;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Wild festive firs. They grow where a real fir would catch the eye: in clearings on level ground, never pushed
 * through spruce crowns or half sunk into a slope. A big tree usually has a few young ones around it, the way
 * firs seed themselves, so they turn up as small family groups rather than lone cones dotted everywhere.
 */
public class FestiveTreeFeature extends Feature<FestiveTreeConfig> {
    public FestiveTreeFeature(Codec<FestiveTreeConfig> codec) {
        super(codec);
    }

    /** Spots tried near the chosen one before giving up (finds the clearing in a forest). */
    private static final int TRIES = 8;

    @Override
    public boolean place(FeaturePlaceContext<FestiveTreeConfig> context) {
        WorldGenLevel level = context.level();
        RandomSource rand = context.random();
        TreeStage stage = context.config().stage();
        BlockPos origin = context.origin();

        BlockPos placed = null;
        for (int i = 0; i < TRIES && placed == null; i++) {
            BlockPos at = i == 0 ? origin : surface(level, origin.offset(rand.nextInt(11) - 5, 0, rand.nextInt(11) - 5));
            if (tryPlant(level, at, stage)) placed = at;
        }
        if (placed == null) return false;

        // Young firs seeded around the parent, smaller than it
        int young = context.config().companions() > 0 ? rand.nextInt(context.config().companions() + 1) : 0;
        for (int c = 0; c < young; c++) {
            TreeStage small = smaller(stage, rand);
            if (small == null) break;
            for (int t = 0; t < 6; t++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                int dist = FirFit.footprint(stage) + FirFit.footprint(small) + 2 + rand.nextInt(3);
                BlockPos at = surface(level, placed.offset((int) Math.round(Math.cos(angle) * dist), 0,
                        (int) Math.round(Math.sin(angle) * dist)));
                if (tryPlant(level, at, small)) break;
            }
        }
        return true;
    }

    private static boolean tryPlant(WorldGenLevel level, BlockPos at, TreeStage stage) {
        if (FirFit.crowded(level, at, FirFit.footprint(stage) + 3)) return false;
        if (!FirFit.fits(level, at, stage, p -> true)) return false;
        FirFit.place(level, at, stage, false, FirFit.FLAGS);
        if (level.getBlockEntity(at) instanceof ChristmasTreeBlockEntity tree) tree.setStageAtWorldgen(stage);
        return true;
    }

    /** Ground level at this column (on top of any snow cover). */
    private static BlockPos surface(WorldGenLevel level, BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private static TreeStage smaller(TreeStage stage, RandomSource rand) {
        return switch (stage) {
            case HUGE -> rand.nextBoolean() ? TreeStage.MEDIUM : TreeStage.SMALL;
            case BIG -> rand.nextInt(3) == 0 ? TreeStage.MEDIUM : TreeStage.SMALL;
            case MEDIUM -> TreeStage.SMALL;
            default -> null;
        };
    }
}
