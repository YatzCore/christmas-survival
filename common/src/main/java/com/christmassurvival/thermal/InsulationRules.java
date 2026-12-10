package com.christmassurvival.thermal;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.StencilPattern;
import com.christmassurvival.wearable.SweaterPattern;
import com.christmassurvival.wearable.WearableItem;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Pure insulation scoring for winter wearables and leather armor.
 * High tiers stop dry blizzard cold; being Soaked bypasses up to 65% of clothing insulation.
 */
public final class InsulationRules {
    public static final float BLIZZARD_IMMUNITY_THRESHOLD = 0.85f;

    private InsulationRules() {}

    public static float totalInsulation(
            boolean scarf,
            boolean uglySweater,
            boolean snowflakeFullSet,
            boolean mittens,
            boolean earmuffs,
            boolean slippers,
            boolean santaCoat,
            int otherSantaPieces,
            int krampusFurPieces,
            int leatherArmorPieces
    ) {
        return totalInsulation(scarf, uglySweater, snowflakeFullSet, mittens, earmuffs, slippers,
                santaCoat, otherSantaPieces, krampusFurPieces, leatherArmorPieces, false, false, false);
    }

    public static float totalInsulation(
            boolean scarf,
            boolean uglySweater,
            boolean snowflakeFullSet,
            boolean mittens,
            boolean earmuffs,
            boolean slippers,
            boolean santaCoat,
            int otherSantaPieces,
            int krampusFurPieces,
            int leatherArmorPieces,
            boolean ushanka,
            boolean shuba,
            boolean valenki
    ) {
        float sum = 0f;
        if (scarf) sum += 0.85f;
        if (snowflakeFullSet) {
            sum += 0.90f;
        } else if (uglySweater) {
            sum += 0.40f;
        }
        if (mittens) sum += 0.20f;
        if (earmuffs) sum += 0.20f;
        if (slippers) sum += 0.15f;
        if (santaCoat) sum += 0.45f;
        if (otherSantaPieces > 0) sum += 0.20f * otherSantaPieces;
        if (krampusFurPieces > 0) sum += 0.35f * krampusFurPieces;
        if (leatherArmorPieces > 0) sum += 0.25f * leatherArmorPieces;
        if (ushanka) sum += 0.25f;
        if (shuba) sum += 0.45f;
        if (valenki) sum += 0.20f;
        return Math.max(0f, Math.min(1f, sum));
    }

    /**
     * Wet clothing loses up to 65% of its insulation once soaked >= 50, so icy lake plunges still matter
     * until you dry off by a hearth or drink something warm.
     */
    public static float effectiveInsulation(float rawInsulation, float soaked) {
        float clampedRaw = Math.max(0f, Math.min(1f, rawInsulation));
        if (soaked <= 0f) return clampedRaw;
        float wetFactor = Math.min(1f, soaked / 50f);
        return clampedRaw * (1f - 0.65f * wetFactor);
    }

    public static float forEntity(LivingEntity entity) {
        boolean wearablesActive = ModConfig.get().wearableEffectsEnabled;
        boolean scarf = wearablesActive && WearableQuery.wears(entity, ModWearables.KNIT_SCARF);
        ItemStack sweaterStack = wearablesActive ? WearableQuery.find(entity, ModWearables.UGLY_SWEATER) : ItemStack.EMPTY;
        boolean uglySweater = !sweaterStack.isEmpty();
        boolean snowflakeFullSet = false;
        if (uglySweater) {
            SweaterPattern pattern = sweaterStack.get(ModDataComponents.SWEATER_PATTERN.get());
            snowflakeFullSet = pattern != null && pattern.fullSetPattern() == StencilPattern.SNOWFLAKE;
        }
        boolean mittens = wearablesActive && WearableQuery.wears(entity, ModWearables.MITTENS)
                && !com.christmassurvival.wearable.WetClothes.isWet(WearableQuery.find(entity, ModWearables.MITTENS));
        boolean earmuffs = wearablesActive && WearableQuery.wears(entity, ModWearables.FLUFFY_EARMUFFS);
        boolean slippers = wearablesActive && WearableQuery.wears(entity, ModWearables.COZY_SLIPPERS);
        boolean santaCoat = wearablesActive && WearableQuery.wears(entity, ModWearables.SANTA_COAT);
        boolean ushanka = wearablesActive && WearableQuery.wears(entity, ModWearables.USHANKA);
        boolean shuba = wearablesActive && WearableQuery.wears(entity, ModWearables.SHUBA);
        boolean valenki = wearablesActive && WearableQuery.wears(entity, ModWearables.VALENKI)
                && !com.christmassurvival.wearable.WetClothes.isWet(WearableQuery.find(entity, ModWearables.VALENKI));

        int otherSanta = 0;
        if (wearablesActive) {
            if (WearableQuery.wears(entity, ModWearables.SANTA_HAT)) otherSanta++;
            if (WearableQuery.wears(entity, ModWearables.SANTA_TROUSERS)) otherSanta++;
            if (WearableQuery.wears(entity, ModWearables.SANTA_BOOTS)) otherSanta++;
        }

        int krampusFur = 0;
        if (wearablesActive) {
            if (WearableQuery.wears(entity, ModWearables.KRAMPUS_PELT_CLOAK)) krampusFur++;
            if (WearableQuery.wears(entity, ModWearables.KRAMPUS_FUR_LEGGINGS)) krampusFur++;
        }

        int leather = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = entity.getItemBySlot(slot);
            if (!piece.isEmpty() && !(piece.getItem() instanceof WearableItem)
                    && piece.is(ItemTags.FREEZE_IMMUNE_WEARABLES)) {
                leather++;
            }
        }

        return totalInsulation(scarf, uglySweater, snowflakeFullSet, mittens, earmuffs, slippers,
                santaCoat, otherSanta, krampusFur, leather, ushanka, shuba, valenki);
    }
}
