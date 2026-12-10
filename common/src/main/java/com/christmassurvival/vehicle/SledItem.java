package com.christmassurvival.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/** Places a sled (or another vehicle of {@code type}) on the clicked block's top, facing where the player looks. Keeps the dye and bells. */
public class SledItem extends Item {
    private final Supplier<? extends EntityType<? extends SledEntity>> type;

    public SledItem(Properties properties, Supplier<? extends EntityType<? extends SledEntity>> type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Vec3 at = ctx.getClickedFace() == Direction.UP
                ? ctx.getClickLocation()
                : Vec3.atBottomCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace()));
        Player player = ctx.getPlayer();
        float yaw = player != null ? player.getYRot() : 0;
        ItemStack stack = ctx.getItemInHand();
        SledEntity sled = SledEntity.place(type.get(), level, at, yaw, stack);
        if (!level.noCollision(sled, sled.getBoundingBox())) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.addFreshEntity(sled);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".tooltip.0").withStyle(ChatFormatting.GRAY));
        if (Boolean.TRUE.equals(stack.get(com.christmassurvival.wearable.ModDataComponents.SLED_BELLS.get()))) {
            lines.add(Component.translatable("tooltip.christmassurvival.sled.bells").withStyle(ChatFormatting.GOLD));
        }
    }
}
