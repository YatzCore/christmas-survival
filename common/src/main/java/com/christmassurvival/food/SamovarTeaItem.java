package com.christmassurvival.food;

import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Steaming black tea poured from a boiled Samovar; grants bonus Hearth Glow with Pryaniki.
 */
public class SamovarTeaItem extends WarmDrinkItem {
    public SamovarTeaItem(Properties properties) {
        super(properties, 55f, 50f, 80f, false, false, "tooltip.christmassurvival.samovar_tea");
    }

    @Override
    public void applyDrinkEffects(Level level, LivingEntity entity) {
        super.applyDrinkEffects(level, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            com.christmassurvival.thermal.BanyaManager.onTea(sp);
            if (SamovarTeaBonus.hasPryanikBonus(sp, level.getGameTime())) {
                ThermalManager.applyWarmth(sp, 15f, 35f, 0f);
                sp.displayClientMessage(
                        Component.translatable("message.christmassurvival.samovar_pryanik_bonus").withStyle(ChatFormatting.GOLD),
                        true);
            }
        }
    }
}
