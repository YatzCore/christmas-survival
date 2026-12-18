package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.thermal.GreenhouseHeaterRules;
import com.christmassurvival.thermal.GreenhouseManager;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Copper & Cast-Iron Conservatory Heater: a compact, smokeless greenhouse heat source that warms
 * sealed glasshouses to spring temperatures and gently humidifies nearby farmland.
 */
public class GreenhouseHeaterBlock extends BaseEntityBlock {
    public static final MapCodec<GreenhouseHeaterBlock> CODEC = simpleCodec(GreenhouseHeaterBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty HUMID = BooleanProperty.create("humid");

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

    public GreenhouseHeaterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(HUMID, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, HUMID);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GreenhouseHeaterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModBlockEntities.GREENHOUSE_HEATER.get(), GreenhouseHeaterBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof GreenhouseHeaterBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        int water = GreenhouseHeaterRules.waterTicksFor(stack);
        if (water > 0) {
            if (be.addWater(water)) {
                if (stack.is(Items.WATER_BUCKET)) {
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7f, 1.15f);
                } else {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    level.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.6f, 1.25f);
                }
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.greenhouse_heater_humid_filled",
                            formatDuration(be.waterTicks())).withStyle(ChatFormatting.AQUA), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.greenhouse_heater_humid_full")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        int fuel = GreenhouseHeaterRules.fuelTicksFor(stack);
        if (fuel > 0) {
            if (be.addFuel(fuel)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.75f, 1.1f);
                GreenhouseManager.clear();
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.greenhouse_heater_fueled",
                            formatDuration(be.fuelTicks())).withStyle(ChatFormatting.GOLD), true);
                    com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.GREENHOUSE_HEATER_LIT);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.greenhouse_heater_fuel_full")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof GreenhouseHeaterBlockEntity be)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            boolean paused = be.togglePause();
            GreenhouseManager.clear();
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.55f, paused ? 0.85f : 1.15f);
            if (player instanceof ServerPlayer sp) {
                String key = paused ? "message.christmassurvival.greenhouse_heater_paused"
                        : "message.christmassurvival.greenhouse_heater_resumed";
                sp.displayClientMessage(Component.translatable(key).withStyle(paused ? ChatFormatting.GRAY : ChatFormatting.GOLD), true);
            }
            return InteractionResult.SUCCESS;
        }

        if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            if (be.fuelTicks() <= 0) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.greenhouse_heater_empty")
                        .withStyle(ChatFormatting.YELLOW), true);
            } else {
                float airC = AirTemperature.at(sl, pos).c();
                String temp = String.format(java.util.Locale.ROOT, "%.1f", airC);
                String stateKey = be.isPaused() ? "message.christmassurvival.greenhouse_heater_status_paused"
                        : (be.isSealedRoom() ? "message.christmassurvival.greenhouse_heater_status_sealed"
                        : "message.christmassurvival.greenhouse_heater_status_open");
                sp.displayClientMessage(Component.translatable(stateKey, formatDuration(be.fuelTicks()),
                        be.isHumid() ? formatDuration(be.waterTicks()) : "-", temp)
                        .withStyle(be.isPaused() ? ChatFormatting.GRAY : ChatFormatting.GREEN), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextInt(14) == 0) {
            level.playLocalSound(x, y + 0.5, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.35f, 1.0f, false);
        }
        Direction facing = state.getValue(FACING);
        double fx = x + facing.getStepX() * 0.34;
        double fz = z + facing.getStepZ() * 0.34;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.FLAME, fx, y + 0.34 + random.nextDouble() * 0.08, fz, 0.0, 0.005, 0.0);
        }
        if (state.getValue(HUMID) && random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.CLOUD,
                    x + (random.nextDouble() - 0.5) * 0.3,
                    y + 0.96,
                    z + (random.nextDouble() - 0.5) * 0.3,
                    0.0, 0.025, 0.0);
        }
    }

    private static String formatDuration(int ticks) {
        int totalSec = Math.max(0, ticks / 20);
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return mins > 0 ? (mins + "m " + secs + "s") : (secs + "s");
    }
}
