package com.christmassurvival.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/** A shaped recipe that keeps the vehicle's dye, bells and name ({@link VehicleUpgrade}). Same JSON as vanilla's. */
public class VehicleUpgradeShapedRecipe extends ShapedRecipe {
    // vanilla's fields are package-private: keep our own copies for the codecs
    private final String group;
    private final CraftingBookCategory category;
    private final ShapedRecipePattern pattern;
    private final ItemStack result;
    private final boolean showNotification;

    public VehicleUpgradeShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result,
                                      boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        this.group = group;
        this.category = category;
        this.pattern = pattern;
        this.result = result;
        this.showNotification = showNotification;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return VehicleUpgrade.carryOver(input.items(), super.assemble(input, registries), VehicleUpgrade::isVehicle,
                VehicleUpgrade.carried());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModVehicles.UPGRADE_SHAPED.get();
    }

    public static class Serializer implements RecipeSerializer<VehicleUpgradeShapedRecipe> {
        public static final MapCodec<VehicleUpgradeShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(r -> r.category),
                ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(r -> r.showNotification)
        ).apply(i, VehicleUpgradeShapedRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, VehicleUpgradeShapedRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<VehicleUpgradeShapedRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, VehicleUpgradeShapedRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static VehicleUpgradeShapedRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
            String group = buf.readUtf();
            CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
            ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buf);
            ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
            boolean show = buf.readBoolean();
            return new VehicleUpgradeShapedRecipe(group, category, pattern, result, show);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buf, VehicleUpgradeShapedRecipe r) {
            buf.writeUtf(r.group);
            buf.writeEnum(r.category);
            ShapedRecipePattern.STREAM_CODEC.encode(buf, r.pattern);
            ItemStack.STREAM_CODEC.encode(buf, r.result);
            buf.writeBoolean(r.showNotification);
        }
    }
}
