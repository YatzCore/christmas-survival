package com.christmassurvival.network;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.item.GarlandControllerItem;
import com.christmassurvival.lights.LightApplier;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightGroupsSavedData;
import com.christmassurvival.lights.LightLinker;
import com.christmassurvival.lights.LightNetwork;
import com.christmassurvival.lights.LightPassword;
import net.minecraft.nbt.CompoundTag;
import com.christmassurvival.platform.Services;
import com.christmassurvival.tree.TreeDecorationSlot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ServerPacketHandlers {
    private ServerPacketHandlers() {}

    public static void handleRemoveTreeDecoration(ServerPlayer player, RemoveTreeDecorationPayload payload) {
        ServerLevel level = player.serverLevel();
        if (player.blockPosition().distSqr(payload.treePos()) > 100.0) {
            return;
        }
        BlockEntity be = level.getBlockEntity(payload.treePos());
        if (!(be instanceof ChristmasTreeBlockEntity treeBe)) {
            return;
        }
        TreeDecorationSlot slot = TreeDecorationSlot.byId(payload.slotId());
        ItemStack removed = treeBe.removeDecoration(slot);
        if (!removed.isEmpty()) {
            if (!player.getInventory().add(removed)) {
                Block.popResource(level, payload.treePos().above(), removed);
            }
            level.playSound(null, payload.treePos(), SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.7f, 1.3f);
        }
        // Push refreshed state back to client GUI
        Services.PLATFORM.sendToPlayer(player, SyncTreeGuiPayload.from(payload.treePos(), treeBe));
    }

    public static void handleSelectSculpture(ServerPlayer player, SelectSculpturePayload payload) {
        if (player.containerMenu instanceof com.christmassurvival.sculpt.SculptingMenu menu
                && menu.containerId == payload.containerId()) {
            menu.selectRecipe(payload.recipeIndex());
        }
    }

    /** Controller screen edits. Only the holder of that group's controller may change it. */
    public static void handleUpdateLightGroup(ServerPlayer player, UpdateLightGroupPayload payload) {
        if (GarlandControllerItem.heldFor(player, payload.group()).isEmpty()) return;
        LightGroupsSavedData data = LightGroupsSavedData.get(player.server);
        LightGroup old = data.get(payload.group());
        if (old == null || payload.settings() == null) return;
        if (!old.mayManage(player.getUUID())) {
            LightNetwork.send(player, old); // undo the sender's local preview
            return;
        }
        CompoundTag tag = payload.settings().copy();
        tag.putUUID("id", payload.group());
        tag.remove("pw");
        tag.remove("salt");
        LightGroup next = LightGroup.load(tag).sanitized();
        next.memberCount = old.memberCount;
        next.owner = old.owner != null ? old.owner : player.getUUID();
        next.passwordHash = old.passwordHash;
        next.salt = old.salt;
        if (payload.clearPassword()) {
            next.passwordHash = null;
            next.salt = null;
        } else if (payload.newPassword() != null && !payload.newPassword().isEmpty()) {
            String pw = payload.newPassword();
            if (pw.length() > LightPassword.MAX_LENGTH) pw = pw.substring(0, LightPassword.MAX_LENGTH);
            next.salt = LightPassword.newSalt();
            next.passwordHash = LightPassword.hash(pw, next.salt);
        }
        next.locked = next.passwordHash != null;
        data.put(next);
        LightNetwork.broadcast(player.server, next);
        LightApplier.applyGroup(player.serverLevel(), next);
    }

    /** Second try at linking someone else's protected lights, with the password the player typed. */
    public static void handleLinkWithPassword(ServerPlayer player, LinkWithPasswordPayload payload) {
        ItemStack controller = GarlandControllerItem.heldAny(player);
        if (controller.isEmpty()) return;
        String pw = payload.password() == null ? "" : payload.password();
        if (pw.length() > LightPassword.MAX_LENGTH) pw = pw.substring(0, LightPassword.MAX_LENGTH);
        if (payload.spanId() != null) {
            LightLinker.LinkResult result = com.christmassurvival.garland.GarlandManager.toggleSpanWithController(player, controller, payload.spanId(), pw);
            if (result == LightLinker.LinkResult.NEEDS_PASSWORD) result = LightLinker.LinkResult.WRONG_PASSWORD;
            GarlandControllerItem.reportForSpan(player, result, payload.target(), payload.spanId(), controller);
            return;
        }
        if (player.blockPosition().distSqr(payload.target()) > 100.0) return;
        LightLinker.LinkResult result = LightLinker.toggle(player, controller, payload.target(), pw);
        if (result == LightLinker.LinkResult.NEEDS_PASSWORD) result = LightLinker.LinkResult.WRONG_PASSWORD;
        GarlandControllerItem.report(player, result, payload.target(), controller);
    }

    public static void handleGarlandAction(ServerPlayer player, GarlandActionPayload payload) {
        switch (payload.action()) {
            case CANCEL_ANCHOR -> com.christmassurvival.garland.GarlandManager.cancelPendingOnAir(player);
            case CLIP_DECOR -> {
                if (payload.spanId() != null) {
                    com.christmassurvival.garland.GarlandManager.clipDecor(player, payload.spanId(), payload.t(), payload.hand());
                }
            }
            case CUT -> {
                if (payload.spanId() != null) {
                    com.christmassurvival.garland.GarlandManager.cutSpanOrOrnament(player, payload.spanId(), payload.ornamentId(), payload.hand());
                }
            }
            case USE_STOCKING -> {
                if (payload.spanId() != null && payload.ornamentId() != null) {
                    com.christmassurvival.garland.GarlandManager.useClippedStocking(player, payload.spanId(), payload.ornamentId(), payload.hand());
                }
            }
            case LINK_WEARABLE -> {
                if (payload.spanId() != null) {
                    com.christmassurvival.garland.GarlandManager.linkWearable(player, payload.spanId(), payload.hand());
                }
            }
            case LINK_LIGHTS -> {
                if (payload.spanId() != null) {
                    ItemStack controller = player.getItemInHand(payload.hand());
                    if (!(controller.getItem() instanceof GarlandControllerItem)) return;
                    var span = com.christmassurvival.garland.HangingGarlandSavedData.get(player.serverLevel()).get(payload.spanId());
                    net.minecraft.core.BlockPos anchor = span != null ? span.posA : player.blockPosition();
                    LightLinker.LinkResult result = com.christmassurvival.garland.GarlandManager.toggleSpanWithController(player, controller, payload.spanId(), null);
                    GarlandControllerItem.reportForSpan(player, result, anchor, payload.spanId(), controller);
                }
            }
        }
    }

    public static void handleSealGift(ServerPlayer player, SealGiftPayload payload) {
        if (player.containerMenu instanceof com.christmassurvival.gift.GiftPackingMenu menu) {
            menu.sealGift(player, payload.recipient(), payload.note(), payload.armAsHazard());
        }
    }

    public static void handleSaveGiftDraft(ServerPlayer player, SaveGiftDraftPayload payload) {
        if (player.containerMenu instanceof com.christmassurvival.gift.GiftPackingMenu menu) {
            menu.saveDraftLabels(payload.recipient(), payload.note());
        }
    }

    public static void handleIceFishingReel(ServerPlayer player, IceFishingReelPayload payload) {
        com.christmassurvival.fishing.IceFishingManager.setReeling(player, payload.reeling());
    }

    public static void handleSaveWishlistLetter(ServerPlayer player, SaveWishlistLetterPayload payload) {
        if (com.christmassurvival.wearable.ModDataComponents.WISHLIST_DATA == null) return;
        ItemStack stack = player.getItemInHand(payload.hand());
        if (!(stack.getItem() instanceof com.christmassurvival.item.WishlistLetterItem)) return;
        String note = payload.note() == null ? "" : payload.note().trim();
        if (note.length() > 64) note = note.substring(0, 64);
        var data = new com.christmassurvival.delivery.WishlistData(
                player.getUUID(), player.getScoreboardName(), payload.theme().id(), note, true);
        stack.set(com.christmassurvival.wearable.ModDataComponents.WISHLIST_DATA.get(), data);
        player.level().playSound(null, player.blockPosition(),
                net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.2f);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "message.christmassurvival.wishlist_signed").withStyle(net.minecraft.ChatFormatting.GOLD), true);
    }

    public static void handleAdventCalendarAction(ServerPlayer player, AdventCalendarActionPayload payload) {
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(payload.pos()) || player.blockPosition().distSqr(payload.pos()) > 64.0) return;
        if (level.getBlockEntity(payload.pos()) instanceof com.christmassurvival.block.AdventCalendarBlockEntity be) {
            be.tryOpenDoor(player, payload.doorIndex());
            com.christmassurvival.platform.Services.PLATFORM.sendToPlayer(
                    player, be.buildSyncPayload(level.getDayTime() / 24000L));
        }
    }
}
