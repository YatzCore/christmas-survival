package com.christmassurvival.garland;

import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** The 5 holiday decors that can hang from ceilings/overhangs/branches or clip directly onto draped strands. */
public enum DecorKind {
    BAUBLES("baubles", () -> ModItems.CHRISTMAS_BAUBLES.get(), 0.20f, 1.15f, 14.3f / 16f, 14.0f / 16f),
    ORNAMENTS("ornaments", () -> ModItems.FESTIVE_ORNAMENTS.get(), 0.22f, 1.10f, 14.4f / 16f, 14.3f / 16f),
    SOVIET_ORNAMENTS("soviet_ornaments", () -> ModItems.SOVIET_GLASS_ORNAMENTS.get(), 0.22f, 1.10f, 14.4f / 16f, 14.3f / 16f),
    BOWS("bows", () -> ModItems.FESTIVE_BOWS.get(), 0.16f, 1.30f, 10.6f / 16f, 14.2f / 16f),
    WREATH("wreath", () -> ModItems.CHRISTMAS_WREATH.get(), 0.18f, 0.75f, 14.6f / 16f, 14.6f / 16f),
    STOCKING("stocking", () -> ModItems.CHRISTMAS_STOCKING.get(), 0.20f, 0.90f, 15.3f / 16f, 15.4f / 16f);

    private final String id;
    private final Supplier<Item> itemSupplier;
    private final float cordLength;
    private final float windFactor;
    private final float topHookY;
    private final float zCenter;

    DecorKind(String id, Supplier<Item> itemSupplier, float cordLength, float windFactor,
              float topHookY, float zCenter) {
        this.id = id;
        this.itemSupplier = itemSupplier;
        this.cordLength = cordLength;
        this.windFactor = windFactor;
        this.topHookY = topHookY;
        this.zCenter = zCenter;
    }

    public String id() {
        return id;
    }

    public Item item() {
        return itemSupplier.get();
    }

    public float cordLength() {
        return cordLength;
    }

    public float windFactor() {
        return windFactor;
    }

    /** Normalized Y height (0..1) of this decor model's top hook/attachment point. */
    public float topHookY() {
        return topHookY;
    }

    /** Normalized Z center (0..1) of this decor model so hanging cords align over its center of mass. */
    public float zCenter() {
        return zCenter;
    }

    /** BlockState whose baked model renders this ornament (facing NORTH so its back sits at z = 12..16/16). */
    public BlockState renderState(boolean filled, boolean naughty) {
        return switch (this) {
            case BAUBLES -> ModBlocks.WALL_CHRISTMAS_BAUBLES.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            case ORNAMENTS -> ModBlocks.WALL_FESTIVE_ORNAMENTS.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            case SOVIET_ORNAMENTS -> ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            case BOWS -> ModBlocks.WALL_FESTIVE_BOWS.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            case WREATH -> ModBlocks.CHRISTMAS_WREATH.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            case STOCKING -> ModBlocks.CHRISTMAS_STOCKING.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH)
                    .setValue(ChristmasStockingBlock.FILLED, filled)
                    .setValue(ChristmasStockingBlock.NAUGHTY, naughty);
        };
    }

    @Nullable
    public static DecorKind fromBlockState(BlockState state) {
        if (state.is(ModBlocks.WALL_CHRISTMAS_BAUBLES.get())) return BAUBLES;
        if (state.is(ModBlocks.WALL_FESTIVE_ORNAMENTS.get())) return ORNAMENTS;
        if (state.is(ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get())) return SOVIET_ORNAMENTS;
        if (state.is(ModBlocks.WALL_FESTIVE_BOWS.get())) return BOWS;
        if (state.is(ModBlocks.CHRISTMAS_WREATH.get())) return WREATH;
        if (state.is(ModBlocks.CHRISTMAS_STOCKING.get())) return STOCKING;
        return null;
    }

    @Nullable
    public static DecorKind fromItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (DecorKind kind : values()) {
            if (stack.is(kind.item())) return kind;
        }
        return null;
    }

    public static DecorKind byId(String id) {
        for (DecorKind kind : values()) {
            if (kind.id.equals(id)) return kind;
        }
        return BAUBLES;
    }
}
