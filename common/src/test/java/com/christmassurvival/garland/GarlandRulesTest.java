package com.christmassurvival.garland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GarlandRulesTest {
    @Test
    void spanLengthBounds() {
        Vec3 a = new Vec3(0, 10, 0);
        assertFalse(GarlandRules.isValidSpan(a, new Vec3(0.2, 10, 0)));
        assertTrue(GarlandRules.isValidSpan(a, new Vec3(1.0, 10, 0)));
        assertTrue(GarlandRules.isValidSpan(a, new Vec3(24.0, 10, 0)));
        assertFalse(GarlandRules.isValidSpan(a, new Vec3(24.2, 10, 0)));
    }

    @Test
    void itemCostMatchesOneToOneDistance() {
        assertEquals(1, GarlandRules.itemCostForDistance(0.5));
        assertEquals(6, GarlandRules.itemCostForDistance(6.2));
        assertEquals(24, GarlandRules.itemCostForDistance(23.8));
    }

    @Test
    void catenarySagsAtMidpointAndPinsEnds() {
        Vec3 a = new Vec3(0, 10, 0);
        Vec3 b = new Vec3(10, 10, 0);
        float sag = GarlandRules.autoSagFor(a, b);
        assertTrue(sag >= 0.30f && sag <= 2.35f);
        assertEquals(a, GarlandRules.sampleCatenary(a, b, sag, 0.0f));
        assertEquals(b, GarlandRules.sampleCatenary(a, b, sag, 1.0f));
        Vec3 mid = GarlandRules.sampleCatenary(a, b, sag, 0.5f);
        assertEquals(5.0, mid.x, 1e-6);
        assertEquals(10.0 - sag, mid.y, 1e-5);
    }

    @Test
    void lightNodeSamplingCoversSpan() {
        List<BlockPos> shortNodes = GarlandRules.sampleLightNodePositions(new Vec3(0.5, 10, 0.5), new Vec3(2.5, 10, 0.5), 0.5f);
        assertFalse(shortNodes.isEmpty());

        List<BlockPos> longNodes = GarlandRules.sampleLightNodePositions(new Vec3(0.5, 10, 0.5), new Vec3(20.5, 10, 0.5), 2.0f);
        assertTrue(longNodes.size() >= 4);
    }

    @Test
    void raycastHitsSegmentAndSphere() {
        Vec3 origin = new Vec3(5, 10, -3);
        Vec3 dir = new Vec3(0, 0, 1);
        GarlandRules.RayHit hit = GarlandRules.raySegmentDistance(origin, dir, 6.0,
                new Vec3(0, 10, 0), new Vec3(10, 10, 0), 0.16);
        assertNotNull(hit);
        assertEquals(3.0, hit.rayDist(), 1e-4);
        assertEquals(0.5, hit.segT(), 1e-4);

        assertNull(GarlandRules.raySegmentDistance(origin, dir, 6.0,
                new Vec3(0, 11, 0), new Vec3(10, 11, 0), 0.16));

        double sphereHit = GarlandRules.raySphereDistance(origin, dir, 6.0, new Vec3(5, 10, 0), 0.25);
        assertTrue(sphereHit > 2.5 && sphereHit < 3.0);
        assertEquals(-1.0, GarlandRules.raySphereDistance(origin, dir, 6.0, new Vec3(5, 11, 0), 0.25));
    }

    @Test
    void infersAnchorFaceAndPostCenter() {
        BlockPos pos = new BlockPos(10, 20, 30);
        assertNull(GarlandRules.inferAnchorFace(pos, new Vec3(10.5, 20.80, 30.5)));
        assertEquals(Direction.NORTH, GarlandRules.inferAnchorFace(pos, new Vec3(10.5, 20.78, 30.0)));
        assertEquals(Direction.SOUTH, GarlandRules.inferAnchorFace(pos, new Vec3(10.5, 20.78, 31.0)));
        assertEquals(Direction.EAST, GarlandRules.inferAnchorFace(pos, new Vec3(11.0, 20.78, 30.5)));
        assertEquals(Direction.WEST, GarlandRules.inferAnchorFace(pos, new Vec3(10.0, 20.78, 30.5)));
        assertEquals(Direction.UP, GarlandRules.inferAnchorFace(pos, new Vec3(10.5, 21.03, 30.5)));
        assertEquals(Direction.DOWN, GarlandRules.inferAnchorFace(pos, new Vec3(10.5, 19.96, 30.5)));
    }
}
