package com.christmassurvival.entity.wildlife;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right-clicking the top block of a 2-high Snow Block stack with a Carrot, Coal, Stick, Bucket,
 * Scarf, Ushanka, or Santa Hat awakens a Customizable Friendly Snowman (Снеговик).
 */
public final class FriendlySnowmanBuilder {
    private FriendlySnowmanBuilder() {}

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player == null || player.isSpectator() || ModEntities.FRIENDLY_SNOWMAN == null) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!FriendlySnowmanRules.isBuildCatalyst(stack)) return InteractionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).is(Blocks.SNOW_BLOCK)) return InteractionResult.PASS;

        BlockPos base;
        BlockPos top;
        if (level.getBlockState(pos.below()).is(Blocks.SNOW_BLOCK)) {
            base = pos.below();
            top = pos;
        } else if (level.getBlockState(pos.above()).is(Blocks.SNOW_BLOCK)) {
            base = pos;
            top = pos.above();
        } else {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel sl) {
            FriendlySnowmanEntity snowman = ModEntities.FRIENDLY_SNOWMAN.get().create(sl);
            if (snowman == null) return InteractionResult.PASS;

            sl.setBlock(top, Blocks.AIR.defaultBlockState(), 3);
            sl.setBlock(base, Blocks.AIR.defaultBlockState(), 3);
            float yaw = player.getYRot() + 180.0f;
            snowman.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, yaw, 0f);
            snowman.setYHeadRot(yaw);
            snowman.applyCustomItem(player, stack);
            sl.addFreshEntity(snowman);

            sl.playSound(null, base, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 0.9f, 1.15f);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5,
                    16, 0.4, 0.6, 0.4, 0.04);
            if (player instanceof ServerPlayer sp) {
                KarmaManager.recordDeed(sp, DeedType.BUILD_SNOWMAN);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
