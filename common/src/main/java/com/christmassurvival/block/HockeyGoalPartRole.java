package com.christmassurvival.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/** Six parts of the 3-wide × 2-tall multiblock Pond Hockey Goal Net. */
public enum HockeyGoalPartRole implements StringRepresentable {
    CENTER_BOTTOM("center_bottom", 0, 0),
    LEFT_BOTTOM("left_bottom", -1, 0),
    RIGHT_BOTTOM("right_bottom", 1, 0),
    TOP_CENTER("top_center", 0, 1),
    LEFT_TOP("left_top", -1, 1),
    RIGHT_TOP("right_top", 1, 1);

    private final String name;
    private final int sideOffset;
    private final int yOffset;

    HockeyGoalPartRole(String name, int sideOffset, int yOffset) {
        this.name = name;
        this.sideOffset = sideOffset;
        this.yOffset = yOffset;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public int sideOffset() {
        return sideOffset;
    }

    public int yOffset() {
        return yOffset;
    }

    public BlockPos offsetFromCenter(BlockPos center, Direction facing) {
        Direction right = facing.getClockWise();
        return center.relative(right, sideOffset).above(yOffset);
    }

    public BlockPos centerFromPart(BlockPos partPos, Direction facing) {
        Direction right = facing.getClockWise();
        return partPos.relative(right, -sideOffset).below(yOffset);
    }
}
