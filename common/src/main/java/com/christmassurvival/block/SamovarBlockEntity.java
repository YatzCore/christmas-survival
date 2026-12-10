package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SamovarBlockEntity extends BlockEntity {
    public static final int MAX_CUPS = 10;
    public static final int BOIL_TICKS = 600; // 30s
    private static final int MAX_FUEL = 6400;

    private int cups = 0;
    private int fuelTicks = 0;
    private int boilProgress = 0;
    private boolean boiled = false;

    public SamovarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SAMOVAR.get(), pos, state);
    }

    public boolean fillWater() {
        if (cups >= MAX_CUPS) return false;
        cups = MAX_CUPS;
        boilProgress = 0;
        boiled = false;
        syncState();
        return true;
    }

    public boolean addFuel(int ticks) {
        if (fuelTicks >= MAX_FUEL) return false;
        fuelTicks = Math.min(MAX_FUEL, fuelTicks + ticks);
        syncState();
        return true;
    }

    public boolean hasWater() {
        return cups > 0;
    }

    public boolean isBoiled() {
        return boiled && cups > 0;
    }

    public int getCups() {
        return cups;
    }

    public int boilPercent() {
        return Math.min(100, (boilProgress * 100) / BOIL_TICKS);
    }

    public boolean pourCup() {
        if (!isBoiled()) return false;
        cups--;
        if (cups <= 0) {
            cups = 0;
            boiled = false;
            boilProgress = 0;
        }
        syncState();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SamovarBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean dirty = false;
        boolean wasBoiled = be.boiled;

        if (be.fuelTicks > 0) {
            be.fuelTicks--;
            dirty = true;
            if (be.cups > 0 && !be.boiled) {
                be.boilProgress++;
                if (be.boilProgress >= BOIL_TICKS) {
                    be.boilProgress = BOIL_TICKS;
                    be.boiled = true;
                    sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.55f, 1.4f);
                }
            }
        }

        if (be.isBoiled() && sl.getGameTime() % 12L == 0L) {
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    1, 0.05, 0.08, 0.05, 0.01);
        } else if (be.fuelTicks > 0 && sl.getGameTime() % 20L == 0L) {
            sl.sendParticles(ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 0.98, pos.getZ() + 0.5,
                    1, 0.04, 0.04, 0.04, 0.005);
        }

        boolean shouldBeLit = be.fuelTicks > 0;
        boolean shouldBeFilled = be.cups > 0;
        if (state.getValue(SamovarBlock.LIT) != shouldBeLit || state.getValue(SamovarBlock.FILLED) != shouldBeFilled) {
            sl.setBlock(pos, state.setValue(SamovarBlock.LIT, shouldBeLit).setValue(SamovarBlock.FILLED, shouldBeFilled), Block.UPDATE_ALL);
            dirty = true;
        }
        if (dirty || wasBoiled != be.boiled) {
            be.setChanged();
        }
    }

    private void syncState() {
        setChanged();
        if (level != null) {
            BlockState st = getBlockState();
            boolean shouldLit = fuelTicks > 0;
            boolean shouldFill = cups > 0;
            if (st.getBlock() instanceof SamovarBlock
                    && (st.getValue(SamovarBlock.LIT) != shouldLit || st.getValue(SamovarBlock.FILLED) != shouldFill)) {
                level.setBlock(worldPosition, st.setValue(SamovarBlock.LIT, shouldLit).setValue(SamovarBlock.FILLED, shouldFill), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("cups", cups);
        tag.putInt("fuelTicks", fuelTicks);
        tag.putInt("boilProgress", boilProgress);
        tag.putBoolean("boiled", boiled);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cups = tag.getInt("cups");
        fuelTicks = tag.getInt("fuelTicks");
        boilProgress = tag.getInt("boilProgress");
        boiled = tag.getBoolean("boiled");
    }
}
