package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.thermal.BanyaManager;
import com.christmassurvival.thermal.PechRooms;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Quietly invites a Domovoi into warm sealed Pech cabins and a Bannik into warm sealed Banyas
 * when none is already living there.
 */
public final class HearthSpiritManager {
    private HearthSpiritManager() {}

    public static void tick(ServerLevel overworld, long gameTime) {
        if (gameTime % 600L != 40L) return;
        if (ModEntities.DOMOVOI != null) {
            PechRooms.visitWarmRooms(overworld, null, Integer.MAX_VALUE,
                    (stovePos, room, roomC) -> maybeInvite(overworld, stovePos, room, roomC, 12.0f,
                            ModEntities.DOMOVOI.get(), HearthSpiritRules.Kind.DOMOVOI));
        }
        if (ModEntities.BANNIK != null) {
            BanyaManager.visitWarmRooms(overworld, null, Integer.MAX_VALUE,
                    (stovePos, room, roomC) -> maybeInvite(overworld, stovePos, room, roomC, 30.0f,
                            ModEntities.BANNIK.get(), HearthSpiritRules.Kind.BANNIK));
        }
    }

    private static void maybeInvite(ServerLevel level, BlockPos stovePos, RoomScan.Result room,
                                    float roomC, float minC, EntityType<HearthSpiritEntity> type,
                                    HearthSpiritRules.Kind kind) {
        if (roomC < minC || !room.sealed()) return;
        Player nearest = level.getNearestPlayer(stovePos.getX() + 0.5, stovePos.getY() + 0.5, stovePos.getZ() + 0.5, 28.0, false);
        if (nearest == null) return;

        AABB box = new AABB(stovePos).inflate(14.0);
        List<HearthSpiritEntity> existing = level.getEntitiesOfClass(HearthSpiritEntity.class, box,
                s -> s.spiritKind() == kind);
        if (!existing.isEmpty()) return;

        boolean playerClose = nearest.distanceToSqr(stovePos.getX() + 0.5, stovePos.getY() + 0.5, stovePos.getZ() + 0.5) < 36.0;
        float chance = HearthSpiritRules.spawnChance(!level.isDay(), playerClose);
        if (level.random.nextFloat() >= chance) return;

        BlockPos best = null;
        double bestDistSq = -1.0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = stovePos.offset(dx, 0, dz);
                if (room.contains(p.getX(), p.getY(), p.getZ())
                        && level.getBlockState(p).isAir()
                        && level.getBlockState(p.above()).isAir()
                        && !level.getBlockState(p.below()).isAir()) {
                    double d2 = p.distToCenterSqr(nearest.position());
                    if (d2 > bestDistSq) {
                        bestDistSq = d2;
                        best = p;
                    }
                }
            }
        }
        if (best != null) {
            HearthSpiritEntity spirit = type.create(level);
            if (spirit != null) {
                spirit.moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
                spirit.setHomeStove(stovePos);
                spirit.setMood(10);
                spirit.finalizeSpawn(level, level.getCurrentDifficultyAt(best), MobSpawnType.EVENT, null);
                level.addFreshEntity(spirit);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        best.getX() + 0.5, best.getY() + 0.4, best.getZ() + 0.5,
                        8, 0.25, 0.25, 0.25, 0.01);
            }
        }
    }
}
