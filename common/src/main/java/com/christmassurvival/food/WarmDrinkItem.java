package com.christmassurvival.food;

import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Festive warm drink served in a reusable Ceramic Mug that clears Frost, dries Soaked,
 * and fills the player's Hearth Glow reserve.
 */
public class WarmDrinkItem extends Item {
    private final float frostClear;
    private final float glowGain;
    private final float drySoaked;
    private final boolean karmaEggnog;
    private final boolean shareableWithVillager;
    private final String tooltipKey;

    public WarmDrinkItem(Properties properties, float frostClear, float glowGain, float drySoaked,
                         boolean karmaEggnog, boolean shareableWithVillager, String tooltipKey) {
        super(properties);
        this.frostClear = frostClear;
        this.glowGain = glowGain;
        this.drySoaked = drySoaked;
        this.karmaEggnog = karmaEggnog;
        this.shareableWithVillager = shareableWithVillager;
        this.tooltipKey = tooltipKey;
    }

    public boolean isShareableWithVillager() {
        return shareableWithVillager;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        return FoodPlacement.tryPlaceMug(context, MugType.fromItem(this));
    }

    /** Shared server-side warmth, sound, and karma effects for drinking from hand or a placed mug cluster. */
    public void applyDrinkEffects(Level level, LivingEntity entity) {
        if (level.isClientSide()) return;
        ThermalManager.applyWarmth(entity, frostClear, glowGain, drySoaked);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.7f, 1.15f);

        if (karmaEggnog && entity instanceof ServerPlayer sp) {
            KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(sp));
            if (tier.isNaughty()) {
                sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 10, 0));
                sp.displayClientMessage(
                        Component.translatable("message.christmassurvival.spiked_eggnog").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC),
                        true);
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        applyDrinkEffects(level, entity);

        if (entity instanceof Player player && !player.getAbilities().instabuild && ModItems.CERAMIC_MUG != null) {
            ItemStack mug = new ItemStack(ModItems.CERAMIC_MUG.get());
            if (result.isEmpty()) {
                return mug;
            }
            if (!player.getInventory().add(mug)) {
                player.drop(mug, false);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (tooltipKey != null) {
            tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.christmassurvival.placeable_mug").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
