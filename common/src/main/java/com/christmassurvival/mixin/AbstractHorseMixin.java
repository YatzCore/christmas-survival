package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import com.christmassurvival.wearable.PetGear;
import com.christmassurvival.wearable.PetGearHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Horse-taming deed + a synced, saved pet-gear slot (Reindeer Tack), separate from saddle and horse armor. */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseMixin implements PetGearHolder {
    @Unique
    private static final EntityDataAccessor<ItemStack> CHRISTMASSURVIVAL$PET_GEAR =
            SynchedEntityData.defineId(AbstractHorse.class, EntityDataSerializers.ITEM_STACK);

    @Inject(method = "tameWithName", at = @At("TAIL"))
    private void christmassurvival$onHorseTamed(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer serverPlayer) {
            SurveillanceTracker.onPetTamed(serverPlayer);
        }
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void christmassurvival$definePetGear(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CHRISTMASSURVIVAL$PET_GEAR, ItemStack.EMPTY);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void christmassurvival$savePetGear(CompoundTag tag, CallbackInfo ci) {
        ItemStack gear = christmassurvival$getPetGear();
        if (!gear.isEmpty()) tag.put(PetGear.NBT_KEY, gear.save(((AbstractHorse) (Object) this).registryAccess()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void christmassurvival$loadPetGear(CompoundTag tag, CallbackInfo ci) {
        christmassurvival$setPetGear(tag.contains(PetGear.NBT_KEY)
                ? ItemStack.parse(((AbstractHorse) (Object) this).registryAccess(), tag.getCompound(PetGear.NBT_KEY)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
    }

    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void christmassurvival$dropPetGear(CallbackInfo ci) {
        PetGear.dropOnDeath((AbstractHorse) (Object) this);
    }

    @Override
    public ItemStack christmassurvival$getPetGear() {
        return ((AbstractHorse) (Object) this).getEntityData().get(CHRISTMASSURVIVAL$PET_GEAR);
    }

    @Override
    public void christmassurvival$setPetGear(ItemStack stack) {
        ((AbstractHorse) (Object) this).getEntityData().set(CHRISTMASSURVIVAL$PET_GEAR, stack);
    }
}
