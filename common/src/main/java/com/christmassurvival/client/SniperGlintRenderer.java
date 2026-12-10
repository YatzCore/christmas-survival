package com.christmassurvival.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SniperGlintRenderer {
    private static Vec3 activePos = null;
    private static long startTimeMs = 0L;
    private static long durationMs = 1900L;
    private static boolean intenseMode = false;

    private SniperGlintRenderer() {}

    public static void trigger(double x, double y, double z, boolean intense) {
        activePos = new Vec3(x, y, z);
        startTimeMs = System.currentTimeMillis();
        durationMs = intense ? 2800L : 1900L;
        intenseMode = intense;
    }

    public static void render(PoseStack poseStack, Camera camera) {
        if (activePos == null) return;
        long elapsed = System.currentTimeMillis() - startTimeMs;
        if (elapsed >= durationMs) {
            activePos = null;
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        Vec3 camPos = camera.getPosition();
        Vec3 toGlint = activePos.subtract(camPos);
        double dist = toGlint.length();
        if (dist < 2.0) {
            activePos = null;
            return;
        }

        // If player snaps crosshair directly at the sniper glint after 350ms, Santa ducks out of sight!
        if (!intenseMode && elapsed > 350L) {
            Vec3 look = mc.player.getLookAngle().normalize();
            double dot = look.dot(toGlint.normalize());
            if (dot > 0.985) { // within ~10 degrees
                activePos = null;
                return;
            }
        }

        float progress = (float) elapsed / (float) durationMs;
        float fade = progress < 0.15f ? (progress / 0.15f) : (1.0f - (progress - 0.15f) / 0.85f);
        float flicker = 0.78f + 0.22f * (float) Math.sin(elapsed * 0.045);
        float alpha = Math.max(0f, Math.min(1f, fade * flicker));

        // Billboard vectors perpendicular to view direction
        Vec3 dir = toGlint.normalize();
        Vec3 worldUp = new Vec3(0, 1, 0);
        Vec3 right = dir.cross(worldUp);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        double rx = activePos.x - camPos.x;
        double ry = activePos.y - camPos.y;
        double rz = activePos.z - camPos.z;

        poseStack.pushPose();
        Matrix4f mat = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // 1. Crimson optical scope lens flare (cross starburst + inner hot core)
        float scale = (float) Math.max(0.45, Math.min(1.6, dist * 0.032)) * (intenseMode ? 1.35f : 1.0f);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buf = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        // Horizontal flare spike
        addFlareSpike(buf, mat, rx, ry, rz, right, up, scale * 2.2f, scale * 0.16f, 1.0f, 0.12f, 0.12f, alpha * 0.85f);
        // Vertical flare spike
        addFlareSpike(buf, mat, rx, ry, rz, up, right, scale * 1.4f, scale * 0.14f, 1.0f, 0.15f, 0.15f, alpha * 0.75f);
        // Bright white-red core diamond
        addFlareSpike(buf, mat, rx, ry, rz, right, up, scale * 0.45f, scale * 0.45f, 1.0f, 0.88f, 0.88f, alpha);

        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        // 2. Faint red laser sightline aimed near the player's torso
        Vec3 playerTarget = mc.player.position().add(0, 1.15, 0).subtract(camPos);
        BufferBuilder lineBuf = tesselator.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        float laserAlpha = alpha * (intenseMode ? 0.55f : 0.28f);
        lineBuf.addVertex(mat, (float) rx, (float) ry, (float) rz).setColor(1.0f, 0.08f, 0.08f, laserAlpha);
        lineBuf.addVertex(mat, (float) playerTarget.x, (float) playerTarget.y, (float) playerTarget.z).setColor(1.0f, 0.05f, 0.05f, laserAlpha * 0.25f);
        MeshData lineMesh = lineBuf.build();
        if (lineMesh != null) {
            BufferUploader.drawWithShader(lineMesh);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void addFlareSpike(BufferBuilder buf, Matrix4f mat,
                                      double cx, double cy, double cz,
                                      Vec3 axisA, Vec3 axisB,
                                      float lenA, float lenB,
                                      float r, float g, float b, float a) {
        Vector3f pLeft = new Vector3f((float) (cx - axisA.x * lenA), (float) (cy - axisA.y * lenA), (float) (cz - axisA.z * lenA));
        Vector3f pRight = new Vector3f((float) (cx + axisA.x * lenA), (float) (cy + axisA.y * lenA), (float) (cz + axisA.z * lenA));
        Vector3f pTop = new Vector3f((float) (cx + axisB.x * lenB), (float) (cy + axisB.y * lenB), (float) (cz + axisB.z * lenB));
        Vector3f pBot = new Vector3f((float) (cx - axisB.x * lenB), (float) (cy - axisB.y * lenB), (float) (cz - axisB.z * lenB));

        buf.addVertex(mat, pLeft.x, pLeft.y, pLeft.z).setColor(r, g, b, 0f);
        buf.addVertex(mat, pTop.x, pTop.y, pTop.z).setColor(r, g, b, a);
        buf.addVertex(mat, pRight.x, pRight.y, pRight.z).setColor(r, g, b, 0f);

        buf.addVertex(mat, pLeft.x, pLeft.y, pLeft.z).setColor(r, g, b, 0f);
        buf.addVertex(mat, pBot.x, pBot.y, pBot.z).setColor(r, g, b, a);
        buf.addVertex(mat, pRight.x, pRight.y, pRight.z).setColor(r, g, b, 0f);
    }
}
