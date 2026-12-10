package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Persists and syncs a placed smoked/cured winter fish platter's {@link CookedFishData} and remaining slice count.
 */
public class PlacedCookedFishBlockEntity extends BlockEntity {
    private CookedFishData fishData = new CookedFishData(
            WinterFishSpecies.PERCH.id(),
            FishFoodRules.defaultWeightKg(WinterFishSpecies.PERCH),
            false,
            "",
            false
    );
    private int maxPortions = 2;
    private int remainingPortions = 2;

    public PlacedCookedFishBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLACED_COOKED_FISH.get(), pos, state);
    }

    public void initFromData(CookedFishData data) {
        this.fishData = data;
        int p = Math.max(1, Math.min(6, data.stats().portions()));
        this.maxPortions = p;
        this.remainingPortions = p;
        setChanged();
    }

    public CookedFishData getFishData() {
        return fishData;
    }

    public int getMaxPortions() {
        return maxPortions;
    }

    public int getRemainingPortions() {
        return remainingPortions;
    }

    public boolean isUntouched() {
        return remainingPortions == maxPortions;
    }

    public void decrementPortion() {
        remainingPortions = Math.max(0, remainingPortions - 1);
        setChanged();
    }

    public ItemStack toItemStack() {
        return CookedWinterFishItem.createStack(fishData);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("species", fishData.speciesId());
        tag.putFloat("weight_kg", fishData.weightKg());
        tag.putBoolean("trophy", fishData.trophy());
        tag.putString("angler", fishData.anglerName());
        tag.putBoolean("cured", fishData.cured());
        tag.putInt("max_portions", maxPortions);
        tag.putInt("remaining_portions", remainingPortions);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        String species = tag.contains("species") ? tag.getString("species") : WinterFishSpecies.PERCH.id();
        float weight = tag.contains("weight_kg") ? tag.getFloat("weight_kg") : FishFoodRules.defaultWeightKg(WinterFishSpecies.byId(species));
        boolean trophy = tag.getBoolean("trophy");
        String angler = tag.contains("angler") ? tag.getString("angler") : "";
        boolean cured = tag.getBoolean("cured");
        this.fishData = new CookedFishData(species, Math.max(0.05f, weight), trophy, angler, cured);
        int computed = Math.max(1, Math.min(6, this.fishData.stats().portions()));
        this.maxPortions = tag.contains("max_portions") ? Math.max(1, Math.min(6, tag.getInt("max_portions"))) : computed;
        this.remainingPortions = tag.contains("remaining_portions")
                ? Math.max(0, Math.min(this.maxPortions, tag.getInt("remaining_portions")))
                : this.maxPortions;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
