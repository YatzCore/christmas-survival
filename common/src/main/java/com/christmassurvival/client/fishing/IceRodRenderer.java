package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** Animate the original baked item, preserving its atlas UVs, enchantment glint and display transforms. */
public final class IceRodRenderer {
    private static final int SPOOL = 1, BLANK = 2;
    private static final float AXLE_Y = 5.1f, AXLE_Z = 3.88f;
    private static BakedModel cached;
    private static List<BakedQuad> quads;
    private static boolean rigged;

    private IceRodRenderer() {}

    public static boolean render(Player player, ItemStack stack, ItemDisplayContext context, boolean left,
                                 PoseStack poses, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        var model = mc.getItemRenderer().getModel(stack, player.level(), player, player.getId());
        if (cached != model) {
            cached = model;
            quads = model.getQuads(null, null, RandomSource.create(42));
            rigged = quads.stream().anyMatch(q -> q.getTintIndex() == BLANK)
                    && quads.stream().anyMatch(q -> q.getTintIndex() == SPOOL);
        }
        if (!rigged) return false;

        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        var motion = RodAnimations.pose(player, left, partial);
        poses.pushPose();
        model.getTransforms().getTransform(context).apply(left, poses);
        poses.translate(-.5, -.5, -.5);
        var pose = poses.last();
        if (!context.firstPerson()) {
            var tip = RodCurve.at(RodCurve.TIP, motion.bend());
            Vector3f p = pose.pose().transformPosition(.5f, tip.offsetY(RodCurve.EYE_Z)/16,
                    tip.offsetZ(RodCurve.EYE_Z)/16, new Vector3f());
            RodAnimations.guide(player, left, mc.gameRenderer.getMainCamera().getPosition().add(new Vec3(p)));
        }

        var vertices = ItemRenderer.getFoilBufferDirect(buffers, ItemBlockRenderTypes.getRenderType(stack, true),
                true, stack.hasFoil());
        float sin = (float)Math.sin(motion.reel()), cos = (float)Math.cos(motion.reel());
        for (var quad : quads) {
            int group = quad.getTintIndex();
            var normal = quad.getDirection();
            int[] data = quad.getVertices();
            int stride = data.length / 4;
            for (int i=0; i<4; i++) {
                // Mirror the crank to the visible side of the left-hand grip and reverse winding.
                int k = (left ? 3-i : i) * stride;
                float x = Float.intBitsToFloat(data[k]);
                float y = 16 * Float.intBitsToFloat(data[k+1]);
                float z = 16 * Float.intBitsToFloat(data[k+2]);
                float ny = normal.getStepY(), nz = normal.getStepZ();
                if (group == SPOOL) {
                    float dy = y-AXLE_Y, dz = z-AXLE_Z;
                    y = AXLE_Y + dy*cos - dz*sin;
                    z = AXLE_Z + dy*sin + dz*cos;
                    ny = normal.getStepY()*cos - normal.getStepZ()*sin;
                    nz = normal.getStepY()*sin + normal.getStepZ()*cos;
                } else if (group == BLANK) {
                    // The three lengths of fishing line span guide to guide as straight chords.
                    var section = RodCurve.at(y, motion.bend());
                    y = section.offsetY(z);
                    z = section.offsetZ(z);
                    ny = normal.getStepY()*section.cos() + normal.getStepZ()*section.sin();
                    nz = normal.getStepZ()*section.cos() - normal.getStepY()*section.sin();
                }
                vertices.addVertex(pose, left ? 1-x : x, y/16, z/16)
                        .setColor(-1).setUv(Float.intBitsToFloat(data[k+4]), Float.intBitsToFloat(data[k+5]))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, left ? -normal.getStepX() : normal.getStepX(), ny, nz);
            }
        }
        poses.popPose();
        return true;
    }
}
