package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.food.SantaTreatRules;
import com.christmassurvival.item.TreeDecorationItem;
import com.christmassurvival.network.SyncTreeGuiPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ChristmasTreeBlock extends BaseEntityBlock {
    public static final MapCodec<ChristmasTreeBlock> CODEC = simpleCodec(ChristmasTreeBlock::new);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    private static final VoxelShape BASE_SHAPE = Block.box(2, 0, 2, 14, 16, 14);
    private static final ThreadLocal<Boolean> SUPPRESS_CREATIVE_DROPS = ThreadLocal.withInitial(() -> false);

    public ChristmasTreeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false).setValue(LightPower.PROPERTY, LightPower.FULL));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, WallLightsBlock.GLOW, LightPower.PROPERTY);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL; // baked part is only an invisible light probe for shader packs; visuals come from the BER
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BASE_SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChristmasTreeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide()) {
            // Shader packs with coloured light: the lit tree cycles colours, each level out of step
            return state.getValue(LIT) ? (lvl, pos, st, be) -> cycleTreeLights(lvl, pos, st, be) : null;
        }
        return createTickerHelper(blockEntityType, ModBlockEntities.CHRISTMAS_TREE.get(), ChristmasTreeBlockEntity::serverTick);
    }

    private static void cycleTreeLights(Level level, BlockPos basePos, BlockState baseState, BlockEntity be) {
        long time = level.getGameTime();
        java.util.UUID gid = be instanceof ChristmasTreeBlockEntity tree ? tree.lightGroup() : null;
        com.christmassurvival.lights.LightShowOverride.ActiveShow show =
                com.christmassurvival.lights.LightShowOverride.resolveClient(gid, basePos, time);
        if (show != null) {
            LightGlow.set(level, basePos, baseState, WallLightsBlock.GLOW,
                    com.christmassurvival.lights.LightShowOverride.blockGlow(show, time, 0, 0));
            for (int offset = 1; offset <= 6; offset++) {
                BlockPos partPos = basePos.above(offset);
                BlockState part = level.getBlockState(partPos);
                if (!part.is(ModBlocks.CHRISTMAS_TREE_PART.get()) || part.getValue(ChristmasTreePartBlock.OFFSET) != offset) break;
                LightGlow.set(level, partPos, part, WallLightsBlock.GLOW,
                        com.christmassurvival.lights.LightShowOverride.blockGlow(show, time, offset, offset * 3));
            }
            return;
        }
        com.christmassurvival.lights.LightGroup group = gid != null
                ? com.christmassurvival.client.LightGroupsClient.get(gid) : null;
        if (group != null) { // linked: the controller's colours, each level a step along
            int[] palette = group.palette();
            LightGlow.set(level, basePos, baseState, WallLightsBlock.GLOW,
                    com.christmassurvival.lights.LightShow.blockGlow(group.mode, palette, group.speed, time, 0, 0));
            for (int offset = 1; offset <= 6; offset++) {
                BlockPos partPos = basePos.above(offset);
                BlockState part = level.getBlockState(partPos);
                if (!part.is(ModBlocks.CHRISTMAS_TREE_PART.get()) || part.getValue(ChristmasTreePartBlock.OFFSET) != offset) break;
                LightGlow.set(level, partPos, part, WallLightsBlock.GLOW,
                        com.christmassurvival.lights.LightShow.blockGlow(group.mode, palette, group.speed, time, offset, offset * 3));
            }
            return;
        }
        int phase = LightGlow.phase(basePos);
        LightGlow.cycle(level, basePos, baseState, WallLightsBlock.GLOW, phase);
        for (int offset = 1; offset <= 6; offset++) {
            BlockPos partPos = basePos.above(offset);
            BlockState part = level.getBlockState(partPos);
            if (!part.is(ModBlocks.CHRISTMAS_TREE_PART.get()) || part.getValue(ChristmasTreePartBlock.OFFSET) != offset) break;
            LightGlow.cycle(level, partPos, part, WallLightsBlock.GLOW, phase + offset * 3);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            placeFillerColumn(serverLevel, pos, TreeStage.SMALL, false);
        }
    }

    public static boolean placeTree(ServerLevel level, BlockPos basePos, TreeStage stage) {
        if (!hasHeadroom(level, basePos, 1, stage.getHeightBlocks() - 1)) {
            return false;
        }
        level.setBlock(basePos, ModBlocks.CHRISTMAS_TREE.get().defaultBlockState().setValue(LIT, false), Block.UPDATE_ALL);
        BlockEntity be = level.getBlockEntity(basePos);
        if (be instanceof ChristmasTreeBlockEntity treeBe) {
            treeBe.setStage(stage);
        }
        placeFillerColumn(level, basePos, stage, false);
        return true;
    }

    /**
     * Plants a Festive Fir Sapling into a vanilla Decorated Pot or empty Flower Pot, converting it into
     * Stage 0 (Potted Mini Tree). Safely drops any item that was stored inside the Decorated Pot.
     */
    public static boolean tryPlantInPot(Level level, BlockPos pos, @Nullable Player player, ItemStack saplingStack) {
        BlockState existing = level.getBlockState(pos);
        boolean isDecoratedPot = existing.is(Blocks.DECORATED_POT);
        boolean isFlowerPot = existing.is(Blocks.FLOWER_POT);
        if (!isDecoratedPot && !isFlowerPot) {
            return false;
        }

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            // Preserve any item stored inside a Decorated Pot before replacing it
            if (isDecoratedPot && level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity potBe) {
                ItemStack stored = potBe.getTheItem();
                if (!stored.isEmpty()) {
                    Block.popResource(level, pos.above(), stored.copy());
                    potBe.setTheItem(ItemStack.EMPTY);
                }
            }

            level.setBlock(pos, ModBlocks.CHRISTMAS_TREE.get().defaultBlockState().setValue(LIT, false), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof ChristmasTreeBlockEntity treeBe) {
                treeBe.setStage(TreeStage.POTTED);
                treeBe.setFromFlowerPot(isFlowerPot);
            }

            if (player == null || !player.getAbilities().instabuild) {
                saplingStack.shrink(1);
            }
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.03);
            serverLevel.playSound(null, pos, isDecoratedPot ? SoundEvents.DECORATED_POT_PLACE : SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0f, 1.2f);
        }
        return true;
    }

    public static void placeFillerColumn(ServerLevel level, BlockPos basePos, TreeStage stage, boolean lit) {
        for (int i = 1; i < stage.getHeightBlocks(); i++) {
            BlockPos partPos = basePos.above(i);
            level.setBlock(partPos, ModBlocks.CHRISTMAS_TREE_PART.get().defaultBlockState()
                    .setValue(ChristmasTreePartBlock.OFFSET, i)
                    .setValue(ChristmasTreePartBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    public static boolean hasHeadroom(Level level, BlockPos basePos, int fromOffset, int toOffset) {
        for (int i = fromOffset; i <= toOffset; i++) {
            BlockPos checkPos = basePos.above(i);
            if (checkPos.getY() >= level.getMaxBuildHeight()) return false;
            BlockState st = level.getBlockState(checkPos);
            if (!st.isAir() && !st.canBeReplaced() && !st.is(ModBlocks.CHRISTMAS_TREE_PART.get())) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        return handleItemInteraction(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return handleEmptyHandInteraction(level, pos, player);
    }

    public static ItemInteractionResult handleItemInteraction(ItemStack stack, Level level, BlockPos masterPos, Player player, InteractionHand hand) {
        // 1. Bone Meal growth (SMALL -> MEDIUM -> BIG only; never auto-grows!)
        if (stack.is(Items.BONE_MEAL)) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                BlockEntity be = serverLevel.getBlockEntity(masterPos);
                if (be instanceof ChristmasTreeBlockEntity treeBe) {
                    TreeStage current = treeBe.getStage();
                    TreeStage next = current.nextBoneMealStage();
                    if (next == null) {
                        String key = current == TreeStage.BIG
                                ? "message.christmassurvival.tree_need_fertilizer"
                                : "message.christmassurvival.tree_max_stage";
                        serverPlayer.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.YELLOW), true);
                        return ItemInteractionResult.CONSUME;
                    }
                    if (!hasHeadroom(serverLevel, masterPos, current.getHeightBlocks(), next.getHeightBlocks() - 1)) {
                        serverPlayer.displayClientMessage(Component.translatable("message.christmassurvival.tree_no_room").withStyle(ChatFormatting.RED), true);
                        return ItemInteractionResult.CONSUME;
                    }
                    // If star no longer matches new tree size, pop the old star safely so player never loses it!
                    if (treeBe.hasDecoration(TreeDecorationSlot.STAR)
                            && treeBe.getMountedStarTier() != null
                            && !treeBe.getMountedStarTier().fits(next)) {
                        ItemStack oldStar = treeBe.removeDecoration(TreeDecorationSlot.STAR);
                        if (!oldStar.isEmpty()) {
                            Block.popResource(serverLevel, masterPos.above(), oldStar);
                        }
                    }
                    treeBe.setStage(next);
                    placeFillerColumn(serverLevel, masterPos, next, treeBe.hasDecoration(TreeDecorationSlot.LIGHTS));
                    if (!serverPlayer.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, masterPos.getX() + 0.5, masterPos.getY() + next.getHeightBlocks() * 0.5, masterPos.getZ() + 0.5, 20, 0.7, next.getHeightBlocks() * 0.35, 0.7, 0.05);
                    serverLevel.playSound(null, masterPos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
                    return ItemInteractionResult.SUCCESS;
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 2. Decoration items
        if (stack.getItem() instanceof TreeDecorationItem) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                BlockEntity be = serverLevel.getBlockEntity(masterPos);
                if (be instanceof ChristmasTreeBlockEntity treeBe) {
                    treeBe.tryAddDecoration(serverPlayer, stack);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 3. Milk, Cookies & Festive Treats for Santa (Garland boosts reward by +15!)
        if (SantaTreatRules.isSantaTreat(stack)) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                BlockEntity be = serverLevel.getBlockEntity(masterPos);
                boolean hasGarland = be instanceof ChristmasTreeBlockEntity treeBe && treeBe.hasDecoration(TreeDecorationSlot.GARLAND);
                int pts = SantaTreatRules.treatPoints(stack, hasGarland);
                ChristmasStockingBlock.tryOfferTreat(serverPlayer, stack, hand, serverLevel, masterPos, pts);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 3b. Signed Wishlist Letter placed under the tree
        if (stack.getItem() instanceof com.christmassurvival.item.WishlistLetterItem) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                var data = com.christmassurvival.wearable.ModDataComponents.WISHLIST_DATA != null
                        ? stack.get(com.christmassurvival.wearable.ModDataComponents.WISHLIST_DATA.get()) : null;
                if (data == null || !data.signed()) {
                    serverPlayer.displayClientMessage(Component.translatable("message.christmassurvival.mailbox_sign_first").withStyle(ChatFormatting.YELLOW), true);
                    return ItemInteractionResult.CONSUME;
                }
                if (serverLevel.getBlockEntity(masterPos) instanceof ChristmasTreeBlockEntity treeBe) {
                    treeBe.setTreeWish(serverPlayer.getUUID(), data.theme());
                    if (!serverPlayer.getAbilities().instabuild) stack.shrink(1);
                    serverLevel.playSound(null, masterPos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8f, 1.15f);
                    serverPlayer.displayClientMessage(Component.translatable("message.christmassurvival.wishlist_under_tree").withStyle(ChatFormatting.GOLD), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        // 4. Unhandled items fall back cleanly
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public static InteractionResult handleEmptyHandInteraction(Level level, BlockPos masterPos, Player player) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BlockEntity be = serverLevel.getBlockEntity(masterPos);
            if (be instanceof ChristmasTreeBlockEntity treeBe) {
                if (treeBe.getStage() == TreeStage.POTTED) {
                    serverPlayer.displayClientMessage(Component.translatable("message.christmassurvival.tree_potted_status").withStyle(ChatFormatting.GREEN), true);
                } else if (serverPlayer.isShiftKeyDown()) {
                    Services.PLATFORM.sendToPlayer(serverPlayer, SyncTreeGuiPayload.from(masterPos, treeBe));
                } else {
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.christmassurvival.tree_quick_status",
                                    Component.translatable(treeBe.getStage().getTranslationKey()),
                                    treeBe.getDecorationCount(),
                                    TreeDecorationSlot.values().length,
                                    treeBe.getDecorationPercent())
                                    .withStyle(ChatFormatting.GREEN),
                            true
                    );
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative()) {
            SUPPRESS_CREATIVE_DROPS.set(true);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level instanceof ServerLevel serverLevel) {
            boolean suppressDrops = SUPPRESS_CREATIVE_DROPS.get();
            SUPPRESS_CREATIVE_DROPS.set(false);

            BlockEntity be = level.getBlockEntity(pos);
            TreeStage stage = TreeStage.SMALL;
            if (be instanceof ChristmasTreeBlockEntity treeBe) {
                stage = treeBe.getStage();
                java.util.UUID lightGroup = treeBe.lightGroup();
                if (lightGroup != null) {
                    treeBe.setLightLink(null, 0); // leaves the member index now, so the count below is right
                    com.christmassurvival.lights.LightLinker.recountMembers(serverLevel, lightGroup);
                }
                // Always return player's hung decorations unless creative break
                if (!suppressDrops) {
                    for (ItemStack dec : treeBe.popAllDecorations()) {
                        Block.popResource(level, pos, dec);
                    }
                    if (stage == TreeStage.POTTED) {
                        Block.popResource(level, pos, new ItemStack(treeBe.isFromFlowerPot() ? Items.FLOWER_POT : Items.DECORATED_POT, 1));
                        Block.popResource(level, pos, new ItemStack(ModItems.FESTIVE_SAPLING.get(), 1));
                    } else {
                        Block.popResource(level, pos, new ItemStack(ModItems.FESTIVE_SAPLING.get(), stage.getSaplingDropCount()));
                        Block.popResource(level, pos, new ItemStack(Items.SPRUCE_LOG, Math.max(1, stage.getHeightBlocks() - 1)));
                    }
                }
            }

            // Clear filler column blocks above
            for (int i = 1; i <= 6; i++) {
                BlockPos partPos = pos.above(i);
                if (serverLevel.getBlockState(partPos).is(ModBlocks.CHRISTMAS_TREE_PART.get())) {
                    serverLevel.setBlock(partPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public static void destroyMasterFromPart(ServerLevel level, BlockPos masterPos, @Nullable Player player) {
        if (player != null && player.isCreative()) {
            SUPPRESS_CREATIVE_DROPS.set(true);
        }
        if (level.getBlockState(masterPos).is(ModBlocks.CHRISTMAS_TREE.get())) {
            level.removeBlock(masterPos, false);
        }
    }
}
