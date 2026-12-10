package com.christmassurvival.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.client.wearable.WearableRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: draws worn gloves and mittens on the visible arm after vanilla draws the arm and sleeve. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private PlayerRendererMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "renderHand", at = @At("TAIL"))
    private void christmassurvival$renderHandWearables(PoseStack poseStack, MultiBufferSource buffers, int light,
                                                   AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        WearableRenderer.renderFirstPersonArm(poseStack, buffers, light, player, arm, arm == this.getModel().rightArm);
    }
}
