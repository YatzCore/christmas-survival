package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.FirewoodRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Oak stump Chopping Block: set any burnable log upright on top and split it with progressive
 * axe chops (Iron+ splits in 2 chops, Wood/Stone in 3; timed follow-up strikes award a bonus
 * split piece, and Fire Aspect axes sear firewood straight into Seasoned Firewood).
 */
public class ChoppingBlock extends BaseEntityBlock {
    public static final MapCodec<ChoppingBlock> CODEC = simpleCodec(ChoppingBlock::new);
    public static final BooleanProperty HAS_LOG = BooleanProperty.create("has_log");
    public static final IntegerProperty CHOPS = IntegerProperty.create("chops", 0, 2);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 10, 14);

    public ChoppingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(HAS_LOG, false)
                .setValue(CHOPS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_LOG, CHOPS);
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
        return new ChoppingBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChoppingBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (be.logStack().isEmpty() && FirewoodRules.isChoppableLog(stack)) {
            if (!level.isClientSide()) {
                be.setLogStack(stack);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.85f, 0.88f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!be.logStack().isEmpty() && FirewoodRules.canChopWith(be.logStack(), stack)) {
            if (!level.isClientSide() && level instanceof ServerLevel sl) {
                chopLog(sl, pos, be, player, hand, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity be && !be.logStack().isEmpty()) {
            if (!level.isClientSide()) {
                ItemStack log = be.logStack().copy();
                be.setLogStack(ItemStack.EMPTY);
                if (!player.getInventory().add(log)) {
                    Block.popResource(level, pos.above(), log);
                }
                level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.6f, 1.1f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    private static void chopLog(ServerLevel sl, BlockPos pos, ChoppingBlockEntity be,
                                Player player, InteractionHand hand, ItemStack axe) {
        ItemStack currentLog = be.logStack().copy();
        BlockState particleBlock = particleStateFor(currentLog);
        long now = sl.getGameTime();
        int maxChops = FirewoodRules.requiredChops(axe);
        int nextChops = be.chops() + 1;
        boolean rhythmBonus = be.chops() > 0 && FirewoodRules.isRhythmWindow(now - be.lastChopGameTime());

        if (nextChops < maxChops) {
            be.setChopProgress(nextChops, maxChops, now);
            float pitch = 0.85f + nextChops * 0.22f;
            sl.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.85f, pitch);
            sl.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8f, 0.9f + nextChops * 0.15f);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, particleBlock),
                    pos.getX() + 0.5, pos.getY() + 0.86, pos.getZ() + 0.5, 9, 0.2, 0.14, 0.2, 0.06);
            return;
        }

        // Final split!
        be.setLogStack(ItemStack.EMPTY);
        boolean seared = hasFireAspect(sl, axe);
        Item outItem = seared && ModItems.SEASONED_FIREWOOD != null
                ? ModItems.SEASONED_FIREWOOD.get()
                : (ModItems.SPLIT_FIREWOOD != null ? ModItems.SPLIT_FIREWOOD.get() : null);

        if (outItem != null) {
            int count = FirewoodRules.SPLIT_PER_LOG + (rhythmBonus ? FirewoodRules.RHYTHM_BONUS_FIREWOOD : 0);
            for (int i = 0; i < count; i++) {
                double ang = (Math.PI * 2.0 * i) / count + sl.random.nextDouble() * 0.45;
                ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.82, pos.getZ() + 0.5,
                        new ItemStack(outItem, 1));
                drop.setDeltaMovement(Math.cos(ang) * 0.11, 0.22 + sl.random.nextDouble() * 0.06, Math.sin(ang) * 0.11);
                sl.addFreshEntity(drop);
            }
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.CHOP_FIREWOOD);
            if (rhythmBonus) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.RHYTHM_CHOP);
            }
        }

        sl.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.95f, 1.05f);
        sl.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.9f, 1.15f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, particleBlock),
                pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 18, 0.26, 0.22, 0.26, 0.09);

        if (rhythmBonus) {
            sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.45f, 1.55f);
            sl.sendParticles(ParticleTypes.CRIT,
                    pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 8, 0.22, 0.16, 0.22, 0.05);
        }
        if (seared) {
            sl.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.4f);
            sl.sendParticles(ParticleTypes.FLAME,
                    pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.18, 0.16, 0.18, 0.02);
        }

        axe.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
    }

    private static BlockState particleStateFor(ItemStack log) {
        if (log.getItem() instanceof BlockItem bi) {
            return bi.getBlock().defaultBlockState();
        }
        return Blocks.OAK_WOOD.defaultBlockState();
    }

    private static boolean hasFireAspect(ServerLevel sl, ItemStack axe) {
        var reg = sl.registryAccess().lookup(Registries.ENCHANTMENT).orElse(null);
        if (reg == null) return false;
        var holder = reg.get(Enchantments.FIRE_ASPECT).orElse(null);
        return holder != null && EnchantmentHelper.getItemEnchantmentLevel(holder, axe) > 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChoppingBlockEntity be && !be.logStack().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.logStack());
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
