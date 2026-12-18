package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.thermal.IceCellarRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Exterior transformed wall block of a 3x3x3 Frost Vault Freezer multiblock. Redirects all interactions
 * to the central {@link IceCellarBoxBlockEntity} and restores the remaining 25 shell blocks back to
 * original Ice if any block of the Freezer is broken.
 */
public class IceCellarPartBlock extends BaseEntityBlock {
    public static final MapCodec<IceCellarPartBlock> CODEC = simpleCodec(IceCellarPartBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<IceCellarRules.VaultRole> ROLE =
            EnumProperty.create("role", IceCellarRules.VaultRole.class);

    public IceCellarPartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROLE, IceCellarRules.VaultRole.FRAME_ICE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROLE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IceCellarPartBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof IceCellarPartBlockEntity part) {
            return new ItemStack(part.originalBlockState().getBlock());
        }
        return super.getCloneItemStack(level, pos, state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof IceCellarPartBlockEntity part) {
            return List.of(new ItemStack(part.originalBlockState().getBlock()));
        }
        return List.of();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof IceCellarPartBlockEntity part && part.corePos() != null) {
            BlockPos core = part.corePos();
            BlockState coreState = level.getBlockState(core);
            if (coreState.getBlock() instanceof IceCellarBoxBlock box) {
                return box.useItemOn(stack, coreState, level, core, player, hand, hit);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof IceCellarPartBlockEntity part && part.corePos() != null) {
            BlockPos core = part.corePos();
            BlockState coreState = level.getBlockState(core);
            if (coreState.getBlock() instanceof IceCellarBoxBlock box) {
                return box.useWithoutItem(coreState, level, core, player, hit);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof IceCellarPartBlockEntity part && part.corePos() != null) {
            if (level.getBlockEntity(part.corePos()) instanceof IceCellarBoxBlockEntity coreBe) {
                coreBe.unformFromPartBreak(pos);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
