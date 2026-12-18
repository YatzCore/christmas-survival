package com.christmassurvival.delivery;

import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class GiftLootTable {
    private GiftLootTable() {}

    public static List<ItemStack> rollLoot(KarmaTier tier, boolean treeBonus, RandomSource rand) {
        return rollLoot(tier, treeBonus, false, false, false, false, rand);
    }

    public static List<ItemStack> rollLoot(
            KarmaTier tier,
            boolean treeBonus,
            boolean hasBaubles,
            boolean hasOrnaments,
            boolean hasGarland,
            boolean hasGrandStar,
            RandomSource rand
    ) {
        return rollLoot(tier, treeBonus, hasBaubles, hasOrnaments, hasGarland, hasGrandStar, 0, rand);
    }

    public static int treasureRollCount(KarmaTier tier, boolean treeBonus, boolean hasBaubles, int bonusRolls) {
        if (tier == null || !tier.isNice()) return 0;
        int cappedBonus = Math.min(2, Math.max(0, bonusRolls));
        return (tier == KarmaTier.SAINT ? 2 : 1) + (treeBonus ? 1 : 0) + (hasBaubles ? 1 : 0) + cappedBonus;
    }

    /** {@code bonusRolls}: extra Nice/Saint rolls from what the recipient wears (Santa Suit, tree sweater). */
    public static List<ItemStack> rollLoot(
            KarmaTier tier,
            boolean treeBonus,
            boolean hasBaubles,
            boolean hasOrnaments,
            boolean hasGarland,
            boolean hasGrandStar,
            int bonusRolls,
            RandomSource rand
    ) {
        List<ItemStack> drops = new ArrayList<>();

        if (tier == KarmaTier.NEUTRAL) {
            if (ModItems.CANDY_CANE != null) {
                drops.add(new ItemStack(ModItems.CANDY_CANE.get(), 1));
            }
            drops.add(new ItemStack(Items.COOKIE, 1 + rand.nextInt(2)));
            if (ModItems.CLEMENTINE != null && rand.nextFloat() < 0.5f) {
                drops.add(new ItemStack(ModItems.CLEMENTINE.get(), 1));
            }
            if (rand.nextFloat() < 0.35f) {
                drops.add(new ItemStack(Items.COAL, 1 + rand.nextInt(2)));
            }
            return scaleLoot(drops, com.christmassurvival.config.ModConfig.get().giftLootScale, rand);
        }

        // Modest festive treats (+Garland extra treat chance)
        int canes = (tier == KarmaTier.SAINT ? (2 + rand.nextInt(2)) : (1 + rand.nextInt(2))) + (hasGarland ? 1 : 0);
        if (ModItems.CANDY_CANE != null) {
            drops.add(new ItemStack(ModItems.CANDY_CANE.get(), canes));
        }
        if (ModItems.CLEMENTINE != null && rand.nextFloat() < 0.55f) {
            drops.add(new ItemStack(ModItems.CLEMENTINE.get(), 1 + rand.nextInt(2)));
        }
        if (ModItems.SUGAR_COOKIE != null && rand.nextFloat() < 0.45f) {
            drops.add(new ItemStack(ModItems.SUGAR_COOKIE.get(), 1 + rand.nextInt(2)));
        }
        if (ModItems.GINGERBREAD_MAN != null && rand.nextFloat() < 0.25f) {
            drops.add(new ItemStack(ModItems.GINGERBREAD_MAN.get(), 1));
        }
        if (ModItems.HOT_COCOA != null && rand.nextFloat() < 0.20f) {
            drops.add(new ItemStack(ModItems.HOT_COCOA.get(), 1));
        }
        if (hasGarland && rand.nextFloat() < 0.45f) {
            if (rand.nextFloat() < 0.30f) {
                drops.add(new ItemStack(Items.GOLDEN_APPLE, 1));
            } else if (ModItems.MARSHMALLOW_COCOA != null) {
                drops.add(new ItemStack(ModItems.MARSHMALLOW_COCOA.get(), 1));
            } else if (ModItems.HOT_COCOA != null) {
                drops.add(new ItemStack(ModItems.HOT_COCOA.get(), 1));
            }
        }

        int rolls = treasureRollCount(tier, treeBonus, hasBaubles, bonusRolls);
        boolean upgradedOne = false;
        for (int i = 0; i < rolls; i++) {
            boolean upgradeToSaint = tier == KarmaTier.SAINT
                    || (hasGrandStar && !upgradedOne)
                    || (hasOrnaments && rand.nextFloat() < 0.25f);
            if (upgradeToSaint && hasGrandStar) {
                upgradedOne = true;
            }
            drops.add(upgradeToSaint ? rollSaintItem(rand, hasOrnaments) : rollNiceItem(rand));
        }

        // Grand Celestial Star gives a 35% chance for one bonus Saint-tier treasure
        if (hasGrandStar && rand.nextFloat() < 0.35f) {
            drops.add(rollSaintItem(rand, hasOrnaments));
        }

        return scaleLoot(drops, com.christmassurvival.config.ModConfig.get().giftLootScale, rand);
    }

    /**
     * The config's gift size: every stack grows or shrinks by the scale (rounded at random, so 1.5x of one item is
     * one or two); a smaller gift may lose whole items but always keeps at least one.
     */
    static List<ItemStack> scaleLoot(List<ItemStack> drops, float scale, RandomSource rand) {
        if (Math.abs(scale - 1.0f) < 0.001f || drops.isEmpty()) return drops;
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : drops) {
            float want = stack.getCount() * scale;
            int count = (int) want + (rand.nextFloat() < want - (int) want ? 1 : 0);
            count = Math.min(count, stack.getMaxStackSize());
            if (count > 0) out.add(stack.copyWithCount(count));
        }
        if (out.isEmpty()) out.add(drops.get(0).copyWithCount(1));
        return out;
    }

    private static ItemStack rollNiceItem(RandomSource rand) {
        if (com.christmassurvival.registry.ModItems.NUTCRACKER != null && rand.nextFloat() < 0.08f) {
            return new ItemStack(com.christmassurvival.registry.ModItems.NUTCRACKER.get());
        }
        if (rand.nextFloat() < 0.08f) {
            com.christmassurvival.music.MusicTrack[] tracks = com.christmassurvival.music.MusicTrack.values();
            var roll = com.christmassurvival.registry.ModItems.musicRoll(tracks[rand.nextInt(tracks.length)]);
            if (roll != null) return new ItemStack(roll.get());
        }
        ItemStack knit = com.christmassurvival.wearable.WearableLoot.niceRoll(rand);
        if (knit != null) return knit;
        int pick = rand.nextInt(100);
        if (pick < 22) return new ItemStack(Items.IRON_INGOT, 3 + rand.nextInt(4));
        if (pick < 40) return new ItemStack(Items.GOLD_INGOT, 2 + rand.nextInt(3));
        if (pick < 56) return new ItemStack(Items.EMERALD, 1 + rand.nextInt(3));
        if (pick < 68) return new ItemStack(Items.EXPERIENCE_BOTTLE, 2 + rand.nextInt(3));
        if (pick < 78) return new ItemStack(Items.LAPIS_LAZULI, 4 + rand.nextInt(5));
        if (pick < 86) return new ItemStack(Items.DIAMOND, 1);
        if (pick < 92) return new ItemStack(Items.GOLDEN_APPLE, 1);
        if (pick < 96) return new ItemStack(Items.NAME_TAG, 1);
        return new ItemStack(Items.ENDER_PEARL, 1 + rand.nextInt(2));
    }

    private static ItemStack rollSaintItem(RandomSource rand, boolean rareBoost) {
        if (com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM != null
                && rand.nextFloat() < (rareBoost ? 0.035f : 0.015f)) {
            return new ItemStack(com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM.get());
        }
        if (com.christmassurvival.registry.ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL != null
                && rand.nextFloat() < (rareBoost ? 0.05f : 0.025f)) {
            return new ItemStack(com.christmassurvival.registry.ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL.get());
        }
        if (com.christmassurvival.registry.ModItems.NUTCRACKER != null && rand.nextFloat() < 0.12f) {
            return new ItemStack(com.christmassurvival.registry.ModItems.NUTCRACKER.get());
        }
        if (rand.nextFloat() < 0.12f) {
            com.christmassurvival.music.MusicTrack[] tracks = com.christmassurvival.music.MusicTrack.values();
            var roll = com.christmassurvival.registry.ModItems.musicRoll(tracks[rand.nextInt(tracks.length)]);
            if (roll != null) return new ItemStack(roll.get());
        }
        ItemStack festive = com.christmassurvival.wearable.WearableLoot.saintRoll(rand);
        if (festive != null) return festive;
        int pick = rand.nextInt(100);
        float jackpotRoll = rand.nextFloat();
        if (jackpotRoll < (rareBoost ? 0.035f : 0.015f)) {
            return rand.nextBoolean() ? new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1) : new ItemStack(Items.TOTEM_OF_UNDYING, 1);
        }
        if (pick < 26) return new ItemStack(Items.DIAMOND, 1 + rand.nextInt(2));
        if (pick < 50) return new ItemStack(Items.EMERALD, 3 + rand.nextInt(3));
        if (pick < 68) return new ItemStack(Items.GOLD_INGOT, 4 + rand.nextInt(4));
        if (pick < 82) return new ItemStack(Items.GOLDEN_APPLE, 1);
        if (pick < 91) return new ItemStack(Items.EXPERIENCE_BOTTLE, 4 + rand.nextInt(4));
        if (pick < 96) return new ItemStack(Items.ENDER_PEARL, 2 + rand.nextInt(3));
        return new ItemStack(Items.NETHERITE_SCRAP, 1);
    }
}
