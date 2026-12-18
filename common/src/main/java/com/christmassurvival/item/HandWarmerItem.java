package com.christmassurvival.item;

import com.christmassurvival.block.GreenhouseHeaterBlock;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.thermal.HeatSources;
import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.thermal.ThermalState;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.WetClothes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vintage Brass Hand Warmer (Латунная грелка): a pocket ember tin that actively warms the player
 * passively from anywhere in their inventory, or twice as fast when held in either hand.
 * Refill by right-clicking a lit hearth/campfire/furnace or right-clicking in air with Coal,
 * Charcoal, Seasoned Firewood, or Blaze Powder.
 */
public class HandWarmerItem extends Item {
    /** Full ember charge: 10 real-world minutes (12,000 ticks) of active warming. */
    public static final int MAX_WARM_TICKS = 12_000;
    public static final int COAL_REFILL_TICKS = 6_000;
    public static final int FIREWOOD_REFILL_TICKS = 4_000;

    // Ensures at most one hand warmer burns per player per second (extra warmers act as spare reserve!)
    private static final Map<UUID, Long> LAST_HEATED_TICK = new ConcurrentHashMap<>();

    public HandWarmerItem(Properties properties) {
        super(properties);
    }

    public static boolean isWarm(ItemStack stack) {
        return remainingTicks(stack) > 0;
    }

    public static int remainingTicks(ItemStack stack) {
        if (ModDataComponents.HAND_WARMER_TICKS == null) return 0;
        Integer ticks = stack.get(ModDataComponents.HAND_WARMER_TICKS.get());
        return ticks == null ? 0 : Math.max(0, ticks);
    }

    public static void setTicks(ItemStack stack, int ticks) {
        if (ModDataComponents.HAND_WARMER_TICKS == null) return;
        int clamped = Math.max(0, Math.min(MAX_WARM_TICKS, ticks));
        if (clamped == 0) {
            stack.remove(ModDataComponents.HAND_WARMER_TICKS.get());
        } else {
            stack.set(ModDataComponents.HAND_WARMER_TICKS.get(), clamped);
        }
    }

    /** Pure helper: burn-time boost granted by a fuel item, or 0 if not valid fuel. */
    public static int fuelValueTicks(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.BLAZE_POWDER)) return MAX_WARM_TICKS;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return COAL_REFILL_TICKS;
        if (ModItems.SEASONED_FIREWOOD != null && stack.is(ModItems.SEASONED_FIREWOOD.get())) return FIREWOOD_REFILL_TICKS;
        return 0;
    }

    /** Pure helper: formats remaining ticks into a clean M:SS string. */
    public static String formatDuration(int ticks) {
        int totalSec = Math.max(1, (ticks + 19) / 20);
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return mins > 0 ? String.format("%dm %02ds", mins, secs) : (secs + "s");
    }

    private static boolean isHearthBlock(BlockState state) {
        return HeatSources.heatOf(state) != null
                || (state.getBlock() instanceof PechBlock && state.getValue(PechBlock.LIT))
                || (state.getBlock() instanceof KamenkaBlock && state.getValue(KamenkaBlock.LIT))
                || (state.getBlock() instanceof GreenhouseHeaterBlock && state.getValue(GreenhouseHeaterBlock.LIT));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        if (isHearthBlock(level.getBlockState(pos))) {
            if (remainingTicks(stack) >= MAX_WARM_TICKS - 400) {
                if (!level.isClientSide() && player != null) {
                    player.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_full")
                            .withStyle(ChatFormatting.GOLD), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide()) {
                setTicks(stack, MAX_WARM_TICKS);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.45f, 1.35f);
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                            8, 0.2, 0.2, 0.2, 0.02);
                }
                if (player != null) {
                    player.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_refilled")
                            .withStyle(ChatFormatting.GOLD), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int current = remainingTicks(stack);
        if (current >= MAX_WARM_TICKS - 200) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_full")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResultHolder.pass(stack);
        }

        // Look for fuel in the other hand first, then anywhere in inventory
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack fuelStack = player.getItemInHand(otherHand);
        int gain = fuelValueTicks(fuelStack);
        if (gain <= 0) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack cand = player.getInventory().getItem(i);
                int candGain = fuelValueTicks(cand);
                if (candGain > 0) {
                    fuelStack = cand;
                    gain = candGain;
                    break;
                }
            }
        }

        if (gain > 0) {
            if (!level.isClientSide()) {
                setTicks(stack, current + gain);
                if (!player.getAbilities().instabuild) {
                    fuelStack.shrink(1);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.7f, 1.25f);
                player.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_refilled")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_no_fuel")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!isWarm(stack) || !(entity instanceof Player player) || player.isSpectator()) return;
        boolean held = isSelected || player.getOffhandItem() == stack;

        // Subtle warm ember wisp when actively held in hand
        if (level.isClientSide()) {
            if (held && level.random.nextInt(14) == 0) {
                Vec3 look = player.getLookAngle();
                Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
                double side = (player.getOffhandItem() == stack && !isSelected) ? -0.32 : 0.32;
                Vec3 pos = player.getEyePosition().add(look.scale(0.55)).add(right.scale(side)).add(0, -0.22, 0);
                level.addParticle(level.random.nextInt(4) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                        pos.x, pos.y, pos.z, 0.0, 0.015, 0.0);
            }
            return;
        }

        if (!(player instanceof ServerPlayer sp) || player.getAbilities().instabuild) return;
        long gameTime = level.getGameTime();
        if ((gameTime % 20L) != 0L) return;

        // Deduplicate so holding multiple warmers doesn't burn all of them simultaneously
        long lastTick = LAST_HEATED_TICK.getOrDefault(sp.getUUID(), -1L);
        if (lastTick == gameTime) return;

        // Smart auto-conservation: only warm & spend fuel when chilled, wet, or exposed outdoors in winter
        ThermalState thermal = ThermalManager.getPlayerState(sp.getUUID());
        boolean coldOutdoors = ChristmasSeason.isActive()
                && level.dimension() == Level.OVERWORLD
                && level.canSeeSky(sp.blockPosition().above());
        boolean needsHeat = thermal.frost > 0.5f || thermal.soaked > 0.5f || (coldOutdoors && thermal.hearthGlow < 35f);
        if (!needsHeat) return;

        LAST_HEATED_TICK.put(sp.getUUID(), gameTime);

        if (held) {
            // Direct hand-warming: strong frost shedding, drying, and Hearth Glow
            ThermalManager.applyWarmth(sp, 4.5f, 3.5f, 3.5f);
            WetClothes.dryWornSlowly(sp, level.random);
        } else {
            // Passive pocket warming from anywhere in inventory
            ThermalManager.applyWarmth(sp, 2.0f, 1.5f, 1.5f);
        }

        int next = remainingTicks(stack) - 20;
        setTicks(stack, next);
        if (next <= 0) {
            level.playSound(null, sp.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.28f, 1.5f);
            sp.displayClientMessage(Component.translatable("message.christmassurvival.hand_warmer_cooled")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return isWarm(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(13.0f * remainingTicks(stack) / (float) MAX_WARM_TICKS));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float frac = remainingTicks(stack) / (float) MAX_WARM_TICKS;
        return frac > 0.35f ? 0xFF9C2E : 0xE04E24;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int ticks = remainingTicks(stack);
        if (ticks > 0) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.hand_warmer.warm", formatDuration(ticks))
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.christmassurvival.hand_warmer.passive")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.christmassurvival.hand_warmer.cold")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.christmassurvival.hand_warmer.refill")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
