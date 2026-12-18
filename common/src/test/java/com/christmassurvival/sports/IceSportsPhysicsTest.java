package com.christmassurvival.sports;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IceSportsPhysicsTest {
    @Test
    void puckGlidesFurtherOnIceAndReboundsElasticallyOffWalls() {
        IceSportsPhysics.Step2D iceStep = IceSportsPhysics.stepPuck(1.0, 0.0, true, false, false);
        IceSportsPhysics.Step2D snowStep = IceSportsPhysics.stepPuck(1.0, 0.0, false, false, false);
        assertTrue(iceStep.vx() > snowStep.vx());

        IceSportsPhysics.Step2D bounce = IceSportsPhysics.stepPuck(1.0, 0.2, true, true, false);
        assertTrue(bounce.vx() < 0);
        assertTrue(Math.abs(bounce.vx()) > 0.70);

        double slow = IceSportsPhysics.hockeyShotSpeed(0.72, 0.0, false);
        double powerCarve = IceSportsPhysics.hockeyShotSpeed(1.15, 0.55, true);
        assertTrue(powerCarve > slow * 1.8);
    }

    @Test
    void puck3DLoftBounceAndPostRestitutionWorkRealistically() {
        IceSportsPhysics.Shot3D flatWrist = IceSportsPhysics.hockeyShotVector(1, -0.2, 0, 0.3, false, 0.1, false, false);
        IceSportsPhysics.Shot3D loftSlap = IceSportsPhysics.hockeyShotVector(1, 0.35, 0, 1.0, true, 0.35, true, true);
        assertEquals(0.0, flatWrist.vy(), 1e-6);
        assertTrue(loftSlap.vy() > 0.12);
        assertTrue(loftSlap.speed() > flatWrist.speed() * 1.5);

        IceSportsPhysics.Step3D airStep = IceSportsPhysics.stepPuck3D(0.8, 0.2, 0.0, true, false, false, false, false, false);
        assertTrue(airStep.vy() < 0.2);

        IceSportsPhysics.Step3D landingBounce = IceSportsPhysics.stepPuck3D(0.6, -0.35, 0.0, true, false, true, false, false, false);
        assertTrue(landingBounce.bouncedVertical());
        assertTrue(landingBounce.vy() > 0.10);

        IceSportsPhysics.Step3D postPing = IceSportsPhysics.stepPuck3D(1.0, 0.0, 0.0, true, false, true, true, false, true);
        IceSportsPhysics.Step3D wallBounce = IceSportsPhysics.stepPuck3D(1.0, 0.0, 0.0, true, false, true, true, false, false);
        assertTrue(Math.abs(postPing.vx()) > Math.abs(wallBounce.vx()));
    }

    @Test
    void dribbleNudgeGuidesPuckAheadOfSkater() {
        IceSportsPhysics.Step2D d = IceSportsPhysics.dribbleVelocity(0.0, 0.0, 1.0, 0.0, 0.2, 0.0);
        assertTrue(d.vx() > 0.35 && d.vx() <= 0.68);
        assertEquals(0.0, d.vz(), 1e-6);
    }

    @Test
    void curlingSweepLowersDragAndStonesExchangeMomentum() {
        IceSportsPhysics.Step2D normal = IceSportsPhysics.stepCurling(0.5, 0.0, true, false, 1);
        IceSportsPhysics.Step2D swept = IceSportsPhysics.stepCurling(0.5, 0.0, true, true, 1);
        assertTrue(swept.vx() > normal.vx());
        assertTrue(normal.vz() != 0.0);

        IceSportsPhysics.Collision2D hit = IceSportsPhysics.collideStones(
                0.0, 0.0, 0.6, 0.0,
                0.5, 0.0, 0.0, 0.0, 0.34);
        assertTrue(hit.bvx() > 0.45);
        assertTrue(hit.avx() < 0.20);
        assertTrue(hit.bx() - hit.ax() >= 0.679);
    }

    @Test
    void curlingEndScoringFollowsOlympicClosestStoneRules() {
        // Red has 2 stones closer than Blue's closest -> Red scores 2!
        var score = IceSportsPhysics.scoreCurlingEnd(List.of(
                new IceSportsPhysics.StoneSample(0, 0.4),
                new IceSportsPhysics.StoneSample(0, 1.1),
                new IceSportsPhysics.StoneSample(1, 1.8),
                new IceSportsPhysics.StoneSample(0, 2.5),
                new IceSportsPhysics.StoneSample(1, 6.2) // outside house
        ), 4.8);
        assertEquals(0, score.winningTeam());
        assertEquals(2, score.points());

        // All stones outside house -> blank end
        var blank = IceSportsPhysics.scoreCurlingEnd(List.of(
                new IceSportsPhysics.StoneSample(1, 5.5)
        ), 4.8);
        assertEquals(-1, blank.winningTeam());
        assertEquals(0, blank.points());
    }
}
