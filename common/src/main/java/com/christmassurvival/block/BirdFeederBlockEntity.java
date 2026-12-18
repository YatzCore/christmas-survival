package com.christmassurvival.block;

import com.christmassurvival.entity.wildlife.BullfinchEntity;
import com.christmassurvival.entity.wildlife.WildlifeRules;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Periodically coaxes up to two wild Bullfinches near a stocked winter bird feeder and
 * tracks feed consumption as birds nibble.
 */
public class BirdFeederBlockEntity extends BlockEntity {
    private int lureTimer = 160;

    public BirdFeederBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BIRD_FEEDER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BirdFeederBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        int feed = state.getValue(BirdFeederBlock.FEED_LEVEL);
        if (feed <= 0) return;

        if (--be.lureTimer > 0) return;
        be.lureTimer = 240 + sl.random.nextInt(160);

        boolean winterOrCold = ChristmasSeason.isSnowAndIceActive() || sl.getBiome(pos).value().coldEnoughToSnow(pos);
        AABB box = new AABB(pos).inflate(WildlifeRules.FEEDER_ATTRACT_RADIUS);
        List<BullfinchEntity> nearby = sl.getEntitiesOfClass(BullfinchEntity.class, box);
        if (!WildlifeRules.canFeederCoaxBird(feed, nearby.size(), winterOrCold, ChristmasSeason.getServerPhase())) {
            return;
        }
        if (sl.random.nextFloat() >= 0.35f || !sl.canSeeSky(pos.above())) return;
        if (ModEntities.BULLFINCH == null) return;

        for (int attempt = 0; attempt < 5; attempt++) {
            int dx = sl.random.nextInt(13) - 6;
            int dy = sl.random.nextInt(5) + 1;
            int dz = sl.random.nextInt(13) - 6;
            if (Math.abs(dx) + Math.abs(dz) < 3) continue;
            BlockPos spawnPos = pos.offset(dx, dy, dz);
            if (sl.getBlockState(spawnPos).isAir() && sl.getBlockState(spawnPos.above()).isAir() && sl.canSeeSky(spawnPos)) {
                BullfinchEntity bird = ModEntities.BULLFINCH.get().create(sl);
                if (bird != null) {
                    bird.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.1, spawnPos.getZ() + 0.5,
                            sl.random.nextFloat() * 360f, 0f);
                    bird.finalizeSpawn(sl, sl.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                    sl.addFreshEntity(bird);
                    return;
                }
            }
        }
    }

    /** Called by a feeding Bullfinch; returns true if feed was available. */
    public static boolean nibble(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BirdFeederBlock)) return false;
        int feed = state.getValue(BirdFeederBlock.FEED_LEVEL);
        if (feed <= 0) return false;
        if (level.random.nextFloat() < 0.30f) {
            level.setBlock(pos, state.setValue(BirdFeederBlock.FEED_LEVEL, feed - 1), Block.UPDATE_ALL);
        }
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("lureTimer", lureTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("lureTimer")) {
            lureTimer = Math.max(20, tag.getInt("lureTimer"));
        }
    }
}
