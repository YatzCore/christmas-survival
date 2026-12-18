package com.christmassurvival.item;

import com.christmassurvival.entity.HockeyPuckEntity;
import com.christmassurvival.sports.IceSportsPhysics;
import com.christmassurvival.sports.IceSportsTeam;
import com.christmassurvival.wearable.IceSkates;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Pond Hockey Stick:
 * - Left-Click / Swing: Crisp wrist shot / pass (hits pucks directly or within stick reach!)
 * - Hold Right-Click: Wind up & charge a high-speed Slapshot (release to fire; aim slightly up for top-shelf loft!)
 * - Skate near a loose puck while holding: Smooth automatic stickhandling / dribbling!
 */
public class HockeyStickItem extends Item {
    public static final int BASE_CHARGE_TICKS = 18;
    public static final int GLOVE_CHARGE_TICKS = 13;
    public static Runnable onClientShotRelease = () -> {};

    public HockeyStickItem(Properties properties) {
        super(properties);
    }

    public static int maxChargeTicks(Player player) {
        return IceSportsTeam.hasHockeyGloves(player) ? GLOVE_CHARGE_TICKS : BASE_CHARGE_TICKS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        // Custom two-handed wind-up & slapshot animation handled in HockeyAnimation
        return UseAnim.NONE;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingUseDuration) {
        if (!(entity instanceof Player player)) return;
        int held = Math.max(1, getUseDuration(stack, entity) - remainingUseDuration);
        int maxTicks = maxChargeTicks(player);
        double charge01 = Math.min(1.0, held / (double) maxTicks);
        boolean isSlapshot = held >= 5;

        boolean hit = tryShootPuck(level, player, charge01, isSlapshot);
        if (!level.isClientSide() && hit && isSlapshot && charge01 >= 0.70) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.HOCKEY_SLAPSHOT);
        }
        if (level.isClientSide()) {
            onClientShotRelease.run();
        }
        player.swing(player.getUsedItemHand(), true);
        if (hit) {
            player.getCooldowns().addCooldown(this, isSlapshot ? 8 : 5);
        }
    }

    /** Called by Left-Click packet or quick stick swing to strike the closest puck within blade reach. */
    public static boolean tryShootPuck(Level level, Player player, boolean slapshot) {
        return tryShootPuck(level, player, slapshot ? 0.85 : 0.40, slapshot);
    }

    public static boolean tryShootPuck(Level level, Player player, double charge01, boolean slapshot) {
        HockeyPuckEntity puck = findNearestPuck(level, player, 3.1);
        if (puck == null) return false;
        strikeSpecificPuck(level, player, puck, charge01, slapshot);
        return true;
    }

    public static void strikeSpecificPuck(Level level, Player player, HockeyPuckEntity puck,
                                          double charge01, boolean slapshot) {
        if (level.isClientSide()) return;
        Vec3 look = player.getLookAngle();
        double pSpeed = Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        boolean skateBonus = IceSkates.isWearing(player) && (pSpeed > 0.30 || slapshot);
        boolean gloveBonus = IceSportsTeam.hasHockeyGloves(player);

        IceSportsPhysics.Shot3D shot = IceSportsPhysics.hockeyShotVector(
                look.x, look.y, look.z, charge01, slapshot, pSpeed, skateBonus, gloveBonus);

        puck.strike(player, shot.vx(), shot.vy(), shot.vz());
        level.playSound(null, puck.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS,
                slapshot ? 1.05f : 0.72f, slapshot ? (float) (0.78 + charge01 * 0.20) : 1.25f);
        if (level instanceof ServerLevel sl) {
            int count = slapshot ? (6 + (int) (charge01 * 10)) : 4;
            sl.sendParticles(ParticleTypes.SNOWFLAKE, puck.getX(), puck.getY() + 0.08, puck.getZ(),
                    count, 0.22, 0.10, 0.22, 0.05);
        }
    }

    @Nullable
    public static HockeyPuckEntity findNearestPuck(Level level, Player player, double radius) {
        AABB box = player.getBoundingBox().inflate(radius, 1.5, radius);
        List<HockeyPuckEntity> pucks = level.getEntitiesOfClass(HockeyPuckEntity.class, box, p -> !p.isRemoved());
        if (pucks.isEmpty()) return null;
        return pucks.stream()
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(player)))
                .orElse(null);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.hockey_stick").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
