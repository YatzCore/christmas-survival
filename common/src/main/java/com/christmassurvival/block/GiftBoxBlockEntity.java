package com.christmassurvival.block;

import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GiftBoxBlockEntity extends BlockEntity {
    private KarmaTier tier = KarmaTier.NICE;
    private boolean treeBonus = false;
    private boolean hasBaubles = false;
    private boolean hasOrnaments = false;
    private boolean hasGarland = false;
    private boolean hasGrandStar = false;
    private int bonusRolls = 0;

    public GiftBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GIFT_BOX.get(), pos, state);
    }

    public KarmaTier getTier() {
        return tier;
    }

    /** Extra loot rolls earned by what the recipient wore at delivery (Santa Suit, tree sweater). */
    public void setBonusRolls(int bonusRolls) {
        this.bonusRolls = Math.max(0, bonusRolls);
        this.setChanged();
    }

    public int getBonusRolls() {
        return bonusRolls;
    }

    public void setTier(KarmaTier tier) {
        this.tier = tier;
        setChanged();
    }

    public boolean hasTreeBonus() {
        return treeBonus;
    }

    public void setTreeBonus(boolean treeBonus) {
        this.treeBonus = treeBonus;
        setChanged();
    }

    public boolean hasBaubles() {
        return hasBaubles;
    }

    public boolean hasOrnaments() {
        return hasOrnaments;
    }

    public boolean hasGarland() {
        return hasGarland;
    }

    public boolean hasGrandStar() {
        return hasGrandStar;
    }

    public void setDecorationBonuses(boolean baubles, boolean ornaments, boolean garland, boolean grandStar) {
        this.hasBaubles = baubles;
        this.hasOrnaments = ornaments;
        this.hasGarland = garland;
        this.hasGrandStar = grandStar;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("tier", tier.getId());
        tag.putBoolean("treeBonus", treeBonus);
        tag.putBoolean("hasBaubles", hasBaubles);
        tag.putBoolean("hasOrnaments", hasOrnaments);
        tag.putBoolean("hasGarland", hasGarland);
        tag.putBoolean("hasGrandStar", hasGrandStar);
        if (bonusRolls > 0) tag.putInt("bonusRolls", bonusRolls);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("tier")) {
            this.tier = KarmaTier.byId(tag.getString("tier"));
        }
        this.treeBonus = tag.getBoolean("treeBonus");
        this.hasBaubles = tag.getBoolean("hasBaubles");
        this.hasOrnaments = tag.getBoolean("hasOrnaments");
        this.hasGarland = tag.getBoolean("hasGarland");
        this.hasGrandStar = tag.getBoolean("hasGrandStar");
        this.bonusRolls = tag.getInt("bonusRolls");
    }
}
