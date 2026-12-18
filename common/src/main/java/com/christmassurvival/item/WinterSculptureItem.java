package com.christmassurvival.item;

import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.sculpt.SculptingRecipes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;

/** BlockItem preserving distinct per-motif translation names for carved Ice & Snow sculptures. */
public class WinterSculptureItem extends BlockItem {
    private final boolean ice;

    public WinterSculptureItem(Block block, boolean ice, Properties properties) {
        super(block, properties);
        this.ice = ice;
    }

    public static SculptingRecipes.Motif getMotif(ItemStack stack) {
        BlockItemStateProperties props = stack.get(DataComponents.BLOCK_STATE);
        if (props != null) {
            SculptingRecipes.Motif m = props.get(WinterSculptureBlock.MOTIF);
            if (m != null) return m;
        }
        return SculptingRecipes.Motif.SNOWFLAKE;
    }

    public static SculptingRecipes.Size getSize(ItemStack stack) {
        var part = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(WinterSculptureBlock.SIZE);
        return part == null ? SculptingRecipes.Size.MEDIUM : part.size();
    }

    public static float modelPredicate(ItemStack stack) {
        return (getSize(stack).ordinal() * 16 + getMotif(stack).modelIndex) / 64f;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("gui.christmassurvival.sculpting.sized", super.getName(stack),
                Component.translatable("gui.christmassurvival.sculpting." + getSize(stack).id));
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        SculptingRecipes.Motif motif = getMotif(stack);
        return "sculpture.christmassurvival." + (ice ? "ice_" : "snow_") + motif.id;
    }
}
