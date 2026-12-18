package com.christmassurvival.entity.wildlife;

import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure customization, snowball-fight, and defense rules for Customizable Friendly Snowmen (Снеговик).
 */
public final class FriendlySnowmanRules {
    public enum HatType {
        NONE(0), BUCKET(1), USHANKA(2), SANTA_HAT(3);
        public final int id;
        HatType(int id) { this.id = id; }
        public static HatType byId(int id) {
            for (HatType t : values()) if (t.id == id) return t;
            return NONE;
        }
    }

    public enum HeldProp {
        NONE(0), BROOM(1), LANTERN(2);
        public final int id;
        HeldProp(int id) { this.id = id; }
        public static HeldProp byId(int id) {
            for (HeldProp p : values()) if (p.id == id) return p;
            return NONE;
        }
    }

    private FriendlySnowmanRules() {}

    /** Items that awaken a 2-block-tall snow stack into a Friendly Snowman. */
    public static boolean isBuildCatalyst(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.CARROT)
                || stack.is(Items.COAL)
                || stack.is(Items.CHARCOAL)
                || stack.is(Items.STICK)
                || stack.is(Items.BUCKET)
                || ModWearables.KNIT_SCARF.matches(stack)
                || ModWearables.USHANKA.matches(stack)
                || ModWearables.SANTA_HAT.matches(stack);
    }

    public static boolean isLanternItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.LANTERN)
                || stack.is(Items.SOUL_LANTERN)
                || (ModBlocks.ICE_LANTERN != null && stack.is(ModBlocks.ICE_LANTERN.get().asItem()))
                || (ModBlocks.CARVED_ICE_LANTERN != null && stack.is(ModBlocks.CARVED_ICE_LANTERN.get().asItem()));
    }

    public static boolean isDefenseTarget(LivingEntity target) {
        if (target == null || !target.isAlive()) return false;
        if (target instanceof EvilSnowmanEntity || target instanceof BlizzWispEntity || target instanceof KrampusEntity) {
            return true;
        }
        return target instanceof Enemy && !(target instanceof Creeper);
    }

    public static boolean isPlayfulTarget(Player player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.isSecondaryUseActive()) return false;
        return player.getMainHandItem().is(Items.SNOWBALL) || player.getOffhandItem().is(Items.SNOWBALL);
    }
}
