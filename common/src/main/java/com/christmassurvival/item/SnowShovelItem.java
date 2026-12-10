package com.christmassurvival.item;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Wide-scoop winter Snow Shovel (Wood -> Netherite) built for clearing deep Blizzard snowdrifts.
 * Sweeps a tier-scaled AOE box removing ONLY snow layers and powder snow — never damaging
 * grass, dirt paths, flowers, fences, or player-built full Snow Blocks underneath.
 */
public class SnowShovelItem extends ShovelItem {
    private static final ThreadLocal<Boolean> CLEARING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public record Swath(int width, int depth, int height, float snowSpeedMultiplier, boolean bonusSnowballs) {
        public int volume() {
            return width * depth * height;
        }
    }

    public static final Swath SWATH_WOOD = new Swath(1, 2, 2, 1.5f, false);
    public static final Swath SWATH_STONE = new Swath(3, 1, 2, 1.8f, false);
    public static final Swath SWATH_IRON = new Swath(3, 2, 2, 2.2f, false);
    public static final Swath SWATH_GOLD = new Swath(3, 2, 2, 3.0f, true);
    public static final Swath SWATH_DIAMOND = new Swath(3, 3, 2, 2.8f, false);
    public static final Swath SWATH_NETHERITE = new Swath(5, 3, 3, 3.4f, false);

    private final int aoeWidth;
    private final int aoeDepth;
    private final int aoeHeight;
    private final float snowSpeedMultiplier;
    private final boolean bonusSnowballs;

    public SnowShovelItem(Tier tier, Swath swath, Properties properties) {
        this(tier, swath.width(), swath.depth(), swath.height(), swath.snowSpeedMultiplier(), swath.bonusSnowballs(), properties);
    }

    public SnowShovelItem(Tier tier, int aoeWidth, int aoeDepth, int aoeHeight,
                          float snowSpeedMultiplier, boolean bonusSnowballs, Properties properties) {
        super(tier, properties.attributes(ShovelItem.createAttributes(tier, 1.0f, -2.9f)));
        this.aoeWidth = Math.max(1, aoeWidth);
        this.aoeDepth = Math.max(1, aoeDepth);
        this.aoeHeight = Math.max(1, aoeHeight);
        this.snowSpeedMultiplier = snowSpeedMultiplier;
        this.bonusSnowballs = bonusSnowballs;
    }

    public int getAoeWidth() {
        return aoeWidth;
    }

    public int getAoeDepth() {
        return aoeDepth;
    }

    public int getAoeHeight() {
        return aoeHeight;
    }

    public static boolean isClearableSnow(BlockState state) {
        return state.is(Blocks.SNOW)
                || state.is(Blocks.POWDER_SNOW)
                || (ModBlocks.SNOWLOGGED_BLOCK != null && state.is(ModBlocks.SNOWLOGGED_BLOCK.get()));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float base = super.getDestroySpeed(stack, state);
        if (isClearableSnow(state)) {
            return Math.max(base, 4.0f) * snowSpeedMultiplier;
        }
        return base;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        if (level.isClientSide() || Boolean.TRUE.equals(CLEARING.get())) {
            return result;
        }
        if (!isClearableSnow(state) || !(miner instanceof Player player)) {
            return result;
        }
        // Shift-mining lets players clear a single precise snow block if desired
        if (player.isShiftKeyDown()) {
            return result;
        }

        CLEARING.set(Boolean.TRUE);
        try {
            int cleared = clearSnowSwath(stack, (ServerLevel) level, pos, player);
            if (cleared > 0) {
                if (!player.getAbilities().instabuild) {
                    int extraDamage = Math.max(0, cleared / 4);
                    if (extraDamage > 0) {
                        stack.hurtAndBreak(extraDamage, player, EquipmentSlot.MAINHAND);
                    }
                }
                level.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.9f, 1.15f);
            }
        } finally {
            CLEARING.set(Boolean.FALSE);
        }
        return result;
    }

    private int clearSnowSwath(ItemStack stack, ServerLevel level, BlockPos origin, Player player) {
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();
        int halfW = aoeWidth / 2;
        int cleared = 0;

        for (int dy = -1; dy < aoeHeight; dy++) {
            for (int d = 0; d < aoeDepth; d++) {
                for (int w = -halfW; w <= halfW; w++) {
                    BlockPos target = origin
                            .relative(right, w)
                            .relative(forward, d)
                            .above(dy);
                    if (target.equals(origin)) continue;

                    BlockState targetState = level.getBlockState(target);
                    if (!isClearableSnow(targetState)) continue;

                    if (targetState.getBlock() instanceof SnowloggedBlock) {
                        int layers = targetState.getValue(SnowloggedBlock.LAYERS);
                        if (!player.getAbilities().instabuild) {
                            int snowballs = Math.max(1, (layers + 1) / 2) + (bonusSnowballs && level.random.nextFloat() < 0.45f ? 1 : 0);
                            Block.popResource(level, target, new ItemStack(Items.SNOWBALL, snowballs));
                        }
                        SnowloggedBlock.restoreContained(level, target);
                    } else {
                        if (!player.getAbilities().instabuild) {
                            Block.dropResources(targetState, level, target, null, player, stack);
                            if (bonusSnowballs && level.random.nextFloat() < 0.45f) {
                                Block.popResource(level, target, new ItemStack(Items.SNOWBALL, 1));
                            }
                        }
                        level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    level.sendParticles(ParticleTypes.SNOWFLAKE,
                            target.getX() + 0.5, target.getY() + 0.35, target.getZ() + 0.5,
                            3, 0.25, 0.15, 0.25, 0.03);
                    cleared++;
                }
            }
        }
        return cleared;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable(
                "tooltip.christmassurvival.snow_shovel.aoe",
                aoeWidth, aoeDepth, aoeHeight
        ).withStyle(ChatFormatting.AQUA));
        if (bonusSnowballs) {
            tooltipComponents.add(Component.translatable("tooltip.christmassurvival.snow_shovel.gold").withStyle(ChatFormatting.GOLD));
        }
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.snow_shovel.safe").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
