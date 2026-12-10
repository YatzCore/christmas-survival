package com.christmassurvival.gift;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Placed player-crafted gift box block.
 * - Right-Click with Wrapping Paper: wraps/disguises the box with that paper style.
 * - Shift + Right-Click: shakes the box for a pure audio hint (1s cooldown).
 * - Right-Click: unwraps the box, releasing items/mob/hazard + Karma deeds.
 * - Mining/Breaking: drops the sealed box item intact (Shulker-style).
 */
public class PlayerGiftBoxBlock extends BaseEntityBlock {
    public static final MapCodec<PlayerGiftBoxBlock> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            com.mojang.serialization.Codec.STRING.fieldOf("tier").forGetter(b -> b.tier.getId()),
            propertiesCodec()
    ).apply(inst, (tierId, props) -> new PlayerGiftBoxBlock(GiftBoxTier.byId(tierId), props)));

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<GiftWrapStyle> WRAP = EnumProperty.create("wrap", GiftWrapStyle.class);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    private final GiftBoxTier tier;

    public PlayerGiftBoxBlock(GiftBoxTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(WRAP, GiftWrapStyle.NONE));
    }

    public GiftBoxTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WRAP);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        GiftPayload payload = PlayerGiftBoxItem.getPayload(context.getItemInHand());
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WRAP, payload.wrapStyle());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlayerGiftBoxBlockEntity be) {
            be.setPayload(PlayerGiftBoxItem.getPayload(stack));
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlayerGiftBoxBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Apply wrapping paper to disguise a placed gift box!
        if (stack.getItem() instanceof WrappingPaperItem paperItem) {
            GiftWrapStyle newStyle = paperItem.getWrapStyle();
            if (state.getValue(WRAP) == newStyle) {
                return ItemInteractionResult.CONSUME;
            }
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                level.setBlock(pos, state.setValue(WRAP, newStyle), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof PlayerGiftBoxBlockEntity be) {
                    be.setPayload(be.getPayload().withWrapStyle(newStyle));
                }
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                serverLevel.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.9f, 1.1f);
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof PlayerGiftBoxBlockEntity giftBe)) {
                return InteractionResult.PASS;
            }
            // Shift + Right-Click -> Shake for pure audio hint
            if (player.isShiftKeyDown()) {
                long now = serverLevel.getGameTime();
                if (now - giftBe.getLastShakeTick() >= GiftSoundHints.SHAKE_COOLDOWN_TICKS) {
                    giftBe.setLastShakeTick(now);
                    GiftSoundHints.playShakeSound(serverLevel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            tier, giftBe.getPayload(), serverLevel.random);
                }
                return InteractionResult.SUCCESS;
            }
            // Normal Right-Click -> Unwrap!
            GiftPayload payload = giftBe.getPayload();
            giftBe.setUnwrapping(true);
            level.removeBlock(pos, false);
            GiftUnwrapHandler.unwrap(serverLevel, pos, player, payload);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level instanceof ServerLevel serverLevel) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PlayerGiftBoxBlockEntity giftBe && !giftBe.isUnwrapping()) {
                // Mined/broken: drop the sealed gift box item intact (Shulker-style)
                ItemStack drop = new ItemStack(this.asItem());
                GiftPayload payload = giftBe.getPayload();
                if (payload.sealed() || !payload.recipientName().isEmpty() || !payload.note().isEmpty()) {
                    PlayerGiftBoxItem.setPayload(drop, payload);
                }
                Block.popResource(serverLevel, pos, drop);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
