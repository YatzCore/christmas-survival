package com.christmassurvival.mixin;

import com.christmassurvival.world.SpawnBiomes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps a new world's spawn out of hot biomes (see {@link SpawnBiomes}). */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerSpawnMixin {
    @Inject(method = "setInitialSpawn", at = @At("RETURN"))
    private static void christmassurvival$avoidHotSpawn(ServerLevel level, ServerLevelData data, boolean bonusChest,
                                                    boolean debug, CallbackInfo ci) {
        if (debug) return;
        SpawnBiomes.relocate(level, data);
    }
}
