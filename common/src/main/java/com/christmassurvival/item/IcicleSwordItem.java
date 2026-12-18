package com.christmassurvival.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A big icicle broken off a roof, used as a sword. Sharp (like a stone sword, a bit faster) and chills
 * what it hits, but it is only ice: it breaks after a couple dozen hits and melts in warm places.
 */
public class IcicleSwordItem extends SwordItem {
    public static final Tier ICE = new Tier() {
        @Override public int getUses() { return 24; }
        @Override public float getSpeed() { return 1.5f; }
        @Override public float getAttackDamageBonus() { return 1.0f; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_WOODEN_TOOL; }
        @Override public int getEnchantmentValue() { return 1; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    };

    public IcicleSwordItem(Item.Properties properties) {
        // 1 (hand) + 3 + 1 (tier) = 5 damage, slightly faster swings than a normal sword
        super(ICE, properties.attributes(SwordItem.createAttributes(ICE, 3, -2.2f)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), attacker);
        if (target.canFreeze()) {
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 60));
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return (com.christmassurvival.registry.ModItems.FROSTLIGHT_SHARD != null
                && repair.is(com.christmassurvival.registry.ModItems.FROSTLIGHT_SHARD.get()))
                || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!(level instanceof ServerLevel serverLevel) || level.getGameTime() % 40L != 0L) return;
        boolean hot = level.dimensionType().ultraWarm()
                || entity.isOnFire()
                || level.getBiome(entity.blockPosition()).value().getBaseTemperature() > 1.0f;
        if (!hot) return;
        // Melting away
        ServerPlayer player = entity instanceof ServerPlayer sp ? sp : null;
        stack.hurtAndBreak(1, serverLevel, player, item -> level.playSound(null, entity.blockPosition(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4f, 1.6f));
    }
}
