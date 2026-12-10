package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

/**
 * Smoked or cured winter fish carrying {@link CookedFishData} (species, catch weight, trophy status, angler name).
 * Scales nutrition, saturation, warmth, and table portion count (1..6) with fish size, and can be placed onto
 * sturdy top surfaces as a carvable wooden platter.
 */
public class CookedWinterFishItem extends Item {
    private final boolean cured;

    public CookedWinterFishItem(Properties properties, boolean cured) {
        super(properties);
        this.cured = cured;
    }

    public boolean isCured() {
        return cured;
    }

    /** Builds a smoked or cured stack from a raw {@link WinterFishItem} stack, preserving weight & species. */
    public static ItemStack fromRawFish(ItemStack rawFish, boolean cured) {
        Item item = cured ? ModItems.DRIED_WINTER_FISH.get() : ModItems.SMOKED_WINTER_FISH.get();
        return applyFromRawFish(new ItemStack(item), rawFish, cured);
    }

    /** Copies species & catch weight from {@code rawFish} onto {@code target} and updates its food properties. */
    public static ItemStack applyFromRawFish(ItemStack target, ItemStack rawFish, boolean cured) {
        WinterFishSpecies species = rawFish.getItem() instanceof WinterFishItem wfi
                ? wfi.getSpecies()
                : WinterFishSpecies.PERCH;
        FishCatchData catchData = ModDataComponents.FISH_CATCH != null
                ? rawFish.get(ModDataComponents.FISH_CATCH.get())
                : null;
        float weightKg = catchData != null ? catchData.weightKg() : FishFoodRules.defaultWeightKg(species);
        boolean trophy = catchData != null && catchData.trophy();
        String angler = catchData != null ? catchData.anglerName() : "";
        CookedFishData data = new CookedFishData(species.id(), weightKg, trophy, angler, cured);
        return stamp(target, data);
    }

    /** Creates an ItemStack matching the supplied {@link CookedFishData}. */
    public static ItemStack createStack(CookedFishData data) {
        Item item = data.cured() ? ModItems.DRIED_WINTER_FISH.get() : ModItems.SMOKED_WINTER_FISH.get();
        return stamp(new ItemStack(item), data);
    }

    /** Stamps {@link CookedFishData} and weight-scaled {@link DataComponents#FOOD} onto {@code stack}. */
    public static ItemStack stamp(ItemStack stack, CookedFishData data) {
        if (ModDataComponents.COOKED_FISH != null) {
            stack.set(ModDataComponents.COOKED_FISH.get(), data);
        }
        FishFoodRules.Stats stats = data.stats();
        FoodProperties.Builder fb = new FoodProperties.Builder()
                .nutrition(stats.totalNutrition())
                .saturationModifier(stats.saturationModifier());
        if (stats.fastEat()) {
            fb.fast();
            fb.effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 15, 0), 1.0f);
        }
        if (data.trophy()) {
            fb.alwaysEdible();
            fb.effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 8, 0), 1.0f);
        }
        stack.set(DataComponents.FOOD, fb.build());
        return stack;
    }

    private CookedFishData readData(ItemStack stack) {
        CookedFishData data = ModDataComponents.COOKED_FISH != null ? stack.get(ModDataComponents.COOKED_FISH.get()) : null;
        if (data != null) return data;
        return new CookedFishData(WinterFishSpecies.PERCH.id(),
                FishFoodRules.defaultWeightKg(WinterFishSpecies.PERCH), false, "", cured);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ModBlocks.PLACED_COOKED_FISH == null) return InteractionResult.PASS;
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        Level level = ctx.getLevel();
        BlockPlaceContext placeCtx = new BlockPlaceContext(ctx);
        BlockPos clickedPos = ctx.getClickedPos();
        boolean clickedReplaceable = level.getBlockState(clickedPos).canBeReplaced(placeCtx);
        if (ctx.getClickedFace() != Direction.UP && !clickedReplaceable) {
            return InteractionResult.PASS;
        }
        if (!placeCtx.canPlace()) {
            return InteractionResult.PASS;
        }

        PlacedCookedFishBlock block = ModBlocks.PLACED_COOKED_FISH.get();
        BlockState candidate = block.getStateForPlacement(placeCtx);
        if (candidate == null) return InteractionResult.PASS;

        CookedFishData data = readData(ctx.getItemInHand());
        BlockState state = candidate.setValue(PlacedCookedFishBlock.PORTIONS, data.stats().portions());
        BlockPos placePos = placeCtx.getClickedPos();
        if (!state.canSurvive(level, placePos)) {
            return InteractionResult.PASS;
        }
        if (!level.isUnobstructed(state, placePos, CollisionContext.of(player))) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            level.setBlock(placePos, state, Block.UPDATE_ALL);
            if (level.getBlockEntity(placePos) instanceof PlacedCookedFishBlockEntity be) {
                be.initFromData(data);
                level.sendBlockUpdated(placePos, state, state, Block.UPDATE_ALL);
            }
            level.playSound(null, placePos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.05f);
            level.gameEvent(GameEvent.BLOCK_PLACE, placePos, GameEvent.Context.of(player, state));
            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        CookedFishData data = readData(stack);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            FishFoodRules.Stats stats = data.stats();
            if (stats.frostClear() > 0f || stats.glowGain() > 0f || stats.drySoaked() > 0f) {
                ThermalManager.applyWarmth(entity, stats.frostClear(), stats.glowGain(), stats.drySoaked());
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CookedFishData data = ModDataComponents.COOKED_FISH != null ? stack.get(ModDataComponents.COOKED_FISH.get()) : null;
        if (data != null) {
            Component speciesName = Component.translatable(data.speciesOrDefault().translationKey());
            if (data.trophy()) {
                tooltip.add(Component.translatable("tooltip.christmassurvival.cooked_fish_trophy",
                        speciesName, data.formattedWeight()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else {
                tooltip.add(Component.translatable("tooltip.christmassurvival.cooked_fish_species",
                        speciesName, data.formattedWeight()).withStyle(ChatFormatting.AQUA));
            }
            if (!data.anglerName().isEmpty()) {
                tooltip.add(Component.translatable("tooltip.christmassurvival.fish_angler", data.anglerName())
                        .withStyle(ChatFormatting.GRAY));
            }
            FishFoodRules.Stats stats = data.stats();
            tooltip.add(Component.translatable("tooltip.christmassurvival.cooked_fish_portions",
                    stats.portions(), stats.totalNutrition()).withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable(cured
                ? "tooltip.christmassurvival.dried_winter_fish"
                : "tooltip.christmassurvival.smoked_winter_fish").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.christmassurvival.placeable_food")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
