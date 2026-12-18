package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;

/**
 * A baked wearable mesh: six humanoid bones whose pose is copied from the wearer's model every frame,
 * plus named parts for bulbs and swinging physics.
 */
public final class WearableModel {
    public final WearableMeshes.Spec spec;
    private final ModelPart root;
    private final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg;
    /** Bulb parts with their ancestor chain (root excluded), in bulb index order. */
    private final List<ModelPart[]> bulbChains = new ArrayList<>();
    private final List<Spring> springs = new ArrayList<>();

    /** A swinging part: its role and the chain of segment parts (first = the part named in the spec). */
    public record Spring(String role, ModelPart[] segments) {}

    public WearableModel(WearableMeshes.Spec spec, ModelPart root) {
        this.spec = spec;
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        for (String[] path : spec.bulbs()) {
            bulbChains.add(chain(path));
        }
        for (String[] s : spec.springs()) {
            String[] path = new String[s.length - 1];
            System.arraycopy(s, 1, path, 0, path.length);
            ModelPart first = chain(path)[path.length - 1];
            List<ModelPart> segs = new ArrayList<>();
            ModelPart cur = first;
            segs.add(cur);
            // follow single-child descendants (cape0 -> cape1 -> cape2, tip2 -> pompom)
            while (true) {
                ModelPart next = onlyChild(cur);
                if (next == null) break;
                segs.add(next);
                cur = next;
            }
            springs.add(new Spring(s[0], segs.toArray(new ModelPart[0])));
        }
    }

    private ModelPart[] chain(String[] path) {
        ModelPart[] out = new ModelPart[path.length];
        ModelPart cur = root;
        for (int i = 0; i < path.length; i++) {
            cur = cur.getChild(path[i]);
            out[i] = cur;
        }
        return out;
    }

    private static ModelPart onlyChild(ModelPart part) {
        ModelPart found = null;
        for (String name : List.of("cape1", "cape2", "tail1", "tail2", "pompom")) {
            if (part.hasChild(name)) {
                if (found != null) return null;
                found = part.getChild(name);
            }
        }
        return found;
    }

    public List<Spring> springs() {
        return springs;
    }

    public int bulbCount() {
        return bulbChains.size();
    }

    /** Copy the wearer's bone poses and reset all named parts to their rest pose. */
    public void pose(HumanoidModel<?> parent) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.copyFrom(parent.head);
        body.copyFrom(parent.body);
        rightArm.copyFrom(parent.rightArm);
        leftArm.copyFrom(parent.leftArm);
        rightLeg.copyFrom(parent.rightLeg);
        leftLeg.copyFrom(parent.leftLeg);
        head.visible = parent.head.visible;
        body.visible = parent.body.visible;
        rightArm.visible = parent.rightArm.visible;
        leftArm.visible = parent.leftArm.visible;
        rightLeg.visible = parent.rightLeg.visible;
        leftLeg.visible = parent.leftLeg.visible;
    }

    /**
     * Narrows both arm bones to the 3px slim (Alex) arm: x scaled by 3/4 and re-centred on the slim arm. Only for
     * bare-arm meshes; meshes worn over a chestplate keep the 4px armor sleeve width, like vanilla armor.
     */
    public void slimArms() {
        rightArm.xScale = 0.75f;
        rightArm.x += 0.25f;
        leftArm.xScale = 0.75f;
        leftArm.x -= 0.25f;
    }

    /** Poses only one arm, copied from a first-person arm part; every other bone is hidden. */
    public void poseSingleArm(boolean right, ModelPart source, boolean slim) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.visible = body.visible = rightLeg.visible = leftLeg.visible = false;
        ModelPart arm = right ? rightArm : leftArm;
        (right ? leftArm : rightArm).visible = false;
        arm.copyFrom(source);
        arm.visible = true;
        if (slim) {
            arm.xScale = 0.75f;
            arm.x += right ? 0.25f : -0.25f;
        }
        if (spec.id().startsWith("hockey_jersey_")) {
            // The padded third-person sleeve is six pixels wide and reaches the fingertips.
            // Fit it over the skin layer and stop at the wrist, preserving the stripe UVs.
            arm.x += (right ? -1f : 1f) * arm.xScale * .20f;
            arm.xScale *= .80f;
            arm.zScale = .80f;
            arm.yScale = .58f;
        }
    }

    /** Draws the whole model; with {@code includeBulbs == false} the bulb parts are skipped. */
    public void render(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color, boolean includeBulbs) {
        if (!includeBulbs) setBulbsVisible(false);
        root.render(poseStack, consumer, light, overlay, color);
        if (!includeBulbs) setBulbsVisible(true);
    }

    /** Renders one bulb alone (its ancestors' transforms applied, nothing else drawn). */
    public void renderBulb(int index, PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color) {
        ModelPart[] chain = bulbChains.get(index);
        for (ModelPart p : chain) {
            if (!p.visible) return;
        }
        poseStack.pushPose();
        root.translateAndRotate(poseStack);
        for (int i = 0; i < chain.length - 1; i++) {
            chain[i].translateAndRotate(poseStack);
        }
        chain[chain.length - 1].render(poseStack, consumer, light, overlay, color);
        poseStack.popPose();
    }

    private void setBulbsVisible(boolean visible) {
        for (ModelPart[] chain : bulbChains) {
            chain[chain.length - 1].visible = visible;
        }
    }
}
