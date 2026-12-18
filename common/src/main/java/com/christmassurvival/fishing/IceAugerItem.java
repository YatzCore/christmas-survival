package com.christmassurvival.fishing;

import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Iron Ice Auger (Ledobur): hold Right-Click (~1.5s) on thick lake or vanilla ice to drill a flush,
 * walkable circular Ice Hole (Lunka). Drilling on fragile Thin Ice risks cracking or shattering it!
 */
public class IceAugerItem extends Item {
    public static final int DRILL_TICKS = 30; // 1.5 seconds

    public IceAugerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.IRON_INGOT) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRILL_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    private static boolean isDrillableIce(BlockState state) {
        return state.is(Blocks.ICE)
                || state.getBlock() instanceof LakeIceBlock
                || state.getBlock() instanceof ThinIceBlock;
    }

    private static boolean hasWaterBelow(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Blocks.WATER) || below.getFluidState().is(Fluids.WATER);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (!isDrillableIce(state)) {
            return InteractionResult.PASS;
        }
        if (!hasWaterBelow(level, pos)) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.auger_no_water").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResult.CONSUME;
        }
        player.startUsingItem(ctx.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!(entity instanceof Player player)) return;
        int elapsed = DRILL_TICKS - remainingUseDuration;
        if (elapsed % 5 != 0) return;

        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.stopUsingItem();
            return;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!isDrillableIce(state)) {
            player.stopUsingItem();
            return;
        }

        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            float pitch = 0.85f + (elapsed / (float) DRILL_TICKS) * 0.45f;
            sl.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.7f, pitch);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5,
                    6, 0.22, 0.06, 0.22, 0.04);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
            return stack;
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, sp, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) return stack;

        BlockPos pos = hit.getBlockPos();
        BlockState state = sl.getBlockState(pos);
        if (!isDrillableIce(state) || !hasWaterBelow(sl, pos)) return stack;

        // Drilling fragile Thin Ice is risky: 65% shatter, 35% crack!
        if (state.getBlock() instanceof ThinIceBlock) {
            if (sl.random.nextFloat() < 0.65f) {
                ThinIceBlock.shatter(sl, pos, true);
                sp.displayClientMessage(Component.translatable("message.christmassurvival.auger_thin_ice_break").withStyle(ChatFormatting.RED), true);
            } else {
                ThinIceBlock.advanceCrack(sl, pos, state, true);
                sp.displayClientMessage(Component.translatable("message.christmassurvival.auger_thin_ice_crack").withStyle(ChatFormatting.GOLD), true);
            }
            if (!sp.getAbilities().instabuild) {
                stack.hurtAndBreak(2, sp, EquipmentSlot.MAINHAND);
            }
            return stack;
        }

        sl.setBlock(pos, ModBlocks.ICE_HOLE.get().defaultBlockState(), Block.UPDATE_ALL);
        com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.ICE_HOLE_DRILLED);
        int depth = IceHoleBlock.measureWaterDepth(sl, pos);
        sp.displayClientMessage(Component.translatable("message.christmassurvival.hole_drilled", depth,
                Component.translatable(IceHoleBlock.depthTierKey(depth)))
                .withStyle(depth >= 4 ? ChatFormatting.AQUA : ChatFormatting.WHITE), true);
        sl.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8f, 1.15f);
        sl.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.BLOCKS, 0.65f, 1.1f);
        sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                14, 0.24, 0.08, 0.24, 0.06);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5,
                14, 0.28, 0.1, 0.28, 0.06);
        if (!sp.getAbilities().instabuild) {
            stack.hurtAndBreak(1, sp, EquipmentSlot.MAINHAND);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_auger").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
