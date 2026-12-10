package com.christmassurvival.client.thermal;

import com.christmassurvival.network.SyncBanyaPayload;
import com.christmassurvival.thermal.BanyaRules;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The local player's banya state on the client: the synced values plus the eased, animated values the heat HUD,
 * the screen effects and the steam fog draw from.
 */
public final class ClientBanyaState {
    private ClientBanyaState() {}

    /** A drop of sweat sliding down the screen edge (x in 0..1 of the width, y in GUI pixels). */
    public static final class Drop {
        public float x, y, speed, size, alpha;
    }

    private static volatile SyncBanyaPayload current = SyncBanyaPayload.NONE;
    private static float shownHeat;
    private static float visibility;
    private static float steamAmount;
    private static float coldFlash;
    private static float stageFlash;
    private static float roundFlash;
    private static int lastRounds;
    private static BanyaRules.Stage lastStage = BanyaRules.Stage.COOL;
    private static long ticks;
    private static final List<Drop> DROPS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();

    public static void apply(SyncBanyaPayload payload) {
        SyncBanyaPayload before = current;
        current = payload;
        if (before.heat() - payload.heat() >= 15f) coldFlash = 1f;
        if (payload.rounds() > lastRounds && payload != SyncBanyaPayload.NONE) roundFlash = 1f;
        lastRounds = payload.rounds();
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        ticks++;
        SyncBanyaPayload s = current;
        boolean active = s.heat() > 0.5f || s.steam() > 0 || s.roomC() >= BanyaRules.WARM_ROOM_C;
        visibility = approach(visibility, active ? 1f : 0f, active ? 0.08f : 0.04f);
        shownHeat += (s.heat() - shownHeat) * 0.25f;
        if (!active && visibility <= 0f) shownHeat = 0f;
        steamAmount = approach(steamAmount, s.steam() / 3f, 0.02f);
        coldFlash = Math.max(0f, coldFlash - 0.035f);
        stageFlash = Math.max(0f, stageFlash - 0.04f);
        roundFlash = Math.max(0f, roundFlash - 0.02f);

        BanyaRules.Stage stage = BanyaRules.Stage.of(s.heat());
        if (stage.ordinal() > lastStage.ordinal()) stageFlash = 1f;
        lastStage = stage;

        tickSweat(stage, mc.getWindow().getGuiScaledHeight());
    }

    private static void tickSweat(BanyaRules.Stage stage, int guiHeight) {
        int want = switch (stage) {
            case HOT -> 2;
            case SCALDING -> 4;
            case BURNING -> 7;
            default -> 0;
        };
        want = Math.round(want * visibility);
        if (DROPS.size() < want && RANDOM.nextInt(6) == 0) {
            Drop d = new Drop();
            boolean left = RANDOM.nextBoolean();
            d.x = left ? RANDOM.nextFloat() * 0.16f : 1f - RANDOM.nextFloat() * 0.16f;
            d.y = -8f - RANDOM.nextFloat() * 10f;
            d.speed = 0.3f + RANDOM.nextFloat() * 0.5f;
            d.size = 0.75f + RANDOM.nextFloat() * 0.5f;
            d.alpha = 0.55f + RANDOM.nextFloat() * 0.35f;
            DROPS.add(d);
        }
        DROPS.removeIf(d -> {
            // Drops cling, then slide faster and faster
            if (RANDOM.nextInt(10) != 0) d.y += d.speed;
            d.speed = Math.min(4f, d.speed * 1.045f);
            return d.y > guiHeight * 0.75f;
        });
    }

    private static float approach(float v, float target, float step) {
        return v < target ? Math.min(target, v + step) : Math.max(target, v - step);
    }

    public static SyncBanyaPayload current() {
        return current;
    }

    public static float shownHeat() {
        return shownHeat;
    }

    public static float visibility() {
        return visibility;
    }

    /** Steam thickness around the player, 0..1 (eased). */
    public static float steamAmount() {
        return steamAmount * visibility;
    }

    public static float coldFlash() {
        return coldFlash;
    }

    public static float stageFlash() {
        return stageFlash;
    }

    public static float roundFlash() {
        return roundFlash;
    }

    public static long ticks() {
        return ticks;
    }

    public static List<Drop> drops() {
        return DROPS;
    }

    public static void clear() {
        current = SyncBanyaPayload.NONE;
        shownHeat = visibility = steamAmount = coldFlash = stageFlash = roundFlash = 0f;
        GlassFog.clear();
        WindowFrost.clear();
        lastRounds = 0;
        lastStage = BanyaRules.Stage.COOL;
        DROPS.clear();
    }

    static float clamp01(float v) {
        return Mth.clamp(v, 0f, 1f);
    }
}
