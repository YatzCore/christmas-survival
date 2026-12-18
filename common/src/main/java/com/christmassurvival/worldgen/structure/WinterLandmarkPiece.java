package com.christmassurvival.worldgen.structure;

import com.christmassurvival.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class WinterLandmarkPiece extends StructurePiece {
    private final Landmark landmark;
    private final Rotation turn;

    WinterLandmarkPiece(Landmark landmark, BoundingBox box, Rotation turn) {
        super(ModStructures.PIECE, 0, box);
        this.landmark = landmark;
        this.turn = turn;
    }

    public WinterLandmarkPiece(CompoundTag tag) {
        super(ModStructures.PIECE, tag);
        landmark = Landmark.valueOf(tag.getString("Landmark"));
        turn = Rotation.valueOf(tag.getString("Turn"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Landmark", landmark.name());
        tag.putString("Turn", turn.name());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        // Never clip half a stove, tent or tree at a generation boundary.
        if (!chunkBox.isInside(new BlockPos(boundingBox.minX(), boundingBox.minY(), boundingBox.minZ()))
                || !chunkBox.isInside(new BlockPos(boundingBox.maxX(), boundingBox.maxY(), boundingBox.maxZ()))) return;
        BlockPos floor = boundingBox.getCenter().atY(boundingBox.minY() + Landmark.FOUNDATION);
        new LandmarkBuilder(level, floor, turn, random, landmark).build();
    }
}
