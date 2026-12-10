package com.christmassurvival.mixin;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.WorldSnowEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tickChunk", at = @At("TAIL"))
    private void christmassurvival$tickWinterChunk(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        ChristmasSeasonManager.onTickChunk((ServerLevel) (Object) this, chunk);
    }

    /** Vanilla freezes water straight to Ice only inside simulation distance; the snow engine owns ice during the season. */
    @Redirect(method = "tickPrecipitation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean christmassurvival$noVanillaFreezeInSeason(Biome biome, LevelReader reader, BlockPos pos) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (!WorldSnowEngine.vanillaFreezeAllowed(self.dimension() == Level.OVERWORLD,
                ChristmasSeason.isSnowAndIceActive(), ModConfig.get().realisticIcePhysics)) {
            return false;
        }
        return biome.shouldFreeze(reader, pos);
    }

    /** Vanilla adds snow only inside simulation distance; the snow engine owns snow during the season. */
    @Redirect(method = "tickPrecipitation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean christmassurvival$noVanillaSnowInSeason(Biome biome, LevelReader reader, BlockPos pos) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (!WorldSnowEngine.vanillaSnowAllowed(self.dimension() == Level.OVERWORLD, ChristmasSeason.isSnowAndIceActive())) {
            return false;
        }
        return biome.shouldSnow(reader, pos);
    }
}
