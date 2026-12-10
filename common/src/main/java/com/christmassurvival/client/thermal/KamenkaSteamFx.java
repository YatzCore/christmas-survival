package com.christmassurvival.client.thermal;

import com.christmassurvival.block.KamenkaBlockEntity;
import com.christmassurvival.registry.ModParticles;
import com.christmassurvival.thermal.BanyaRoom;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The steam you can see: a steaming kamenka fills its own room (the same flood fill the server heats) with drifting
 * puffs that rise and gather under the ceiling, thicker for stronger steam and bigger rooms, and lets condensation
 * drip from the ceiling. When the room leaks, steam streams out through the open door or the hole. Everyone nearby
 * sees it, also from outside through a glass banya door.
 */
public final class KamenkaSteamFx {
    private KamenkaSteamFx() {}

    private static final int RESCAN_TICKS = 30;
    private static final double VIEW_RANGE_SQR = 40 * 40;

    public static void tick(Level level, BlockPos pos, BlockState state, KamenkaBlockEntity be) {
        smoke(level, pos, state, be);
        int steam = be.steamLevel();
        long now = level.getGameTime();
        GlassFog.tick(pos, steam, be.fxRoom == null || be.fxRoom.sealed(), now);
        if (steam <= 0 || ModParticles.BANYA_STEAM == null) {
            be.fxRoom = null;
            be.fxLastSealed = null;
            be.fxBreach = null;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        if (mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > VIEW_RANGE_SQR) return;
        if (be.fxRoom == null || now - be.fxScanTick >= RESCAN_TICKS || now < be.fxScanTick) {
            be.fxRoom = BanyaRoom.scan(level, pos);
            be.fxScanTick = now;
            if (be.fxRoom.sealed()) {
                be.fxLastSealed = be.fxRoom;
                be.fxBreach = null;
            } else {
                boolean fresh = be.fxBreach == null;
                be.fxBreach = be.fxLastSealed != null ? RoomScan.breach(be.fxLastSealed, be.fxRoom) : null;
                if (fresh && be.fxBreach != null) coldBurst(level, be.fxBreach, steam);
            }
        }
        RoomScan.Result room = be.fxRoom;
        // While it leaks, the steam still hangs in the banya as it was, not in the yard the new fill spills into
        RoomScan.Result fill = room.sealed() || be.fxLastSealed == null ? room : be.fxLastSealed;
        if (be.fxScanTick == now) GlassFog.setRoom(level, pos, fill);
        ParticleStatus particles = mc.options.particles().get();
        if (particles == ParticleStatus.MINIMAL) return;
        RandomSource r = level.random;
        ParticleOptions puff = ModParticles.BANYA_STEAM.get();
        Vec3 eye = mc.player.getEyePosition();

        // Fill the room: about (steam x room size) puffs every 8 ticks, fewer in a draught and on reduced particles
        float rate = steam * Mth.clamp(fill.volume() / 50f, 1f, 4f) / 14f;
        if (!room.sealed()) rate *= 0.6f;
        if (particles == ParticleStatus.DECREASED) rate *= 0.5f;
        be.fxCarry += rate;
        while (be.fxCarry >= 1f) {
            be.fxCarry -= 1f;
            long cell = higherOf(fill.order, r);
            double x = RoomScan.x(cell) + r.nextDouble(), y = RoomScan.y(cell) + 0.2 + r.nextDouble() * 0.75, z = RoomScan.z(cell) + r.nextDouble();
            if (eye.distanceToSqr(x, y, z) < 1.6) continue;   // never a puff right in your face
            level.addParticle(puff, x, y, z, 0.0, 0.0, 0.0);
        }

        // Condensation: drops form on the ceiling and fall
        if (steam >= 2 && fill.ceiling.length > 0 && r.nextInt(particles == ParticleStatus.ALL ? 6 : 12) == 0) {
            long cell = fill.ceiling[r.nextInt(fill.ceiling.length)];
            BlockPos above = new BlockPos(RoomScan.x(cell), RoomScan.y(cell) + 1, RoomScan.z(cell));
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                level.addParticle(ParticleTypes.DRIPPING_WATER, RoomScan.x(cell) + 0.15 + r.nextDouble() * 0.7,
                        RoomScan.y(cell) + 0.95, RoomScan.z(cell) + 0.15 + r.nextDouble() * 0.7, 0.0, 0.0, 0.0);
            }
        }

        // A leak: steam pours out of the open door, or the hole, toward the outside
        if (!room.sealed() && now % 2L == 0L) {
            RoomScan.Leak b = be.fxBreach;
            if (b != null) {
                // Out through the gap: from just inside it, blowing outward (billowing in frosty air)
                int puffs = 2 + Math.round(3f * WindowFrost.outsideColdness());
                for (int i = 0; i < puffs; i++) {
                    double bx = b.x() + 0.5 - b.dx() * 0.4 + (r.nextDouble() - 0.5) * (b.dx() == 0 ? 0.8 : 0.2);
                    double by = b.y() + 0.5 - b.dy() * 0.4 + (r.nextDouble() - 0.5) * (b.dy() == 0 ? 0.8 : 0.2);
                    double bz = b.z() + 0.5 - b.dz() * 0.4 + (r.nextDouble() - 0.5) * (b.dz() == 0 ? 0.8 : 0.2);
                    level.addParticle(puff, bx, by, bz, b.dx() * 0.16, 0.02 + Math.max(0, b.dy()) * 0.12, b.dz() * 0.16);
                }
            } else if (room.openings.length > 0) {
                long o = room.openings[r.nextInt(room.openings.length)];
                double ox = RoomScan.x(o) + 0.5, oy = RoomScan.y(o) + 0.3 + r.nextDouble() * 0.6, oz = RoomScan.z(o) + 0.5;
                Vec3 out = new Vec3(ox - (pos.getX() + 0.5), 0, oz - (pos.getZ() + 0.5)).normalize().scale(0.14);
                level.addParticle(puff, ox + (r.nextDouble() - 0.5) * 0.6, oy, oz + (r.nextDouble() - 0.5) * 0.6, out.x, 0.02, out.z);
            } else if (!room.leaks.isEmpty()) {
                RoomScan.Leak l = room.leaks.get(r.nextInt(room.leaks.size()));
                double lx = l.x() + 0.5 + l.dx() * 0.45 + (r.nextDouble() - 0.5) * 0.6;
                double ly = l.y() + 0.5 + l.dy() * 0.45 + (r.nextDouble() - 0.5) * 0.4;
                double lz = l.z() + 0.5 + l.dz() * 0.45 + (r.nextDouble() - 0.5) * 0.6;
                level.addParticle(puff, lx, ly, lz, l.dx() * 0.14, 0.02 + l.dy() * 0.1, l.dz() * 0.14);
            }
        }
    }

