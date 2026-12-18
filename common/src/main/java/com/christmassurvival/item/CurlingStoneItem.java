package com.christmassurvival.item;

import com.christmassurvival.entity.CurlingStoneEntity;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Held Curling Stone (Red or Blue): hold Right-Click to charge delivery power, release to slide on ice!
 */
public class CurlingStoneItem extends Item {
    private final int team;

    public CurlingStoneItem(int team, Properties properties) {
        super(properties);
        this.team = team;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide() && entity instanceof ServerPlayer sp && remainingUseDuration % 2 == 0) {
            int held = getUseDuration(stack, entity) - remainingUseDuration;
            int pct = Math.min(100, Math.max(20, held * 5));
            sp.displayClientMessage(Component.translatable("message.christmassurvival.curling_charge", pct)
                    .withStyle(ChatFormatting.AQUA), true);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        if (!(entity instanceof Player player) || level.isClientSide() || ModEntities.CURLING_STONE == null) return;
        int held = Math.max(1, getUseDuration(stack, entity) - timeCharged);
        double power01 = Math.min(1.0, Math.max(0.22, held / 20.0));
        double speed = 0.25 + power01 * 0.72;

        CurlingStoneEntity stone = ModEntities.CURLING_STONE.get().create(level);
        if (stone != null) {
            stone.setTeam(team);
            Vec3 look = player.getLookAngle();
            Vec3 dir = new Vec3(look.x, 0.0, look.z);
            if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
            dir = dir.normalize();

            Vec3 spawn = player.position().add(dir.scale(0.85)).add(0, 0.05, 0);
            stone.moveTo(spawn.x, spawn.y, spawn.z, player.getYRot(), 0f);
            stone.launch(dir.x * speed, dir.z * speed, player.isShiftKeyDown() ? -1 : 1);
            level.addFreshEntity(stone);
            level.playSound(null, player.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 0.7f, 0.9f);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.curling_stone").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
