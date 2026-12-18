package com.christmassurvival.sculpt;

import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Pure recipe & preset catalog for the Simple Mode Sculpting GUI (Ice Chisel & Snow Chisel).
 */
public final class SculptingRecipes {
    public enum Material {
        ICE,
        SNOW
    }

    public enum Motif implements StringRepresentable {
        SNOWFLAKE("snowflake", 0),
        SWAN("swan", 1),
        BEAR("bear", 2),
        REINDEER("reindeer", 3),
        DED_MOROZ("ded_moroz", 4),
        OWL("owl", 5),
        FOX("fox", 6),
        HARE("hare", 7),
        PENGUIN("penguin", 8),
        SNOWMAN("snowman", 9),
        FIR("fir", 10),
        GIFT("gift", 11),
        SLEIGH("sleigh", 12),
        COTTAGE("cottage", 13),
        GINGERBREAD("gingerbread", 14);

        public final String id;
        public final int modelIndex;

        Motif(String id, int modelIndex) {
            this.id = id;
            this.modelIndex = modelIndex;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public static Motif byId(String id) {
            for (Motif m : values()) {
                if (m.id.equals(id)) return m;
            }
            return SNOWFLAKE;
        }
    }

    // Medium keeps the original stack components and recipe indices.
    public enum Size {
        MEDIUM("medium"), SMALL("small"), LARGE("large");

        public final String id;

        Size(String id) {
            this.id = id;
        }

        public int cost(int base) {
            return switch (this) {
                case SMALL -> (base + 1) / 2;
                case MEDIUM -> base;
                case LARGE -> 4 * base;
            };
        }
    }

    public record Entry(String id, Material material, int cost, Supplier<ItemStack> result, String labelKey,
                        Size size, int pattern) {
        public boolean lantern() {
            return id.equals("carved_ice_lantern");
        }
    }

    public static final List<Entry> ALL = buildCatalog();

    private SculptingRecipes() {}

    private static List<Entry> buildCatalog() {
        List<Entry> list = new ArrayList<>();
        list.add(new Entry("carved_ice_lantern", Material.ICE, 1,
                () -> new ItemStack(ModItems.CARVED_ICE_LANTERN.get()),
                "block.christmassurvival.carved_ice_lantern", Size.MEDIUM, 0));
        for (Size size : Size.values()) {
            for (Material material : Material.values()) {
                boolean ice = material == Material.ICE;
                for (Motif m : Motif.values()) {
                    String key = (ice ? "ice_" : "snow_") + m.id;
                    list.add(new Entry(size == Size.MEDIUM ? key : key + "_" + size.id, material,
                            size.cost(motifCost(m)), () -> sculptureStack(ice, m, size),
                            "sculpture.christmassurvival." + key, size, m.modelIndex + (ice ? 1 : 0)));
                }
            }
        }
        return List.copyOf(list);
    }

    public static int motifCost(Motif motif) {
        return switch (motif) {
            case SNOWFLAKE, SWAN, GIFT, GINGERBREAD, HARE, PENGUIN -> 2;
            case BEAR, REINDEER, FOX, OWL, SNOWMAN, FIR -> 3;
            case DED_MOROZ, SLEIGH, COTTAGE -> 4;
        };
    }

    public static ItemStack sculptureStack(boolean ice, Motif motif) {
        return sculptureStack(ice, motif, Size.MEDIUM);
    }

    public static ItemStack sculptureStack(boolean ice, Motif motif, Size size) {
        Item item = ice
                ? (ModItems.ICE_SCULPTURE != null ? ModItems.ICE_SCULPTURE.get() : null)
                : (ModItems.SNOW_SCULPTURE != null ? ModItems.SNOW_SCULPTURE.get() : null);
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        var props = BlockItemStateProperties.EMPTY.with(WinterSculptureBlock.MOTIF, motif);
        if (size != Size.MEDIUM) props = props.with(WinterSculptureBlock.SIZE, WinterSculptureBlock.Part.base(size));
        stack.set(DataComponents.BLOCK_STATE, props);
        return stack;
    }

    public static List<Entry> forMaterial(Material material) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ALL) {
            if (e.material == material) out.add(e);
        }
        return out;
    }

    public static boolean acceptsMaterial(Material material, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (material == Material.ICE) {
            return stack.is(Items.ICE)
                    || stack.is(Items.PACKED_ICE)
                    || stack.is(Items.BLUE_ICE)
                    || (ModBlocks.LAKE_ICE != null && stack.is(ModBlocks.LAKE_ICE.get().asItem()))
                    || (ModBlocks.GORKA_ICE != null && stack.is(ModBlocks.GORKA_ICE.get().asItem()));
        }
        return stack.is(Items.SNOW_BLOCK);
    }
}
