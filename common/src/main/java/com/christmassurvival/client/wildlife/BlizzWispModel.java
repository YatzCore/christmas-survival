package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.BlizzWispEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Swirling crystalline ice-ember wisp model: glowing frost core orbited by two tilted rings of snow-ice shards.
 */
public class BlizzWispModel extends HierarchicalModel<BlizzWispEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("blizz_wisp"), "main");

    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart ringOuter;
    private final ModelPart ringInner;

    public BlizzWispModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        this.ringOuter = root.getChild("ring_outer");
        this.ringInner = root.getChild("ring_inner");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3f, -4f, -3f, 6f, 8f, 6f),
                PartPose.offset(0f, 12f, 0f));

        PartDefinition outer = root.addOrReplaceChild("ring_outer", CubeListBuilder.create(),
                PartPose.offset(0f, 12f, 0f));
        outer.addOrReplaceChild("shard_n", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1f, -3f, -8f, 2f, 6f, 2f), PartPose.ZERO);
        outer.addOrReplaceChild("shard_s", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1f, -3f, 6f, 2f, 6f, 2f), PartPose.ZERO);
        outer.addOrReplaceChild("shard_w", CubeListBuilder.create()
                .texOffs(24, 8).addBox(-8f, -3f, -1f, 2f, 6f, 2f), PartPose.ZERO);
        outer.addOrReplaceChild("shard_e", CubeListBuilder.create()
                .texOffs(24, 8).addBox(6f, -3f, -1f, 2f, 6f, 2f), PartPose.ZERO);

        PartDefinition inner = root.addOrReplaceChild("ring_inner", CubeListBuilder.create(),
                PartPose.offset(0f, 12f, 0f));
        inner.addOrReplaceChild("ember_a", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-1f, -1.5f, -5.5f, 2f, 3f, 2f), PartPose.ZERO);
        inner.addOrReplaceChild("ember_b", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-1f, -1.5f, 3.5f, 2f, 3f, 2f), PartPose.ZERO);
        inner.addOrReplaceChild("ember_c", CubeListBuilder.create()
                .texOffs(8, 14).addBox(-5.5f, -1.5f, -1f, 2f, 3f, 2f), PartPose.ZERO);
        inner.addOrReplaceChild("ember_d", CubeListBuilder.create()
                .texOffs(8, 14).addBox(3.5f, -1.5f, -1f, 2f, 3f, 2f), PartPose.ZERO);

        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BlizzWispEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float bob = Mth.sin(ageInTicks * 0.16f) * 1.4f;
        core.y = 12f + bob;
        core.yRot = ageInTicks * 0.08f;

        ringOuter.y = 12f + bob * 0.6f;
        ringOuter.yRot = ageInTicks * 0.14f;
        ringOuter.zRot = 0.25f * Mth.sin(ageInTicks * 0.05f);

        ringInner.y = 12f - bob * 0.5f;
        ringInner.yRot = -ageInTicks * 0.20f;
        ringInner.xRot = 0.30f * Mth.cos(ageInTicks * 0.07f);
    }
}
