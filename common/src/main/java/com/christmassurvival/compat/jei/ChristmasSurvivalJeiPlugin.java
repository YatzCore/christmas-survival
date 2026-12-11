package com.christmassurvival.compat.jei;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.client.PechScreen;
import com.christmassurvival.fishing.WinterFishSpecies;
import com.christmassurvival.food.PechRecipe;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModRecipeTypes;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WetClothes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared multi-loader JEI plugin exposing all Russian Stove (Pech) baking/drying recipes,
 * Samovar brewing, Winter Ice Fishing catches, special crafting extensions, dyeable gear,
 * and survival source descriptions for non-crafted world/boss/loot items.
 */
public class ChristmasSurvivalJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ChristmasSurvival.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new PechBakingCategory(gui),
                new PechNicheDryingCategory(gui),
                new SamovarBrewingCategory(gui),
                new IceFishingCategory(gui)
        );
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        SpecialCraftingExtensions.registerExtensions(registration.getCraftingCategory());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && ModRecipeTypes.PECH != null) {
            List<RecipeHolder<PechRecipe>> pechRecipes = mc.level.getRecipeManager()
                    .getAllRecipesFor(ModRecipeTypes.PECH.get());
            registration.addRecipes(PechBakingCategory.TYPE, pechRecipes);
        }

        // Pech Niche Drying (pechurki)
        List<PechNicheDryingCategory.NicheDryingRecipe> drying = new ArrayList<>();
        ItemStack driedOut = new ItemStack(ModItems.DRIED_FRUIT.get());
        drying.add(new PechNicheDryingCategory.NicheDryingRecipe(new ItemStack(Items.APPLE), driedOut.copy(), 800));
        drying.add(new PechNicheDryingCategory.NicheDryingRecipe(new ItemStack(Items.SWEET_BERRIES), driedOut.copy(), 800));
        drying.add(new PechNicheDryingCategory.NicheDryingRecipe(new ItemStack(Items.GLOW_BERRIES), driedOut.copy(), 800));
        ItemStack wetValenki = new ItemStack(ModWearables.VALENKI.get());
        WetClothes.setWet(wetValenki, true);
        drying.add(new PechNicheDryingCategory.NicheDryingRecipe(wetValenki, new ItemStack(ModWearables.VALENKI.get()), 600));
        ItemStack wetMittens = new ItemStack(ModWearables.MITTENS.get());
        WetClothes.setWet(wetMittens, true);
        drying.add(new PechNicheDryingCategory.NicheDryingRecipe(wetMittens, new ItemStack(ModWearables.MITTENS.get()), 600));
        for (WinterFishSpecies sp : WinterFishSpecies.values()) {
            ItemStack rawFish = new ItemStack(sp.toItem());
            drying.add(new PechNicheDryingCategory.NicheDryingRecipe(
                    rawFish,
                    com.christmassurvival.fishing.CookedWinterFishItem.fromRawFish(rawFish, true),
                    com.christmassurvival.block.PechBlockEntity.DRY_FISH));
        }
        registration.addRecipes(PechNicheDryingCategory.TYPE, drying);

        // Samovar Tea Brewing
        List<ItemStack> samovarFuels = List.of(
                new ItemStack(Items.COAL),
                new ItemStack(Items.CHARCOAL),
                new ItemStack(ModItems.CURSED_COAL.get())
        );
        registration.addRecipes(SamovarBrewingCategory.TYPE, List.of(
                new SamovarBrewingCategory.SamovarRecipe(
                        List.of(new ItemStack(Items.WATER_BUCKET)),
                        samovarFuels,
                        List.of(new ItemStack(ModItems.CERAMIC_MUG.get())),
                        new ItemStack(ModItems.SAMOVAR_TEA.get())
                )
        ));

        // Winter Ice Fishing (all 5 cold-water species)
        List<ItemStack> fishingGear = List.of(
                new ItemStack(ModItems.ICE_FISHING_ROD.get()),
                new ItemStack(ModItems.TIP_UP.get())
        );
        List<ItemStack> iceSurfaces = List.of(
                new ItemStack(ModItems.GORKA_ICE.get()),
                new ItemStack(Blocks.ICE)
        );
        // The rod's lure decides the fish (a baited Tip-Up with live fish is the other way to a pike).
        List<ItemStack> perchBaits = List.of(new ItemStack(ModItems.MORMYSHKA.get()), new ItemStack(ModItems.BLESNA.get()));
        List<ItemStack> smeltBaits = List.of(new ItemStack(ModItems.MORMYSHKA.get()));
        List<ItemStack> predatorBaits = List.of(new ItemStack(ModItems.BLESNA.get()), new ItemStack(ModItems.FROST_SMELT.get()));
        List<ItemStack> burbotBaits = List.of(new ItemStack(ModItems.STUKALKA.get()));
        List<ItemStack> sturgeonBaits = List.of(new ItemStack(ModItems.STUKALKA.get()));

        registration.addRecipes(IceFishingCategory.TYPE, List.of(
                new IceFishingCategory.IceFishingRecipe(fishingGear, perchBaits, iceSurfaces,
                        new ItemStack(WinterFishSpecies.PERCH.toItem()),
                        Component.translatable("jei.christmassurvival.fishing.perch")),
                new IceFishingCategory.IceFishingRecipe(fishingGear, smeltBaits, iceSurfaces,
                        new ItemStack(WinterFishSpecies.FROST_SMELT.toItem()),
                        Component.translatable("jei.christmassurvival.fishing.frost_smelt")),
                new IceFishingCategory.IceFishingRecipe(fishingGear, predatorBaits, iceSurfaces,
                        new ItemStack(WinterFishSpecies.PIKE.toItem()),
                        Component.translatable("jei.christmassurvival.fishing.pike")),
                new IceFishingCategory.IceFishingRecipe(fishingGear, burbotBaits, iceSurfaces,
                        new ItemStack(WinterFishSpecies.BURBOT.toItem()),
                        Component.translatable("jei.christmassurvival.fishing.burbot")),
                new IceFishingCategory.IceFishingRecipe(fishingGear, sturgeonBaits, iceSurfaces,
                        new ItemStack(WinterFishSpecies.STURGEON.toItem()),
                        Component.translatable("jei.christmassurvival.fishing.sturgeon"))
        ));

        // Dyeable mod items -> standard crafting table recipes
        registration.addRecipes(RecipeTypes.CRAFTING, SpecialCraftingExtensions.buildDyeableRecipes());

        // Survival source info for non-crafted world/boss/loot items
        addInfo(registration, ModItems.ICICLE.get(), "jei.christmassurvival.info.icicle");
        addInfo(registration, ModItems.ICICLE_SWORD.get(), "jei.christmassurvival.info.icicle_sword");
        addInfo(registration, ModItems.CURSED_COAL.get(), "jei.christmassurvival.info.cursed_coal");
        addInfo(registration, ModWearables.KRAMPUS_FUR.get(), "jei.christmassurvival.info.krampus_drop");
        addInfo(registration, ModItems.KRAMPUS_HORN.get(), "jei.christmassurvival.info.krampus_drop");
        addInfo(registration, ModItems.POSOKH.get(), "jei.christmassurvival.info.posokh");
        addInfo(registration, ModItems.CHESTNUT.get(), "jei.christmassurvival.info.chestnut");
        addInfo(registration, ModItems.FESTIVE_SAPLING.get(), "jei.christmassurvival.info.festive_sapling");
        addInfo(registration, ModItems.CHRISTMAS_TREE.get(), "jei.christmassurvival.info.christmas_tree");
        addInfo(registration, ModItems.CANDY_CANE.get(), "jei.christmassurvival.info.festive_loot");
        addInfo(registration, ModItems.CLEMENTINE.get(), "jei.christmassurvival.info.clementine");
        addInfo(registration, ModWearables.RUDOLPH_NOSE.get(), "jei.christmassurvival.info.rudolph_nose");
        addInfo(registration, ModItems.GIFT_BOX.get(), "jei.christmassurvival.info.gift_box");
    }

    private static void addInfo(IRecipeRegistration registration, ItemLike item, String langKey) {
        registration.addIngredientInfo(item, Component.translatable(langKey));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.PECH.get(),
                PechBakingCategory.TYPE, PechNicheDryingCategory.TYPE, RecipeTypes.SMOKING);
        registration.addRecipeCatalyst(ModItems.SAMOVAR.get(), SamovarBrewingCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.ICE_FISHING_ROD.get(), IceFishingCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.TIP_UP.get(), IceFishingCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.ICE_AUGER.get(), IceFishingCategory.TYPE);
    }

    public static final int PECH_RECIPE_CLICK_X = 52;
    public static final int PECH_RECIPE_CLICK_Y = 19;
    public static final int PECH_RECIPE_CLICK_W = 72;
    public static final int PECH_RECIPE_CLICK_H = 11;

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // Upper oven arch above the 4 baking pots: avoids colliding with the hearth fuel tooltip at y=50
        registration.addRecipeClickArea(PechScreen.class,
                PECH_RECIPE_CLICK_X, PECH_RECIPE_CLICK_Y, PECH_RECIPE_CLICK_W, PECH_RECIPE_CLICK_H,
                PechBakingCategory.TYPE, PechNicheDryingCategory.TYPE, RecipeTypes.SMOKING);
    }
}
