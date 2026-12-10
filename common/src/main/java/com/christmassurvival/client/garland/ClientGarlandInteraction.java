package com.christmassurvival.client.garland;

import com.christmassurvival.garland.DecorKind;
import com.christmassurvival.garland.StrandKind;
import com.christmassurvival.item.GarlandControllerItem;
import com.christmassurvival.network.GarlandActionPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.wearable.WearableLightLink;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.HitResult;

/** Client raycast interaction handler for mid-air draped strands, clipped ornaments, and pending anchors. */
public final class ClientGarlandInteraction {
    private ClientGarlandInteraction() {}

    /** Left-click: cuts a clipped ornament or draped strand if closer than any targeted block. */
    public static boolean onAttack(Minecraft mc) {
        if (mc.player == null || mc.level == null) return false;
        double maxDist = blockReachLimit(mc);
        ClientGarlandState.PickHit hit = ClientGarlandState.pickTarget(mc.player, 1.0f, maxDist);
        if (hit == null) return false;
        Services.PLATFORM.sendToServer(new GarlandActionPayload(
                GarlandActionPayload.Action.CUT,
                hit.span().id,
                hit.ornament() != null ? hit.ornament().id : null,
                hit.t(),
                InteractionHand.MAIN_HAND
        ));
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    /** Right-click: cancels pending anchor on air click, or clips/links/shears/uses a draped strand or ornament. */
    public static boolean onUse(Minecraft mc) {
        if (mc.player == null || mc.level == null) return false;

        double maxDist = blockReachLimit(mc);
        ClientGarlandState.PickHit hit = ClientGarlandState.pickTarget(mc.player, 1.0f, maxDist);

        if (hit != null) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack held = mc.player.getItemInHand(hand);
                if (held.getItem() instanceof ShearsItem) {
                    Services.PLATFORM.sendToServer(new GarlandActionPayload(
                            GarlandActionPayload.Action.CUT,
                            hit.span().id,
                            hit.ornament() != null ? hit.ornament().id : null,
                            hit.t(), hand));
                    mc.player.swing(hand);
                    return true;
                }
                if (held.getItem() instanceof GarlandControllerItem && hit.span().kind == StrandKind.LIGHTS) {
                    Services.PLATFORM.sendToServer(new GarlandActionPayload(
                            GarlandActionPayload.Action.LINK_LIGHTS, hit.span().id, null, hit.t(), hand));
                    mc.player.swing(hand);
                    return true;
                }
                if (mc.player.isSecondaryUseActive() && WearableLightLink.canLink(held)
                        && hit.span().kind == StrandKind.LIGHTS) {
                    Services.PLATFORM.sendToServer(new GarlandActionPayload(
                            GarlandActionPayload.Action.LINK_WEARABLE, hit.span().id, null, hit.t(), hand));
                    mc.player.swing(hand);
                    return true;
                }
                if (hit.ornament() != null && hit.ornament().kind == DecorKind.STOCKING
                        && (held.is(Items.COOKIE) || held.is(Items.MILK_BUCKET) || hit.ornament().filled)) {
                    Services.PLATFORM.sendToServer(new GarlandActionPayload(
                            GarlandActionPayload.Action.USE_STOCKING, hit.span().id, hit.ornament().id, hit.t(), hand));
                    mc.player.swing(hand);
                    return true;
                }
                if (hit.ornament() == null && DecorKind.fromItem(held) != null) {
                    Services.PLATFORM.sendToServer(new GarlandActionPayload(
                            GarlandActionPayload.Action.CLIP_DECOR, hit.span().id, null, hit.t(), hand));
                    mc.player.swing(hand);
                    return true;
                }
            }
        }

        if (ClientGarlandState.hasPendingAnchor()
                && (mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS)) {
            Services.PLATFORM.sendToServer(new GarlandActionPayload(
                    GarlandActionPayload.Action.CANCEL_ANCHOR, null, null, 0f, InteractionHand.MAIN_HAND));
            return true;
        }
        return false;
    }

    private static double blockReachLimit(Minecraft mc) {
        double reach = mc.player.blockInteractionRange();
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            return Math.min(reach, mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition()));
        }
        return reach;
    }
}
