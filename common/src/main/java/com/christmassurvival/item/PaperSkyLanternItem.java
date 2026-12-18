package com.christmassurvival.item;

import com.christmassurvival.entity.SkyLanternEntity;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Releaseable Paper Sky Lantern that drifts up toward the auroras on calm nights. */
public class PaperSkyLanternItem extends Item {
    public PaperSkyLanternItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && ModEntities.SKY_LANTERN != null) {
            boolean blizzard = ChristmasSeason.isBlizzardServer();
            SkyLanternEntity lantern = ModEntities.SKY_LANTERN.get().create(level);
            if (lantern != null) {
                Vec3 spawn = player.getEyePosition().add(player.getLookAngle().scale(0.9));
                lantern.moveTo(spawn.x, spawn.y, spawn.z, player.getYRot(), 0f);
                lantern.setCalmNight(SkyLanternEntity.isCalmNightWeather(ChristmasSeason.getServerPhase()));
                level.addFreshEntity(lantern);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.45f, 1.35f);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (player instanceof ServerPlayer sp) {
                    if (blizzard) {
                        sp.displayClientMessage(Component.translatable("message.christmassurvival.sky_lantern_blizzard")
                                .withStyle(ChatFormatting.YELLOW), true);
                    } else {
                        KarmaManager.recordDeed(sp, DeedType.RELEASE_SKY_LANTERN, DeedType.RELEASE_SKY_LANTERN.getDefaultDelta());
                        sp.displayClientMessage(Component.translatable("message.christmassurvival.sky_lantern_released")
                                .withStyle(ChatFormatting.GOLD), true);
                    }
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.paper_sky_lantern").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
