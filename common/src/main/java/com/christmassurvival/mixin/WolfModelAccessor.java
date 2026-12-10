package com.christmassurvival.mixin;

import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes WolfModel's animated bones so dog winter costumes follow every pose, tilt, and shake. */
@Mixin(WolfModel.class)
public interface WolfModelAccessor {
    @Accessor("head")
    ModelPart christmassurvival$head();

    @Accessor("realHead")
    ModelPart christmassurvival$realHead();

    @Accessor("body")
    ModelPart christmassurvival$body();

    @Accessor("upperBody")
    ModelPart christmassurvival$upperBody();

    @Accessor("rightHindLeg")
    ModelPart christmassurvival$rightHindLeg();

    @Accessor("leftHindLeg")
    ModelPart christmassurvival$leftHindLeg();

    @Accessor("rightFrontLeg")
    ModelPart christmassurvival$rightFrontLeg();

    @Accessor("leftFrontLeg")
    ModelPart christmassurvival$leftFrontLeg();

    @Accessor("tail")
    ModelPart christmassurvival$tail();

    @Accessor("realTail")
    ModelPart christmassurvival$realTail();
}
