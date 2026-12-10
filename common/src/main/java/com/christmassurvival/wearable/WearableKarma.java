package com.christmassurvival.wearable;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.DeedType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Pure karma-delta maths for worn items (beanie, badge, Krampus Regalia, sweater layers). */
public final class WearableKarma {
    private WearableKarma() {}

    public record Flags(boolean beanie, boolean badge, boolean krampusSet, int sweaterLayers) {
        public static final Flags NONE = new Flags(false, false, false, 0);

        public boolean any() {
            return beanie || badge || krampusSet || sweaterLayers > 0;
        }
    }

    /** Deeds whose value is fixed: debt relief, admin adjustments and the wearables' own penalties. */
    public static boolean isExempt(DeedType deed) {
        return switch (deed) {
            case DEBT_PAID_COAL, DEBT_PAID_RAID, DEBT_PAID_KRAMPUS, MANUAL_ADJUSTMENT,
                 SUSPICIOUS_BEHAVIOR, IMPERSONATE_SANTA -> true;
            default -> false;
        };
    }

    public static int adjust(int delta, DeedType deed, Flags flags, float beanieScale, float badgeScale) {
        if (delta == 0 || isExempt(deed) || !flags.any()) return delta;
        float scale = 1.0f;
        if (flags.beanie()) scale *= beanieScale;
        if (flags.badge()) scale *= badgeScale;
        if (delta < 0 && flags.krampusSet()) scale *= 1.5f;
        if (delta > 0 && flags.sweaterLayers() > 0) scale *= 1.0f + 0.05f * Math.min(flags.sweaterLayers(), SweaterPattern.MAX_LAYERS);
        int scaled = Math.round(Math.abs(delta) * scale);
        // never flip the sign, never zero out a real deed
        return Integer.signum(delta) * Math.max(1, scaled);
    }

    public static int adjust(int delta, DeedType deed, LivingEntity entity) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.wearableEffectsEnabled) return delta;
        return adjust(delta, deed, flagsFor(entity, cfg.wearableSetBonusesEnabled), cfg.beanieKarmaScale, cfg.badgeKarmaScale);
    }

    public static Flags flagsFor(LivingEntity entity, boolean setBonuses) {
        boolean beanie = WearableQuery.wears(entity, ModWearables.ANTI_SURVEILLANCE_BEANIE);
        boolean badge = WearableQuery.wears(entity, ModWearables.KARMA_BADGE);
        boolean krampus = setBonuses && WearableQuery.fullSet(entity, WearableSet.KRAMPUS);
        int layers = 0;
        ItemStack sweater = WearableQuery.find(entity, ModWearables.UGLY_SWEATER);
        if (!sweater.isEmpty()) {
            SweaterPattern pattern = sweater.get(ModDataComponents.SWEATER_PATTERN.get());
            if (pattern != null) layers = pattern.layerCount();
        }
        return new Flags(beanie, badge, krampus, layers);
    }
}
