package com.christmassurvival.mixin;

import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The horse's head group, so the Reindeer Tack can follow the head. */
@Mixin(HorseModel.class)
public interface HorseModelAccessor {
    @Accessor("headParts")
    ModelPart christmassurvival$headParts();
}
