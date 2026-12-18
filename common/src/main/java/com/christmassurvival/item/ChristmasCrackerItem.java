package com.christmassurvival.item;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.ritual.CrackerJokes;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Festive pullable Christmas Cracker: pull with another player (right-click them) or solo!
 * Pops with confetti, awards a dyeable Paper Party Crown + small festive treat, and shares a dad joke.
 */
public class ChristmasCrackerItem extends Item {
    private static final int[] CROWN_COLORS = {
            0xD62828, 0x2A9D8F, 0xE9C46A, 0x3A86FF, 0x9B5DE5, 0xF15BB5, 0x00BBF9, 0xF77F00
    };

    public ChristmasCrackerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player partner)) return InteractionResult.PASS;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        popCracker((ServerPlayer) player, partner instanceof ServerPlayer sp ? sp : null, stack);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            popCracker(sp, null, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void popCracker(ServerPlayer puller, ServerPlayer partner, ItemStack stack) {
        ServerLevel level = puller.serverLevel();
        RandomSource rand = level.random;

        if (!puller.getAbilities().instabuild) {
            stack.shrink(1);
        }

        level.playSound(null, puller.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.9f, 1.2f);
        level.playSound(null, puller.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.7f, 1.4f);

        level.sendParticles(ParticleTypes.FIREWORK,
                puller.getX(), puller.getY() + 1.35, puller.getZ(),
                26, 0.55, 0.45, 0.55, 0.14);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                puller.getX(), puller.getY() + 1.2, puller.getZ(),
                12, 0.5, 0.4, 0.5, 0.04);

        giveCrownAndTreat(puller, rand);
        if (partner != null) {
            giveCrownAndTreat(partner, rand);
            KarmaManager.recordDeed(puller, DeedType.SHARE_CRACKER, DeedType.SHARE_CRACKER.getDefaultDelta());
            KarmaManager.recordDeed(partner, DeedType.SHARE_CRACKER, DeedType.SHARE_CRACKER.getDefaultDelta());
        }

        Component joke = CrackerJokes.pickRandom(rand);
        Component line = Component.translatable("message.christmassurvival.cracker_pop",
                puller.getDisplayName(), joke).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.blockPosition().distSqr(puller.blockPosition()) <= 32.0 * 32.0) {
                viewer.sendSystemMessage(line);
            }
        }
    }

    private static void giveCrownAndTreat(ServerPlayer recipient, RandomSource rand) {
        if (ModWearables.PAPER_PARTY_CROWN.isBound()) {
            ItemStack crown = new ItemStack(ModWearables.PAPER_PARTY_CROWN.get());
            int color = CROWN_COLORS[rand.nextInt(CROWN_COLORS.length)];
            crown.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
            giveOrDrop(recipient, crown);
        }
        ItemStack treat = rollTreat(rand);
        if (!treat.isEmpty()) {
            giveOrDrop(recipient, treat);
        }
    }

    private static ItemStack rollTreat(RandomSource rand) {
        int roll = rand.nextInt(5);
        return switch (roll) {
            case 0 -> ModItems.CANDY_CANE != null ? new ItemStack(ModItems.CANDY_CANE.get(), 1 + rand.nextInt(2)) : new ItemStack(Items.COOKIE, 2);
            case 1 -> ModItems.CLEMENTINE != null ? new ItemStack(ModItems.CLEMENTINE.get(), 1 + rand.nextInt(2)) : new ItemStack(Items.APPLE, 1);
            case 2 -> ModItems.SUGAR_COOKIE != null ? new ItemStack(ModItems.SUGAR_COOKIE.get(), 2) : new ItemStack(Items.COOKIE, 2);
            case 3 -> ModItems.GINGERBREAD_MAN != null ? new ItemStack(ModItems.GINGERBREAD_MAN.get(), 1) : new ItemStack(Items.PUMPKIN_PIE, 1);
            default -> ModItems.SPARKLER != null ? new ItemStack(ModItems.SPARKLER.get(), 1) : new ItemStack(Items.GOLD_NUGGET, 3);
        };
    }

    private static void giveOrDrop(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) {
            sp.drop(stack, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.christmas_cracker").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
