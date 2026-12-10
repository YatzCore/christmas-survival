package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.mixin.OcelotModelAccessor;
import com.christmassurvival.mixin.WolfModelAccessor;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;

/**
 * Baked 3D pet costume (or combined outer accessory / light wrap) whose bone poses copy from the live
 * WolfModel or CatModel every frame, including baby puppy/kitten scaling and spring-simulated parts.
 */
public final class PetCostumeModel {
    public final PetCostumeMeshes.Spec spec;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart realHead;
    private final ModelPart upperBody;
    private final ModelPart body;
    private final ModelPart rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg;
    private final ModelPart tail, realTail;
    private final List<ModelPart> bodyParts;
    private final List<ModelPart[]> bulbChains = new ArrayList<>();
    private final List<WearableModel.Spring> springs = new ArrayList<>();

    public PetCostumeModel(PetCostumeMeshes.Spec spec, ModelPart root) {
        this.spec = spec;
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        if (spec.species() == PetCostumeMeshes.Species.WOLF) {
            this.realHead = this.head.getChild("real_head");
            this.upperBody = root.getChild("upper_body");
            this.tail = root.getChild("tail");
            this.realTail = this.tail.getChild("real_tail");
            this.bodyParts = List.of(this.upperBody, this.body, this.rightHindLeg, this.leftHindLeg,
                    this.rightFrontLeg, this.leftFrontLeg, this.tail);
        } else {
            this.realHead = null;
            this.upperBody = null;
            this.tail = null;
            this.realTail = null;
            this.bodyParts = List.of(this.body, this.leftHindLeg, this.rightHindLeg,
                    this.leftFrontLeg, this.rightFrontLeg);
        }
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
            while (true) {
                ModelPart next = onlyChild(cur);
                if (next == null) break;
                segs.add(next);
                cur = next;
            }
            springs.add(new WearableModel.Spring(s[0], segs.toArray(new ModelPart[0])));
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
        for (String name : List.of("tip2", "pompom", "bell_tip", "cape1", "cape2", "scarf1", "scarf2")) {
            if (part.hasChild(name)) {
                if (found != null) return null;
                found = part.getChild(name);
            }
        }
        return found;
    }

    public List<WearableModel.Spring> springs() {
        return springs;
    }

    public int bulbCount() {
        return bulbChains.size();
    }

    public void poseWolf(WolfModel<?> parent) {
        root.getAllParts().forEach(ModelPart::resetPose);
        WolfModelAccessor acc = (WolfModelAccessor) parent;
        head.copyFrom(acc.christmassurvival$head());
        realHead.copyFrom(acc.christmassurvival$realHead());
        upperBody.copyFrom(acc.christmassurvival$upperBody());
        body.copyFrom(acc.christmassurvival$body());
        rightFrontLeg.copyFrom(acc.christmassurvival$rightFrontLeg());
        leftFrontLeg.copyFrom(acc.christmassurvival$leftFrontLeg());
        rightHindLeg.copyFrom(acc.christmassurvival$rightHindLeg());
        leftHindLeg.copyFrom(acc.christmassurvival$leftHindLeg());
        tail.copyFrom(acc.christmassurvival$tail());
        realTail.copyFrom(acc.christmassurvival$realTail());
    }

    public void poseCat(OcelotModel<?> parent) {
        root.getAllParts().forEach(ModelPart::resetPose);
        OcelotModelAccessor acc = (OcelotModelAccessor) parent;
        head.copyFrom(acc.christmassurvival$head());
        body.copyFrom(acc.christmassurvival$body());
        leftFrontLeg.copyFrom(acc.christmassurvival$leftFrontLeg());
        rightFrontLeg.copyFrom(acc.christmassurvival$rightFrontLeg());
        leftHindLeg.copyFrom(acc.christmassurvival$leftHindLeg());
        rightHindLeg.copyFrom(acc.christmassurvival$rightHindLeg());
    }

    /** Adjusts neck/torso scale slightly when rendering combined outer collars or harnesses over extra-fluffy costumes. */
    public void scaleCollarRing(float scale) {
        if (scale == 1.0f) return;
        ModelPart collarBone = spec.species() == PetCostumeMeshes.Species.WOLF ? upperBody : body;
        collarBone.xScale *= scale;
        collarBone.zScale *= scale;
    }

    public void scaleHarness(float scale) {
        if (scale == 1.0f || upperBody == null) return;
        upperBody.xScale *= scale;
        upperBody.zScale *= scale;
        body.xScale *= scale;
        body.zScale *= scale;
    }

    public void render(PoseStack ps, VertexConsumer consumer, int light, int overlay, int color, boolean baby, boolean includeBulbs) {
        if (!includeBulbs) setBulbsVisible(false);
        if (!baby) {
            root.render(ps, consumer, light, overlay, color);
        } else {
            ps.pushPose();
            if (spec.species() == PetCostumeMeshes.Species.CAT) {
                ps.scale(0.75f, 0.75f, 0.75f);
                ps.translate(0.0f, 10.0f / 16.0f, 4.0f / 16.0f);
            } else {
                ps.translate(0.0f, 5.0f / 16.0f, 2.0f / 16.0f);
            }
            head.render(ps, consumer, light, overlay, color);
            ps.popPose();

            ps.pushPose();
            ps.scale(0.5f, 0.5f, 0.5f);
            ps.translate(0.0f, 24.0f / 16.0f, 0.0f);
            for (ModelPart part : bodyParts) {
                part.render(ps, consumer, light, overlay, color);
            }
            ps.popPose();
        }
        if (!includeBulbs) setBulbsVisible(true);
    }

    public void renderBulb(int index, PoseStack ps, VertexConsumer consumer, int light, int overlay, int color, boolean baby) {
        ModelPart[] chain = bulbChains.get(index);
        for (ModelPart p : chain) {
            if (!p.visible) return;
        }
        ps.pushPose();
        if (baby) {
            if (chain[0] == head) {
                if (spec.species() == PetCostumeMeshes.Species.CAT) {
                    ps.scale(0.75f, 0.75f, 0.75f);
                    ps.translate(0.0f, 10.0f / 16.0f, 4.0f / 16.0f);
                } else {
                    ps.translate(0.0f, 5.0f / 16.0f, 2.0f / 16.0f);
                }
            } else {
                ps.scale(0.5f, 0.5f, 0.5f);
                ps.translate(0.0f, 24.0f / 16.0f, 0.0f);
            }
        }
        root.translateAndRotate(ps);
        for (int i = 0; i < chain.length - 1; i++) {
            chain[i].translateAndRotate(ps);
        }
        chain[chain.length - 1].render(ps, consumer, light, overlay, color);
        ps.popPose();
    }

    private void setBulbsVisible(boolean visible) {
        for (ModelPart[] chain : bulbChains) {
            chain[chain.length - 1].visible = visible;
        }
    }
}
