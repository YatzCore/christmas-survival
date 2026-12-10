package com.christmassurvival.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.client.KarmaTiersClient;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Karma Badge: a tier-coloured star before the wearer's name tag. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @ModifyArg(method = "render", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V"))
    private Component christmassurvival$badgeGlyph(Entity entity, Component name, PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick) {
        if (!(entity instanceof Player player) || !WearableQuery.wears(player, ModWearables.KARMA_BADGE)) return name;
        KarmaTier tier = KarmaTiersClient.get(player.getUUID());
        return Component.literal("\u2605 ").withStyle(Style.EMPTY.withColor(tier.getColorRgb())).append(name);
    }
}
