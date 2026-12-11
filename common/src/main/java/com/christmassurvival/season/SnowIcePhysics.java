package com.christmassurvival.season;

import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.SnowloggedBlockEntity;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Unified realistic Snow & Ice Physics engine:
 * - Snowlogging wild flora & fences (preserving plants intact inside snow layers)
 * - Smooth natural drift slumping into rounded snowhills
 * - Falling snow merging & tree-leaf snow showers
 * - Deep snow wading slowdown & walkable footpath compaction
 * - Shoreline-first spreading Thin Ice -> Solid Ice freeze & freezing winter water chill
 * - Hanging 3D Icicle growth under snowy eaves & snowball impact physics
 */
public final class SnowIcePhysics {
    private static final Map<UUID, BlockPos> LAST_STEPPED_POS = new HashMap<>();

    private SnowIcePhysics() {}

    /** Pure rule: snow slumps smoothly when >= 3 layers deep and >= 3 layers higher than a neighbor. */
    public static boolean shouldSlump(int hereLayers, int neighborLayers) {
        return hereLayers >= 3 && (hereLayers - neighborLayers) >= 3;
    }

    /** Pure rule: deep snow wading speed multiplier (Leather Boots act like snowshoes!). */
    public static float wadingSpeedMultiplier(int snowLayers, boolean wearingLeatherBoots) {
        if (snowLayers < 4) return 1.0f;
        if (snowLayers <= 5) return wearingLeatherBoots ? 0.90f : 0.78f;
        return wearingLeatherBoots ? 0.82f : 0.65f;
    }

    public static int getSnowLayers(BlockState state) {
        if (state.is(Blocks.SNOW)) return state.getValue(SnowLayerBlock.LAYERS);
        if (state.is(ModBlocks.SNOWLOGGED_BLOCK.get())) return state.getValue(SnowloggedBlock.LAYERS);
        return 0;
    }

    public static boolean setSnowLayers(ServerLevel level, BlockPos pos, BlockState state, int newLayers) {
        int clamped = Math.max(0, Math.min(8, newLayers));
        if (state.is(Blocks.SNOW)) {
            if (clamped == 0) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else {
                level.setBlock(pos, state.setValue(SnowLayerBlock.LAYERS, clamped), Block.UPDATE_CLIENTS);
            }
            return true;
        }
        if (state.is(ModBlocks.SNOWLOGGED_BLOCK.get())) {
            if (clamped == 0) {
                SnowloggedBlock.restoreContained(level, pos);
            } else {
                level.setBlock(pos, state.setValue(SnowloggedBlock.LAYERS, clamped), Block.UPDATE_CLIENTS);
            }
            return true;
        }
        return false;
    }