    /**
     * The door opens onto frosty air: the hot steam meets the cold and rolls out as a thick white cloud (the colder
     * and the steamier, the bigger).
     */
    private static void coldBurst(Level level, RoomScan.Leak b, int steam) {
        float cold = WindowFrost.outsideColdness();
        if (cold < 0.1f || ModParticles.BANYA_STEAM == null) return;
        RandomSource r = level.random;
        int n = Math.round((8 + 30 * cold) * steam / 3f);
        for (int i = 0; i < n; i++) {
            double x = b.x() + 0.5 + (r.nextDouble() - 0.5) * 0.9, y = b.y() + 0.2 + r.nextDouble() * 1.2, z = b.z() + 0.5 + (r.nextDouble() - 0.5) * 0.9;
            double speed = 0.12 + r.nextDouble() * 0.22;
            level.addParticle(ModParticles.BANYA_STEAM.get(), x, y, z,
                    b.dx() * speed + (r.nextDouble() - 0.5) * 0.08, 0.03 + r.nextDouble() * 0.05, b.dz() * speed + (r.nextDouble() - 0.5) * 0.08);
        }
        level.playLocalSound(b.x() + 0.5, b.y() + 0.5, b.z() + 0.5, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 0.5f, false);
    }

    /** Two random room cells, the higher one: steam rises, so the upper half of the room is the steamiest. */
    private static long higherOf(long[] cells, RandomSource r) {
        long a = cells[r.nextInt(cells.length)], b = cells[r.nextInt(cells.length)];
        return RoomScan.y(a) >= RoomScan.y(b) ? a : b;
    }

