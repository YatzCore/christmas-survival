package com.christmassurvival.mixin;

import com.christmassurvival.world.FestiveVillages;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dresses villages for the holidays as they are placed (see {@link FestiveVillages}). */
@Mixin(StructureStart.class)
public abstract class StructureStartMixin {
    @Inject(method = "placeInChunk", at = @At("TAIL"))
    private void christmassurvival$festiveVillage(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                              RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureStart self = (StructureStart) (Object) this;
        try {
            FestiveVillages.afterPlaceInChunk(level, self.getStructure(), self.getBoundingBox(), chunkBox, chunkPos);
        } catch (RuntimeException e) {
            com.christmassurvival.ChristmasSurvival.LOGGER.warn("Could not decorate a village in chunk {}", chunkPos, e);
        }
    }
}
