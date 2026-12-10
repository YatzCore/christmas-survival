package com.christmassurvival.item;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.thermal.BanyaManager;
import com.christmassurvival.thermal.BanyaRules;
import com.christmassurvival.thermal.ProrubManager;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import com.christmassurvival.registry.ModParticles;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Banya venik (bath whisk): birch heals, oak holds the heat and hardens, nettle stings the blood awake.
 *
 * <p>Soak it on a hot kamenka first: a soaked venik works fully for {@link #SOAK_USES} whips, a dry one at half
 * strength and wears out twice as fast. Use it on yourself in the steam, or right-click someone else in the steam
 * to steam them (a good deed). A nettle venik also stings outside the banya and makes a harmless multiplayer
 * "weapon": its hits do at most a quarter heart and never take anyone below one heart.</p>
 */
public class VenikItem extends Item {
    public static final int SOAK_USES = 8;
    private static final String SOAK_TAG = "Soak";
    public static final float NETTLE_STING = 0.5f;

    public enum Kind {
        BIRCH("venik", 0.0f),
        OAK("oak_venik", 0.0f),
        NETTLE("nettle_venik", NETTLE_STING);

        final String id;
        /** Most damage a melee hit with this venik may do (before a critical hit). */
        final float hitCap;

        Kind(String id, float hitCap) {
            this.id = id;
            this.hitCap = hitCap;
        }
    }

    private final Kind kind;

    public VenikItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    // ---- soaking -------------------------------------------------------------------------------------------

    public static void soak(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(SOAK_TAG, SOAK_USES));
    }

    public static int soakLeft(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(SOAK_TAG);
    }

    /** Uses up one soaked whip; false when the venik is dry. */
    private static boolean useSoak(ItemStack stack) {
        int left = soakLeft(stack);
        if (left <= 0) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (left <= 1) tag.remove(SOAK_TAG);
            else tag.putInt(SOAK_TAG, left - 1);
        });
        return true;
    }

    // ---- using it ------------------------------------------------------------------------------------------

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
            return InteractionResultHolder.pass(stack);
        }
        if (BanyaManager.steamAt(sl, BanyaManager.bodyPos(sp)).active()) {
            whip(sl, sp, sp, stack, hand);
            return InteractionResultHolder.consume(stack);
        }
        if (kind == Kind.NETTLE) {
            sting(sl, sp, sp);
            sp.getCooldowns().addCooldown(this, 20);
            wear(stack, sp, hand, 1);
            return InteractionResultHolder.consume(stack);
        }
        say(sp, Component.translatable("message.christmassurvival.venik_need_banya").withStyle(ChatFormatting.YELLOW));
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        // Always consume, so right-clicking someone never also whips yourself
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(player.level() instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (sp.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
        ItemStack held = sp.getItemInHand(hand);

        if (BanyaManager.steamAt(sl, BanyaManager.bodyPos(target)).active()) {
            whip(sl, sp, target, held, hand);
            if (target instanceof ServerPlayer other && other != sp) {
                KarmaManager.recordDeed(sp, DeedType.STEAM_A_FRIEND);
                say(other, Component.translatable("message.christmassurvival.venik_steamed_by", sp.getDisplayName())
                        .withStyle(ChatFormatting.GOLD));
            }
        } else if (kind == Kind.NETTLE) {
            sting(sl, sp, target);
            sp.getCooldowns().addCooldown(this, 15);
            wear(held, sp, hand, 1);
        } else {
            say(sp, Component.translatable("message.christmassurvival.venik_need_banya").withStyle(ChatFormatting.YELLOW));
        }
        return InteractionResult.CONSUME;
    }

    /** One whip in the steam, on yourself or on someone else. */
    private void whip(ServerLevel level, ServerPlayer user, LivingEntity target, ItemStack stack, InteractionHand hand) {
        boolean soaked = useSoak(stack);
        // Lying on the polok while someone works the venik is the real thing
        boolean onPolok = target.getVehicle() instanceof com.christmassurvival.entity.SeatEntity;
        float power = (soaked ? 1.0f : 0.5f) * (onPolok ? 1.25f : 1.0f);
        long now = level.getGameTime();
        ServerPlayer targetPlayer = target instanceof ServerPlayer p ? p : null;
        boolean contrast = BanyaManager.hasContrast(targetPlayer, now) || ProrubManager.hasRecentPlunge(targetPlayer, now);
        int effectTicks = Math.round(20 * 30 * power);

        float heat = switch (kind) {
            case BIRCH -> {
                target.heal((contrast ? 5.0f : 3.0f) * power);
                yield 5f;
            }
            case OAK -> {
                target.heal(2.0f * power);
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, effectTicks, 0));
                yield 8f;
            }
            case NETTLE -> {
                sting(level, user, target);
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, effectTicks, 0));
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, effectTicks, 0));
                yield 6f;
            }
        };
        if (targetPlayer != null) {
            BanyaManager.addHeat(targetPlayer, heat);
            ThermalManager.applyWarmth(targetPlayer, 15f, 10f, 20f);
        }

        user.getCooldowns().addCooldown(this, soaked ? 20 : 30);
        wear(stack, user, hand, soaked ? 1 : 2);
        if (!soaked) {
            say(user, Component.translatable("message.christmassurvival.venik_dry").withStyle(ChatFormatting.GRAY));
        }

        level.playSound(null, target.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1.0f, 1.25f);
        ParticleOptions leaf = ModParticles.VENIK_LEAF != null ? ModParticles.VENIK_LEAF.get() : ParticleTypes.COMPOSTER;
        level.sendParticles(leaf, target.getX(), target.getY(0.6), target.getZ(), soaked ? 6 : 12, 0.35, 0.4, 0.35, 0.08);
        if (soaked) level.sendParticles(BanyaManager.steamParticle(), target.getX(), target.getY(0.6), target.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
        if (soaked) {
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.35f, 1.6f);
            level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY(0.7), target.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
        }
    }

    /**
     * A nettle sting: a quarter heart at most, never below one heart. Stinging another player counts as their
     * attack, so server PvP and team friendly-fire rules decide whether it lands.
     */
    private static void sting(ServerLevel level, ServerPlayer user, LivingEntity target) {
        float dmg = BanyaRules.stingDamage(target.getHealth(), NETTLE_STING);
        boolean immune = target instanceof Player p && p.getAbilities().instabuild;
        boolean landed = true;
        if (dmg > 0f && !immune) {
            DamageSource source = target instanceof Player && target != user
                    ? level.damageSources().playerAttack(user)
                    : level.damageSources().sweetBerryBush();
            landed = target.hurt(source, dmg);
        }
        if (!landed && target != user) return;
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, SoundSource.PLAYERS, 0.8f, 1.3f);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
        if (target instanceof ServerPlayer sp) {
            say(sp, Component.translatable("message.christmassurvival.nettle_sting").withStyle(ChatFormatting.GREEN));
        }
    }

    private static void say(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    private static void wear(ItemStack stack, ServerPlayer user, InteractionHand hand, int amount) {
        if (user.getAbilities().instabuild) return;
        stack.hurtAndBreak(amount, user, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }

    // ---- hitting with it -----------------------------------------------------------------------------------

    /** Melee hits are capped so a venik never kills: nettle stings for a quarter heart, birch and oak only slap. */
    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (target instanceof LivingEntity living) {
            return BanyaRules.cappedHitBonus(damage, living.getHealth(), kind.hitCap);
        }
        return 0f;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (kind == Kind.NETTLE && target.level() instanceof ServerLevel level) {
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, SoundSource.PLAYERS, 0.8f, 1.3f);
            level.sendParticles(ParticleTypes.COMPOSTER, target.getX(), target.getY(0.6), target.getZ(), 5, 0.3, 0.3, 0.3, 0.02);
            if (target instanceof ServerPlayer sp) {
                say(sp, Component.translatable("message.christmassurvival.nettle_sting").withStyle(ChatFormatting.GREEN));
                if (BanyaManager.steamAt(level, sp.blockPosition()).active()) BanyaManager.addHeat(sp, 3f);
            }
        }
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(attacker instanceof Player p && p.getAbilities().instabuild)) {
            stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival." + kind.id).withStyle(ChatFormatting.GREEN));
        if (kind == Kind.NETTLE) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.nettle_venik_weapon").withStyle(ChatFormatting.DARK_GREEN));
        }
        int soak = soakLeft(stack);
        tooltip.add(soak > 0
                ? Component.translatable("tooltip.christmassurvival.venik_soaked", soak).withStyle(ChatFormatting.AQUA)
                : Component.translatable("tooltip.christmassurvival.venik_dry").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
