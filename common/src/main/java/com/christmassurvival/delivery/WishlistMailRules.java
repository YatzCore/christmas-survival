package com.christmassurvival.delivery;

import com.christmassurvival.karma.DeedEntry;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.music.MusicTrack;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure loot weighting and Naughty Compliance denial extraction for Wishlist Letters & Advent Calendars.
 */
public final class WishlistMailRules {
    private WishlistMailRules() {}

    /** Extracts the player's worst negative deed for the red-stamped Compliance Denial letter. */
    public static DeniedData buildDeniedData(PlayerKarmaRecord record, String playerName, int invoiceNumber) {
        DeedEntry worst = null;
        if (record != null) {
            for (DeedEntry entry : record.getHistory()) {
                if (entry.delta() < 0 && (worst == null || entry.delta() < worst.delta())) {
                    worst = entry;
                }
            }
        }
        String deedId = worst != null ? worst.deedId() : "naughty_conduct";
        int penalty = worst != null ? Math.abs(worst.delta()) : 25;
        int score = record != null ? record.getScore() : -50;
        return new DeniedData(playerName, deedId, penalty, score, Math.max(1001, invoiceNumber));
    }

    /** Rolls 2 guaranteed items tailored to the player's requested Wishlist theme. */
    public static List<ItemStack> rollThemedItems(WishlistTheme theme, KarmaTier tier, RandomSource rand) {
        List<ItemStack> out = new ArrayList<>(2);
        int rolls = tier == KarmaTier.SAINT ? 3 : 2;
        for (int i = 0; i < rolls; i++) {
            out.add(pickForTheme(theme, rand));
        }
        return out;
    }

    private static ItemStack pickForTheme(WishlistTheme theme, RandomSource rand) {
        return switch (theme) {
            case COZY_DECOR -> switch (rand.nextInt(6)) {
                case 0 -> ModItems.CARVED_ICE_LANTERN != null ? new ItemStack(ModItems.CARVED_ICE_LANTERN.get(), 2) : new ItemStack(Items.LANTERN, 2);
                case 1 -> ModItems.CHRISTMAS_LIGHTS != null ? new ItemStack(ModItems.CHRISTMAS_LIGHTS.get(), 4) : new ItemStack(Items.GLOWSTONE, 2);
                case 2 -> ModItems.CHRISTMAS_GARLAND != null ? new ItemStack(ModItems.CHRISTMAS_GARLAND.get(), 4) : new ItemStack(Items.SPRUCE_SAPLING, 4);
                case 3 -> ModItems.CLEMENTINE_SAPLING != null ? new ItemStack(ModItems.CLEMENTINE_SAPLING.get(), 1) : new ItemStack(Items.OAK_SAPLING, 2);
                case 4 -> ModItems.SEASONED_FIREWOOD != null ? new ItemStack(ModItems.SEASONED_FIREWOOD.get(), 6) : new ItemStack(Items.OAK_LOG, 4);
                default -> {
                    MusicTrack[] tracks = MusicTrack.values();
                    var roll = ModItems.musicRoll(tracks[rand.nextInt(tracks.length)]);
                    yield roll != null ? new ItemStack(roll.get()) : new ItemStack(Items.AMETHYST_SHARD, 4);
                }
            };
            case SURVIVAL_GEAR -> switch (rand.nextInt(5)) {
                case 0 -> ModItems.SPARKLER != null ? new ItemStack(ModItems.SPARKLER.get(), 3) : new ItemStack(Items.TORCH, 8);
                case 1 -> ModItems.FROSTBLOOM_FERTILIZER != null ? new ItemStack(ModItems.FROSTBLOOM_FERTILIZER.get(), 1) : new ItemStack(Items.BONE_MEAL, 8);
                case 2 -> ModWearables.MITTENS.isBound() ? new ItemStack(ModWearables.MITTENS.get()) : new ItemStack(Items.LEATHER_BOOTS);
                case 3 -> ModWearables.SNOW_GOGGLES.isBound() ? new ItemStack(ModWearables.SNOW_GOGGLES.get()) : new ItemStack(Items.IRON_INGOT, 4);
                default -> new ItemStack(Items.EMERALD, 3 + rand.nextInt(3));
            };
            case FEAST_DRINKS -> switch (rand.nextInt(5)) {
                case 0 -> ModItems.OLIVIER_SALAD != null ? new ItemStack(ModItems.OLIVIER_SALAD.get(), 1) : new ItemStack(Items.GOLDEN_CARROT, 4);
                case 1 -> ModItems.MARSHMALLOW_COCOA != null ? new ItemStack(ModItems.MARSHMALLOW_COCOA.get(), 2) : new ItemStack(Items.COOKIE, 6);
                case 2 -> ModItems.PLOMBIR != null ? new ItemStack(ModItems.PLOMBIR.get(), 2) : new ItemStack(Items.PUMPKIN_PIE, 2);
                case 3 -> ModItems.BLINY != null ? new ItemStack(ModItems.BLINY.get(), 4) : new ItemStack(Items.HONEY_BOTTLE, 2);
                default -> ModItems.CLEMENTINE != null ? new ItemStack(ModItems.CLEMENTINE.get(), 6) : new ItemStack(Items.SWEET_BERRIES, 8);
            };
            case PET_OUTFITS -> switch (rand.nextInt(6)) {
                case 0 -> ModWearables.DOG_SANTA_COSTUME.isBound() ? new ItemStack(ModWearables.DOG_SANTA_COSTUME.get()) : new ItemStack(Items.BONE, 6);
                case 1 -> ModWearables.DOG_REINDEER_COSTUME.isBound() ? new ItemStack(ModWearables.DOG_REINDEER_COSTUME.get()) : new ItemStack(Items.BONE, 6);
                case 2 -> ModWearables.CAT_ELF_COSTUME.isBound() ? new ItemStack(ModWearables.CAT_ELF_COSTUME.get()) : new ItemStack(Items.SALMON, 4);
                case 3 -> ModWearables.CAT_KNIT_SWEATER.isBound() ? new ItemStack(ModWearables.CAT_KNIT_SWEATER.get()) : new ItemStack(Items.COD, 4);
                case 4 -> ModWearables.JINGLE_COLLAR.isBound() ? new ItemStack(ModWearables.JINGLE_COLLAR.get()) : new ItemStack(Items.NAME_TAG, 1);
                default -> ModWearables.REINDEER_TACK.isBound() ? new ItemStack(ModWearables.REINDEER_TACK.get()) : new ItemStack(Items.SADDLE);
            };
            case FISHING_TACKLE -> switch (rand.nextInt(5)) {
                case 0 -> ModItems.ICE_AUGER != null ? new ItemStack(ModItems.ICE_AUGER.get()) : new ItemStack(Items.FISHING_ROD);
                case 1 -> ModItems.MORMYSHKA != null ? new ItemStack(ModItems.MORMYSHKA.get(), 2) : new ItemStack(Items.COD, 4);
                case 2 -> ModItems.STURGEON != null ? new ItemStack(ModItems.STURGEON.get(), 1) : new ItemStack(Items.SALMON, 4);
                case 3 -> ModItems.BLESNA != null ? new ItemStack(ModItems.BLESNA.get(), 2) : new ItemStack(Items.LAPIS_LAZULI, 6);
                default -> ModItems.STUKALKA != null ? new ItemStack(ModItems.STUKALKA.get(), 2) : new ItemStack(Items.EXPERIENCE_BOTTLE, 4);
            };
        };
    }

