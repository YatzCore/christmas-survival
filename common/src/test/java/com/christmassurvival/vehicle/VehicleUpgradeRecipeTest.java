package com.christmassurvival.vehicle;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.christmassurvival.wearable.ModDataComponents;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Crafting a sled into a sleigh (or a sleigh into a chest sleigh) keeps its dye, Sled Bells and name. */
class VehicleUpgradeRecipeTest {
    private static DataComponentType<Boolean> bells;
    private static List<DataComponentType<?>> types;
    // a stand-in vehicle: mod items can't be created in a unit test (the registries are frozen)
    private static final Predicate<ItemStack> VEHICLE = s -> s.is(Items.MINECART);

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (ModDataComponents.SLED_BELLS == null) {
            DataComponentType<Boolean> type = ModDataComponents.createSledBells();
            ModDataComponents.SLED_BELLS = () -> type;
        }
        bells = ModDataComponents.SLED_BELLS.get();
        types = List.of(DataComponents.DYED_COLOR, bells, DataComponents.CUSTOM_NAME);
    }

    private static ItemStack decoratedVehicle() {
        ItemStack v = new ItemStack(Items.MINECART);
        v.set(DataComponents.DYED_COLOR, new DyedItemColor(0x2E7D32, true));
        v.set(bells, true);
        v.set(DataComponents.CUSTOM_NAME, Component.literal("Dasher"));
        return v;
    }

    @Test
    void theCarriedComponentsAreDyeBellsAndName() {
        assertEquals(types, VehicleUpgrade.carried());
    }

    @Test
    void dyeBellsAndNameCarryFromTheVehicleToTheResult() {
        List<ItemStack> grid = List.of(new ItemStack(Items.OAK_PLANKS), decoratedVehicle(), new ItemStack(Items.CHEST));
        ItemStack out = VehicleUpgrade.carryOver(grid, new ItemStack(Items.CHEST_MINECART), VEHICLE, types);
        assertEquals(Items.CHEST_MINECART, out.getItem());
        assertEquals(new DyedItemColor(0x2E7D32, true), out.get(DataComponents.DYED_COLOR));
        assertEquals(Boolean.TRUE, out.get(bells));
        assertEquals(Component.literal("Dasher"), out.get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void nothingElseCarries() {
        ItemStack v = decoratedVehicle();
        v.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        ItemStack out = VehicleUpgrade.carryOver(List.of(v), new ItemStack(Items.CHEST_MINECART), VEHICLE, types);
        assertFalse(out.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        assertEquals(3, out.getComponentsPatch().size());
    }

    @Test
    void aPlainVehicleGivesAPlainResult() {
        ItemStack out = VehicleUpgrade.carryOver(List.of(new ItemStack(Items.MINECART)), new ItemStack(Items.CHEST_MINECART), VEHICLE, types);
        assertTrue(out.getComponentsPatch().isEmpty());
    }

    @Test
    void onlyTheVehicleIsCopiedFrom() {
        ItemStack dyedHelmet = new ItemStack(Items.LEATHER_HELMET);
        dyedHelmet.set(DataComponents.DYED_COLOR, new DyedItemColor(0xFF0000, true));
        List<ItemStack> grid = List.of(dyedHelmet, ItemStack.EMPTY, new ItemStack(Items.MINECART));
        ItemStack out = VehicleUpgrade.carryOver(grid, new ItemStack(Items.CHEST_MINECART), VEHICLE, types);
        assertFalse(out.has(DataComponents.DYED_COLOR));
    }

    // ---- the serializers read the real recipe files (mod items swapped for vanilla ones) ---------------------

    private static String recipeJson(String name) throws Exception {
        return Files.readString(Path.of("src/main/resources/data/christmassurvival/recipe/" + name + ".json"))
                .replace("christmassurvival:sled", "minecraft:minecart")
                .replace("christmassurvival:chest_sleigh", "minecraft:hopper_minecart")
                .replace("christmassurvival:sleigh", "minecraft:chest_minecart")
                .replace("\"tag\": \"minecraft:planks\"", "\"item\": \"minecraft:oak_planks\"");
    }

    private static RegistryFriendlyByteBuf buffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    @Test
    void theSleighRecipeParsesMatchesAndSyncs() throws Exception {
        String json = recipeJson("sleigh");
        assertTrue(json.contains("\"christmassurvival:vehicle_upgrade_shaped\""));
        VehicleUpgradeShapedRecipe r = VehicleUpgradeShapedRecipe.Serializer.CODEC.codec()
                .parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
        // "transportation" is not a crafting-book category: the codec falls back to misc, as vanilla's does
        assertEquals(CraftingBookCategory.MISC, r.category());
        assertEquals(Items.CHEST_MINECART, r.getResultItem(null).getItem());
        ItemStack g = new ItemStack(Items.GOLD_INGOT), p = new ItemStack(Items.OAK_PLANKS), i = new ItemStack(Items.IRON_INGOT);
        List<ItemStack> grid = List.of(g, ItemStack.EMPTY, g, p, new ItemStack(Items.MINECART), p, i, i, i);
        assertTrue(r.matches(CraftingInput.of(3, 3, grid), null));

        RegistryFriendlyByteBuf buf = buffer();
        VehicleUpgradeShapedRecipe.Serializer.STREAM_CODEC.encode(buf, r);
        VehicleUpgradeShapedRecipe back = VehicleUpgradeShapedRecipe.Serializer.STREAM_CODEC.decode(buf);
        assertEquals(r.category(), back.category());
        assertEquals(3, back.getWidth());
        assertEquals(3, back.getHeight());
        assertEquals(Items.CHEST_MINECART, back.getResultItem(null).getItem());
        assertTrue(back.matches(CraftingInput.of(3, 3, grid), null));
    }

    @Test
    void theChestSleighRecipeParsesMatchesAndSyncs() throws Exception {
        String json = recipeJson("chest_sleigh");
        assertTrue(json.contains("\"christmassurvival:vehicle_upgrade_shapeless\""));
        VehicleUpgradeShapelessRecipe r = VehicleUpgradeShapelessRecipe.Serializer.CODEC.codec()
                .parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
        assertEquals(CraftingBookCategory.MISC, r.category());
        assertEquals(Items.HOPPER_MINECART, r.getResultItem(null).getItem());
        List<ItemStack> grid = List.of(new ItemStack(Items.CHEST), new ItemStack(Items.CHEST_MINECART));
        assertTrue(r.matches(CraftingInput.of(2, 1, grid), null));

        RegistryFriendlyByteBuf buf = buffer();
        VehicleUpgradeShapelessRecipe.Serializer.STREAM_CODEC.encode(buf, r);
        VehicleUpgradeShapelessRecipe back = VehicleUpgradeShapelessRecipe.Serializer.STREAM_CODEC.decode(buf);
        assertEquals(r.category(), back.category());
        assertEquals(2, back.getIngredients().size());
        assertEquals(Items.HOPPER_MINECART, back.getResultItem(null).getItem());
        assertTrue(back.matches(CraftingInput.of(2, 1, grid), null));
    }
}
