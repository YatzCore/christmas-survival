package com.christmassurvival.client.almanac;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders live 3x3 crafting recipes pulled straight from the client's RecipeManager,
 * plus Pech / Ice Cellar transformation frames, using the custom parchment sprites
 * from textures/gui/almanac_widgets.png (160x128).
 */
public final class AlmanacRecipeWidget {

    public static final ResourceLocation WIDGETS_TEX = ChristmasSurvival.id("textures/gui/almanac_widgets.png");
    public static final int WIDGETS_W = 160;
    public static final int WIDGETS_H = 128;

    public static final int CRAFT_W = 96;
    public static final int CRAFT_H = 58;
    public static final int PECH_W = 60;
    public static final int PECH_H = 58;

    public interface SlotRegistrar {
        void addSlot(int x, int y, ItemStack stack, String fullItemId);
    }

    private static final Map<String, CraftingRecipe> RECIPE_CACHE = new HashMap<>();
    private static int cachedLevelHash = 0;

    private AlmanacRecipeWidget() {}

    public static void clearCache() {
        RECIPE_CACHE.clear();
        cachedLevelHash = 0;
    }

    private static CraftingRecipe lookupCrafting(String resultItemId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        int lvlHash = System.identityHashCode(mc.level);
        if (lvlHash != cachedLevelHash) {
            RECIPE_CACHE.clear();
            cachedLevelHash = lvlHash;
        }
        if (RECIPE_CACHE.containsKey(resultItemId)) {
            return RECIPE_CACHE.get(resultItemId);
        }
        Item target = resolveItem(resultItemId);
        if (target == Items.AIR) {
            RECIPE_CACHE.put(resultItemId, null);
            return null;
        }
        CraftingRecipe found = null;
        List<RecipeHolder<CraftingRecipe>> all = mc.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (RecipeHolder<CraftingRecipe> holder : all) {
            ItemStack out = holder.value().getResultItem(mc.level.registryAccess());
            if (!out.isEmpty() && out.is(target)) {
                found = holder.value();
                break;
            }
        }
        RECIPE_CACHE.put(resultItemId, found);
        return found;
    }

    public static Item resolveItem(String fullId) {
        ResourceLocation rl = ResourceLocation.tryParse(fullId);
        if (rl == null) return Items.AIR;
        return BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
    }

    /**
     * Renders a parchment 3x3 crafting grid centered horizontally inside [pageX, pageX + pageW].
     */
    public static void renderCrafting(
            GuiGraphics g,
            int pageX, int y, int pageW,
            String resultItemId,
            float animTicks,
            SlotRegistrar registrar
    ) {
        int gx = pageX + (pageW - CRAFT_W) / 2;
        g.blit(WIDGETS_TEX, gx, y, 0, 48, CRAFT_W, CRAFT_H, WIDGETS_W, WIDGETS_H);

        CraftingRecipe recipe = lookupCrafting(resultItemId);
        int cycle = (int) (animTicks / 24.0f);

        if (recipe != null) {
            NonNullList<Ingredient> ingredients = recipe.getIngredients();
            if (recipe instanceof ShapedRecipe shaped) {
                int rw = shaped.getWidth();
                int rh = shaped.getHeight();
                for (int r = 0; r < rh && r < 3; r++) {
                    for (int c = 0; c < rw && c < 3; c++) {
                        int idx = r * rw + c;
                        if (idx >= ingredients.size()) continue;
                        drawIngredient(g, ingredients.get(idx), gx + 3 + c * 18, y + 2 + r * 18, cycle, registrar);
                    }
                }
            } else {
                for (int i = 0; i < ingredients.size() && i < 9; i++) {
                    int r = i / 3;
                    int c = i % 3;
                    drawIngredient(g, ingredients.get(i), gx + 3 + c * 18, y + 2 + r * 18, cycle, registrar);
                }
            }
        }

        // Result slot
        Minecraft mc = Minecraft.getInstance();
        ItemStack outStack;
        if (recipe != null && mc.level != null) {
            outStack = recipe.getResultItem(mc.level.registryAccess()).copy();
        } else {
            outStack = new ItemStack(resolveItem(resultItemId));
        }
        if (!outStack.isEmpty()) {
            int rx = gx + 75;
            int ry = y + 19;
            g.renderItem(outStack, rx, ry);
            if (outStack.getCount() > 1) {
                g.renderItemDecorations(mc.font, outStack, rx, ry);
            }
            registrar.addSlot(rx, ry, outStack, resultItemId);
        }
    }

    /**
     * Renders a parchment Pech/Station 1-input -> 1-output transformation frame.
     */
    public static void renderPechRecipe(
            GuiGraphics g,
            int pageX, int y, int pageW,
            String inputItemId,
            String resultItemId,
            SlotRegistrar registrar
    ) {
        int px = pageX + (pageW - PECH_W) / 2;
        g.blit(WIDGETS_TEX, px, y, 98, 48, PECH_W, PECH_H, WIDGETS_W, WIDGETS_H);

        ItemStack inStack = new ItemStack(resolveItem(inputItemId));
        if (!inStack.isEmpty()) {
            int ix = px + 7;
            int iy = y + 19;
            g.renderItem(inStack, ix, iy);
            registrar.addSlot(ix, iy, inStack, inputItemId);
        }

        ItemStack outStack = new ItemStack(resolveItem(resultItemId));
        if (!outStack.isEmpty()) {
            int ox = px + 37;
            int oy = y + 18;
            g.renderItem(outStack, ox, oy);
            registrar.addSlot(ox, oy, outStack, resultItemId);
        }
    }

    private static void drawIngredient(
            GuiGraphics g,
            Ingredient ing,
            int sx, int sy,
            int cycle,
            SlotRegistrar registrar
    ) {
        if (ing == null || ing.isEmpty()) return;
        ItemStack[] items = ing.getItems();
        if (items.length == 0) return;
        ItemStack stack = items[Math.floorMod(cycle, items.length)];
        if (stack.isEmpty()) return;
        g.renderItem(stack, sx, sy);
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        registrar.addSlot(sx, sy, stack, id.toString());
    }
}
