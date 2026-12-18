package com.christmassurvival.block;

import com.christmassurvival.sculpt.SculpturePaint;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * In-world 16x16x16 carved block (`carved_ice` / `carved_snow`) edited pixel-by-pixel in Complex Mode.
 */
public class CarvedVoxelBlock extends BaseEntityBlock {
    public static final MapCodec<CarvedVoxelBlock> CODEC = simpleCodec(p -> new CarvedVoxelBlock(false, p));
    private final boolean snow;

    public CarvedVoxelBlock(boolean snow, Properties properties) {
        super(properties);
        this.snow = snow;
    }

    public boolean isSnow() {
        return snow;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CarvedVoxelBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be) {
            return be.shape();
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null && level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be) {
            CompoundTag tag = custom.copyTag();
            if (tag.contains(CarvedVoxelBlockEntity.TAG_VOXELS)) {
                var grid = CarvedVoxelBlockEntity.readGrid(tag);
                be.setCarving(grid, SculpturePaint.read(tag, grid));
            }
        }
    }

    private ItemStack itemFromBe(BlockEntity be) {
        ItemStack stack = new ItemStack(this);
        if (be instanceof CarvedVoxelBlockEntity cv && (!cv.grid().isFull() || cv.paint() != SculpturePaint.EMPTY)) {
            CompoundTag tag = new CompoundTag();
            cv.saveCarving(tag);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return stack;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null ? itemFromBe(be) : new ItemStack(this);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return List.of(itemFromBe(be));
    }
}
