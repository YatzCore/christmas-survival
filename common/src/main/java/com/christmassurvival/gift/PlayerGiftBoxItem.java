package com.christmassurvival.gift;

import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Item form of a player-craftable tiered Gift Box.
 * - Unsealed: right-click air to open Packing UI; right-click fluids/blocks/mobs to capture hazards/mobs directly.
 * - Sealed: right-click air to shake for a pure audio clue; right-click block to place; right-click player to hand over.
 * - Wrapped (disguised with Wrapping Paper): renames to "Wrapped Gift" and hides tier info completely!
 */
public class PlayerGiftBoxItem extends BlockItem {
    private final GiftBoxTier tier;

    public PlayerGiftBoxItem(PlayerGiftBoxBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.getTier();
    }

    public GiftBoxTier getTier() {
        return tier;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false; // Prevents recursive nesting inside gift boxes, shulker boxes, or Santa's Sack
    }

    public static GiftPayload getPayload(ItemStack stack) {
        if (stack == null || stack.isEmpty() || ModDataComponents.GIFT_PAYLOAD == null) {
            return GiftPayload.EMPTY;
        }
        GiftPayload p = stack.get(ModDataComponents.GIFT_PAYLOAD.get());
        return p == null ? GiftPayload.EMPTY : p;
    }

    public static void setPayload(ItemStack stack, GiftPayload payload) {
        if (stack == null || stack.isEmpty() || ModDataComponents.GIFT_PAYLOAD == null) return;
        stack.set(ModDataComponents.GIFT_PAYLOAD.get(), payload == null ? GiftPayload.EMPTY : payload);
    }

    public static boolean isSealed(ItemStack stack) {
        return getPayload(stack).sealed();
    }

    @Override
    public Component getName(ItemStack stack) {
        GiftPayload payload = getPayload(stack);
        if (payload.sealed() && payload.isWrapped()) {
            return Component.translatable("item.christmassurvival.wrapped_gift");
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GiftPayload payload = getPayload(stack);

        if (payload.sealed()) {
            // Shake sealed box in hand for pure audio clue!
            if (player.getCooldowns().isOnCooldown(this)) {
                return InteractionResultHolder.pass(stack);
            }
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                GiftSoundHints.playShakeSound(serverLevel, player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        tier, payload, serverLevel.random);
                player.getCooldowns().addCooldown(this, GiftSoundHints.SHAKE_COOLDOWN_TICKS);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        // Unsealed: first check if player is right-clicking a fluid source (water / lava) to scoop!
        BlockHitResult fluidHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (fluidHit.getType() == HitResult.Type.BLOCK) {
            BlockPos hitPos = fluidHit.getBlockPos();
            BlockState hitState = level.getBlockState(hitPos);
            GiftHazardType fluidHazard = GiftCaptureRules.hazardFromBlockState(hitState);
            if (fluidHazard != null && (fluidHazard == GiftHazardType.WATER || fluidHazard == GiftHazardType.LAVA)) {
                if (tryCaptureBlockHazard(level, hitPos, player, stack, payload, fluidHazard)) {
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }
                return InteractionResultHolder.fail(stack);
            }
        }

        // Otherwise open the Packing UI!
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            openPackingMenu(sp, hand, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        Level level = context.getLevel();
        GiftPayload payload = getPayload(stack);

        if (!payload.sealed()) {
            // Unsealed: check if clicking a capturable hazard block (anvil, cobweb, powder snow)
            BlockPos pos = context.getClickedPos();
            BlockState state = level.getBlockState(pos);
            GiftHazardType hazard = GiftCaptureRules.hazardFromBlockState(state);
            if (hazard != null && player != null) {
                if (tryCaptureBlockHazard(level, pos, player, stack, payload, hazard)) {
                    return InteractionResult.sidedSuccess(level.isClientSide());
                }
                return InteractionResult.FAIL;
            }
            // Otherwise open Packing UI instead of placing an empty unsealed box
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                openPackingMenu(sp, context.getHand(), stack);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // Sealed: place in world normally!
        return super.useOn(context);
    }

    private boolean tryCaptureBlockHazard(Level level, BlockPos pos, Player player, ItemStack stack,
                                          GiftPayload currentPayload, GiftHazardType hazard) {
        if (!tier.supportsHazard(hazard)) {
            if (!level.isClientSide()) {
                String key = hazard.isExtreme()
                        ? "message.christmassurvival.gift_needs_reinforced_hazard"
                        : "message.christmassurvival.gift_needs_iron_hazard";
                GiftEntityInteraction.notifyDeny(player, key);
            }
            return false;
        }
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            if (!level.mayInteract(player, pos)) return false;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            GiftPayload sealed = GiftPayload.ofHazard(
                    hazard,
                    player.getUUID(),
                    player.getName().getString(),
                    currentPayload.recipientName(),
                    currentPayload.note()
            );
            setPayload(stack, sealed);
            GiftEntityInteraction.playCaptureEffects(serverLevel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            player.displayClientMessage(Component.translatable("message.christmassurvival.gift_captured_hazard",
                    Component.translatable(hazard.getTranslationKey())).withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }

    private void openPackingMenu(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        int lockedSlot = hand == InteractionHand.MAIN_HAND
                ? player.getInventory().selected
                : Inventory.SLOT_OFFHAND;
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new GiftPackingMenu(id, inv, stack, lockedSlot, tier),
                Component.translatable("container.christmassurvival.gift_packing")
        ));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        GiftPayload payload = getPayload(stack);

        if (!payload.sealed()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.gift_tier." + tier.getId())
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.christmassurvival.gift_pack_hint")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            if (!payload.recipientName().isEmpty()) {
                tooltip.add(Component.translatable("tooltip.christmassurvival.gift_to", payload.recipientName())
                        .withStyle(ChatFormatting.GOLD));
            }
            return;
        }

        // Sealed gift tooltip: NEVER reveal contents; when wrapped, also hide tier!
        if (!payload.isWrapped()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.gift_sealed")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (!payload.recipientName().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.gift_to", payload.recipientName())
                    .withStyle(ChatFormatting.GOLD));
        }
        if (!payload.senderName().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.gift_from", payload.senderName())
                    .withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable("tooltip.christmassurvival.gift_shake_hint")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
