package com.christmassurvival.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** A shapeless recipe that keeps the vehicle's dye, bells and name ({@link VehicleUpgrade}). Same JSON as vanilla's. */
public class VehicleUpgradeShapelessRecipe extends ShapelessRecipe {
    // vanilla's fields are package-private: keep our own copies for the codecs
    private final String group;
    private final CraftingBookCategory category;
    private final ItemStack result;
    private final NonNullList<Ingredient> ingredients;

    public VehicleUpgradeShapelessRecipe(String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(group, category, result, ingredients);
        this.group = group;
        this.category = category;
        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return VehicleUpgrade.carryOver(input.items(), super.assemble(input, registries), VehicleUpgrade::isVehicle,
                VehicleUpgrade.carried());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModVehicles.UPGRADE_SHAPELESS.get();
    }

    public static class Serializer implements RecipeSerializer<VehicleUpgradeShapelessRecipe> {
        public static final MapCodec<VehicleUpgradeShapelessRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(r -> r.category),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").flatXmap(list -> {
                    Ingredient[] ings = list.stream().filter(ing -> !ing.isEmpty()).toArray(Ingredient[]::new);
                    if (ings.length == 0) return DataResult.<NonNullList<Ingredient>>error(() -> "No ingredients for shapeless recipe");
                    if (ings.length > 9) return DataResult.<NonNullList<Ingredient>>error(() -> "Too many ingredients for shapeless recipe");
                    return DataResult.success(NonNullList.of(Ingredient.EMPTY, ings));
                }, DataResult::success).forGetter(r -> r.ingredients)
        ).apply(i, VehicleUpgradeShapelessRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, VehicleUpgradeShapelessRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<VehicleUpgradeShapelessRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, VehicleUpgradeShapelessRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static VehicleUpgradeShapelessRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
            String group = buf.readUtf();
            CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
            int n = buf.readVarInt();
            NonNullList<Ingredient> ingredients = NonNullList.withSize(n, Ingredient.EMPTY);
            ingredients.replaceAll(ing -> Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
            ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
            return new VehicleUpgradeShapelessRecipe(group, category, result, ingredients);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buf, VehicleUpgradeShapelessRecipe r) {
            buf.writeUtf(r.group);
            buf.writeEnum(r.category);
            buf.writeVarInt(r.ingredients.size());
            for (Ingredient ing : r.ingredients) Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
            ItemStack.STREAM_CODEC.encode(buf, r.result);
        }
    }
}