    /**
     * Places or stacks 1 snow layer at {@code pos} (handling air, existing Snow, existing SnowloggedBlock,
     * and cleanly snowlogging wild grass, flowers, ferns, bushes, saplings, and fences!).
     */
    public static boolean placeOrStackSnow(ServerLevel level, BlockPos pos, int maxLayers,
                                           boolean allowSnowlog, boolean allowSlump) {
        BlockState here = level.getBlockState(pos);

        if (here.isAir()) {
            BlockState snow1 = Blocks.SNOW.defaultBlockState();
            if (snow1.canSurvive(level, pos)) {
                level.setBlock(pos, snow1, Block.UPDATE_CLIENTS);
                return true;
            }
            return false;
        }

        if (here.is(Blocks.SNOW)) {
            int layers = here.getValue(SnowLayerBlock.LAYERS);
            if (layers < maxLayers) {
                level.setBlock(pos, here.setValue(SnowLayerBlock.LAYERS, layers + 1), Block.UPDATE_CLIENTS);
                if (allowSlump && ModConfig.get().realisticSnowPhysics) {
                    trySlump(level, pos);
                }
                return true;
            }
            return false;
        }

        if (here.is(ModBlocks.SNOWLOGGED_BLOCK.get())) {
            int layers = here.getValue(SnowloggedBlock.LAYERS);
            if (layers < maxLayers) {
                level.setBlock(pos, here.setValue(SnowloggedBlock.LAYERS, layers + 1), Block.UPDATE_CLIENTS);
                if (allowSlump && ModConfig.get().realisticSnowPhysics) {
                    trySlump(level, pos);
                }
                return true;
            }
            return false;
        }

        if (allowSnowlog && ModConfig.get().realisticSnowPhysics && SnowloggedBlock.canSnowlog(here)) {
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                return false;
            }
            BlockState snowlogged = ModBlocks.SNOWLOGGED_BLOCK.get().defaultBlockState()
                    .setValue(SnowloggedBlock.LAYERS, 1)
                    .setValue(SnowloggedBlock.SOLID_COLLISION, SnowloggedBlock.hasSolidContainedCollision(here));
            level.setBlock(pos, snowlogged, Block.UPDATE_ALL);
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SnowloggedBlockEntity sbe) {
                sbe.setContainedState(here);
            }
            return true;
        }

        return false;
    }

    /**
     * Smoothly slumps 1 snow layer from a steep drift onto a lower adjacent horizontal neighbor
     * so snowdrifts naturally sculpt gentle sloped hills instead of jagged vertical pillars!
     */
    public static boolean trySlump(ServerLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        int hereLayers = getSnowLayers(here);
        if (hereLayers < 3) return false;

        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        int start = level.random.nextInt(4);
        BlockPos bestTarget = null;
        int lowestLayers = hereLayers;

        for (int i = 0; i < 4; i++) {
            Direction dir = dirs[(start + i) % 4];
            BlockPos adj = pos.relative(dir);
            BlockState adjState = level.getBlockState(adj);

            int adjLayers = getSnowLayers(adjState);
            if (adjLayers > 0) {
                if (shouldSlump(hereLayers, adjLayers) && adjLayers < lowestLayers) {
                    lowestLayers = adjLayers;
                    bestTarget = adj;
                }
            } else if (adjState.isAir() || SnowloggedBlock.canSnowlog(adjState)) {
                // Check same level or 1-block step down
                if (level.getBlockState(adj.below()).isFaceSturdy(level, adj.below(), Direction.UP)) {
                    if (shouldSlump(hereLayers, 0) && 0 < lowestLayers) {
                        lowestLayers = 0;
                        bestTarget = adj;
                    }
                } else if (adjState.isAir()) {
                    BlockPos stepDown = adj.below();
                    BlockState downState = level.getBlockState(stepDown);
                    int downLayers = getSnowLayers(downState);
                    if ((downLayers > 0 && downLayers < 8)
                            || (downState.isAir() && level.getBlockState(stepDown.below()).isFaceSturdy(level, stepDown.below(), Direction.UP))
                            || SnowloggedBlock.canSnowlog(downState)) {
                        lowestLayers = -1;
                        bestTarget = stepDown;
                        break;
                    }
                }
            }
        }

        if (bestTarget == null) return false;
        if (placeOrStackSnow(level, bestTarget, 8, true, false)) {
            setSnowLayers(level, pos, here, hereLayers - 1);
            return true;
        }
        return false;
    }

    /** Merges falling snow layers cleanly onto existing snow/snowlogged flora with slumping & snow puff. */
    public static boolean mergeFallingSnow(ServerLevel level, BlockPos landPos, int incomingLayers) {
        if (incomingLayers <= 0) return false;
        BlockState existing = level.getBlockState(landPos);
        int cur = getSnowLayers(existing);

        if (cur > 0) {
            int total = cur + incomingLayers;
            int bottom = Math.min(8, total);
            int overflow = total - bottom;
            setSnowLayers(level, landPos, existing, bottom);
            if (overflow > 0 && level.getBlockState(landPos.above()).isAir()) {
                level.setBlock(landPos.above(), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, Math.min(8, overflow)), Block.UPDATE_ALL);
                trySlump(level, landPos.above());
            } else {
                trySlump(level, landPos);
            }
            playSoftLandEffect(level, landPos);
            return true;
        }

        if (SnowloggedBlock.canSnowlog(existing)) {
            if (placeOrStackSnow(level, landPos, 8, true, false)) {
                if (incomingLayers > 1) {
                    setSnowLayers(level, landPos, level.getBlockState(landPos), Math.min(8, incomingLayers));
                }
                trySlump(level, landPos);
                playSoftLandEffect(level, landPos);
                return true;
            }
        }
        return false;
    }

    private static void playSoftLandEffect(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 0.55f, 1.0f);
        level.sendParticles(ParticleTypes.SNOWFLAKE,
                pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                6, 0.3, 0.15, 0.3, 0.03);
    }

    /**
     * Grows 3D Hanging Icicles (size 1 -> 2 -> 3) beneath snow-covered roof eaves,
     * overhangs, and snowy tree limbs during cold winter weather!
     */
    public static void tryGrowIcicleUnderEave(ServerLevel level, int x, int z) {
        if (!ModConfig.get().hangingIciclesEnabled) return;
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
        if (!level.canSeeSky(top)) return;
        if (!level.getBiome(top).value().hasPrecipitation()) return;

        // Locate the eave block underneath the snow layer on top
        BlockPos snowPos = getSnowLayers(level.getBlockState(top)) > 0 ? top
                : (getSnowLayers(level.getBlockState(top.below())) > 0 ? top.below() : null);
        if (snowPos == null) return;

        BlockPos eavePos = snowPos.below();
        BlockState eaveState = level.getBlockState(eavePos);
        if (!eaveState.isFaceSturdy(level, eavePos, Direction.DOWN) && !eaveState.is(BlockTags.LEAVES)) {
            return;
        }

        BlockPos hangPos = eavePos.below();
        if (level.getBrightness(LightLayer.BLOCK, hangPos) >= 11
                || com.christmassurvival.thermal.HeatMelt.meltsAt(level, hangPos)) return;
        // Require open drop space underneath so icicles hang under real overhangs, not buried underground
        if (!level.getBlockState(hangPos.below()).isAir()) return;

        BlockState hangState = level.getBlockState(hangPos);
        if (hangState.isAir()) {
            // Only form on real edges/overhangs (at least 1 open air side next to the eave)
            boolean isEdge = false;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(eavePos.relative(dir)).isAir()) {
                    isEdge = true;
                    break;
                }
            }
            if (isEdge) {
                level.setBlock(hangPos, ModBlocks.ICICLE.get().defaultBlockState().setValue(IcicleBlock.SIZE, 1), Block.UPDATE_ALL);
            }
        } else if (hangState.is(ModBlocks.ICICLE.get())) {
            int size = hangState.getValue(IcicleBlock.SIZE);
            if (size < 3 && level.random.nextFloat() < 0.35f) {
                level.setBlock(hangPos, hangState.setValue(IcicleBlock.SIZE, size + 1), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * A big icicle right above a player may crack and drop on their head. The crack is audible a
     * second before it falls, so a player who listens can step aside. Call every 10 ticks.
     */
    public static void checkIciclesAbovePlayer(ServerLevel level, ServerPlayer player) {
        if (!ModConfig.get().hangingIciclesEnabled || player.getAbilities().instabuild || player.isSpectator()) return;
        BlockPos.MutableBlockPos p = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()).mutable();
        for (int i = 0; i < 12; i++, p.move(Direction.UP)) {
            BlockState state = level.getBlockState(p);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof IcicleBlock && IcicleBlock.isDangerous(level, p)) {
                int length = IcicleBlock.chainLength(level, IcicleBlock.chainTop(level, p));
                float chance = length >= 2 ? 0.10f : 0.035f;
                if (level.random.nextFloat() < chance) {
                    IcicleBlock.startCracking(level, p);
                }
            }
            return;
        }
    }

    /**
     * Deep snow wading slowdown (Leather Boots reduce drag like snowshoes) + walkable footpath compaction!
     */
    public static void applySnowWadingAndCompaction(ServerLevel level, ServerPlayer player, long gameTime) {
        if (!ModConfig.get().realisticSnowPhysics || player.isSpectator() || player.getAbilities().flying) return;

        BlockPos feetPos = player.blockPosition();
        BlockState feetState = level.getBlockState(feetPos);
        int layers = getSnowLayers(feetState);
        if (layers <= 0) {
            LAST_STEPPED_POS.remove(player.getUUID());
            return;
        }

        // 1. Deep Snow Wading (4+ layers): smooth slowness without rubber-banding, halved by Leather Boots
        if (layers >= 4 && !player.getAbilities().instabuild && gameTime % 10L == 0L
                && !com.christmassurvival.wearable.WearableEffects.snowshoesIgnoreDeepSnow(player)) {
            ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
            boolean snowshoes = !boots.isEmpty() && boots.is(ItemTags.FREEZE_IMMUNE_WEARABLES);
            int amp = (layers >= 6 && !snowshoes) ? 1 : 0;
            if (!snowshoes || layers >= 6) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 18, amp, true, false, false));
            }
        }

        // 2. Footpath Compaction: walking onto a new snow block packs deep snow down layer by layer!
        BlockPos prevPos = LAST_STEPPED_POS.get(player.getUUID());
        if (!feetPos.equals(prevPos)) {
            LAST_STEPPED_POS.put(player.getUUID(), feetPos.immutable());
            if (layers >= 2 && level.random.nextFloat() < 0.32f) {
                setSnowLayers(level, feetPos, feetState, layers - 1);
                level.playSound(null, feetPos, SoundEvents.SNOW_STEP, SoundSource.PLAYERS, 0.45f, 0.85f);
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        player.getX(), player.getY() + 0.15, player.getZ(),
                        4, 0.22, 0.08, 0.22, 0.02);
            }
        }
    }

    /** Rapid frostbite chill when plunging through cracked Thin Ice or swimming in freezing winter water! */
    public static void applyFreezingWaterChill(ServerLevel level, ServerPlayer player) {
        if (!ModConfig.get().realisticIcePhysics || player.getAbilities().instabuild || player.isSpectator()) return;
        if (!player.isInWater()) return;

        BlockPos pos = player.blockPosition();
        if (!level.canSeeSky(pos.above())) return;
        if (!level.getBiome(pos).value().hasPrecipitation()) return;

        if (ModConfig.get().thermalSystemEnabled) {
            com.christmassurvival.thermal.ThermalManager.addFreezingWaterExposure(player);
            return;
        }

        int leather = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = player.getItemBySlot(slot);
            if (!piece.isEmpty() && piece.is(ItemTags.FREEZE_IMMUNE_WEARABLES)) leather++;
        }
        if (leather >= 2) return;

        int gain = leather == 1 ? 3 : 6;
        int cap = com.christmassurvival.config.ModConfig.get().frostDamageEnabled
                ? player.getTicksRequiredToFreeze() + 30 : player.getTicksRequiredToFreeze() - 1;
        if (player.getTicksFrozen() < cap) {
            player.setTicksFrozen(Math.min(cap, player.getTicksFrozen() + gain));
        }
    }

    /** Shakes snow off nearby tree leaves when chopping a log or breaking leaves in winter! */
    public static void shakeSnowFromTreeLeaves(ServerLevel level, BlockPos origin) {
        if (!ModConfig.get().realisticSnowPhysics || !ChristmasSeason.isSnowAndIceActive()) return;
        int dropped = 0;
        RandomSource rand = level.random;
        for (int dx = -2; dx <= 2 && dropped < 4; dx++) {
            for (int dz = -2; dz <= 2 && dropped < 4; dz++) {
                for (int dy = 0; dy <= 3 && dropped < 4; dy++) {
                    BlockPos leafPos = origin.offset(dx, dy, dz);
                    if (!level.getBlockState(leafPos).is(BlockTags.LEAVES)) continue;
                    BlockPos snowPos = leafPos.above();
                    BlockState snowState = level.getBlockState(snowPos);
                    if (snowState.is(Blocks.SNOW) && rand.nextFloat() < 0.45f) {
                        FallingBlockEntity falling = FallingBlockEntity.fall(level, snowPos, snowState);
                        falling.dropItem = false;
                        dropped++;
                    }
                }
            }
        }
        // Always puff a few loose snow crystals off frosted winter boughs when chopped/broken
        if (level.canSeeSky(origin.above())) {
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5,
                    5, 0.45, 0.35, 0.45, 0.03);
        }
    }

    /** Heavy Snowball impacts: knocks down Icicles, cracks Thin Ice, or adds a light snow dusting! */
    public static void handleSnowballBlockHit(ServerLevel level, BlockPos hitPos, Direction hitFace) {
        BlockState hitState = level.getBlockState(hitPos);
        if (hitState.is(ModBlocks.ICICLE.get())) {
            IcicleBlock.detachAndFall(level, hitPos, hitState);
            return;
        }
        if (hitState.is(ModBlocks.THIN_ICE.get())) {
            ThinIceBlock.advanceCrack(level, hitPos, hitState, true);
            return;
        }
        if (!ModConfig.get().realisticSnowPhysics || !ChristmasSeason.isSnowAndIceActive()) return;

        BlockPos dustPos = (hitFace == Direction.UP) ? hitPos.above() : hitPos.relative(hitFace);
        if (getSnowLayers(hitState) > 0) {
            dustPos = hitPos;
        }
        if (level.getBrightness(LightLayer.BLOCK, dustPos) < 12
                && !com.christmassurvival.thermal.HeatMelt.meltsAt(level, dustPos)) {
            if (placeOrStackSnow(level, dustPos, 3, true, true)) {
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        dustPos.getX() + 0.5, dustPos.getY() + 0.25, dustPos.getZ() + 0.5,
                        6, 0.25, 0.15, 0.25, 0.04);
            }
        }
    }
}
