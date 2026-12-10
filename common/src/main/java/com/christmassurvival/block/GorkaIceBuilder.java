package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Pouring a Water Bucket onto a Snow Block hill freezes it into slick Gorka Ice!
 */
public final class GorkaIceBuilder {
    private GorkaIceBuilder() {}

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (ModBlocks.GORKA_ICE == null || hit == null) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.WATER_BUCKET)) return InteractionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).is(Blocks.SNOW_BLOCK)) return InteractionResult.PASS;
        if (!ChristmasSeason.isSnowAndIceActive() && !player.isShiftKeyDown()) return InteractionResult.PASS;

        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (level instanceof ServerLevel sl) {
            BlockStateTarget.freezeSnowHill(sl, pos);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            }
            sl.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7f, 1.15f);
            sl.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.7f, 1.35f);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                    14, 0.5, 0.25, 0.5, 0.04);
        }
        return InteractionResult.CONSUME;
    }

    private static final class BlockStateTarget {
        static void freezeSnowHill(ServerLevel sl, BlockPos center) {
            var ice = ModBlocks.GORKA_ICE.get().defaultBlockState();
            sl.setBlock(center, ice, Block.UPDATE_ALL);
            int extra = 0;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                if (extra >= 4) break;
                BlockPos adj = center.relative(dir);
                if (sl.getBlockState(adj).is(Blocks.SNOW_BLOCK) && !sl.getBlockState(adj.above()).isSolid()) {
                    sl.setBlock(adj, ice, Block.UPDATE_ALL);
                    extra++;
                }
            }
        }
    }
}
