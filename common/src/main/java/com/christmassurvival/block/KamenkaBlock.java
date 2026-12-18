package com.christmassurvival.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import com.christmassurvival.item.VenikItem;
import com.christmassurvival.thermal.RoomScan;
import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Banya river-stone sauna stove (Kamenka): stoke with fuel and splash water onto hot stones for healing steam.
 */
public class KamenkaBlock extends BaseEntityBlock {
    public static final MapCodec<KamenkaBlock> CODEC = simpleCodec(KamenkaBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty STEAMING = BooleanProperty.create("steaming");

    public KamenkaBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(STEAMING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, STEAMING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Matches the inset stone body plus the rock pile (the model never fills the full cube). */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 13.5, 15),
            Block.box(2.5, 13.5, 2.5, 13.5, 16, 13.5));

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KamenkaBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return KamenkaBlockEntity.clientTicker == null ? null
                    : createTickerHelper(type, ModBlockEntities.KAMENKA.get(), KamenkaBlockEntity::clientTick);
        }
        return createTickerHelper(type, ModBlockEntities.KAMENKA.get(), KamenkaBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof KamenkaBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        int fuel = fuelTicksFor(stack);
        if (fuel > 0 && be.addFuel(fuel, com.christmassurvival.thermal.FirewoodRules.isSeasonedFirewood(stack))) {
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.65f, 1.05f);
            boolean white = ChimneyBlock.traceStove(level, pos).draught().good;
            message(player, white ? "message.christmassurvival.kamenka_white" : "message.christmassurvival.kamenka_black",
                    white ? ChatFormatting.GREEN : ChatFormatting.GOLD);
            return ItemInteractionResult.CONSUME;
        }

        if (stack.getItem() instanceof VenikItem) {
            if (!be.canSoakVenik()) {
                message(player, "message.christmassurvival.kamenka_stones_cold", ChatFormatting.YELLOW, be.stoneHeat());
                return ItemInteractionResult.CONSUME;
            }
            VenikItem.soak(stack);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6f, 1.4f);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.1);
            }
            message(player, "message.christmassurvival.venik_soaked", ChatFormatting.AQUA);
            return ItemInteractionResult.CONSUME;
        }

        boolean waterBucket = stack.is(Items.WATER_BUCKET);
        boolean waterBottle = stack.is(Items.POTION)
                && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
        boolean honey = stack.is(Items.HONEY_BOTTLE);
        if (waterBucket || waterBottle || honey) {
            KamenkaBlockEntity.Splash result = be.splash(honey);
            switch (result) {
                case COLD -> {
                    message(player, "message.christmassurvival.kamenka_cold", ChatFormatting.YELLOW);
                    return ItemInteractionResult.CONSUME;
                }
                case STONES_HEATING -> {
                    message(player, "message.christmassurvival.kamenka_stones_cold", ChatFormatting.YELLOW, be.stoneHeat());
                    return ItemInteractionResult.CONSUME;
                }
                case BURST -> message(player, "message.christmassurvival.kamenka_burst", ChatFormatting.RED);
                case STEAM -> {
                    if (be.seal() != RoomScan.Seal.SEALED) {
                        message(player, "message.christmassurvival.kamenka_steam_escapes", ChatFormatting.YELLOW);
                    } else {
                        message(player, honey ? "message.christmassurvival.kamenka_honey_steam" : "message.christmassurvival.kamenka_steaming",
                                ChatFormatting.GOLD, steamBar(be.steamLevel()));
                    }
                }
            }
            if (!player.getAbilities().instabuild) {
                ItemStack empty = new ItemStack(waterBucket ? Items.BUCKET : Items.GLASS_BOTTLE);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, empty));
            }
            return ItemInteractionResult.CONSUME;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof KamenkaBlockEntity be) {
            if (!be.isLit() && be.stoneHeat() <= 0) {
                message(player, "message.christmassurvival.kamenka_cold", ChatFormatting.GOLD);
            } else {
                String seal = "message.christmassurvival.banya_seal." + be.seal().name().toLowerCase(java.util.Locale.ROOT);
                ChatFormatting sealStyle = be.seal() == RoomScan.Seal.SEALED ? ChatFormatting.GREEN : ChatFormatting.RED;
                message(player, "message.christmassurvival.kamenka_status_room", ChatFormatting.GOLD, be.stoneHeat(),
                        Math.round(be.roomC()), steamBar(be.steamLevel()), Component.translatable(seal).withStyle(sealStyle));
            }
        }
        return InteractionResult.CONSUME;
    }

    private static String steamBar(int level) {
        return "♨".repeat(Math.max(0, level)) + "·".repeat(Math.max(0, KamenkaBlockEntity.MAX_STEAM_LEVEL - level));
    }

    private static void message(Player player, String key, ChatFormatting style, Object... args) {
        if (player instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable(key, args).withStyle(style), true);
        }
    }

    public static int fuelTicksFor(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int wood = com.christmassurvival.thermal.FirewoodRules.firewoodFuelTicks(stack);
        if (wood > 0) return wood;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || (ModItems.CURSED_COAL != null && stack.is(ModItems.CURSED_COAL.get()))) {
            return 2400;
        }
        if (com.christmassurvival.thermal.FirewoodRules.isChoppableLog(stack)) return 600;
        if (stack.is(ItemTags.PLANKS)) return 400;
        return 0;
    }
}
