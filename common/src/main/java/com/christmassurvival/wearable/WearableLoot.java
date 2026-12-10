package com.christmassurvival.wearable;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

/** Where wearables turn up outside crafting: gifts, cursed coal, snowy village chests. */
public final class WearableLoot {
    public static final ResourceLocation SNOWY_HOUSE_CHEST = ResourceLocation.withDefaultNamespace("chests/village/village_snowy_house");

    private WearableLoot() {}

    /** Saint gift roll: 4% Rudolph's nose, 5% a random Santa-suit piece or Santa/Reindeer dog costume, else null (normal roll). */
    public static ItemStack saintRoll(RandomSource rand) {
        float r = rand.nextFloat();
        if (r < 0.04f) return new ItemStack(ModWearables.RUDOLPH_NOSE.get());
        if (r < 0.09f) return new ItemStack(pick(rand, List.of(ModWearables.SANTA_HAT.get(), ModWearables.SANTA_COAT.get(),
                ModWearables.SANTA_TROUSERS.get(), ModWearables.SANTA_BOOTS.get(),
                ModWearables.DOG_SANTA_COSTUME.get(), ModWearables.DOG_REINDEER_COSTUME.get())));
        return null;
    }

    /** Nice gift roll: 4% a random knit item or cozy pet costume with a random dye, else null (normal roll). */
    public static ItemStack niceRoll(RandomSource rand) {
        if (rand.nextFloat() >= 0.04f) return null;
        return dyed(new ItemStack(pick(rand, List.of(ModWearables.KNIT_SCARF.get(), ModWearables.MITTENS.get(),
                ModWearables.FLUFFY_EARMUFFS.get(), ModWearables.COZY_SLIPPERS.get(),
                ModWearables.DOG_WINTER_PARKA.get(), ModWearables.DOG_HUSKY_VEST.get(),
                ModWearables.CAT_KNIT_SWEATER.get(), ModWearables.CAT_ELF_COSTUME.get(),
                ModWearables.CAT_SNOWMAN_COSTUME.get()))), rand);
    }

    /** Snowy village house chests: 30% mittens, a scarf, a sweater stencil, or a cozy pet costume. */
    public static ItemStack snowyChestRoll(RandomSource rand) {
        if (rand.nextFloat() >= 0.30f) return null;
        int pick = rand.nextInt(4);
        if (pick == 0) return dyed(new ItemStack(ModWearables.MITTENS.get()), rand);
        if (pick == 1) return dyed(new ItemStack(ModWearables.KNIT_SCARF.get()), rand);
        if (pick == 2) {
            return dyed(new ItemStack(rand.nextBoolean() ? ModWearables.CAT_KNIT_SWEATER.get() : ModWearables.DOG_WINTER_PARKA.get()), rand);
        }
        StencilPattern[] patterns = StencilPattern.values();
        return new ItemStack(ModWearables.stencilFor(patterns[rand.nextInt(patterns.length)]));
    }

    /** Cursed Coal Gloves, already bound (vanilla Curse of Binding). */
    public static ItemStack cursedGloves(RegistryAccess access) {
        ItemStack gloves = new ItemStack(ModWearables.CURSED_COAL_GLOVES.get());
        access.registryOrThrow(Registries.ENCHANTMENT).getHolder(Enchantments.BINDING_CURSE)
                .ifPresent(binding -> gloves.enchant(binding, 1));
        return gloves;
    }

    /** Extra morning-gift rolls: Santa Suit (worn honestly) and a full christmas-tree sweater, +1 each. */
    public static int giftBonusRolls(LivingEntity recipient, boolean naughty) {
        int bonus = 0;
        if (WearableQuery.fullSet(recipient, WearableSet.SANTA) && !naughty) bonus++;
        ItemStack sweater = WearableQuery.find(recipient, ModWearables.UGLY_SWEATER);
        SweaterPattern p = sweater.isEmpty() ? null : sweater.get(ModDataComponents.SWEATER_PATTERN.get());
        if (p != null && p.fullSetPattern() == StencilPattern.CHRISTMAS_TREE) bonus++;
        return bonus;
    }

    private static ItemStack dyed(ItemStack stack, RandomSource rand) {
        if (stack.is(net.minecraft.tags.ItemTags.DYEABLE)) {
            DyeColor c = DyeColor.values()[rand.nextInt(DyeColor.values().length)];
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(c.getTextureDiffuseColor() & 0xFFFFFF, true));
        }
        return stack;
    }

    private static Item pick(RandomSource rand, List<Item> items) {
        return items.get(rand.nextInt(items.size()));
    }
}
