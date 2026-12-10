package com.christmassurvival.garland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A single draped strand span between two anchor blocks, with optional clipped ornaments and light-group link. */
public final class GarlandSpan {
    public static final class ClippedDecor {
        public final UUID id;
        public final DecorKind kind;
        public final float t;
        public boolean filled;
        public boolean naughty;

        public ClippedDecor(UUID id, DecorKind kind, float t, boolean filled, boolean naughty) {
            this.id = id;
            this.kind = kind;
            this.t = t;
            this.filled = filled;
            this.naughty = naughty;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.putString("kind", kind.id());
            tag.putFloat("t", t);
            tag.putBoolean("filled", filled);
            tag.putBoolean("naughty", naughty);
            return tag;
        }

        public static ClippedDecor load(CompoundTag tag) {
            return new ClippedDecor(
                    tag.getUUID("id"),
                    DecorKind.byId(tag.getString("kind")),
                    tag.getFloat("t"),
                    tag.getBoolean("filled"),
                    tag.getBoolean("naughty")
            );
        }

        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(kind.id(), 32);
            buf.writeFloat(t);
            buf.writeBoolean(filled);
            buf.writeBoolean(naughty);
        }

        public static ClippedDecor read(RegistryFriendlyByteBuf buf) {
            return new ClippedDecor(
                    buf.readUUID(),
                    DecorKind.byId(buf.readUtf(32)),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readBoolean()
            );
        }
    }

    public final UUID id;
    public final StrandKind kind;
    public final BlockPos posA;
    public final Vec3 anchorA;
    @Nullable
    public final Direction faceA;
    public final BlockPos posB;
    public final Vec3 anchorB;
    @Nullable
    public final Direction faceB;
    public final int itemCost;
    public final float sag;
    public final List<ClippedDecor> ornaments = new ArrayList<>();
    @Nullable
    public UUID lightGroup;
    public int chaseStartIndex;
    public final List<BlockPos> lightNodes = new ArrayList<>();

    public GarlandSpan(UUID id, StrandKind kind, BlockPos posA, Vec3 anchorA, BlockPos posB, Vec3 anchorB,
                       int itemCost, float sag) {
        this(id, kind, posA, anchorA, GarlandRules.inferAnchorFace(posA, anchorA),
                posB, anchorB, GarlandRules.inferAnchorFace(posB, anchorB), itemCost, sag);
    }

    public GarlandSpan(UUID id, StrandKind kind, BlockPos posA, Vec3 anchorA, @Nullable Direction faceA,
                       BlockPos posB, Vec3 anchorB, @Nullable Direction faceB, int itemCost, float sag) {
        this.id = id;
        this.kind = kind;
        this.posA = posA.immutable();
        this.anchorA = anchorA;
        this.faceA = faceA;
        this.posB = posB.immutable();
        this.anchorB = anchorB;
        this.faceB = faceB;
        this.itemCost = itemCost;
        this.sag = sag;
    }

    @Nullable
    public ClippedDecor findOrnament(UUID ornamentId) {
        for (ClippedDecor d : ornaments) {
            if (d.id.equals(ornamentId)) return d;
        }
        return null;
    }

    public int bulbCount() {
        double dist = anchorA.distanceTo(anchorB);
        return Math.max(4, Math.min(96, (int) Math.round(dist * 6.0)));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("kind", kind.id());
        tag.putLong("posA", posA.asLong());
        tag.putDouble("ax", anchorA.x);
        tag.putDouble("ay", anchorA.y);
        tag.putDouble("az", anchorA.z);
        tag.putLong("posB", posB.asLong());
        tag.putDouble("bx", anchorB.x);
        tag.putDouble("by", anchorB.y);
        tag.putDouble("bz", anchorB.z);
        if (faceA != null) tag.putByte("faceA", (byte) faceA.get3DDataValue());
        if (faceB != null) tag.putByte("faceB", (byte) faceB.get3DDataValue());
        tag.putInt("cost", itemCost);
        tag.putFloat("sag", sag);
        if (lightGroup != null) {
            tag.putUUID("group", lightGroup);
            tag.putInt("chase", chaseStartIndex);
        }
        ListTag ornList = new ListTag();
        for (ClippedDecor d : ornaments) ornList.add(d.save());
        tag.put("ornaments", ornList);
        if (!lightNodes.isEmpty()) {
            long[] nodes = new long[lightNodes.size()];
            for (int i = 0; i < lightNodes.size(); i++) nodes[i] = lightNodes.get(i).asLong();
            tag.putLongArray("nodes", nodes);
        }
        return tag;
    }

    public static GarlandSpan load(CompoundTag tag) {
        BlockPos posA = BlockPos.of(tag.getLong("posA"));
        Vec3 anchorA = new Vec3(tag.getDouble("ax"), tag.getDouble("ay"), tag.getDouble("az"));
        BlockPos posB = BlockPos.of(tag.getLong("posB"));
        Vec3 anchorB = new Vec3(tag.getDouble("bx"), tag.getDouble("by"), tag.getDouble("bz"));
        Direction faceA = tag.contains("faceA", Tag.TAG_ANY_NUMERIC)
                ? Direction.from3DDataValue(tag.getByte("faceA"))
                : GarlandRules.inferAnchorFace(posA, anchorA);
        Direction faceB = tag.contains("faceB", Tag.TAG_ANY_NUMERIC)
                ? Direction.from3DDataValue(tag.getByte("faceB"))
                : GarlandRules.inferAnchorFace(posB, anchorB);
        GarlandSpan span = new GarlandSpan(
                tag.getUUID("id"),
                StrandKind.byId(tag.getString("kind")),
                posA,
                anchorA,
                faceA,
                posB,
                anchorB,
                faceB,
                tag.getInt("cost"),
                tag.getFloat("sag")
        );
        if (tag.hasUUID("group")) {
            span.lightGroup = tag.getUUID("group");
            span.chaseStartIndex = tag.getInt("chase");
        }
        ListTag ornList = tag.getList("ornaments", Tag.TAG_COMPOUND);
        for (int i = 0; i < ornList.size(); i++) {
            span.ornaments.add(ClippedDecor.load(ornList.getCompound(i)));
        }
        for (long l : tag.getLongArray("nodes")) {
            span.lightNodes.add(BlockPos.of(l));
        }
        return span;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(kind.id(), 32);
        buf.writeBlockPos(posA);
        buf.writeDouble(anchorA.x);
        buf.writeDouble(anchorA.y);
        buf.writeDouble(anchorA.z);
        buf.writeBlockPos(posB);
        buf.writeDouble(anchorB.x);
        buf.writeDouble(anchorB.y);
        buf.writeDouble(anchorB.z);
        buf.writeByte(faceA != null ? faceA.get3DDataValue() : -1);
        buf.writeByte(faceB != null ? faceB.get3DDataValue() : -1);
        buf.writeVarInt(itemCost);
        buf.writeFloat(sag);
        buf.writeBoolean(lightGroup != null);
        if (lightGroup != null) {
            buf.writeUUID(lightGroup);
            buf.writeVarInt(chaseStartIndex);
        }
        buf.writeVarInt(ornaments.size());
        for (ClippedDecor d : ornaments) d.write(buf);
    }

    public static GarlandSpan read(RegistryFriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        StrandKind kind = StrandKind.byId(buf.readUtf(32));
        BlockPos posA = buf.readBlockPos();
        Vec3 anchorA = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        BlockPos posB = buf.readBlockPos();
        Vec3 anchorB = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        byte fa = buf.readByte();
        byte fb = buf.readByte();
        Direction faceA = fa >= 0 ? Direction.from3DDataValue(fa) : null;
        Direction faceB = fb >= 0 ? Direction.from3DDataValue(fb) : null;
        GarlandSpan span = new GarlandSpan(
                id,
                kind,
                posA,
                anchorA,
                faceA,
                posB,
                anchorB,
                faceB,
                buf.readVarInt(),
                buf.readFloat()
        );
        if (buf.readBoolean()) {
            span.lightGroup = buf.readUUID();
            span.chaseStartIndex = buf.readVarInt();
        }
        int count = buf.readVarInt();
        for (int i = 0; i < count; i++) {
            span.ornaments.add(ClippedDecor.read(buf));
        }
        return span;
    }
}
