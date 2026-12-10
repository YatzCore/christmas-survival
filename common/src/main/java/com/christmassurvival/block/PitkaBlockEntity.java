package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores which of the 6 Pitka slices hides the lucky coin. */
public class PitkaBlockEntity extends BlockEntity {
    private int coinSlice = -1;

    public PitkaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PITKA.get(), pos, state);
    }

    public void rollCoinSlice(RandomSource random) {
        if (coinSlice < 0 || coinSlice > 5) {
            coinSlice = random.nextInt(6);
            setChanged();
        }
    }

    public boolean isCoinSlice(int slice) {
        if (coinSlice < 0 && level != null) {
            rollCoinSlice(level.random);
        }
        return coinSlice == slice;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("coinSlice", coinSlice);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        coinSlice = tag.contains("coinSlice") ? tag.getInt("coinSlice") : -1;
    }
}
