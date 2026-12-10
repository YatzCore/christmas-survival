package com.christmassurvival.item;

import com.christmassurvival.client.LightGroupsClient;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightGroupsSavedData;
import com.christmassurvival.lights.LightLinker;
import com.christmassurvival.lights.LightNetwork;
import com.christmassurvival.network.LightPasswordPromptPayload;
import com.christmassurvival.network.OpenLightControllerPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Sneak-use a garland or tree to link/unlink it; use in the air to open the settings. */
public class GarlandControllerItem extends Item {
    public static final String GROUP_KEY = "christmassurvival:light_group";

    public GarlandControllerItem(Properties properties) {
        super(properties);
    }

    public static Optional<UUID> groupOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return Optional.empty();
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(GROUP_KEY) ? Optional.of(tag.getUUID(GROUP_KEY)) : Optional.empty();
    }

    /** The controller's group, created (and announced to clients) on first use. */
    public static UUID ensureGroup(ItemStack stack, ServerLevel level) {
        return ensureGroup(stack, level, null);
    }

    /** As above; a newly created group is owned by {@code player}. */
    public static UUID ensureGroup(ItemStack stack, ServerLevel level, @org.jetbrains.annotations.Nullable UUID player) {
        LightGroupsSavedData data = LightGroupsSavedData.get(level.getServer());
        Optional<UUID> existing = groupOf(stack);
        UUID id = existing.orElseGet(UUID::randomUUID);
        if (existing.isEmpty()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putUUID(GROUP_KEY, id));
        }
        boolean isNew = data.get(id) == null;
        LightGroup group = data.getOrCreate(id);
        if (isNew) {
            group.owner = player;
            data.setDirty();
            LightNetwork.broadcast(level.getServer(), group);
        }
        return id;
    }

    /** The controller in either hand that belongs to {@code group}, or empty. */
    public static ItemStack heldFor(Player player, UUID group) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack s = player.getItemInHand(hand);
            if (s.getItem() instanceof GarlandControllerItem && groupOf(s).map(group::equals).orElse(false)) return s;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack heldAny(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack s = player.getItemInHand(hand);
            if (s.getItem() instanceof GarlandControllerItem) return s;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive()) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (LightLinker.targetsOf(level, context.getClickedPos()).isEmpty()) {
            if (!level.isClientSide()) report((ServerPlayer) player, LightLinker.LinkResult.NOT_A_LIGHT, context.getClickedPos(), context.getItemInHand());
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player instanceof ServerPlayer sp) {
            LightLinker.LinkResult result = LightLinker.toggle(sp, context.getItemInHand(), context.getClickedPos(), null);
            report(sp, result, context.getClickedPos(), context.getItemInHand());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            UUID id = ensureGroup(stack, sp.serverLevel(), sp.getUUID());
            LightGroup group = LightGroupsSavedData.get(sp.server).get(id);
            if (group != null) LightNetwork.send(sp, group);
            Services.PLATFORM.sendToPlayer(sp, new OpenLightControllerPayload(id));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Action-bar feedback for a link attempt; asks the client for a password when needed. */
    public static void report(ServerPlayer player, LightLinker.LinkResult result, BlockPos target, ItemStack controller) {
        reportForSpan(player, result, target, null, controller);
    }

    public static void reportForSpan(ServerPlayer player, LightLinker.LinkResult result, BlockPos target,
                                     @org.jetbrains.annotations.Nullable UUID spanId, ItemStack controller) {
        LightGroupsSavedData data = LightGroupsSavedData.get(player.server);
        String name = groupOf(controller).map(data::get).map(g -> g.name).orElse("");
        Component msg = switch (result) {
            case LINKED -> Component.translatable("message.christmassurvival.controller.linked", name).withStyle(ChatFormatting.GREEN);
            case UNLINKED -> Component.translatable("message.christmassurvival.controller.unlinked", name).withStyle(ChatFormatting.YELLOW);
            case NEEDS_PASSWORD -> Component.translatable("message.christmassurvival.controller.needs_password").withStyle(ChatFormatting.GOLD);
            case WRONG_PASSWORD -> Component.translatable("message.christmassurvival.controller.wrong_password").withStyle(ChatFormatting.RED);
            case NOT_A_LIGHT -> Component.translatable("message.christmassurvival.controller.not_a_light").withStyle(ChatFormatting.GRAY);
        };
        player.displayClientMessage(msg, true);
        float pitch = result == LightLinker.LinkResult.LINKED ? 1.4f : result == LightLinker.LinkResult.UNLINKED ? 0.9f : 0.6f;
        player.serverLevel().playSound(null, target, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, pitch);
        if (result == LightLinker.LinkResult.NEEDS_PASSWORD) {
            String owner = "";
            if (spanId != null) {
                var span = com.christmassurvival.garland.HangingGarlandSavedData.get(player.serverLevel()).get(spanId);
                if (span != null && span.lightGroup != null) {
                    LightGroup g = data.get(span.lightGroup);
                    if (g != null) owner = g.name;
                }
            } else {
                BlockPos anchor = LightLinker.resolve(player.serverLevel(), target);
                if (player.serverLevel().getBlockEntity(anchor) instanceof com.christmassurvival.block.LinkableLights be) {
                    LightGroup g = data.get(be.lightGroup());
                    if (g != null) owner = g.name;
                }
            }
            Services.PLATFORM.sendToPlayer(player, new LightPasswordPromptPayload(target, owner, spanId));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Optional<UUID> id = groupOf(stack);
        LightGroup g = id.map(LightGroupsClient::get).orElse(null);
        if (g == null) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.controller.unbound").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal(g.name).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.christmassurvival.controller.state",
                    Component.translatable(g.power ? "gui.christmassurvival.controller.on" : "gui.christmassurvival.controller.off"),
                    Component.translatable(g.mode.translationKey()),
                    g.memberCount).withStyle(ChatFormatting.GRAY));
            if (g.hasPassword()) tooltip.add(Component.translatable("tooltip.christmassurvival.controller.locked").withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.christmassurvival.controller.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
