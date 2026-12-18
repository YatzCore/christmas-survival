package com.christmassurvival.client.sports;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix3f;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class HockeyAnimationTest {

    @Test
    void allCustomJsonModelsStayWithinMinecraftElementBounds() throws IOException {
        Path modelsRoot = Path.of("src/main/resources/assets/christmassurvival/models");
        assertTrue(Files.isDirectory(modelsRoot), "Models directory must exist");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(modelsRoot)) {
            for (Path p : walk.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                if (!obj.has("elements")) continue;
                int idx = 0;
                for (JsonElement el : obj.getAsJsonArray("elements")) {
                    JsonObject box = el.getAsJsonObject();
                    for (String key : new String[]{"from", "to"}) {
                        for (JsonElement coord : box.getAsJsonArray(key)) {
                            double v = coord.getAsDouble();
                            if (v < -16.0 || v > 32.0) {
                                violations.add(modelsRoot.relativize(p) + " element[" + idx + "]." + key + "=" + v);
                            }
                        }
                    }
                    idx++;
                }
            }
        }
        assertTrue(violations.isEmpty(), "Out-of-bounds model coordinates: " + violations);
    }

    @Test
    void armRotationAlignsSleeveStrictlyTowardAnatomicalShoulder() {
        Vector3f leftFist = new Vector3f(-0.08f, -0.31f, -0.59f);
        Vector3f leftShoulder = new Vector3f(-0.76f, -0.78f, 0.08f);
        Quaternionf qLeft = HockeyAnimation.buildArmToShoulderRotation(leftFist, leftShoulder, -14f);

        // Verify proper right-handed rotation (determinant = +1)
        Matrix3f mLeft = qLeft.get(new Matrix3f());
        assertEquals(1.0f, mLeft.determinant(), 1e-4f);

        // Local -Y (shoulder/sleeve direction in PlayerModel) MUST point from fist straight toward left shoulder!
        Vector3f sleeveDir = mLeft.transform(new Vector3f(0f, -1f, 0f)).normalize();
        Vector3f expectedDir = new Vector3f(leftShoulder).sub(leftFist).normalize();
        assertTrue(sleeveDir.dot(expectedDir) > 0.999f, "Left sleeve must point directly to left shoulder");
        assertTrue(sleeveDir.x < -0.45f, "Left sleeve must go LEFT (-X), never right");
        assertTrue(sleeveDir.y < -0.30f, "Left sleeve must go DOWN (-Y), never up into the sky");
        assertTrue(sleeveDir.z > 0.45f, "Left sleeve must go BACK (+Z) toward camera");

        // Same check for right arm -> right shoulder
        Vector3f rightFist = new Vector3f(0.10f, -0.38f, -0.94f);
        Vector3f rightShoulder = new Vector3f(0.76f, -0.82f, 0.08f);
        Quaternionf qRight = HockeyAnimation.buildArmToShoulderRotation(rightFist, rightShoulder, 14f);
        Vector3f rightSleeve = qRight.transform(new Vector3f(0f, -1f, 0f)).normalize();
        assertTrue(rightSleeve.x > 0.40f, "Right sleeve must go RIGHT (+X)");
        assertTrue(rightSleeve.y < -0.25f, "Right sleeve must go DOWN (-Y)");
        assertTrue(rightSleeve.z > 0.55f, "Right sleeve must go BACK (+Z)");
    }

    @Test
    void firstPersonGripPointsMatchBothDisplayTransforms() throws IOException {
        var path = Path.of("src/main/resources/assets/christmassurvival/models/item/hockey_stick.json");
        var model = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        for (var hand : List.of("firstperson_lefthand", "firstperson_righthand")) {
            var display = model.getAsJsonObject("display").getAsJsonObject(hand);
            for (var axis : display.getAsJsonArray("translation")) assertEquals(0f, axis.getAsFloat());
            for (var axis : display.getAsJsonArray("rotation")) assertEquals(0f, axis.getAsFloat());
            float scale = display.getAsJsonArray("scale").get(1).getAsFloat();
            var upper = model.getAsJsonArray("elements").get(1).getAsJsonObject();
            float center = (upper.getAsJsonArray("from").get(1).getAsFloat()
                    + upper.getAsJsonArray("to").get(1).getAsFloat()) / 2;
            assertEquals(HockeyAnimation.TOP_HAND_SHAFT_Y, (center - 8) * scale / 16, 1e-5);
        }
    }

    @Test
    void handsStayOnShaftAndShoulderCapsStayBelowFrame() {
        for (int side : new int[]{1, -1}) for (int step = 0; step <= 40; step++) {
            float phase = step / 40f;
            for (float[] state : new float[][]{{phase, 0}, {1 - phase, phase}, {0, phase}, {0, 0}}) {
                var stick = HockeyAnimation.computeFirstPersonStickPose(side, state[0], state[1], .28, step);
                var lower = stick.grip(0);
                var upper = stick.grip(HockeyAnimation.TOP_HAND_SHAFT_Y);
                assertEquals(HockeyAnimation.TOP_HAND_SHAFT_Y, upper.distance(lower), 1e-5);
                assertTrue(lower.distance(upper) >= .44f);
                assertTrue(lower.y < -.15f && upper.y < -.1f);
                assertTrue(lower.z < -.5f && upper.z < -.45f);
                for (boolean slim : new boolean[]{false, true}) {
                    verifyArm(lower, side > 0, slim);
                    verifyArm(upper, side < 0, slim);
                }
                // Project the taped blade onto the hand camera (70 degree vertical field of view).
                var heel = project(stick, 8f, -13.9f, 7.6f);
                var toe = project(stick, -1.5f, -13.9f, 7.6f);
                assertTrue(heel.y < -.3f && heel.y > -.68f && Math.abs(heel.x) < .94f, "Heel outside view " + heel);
                assertTrue(toe.y < -.1f && toe.y > -.68f && Math.abs(toe.x) < .94f, "Toe outside view " + toe);
                assertTrue(toe.distance(heel) > .15f, "Foreshortened blade");
                assertTrue(toe.y - heel.y > .1f, "Blade hidden behind the shaft");
                // Include both ends of the shaft, not just the grip centers.
                for (int i = -24; i <= 18; i++) {
                    var point = stick.grip(i * .72f / 16);
                    float distance = (float) Math.hypot(point.x, point.y) / -point.z;
                    assertTrue(distance > .16f, "Shaft crossed the reticle");
                }
            }
        }
    }

    private static Vector3f project(HockeyAnimation.StickPose stick, float x, float y, float z) {
        var point = new Vector3f(x - 8, y - 8, z - 8).mul(.72f / 16);
        stick.rotation().transform(point).add(stick.x(), stick.y(), stick.z());
        return point.div(-point.z);
    }

    private static void verifyArm(Vector3f fist, boolean right, boolean slim) {
        PoseStack poses = new PoseStack();
        HockeyAnimation.anchorArm(poses, right, slim, fist);
        var arm = poses.last().pose();
        float center = (right ? -1 : 1) * (slim ? 5.5f : 6f) / 16;
        var palm = arm.transformPosition(new Vector3f(center, 10f / 16f, 0));
        assertEquals(0f, fist.distance(palm), 1e-5);
        // PlayerModel extends from y=0 to y=12. Include the outer sleeve and its four corners.
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            float dx = (slim ? 1.9f : 2.4f) / 16f;
            var cap = arm.transformPosition(new Vector3f(center + dx * x, .3f / 16f, .15f * z));
            assertTrue(cap.y < cap.z * .71f, "Visible sleeve end " + cap);
        }
    }
}
