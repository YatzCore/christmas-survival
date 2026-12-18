package com.christmassurvival.sports;

import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Two-team system (Red vs Blue) for Frozen Lake Pond Hockey and Lake Curling.
 * Teams are resolved automatically from explicit match selection or any worn Red/Blue hockey gear or team flag.
 */
public enum IceSportsTeam implements StringRepresentable {
    RED("red", 0xFFE03638, 0xFFFF7A7A, ChatFormatting.RED),
    BLUE("blue", 0xFF2F7BE5, 0xFF84C1FF, ChatFormatting.BLUE);

    private final String id;
    private final int argb;
    private final int highlightArgb;
    private final ChatFormatting chatColor;

    IceSportsTeam(String id, int argb, int highlightArgb, ChatFormatting chatColor) {
        this.id = id;
        this.argb = argb;
        this.highlightArgb = highlightArgb;
        this.chatColor = chatColor;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public int argb() {
        return argb;
    }

    public int highlightArgb() {
        return highlightArgb;
    }

    public ChatFormatting chatColor() {
        return chatColor;
    }

    public IceSportsTeam opposite() {
        return this == RED ? BLUE : RED;
    }

    public static IceSportsTeam fromOrdinal(int ord) {
        return ord == 1 ? BLUE : RED;
    }

    /** Resolves a player's team from explicit match assignment first, then worn gear / team flag / offhand flag. */
    @Nullable
    public static IceSportsTeam resolveTeam(Player player, @Nullable IceSportsTeam explicitOverride) {
        if (explicitOverride != null) return explicitOverride;
        return detectFromGear(player);
    }

    /** Detects team from any worn hockey gear, pinned/equipped team flag, or held team flag. */
    @Nullable
    public static IceSportsTeam detectFromGear(Player player) {
        if (player == null) return null;
        // Check offhand & mainhand team flags first so holding a flag overrides cleanly
        IceSportsTeam held = teamOfStack(player.getOffhandItem());
        if (held != null) return held;
        held = teamOfStack(player.getMainHandItem());
        if (held != null) return held;

        for (ItemStack stack : WearableQuery.allWorn(player, true)) {
            IceSportsTeam t = teamOfStack(stack);
            if (t != null) return t;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            IceSportsTeam t = teamOfStack(player.getItemBySlot(slot));
            if (t != null) return t;
        }
        return null;
    }

    @Nullable
    public static IceSportsTeam teamOfStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        if (path.startsWith("hockey_helmet_") || path.startsWith("hockey_jersey_")
                || path.startsWith("hockey_pads_") || path.startsWith("hockey_gloves_")
                || path.startsWith("team_flag_")) {
            if (path.endsWith("_red")) return RED;
            if (path.endsWith("_blue")) return BLUE;
        }
        return null;
    }

    public static boolean hasHockeyGloves(Player player) {
        if (player == null) return false;
        for (ItemStack s : WearableQuery.allWorn(player, true)) {
            if (ModWearables.HOCKEY_GLOVES_RED.matches(s) || ModWearables.HOCKEY_GLOVES_BLUE.matches(s)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasHockeyPads(Player player) {
        if (player == null) return false;
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        return ModWearables.HOCKEY_PADS_RED.matches(legs) || ModWearables.HOCKEY_PADS_BLUE.matches(legs);
    }

    public static boolean hasHockeyHelmet(Player player) {
        if (player == null) return false;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return ModWearables.HOCKEY_HELMET_RED.matches(head) || ModWearables.HOCKEY_HELMET_BLUE.matches(head);
    }

    public static boolean hasHockeyJersey(Player player) {
        if (player == null) return false;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return ModWearables.HOCKEY_JERSEY_RED.matches(chest) || ModWearables.HOCKEY_JERSEY_BLUE.matches(chest);
    }

    public static boolean hasAnySportsGear(Player player) {
        if (player == null) return false;
        return detectFromGear(player) != null;
    }
}
