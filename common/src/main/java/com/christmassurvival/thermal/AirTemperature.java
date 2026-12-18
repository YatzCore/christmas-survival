package com.christmassurvival.thermal;

import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ColdClimate;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The air temperature at a spot, as a thermometer would read it: a banya or a stove-heated house reads its own
 * temperature, a fire warms its surroundings, a roof keeps the wind off and a cellar stays near +6 °C; out in the
 * open it is the season's weather, the time of day, the biome and the height.
 */
public final class AirTemperature {
    private AirTemperature() {}

    public enum Source { OUTSIDE, SHELTER, CELLAR, HOUSE, BANYA, FIRE, NETHER, END }

    /** {@code lift}: how much of {@code c} the fires nearby add. */
    public record Reading(float c, Source source, float lift) {}

    /**
     * A thermometer's lag: like real mercury it creeps toward the air's temperature, 63% of the way in
     * {@value #LAG_SECONDS} s and nearly all of it in a minute (walk in from -15 °C and it climbs over that minute).
     */
    public static final float LAG_SECONDS = 20f;

    /** The reading after {@code dtSeconds} more seconds in air at {@code target} (NaN: no reading yet, take the air's). */
    public static float lag(float reading, float target, float dtSeconds) {
        if (Float.isNaN(reading) || Float.isNaN(target)) return target;
        float k = 1f - (float) Math.exp(-Math.max(0f, dtSeconds) / LAG_SECONDS);
        float next = reading + (target - reading) * k;
        return Math.abs(target - next) < 0.05f ? target : next;
    }

    public static final float CELLAR_C = 6f, SHELTER_LIFT_C = 6f;
    /** Fires lifting the air this much give the reading its name ("by the fire"); the hottest air short of the Nether. */
    public static final float FIRE_NAMED_C = 4f, MAX_C = 45f;

    /**
     * Air under a roof: a little milder than outside (no wind), and the deeper underground the closer to the cellar
     * temperature (all of it 12 blocks down).
     */
    public static float shelteredC(float outsideC, boolean sky, int depth) {
        if (sky) return outsideC;
        float k = Math.max(0f, Math.min(1f, depth / 12f));
        return outsideC + SHELTER_LIFT_C + (CELLAR_C - outsideC - SHELTER_LIFT_C) * k;
    }

    /** The open air here: weather, time of day, biome and height. */
    public static float outsideC(ServerLevel level, BlockPos pos) {
        WinterWeatherPhase phase = ChristmasSeason.getServerPhase();
        if (phase == null) phase = WinterWeatherPhase.CLEAR;
        if (ChristmasSeason.isServerPrelude()) {
            return ColdClimate.preludeAirC(ChristmasSeason.getServerPrelude(), level.getDayTime(),
                    level.getBiome(pos).value().getBaseTemperature(), pos.getY());
        }
        float c = ColdClimate.airC(phase, ChristmasSeason.isSnowAndIceActive(), level.getDayTime(),
                level.getBiome(pos).value().getBaseTemperature(), pos.getY());
        if (ChristmasSeason.isHardMode() && ChristmasSeason.isSnowAndIceActive()) c += ThermalRules.HARD_AIR_SHIFT_C;
        return c;
    }

    /**
     * What a thermometer at {@code pos} reads ({@code pos} is the air cell itself: a body's head, a block's cell):
     * the air of the place (outside, under a roof, a cellar, a heated house) plus what the fires nearby add
     * ({@link HeatSources}), each by its own heat and reach.
     */
    public static Reading at(ServerLevel level, BlockPos pos) {
        if (level.dimensionType().ultraWarm()) return new Reading(45f, Source.NETHER, 0f);
        if (!level.dimensionType().hasSkyLight()) return new Reading(5f, Source.END, 0f);
        BanyaManager.Steam steam = BanyaManager.steamAt(level, pos);
        if (steam.inRoom()) return new Reading(steam.roomC(), Source.BANYA, 0f);

        float outside = outsideC(level, pos);
        boolean sky = level.canSeeSky(pos);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        float c = shelteredC(outside, sky, Math.max(0, surface - pos.getY()));
        Source src = sky ? Source.OUTSIDE : surface - pos.getY() >= 6 ? Source.CELLAR : Source.SHELTER;
        // Insulated canvas ice-fishing tent gives an extra windbreak warmth lift (+10°C over open lake air)
        if (com.christmassurvival.fishing.IceTentBlock.isInsideTent(level, pos.below())) {
            c = Math.max(c, outside + 10f);
            src = Source.SHELTER;
        }

        // in a stove-heated house or conservatory-warmed greenhouse the enclosure's room warmth applies
        float house = PechRooms.roomCAt(level, pos);
        float conservatory = GreenhouseHeaterRooms.roomCAt(level, pos);
        float enclosed = Float.isNaN(house) ? conservatory
                : (Float.isNaN(conservatory) ? house : Math.max(house, conservatory));
        if (!Float.isNaN(enclosed) && enclosed > c) {
            c = enclosed;
            src = Source.HOUSE;
        }
        float lift = HeatSources.liftAt(level, pos);
        if (lift >= FIRE_NAMED_C && src != Source.HOUSE || lift >= 2 * FIRE_NAMED_C) src = Source.FIRE;
        return new Reading(Math.min(MAX_C, c + lift), src, lift);
    }
}
