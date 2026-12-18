package com.christmassurvival.client.fishing;

/** One step per game tick, never per render pass. Angles in radians except the wrist lift in degrees. */
public final class IceRodMotion {
    public record Pose(float bend, float reel, float lift, float roll, float pull) {
        public static final Pose REST = new Pose(0,0,0,0,0);
    }

    public enum Phase { IDLE, WAIT, APPROACH, BITE, FIGHT }

    private Pose old = Pose.REST, current = Pose.REST;
    private Phase previous = Phase.IDLE;
    private int age, clock, retrieve;
    private float flexVelocity, speed;

    /** Short wind-in for an ordinary catch, the end of a successful fight or manually raising the line. */
    public void retrieve() {
        retrieve = 13;
    }

    /** True once per ratchet click. Retain the spool angle when the angler stops winding. */
    public boolean tick(Phase phase, float tension, boolean surge, boolean winding) {
        if (phase != previous) age = 0;
        if (phase != Phase.IDLE) retrieve = 0;
        float t = age++, time = ++clock;
        float pull = switch (phase) {
            case IDLE -> 0;
            case WAIT -> .035f + .014f * sin(time * .18f);
            case APPROACH -> .08f + .115f * (float)Math.pow(Math.max(0, sin(t * .58f)), 4);
            case BITE -> .62f + .30f * (float)Math.exp(-t * .24f) + .095f * sin(t * .86f);
            case FIGHT -> .15f + .74f * tension + (surge ? .15f : 0) + .042f * sin(time * (surge ? 1.08f : .57f));
        };
        pull = Math.clamp(pull, 0f, 1f);
        // A damped spring snaps down on a strike, then rebounds through neutral as the line goes slack.
        old = current;
        flexVelocity = .56f * flexVelocity + .32f * (pull * 1.04f - old.bend);
        float bend = Math.clamp(old.bend + flexVelocity, -.14f, 1.18f);
        float targetSpeed = retrieve > 0 ? .84f * Math.min(1f, retrieve / 5f)
                : phase == Phase.FIGHT && winding ? .66f - .32f * tension : 0;
        speed += (targetSpeed - speed) * (targetSpeed == 0 ? .68f : .42f);
        if (speed < .001f) speed = 0;
        float reel = old.reel + speed;
        float lift = switch (phase) {
            case WAIT, APPROACH, BITE -> 10f;
            case FIGHT -> 13 + 8 * pull + (winding ? 3 : 0);
            case IDLE -> retrieve > 0 ? 15 * sin(retrieve * (float)Math.PI / 16) : 0;
        };
        float roll = phase == Phase.IDLE ? 0 : .8f * sin(time * .13f) + 2.2f * pull * sin(time * .46f);
        lift += .55f * sin(time * .13f) + 2.4f * speed * sin(reel);
        roll += 2.1f * speed * sin(reel + 1.57f);
        current = new Pose(bend,reel,old.lift + .32f*(lift-old.lift),old.roll + .4f*(roll-old.roll),
                old.pull + .55f*(pull-old.pull));
        previous = phase;
        if (retrieve > 0) retrieve--;
        return (int)(reel / 2.094395f) != (int)(old.reel / 2.094395f);
    }

    private static float sin(float x) { return (float)Math.sin(x); }

    public Pose sample(float partial) {
        float f = Math.clamp(partial, 0, 1);
        return new Pose(old.bend + f*(current.bend-old.bend), old.reel + f*(current.reel-old.reel),
                old.lift + f*(current.lift-old.lift), old.roll + f*(current.roll-old.roll),
                old.pull + f*(current.pull-old.pull));
    }
}
