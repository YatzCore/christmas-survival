package com.christmassurvival.fishing;

import net.minecraft.world.item.ItemStack;

/**
 * The lure fitted to an ice fishing rod. The lure decides which fish come to the hole; the bait beside it on the
 * rod only decides how soon they bite. A rod with no lure fishes at the plain odds.
 *
 * <ul>
 *   <li>Mormyshka: a tiny jig with a bead, for perch and smelt.</li>
 *   <li>Blesna: a flashing spoon, for pike (big perch hit it too).</li>
 *   <li>Stukalka: a heavy bottom knocker, for burbot and sturgeon in deep water.</li>
 * </ul>
 */
public enum FishingLure {
    //          id            perch  smelt  pike  burbot sturgeon
    NONE("none",            1.0f,  1.0f,  1.0f,  1.0f,  1.0f),
    MORMYSHKA("mormyshka",  1.7f,  2.0f,  0.35f, 0.5f,  0.6f),
    BLESNA("blesna",        1.15f, 0.3f,  3.2f,  0.6f,  0.7f),
    STUKALKA("stukalka",    0.55f, 0.3f,  0.8f,  3.2f,  2.0f);

    private final String id;
    private final float perch, smelt, pike, burbot, sturgeon;

    FishingLure(String id, float perch, float smelt, float pike, float burbot, float sturgeon) {
        this.id = id;
        this.perch = perch;
        this.smelt = smelt;
        this.pike = pike;
        this.burbot = burbot;
        this.sturgeon = sturgeon;
    }

    public String id() { return id; }

    /** How much more (or less) often this species comes to the lure than to a bare hook. */
    public float weight(WinterFishSpecies species) {
        return switch (species) {
            case PERCH -> perch;
            case FROST_SMELT -> smelt;
            case PIKE -> pike;
            case BURBOT -> burbot;
            case STURGEON -> sturgeon;
        };
    }

    public static FishingLure byId(String id) {
        if (id == null) return NONE;
        for (FishingLure l : values()) {
            if (l.id.equals(id)) return l;
        }
        return NONE;
    }

    public static FishingLure fromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return NONE;
        return stack.getItem() instanceof FishingLureItem item ? item.lure() : NONE;
    }
}
