package com.christmassurvival.entity.moroz;

/**
 * Pure 3-round Morozko trial state machine ("Is it warm for you, child?").
 */
public final class MorozkoTest {
    public enum Phase {
        ASKING,
        PASSED,
        FAILED_RUDE,
        FAILED_HIT,
        FAILED_FLED,
        TIMED_OUT
    }

    public static final int TOTAL_ROUNDS = 3;
    public static final int ANSWER_TIMEOUT_TICKS = 1200; // 60s
    public static final double MAX_DISTANCE_BLOCKS = 12.0;

    private Phase phase = Phase.ASKING;
    private int round = 1; // 1..3
    private int ticksInRound = 0;

    public Phase phase() {
        return phase;
    }

    public int round() {
        return round;
    }

    public boolean isFinished() {
        return phase != Phase.ASKING;
    }

    /** Returns true if the trial just ended (timeout or fled). */
    public boolean tick(double distanceBlocks) {
        if (isFinished()) return false;
        if (distanceBlocks > MAX_DISTANCE_BLOCKS) {
            phase = Phase.FAILED_FLED;
            return true;
        }
        ticksInRound++;
        if (ticksInRound >= ANSWER_TIMEOUT_TICKS) {
            phase = Phase.TIMED_OUT;
            return true;
        }
        return false;
    }

    /** Subject answers polite ("warm") or rude ("cold"). Returns true if a new round prompt is needed. */
    public boolean answer(boolean politeWarm) {
        if (isFinished()) return false;
        if (!politeWarm) {
            phase = Phase.FAILED_RUDE;
            return false;
        }
        if (round >= TOTAL_ROUNDS) {
            phase = Phase.PASSED;
            return false;
        }
        round++;
        ticksInRound = 0;
        return true;
    }

    public void onSubjectHit() {
        if (!isFinished()) {
            phase = Phase.FAILED_HIT;
        }
    }
}
