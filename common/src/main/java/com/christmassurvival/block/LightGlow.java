package com.christmassurvival.block;

import com.christmassurvival.client.ShaderCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Colour of the light a Christmas-lights block (or a lit tree) casts. Vanilla lighting has no colour,
 * so this only matters to shader packs with coloured light: each value is mapped to a vanilla light of
 * that colour (coloured candles) in the pack's block.properties, see tools/shader-compat.
 *
 * <p>A block can cast only one colour at a time, so while a shader pack is active the client cycles
 * every light through the palette, out of step with its neighbours: a single garland washes the wall
 * in slowly changing colours, and a row of them glows in several colours at once. The cycle only
 * changes the client's copy of the block state (no server traffic, no light update), and all lights
 * change on the same tick so each chunk section is rebuilt once per step.
 */
public enum LightGlow implements StringRepresentable {
    RED("red"),
    ORANGE("orange"),
    GOLD("gold"),
    GREEN("green"),
    CYAN("cyan"),
    BLUE("blue"),
    PURPLE("purple"),
    PINK("pink");

    /** Ticks each colour stays before the next one fades in. */
    public static final int STEP_TICKS = 60;

    private static final LightGlow[] VALUES = values();
    private final String name;

    LightGlow(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Phase offset from the position, so neighbouring lights never share a colour. */
    public static int phase(BlockPos pos) {
        return Math.floorMod(pos.getX() * 3 + pos.getZ() * 5 + pos.getY() * 2, VALUES.length);
    }

    public static LightGlow at(int phase, long gameTime) {
        return VALUES[(int) Math.floorMod(phase + Math.floorDiv(gameTime, STEP_TICKS), (long) VALUES.length)];
    }

    /** Client tick: move a light's colour along the cycle when a shader pack is active. */
    public static void cycle(Level level, BlockPos pos, BlockState state, EnumProperty<LightGlow> prop, int phase) {
        set(level, pos, state, prop, at(phase, level.getGameTime()));
    }

    /** Client tick: show {@code want} as the light's colour when a shader pack is active. */
    public static void set(Level level, BlockPos pos, BlockState state, EnumProperty<LightGlow> prop, LightGlow want) {
        if (!state.hasProperty(prop) || !ShaderCompat.isShaderPackActive()) return;
        if (state.getValue(prop) != want) {
            // Client-only state: re-meshes the chunk section so the pack re-reads the block's light colour
            level.setBlock(pos, state.setValue(prop, want), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
