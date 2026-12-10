package com.christmassurvival.compat.jei;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.gift.GiftPayload;
import com.christmassurvival.gift.GiftWrapStyle;
import com.christmassurvival.gift.PlayerGiftBoxItem;
import com.christmassurvival.gift.WrapGiftRecipe;
import com.christmassurvival.gift.WrappingPaperItem;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.vehicle.ModVehicles;
import com.christmassurvival.wearable.LightStrungRecipe;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.PinTrinketRecipe;
import com.christmassurvival.wearable.PinnedTrinkets;
import com.christmassurvival.wearable.StencilItem;
import com.christmassurvival.wearable.StencilPattern;
import com.christmassurvival.wearable.SweaterPattern;
import com.christmassurvival.wearable.SweaterPatternRecipe;
import com.christmassurvival.wearable.TrinketItem;
import com.christmassurvival.wearable.TrinketPinning;
import com.christmassurvival.wearable.UnpinTrinketRecipe;
import com.christmassurvival.wearable.WearableItem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.IExtendableCraftingRecipeCategory;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Registers JEI crafting category extensions for Christmas Survival's custom/special crafting recipes
 * plus display recipes for all dyeable mod gear, vehicles, and tents.
 */
public final class SpecialCraftingExtensions {
    private SpecialCraftingExtensions() {}

    public static void registerExtensions(IExtendableCraftingRecipeCategory crafting) {
        crafting.addExtension(WrapGiftRecipe.class, new WrapGiftExtension());
        crafting.addExtension(LightStrungRecipe.class, new LightStrungExtension());
        crafting.addExtension(SweaterPatternRecipe.class, new SweaterPatternExtension());
        crafting.addExtension(PinTrinketRecipe.class, new PinTrinketExtension());
        crafting.addExtension(UnpinTrinketRecipe.class, new UnpinTrinketExtension());
    }

    public static List<RecipeHolder<CraftingRecipe>> buildDyeableRecipes() {
        List<ItemStack> dyes = new ArrayList<>();
        for (DyeColor color : DyeColor.values()) {
            dyes.add(new ItemStack(DyeItem.byColor(color)));
        }
        Ingredient anyDye = Ingredient.of(dyes.stream());

        record DyeEntry(String id, Item item, int previewRgb) {}
        List<DyeEntry> targets = List.of(
                new DyeEntry("ice_fishing_tent", ModItems.ICE_FISHING_TENT.get(), 0x2F6B4E),
                new DyeEntry("ugly_sweater", ModWearables.UGLY_SWEATER.get(), 0x2E6F40),
                new DyeEntry("knit_scarf", ModWearables.KNIT_SCARF.get(), 0xB3312C),
                new DyeEntry("mittens", ModWearables.MITTENS.get(), 0x3C6E9C),
                new DyeEntry("jingle_collar", ModWearables.JINGLE_COLLAR.get(), 0x3C8527),
                new DyeEntry("sled", ModVehicles.SLED_ITEM.get(), 0x3C6E9C),
                new DyeEntry("sleigh", ModVehicles.SLEIGH_ITEM.get(), 0xB3312C),
                new DyeEntry("chest_sleigh", ModVehicles.CHEST_SLEIGH_ITEM.get(), 0x8F6B2E),
                new DyeEntry("dog_winter_parka", ModWearables.DOG_WINTER_PARKA.get(), 0xB3312C),
                new DyeEntry("dog_husky_vest", ModWearables.DOG_HUSKY_VEST.get(), 0x3C8527),
                new DyeEntry("cat_knit_sweater", ModWearables.CAT_KNIT_SWEATER.get(), 0x3C6E9C)
        );

        List<RecipeHolder<CraftingRecipe>> out = new ArrayList<>();
        for (DyeEntry e : targets) {
            ItemStack result = new ItemStack(e.item());
            result.set(DataComponents.DYED_COLOR, new DyedItemColor(e.previewRgb(), true));
            NonNullList<Ingredient> ings = NonNullList.of(Ingredient.EMPTY, Ingredient.of(e.item()), anyDye);
            ShapelessRecipe recipe = new ShapelessRecipe("christmassurvival.dyeing", CraftingBookCategory.MISC, result, ings);
            out.add(new RecipeHolder<>(ChristmasSurvival.id("jei_dye_" + e.id()), recipe));
        }
        return out;
    }

