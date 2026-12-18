package com.christmassurvival.client.fishing;

import org.junit.jupiter.api.Test;

import static com.christmassurvival.client.fishing.IceRodMotion.Phase.*;
import static org.junit.jupiter.api.Assertions.*;

class IceRodMotionTest {
    @Test
    void flexStartsAboveCorkAndPreservesArcLength() {
        assertEquals(9, RodCurve.at(9,1).y());
        assertEquals(8, RodCurve.at(9,1).z());
        assertEquals(RodCurve.EYE_Z, RodCurve.at(RodCurve.TIP,0).offsetZ(RodCurve.EYE_Z), .0001);
        for (float bend : new float[]{-.14f, .05f, .7f, 1.18f}) {
            var last = RodCurve.at(RodCurve.ROOT,bend);
            double length = 0;
            for (int i=1;i<=128;i++) {
                var next = RodCurve.at(RodCurve.ROOT+(RodCurve.TIP-RodCurve.ROOT)*i/128,bend);
                length += Math.hypot(next.y()-last.y(),next.z()-last.z());
                assertEquals(8-RodCurve.EYE_Z,Math.hypot(next.offsetY(RodCurve.EYE_Z)-next.y(),
                        next.offsetZ(RodCurve.EYE_Z)-next.z()),.00001);
                last = next;
            }
            assertEquals(RodCurve.TIP-RodCurve.ROOT,length,.001);
        }
    }

    @Test
    void strikeLoadsTheTipAndSlackReleasesItWithoutWinding() {
        var rod = new IceRodMotion();
        for (int i=0;i<40;i++) rod.tick(WAIT,0,false,false);
        assertTrue(rod.sample(1).bend() < .08f);
        for (int i=0;i<4;i++) rod.tick(BITE,0,false,false);
        assertTrue(rod.sample(1).bend() > .7f);
        for (int i=0;i<24;i++) assertFalse(rod.tick(IDLE,0,false,false));
        assertEquals(0,rod.sample(1).bend(),.005);
        assertEquals(0,rod.sample(1).reel());
    }

    @Test
    void windingAcceleratesSlowsUnderLoadAndCoastsToRest() {
        var loose = new IceRodMotion();
        var tight = new IceRodMotion();
        int clicks = 0;
        for (int i=0;i<20;i++) {
            if (loose.tick(FIGHT,.22f,false,true)) clicks++;
            tight.tick(FIGHT,.9f,true,true);
        }
        assertTrue(clicks > 2);
        assertTrue(tight.sample(1).bend() > loose.sample(1).bend());
        assertTrue(tight.sample(1).reel() < loose.sample(1).reel());
        var reel = tight.sample(1).reel();
        tight.tick(FIGHT,.6f,false,false);
        assertEquals(reel,tight.sample(0).reel());
        assertTrue(tight.sample(.5f).reel() > reel);
        for (int i=0;i<12;i++) tight.tick(FIGHT,.4f,false,false);
        assertEquals(tight.sample(0).reel(), tight.sample(1).reel());
        tight.retrieve();
        for (int i=0;i<24;i++) tight.tick(IDLE,0,false,false);
        assertTrue(tight.sample(1).reel() > reel + 2*Math.PI);
        assertEquals(tight.sample(0).reel(),tight.sample(1).reel());
    }
}
