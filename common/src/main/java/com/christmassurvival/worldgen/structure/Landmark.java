package com.christmassurvival.worldgen.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Arrays;
import java.util.OptionalInt;

/** Local y=0 is the floor. Include foundation, roof trim and snow in the saved piece bounds. */
public enum Landmark implements StringRepresentable {
    TAIGA_IZBA("taiga_izba", 7, 9),
    ICE_FISHING_CAMP("ice_fishing_camp", 4, 5),
    FROST_TEREM("frost_terem", 7, 15),
    KRAMPUS_SMOKEHOUSE("krampus_smokehouse", 6, 10);

    static final int FOUNDATION = 5;
    private final String id;
    final int radius;
    final int height;

    Landmark(String id, int radius, int height) {
        this.id = id;
        this.radius = radius;
        this.height = height;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    BoundingBox bounds(BlockPos floor) {
        return BoundingBox.fromCorners(floor.offset(-radius, -FOUNDATION, -radius), floor.offset(radius, height, radius));
    }

    // Keep the doorway near grade and avoid both cliff-edge stilts and deep cuts into the hillside.
    static OptionalInt floorHeight(int seaLevel, int... ground) {
        Arrays.sort(ground);
        int median = ground[ground.length / 2];
        if (ground[0] < seaLevel - 1 || median - ground[0] >= FOUNDATION || ground[ground.length - 1] > median + 3) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(median);
    }
}