    private static final class WrapGiftExtension implements ICraftingCategoryExtension<WrapGiftRecipe> {
        @Override
        public void setRecipe(RecipeHolder<WrapGiftRecipe> holder, IRecipeLayoutBuilder builder,
                              ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            List<Item> boxes = List.of(
                    ModItems.PAPER_GIFT_BOX.get(),
                    ModItems.WOODEN_GIFT_BOX.get(),
                    ModItems.IRON_GIFT_BOX.get(),
                    ModItems.REINFORCED_GIFT_BOX.get()
            );
            List<WrappingPaperItem> papers = List.of(
                    ModItems.RED_WRAPPING_PAPER.get(),
                    ModItems.GREEN_WRAPPING_PAPER.get(),
                    ModItems.BLUE_WRAPPING_PAPER.get(),
                    ModItems.GOLD_WRAPPING_PAPER.get()
            );

            List<ItemStack> inBoxes = new ArrayList<>();
            List<ItemStack> inPapers = new ArrayList<>();
            List<ItemStack> outputs = new ArrayList<>();
            for (Item box : boxes) {
                for (WrappingPaperItem paper : papers) {
                    ItemStack inBox = new ItemStack(box);
                    PlayerGiftBoxItem.setPayload(inBox, new GiftPayload(
                            true, GiftPayload.PayloadKind.ITEMS, List.of(), Optional.empty(), "", false, "",
                            Optional.empty(), Optional.empty(), "", "", "", GiftWrapStyle.NONE));
                    ItemStack outBox = inBox.copy();
                    PlayerGiftBoxItem.setPayload(outBox, PlayerGiftBoxItem.getPayload(outBox).withWrapStyle(paper.getWrapStyle()));
                    inBoxes.add(inBox);
                    inPapers.add(new ItemStack(paper));
                    outputs.add(outBox);
                }
            }

            List<IRecipeSlotBuilder> inSlots = gridHelper.createAndSetInputs(
                    builder, VanillaTypes.ITEM_STACK, List.of(inBoxes, inPapers), 0, 0);
            IRecipeSlotBuilder outSlot = gridHelper.createAndSetOutputs(builder, VanillaTypes.ITEM_STACK, outputs);
            builder.createFocusLink(inSlots.get(0), inSlots.get(1), outSlot);
        }
    }

    private static final class LightStrungExtension implements ICraftingCategoryExtension<LightStrungRecipe> {
        @Override
        public void setRecipe(RecipeHolder<LightStrungRecipe> holder, IRecipeLayoutBuilder builder,
                              ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            List<ItemStack> wearables = new ArrayList<>();
            List<ItemStack> lights = new ArrayList<>();
            List<ItemStack> outputs = new ArrayList<>();
            ItemStack lightStack = new ItemStack(ModItems.CHRISTMAS_LIGHTS.get());

            for (ModWearables.Ref<?> ref : ModWearables.ALL) {
                Item item = ref.get();
                boolean eligible = (item instanceof WearableItem w && w.getType() == ArmorItem.Type.CHESTPLATE)
                        || (item instanceof com.christmassurvival.wearable.PetGearItem pg && pg.getKind().isCostume());
                if (!eligible) continue;
                ItemStack base = new ItemStack(item);
                ItemStack strung = base.copy();
                if (ModDataComponents.LIGHT_STRUNG != null) {
                    strung.set(ModDataComponents.LIGHT_STRUNG.get(), true);
                }
                wearables.add(base);
                lights.add(lightStack.copy());
                outputs.add(strung);
            }

            List<IRecipeSlotBuilder> inSlots = gridHelper.createAndSetInputs(
                    builder, VanillaTypes.ITEM_STACK, List.of(wearables, lights), 0, 0);
            IRecipeSlotBuilder outSlot = gridHelper.createAndSetOutputs(builder, VanillaTypes.ITEM_STACK, outputs);
            builder.createFocusLink(inSlots.get(0), outSlot);
        }
    }

