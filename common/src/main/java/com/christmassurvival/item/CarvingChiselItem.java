package com.christmassurvival.item;

import com.christmassurvival.block.CarvedVoxelBlock;
import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.network.CarveVoxelPayload;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.sculpt.SculptingMenu;
import com.christmassurvival.sculpt.SculptingRecipes;
import com.christmassurvival.sculpt.VoxelGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.christmassurvival.sculpt.CarvingBrush;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;

import java.util.List;
import java.util.WeakHashMap;

/** Portable preset workbench and direct, face-oriented voxel sculpting. */
public class CarvingChiselItem extends Item {
    public enum Mode { SIMPLE, COMPLEX }

    private static final String TAG_MODE = "ChiselMode";
    private static final String TAG_BRUSH = "BrushSize";
    private static final WeakHashMap<ServerPlayer, GlobalPos> LAST_EDIT = new WeakHashMap<>();
    private final SculptingRecipes.Material material;

    public CarvingChiselItem(SculptingRecipes.Material material, Properties properties) {
        super(properties);
        this.material = material;
    }

    public SculptingRecipes.Material material() {
        return material;
    }

    public static Mode getMode(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null && "complex".equals(cd.copyTag().getString(TAG_MODE))) {
            return Mode.COMPLEX;
        }
        return Mode.SIMPLE;
    }

    public static void setMode(ItemStack stack, Mode mode) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(TAG_MODE, mode == Mode.COMPLEX ? "complex" : "simple");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static CarvingBrush brush(ItemStack stack) {
        return CarvingBrush.fromWidth(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(TAG_BRUSH));
    }

    private static void cycle(ServerPlayer player, ItemStack stack, int step) {
        CarvingBrush next = brush(stack).cycle(step);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_BRUSH, next.width));
        player.displayClientMessage(Component.translatable("message.christmassurvival.chisel_brush",
                Component.translatable(next.key())).withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.45f, 1.4f);
    }

    public boolean canCarveBlock(BlockState state) {
        if (material == SculptingRecipes.Material.ICE) {
            return state.is(Blocks.ICE)
                    || state.is(Blocks.PACKED_ICE)
                    || state.is(Blocks.BLUE_ICE)
                    || (ModBlocks.LAKE_ICE != null && state.is(ModBlocks.LAKE_ICE.get()))
                    || (ModBlocks.GORKA_ICE != null && state.is(ModBlocks.GORKA_ICE.get()))
                    || (ModBlocks.CARVED_ICE != null && state.is(ModBlocks.CARVED_ICE.get()));
        }
        return state.is(Blocks.SNOW_BLOCK)
                || (ModBlocks.CARVED_SNOW != null && state.is(ModBlocks.CARVED_SNOW.get()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                Mode next = getMode(stack) == Mode.SIMPLE ? Mode.COMPLEX : Mode.SIMPLE;
                setMode(stack, next);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.55f, 1.3f);
                String key = next == Mode.COMPLEX
                        ? "message.christmassurvival.chisel_mode_complex"
                        : "message.christmassurvival.chisel_mode_simple";
                sp.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (getMode(stack) == Mode.SIMPLE) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                openGui(sp, material);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (player instanceof ServerPlayer sp) cycle(sp, stack, 1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        if (getMode(stack) == Mode.SIMPLE) return use(level, player, ctx.getHand()).getResult();

        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!canCarveBlock(state)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        ServerLevel server = sp.serverLevel();
        if (!allowed(sp, pos) || !player.mayUseItemAt(pos, ctx.getClickedFace(), stack)) return InteractionResult.FAIL;

        boolean add = ctx.isSecondaryUseActive();
        boolean carved = state.getBlock() instanceof CarvedVoxelBlock;
        if (carved && !(level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity)) return InteractionResult.FAIL;
        VoxelGrid source = carved ? ((CarvedVoxelBlockEntity) level.getBlockEntity(pos)).grid() : new VoxelGrid(true);
        VoxelGrid.Hit hit = CarvingBrush.hit(pos, ctx.getClickLocation(), ctx.getClickedFace());
        VoxelGrid mask = brush(stack).changes(source, hit, add);
        if (mask.isEmpty()) return InteractionResult.CONSUME;
        VoxelGrid next = source.toggled(mask);
        if (next.isEmpty()) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.chisel_last"), true);
            return InteractionResult.CONSUME;
        }

        boolean ice = material == SculptingRecipes.Material.ICE;
        if (!carved) {
            Block target = ice ? ModBlocks.CARVED_ICE.get() : ModBlocks.CARVED_SNOW.get();
            if (!level.setBlock(pos, target.defaultBlockState(), Block.UPDATE_ALL)) return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be)) return InteractionResult.FAIL;
        be.stroke(player.getUUID(), mask, next);
        com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.VOXEL_CARVED);
        rememberEdit(sp, pos);
        var point = ctx.getClickLocation().relative(ctx.getClickedFace(), 0.035);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (ice ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState()),
                point.x, point.y, point.z, add ? 1 : 3, 0.025, 0.025, 0.025, 0.015);
        level.playSound(null, pos, ice ? SoundEvents.GLASS_HIT : SoundEvents.SNOW_HIT,
                SoundSource.BLOCKS, 0.48f, (add ? 1.05f : 1.55f) + level.random.nextFloat() * 0.12f);
        stack.hurtAndBreak(1, sp, ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResult.CONSUME;
    }

    static void rememberEdit(ServerPlayer player, BlockPos pos) {
        LAST_EDIT.put(player, GlobalPos.of(player.level().dimension(), pos.immutable()));
    }

    static boolean allowed(ServerPlayer player, BlockPos pos) {
        var level = player.serverLevel();
        return !player.isSpectator() && player.mayBuild() && level.isLoaded(pos)
                && player.canInteractWithBlock(pos, 0.5) && level.mayInteract(player, pos)
                && level.getWorldBorder().isWithinBounds(pos);
    }

    public static void applyServerCarve(ServerPlayer player, CarveVoxelPayload payload) {
        ItemStack stack = player.getItemInHand(payload.hand());
        boolean painting = stack.getItem() instanceof AuroraBrushItem;
        if (!painting && (!(stack.getItem() instanceof CarvingChiselItem) || getMode(stack) != Mode.COMPLEX)) return;
        if (payload.action() != CarveVoxelPayload.Action.UNDO) {
            if (painting) return;
            cycle(player, stack, payload.action() == CarveVoxelPayload.Action.LARGER ? 1 : -1);
            return;
        }
        ServerLevel level = player.serverLevel();
        GlobalPos last = LAST_EDIT.get(player);
        if (last != null && last.dimension().equals(level.dimension()) && allowed(player, last.pos())
                && (painting || ((CarvingChiselItem) stack.getItem()).canCarveBlock(level.getBlockState(last.pos())))
                && ((level.getBlockEntity(last.pos()) instanceof CarvedVoxelBlockEntity be && be.undo(player.getUUID()))
                || (painting && level.getBlockEntity(last.pos()) instanceof com.christmassurvival.block.PresetSculptureBlockEntity preset
                    && preset.undo(player)))) {
            level.playSound(null, last.pos(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.55f, 1.2f);
        } else {
            player.displayClientMessage(Component.translatable("message.christmassurvival.chisel_no_undo"), true);
        }
    }

    private static void openGui(ServerPlayer player, SculptingRecipes.Material material) {
        String titleKey = material == SculptingRecipes.Material.ICE
                ? "gui.christmassurvival.sculpting.ice"
                : "gui.christmassurvival.sculpting.snow";
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new SculptingMenu(id, inv),
                Component.translatable(titleKey)
        ));
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        if (material == SculptingRecipes.Material.ICE) {
            return repair.is(Items.IRON_INGOT) || (ModItems.FROSTLIGHT_SHARD != null && repair.is(ModItems.FROSTLIGHT_SHARD.get()));
        }
        return repair.is(Items.COPPER_INGOT) || repair.is(Items.IRON_INGOT);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Mode m = getMode(stack);
        tooltip.add((m == Mode.SIMPLE ? Component.translatable("tooltip.christmassurvival.chisel.simple")
                : Component.translatable("tooltip.christmassurvival.chisel.complex", Component.translatable(brush(stack).key())))
                .withStyle(ChatFormatting.AQUA));
        if (m == Mode.COMPLEX) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.chisel.stroke").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.christmassurvival.chisel.brush").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.christmassurvival.chisel.paint").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip.christmassurvival.chisel.controls").withStyle(ChatFormatting.GRAY));
    }
}