    /** Deterministic daily surprise treat + fortune index for un-packed Advent Calendar doors 1..24. */
    public static ItemStack defaultAdventReward(int doorIndex, RandomSource rand) {
        if (doorIndex == 23) { // Day 24 finale door!
            if (ModItems.CHRISTMAS_CRACKER != null) return new ItemStack(ModItems.CHRISTMAS_CRACKER.get(), 2);
            return new ItemStack(Items.DIAMOND, 2);
        }
        return switch (doorIndex % 8) {
            case 0 -> ModItems.CANDY_CANE != null ? new ItemStack(ModItems.CANDY_CANE.get(), 2) : new ItemStack(Items.COOKIE, 2);
            case 1 -> ModItems.CLEMENTINE != null ? new ItemStack(ModItems.CLEMENTINE.get(), 2) : new ItemStack(Items.APPLE, 2);
            case 2 -> ModItems.SPARKLER != null ? new ItemStack(ModItems.SPARKLER.get(), 1) : new ItemStack(Items.TORCH, 4);
            case 3 -> ModItems.GINGERBREAD_MAN != null ? new ItemStack(ModItems.GINGERBREAD_MAN.get(), 1) : new ItemStack(Items.PUMPKIN_PIE, 1);
            case 4 -> ModItems.PAPER_SKY_LANTERN != null ? new ItemStack(ModItems.PAPER_SKY_LANTERN.get(), 1) : new ItemStack(Items.LANTERN, 1);
            case 5 -> ModItems.HOT_COCOA != null ? new ItemStack(ModItems.HOT_COCOA.get(), 1) : new ItemStack(Items.HONEY_BOTTLE, 1);
            case 6 -> {
                MusicTrack[] tracks = MusicTrack.values();
                var roll = ModItems.musicRoll(tracks[rand.nextInt(tracks.length)]);
                yield roll != null ? new ItemStack(roll.get(), 1) : new ItemStack(Items.GOLD_INGOT, 2);
            }
            default -> ModItems.CHRISTMAS_CRACKER != null ? new ItemStack(ModItems.CHRISTMAS_CRACKER.get(), 1) : new ItemStack(Items.EMERALD, 1);
        };
    }

    public static boolean isDoorOpen(int mask, int doorIndex) {
        return doorIndex >= 0 && doorIndex < 24 && (mask & (1 << doorIndex)) != 0;
    }

    public static int openDoor(int mask, int doorIndex) {
        return (doorIndex >= 0 && doorIndex < 24) ? (mask | (1 << doorIndex)) : mask;
    }

    public static boolean isDoorUnlocked(long currentDay, long startDay, int doorIndex) {
        if (doorIndex < 0 || doorIndex >= 24) return false;
        long elapsedDays = Math.max(0L, currentDay - startDay) + 1L;
        return elapsedDays >= (doorIndex + 1L);
    }
}
