package com.christmassurvival.item;

import com.christmassurvival.entity.HockeyPuckEntity;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Places a Hockey Puck onto ice or rink surfaces. */
public class HockeyPuckItem extends Item {
    public HockeyPuckItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide() && ModEntities.HOCKEY_PUCK != null) {
            HockeyPuckEntity puck = ModEntities.HOCKEY_PUCK.get().create(level);
            if (puck != null) {
                Vec3 loc = context.getClickLocation();
                puck.moveTo(loc.x, loc.y + 0.05, loc.z, 0f, 0f);
                level.addFreshEntity(puck);
                level.playSound(null, context.getClickedPos(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.5f, 1.3f);
                if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                    context.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.hockey_puck").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
