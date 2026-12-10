package com.christmassurvival.tree;

public enum TreeDecorationSlot {
    BAUBLES("baubles"),
    ORNAMENTS("ornaments"),
    STAR("star"),
    TINSEL("tinsel"),
    GARLAND("garland"),
    LIGHTS("lights"),
    BOWS("bows");

    private final String id;

    TreeDecorationSlot(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getNameKey() {
        return "tree.christmassurvival.slot." + id;
    }

    public String getBonusKey() {
        return "tree.christmassurvival.bonus." + id;
    }

    public static TreeDecorationSlot byId(String id) {
        for (TreeDecorationSlot slot : values()) {
            if (slot.id.equals(id)) return slot;
        }
        return BAUBLES;
    }
}
