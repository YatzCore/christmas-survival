package com.christmassurvival.sculpt;

import net.minecraft.nbt.CompoundTag;

/** Immutable colour layer. Unpainted carvings have no extra storage or NBT. */
public final class SculpturePaint {
    public static final SculpturePaint EMPTY = new SculpturePaint(null);
    private static final String KEY = "VoxelPaint";
    private final byte[] pigments;

    private SculpturePaint(byte[] pigments) {
        this.pigments = pigments;
    }

    public Pigment get(int x, int y, int z) {
        return pigments == null || !VoxelGrid.inBounds(x, y, z) ? Pigment.CLEAR
                : Pigment.read(pigments[VoxelGrid.index(x, y, z)]);
    }

    /** A nonzero key for the greedy mesher. Zero is reserved for hidden faces. */
    int surface(int x, int y, int z) {
        Pigment p = get(x, y, z);
        if (p == Pigment.CLEAR) return -1;
        int rgb = p.rgb(x, y, z);
        return p == Pigment.STARLIGHT && rgb == 0xFFDF60 ? rgb | 0x1000000 : rgb;
    }

    public SculpturePaint apply(VoxelGrid mask, Pigment color) {
        if (mask.isEmpty() || (pigments == null && color == Pigment.CLEAR)) return this;
        byte[] next = null;
        for (int i = 0; i < VoxelGrid.TOTAL_VOXELS; i++) {
            if (!mask.getIndex(i) || (pigments != null && pigments[i] == color.ordinal())) continue;
            if (next == null) next = pigments == null ? new byte[VoxelGrid.TOTAL_VOXELS] : pigments.clone();
            next[i] = (byte) color.ordinal();
        }
        if (next == null) return this;
        if (color == Pigment.CLEAR) {
            for (byte id : next) if (id != 0) return new SculpturePaint(next);
            return EMPTY;
        }
        return new SculpturePaint(next);
    }

    public void save(CompoundTag tag) {
        if (pigments != null) tag.putByteArray(KEY, pigments.clone());
        else tag.remove(KEY);
    }

    public static SculpturePaint read(CompoundTag tag, VoxelGrid grid) {
        byte[] data = tag.getByteArray(KEY);
        if (data.length != VoxelGrid.TOTAL_VOXELS) return EMPTY;
        byte[] valid = null;
        for (int i = 0; i < data.length; i++) {
            if (!grid.getIndex(i) || Pigment.read(data[i]) == Pigment.CLEAR) continue;
            if (valid == null) valid = new byte[data.length];
            valid[i] = data[i];
        }
        return valid == null ? EMPTY : new SculpturePaint(valid);
    }
}
