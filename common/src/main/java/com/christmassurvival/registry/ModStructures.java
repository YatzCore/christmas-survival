package com.christmassurvival.registry;

import com.christmassurvival.worldgen.structure.WinterLandmarkPiece;
import com.christmassurvival.worldgen.structure.WinterLandmarkStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** The four data-driven starts share a codec and a single, chunk-local piece format. */
public final class ModStructures {
    public static final String ID = "winter_landmark";
    public static final StructureType<WinterLandmarkStructure> TYPE = () -> WinterLandmarkStructure.CODEC;
    public static final StructurePieceType.ContextlessType PIECE = WinterLandmarkPiece::new;

    private ModStructures() {}
}
