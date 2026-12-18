package com.christmassurvival.client.shader;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShaderPackLightsTest {
    private static String pack(String eol) {
        StringBuilder sb = new StringBuilder("block.10000=stone" + eol);
        for (String id : ShaderPackLights.CANDLE_IDS.values()) {
            sb.append("block.").append(id).append("=candle_").append(id).append(":lit=true").append(eol);
        }
        return sb.toString();
    }

    @Test
    void addsLightsToEachCandleId() {
        String out = ShaderPackLights.inject(pack("\n"));
        assertTrue(out.contains("block.10902=christmassurvival:wall_christmas_lights:glow=red:power=dim"));
        assertTrue(out.contains("christmassurvival:garland_light_node:glow=green:power=full"));
        assertTrue(out.contains("christmassurvival:christmas_tree_part:lit=true:glow=pink:power=full candle_10922:lit=true"));
        assertTrue(out.contains("block.10000=stone"));
    }

    @Test
    void sculptureMaterialsFollowComplementaryWithoutTouchingPackedIce() {
        String original = pack("\n") + "block.10380=snow_block snow:layers=8 snow_bricks\n"
                + "block.10384=packed_ice packed_ice_bricks\nblock.32004=ice frosted_ice brittle_ice\n";
        String out = ShaderPackLights.inject(original);
        assertTrue(out.contains("block.10380=snow_block christmassurvival:snow_sculpture christmassurvival:carved_snow snow:layers=8"));
        assertTrue(out.contains("block.10384=packed_ice packed_ice_bricks\n"));
        assertTrue(out.contains("block.32004=ice christmassurvival:ice_sculpture christmassurvival:carved_ice frosted_ice"));
        assertEquals(out, ShaderPackLights.inject(out));
    }

    @Test
    void injectingTwiceChangesNothing() {
        String once = ShaderPackLights.inject(pack("\r\n"));
        assertEquals(once, ShaderPackLights.inject(once));
        assertTrue(once.contains(":lit=true\r\n"));
    }

    @Test
    void oldNameEntriesAreReplaced() {
        String old = pack("\n").replace("block.10902=", "block.10902=naughtyornice:wall_christmas_lights:glow=red:power=dim ");
        String out = ShaderPackLights.inject(old);
        assertFalse(out.contains("naughtyornice:"));
        assertEquals(ShaderPackLights.inject(pack("\n")), out);
    }

    @Test
    void continuationLinesStayIntact() {
        String text = pack("\n").replace("block.10904=candle_10904:lit=true", "block.10904=candle_10904:lit=true \\\n    orange_candle_cake:lit=true");
        String out = ShaderPackLights.inject(text);
        assertTrue(out.contains("power=full candle_10904:lit=true \\\n    orange_candle_cake:lit=true"));
    }

    @Test
    void otherPacksAreLeftAlone() {
        String text = "block.10000=stone\nblock.10902=red_candle\n";
        assertSame(text, ShaderPackLights.inject(text));
        assertNull(ShaderPackLights.inject(null));
    }
}
