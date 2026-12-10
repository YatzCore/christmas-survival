package com.christmassurvival.lights;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.LightPower;
import com.christmassurvival.block.LinkableLights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Turns group settings into world state (light level, gameplay). */
public final class LightApplier {
    private LightApplier() {}

    public static LightPower powerFor(@Nullable LightGroup group) {
        if (group == null) return LightPower.FULL;
        if (!group.power || group.brightness <= 0) return LightPower.OFF;
        return group.brightness < 50 ? LightPower.DIM : LightPower.FULL;
    }

    /** Every loaded member of the group (wall lights, trees, and draped light spans) follows its new settings. */
    public static void applyGroup(ServerLevel anyLevel, LightGroup group) {
        for (GlobalPos gp : LightMembers.of(group.id)) {
            ServerLevel level = anyLevel.getServer().getLevel(gp.dimension());
            if (level != null && level.isLoaded(gp.pos())) applyMember(level, gp.pos());
        }
        com.christmassurvival.garland.GarlandManager.applyLightGroup(anyLevel, group);
    }

    /** Sets POWER on one linked block (and a tree's parts) when it differs. Unlinked blocks go back to FULL. */
    public static void applyMember(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof LinkableLights lights)) return;
        LightGroup group = lights.lightGroup() == null ? null : LightGroupsSavedData.get(level.getServer()).get(lights.lightGroup());
        LightPower power = powerFor(group);
        setPower(level, pos, power);
        if (be instanceof ChristmasTreeBlockEntity tree) {
            for (int i = 1; i < tree.getStage().getHeightBlocks(); i++) {
                BlockPos part = pos.above(i);
                if (level.getBlockState(part).getBlock() instanceof ChristmasTreePartBlock) setPower(level, part, power);
            }
        }
    }

    private static void setPower(ServerLevel level, BlockPos pos, LightPower power) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(LightPower.PROPERTY) && state.getValue(LightPower.PROPERTY) != power) {
            level.setBlock(pos, state.setValue(LightPower.PROPERTY, power), Block.UPDATE_CLIENTS);
        }
    }
}
