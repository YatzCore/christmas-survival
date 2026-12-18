package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Shell block entity of a transformed 3x3x3 Freezer multiblock: links any outer wall block back to
 * the central {@link IceCellarBoxBlockEntity} core and remembers the original ice block for lossless restoration.
 */
public class IceCellarPartBlockEntity extends BlockEntity {
    private static final String TAG_CORE = "Core";
    private static final String TAG_ORIG = "OriginalIce";

    private @Nullable BlockPos corePos;
    private String originalBlockId = "minecraft:packed_ice";

    public IceCellarPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICE_CELLAR_PART.get(), pos, state);
    }

    public @Nullable BlockPos corePos() {
        return corePos;
    }

    public String originalBlockId() {
        return originalBlockId;
    }

    public void configure(BlockPos corePos, Block originalIceBlock) {
        this.corePos = corePos.immutable();
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(originalIceBlock);
        this.originalBlockId = key != null ? key.toString() : "minecraft:packed_ice";
        setChanged();
    }

    public BlockState originalBlockState() {
        ResourceLocation id = ResourceLocation.tryParse(originalBlockId);
        Block b = id != null ? BuiltInRegistries.BLOCK.get(id) : Blocks.PACKED_ICE;
        return (b == Blocks.AIR ? Blocks.PACKED_ICE : b).defaultBlockState();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (corePos != null) {
            tag.putInt(TAG_CORE + "X", corePos.getX());
            tag.putInt(TAG_CORE + "Y", corePos.getY());
            tag.putInt(TAG_CORE + "Z", corePos.getZ());
        }
        tag.putString(TAG_ORIG, originalBlockId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_CORE + "X")) {
            corePos = new BlockPos(tag.getInt(TAG_CORE + "X"), tag.getInt(TAG_CORE + "Y"), tag.getInt(TAG_CORE + "Z"));
        } else {
            corePos = null;
        }
        if (tag.contains(TAG_ORIG)) {
            originalBlockId = tag.getString(TAG_ORIG);
        }
    }
}
