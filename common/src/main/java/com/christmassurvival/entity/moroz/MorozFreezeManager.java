package com.christmassurvival.entity.moroz;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Applies and cleans up Ded Moroz's non-lethal 5-second movement/jump freeze lock.
 * Always clears modifiers on expiry, death, logout, and login so a restart mid-freeze
 * never leaves a player permanently stuck.
 */
public final class MorozFreezeManager {
    public static final ResourceLocation SPEED_MOD_ID = ChristmasSurvival.id("moroz_freeze_speed");
    public static final ResourceLocation JUMP_MOD_ID = ChristmasSurvival.id("moroz_freeze_jump");
    public static final int FREEZE_TICKS = 100;

    private static final Map<UUID, Long> FROZEN_UNTIL = new ConcurrentHashMap<>();

    private MorozFreezeManager() {}

    public static void freeze(ServerPlayer player, int durationTicks) {
        if (player == null || player.getServer() == null) return;
        long now = player.getServer().overworld().getGameTime();
        FROZEN_UNTIL.put(player.getUUID(), now + Math.max(1, durationTicks));

        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_MOD_ID);
            speed.addTransientModifier(new AttributeModifier(SPEED_MOD_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(JUMP_MOD_ID);
            jump.addTransientModifier(new AttributeModifier(JUMP_MOD_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
        player.hurtMarked = true;
    }

    public static void thaw(ServerPlayer player) {
        if (player == null) return;
        FROZEN_UNTIL.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_MOD_ID);
        }
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(JUMP_MOD_ID);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null || FROZEN_UNTIL.isEmpty()) return;
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = FROZEN_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.isDeadOrDying() || now >= entry.getValue()) {
                it.remove();
                if (player != null) {
                    thaw(player);
                }
            }
        }
    }

    public static void clear() {
        FROZEN_UNTIL.clear();
    }
}
