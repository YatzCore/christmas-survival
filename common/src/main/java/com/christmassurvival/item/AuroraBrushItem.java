package com.christmassurvival.item;

import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.block.PresetSculptureBlockEntity;
import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.sculpt.PresetSurface;
import com.christmassurvival.sculpt.CarvingBrush;
import net.minecraft.world.phys.Vec3;
import com.christmassurvival.sculpt.PaintBrush;
import com.christmassurvival.sculpt.Pigment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

public final class AuroraBrushItem extends Item {
    public static Consumer<InteractionHand> openPalette = hand -> {};

    public AuroraBrushItem() {
        super(new Properties().stacksTo(1));
    }

    public static Pigment pigment(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains("Pigment") ? Pigment.read(tag.getByte("Pigment")) : Pigment.AURORA;
    }

    public static PaintBrush brush(ItemStack stack) {
        int id = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getByte("PaintBrush");
        return id >= 0 && id < PaintBrush.values().length ? PaintBrush.values()[id] : PaintBrush.POINT;
    }

    public static void select(ItemStack stack, Pigment color, PaintBrush brush) {
        if (!(stack.getItem() instanceof AuroraBrushItem)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putByte("Pigment", (byte) color.ordinal());
            tag.putByte("PaintBrush", (byte) brush.ordinal());
        });
    }

    public static int itemColor(ItemStack stack, int layer) {
        return layer == 1 ? 0xFF000000 | pigment(stack).swatch : -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) openPalette.accept(hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        var pos = ctx.getClickedPos();
        var target = ctx.getLevel().getBlockEntity(pos);
        if (!(target instanceof CarvedVoxelBlockEntity || target instanceof PresetSculptureBlockEntity)) return InteractionResult.PASS;
        if (!(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        var stack = ctx.getItemInHand();
        if (!CarvingChiselItem.allowed(sp, pos) || !sp.mayUseItemAt(pos, ctx.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }
        Pigment color = pigment(stack);
        Pigment sampled;
        if (target instanceof PresetSculptureBlockEntity preset) {
            var state = preset.getBlockState();
            var model = PresetSurface.of(state.getValue(WinterSculptureBlock.MOTIF));
            var hit = model.hit(state.getValue(WinterSculptureBlock.SIZE), state.getValue(WinterSculptureBlock.FACING),
                    ctx.getClickLocation().subtract(Vec3.atLowerCornerOf(pos)), ctx.getClickedFace());
            if (hit == null) return InteractionResult.CONSUME;
            sampled = preset.paint().at(model.slot(hit.cell()));
            if (!ctx.isSecondaryUseActive()) {
                var mask = model.mask(hit, brush(stack), preset.paint());
                if (!preset.edit(sp, preset.paint().apply(model, mask, color))) return InteractionResult.CONSUME;
            }
        } else {
            var be = (CarvedVoxelBlockEntity) target;
            var hit = CarvingBrush.hit(pos, ctx.getClickLocation(), ctx.getClickedFace());
            if (!be.grid().get(hit.x(), hit.y(), hit.z())) return InteractionResult.CONSUME;
            sampled = be.paint().get(hit.x(), hit.y(), hit.z());
            if (!ctx.isSecondaryUseActive()) {
                var mask = brush(stack).mask(be.grid(), be.paint(), hit);
                if (!be.paint(sp.getUUID(), mask, color)) return InteractionResult.CONSUME;
            }
        }
        if (ctx.isSecondaryUseActive()) {
            select(stack, sampled, brush(stack));
            sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .45f, 1.65f);
            return InteractionResult.CONSUME;
        }
        CarvingChiselItem.rememberEdit(sp, pos);
        var point = ctx.getClickLocation().relative(ctx.getClickedFace(), .035);
        int rgb = color.swatch;
        var dust = new Vector3f(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255).div(255f);
        sp.serverLevel().sendParticles(new DustParticleOptions(dust, .48f), point.x, point.y, point.z,
                3, .035, .035, .035, 0);
        sp.serverLevel().playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, .45f, 1.25f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(pigment(stack).label().copy().withColor(pigment(stack).swatch)
                .append(Component.literal(" Â· ").append(brush(stack).label()).withStyle(ChatFormatting.AQUA)));
        for (String key : List.of("use", "sample", "shortcuts")) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.aurora_brush." + key).withStyle(ChatFormatting.GRAY));
        }
    }
}