    private static final class SweaterPatternExtension implements ICraftingCategoryExtension<SweaterPatternRecipe> {
        @Override
        public void setRecipe(RecipeHolder<SweaterPatternRecipe> holder, IRecipeLayoutBuilder builder,
                              ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            ItemStack baseSweater = new ItemStack(ModWearables.UGLY_SWEATER.get());
            List<DyeColor> previewDyes = List.of(DyeColor.WHITE, DyeColor.RED, DyeColor.LIME, DyeColor.LIGHT_BLUE, DyeColor.YELLOW);

            List<ItemStack> inSweaters = new ArrayList<>();
            List<ItemStack> inStencils = new ArrayList<>();
            List<ItemStack> inDyes = new ArrayList<>();
            List<ItemStack> outputs = new ArrayList<>();

            for (StencilPattern pattern : StencilPattern.values()) {
                StencilItem stencil = ModWearables.stencilFor(pattern);
                for (DyeColor color : previewDyes) {
                    ItemStack out = baseSweater.copy();
                    if (ModDataComponents.SWEATER_PATTERN != null) {
                        out.set(ModDataComponents.SWEATER_PATTERN.get(), SweaterPattern.EMPTY.withLayer(pattern, color));
                    }
                    inSweaters.add(baseSweater.copy());
                    inStencils.add(new ItemStack(stencil));
                    inDyes.add(new ItemStack(DyeItem.byColor(color)));
                    outputs.add(out);
                }
            }

            List<IRecipeSlotBuilder> inSlots = gridHelper.createAndSetInputs(
                    builder, VanillaTypes.ITEM_STACK, List.of(inSweaters, inStencils, inDyes), 0, 0);
            IRecipeSlotBuilder outSlot = gridHelper.createAndSetOutputs(builder, VanillaTypes.ITEM_STACK, outputs);
            builder.createFocusLink(inSlots.get(1), inSlots.get(2), outSlot);
        }
    }

    private static final class PinTrinketExtension implements ICraftingCategoryExtension<PinTrinketRecipe> {
        @Override
        public void setRecipe(RecipeHolder<PinTrinketRecipe> holder, IRecipeLayoutBuilder builder,
                              ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            List<ItemStack> armors = new ArrayList<>();
            List<ItemStack> trinkets = new ArrayList<>();
            for (ModWearables.Ref<?> ref : ModWearables.ALL) {
                Item item = ref.get();
                if (item instanceof WearableItem) armors.add(new ItemStack(item));
                else if (item instanceof TrinketItem) trinkets.add(new ItemStack(item));
            }

            List<ItemStack> pairedArmors = new ArrayList<>();
            List<ItemStack> pairedTrinkets = new ArrayList<>();
            List<ItemStack> outputs = new ArrayList<>();
            for (ItemStack armor : armors) {
                EquipmentSlot eq = armor.getItem() instanceof WearableItem w ? w.getType().getSlot() : null;
                if (eq == null) continue;
                for (ItemStack trinket : trinkets) {
                    TrinketItem tItem = (TrinketItem) trinket.getItem();
                    if (!tItem.getSlot().canPinOnto(eq)) continue;
                    TrinketPinning.PinResult res = TrinketPinning.pin(PinnedTrinkets.EMPTY, eq, tItem.getSlot(), trinket);
                    if (res == null) continue;
                    ItemStack out = armor.copy();
                    TrinketPinning.store(out, res.pins());
                    pairedArmors.add(armor.copy());
                    pairedTrinkets.add(trinket.copy());
                    outputs.add(out);
                }
            }

            List<IRecipeSlotBuilder> inSlots = gridHelper.createAndSetInputs(
                    builder, VanillaTypes.ITEM_STACK, List.of(pairedArmors, pairedTrinkets), 0, 0);
            IRecipeSlotBuilder outSlot = gridHelper.createAndSetOutputs(builder, VanillaTypes.ITEM_STACK, outputs);
            builder.createFocusLink(inSlots.get(0), inSlots.get(1), outSlot);
        }
    }

    private static final class UnpinTrinketExtension implements ICraftingCategoryExtension<UnpinTrinketRecipe> {
        @Override
        public void setRecipe(RecipeHolder<UnpinTrinketRecipe> holder, IRecipeLayoutBuilder builder,
                              ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            ItemStack clean = new ItemStack(ModWearables.SANTA_COAT.get());
            ItemStack pinItem = new ItemStack(ModWearables.KNIT_SCARF.get());
            ItemStack pinned = clean.copy();
            TrinketPinning.PinResult res = TrinketPinning.pin(
                    PinnedTrinkets.EMPTY, EquipmentSlot.CHEST,
                    ModWearables.KNIT_SCARF.get().getSlot(), pinItem);
            if (res != null) {
                TrinketPinning.store(pinned, res.pins());
            }
            List<IRecipeSlotBuilder> inSlots = gridHelper.createAndSetInputs(
                    builder, VanillaTypes.ITEM_STACK, List.of(List.of(pinned)), 0, 0);
            IRecipeSlotBuilder outSlot = gridHelper.createAndSetOutputs(builder, VanillaTypes.ITEM_STACK, List.of(clean));
            builder.createFocusLink(inSlots.get(0), outSlot);
        }
    }
}
