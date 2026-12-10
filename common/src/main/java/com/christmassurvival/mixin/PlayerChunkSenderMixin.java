package com.christmassurvival.mixin;

import com.christmassurvival.season.WorldSnowEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Seamlessly catches up distant or newly loaded chunks to the Overworld's global winter snow
 * blanket right before they are serialized and sent to clients — eliminating chunk-border
 * squares with zero extra block-update packets and zero client chunk rebuilds.
 */
@Mixin(PlayerChunkSender.class)
public abstract class PlayerChunkSenderMixin {
    @Inject(method = "sendChunk", at = @At("HEAD"))
    private static void christmassurvival$catchUpSnowBeforeSend(ServerGamePacketListenerImpl connection,
                                                            ServerLevel level,
                                                            LevelChunk chunk,
                                                            CallbackInfo ci) {
        WorldSnowEngine.onBeforeSendChunk(level, chunk);
    }
}
