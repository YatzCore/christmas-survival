package com.christmassurvival.food;

import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Shared food item for Eastern European winter dishes with optional bowl return, warmth gain,
 * tooltip, and server-side on-eat hook.
 */
public class EasternFoodItem extends Item {
    private final boolean returnBowl;
    private final float frostClear;
    private final float glowGain;
    private final float drySoaked;
    private final @Nullable String tooltipKey;
    private final @Nullable Consumer<ServerPlayer> onEaten;
    /** What is left in the hand after eating (a clay pot), instead of a bowl. */
    private @Nullable java.util.function.Supplier<? extends Item> container;
    /** Optional placed block when right-clicking a sturdy top surface. */
    private @Nullable java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> placedBlock;
    private net.minecraft.sounds.SoundEvent placeSound = net.minecraft.sounds.SoundEvents.WOOL_PLACE;

    public EasternFoodItem(Properties properties, boolean returnBowl,
                           float frostClear, float glowGain, float drySoaked,
                           @Nullable String tooltipKey, @Nullable Consumer<ServerPlayer> onEaten) {
        super(properties);
        this.returnBowl = returnBowl;
        this.frostClear = frostClear;
        this.glowGain = glowGain;
        this.drySoaked = drySoaked;
        this.tooltipKey = tooltipKey;
        this.onEaten = onEaten;
    }

    /** Hands back this container (for example the clay pot of a stove dish) when eaten. */
    private boolean drink;

    /** Drunk rather than eaten. */
    public EasternFoodItem drink() {
        this.drink = true;
        return this;
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return drink ? net.minecraft.world.item.UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public net.minecraft.sounds.SoundEvent getEatingSound() {
        return drink ? net.minecraft.sounds.SoundEvents.GENERIC_DRINK : super.getEatingSound();
    }

    public EasternFoodItem withContainer(java.util.function.Supplier<? extends Item> container) {
        this.container = container;
        return this;
    }

    public EasternFoodItem placeable(java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> block,
                                     net.minecraft.sounds.SoundEvent placeSound) {
        this.placedBlock = block;
        this.placeSound = placeSound;
        return this;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        if (placedBlock != null) {
            return FoodPlacement.tryPlaceBlock(context, placedBlock, placeSound);
        }
        return super.useOn(context);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            if (frostClear > 0f || glowGain > 0f || drySoaked > 0f) {
                ThermalManager.applyWarmth(entity, frostClear, glowGain, drySoaked);
            }
            if (onEaten != null && entity instanceof ServerPlayer sp) {
                onEaten.accept(sp);
            }
        }
        if ((returnBowl || container != null) && entity instanceof Player player && !player.getAbilities().instabuild) {
            ItemStack bowl = new ItemStack(container != null ? container.get() : Items.BOWL);
            if (result.isEmpty()) {
                return bowl;
            }
            if (!player.getInventory().add(bowl)) {
                player.drop(bowl, false);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (tooltipKey != null) {
            tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GOLD));
        }
        if (placedBlock != null) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.placeable_food").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
