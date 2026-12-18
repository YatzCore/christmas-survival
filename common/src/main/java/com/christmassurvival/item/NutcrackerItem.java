package com.christmassurvival.item;

import com.christmassurvival.entity.wildlife.NutcrackerEntity;
import com.christmassurvival.entity.wildlife.NutcrackerRules;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Deployable Wind-Up Nutcracker Guardian item. Preserves uniform colour, wind charge, and health when packed up.
 */
public class NutcrackerItem extends Item {
    public NutcrackerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (!level.getBlockState(pos).isAir()) {
            pos = ctx.getClickedPos().above();
        }
        if (level instanceof ServerLevel sl && ModEntities.NUTCRACKER != null) {
            NutcrackerEntity nutcracker = ModEntities.NUTCRACKER.get().create(sl);
            if (nutcracker == null) return InteractionResult.PASS;
            float yaw = player != null ? player.getYRot() + 180.0f : 0.0f;
            nutcracker.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0f);
            if (player != null) {
                nutcracker.setOwnerUUID(player.getUUID());
            }

            BlockPos nearbyTree = NutcrackerEntity.findNearestTree(sl, pos, 12);
            if (nearbyTree != null) {
                nutcracker.setPatrolMode(NutcrackerRules.Mode.TREE_PATROL);
                nutcracker.setHomePos(nearbyTree);
            } else {
                nutcracker.setPatrolMode(NutcrackerRules.Mode.GUARD_POST);
                nutcracker.setHomePos(pos);
            }

            CustomData custom = ctx.getItemInHand().get(DataComponents.CUSTOM_DATA);
            if (custom != null) {
                CompoundTag tag = custom.copyTag();
                if (tag.contains("UniformColor")) nutcracker.setUniformColor(tag.getInt("UniformColor"));
                if (tag.contains("WindTicks")) nutcracker.setWindTicks(tag.getInt("WindTicks"));
                if (tag.contains("Health")) nutcracker.setHealth(Math.max(1.0f, tag.getFloat("Health")));
            }

            sl.addFreshEntity(nutcracker);
            sl.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.9f, 1.0f);
            if (player == null || !player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.nutcracker").withStyle(ChatFormatting.AQUA));
    }
}
