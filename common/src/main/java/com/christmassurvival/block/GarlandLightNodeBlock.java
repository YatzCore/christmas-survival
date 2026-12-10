package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible, zero-collision, replaceable light probe placed along draped Christmas Lights spans
 * so lights illuminate the snow and ground underneath and dim/turn off via Garland Controllers.
 *
 * <p>Its model is a single invisible 1px probe (not air, and not RenderShape.INVISIBLE): shader packs only see
 * blocks that are meshed, and that is how a coloured-light pack picks up its {@link LightGlow} colour. The colour is
 * cycled on the client (see ClientGarlandState), the same way as Wall Christmas Lights.
 */
public class GarlandLightNodeBlock extends Block {
    public static final MapCodec<GarlandLightNodeBlock> CODEC = simpleCodec(GarlandLightNodeBlock::new);

    public GarlandLightNodeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LightPower.PROPERTY, LightPower.FULL)
                .setValue(WallLightsBlock.GLOW, LightGlow.GOLD));
    }

    /** Air, or a light node (not air, so shader packs see it, but open space to snow, wind, heat and sound). */
    public static boolean isOpen(BlockState state) {
        return state.isAir() || state.getBlock() instanceof GarlandLightNodeBlock;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LightPower.PROPERTY, WallLightsBlock.GLOW);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL; // invisible light probe only, so shader packs see the node as a coloured light
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return true;
    }
}
