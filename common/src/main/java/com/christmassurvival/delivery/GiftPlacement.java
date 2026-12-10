package com.christmassurvival.delivery;

import com.christmassurvival.tree.TreeStage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure geometry for where Santa leaves gifts around a Christmas Tree: on the ground just outside the canopy
 * (so boxes never poke through the lowest boughs), one per column, spread evenly around the trunk.
 */
public final class GiftPlacement {
    /** Half of the diagonal of a gift box footprint (10x10 pixels), in blocks. */
    public static final float GIFT_HALF_DIAGONAL = (float) (Math.sqrt(2.0) * 5.0 / 16.0);
    private static final float MARGIN = 0.06f;
    private static final float RING_WIDTH = 2.2f;

    private GiftPlacement() {}

    /** Gifts Santa leaves under a tree: one, plus one more for Nice players when the tree wears Festive Bows. */
    public static int giftCount(boolean nice, boolean hasBows) {
        return nice && hasBows ? 2 : 1;
    }

    /** Smallest allowed distance between the tree trunk centre and a gift box centre. */
    public static float minDistance(TreeStage stage) {
        return stage.getCanopyReach() + GIFT_HALF_DIAGONAL + MARGIN;
    }

    /** Column offsets (dx, dz) from the tree block, outside the canopy, nearest ring first. */
    public static List<int[]> candidateOffsets(TreeStage stage) {
        float min = minDistance(stage);
        float max = min + RING_WIDTH;
        int r = (int) Math.ceil(max);
        List<int[]> out = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d >= min && d <= max) {
                    out.add(new int[]{dx, dz});
                }
            }
        }
        out.sort(Comparator.<int[]>comparingDouble(o -> o[0] * o[0] + o[1] * o[1])
                .thenComparingDouble(o -> Math.atan2(o[1], o[0])));
        return out;
    }

    /**
     * Picks up to {@code count} of the given (already validated) offsets, spread evenly around the tree starting
     * at {@code startAngle} radians, preferring the innermost ring. Returns indices into {@code offsets}.
     */
    public static List<Integer> pickSpread(List<int[]> offsets, int count, double startAngle) {
        List<Integer> picked = new ArrayList<>();
        if (offsets.isEmpty() || count <= 0) return picked;
        double nearest = Double.MAX_VALUE;
        for (int[] o : offsets) nearest = Math.min(nearest, Math.sqrt(o[0] * o[0] + o[1] * o[1]));

        boolean[] used = new boolean[offsets.size()];
        for (int g = 0; g < count && picked.size() < offsets.size(); g++) {
            double target = startAngle + g * (Math.PI * 2.0 / count);
            int best = -1;
            double bestScore = Double.MAX_VALUE;
            for (int i = 0; i < offsets.size(); i++) {
                if (used[i]) continue;
                int[] o = offsets.get(i);
                double ang = Math.atan2(o[1], o[0]);
                double diff = Math.abs(Math.atan2(Math.sin(ang - target), Math.cos(ang - target)));
                double score = diff * 1.6 + (Math.sqrt(o[0] * o[0] + o[1] * o[1]) - nearest);
                if (score < bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
            if (best < 0) break;
            used[best] = true;
            picked.add(best);
        }
        return picked;
    }
}
