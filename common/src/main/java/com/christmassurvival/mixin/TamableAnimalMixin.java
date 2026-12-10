package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import com.christmassurvival.wearable.PetGear;
import com.christmassurvival.wearable.PetGearHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pet-taming deed + synced, saved pet-gear and pet-costume slots on tamable animals. */
@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin implements PetGearHolder {
    @Unique
    private static final EntityDataAccessor<ItemStack> CHRISTMASSURVIVAL$PET_GEAR =
            SynchedEntityData.defineId(TamableAnimal.class, EntityDataSerializers.ITEM_STACK);
    @Unique
    private static final EntityDataAccessor<ItemStack> CHRISTMASSURVIVAL$PET_COSTUME =
            SynchedEntityData.defineId(TamableAnimal.class, EntityDataSerializers.ITEM_STACK);

    @Inject(method = "tame", at = @At("TAIL"))
    private void christmassurvival$onPetTamed(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            SurveillanceTracker.onPetTamed(serverPlayer);
        }
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void christmassurvival$definePetGear(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CHRISTMASSURVIVAL$PET_GEAR, ItemStack.EMPTY);
        builder.define(CHRISTMASSURVIVAL$PET_COSTUME, ItemStack.EMPTY);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void christmassurvival$savePetGear(CompoundTag tag, CallbackInfo ci) {
        ItemStack gear = christmassurvival$getPetGear();
        if (!gear.isEmpty()) tag.put(PetGear.NBT_KEY, gear.save(((TamableAnimal) (Object) this).registryAccess()));
        ItemStack costume = christmassurvival$getPetCostume();
        if (!costume.isEmpty()) tag.put(PetGear.COSTUME_NBT_KEY, costume.save(((TamableAnimal) (Object) this).registryAccess()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void christmassurvival$loadPetGear(CompoundTag tag, CallbackInfo ci) {
        christmassurvival$setPetGear(tag.contains(PetGear.NBT_KEY)
                ? ItemStack.parse(((TamableAnimal) (Object) this).registryAccess(), tag.getCompound(PetGear.NBT_KEY)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
        christmassurvival$setPetCostume(tag.contains(PetGear.COSTUME_NBT_KEY)
                ? ItemStack.parse(((TamableAnimal) (Object) this).registryAccess(), tag.getCompound(PetGear.COSTUME_NBT_KEY)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void christmassurvival$dropPetGear(DamageSource source, CallbackInfo ci) {
        PetGear.dropOnDeath((TamableAnimal) (Object) this);
    }

    @Override
    public ItemStack christmassurvival$getPetGear() {
        return ((TamableAnimal) (Object) this).getEntityData().get(CHRISTMASSURVIVAL$PET_GEAR);
    }

    @Override
    public void christmassurvival$setPetGear(ItemStack stack) {
        ((TamableAnimal) (Object) this).getEntityData().set(CHRISTMASSURVIVAL$PET_GEAR, stack);
    }

    @Override
    public ItemStack christmassurvival$getPetCostume() {
        return ((TamableAnimal) (Object) this).getEntityData().get(CHRISTMASSURVIVAL$PET_COSTUME);
    }

    @Override
    public void christmassurvival$setPetCostume(ItemStack stack) {
        ((TamableAnimal) (Object) this).getEntityData().set(CHRISTMASSURVIVAL$PET_COSTUME, stack);
    }
}
