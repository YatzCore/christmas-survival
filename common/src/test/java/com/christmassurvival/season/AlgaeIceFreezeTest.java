package com.christmassurvival.season;

import com.christmassurvival.karma.NaughtyListSavedData;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlgaeIceFreezeTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void submergedAlgaeAreFreezableAndPlayerWaterloggedBlocksAreNot() {
        assertTrue(WorldSnowEngine.isSubmergedAlgae(Blocks.KELP.defaultBlockState()));
        assertTrue(WorldSnowEngine.isSubmergedAlgae(Blocks.KELP_PLANT.defaultBlockState()));
        assertTrue(WorldSnowEngine.isSubmergedAlgae(Blocks.SEAGRASS.defaultBlockState()));
        assertTrue(WorldSnowEngine.isSubmergedAlgae(Blocks.TALL_SEAGRASS.defaultBlockState()));

        assertTrue(WorldSnowEngine.isFreezableWater(Blocks.WATER.defaultBlockState()));
        assertTrue(WorldSnowEngine.isFreezableWater(Blocks.KELP.defaultBlockState()));
        assertTrue(WorldSnowEngine.isFreezableWater(Blocks.KELP_PLANT.defaultBlockState()));
        assertTrue(WorldSnowEngine.isFreezableWater(Blocks.SEAGRASS.defaultBlockState()));
        assertTrue(WorldSnowEngine.isFreezableWater(Blocks.TALL_SEAGRASS.defaultBlockState()
                .setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER)));

        // Flowing water, lily pads, sea pickles, coral, bubble columns, and waterlogged player blocks must stay untouched
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1)));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.LILY_PAD.defaultBlockState()));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.SEA_PICKLE.defaultBlockState()));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.BUBBLE_COLUMN.defaultBlockState()));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.TUBE_CORAL.defaultBlockState()));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.OAK_SLAB.defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.BOTTOM)
                .setValue(SlabBlock.WATERLOGGED, true)));
        assertFalse(WorldSnowEngine.isFreezableWater(Blocks.SAND.defaultBlockState()));
    }

    @Test
    void trimmingAlgaeBelowCapsKelpAndConvertsTallSeagrassBaseToShortSeagrass() {
        BlockState kelpHead = Blocks.KELP.defaultBlockState();
        BlockState kelpStem = Blocks.KELP_PLANT.defaultBlockState();
        BlockState trimmedKelp = WorldSnowEngine.trimmedAlgaeStateBelow(kelpHead, kelpStem);
        assertNotNull(trimmedKelp);
        assertTrue(trimmedKelp.is(Blocks.KELP));
        assertEquals(KelpBlock.MAX_AGE, trimmedKelp.getValue(KelpBlock.AGE));

        BlockState upperTall = Blocks.TALL_SEAGRASS.defaultBlockState()
                .setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER);
        BlockState lowerTall = Blocks.TALL_SEAGRASS.defaultBlockState()
                .setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState trimmedSeagrass = WorldSnowEngine.trimmedAlgaeStateBelow(upperTall, lowerTall);
        assertNotNull(trimmedSeagrass);
        assertTrue(trimmedSeagrass.is(Blocks.SEAGRASS));

        // 1-block seagrass over sand or open water over plants needs no trim
        assertNull(WorldSnowEngine.trimmedAlgaeStateBelow(Blocks.SEAGRASS.defaultBlockState(), Blocks.SAND.defaultBlockState()));
        assertNull(WorldSnowEngine.trimmedAlgaeStateBelow(Blocks.WATER.defaultBlockState(), lowerTall));
    }

    @Test
    void forestGroundRecognizesSubmergedAlgaeForUnderTreeIce() {
        assertTrue(WorldSnowEngine.isNaturalForestGround(Blocks.KELP.defaultBlockState()));
        assertTrue(WorldSnowEngine.isNaturalForestGround(Blocks.SEAGRASS.defaultBlockState()));
        assertFalse(WorldSnowEngine.isNaturalForestGround(Blocks.OAK_PLANKS.defaultBlockState()));
    }

    @Test
    void preV2SavesWakeSettledIceChunksOnceAndV2SavesPreserveEpochs() {
        long chunkKey = 42L;
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putLongArray("iceChunkKeys", new long[]{chunkKey});
        legacyTag.putByteArray("iceChunkEpochs", new byte[]{12});

        NaughtyListSavedData migrated = NaughtyListSavedData.load(legacyTag, RegistryAccess.EMPTY);
        assertEquals(SnowRules.ICE_EPOCH_WAKE, migrated.getChunkIceEpoch(chunkKey));
        assertTrue(migrated.isDirty());

        CompoundTag savedV2 = migrated.save(new CompoundTag(), RegistryAccess.EMPTY);
        assertEquals(NaughtyListSavedData.CURRENT_ICE_FORMAT_VERSION, savedV2.getInt("iceFormatVersion"));

        migrated.setChunkIceEpoch(chunkKey, 17);
        CompoundTag v2Tag = migrated.save(new CompoundTag(), RegistryAccess.EMPTY);
        NaughtyListSavedData reloaded = NaughtyListSavedData.load(v2Tag, RegistryAccess.EMPTY);
        assertEquals(17, reloaded.getChunkIceEpoch(chunkKey));
        assertFalse(reloaded.isDirty());
    }
}
