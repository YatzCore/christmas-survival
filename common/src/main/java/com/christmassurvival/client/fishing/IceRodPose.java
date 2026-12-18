package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The hand and the line share the same rotating grip. The last brass guide is at (8,29.8,6.02). */
public final class IceRodPose {
    private IceRodPose() {}

    public static void apply(PoseStack pose, int sign, float swing, float equip, IceRodMotion.Pose motion) {
        float lift = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        pose.translate(sign * .60, -.155 + .055 * lift - .48 * equip + motion.lift() * .0014, -.85);
        pose.mulPose(Axis.YP.rotationDegrees(sign * (13f + motion.roll() * .5f)));
        pose.mulPose(Axis.XP.rotationDegrees(-72 + lift * 13 + motion.lift()));
        pose.mulPose(Axis.YP.rotationDegrees(sign * (12 + motion.roll())));
        pose.scale(.82f, .82f, .82f);
    }

    public static Vec3 guide(int sign, float swing, IceRodMotion.Pose motion) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var pose = new PoseStack();
        var player = Minecraft.getInstance().player;
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        pose.mulPose(Axis.XP.rotationDegrees((player.getViewXRot(partial) - Mth.lerp(partial,player.xBobO,player.xBob)) * .1f));
        pose.mulPose(Axis.YP.rotationDegrees((player.getViewYRot(partial) - Mth.lerp(partial,player.yBobO,player.yBob)) * .1f));
        apply(pose, sign, swing, 0, motion);
        var tip = RodCurve.at(RodCurve.TIP, motion.bend());
        Vector3f p = pose.last().pose().transformPosition(0, (tip.offsetY(RodCurve.EYE_Z)-8)/16,
                (tip.offsetZ(RodCurve.EYE_Z)-8)/16, new Vector3f());
        // Hands use a 70 degree vertical FOV, while the world projection follows the player's slider.
        double scale = 1 / (Math.tan(Math.toRadians(35)) * RenderSystem.getProjectionMatrix().m11());
        return camera.getPosition().add(new Vec3(camera.getLookVector()).scale(-p.z))
                .add(new Vec3(camera.getLeftVector()).scale(-p.x * scale))
                .add(new Vec3(camera.getUpVector()).scale(p.y * scale));
    }
}
