package com.christmassurvival.fishing;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.item.SnowShovelItem;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.thermal.AirTemperature;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Flush walkable circular Ice Fishing Hole (Lunka) carved into frozen lake ice with an Ice Auger.
 * Supports 3-stage cold slush refreezing, active ice-rod fishing, passive Tip-Ups (Zherlitsa), and Catch & Release.
 */
public class IceHoleBlock extends BaseEntityBlock {
    public static final MapCodec<IceHoleBlock> CODEC = simpleCodec(IceHoleBlock::new);
    /** 0 = clear open water, 1 = slushy, 2 = crusting, 3 = frozen shut (must clear before fishing). */
    public static final IntegerProperty SLUSH = IntegerProperty.create("slush", 0, 3);
    public static final BooleanProperty HAS_TIPUP = BooleanProperty.create("has_tipup");

    public IceHoleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SLUSH, 0)
                .setValue(HAS_TIPUP, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SLUSH, HAS_TIPUP);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        if (side.getAxis().isHorizontal()) {
            return adjacentState.is(Blocks.ICE) || adjacentState.getBlock() instanceof LakeIceBlock
                    || adjacentState.getBlock() instanceof ThinIceBlock;
        }
        return super.skipRendering(state, adjacentState, side);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IceHoleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.ICE_HOLE.get(), IceHoleBlockEntity::serverTick);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (state.getValue(HAS_TIPUP) && ModItems.TIP_UP != null) {
            return List.of(new ItemStack(ModItems.TIP_UP.get()));
        }
        return List.of();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Off-season warm thaw: melt cleanly back into water (dropping Tip-Up if mounted)
        if (!ChristmasSeason.isSnowAndIceActive() && level.getBiome(pos).value().warmEnoughToRain(pos)) {
            if (state.getValue(HAS_TIPUP) && ModItems.TIP_UP != null) {
                Block.popResource(level, pos.above(), new ItemStack(ModItems.TIP_UP.get()));
            }
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }

        int slush = state.getValue(SLUSH);
        if (slush >= 3) return;
        boolean sheltered = IceTentBlock.isInsideTent(level, pos.above());
        AirTemperature.Reading air = AirTemperature.at(level, pos.above());
        boolean nearHeat = air.lift() >= 4.0f;
        WinterWeatherPhase phase = ChristmasSeason.getServerPhase();
        if (phase == null) phase = WinterWeatherPhase.CLEAR;

        float chance = IceFishingRules.slushFreezeChance(phase, sheltered, nearHeat, state.getValue(HAS_TIPUP));
        if (chance > 0f && random.nextFloat() < chance) {
            level.setBlock(pos, state.setValue(SLUSH, slush + 1), Block.UPDATE_ALL);
        }
    }

    public static int measureWaterDepth(Level level, BlockPos holePos) {
        int depth = 0;
        for (int dy = 1; dy <= 10; dy++) {
            BlockState below = level.getBlockState(holePos.below(dy));
            if (below.is(Blocks.WATER) || below.getFluidState().is(Fluids.WATER)) {
                depth++;
            } else {
                break;
            }
        }
        return depth;
    }

    public static String depthTierKey(int depth) {
        if (depth >= 4) return "hud.christmassurvival.depth_tier.deep";
        if (depth == 3) return "hud.christmassurvival.depth_tier.mid_deep";
        if (depth == 2) return "hud.christmassurvival.depth_tier.mid";
        return "hud.christmassurvival.depth_tier.shallow";
    }

    public static boolean isReleasableFish(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof WinterFishItem
                || stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        int slush = state.getValue(SLUSH);
        boolean hasTipUp = state.getValue(HAS_TIPUP);

        // 1. Clear slush with Ice Auger or Snow Shovel
        if (slush > 0 && (stack.getItem() instanceof IceAugerItem || stack.getItem() instanceof SnowShovelItem)) {
            if (!level.isClientSide() && level instanceof ServerLevel sl) {
                sl.setBlock(pos, state.setValue(SLUSH, 0), Block.UPDATE_ALL);
                sl.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.85f, 1.2f);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                        8, 0.25, 0.08, 0.25, 0.03);
                if (!player.getAbilities().instabuild) {
                    stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 1b. Pull a triggered Tip-Up even while holding an item
        if (hasTipUp && !player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof IceHoleBlockEntity be
                && be.isTipUpFlagUp()) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                FishingBait bait = be.getTipUpBait();
                be.consumeTipUpStrike(level);
                IceFishingManager.resolveTipUpPull(sp, pos, bait);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 2. Active fishing with Ice Fishing Rod
        if (stack.getItem() instanceof IceFishingRodItem) {
            if (hasTipUp) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.hole_has_tipup").withStyle(ChatFormatting.YELLOW), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (player instanceof ServerPlayer sp) {
                IceFishingManager.handleHoleClick(sp, pos, stack, state);
            }
            return ItemInteractionResult.CONSUME;
        }

        // 3. Place Tip-Up (Zherlitsa) onto open hole
        if (stack.getItem() instanceof TipUpItem) {
            if (hasTipUp) return ItemInteractionResult.FAIL;
            if (slush >= 3) {
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.hole_frozen").withStyle(ChatFormatting.AQUA), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                BlockState next = state.setValue(HAS_TIPUP, true);
                level.setBlock(pos, next, Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof IceHoleBlockEntity be) {
                    be.armTipUp(level, FishingBait.NONE);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.75f, 1.15f);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.tip_up_placed").withStyle(ChatFormatting.AQUA), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 4. Bait a placed Tip-Up
        if (hasTipUp && !player.isShiftKeyDown()) {
            FishingBait bait = FishingBait.fromStack(stack);
            if (bait != FishingBait.NONE && level.getBlockEntity(pos) instanceof IceHoleBlockEntity be
                    && be.getTipUpBait() == FishingBait.NONE && !be.isTipUpFlagUp()) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    be.setTipUpBait(level, bait);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    level.playSound(null, pos, SoundEvents.FISHING_BOBBER_THROW, SoundSource.BLOCKS, 0.6f, 1.3f);
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.tip_up_baited").withStyle(ChatFormatting.GREEN), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }

        // 5. Catch & Release: Shift+Right-Click with raw fish on an open hole (+10 Nice Karma!)
        if (player.isShiftKeyDown() && slush < 3 && isReleasableFish(stack)) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                KarmaManager.recordDeed(sp, DeedType.CATCH_AND_RELEASE);
                sl.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.8f, 1.25f);
                sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                        10, 0.2, 0.08, 0.2, 0.05);
                sl.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5,
                        4, 0.2, 0.15, 0.2, 0.02);
                sp.displayClientMessage(Component.translatable("message.christmassurvival.catch_and_release").withStyle(ChatFormatting.GREEN), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(HAS_TIPUP)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof IceHoleBlockEntity be)) return InteractionResult.PASS;

        // Shift+Right-Click packs up the Tip-Up
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                be.clearTipUp();
                level.setBlock(pos, state.setValue(HAS_TIPUP, false), Block.UPDATE_ALL);
                if (ModItems.TIP_UP != null) {
                    FoodPlacement.giveOrDrop(player, new ItemStack(ModItems.TIP_UP.get()));
                }
                level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // Pull up a triggered Tip-Up flag!
        if (be.isTipUpFlagUp()) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                FishingBait bait = be.getTipUpBait();
                be.consumeTipUpStrike(level);
                IceFishingManager.resolveTipUpPull(sp, pos, bait);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return InteractionResult.PASS;
    }
}