    /**
     * The fire's smoke. A white banya sends it up its chimney; a black one (no chimney) lets it billow out of the
     * stove into the room, where it hangs under the ceiling until the door is opened and it rolls out.
     */
    private static ParticleOptions smokeParticle() {
        return ModParticles.BANYA_SMOKE != null ? ModParticles.BANYA_SMOKE.get() : ParticleTypes.SMOKE;
    }

    private static void smoke(Level level, BlockPos pos, BlockState state, KamenkaBlockEntity be) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        if (mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > VIEW_RANGE_SQR) return;
        long now = level.getGameTime();
        RandomSource r = level.random;
        ParticleStatus particles = mc.options.particles().get();
        int thin = particles == ParticleStatus.DECREASED ? 2 : particles == ParticleStatus.MINIMAL ? 4 : 1;
        boolean lit = state.getValue(com.christmassurvival.block.KamenkaBlock.LIT);
        if (lit) {
            if (be.fxTrace == null || now - be.fxTraceTick >= 40L || now < be.fxTraceTick) {
                be.fxTrace = com.christmassurvival.block.ChimneyBlock.traceStove(level, pos);
                be.fxTraceTick = now;
            }
            var t = be.fxTrace;
            if (t.draught().good) {
                if (r.nextInt(4 * thin) == 0) {
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                            t.exitX() + 0.5 + (r.nextDouble() - 0.5) * 0.3, t.exitY() + 1.02, t.exitZ() + 0.5 + (r.nextDouble() - 0.5) * 0.3,
                            (r.nextDouble() - 0.5) * 0.01, 0.06, (r.nextDouble() - 0.5) * 0.01);
                }
            } else if (r.nextInt(3 * thin) == 0) {
                // Out of the firebox and over the stones
                level.addParticle(smokeParticle(), pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + 0.95,
                        pos.getZ() + 0.2 + r.nextDouble() * 0.6, 0, 0.02, 0);
            }
        }
        float smoke = be.smoke();
        if (smoke < 5f) {
            be.fxSmokeRoom = null;
            return;
        }
        if (be.fxSmokeRoom == null || now - be.fxSmokeScanTick >= RESCAN_TICKS || now < be.fxSmokeScanTick) {
            be.fxSmokeRoom = BanyaRoom.scan(level, pos);
            be.fxSmokeScanTick = now;
        }
        RoomScan.Result room = be.fxSmokeRoom;
        if (room.ceiling.length == 0) return;
        // A grey layer under the ceiling, thicker and lower the more smoke there is (never right in your face)
        Vec3 eye = mc.player.getEyePosition();
        float rate = smoke / 100f * Mth.clamp(room.volume() / 60f, 1f, 3f) * 0.5f / thin;
        int puffs = (int) rate + (r.nextFloat() < rate - (int) rate ? 1 : 0);
        for (int i = 0; i < puffs; i++) {
            long cell = room.ceiling[r.nextInt(room.ceiling.length)];
            double drop = smoke / 100f * 1.2 * r.nextDouble();
            double x = RoomScan.x(cell) + r.nextDouble(), y = RoomScan.y(cell) + 0.6 - drop, z = RoomScan.z(cell) + r.nextDouble();
            if (eye.distanceToSqr(x, y, z) < 4.0) continue;
            level.addParticle(smokeParticle(), x, y, z, 0, 0, 0);
        }
        // Rolling out of an open door
        if (!room.sealed() && room.openings.length > 0 && r.nextInt(2) == 0) {
            long o = room.openings[r.nextInt(room.openings.length)];
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, RoomScan.x(o) + r.nextDouble(), RoomScan.y(o) + 1.6,
                    RoomScan.z(o) + r.nextDouble(), 0, 0.03, 0);
        }
    }
}
