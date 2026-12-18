package com.christmassurvival.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.List;

/**
 * Stormproof Frostlight Ice Lantern: radiates bright frost-cyan light (level 14), never melts,
 * and cannot be snuffed by blizzards or Blizz-Wisps.
 */
public class IceLanternBlock extends LanternBlock {
    private static final DustParticleOptions FROST_SPARK = new DustParticleOptions(new Vector3f(0.45f, 0.88f, 1.0f), 0.65f);

    public IceLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            double y = pos.getY() + (state.getValue(HANGING) ? 0.35 : 0.25);
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.SNOWFLAKE : FROST_SPARK, x, y, z, 0.0, 0.01, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_lantern").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
