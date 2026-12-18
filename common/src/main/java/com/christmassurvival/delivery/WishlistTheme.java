package com.christmassurvival.delivery;

import java.util.Locale;

/** Preferred gift themes selectable on a signed Wishlist Letter to Santa / Ded Moroz. */
public enum WishlistTheme {
    COZY_DECOR("cozy_decor"),
    SURVIVAL_GEAR("survival_gear"),
    FEAST_DRINKS("feast_drinks"),
    PET_OUTFITS("pet_outfits"),
    FISHING_TACKLE("fishing_tackle");

    private final String id;

    WishlistTheme(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "gui.christmassurvival.wishlist.theme." + id;
    }

    public static WishlistTheme byId(String id) {
        if (id != null) {
            String clean = id.toLowerCase(Locale.ROOT);
            for (WishlistTheme t : values()) {
                if (t.id.equals(clean)) return t;
            }
        }
        return COZY_DECOR;
    }

    public static WishlistTheme byOrdinal(int ord) {
        WishlistTheme[] vals = values();
        return ord >= 0 && ord < vals.length ? vals[ord] : COZY_DECOR;
    }
}
