package com.christmassurvival.client.sculpt;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.PresetSculptureBlockEntity;
import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.block.WinterSculptureBlock.Part;
import com.christmassurvival.item.WinterSculptureItem;
import com.christmassurvival.sculpt.Pigment;
import com.christmassurvival.sculpt.PresetPaint;
import com.christmassurvival.sculpt.PresetSurface;
import com.christmassurvival.sculpt.SculptingRecipes.Motif;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import com.christmassurvival.sculpt.VoxelGrid.FaceQuad;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.christmassurvival.block.WinterSculptureBlock.*;

/** Painted blocks and items use the same design-space mesh. Untouched blocks retain vanilla chunk rendering. */
public final class PresetSculptureRenderer implements BlockEntityRenderer<PresetSculptureBlockEntity> {
    private record Key(Motif motif, Part part, boolean ice, Object colors) {}
    private static final LinkedHashMap<Key, Map<RenderType, List<FaceQuad>>> CACHE = new LinkedHashMap<>(64,.75f,true);

    public PresetSculptureRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PresetSculptureBlockEntity be, float tick, PoseStack poses, MultiBufferSource buffers,
                       int light, int overlay) {
        var state = be.getBlockState();
        if (!state.getValue(PAINTED)) return;
        var part = state.getValue(SIZE);
        var facing = state.getValue(FACING);
        boolean ice = ((WinterSculptureBlock)state.getBlock()).isIce();
        var key = new Key(state.getValue(MOTIF), part, ice, PaintPreview.presetColors(be));
        poses.pushPose();
        poses.translate(.5,0,.5);
        poses.mulPose(Axis.YP.rotationDegrees(-90 * PresetSurface.turns(facing)));
        poses.translate(-.5,0,-.5);
        if (part == Part.SMALL) poses.translate(.25,0,.25);
        float scale = (float) PresetSurface.scale(part.size()) * 16;
        poses.scale(scale,scale,scale);
        draw(key, poses, buffers, light, overlay);
        poses.popPose();
    }

    public static boolean painted(ItemStack stack) {
        return stack.getItem() instanceof WinterSculptureItem && stack.has(DataComponents.CUSTOM_DATA);
    }

    public static void renderItem(ItemStack stack, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var item = (WinterSculptureItem)stack.getItem();
        boolean ice = ((WinterSculptureBlock)item.getBlock()).isIce();
        poses.scale(.5f,.5f,.5f);
        draw(new Key(WinterSculptureItem.getMotif(stack), Part.MEDIUM, ice, stack.get(DataComponents.CUSTOM_DATA)),
                poses, buffers, light, overlay);
    }

    private static void draw(Key key, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var mesh = CACHE.computeIfAbsent(key, PresetSculptureRenderer::mesh);
        if (CACHE.size() > 96) CACHE.pollFirstEntry();
        for (var layer : mesh.entrySet()) {
            CarvedVoxelRenderer.draw(layer.getValue(), !key.ice, poses.last(), buffers, light, overlay,
                    layer.getKey(), key.part.size() == Size.LARGE ? 1 : .5f);
        }
    }

    private static RenderType layer(String name, boolean ice) {
        String material = ice ? "ice" : "snow";
        String texture = switch (name) {
            case "mat" -> material;
            case "deep" -> "deep_" + material;
            default -> name;
        };
        var path = ChristmasSurvival.id("textures/block/sculpture_" + texture + ".png");
        return ice ? RenderType.entityTranslucentCull(path) : RenderType.entitySolid(path);
    }

    private static Map<RenderType,List<FaceQuad>> mesh(Key key) {
        PresetPaint paint = key.colors instanceof CustomData data
                ? PresetPaint.read(data.copyTag(), key.motif) : (PresetPaint) key.colors;
        var surface = PresetSurface.of(key.motif);
        var origin = PresetSurface.origin(key.part);
        int extent = key.part.size() == Size.LARGE ? 16 : 32;
        var result = new HashMap<RenderType,List<FaceQuad>>();
        for (var panel : surface.panels()) {
            var face = panel.face();
            var axis = face.getAxis();
            int depth = panel.depth() - axis.choose(origin.getX(), origin.getY(), origin.getZ());
            if (depth < 0 || depth >= extent) continue;
            int u0 = axis == Direction.Axis.X ? origin.getZ() : origin.getX();
            int v0 = axis == Direction.Axis.Y ? origin.getZ() : origin.getY();
            int slice = depth + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
            int endU = Math.min(panel.endU(), u0+extent), endV = Math.min(panel.endV(), v0+extent);
            for (int v = Math.max(panel.v(), v0); v < endV; v++) {
                for (int u = Math.max(panel.u(), u0); u < endU;) {
                    int color = tint(surface, paint, panel.cell(u,v));
                    int stop = u + 1;
                    while (stop < endU && tint(surface, paint, panel.cell(stop,v)) == color) stop++;
                    String material = color == -1 || panel.material().equals("inlay") || panel.material().equals("deep")
                            ? panel.material() : "mat";
                    var list = result.computeIfAbsent(layer(material, key.ice), unused -> new ArrayList<>());
                    int startV = v-v0;
                    if (!list.isEmpty()) {
                        var previous = list.getLast();
                        if (previous.face() == face && previous.slice() == slice && previous.surface() == color
                                && previous.u0() == u-u0 && previous.u1() == stop-u0 && previous.v1() == startV) {
                            startV = list.removeLast().v0();
                        }
                    }
                    list.add(new FaceQuad(face,u-u0,startV,stop-u0,v+1-v0,slice,color));
                    u = stop;
                }
            }
        }
        return result;
    }

    private static int tint(PresetSurface surface, PresetPaint paint, int cell) {
        var pigment = paint.at(surface.slot(cell));
        if (pigment == Pigment.CLEAR) return -1;
        int x = PresetSurface.x(cell), y = PresetSurface.y(cell), z = PresetSurface.z(cell);
        int rgb = pigment == Pigment.STARLIGHT || pigment == Pigment.PEPPERMINT
                ? pigment.rgb(x,y,z) : pigment.rgb(x/2,y/2,z/2);
        return pigment == Pigment.STARLIGHT && rgb == 0xFFDF60 ? rgb | 0x1000000 : rgb;
    }
}
