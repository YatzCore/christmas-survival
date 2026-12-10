package com.christmassurvival.mixin;

import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes OcelotModel/CatModel's animated bones so cat winter costumes follow sitting, lying, and sprinting poses. */
@Mixin(OcelotModel.class)
public interface OcelotModelAccessor {
    @Accessor("head")
    ModelPart christmassurvival$head();

    @Accessor("body")
    ModelPart christmassurvival$body();

    @Accessor("leftHindLeg")
    ModelPart christmassurvival$leftHindLeg();

    @Accessor("rightHindLeg")
    ModelPart christmassurvival$rightHindLeg();

    @Accessor("leftFrontLeg")
    ModelPart christmassurvival$leftFrontLeg();

    @Accessor("rightFrontLeg")
    ModelPart christmassurvival$rightFrontLeg();
}
