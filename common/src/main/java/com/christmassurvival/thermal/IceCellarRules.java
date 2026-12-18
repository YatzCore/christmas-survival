package com.christmassurvival.thermal;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Pure 3x3x3 Ice Cellar Freezer multiblock validation, role mapping, and chilled-delicacy rules.
 */
public final class IceCellarRules {
    public static final int MIN_ICE_BLOCKS = 6;
    public static final int SHELL_BLOCKS = 26;
    public static final int MAX_VOLUME = 256;
    public static final int CHILL_TICKS = 400; // Legacy underground cellar 20s
    public static final int FREEZER_CHILL_TICKS = 200; // Formed 3x3x3 Freezer Vault 10s
    public static final int MAX_RACKS = 4;

    public enum Status {
        READY("message.christmassurvival.cellar_ready"),
        NOT_SEALED("message.christmassurvival.cellar_not_sealed"),
        EXPOSED_TO_SKY("message.christmassurvival.cellar_exposed"),
        NEEDS_ICE("message.christmassurvival.cellar_needs_ice"),
        TOO_WARM("message.christmassurvival.cellar_too_warm"),
        TOO_BIG("message.christmassurvival.cellar_too_big");

        public final String messageKey;
        Status(String key) { this.messageKey = key; }
    }

    public enum VaultRole implements StringRepresentable {
        FRONT_TL("front_tl"),
        FRONT_TM("front_tm"),
        FRONT_TR("front_tr"),
        FRONT_ML("front_ml"),
        FRONT_CENTER("front_center"),
        FRONT_MR("front_mr"),
        FRONT_BL("front_bl"),
        FRONT_BM("front_bm"),
        FRONT_BR("front_br"),
        WALL_PANEL("wall_panel"),
        ROOF_CAP("roof_cap"),
        FRAME_ICE("frame_ice");

        public final String id;
        VaultRole(String id) { this.id = id; }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public enum ChillRecipe {
        STROGANINA,
        KHOLODETS,
        PLOMBIR;

        public ItemStack output() {
            return switch (this) {
                case STROGANINA -> ModItems.STROGANINA != null ? new ItemStack(ModItems.STROGANINA.get()) : ItemStack.EMPTY;
                case KHOLODETS -> ModItems.KHOLODETS != null ? new ItemStack(ModItems.KHOLODETS.get()) : ItemStack.EMPTY;
                case PLOMBIR -> ModItems.PLOMBIR != null ? new ItemStack(ModItems.PLOMBIR.get()) : ItemStack.EMPTY;
            };
        }
    }

    private IceCellarRules() {}

    public static boolean isShellIce(BlockState state) {
        if (state == null) return false;
        if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)) return true;
        if (state.is(BlockTags.ICE)) return true;
        if (ModBlocks.LAKE_ICE != null && state.is(ModBlocks.LAKE_ICE.get())) return true;
        return ModBlocks.GORKA_ICE != null && state.is(ModBlocks.GORKA_ICE.get());
    }

    public static boolean isShellOffset(int dx, int dy, int dz) {
        return Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && Math.abs(dz) <= 1 && !(dx == 0 && dy == 0 && dz == 0);
    }

    /**
     * Maps a world offset (dx, dy, dz) around the 3x3x3 core to its visual {@link VaultRole}
     * given the Freezer's outward front facing {@code facing}.
     */
    public static VaultRole roleForWorldOffset(int dx, int dy, int dz, Direction facing) {
        Direction fwd = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        Direction left = fwd.getClockWise();
        int lz = dx * fwd.getStepX() + dz * fwd.getStepZ(); // +1 = front face, -1 = back face
        int screenX = -(dx * left.getStepX() + dz * left.getStepZ()); // -1 = left from outside, +1 = right
        if (lz == 1) {
            if (dy == 1) return screenX < 0 ? VaultRole.FRONT_TL : (screenX == 0 ? VaultRole.FRONT_TM : VaultRole.FRONT_TR);
            if (dy == 0) return screenX < 0 ? VaultRole.FRONT_ML : (screenX == 0 ? VaultRole.FRONT_CENTER : VaultRole.FRONT_MR);
            return screenX < 0 ? VaultRole.FRONT_BL : (screenX == 0 ? VaultRole.FRONT_BM : VaultRole.FRONT_BR);
        }
        if (dy == 1 && dx == 0 && dz == 0) return VaultRole.ROOF_CAP;
        if (dy == 0 && (dx == 0 || dz == 0)) return VaultRole.WALL_PANEL;
        return VaultRole.FRAME_ICE;
    }

    public static Status evaluate(RoomScan.Seal seal, int volume, boolean anyCeilingSeesSky,
                                  int iceBlockCount, float airTempC, boolean heatNearby) {
        if (seal == RoomScan.Seal.TOO_BIG || volume > MAX_VOLUME) return Status.TOO_BIG;
        if (seal != RoomScan.Seal.SEALED) return Status.NOT_SEALED;
        if (anyCeilingSeesSky) return Status.EXPOSED_TO_SKY;
        if (iceBlockCount < MIN_ICE_BLOCKS) return Status.NEEDS_ICE;
        if (heatNearby || airTempC > 6.0f) return Status.TOO_WARM;
        return Status.READY;
    }

    @Nullable
    public static ChillRecipe matchRecipe(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if ((ModItems.STURGEON != null && stack.is(ModItems.STURGEON.get()))
                || (ModItems.BURBOT != null && stack.is(ModItems.BURBOT.get()))) {
            return ChillRecipe.STROGANINA;
        }
        if (ModItems.RAW_KHOLODETS != null && stack.is(ModItems.RAW_KHOLODETS.get())) {
            return ChillRecipe.KHOLODETS;
        }
        if (ModItems.PLOMBIR_MIX != null && stack.is(ModItems.PLOMBIR_MIX.get())) {
            return ChillRecipe.PLOMBIR;
        }
        return null;
    }
}
