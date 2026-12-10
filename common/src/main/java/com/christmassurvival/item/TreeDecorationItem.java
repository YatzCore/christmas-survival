package com.christmassurvival.item;

import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.garland.GarlandManager;
import com.christmassurvival.garland.GarlandRules;
import com.christmassurvival.garland.StrandKind;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class TreeDecorationItem extends Item {
    private final TreeDecorationSlot slot;
    @Nullable
    private final StarTier starTier;
    @Nullable
    private final Supplier<? extends Block> wallBlock;

    public TreeDecorationItem(Properties properties, TreeDecorationSlot slot, @Nullable StarTier starTier) {
        this(properties, slot, starTier, null);
    }

    public TreeDecorationItem(Properties properties, TreeDecorationSlot slot, @Nullable StarTier starTier,
                              @Nullable Supplier<? extends Block> wallBlock) {
        super(properties);
        this.slot = slot;
        this.starTier = starTier;
        this.wallBlock = wallBlock;
    }

    public TreeDecorationSlot getSlot() {
        return slot;
    }

    @Nullable
    public StarTier getStarTier() {
        return starTier;
    }

    public boolean canPlaceOnWall() {
        return wallBlock != null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (wallBlock == null) {
            return super.useOn(context);
        }
        net.minecraft.world.entity.player.Player player = context.getPlayer();
        StrandKind strandKind = StrandKind.fromItem(context.getItemInHand());
        if (strandKind != null && player != null
                && (player.isSecondaryUseActive() || GarlandManager.hasPendingAnchor(player))) {
            return GarlandManager.tryAnchorOrDrape(player, context.getHand(), strandKind,
                    context.getClickedPos(), context.getClickedFace());
        }

        Direction face = context.getClickedFace();
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockPos targetPos = clickedPos.relative(face);
        Block block = wallBlock.get();
        BlockState existing = level.getBlockState(targetPos);
        BlockPlaceContext placeCtx = new BlockPlaceContext(context);
        BlockState state;

        if (block instanceof WallDecorBlock decor && face == Direction.DOWN) {
            if (!GarlandRules.canHangFromAbove(level, clickedPos) || !existing.canBeReplaced(placeCtx)) {
                return InteractionResult.PASS;
            }
            Direction facing = player != null ? player.getDirection().getOpposite() : Direction.NORTH;
            state = decor.defaultBlockState().setValue(WallDecorBlock.FACING, facing).setValue(WallDecorBlock.HANGING, true);
        } else {
            if (!face.getAxis().isHorizontal()) {
                return InteractionResult.PASS;
            }
            if (!level.getBlockState(clickedPos).isFaceSturdy(level, clickedPos, face)) {
                return InteractionResult.PASS;
            }
            if (block instanceof WallStrandBlock strand) {
                Direction wallDir = face.getOpposite();
                if (existing.is(strand)) {
                    state = strand.withFaceAdded(existing, wallDir, level, targetPos);
                    if (state == null) {
                        return InteractionResult.PASS;
                    }
                } else if (existing.canBeReplaced(placeCtx)) {
                    state = strand.withFaceAdded(strand.defaultBlockState(), wallDir, level, targetPos);
                    if (state == null) {
                        return InteractionResult.PASS;
                    }
                } else {
                    return InteractionResult.PASS;
                }
            } else if (block instanceof WallDecorBlock decor) {
                if (!existing.canBeReplaced(placeCtx)) {
                    return InteractionResult.PASS;
                }
                state = decor.defaultBlockState().setValue(WallDecorBlock.FACING, face).setValue(WallDecorBlock.HANGING, false);
            } else {
                return InteractionResult.PASS;
            }
        }

        if (!state.canSurvive(level, targetPos)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            level.setBlock(targetPos, state, Block.UPDATE_ALL);
            if (block instanceof WallStrandBlock strand) {
                strand.notifyOuterCorners(level, targetPos);
            }
            SoundType sound = state.getSoundType();
            level.playSound(null, targetPos, sound.getPlaceSound(), SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0f) / 2.0f, sound.getPitch() * 0.8f);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable(slot.getBonusKey()).withStyle(ChatFormatting.GREEN));
        if (starTier != null) {
            tooltipComponents.add(Component.translatable("tooltip.christmassurvival.star_fit." + starTier.getId()).withStyle(ChatFormatting.GOLD));
        }
        String hintKey = wallBlock != null
                ? "tooltip.christmassurvival.decoration_wall_hint"
                : "tooltip.christmassurvival.decoration_hint";
        tooltipComponents.add(Component.translatable(hintKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
