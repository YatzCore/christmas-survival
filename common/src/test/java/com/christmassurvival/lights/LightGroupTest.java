package com.christmassurvival.lights;

import com.christmassurvival.block.LightPower;
import com.christmassurvival.lights.LightColors.Preset;
import com.christmassurvival.lights.LightColors.Swatch;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LightGroupTest {
    private static LightGroup sample() {
        LightGroup g = new LightGroup(UUID.randomUUID());
        g.name = "Porch";
        g.power = false;
        g.mode = LightMode.CHASE;
        g.preset = Preset.CUSTOM;
        g.custom = new ArrayList<>(List.of(Swatch.RED, Swatch.CYAN));
        g.speed = 8;
        g.brightness = 35;
        return g;
    }

    @Test
    void roundTripKeepsSettings() {
        LightGroup g = sample();
        LightGroup back = LightGroup.load(g.save(true));
        assertEquals(g.id, back.id);
        assertEquals("Porch", back.name);
        assertFalse(back.power);
        assertEquals(LightMode.CHASE, back.mode);
        assertEquals(Preset.CUSTOM, back.preset);
        assertEquals(List.of(Swatch.RED, Swatch.CYAN), back.custom);
        assertEquals(8, back.speed);
        assertEquals(35, back.brightness);
    }

    @Test
    void secretNotSynced() {
        LightGroup g = sample();
        g.salt = LightPassword.newSalt();
        g.passwordHash = LightPassword.hash("abc", g.salt);
        CompoundTag pub = g.save(false);
        assertFalse(pub.contains("pw"));
        assertFalse(pub.contains("salt"));
        assertTrue(pub.getBoolean("locked"));
        assertTrue(LightGroup.load(g.save(true)).hasPassword());
    }

    @Test
    void sanitizedClamps() {
        LightGroup g = sample();
        g.speed = 0;
        g.brightness = -5;
        g.name = "x".repeat(40);
        g.custom = new ArrayList<>(Collections.nCopies(9, Swatch.PINK));
        LightGroup s = g.sanitized();
        assertEquals(1, s.speed);
        assertEquals(0, s.brightness);
        assertEquals(32, s.name.length());
        assertEquals(4, s.custom.size());
        g.speed = 99;
        g.brightness = 500;
        g.custom = new ArrayList<>();
        s = g.sanitized();
        assertEquals(10, s.speed);
        assertEquals(100, s.brightness);
        assertEquals(List.of(Swatch.GOLD), s.custom);
    }

    @Test
    void passwordMatches() {
        String salt = LightPassword.newSalt();
        String h = LightPassword.hash("abc", salt);
        assertTrue(LightPassword.matches("abc", salt, h));
        assertFalse(LightPassword.matches("abd", salt, h));
    }

    @Test
    void loadUnknownModeDefaultsSteady() {
        CompoundTag t = sample().save(true);
        t.putString("mode", "laser");
        assertEquals(LightMode.STEADY, LightGroup.load(t).mode);
    }

    @Test
    void powerForThresholds() {
        assertEquals(LightPower.FULL, LightApplier.powerFor(null));
        LightGroup g = sample();
        g.power = true;
        g.brightness = 0;
        assertEquals(LightPower.OFF, LightApplier.powerFor(g));
        g.brightness = 49;
        assertEquals(LightPower.DIM, LightApplier.powerFor(g));
        g.brightness = 50;
        assertEquals(LightPower.FULL, LightApplier.powerFor(g));
        g.power = false;
        assertEquals(LightPower.OFF, LightApplier.powerFor(g));
    }
}
