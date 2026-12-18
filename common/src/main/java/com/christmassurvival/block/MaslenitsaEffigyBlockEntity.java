package com.christmassurvival.block;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.MaslenitsaRitualRules;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/**
 * Tile entity driving the 20-second Maslenitsa Effigy bonfire ritual and optional multiblock Spring Thaw.
 */
public class MaslenitsaEffigyBlockEntity extends BlockEntity {
    public static final int BONFIRE_TICKS = 400; // 20 seconds

    private boolean burning = false;
    private boolean springThawRitual = false;
    private int burnTicks = 0;

    public MaslenitsaEffigyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MASLENITSA_EFFIGY.get(), pos, state);
    }

    public boolean isBurning() {
        return burning;
    }

    public void ignite(ServerPlayer igniter, boolean springThaw) {
        if (burning || !(level instanceof ServerLevel sl)) return;
        this.burning = true;
        this.springThawRitual = springThaw;
        this.burnTicks = 0;
        setBurningState(sl, worldPosition, true);
        setChanged();

        sl.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 0.85f);
        String msgKey = springThaw ? "message.christmassurvival.maslenitsa_thaw_started"
                : "message.christmassurvival.maslenitsa_bonfire_started";
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.blockPosition().distSqr(worldPosition) <= 48.0 * 48.0) {
                viewer.sendSystemMessage(Component.translatable(msgKey).withStyle(ChatFormatting.GOLD));
            }
        }
        if (igniter != null) {
            KarmaManager.recordDeed(igniter, DeedType.CELEBRATE_MASLENITSA, DeedType.CELEBRATE_MASLENITSA.getDefaultDelta());
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MaslenitsaEffigyBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || !be.burning) return;
        if (state.getValue(MaslenitsaEffigyBlock.HALF) != DoubleBlockHalf.LOWER) return;

        be.burnTicks++;
        if (be.burnTicks % 3 == 0) {
            double h = 0.6 + (be.burnTicks / (double) BONFIRE_TICKS) * 1.4;
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + h, pos.getZ() + 0.5,
                    be.springThawRitual ? 8 : 5, 0.45, 0.45, 0.45, 0.04);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 2.1, pos.getZ() + 0.5,
                    2, 0.25, 0.25, 0.25, 0.02);
        }
        if (be.burnTicks % 20 == 0) {
            for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(18.0))) {
                ThermalManager.applyWarmth(sp, 18f, 22f, 15f);
            }
            sl.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8f, 0.9f);
        }

        if (be.burnTicks >= BONFIRE_TICKS) {
            be.finishRitual(sl, pos);
        }
    }

    private void finishRitual(ServerLevel sl, BlockPos basePos) {
        sl.sendParticles(ParticleTypes.FIREWORK, basePos.getX() + 0.5, basePos.getY() + 2.2, basePos.getZ() + 0.5,
                36, 1.1, 0.8, 1.1, 0.14);
        sl.playSound(null, basePos, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1.0f, 1.1f);
        if (ModItems.BLINY != null) {
            Block.popResource(sl, basePos.above(), new ItemStack(ModItems.BLINY.get(), 4));
        }

        boolean fullPyreStillIntact = springThawRitual
                && MaslenitsaRitualRules.inspectPyre(sl, basePos, true).readyForSpringThaw();
        sl.setBlock(basePos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
        sl.setBlock(basePos, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);

        if (fullPyreStillIntact) {
            ChristmasSeasonManager.triggerSpringThaw(sl.getServer());
            for (ServerPlayer sp : sl.players()) {
                if (sp.blockPosition().distSqr(basePos) <= 48.0 * 48.0) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.MASLENITSA_SPRING_THAW);
                }
            }
        }
    }

    private static void setBurningState(ServerLevel sl, BlockPos basePos, boolean burning) {
        for (BlockPos p : new BlockPos[]{basePos, basePos.above()}) {
            BlockState st = sl.getBlockState(p);
            if (st.getBlock() instanceof MaslenitsaEffigyBlock && st.getValue(MaslenitsaEffigyBlock.BURNING) != burning) {
                sl.setBlock(p, st.setValue(MaslenitsaEffigyBlock.BURNING, burning), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Burning", burning);
        tag.putBoolean("SpringThaw", springThawRitual);
        tag.putInt("BurnTicks", burnTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getBoolean("Burning");
        springThawRitual = tag.getBoolean("SpringThaw");
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
    }
}
