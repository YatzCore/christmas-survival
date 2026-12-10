package com.christmassurvival.block;

import com.christmassurvival.food.MugType;
import com.christmassurvival.food.PlacedFoodRules;
import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores 1..4 placed mugs (any mix of warm drinks and empty Ceramic Mugs) in a single block space.
 */
public class MugClusterBlockEntity extends BlockEntity {
    private final List<MugType> mugs = new ArrayList<>(PlacedFoodRules.MAX_MUGS);

    public MugClusterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MUG_CLUSTER.get(), pos, state);
    }

    public List<MugType> getMugs() {
        return Collections.unmodifiableList(mugs);
    }

    public int count() {
        return mugs.size();
    }

    public void setInitialMug(MugType type) {
        mugs.clear();
        mugs.add(type != null ? type : MugType.EMPTY);
        setChanged();
    }

    public boolean addMug(MugType type) {
        if (mugs.size() >= PlacedFoodRules.MAX_MUGS) return false;
        mugs.add(type != null ? type : MugType.EMPTY);
        setChanged();
        return true;
    }

    public @Nullable MugType removeSlot(int index) {
        if (index < 0 || index >= mugs.size()) return null;
        MugType removed = mugs.remove(index);
        setChanged();
        return removed;
    }

    public void markEmpty(int index) {
        if (index < 0 || index >= mugs.size()) return;
        mugs.set(index, MugType.EMPTY);
        setChanged();
    }

    public List<ItemStack> toDropStacks() {
        List<ItemStack> out = new ArrayList<>(mugs.size());
        for (MugType type : mugs) {
            out.add(type.toItemStack());
        }
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (MugType type : mugs) {
            list.add(StringTag.valueOf(type.id()));
        }
        tag.put("mugs", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mugs.clear();
        if (tag.contains("mugs", Tag.TAG_LIST)) {
            ListTag list = tag.getList("mugs", Tag.TAG_STRING);
            for (int i = 0; i < list.size() && i < PlacedFoodRules.MAX_MUGS; i++) {
                mugs.add(MugType.byId(list.getString(i)));
            }
        }
        if (mugs.isEmpty()) {
            mugs.add(MugType.EMPTY);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
