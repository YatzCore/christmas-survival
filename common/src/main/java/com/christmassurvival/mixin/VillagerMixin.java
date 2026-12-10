package com.christmassurvival.mixin;

import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void christmassurvival$applyHolidayKarmaPrices(Player player, CallbackInfo ci) {
        if (!ChristmasSeason.isPerksActive()) return;
        if (!(player instanceof ServerPlayer sp)) return;

        KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(sp));
        int delta = ChristmasSeason.villagerPriceDeltaForTier(tier);
        if (delta == 0) return;

        AbstractVillager self = (AbstractVillager) (Object) this;
        for (MerchantOffer offer : self.getOffers()) {
            offer.addToSpecialPriceDiff(delta);
        }
    }
}
