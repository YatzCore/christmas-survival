package com.christmassurvival.worldgen.structure;

import com.christmassurvival.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.material.Fluids;

import java.util.Optional;
import java.util.OptionalInt;

public final class WinterLandmarkStructure extends Structure {
    public static final MapCodec<WinterLandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            settingsCodec(builder),
            StringRepresentable.fromEnum(Landmark::values).fieldOf("landmark").forGetter(s -> s.landmark)
    ).apply(builder, WinterLandmarkStructure::new));

    private final Landmark landmark;

    private WinterLandmarkStructure(StructureSettings settings, Landmark landmark) {
        super(settings);
        this.landmark = landmark;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.TYPE;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos center = context.chunkPos().getMiddleBlockPosition(0);
        Rotation rotation = Rotation.getRandom(context.random());
        int sea = context.chunkGenerator().getSeaLevel();
        if (landmark == Landmark.ICE_FISHING_CAMP) {
            // Find real water at the stool's fishing spot, including when the biome itself is dry taiga.
            for (int i = 0; i < 4; i++) {
                BlockPos hole = center.offset(new BlockPos(0, sea - 1, 2).rotate(rotation));
                var column = context.chunkGenerator().getBaseColumn(hole.getX(), hole.getZ(),
                        context.heightAccessor(), context.randomState());
                if (column.getBlock(sea - 1).getFluidState().is(Fluids.WATER)
                        && column.getBlock(sea - 2).getFluidState().is(Fluids.WATER)
                        && ground(context, center.offset(new BlockPos(0, 0, -2).rotate(rotation))) <= sea + 1) {
                    return start(context, center.atY(sea - 1), rotation);
                }
                rotation = rotation.getRotated(Rotation.CLOCKWISE_90);
            }
            return Optional.empty();
        }

        int r = landmark.radius - 1;
        OptionalInt floor = Landmark.floorHeight(sea, ground(context, center),
                ground(context, center.offset(-r, 0, -r)), ground(context, center.offset(r, 0, -r)),
                ground(context, center.offset(-r, 0, r)), ground(context, center.offset(r, 0, r)));
        if (floor.isEmpty()) return Optional.empty();
        for (int i = 0; i < 4; i++) {
            BlockPos entrance = center.offset(new BlockPos(0, 0, landmark.radius).rotate(rotation));
            if (Math.abs(ground(context, entrance) - floor.getAsInt()) <= 1) {
                return start(context, center.atY(floor.getAsInt()), rotation);
            }
            rotation = rotation.getRotated(Rotation.CLOCKWISE_90);
        }
        return Optional.empty();
    }

    private static int ground(GenerationContext context, BlockPos pos) {
        return context.chunkGenerator().getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState()) - 1;
    }

    private Optional<GenerationStub> start(GenerationContext context, BlockPos floor, Rotation rotation) {
        var box = landmark.bounds(floor);
        if (box.minY() < context.heightAccessor().getMinBuildHeight()
                || box.maxY() >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        return Optional.of(new GenerationStub(floor.above(),
                pieces -> pieces.addPiece(new WinterLandmarkPiece(landmark, box, rotation))));
    }
}
