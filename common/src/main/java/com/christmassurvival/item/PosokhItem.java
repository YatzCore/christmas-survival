package com.christmassurvival.item;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Ded Moroz's crystalline frost staff ("Posokh"):
 * - Right-click toward air/water freezes a 6-block walkable path of {@link LakeIceBlock}.
 * - Striking the ground (or sneaking) releases a 6-block frost nova slowing and chilling nearby mobs.
 */
public class PosokhItem extends Item {
    public static final int COOLDOWN_TICKS = 40;
    public static final int ICE_BRIDGE_LENGTH = 6;
    public static final double NOVA_RADIUS = 6.0;

    public PosokhItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel sl) {
            if (player.isShiftKeyDown()) {
                triggerFrostNova(sl, player, player.blockPosition());
            } else {
                int frozen = freezeWaterPath(sl, player);
                if (frozen == 0) {
                    triggerFrostNova(sl, player, player.blockPosition());
                }
            }
            EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            stack.hurtAndBreak(1, player, slot);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel sl) {
            BlockPos hit = context.getClickedPos();
            if (player.isShiftKeyDown()) {
                triggerFrostNova(sl, player, hit);
            } else {
                int frozen = freezeWaterPath(sl, player);
                if (frozen == 0) {
                    triggerFrostNova(sl, player, hit);
                }
            }
            EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            context.getItemInHand().hurtAndBreak(1, player, slot);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private int freezeWaterPath(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        if (horiz.lengthSqr() < 1e-4) {
            Direction dir = player.getDirection();
            horiz = new Vec3(dir.getStepX(), 0.0, dir.getStepZ());
        } else {
            horiz = horiz.normalize();
        }

        int count = 0;
        BlockState lakeIce = ModBlocks.LAKE_ICE.get().defaultBlockState();
        int baseY = player.blockPosition().getY();
        for (int step = 1; step <= ICE_BRIDGE_LENGTH; step++) {
            double cx = player.getX() + horiz.x * step;
            double cz = player.getZ() + horiz.z * step;
            for (int dy = -2; dy <= 1; dy++) {
                BlockPos center = BlockPos.containing(cx, baseY + dy, cz);
                if (tryFreezeColumn(level, center, lakeIce)) {
                    count++;
                }
                // 3-wide bridge for comfortable crossing
                BlockPos left = BlockPos.containing(cx - horiz.z, baseY + dy, cz + horiz.x);
                BlockPos right = BlockPos.containing(cx + horiz.z, baseY + dy, cz - horiz.x);
                if (tryFreezeColumn(level, left, lakeIce)) count++;
                if (tryFreezeColumn(level, right, lakeIce)) count++;
            }
        }
        if (count > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.8f, 1.35f);
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    player.getX() + horiz.x * 2.5, player.getY() + 0.5, player.getZ() + horiz.z * 2.5,
                    22, 1.4, 0.3, 1.4, 0.03);
        }
        return count;
    }

    private boolean tryFreezeColumn(ServerLevel level, BlockPos pos, BlockState lakeIce) {
        BlockState current = level.getBlockState(pos);
        if (com.christmassurvival.season.WorldSnowEngine.isFreezableWater(current)
                && level.getBlockState(pos.above()).isAir()) {
            com.christmassurvival.season.WorldSnowEngine.trimSubmergedAlgaeBelow(level, pos, current);
            level.setBlockAndUpdate(pos, lakeIce);
            return true;
        }
        return false;
    }

    private void triggerFrostNova(ServerLevel level, Player owner, BlockPos center) {
        Vec3 c = Vec3.atCenterOf(center);
        AABB box = new AABB(c, c).inflate(NOVA_RADIUS);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && e.distanceToSqr(c) <= NOVA_RADIUS * NOVA_RADIUS);
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 6, 1));
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 160));
            if (target instanceof ServerPlayer sp) {
                ThermalManager.addFrost(sp, 22);
            }
            Vec3 away = target.position().subtract(c);
            double len = Math.hypot(away.x, away.z);
            if (len > 0.05) {
                target.push((away.x / len) * 0.65, 0.25, (away.z / len) * 0.65);
            }
        }
        level.playSound(null, center, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.95f, 0.85f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 0.7, c.z, 45, 2.2, 0.4, 2.2, 0.05);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return (com.christmassurvival.registry.ModItems.FROSTLIGHT_SHARD != null
                && repair.is(com.christmassurvival.registry.ModItems.FROSTLIGHT_SHARD.get()))
                || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.posokh").withStyle(ChatFormatting.AQUA));
    }
}
