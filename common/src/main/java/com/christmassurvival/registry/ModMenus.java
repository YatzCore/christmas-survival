package com.christmassurvival.registry;

import com.christmassurvival.gift.GiftPackingMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

public final class ModMenus {
    public static Supplier<MenuType<GiftPackingMenu>> GIFT_PACKING;
    public static Supplier<MenuType<com.christmassurvival.block.PechMenu>> PECH;
    public static Supplier<MenuType<com.christmassurvival.fishing.RodTackleMenu>> ROD_TACKLE;
    public static Supplier<MenuType<com.christmassurvival.sculpt.SculptingMenu>> SCULPTING;
    public static Supplier<MenuType<com.christmassurvival.block.AdventCalendarMenu>> ADVENT_CALENDAR;

    private ModMenus() {}
}
