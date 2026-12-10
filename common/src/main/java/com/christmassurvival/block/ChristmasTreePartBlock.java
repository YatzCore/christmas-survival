package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChristmasTreePartBlock extends Block {
    public static final IntegerProperty OFFSET = IntegerProperty.create("offset", 1, 6);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    private static final VoxelShape PART_SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public ChristmasTreePartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(OFFSET, 1)
                .setValue(LIT, false)
                .setValue(LightPower.PROPERTY, LightPower.FULL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OFFSET, LIT, WallLightsBlock.GLOW, LightPower.PROPERTY);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL; // invisible light probe only (see christmas_tree model), so shader packs see the lit tree as a light
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return PART_SHAPE;
    }

    private BlockPos getMasterPos(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(OFFSET));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockPos masterPos = getMasterPos(pos, state);
        if (level.getBlockState(masterPos).is(ModBlocks.CHRISTMAS_TREE.get())) {
            return ChristmasTreeBlock.handleItemInteraction(stack, level, masterPos, player, hand);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos masterPos = getMasterPos(pos, state);
        if (level.getBlockState(masterPos).is(ModBlocks.CHRISTMAS_TREE.get())) {
            return ChristmasTreeBlock.handleEmptyHandInteraction(level, masterPos, player);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            ChristmasTreeBlock.destroyMasterFromPart(serverLevel, getMasterPos(pos, state), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
