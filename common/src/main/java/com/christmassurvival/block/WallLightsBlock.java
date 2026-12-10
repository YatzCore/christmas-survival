package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

public class WallLightsBlock extends WallStrandBlock implements EntityBlock {
    public static final MapCodec<WallLightsBlock> CODEC = simpleCodec(WallLightsBlock::new);
    /** Light colour for shader packs with coloured lighting; cycled on the client, see {@link LightGlow}. */
    public static final EnumProperty<LightGlow> GLOW = EnumProperty.create("glow", LightGlow.class);

    public WallLightsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LightPower.PROPERTY, LightPower.FULL));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(GLOW, LightPower.PROPERTY);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL; // baked part is only an invisible light probe for shader packs; visuals come from the BER
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WallLightsBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide()) return null;
        return (lvl, pos, st, be) -> {
            java.util.UUID gid = be instanceof WallLightsBlockEntity w ? w.lightGroup() : null;
            com.christmassurvival.lights.LightShowOverride.ActiveShow show =
                    com.christmassurvival.lights.LightShowOverride.resolveClient(gid, null, lvl.getGameTime());
            if (show != null) {
                int chase = ((WallLightsBlockEntity) be).chaseIndex();
                LightGlow.set(lvl, pos, st, GLOW, com.christmassurvival.lights.YolkaShowSequence.blockGlow(
                        show.kind(), lvl.getGameTime() - show.startGameTime(), chase, chase * 6));
                return;
            }
            com.christmassurvival.lights.LightGroup group = gid != null
                    ? com.christmassurvival.client.LightGroupsClient.get(gid) : null;
            if (group != null) {
                int chase = ((WallLightsBlockEntity) be).chaseIndex();
                LightGlow.set(lvl, pos, st, GLOW, com.christmassurvival.lights.LightShow.blockGlow(
                        group.mode, group.palette(), group.speed, lvl.getGameTime(), chase, chase * 6));
            } else {
                LightGlow.cycle(lvl, pos, st, GLOW, LightGlow.phase(pos));
            }
        };
    }

    /** A garland placed next to a linked run (or a new face joining runs) follows that run's controller. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        if (oldState.is(this) && sameFaces(state, oldState)) return; // power/glow changes only
        sl.scheduleTick(pos, this, 1); // the block entity is created after onPlace
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel sl, BlockPos pos, net.minecraft.util.RandomSource random) {
        // the run follows a controller only when exactly one controls it: merging never moves lights
        // from one controller (possibly password-locked) to another
        java.util.List<java.util.UUID> groups = new java.util.ArrayList<>();
        for (BlockPos p : com.christmassurvival.lights.LightLinker.walkRun(sl, pos)) {
            if (sl.getBlockEntity(p) instanceof WallLightsBlockEntity be) groups.add(be.lightGroup());
        }
        java.util.UUID group = com.christmassurvival.lights.LightLinker.adoptGroup(groups);
        if (group != null) com.christmassurvival.lights.LightLinker.relinkRun(sl, pos, group);
    }

    /** Breaking a linked garland splits its run: each remaining part is renumbered and stays linked. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        java.util.UUID group = null;
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WallLightsBlockEntity be) group = be.lightGroup();
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (group == null || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        java.util.Set<BlockPos> done = new java.util.HashSet<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos n = pos.offset(dx, 0, dz);
                if (done.contains(n) || !(level.getBlockEntity(n) instanceof WallLightsBlockEntity nb) || !group.equals(nb.lightGroup())) continue;
                done.addAll(com.christmassurvival.lights.LightLinker.walkRun(level, n));
                com.christmassurvival.lights.LightLinker.relinkRun(sl, n, group);
            }
        }
        com.christmassurvival.lights.LightLinker.recountMembers(sl, group);
    }

    private static boolean sameFaces(BlockState a, BlockState b) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (hasFace(a, d) != hasFace(b, d)) return false;
        }
        return true;
    }
}
