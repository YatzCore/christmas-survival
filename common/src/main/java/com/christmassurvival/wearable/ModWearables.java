package com.christmassurvival.wearable;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.core.component.DataComponents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Every wearable and wearable crafting material, declared once. Each loader walks {@link #ALL},
 * registers {@link Ref#factory()} under {@link Ref#id()} and {@link Ref#bind binds} the result.
 * Armor materials and data components must be registered (and bound) first.
 */
public final class ModWearables {
    private static final List<Ref<?>> ENTRIES = new ArrayList<>();
    public static final List<Ref<?>> ALL = Collections.unmodifiableList(ENTRIES);

    // --- Armor-slot wearables ---------------------------------------------------------------
    public static final Ref<WearableItem> SANTA_HAT = armor("santa_hat", ArmorStats.SANTA, ArmorItem.Type.HELMET, WearableSet.SANTA, 2, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<WearableItem> SANTA_COAT = armor("santa_coat", ArmorStats.SANTA, ArmorItem.Type.CHESTPLATE, WearableSet.SANTA, 0, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<WearableItem> SANTA_TROUSERS = armor("santa_trousers", ArmorStats.SANTA, ArmorItem.Type.LEGGINGS, WearableSet.SANTA, 0, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<WearableItem> SANTA_BOOTS = armor("santa_boots", ArmorStats.SANTA, ArmorItem.Type.BOOTS, WearableSet.SANTA, 1, p -> p.rarity(Rarity.UNCOMMON));

    public static final Ref<WearableItem> KRAMPUS_HORN_CROWN = armor("krampus_horn_crown", ArmorStats.KRAMPUS, ArmorItem.Type.HELMET, WearableSet.KRAMPUS, 1, p -> p.rarity(Rarity.RARE).fireResistant());
    public static final Ref<WearableItem> KRAMPUS_PELT_CLOAK = armor("krampus_pelt_cloak", ArmorStats.KRAMPUS, ArmorItem.Type.CHESTPLATE, WearableSet.KRAMPUS, 0, p -> p.rarity(Rarity.RARE).fireResistant());
    public static final Ref<WearableItem> KRAMPUS_FUR_LEGGINGS = armor("krampus_fur_leggings", ArmorStats.KRAMPUS, ArmorItem.Type.LEGGINGS, WearableSet.KRAMPUS, 0, p -> p.rarity(Rarity.RARE).fireResistant());
    public static final Ref<WearableItem> KRAMPUS_HOOVES = armor("krampus_hooves", ArmorStats.KRAMPUS, ArmorItem.Type.BOOTS, WearableSet.KRAMPUS, 1, p -> p.rarity(Rarity.RARE).fireResistant());

    public static final Ref<WearableItem> REINDEER_ANTLERS = armor("reindeer_antlers", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> ANTI_SURVEILLANCE_BEANIE = armor("anti_surveillance_beanie", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 3, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<WearableItem> FLUFFY_EARMUFFS = armor("fluffy_earmuffs", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 1, p -> p);
    public static final Ref<WearableItem> SNOW_GOGGLES = armor("snow_goggles", ArmorStats.FROST, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> MISTLETOE_HEADBAND = armor("mistletoe_headband", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> SNOWMAN_DISGUISE = armor("snowman_disguise", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> UGLY_SWEATER = armor("ugly_sweater", ArmorStats.KNIT, ArmorItem.Type.CHESTPLATE, WearableSet.NONE, 2,
            p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(0xB3312C, true)));
    public static final Ref<WearableItem> ICE_SKATES = armor("ice_skates", ArmorStats.FROST, ArmorItem.Type.BOOTS, WearableSet.NONE, 3, p -> p);
    public static final Ref<WearableItem> SNOWSHOES = armor("snowshoes", ArmorStats.FROST, ArmorItem.Type.BOOTS, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> WOODEN_SKIS = armor("wooden_skis", ArmorStats.FROST, ArmorItem.Type.BOOTS, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> COZY_SLIPPERS = armor("cozy_slippers", ArmorStats.KNIT, ArmorItem.Type.BOOTS, WearableSet.NONE, 3, p -> p);
    public static final Ref<WearableItem> USHANKA = armor("ushanka", ArmorStats.FUR, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> SHUBA = armor("shuba", ArmorStats.FUR, ArmorItem.Type.CHESTPLATE, WearableSet.NONE, 2, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<WearableItem> VALENKI = armor("valenki", ArmorStats.FUR, ArmorItem.Type.BOOTS, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> BANYA_TOWEL = armor("banya_towel", ArmorStats.LINEN, ArmorItem.Type.LEGGINGS, WearableSet.NONE, 3, p -> p);
    public static final Ref<WearableItem> PAPER_PARTY_CROWN = armor("paper_party_crown", ArmorStats.KNIT, ArmorItem.Type.HELMET, WearableSet.NONE, 1,
            p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(0xE9C46A, true)));

    // --- Pond Hockey Team Gear (Red & Blue) ---------------------------------------------------
    public static final Ref<WearableItem> HOCKEY_HELMET_RED = armor("hockey_helmet_red", ArmorStats.FROST, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> HOCKEY_HELMET_BLUE = armor("hockey_helmet_blue", ArmorStats.FROST, ArmorItem.Type.HELMET, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> HOCKEY_JERSEY_RED = armor("hockey_jersey_red", ArmorStats.KNIT, ArmorItem.Type.CHESTPLATE, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> HOCKEY_JERSEY_BLUE = armor("hockey_jersey_blue", ArmorStats.KNIT, ArmorItem.Type.CHESTPLATE, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> HOCKEY_PADS_RED = armor("hockey_pads_red", ArmorStats.FROST, ArmorItem.Type.LEGGINGS, WearableSet.NONE, 2, p -> p);
    public static final Ref<WearableItem> HOCKEY_PADS_BLUE = armor("hockey_pads_blue", ArmorStats.FROST, ArmorItem.Type.LEGGINGS, WearableSet.NONE, 2, p -> p);

    public static final Ref<SantasSackItem> SANTAS_SACK = register("santas_sack",
            () -> new SantasSackItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // --- Trinkets -----------------------------------------------------------------------------
    public static final Ref<TrinketItem> RUDOLPH_NOSE = trinket("rudolph_nose", TrinketSlot.FACE, 2, p -> p.rarity(Rarity.RARE));
    public static final Ref<TrinketItem> KNIT_SCARF = trinket("knit_scarf", TrinketSlot.NECKLACE, 3,
            p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(0x3C8527, true)));
    public static final Ref<TrinketItem> SNOW_GLOBE_PENDANT = register("snow_globe_pendant",
            () -> new SnowGlobePendantItem(new Item.Properties().stacksTo(1), TrinketSlot.NECKLACE, 2));
    public static final Ref<TrinketItem> KARMA_BADGE = trinket("karma_badge", TrinketSlot.CHARM, 2, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<TrinketItem> KRAMPUS_BELL = trinket("krampus_bell", TrinketSlot.CHARM, 2, p -> p.rarity(Rarity.UNCOMMON));
    public static final Ref<TrinketItem> TEAM_FLAG_RED = trinket("team_flag_red", TrinketSlot.CHARM, 2, p -> p);
    public static final Ref<TrinketItem> TEAM_FLAG_BLUE = trinket("team_flag_blue", TrinketSlot.CHARM, 2, p -> p);
    public static final Ref<TrinketItem> MITTENS = trinket("mittens", TrinketSlot.HAND, 2,
            p -> p.component(DataComponents.DYED_COLOR, new DyedItemColor(0xB3312C, true)));
    public static final Ref<TrinketItem> CURSED_COAL_GLOVES = trinket("cursed_coal_gloves", TrinketSlot.HAND, 2, p -> p.rarity(Rarity.UNCOMMON).fireResistant());
    public static final Ref<TrinketItem> HOCKEY_GLOVES_RED = trinket("hockey_gloves_red", TrinketSlot.HAND, 2, p -> p);
    public static final Ref<TrinketItem> HOCKEY_GLOVES_BLUE = trinket("hockey_gloves_blue", TrinketSlot.HAND, 2, p -> p);

    // --- Pet gear -----------------------------------------------------------------------------
    public static final Ref<PetGearItem> JINGLE_COLLAR = register("jingle_collar",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(0xB3312C, true)),
                    PetGearItem.Kind.COLLAR, 3));
    public static final Ref<PetGearItem> REINDEER_TACK = register("reindeer_tack",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), PetGearItem.Kind.TACK, 3));
    public static final Ref<PetGearItem> HARNESS_BELLS = register("harness_bells",
            () -> new PetGearItem(new Item.Properties().stacksTo(1), PetGearItem.Kind.HARNESS, 2));
    public static final Ref<com.christmassurvival.vehicle.SledBellsItem> SLED_BELLS = register("sled_bells",
            () -> new com.christmassurvival.vehicle.SledBellsItem(new Item.Properties().stacksTo(16)));

    // --- Pet winter costumes ------------------------------------------------------------------
    public static final Ref<PetGearItem> DOG_REINDEER_COSTUME = register("dog_reindeer_costume",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), PetGearItem.Kind.DOG_COSTUME, 3));
    public static final Ref<PetGearItem> DOG_SANTA_COSTUME = register("dog_santa_costume",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), PetGearItem.Kind.DOG_COSTUME, 3));
    public static final Ref<PetGearItem> DOG_WINTER_PARKA = register("dog_winter_parka",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(0x3C6E9C, true)),
                    PetGearItem.Kind.DOG_COSTUME, 3));
    public static final Ref<PetGearItem> DOG_HUSKY_VEST = register("dog_husky_vest",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(0xC83E2B, true)),
                    PetGearItem.Kind.DOG_COSTUME, 3));
    public static final Ref<PetGearItem> CAT_ELF_COSTUME = register("cat_elf_costume",
            () -> new PetGearItem(new Item.Properties().stacksTo(1), PetGearItem.Kind.CAT_COSTUME, 3));
    public static final Ref<PetGearItem> CAT_KNIT_SWEATER = register("cat_knit_sweater",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(0xB3312C, true)),
                    PetGearItem.Kind.CAT_COSTUME, 3));
    public static final Ref<PetGearItem> CAT_SNOWMAN_COSTUME = register("cat_snowman_costume",
            () -> new PetGearItem(new Item.Properties().stacksTo(1), PetGearItem.Kind.CAT_COSTUME, 3));
    public static final Ref<PetGearItem> CAT_KRAMPUS_COSTUME = register("cat_krampus_costume",
            () -> new PetGearItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant(), PetGearItem.Kind.CAT_COSTUME, 3));

    // --- Materials ----------------------------------------------------------------------------
    public static final Ref<Item> KRAMPUS_FUR = register("krampus_fur", () -> new Item(new Item.Properties().fireResistant()));
    public static final Ref<StencilItem> STENCIL_SNOWFLAKE = stencil(StencilPattern.SNOWFLAKE);
    public static final Ref<StencilItem> STENCIL_REINDEER = stencil(StencilPattern.REINDEER);
    public static final Ref<StencilItem> STENCIL_CREEPER = stencil(StencilPattern.CREEPER);
    public static final Ref<StencilItem> STENCIL_KRAMPUS = stencil(StencilPattern.KRAMPUS);
    public static final Ref<StencilItem> STENCIL_EVIL_SNOWMAN = stencil(StencilPattern.EVIL_SNOWMAN);
    public static final Ref<StencilItem> STENCIL_CHRISTMAS_TREE = stencil(StencilPattern.CHRISTMAS_TREE);

    /** Worn as a charm or held: the air temperature by the hotbar. Also placeable as a block. */
    public static final Ref<ThermometerItem> THERMOMETER = register("thermometer",
            () -> new ThermometerItem(new Item.Properties().stacksTo(16)));

    private ModWearables() {}

    public static StencilItem stencilFor(StencilPattern pattern) {
        return switch (pattern) {
            case SNOWFLAKE -> STENCIL_SNOWFLAKE.get();
            case REINDEER -> STENCIL_REINDEER.get();
            case CREEPER -> STENCIL_CREEPER.get();
            case KRAMPUS -> STENCIL_KRAMPUS.get();
            case EVIL_SNOWMAN -> STENCIL_EVIL_SNOWMAN.get();
            case CHRISTMAS_TREE -> STENCIL_CHRISTMAS_TREE.get();
        };
    }

    private static Ref<WearableItem> armor(String id, ArmorStats stats, ArmorItem.Type type,
                                           WearableSet set, int effectLines, UnaryOperator<Item.Properties> props) {
        return register(id, () -> {
            Item.Properties p = new Item.Properties().durability(type.getDurability(stats.durabilityMultiplier()));
            return new WearableItem(ModArmorMaterials.holder(stats), type, props.apply(p), set, effectLines);
        });
    }

    private static Ref<TrinketItem> trinket(String id, TrinketSlot slot, int effectLines, UnaryOperator<Item.Properties> props) {
        return register(id, () -> new TrinketItem(props.apply(new Item.Properties().stacksTo(1)), slot, effectLines));
    }

    private static Ref<StencilItem> stencil(StencilPattern pattern) {
        return register(pattern.stencilItemId(), () -> new StencilItem(new Item.Properties().stacksTo(16), pattern));
    }

    private static <T extends Item> Ref<T> register(String id, Supplier<T> factory) {
        Ref<T> ref = new Ref<>(id, factory);
        ENTRIES.add(ref);
        return ref;
    }

    /** A wearable declared in common code, bound to the loader's registered instance. */
    public static final class Ref<T extends Item> implements Supplier<T> {
        private final String id;
        private final Supplier<T> factory;
        private Supplier<? extends Item> bound;

        private Ref(String id, Supplier<T> factory) {
            this.id = id;
            this.factory = factory;
        }

        public String id() {
            return id;
        }

        public Supplier<T> factory() {
            return factory;
        }

        public void bind(Supplier<? extends Item> registered) {
            this.bound = registered;
        }

        public boolean isBound() {
            return bound != null;
        }

        public boolean matches(net.minecraft.world.item.ItemStack stack) {
            return bound != null && stack != null && !stack.isEmpty() && stack.is(get());
        }

        @Override
        @SuppressWarnings("unchecked")
        public T get() {
            if (bound == null) throw new IllegalStateException("Wearable " + id + " used before registration");
            return (T) bound.get();
        }
    }
}
