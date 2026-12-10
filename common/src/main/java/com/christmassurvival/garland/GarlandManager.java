package com.christmassurvival.garland;

import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.block.GarlandLightNodeBlock;
import com.christmassurvival.block.LightPower;
import com.christmassurvival.block.WallLightsBlockEntity;
import com.christmassurvival.delivery.GiftLootTable;
import com.christmassurvival.item.GarlandControllerItem;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.lights.LightApplier;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightGroupsSavedData;
import com.christmassurvival.lights.LightLinker;
import com.christmassurvival.network.SyncGarlandSpansPayload;
import com.christmassurvival.network.SyncPendingAnchorPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.WearableLightLink;
import com.christmassurvival.wearable.WearableLoot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Server-side coordinator for draped point-to-point holiday strands, clipped ornaments,
 * real span light nodes, Garland Controller linking, and anchor break cleanup.
 */
public final class GarlandManager {
    /** Hook set by ClientGarlandState on the client so server-neutral code never loads client classes. */
    public static BooleanSupplier clientHasPendingAnchor = () -> false;

    public record PendingAnchor(StrandKind kind, BlockPos pos, @Nullable Direction face, Vec3 anchor, ResourceKey<Level> dimension) {}

    private static final Map<UUID, PendingAnchor> PENDING = new ConcurrentHashMap<>();

    private GarlandManager() {}

    public static boolean hasPendingAnchor(Player player) {
        if (player.level().isClientSide()) return clientHasPendingAnchor.getAsBoolean();
        return PENDING.containsKey(player.getUUID());
    }

    public static void clearPendingAnchor(ServerPlayer player, boolean notify) {
        PendingAnchor old = PENDING.remove(player.getUUID());
        if (old != null) {
            Services.PLATFORM.sendToPlayer(player, SyncPendingAnchorPayload.cleared());
            if (notify) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.garland.cancelled")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    public static void syncAllToPlayer(ServerPlayer player) {
        PENDING.remove(player.getUUID());
        Services.PLATFORM.sendToPlayer(player, SyncPendingAnchorPayload.cleared());
        HangingGarlandSavedData data = HangingGarlandSavedData.get(player.serverLevel());
        Services.PLATFORM.sendToPlayer(player, SyncGarlandSpansPayload.full(List.copyOf(data.all())));
    }

    public static void broadcastUpsert(ServerLevel level, GarlandSpan span) {
        SyncGarlandSpansPayload pkt = SyncGarlandSpansPayload.upsert(span);
        for (ServerPlayer sp : level.players()) {
            Services.PLATFORM.sendToPlayer(sp, pkt);
        }
    }

    private static void broadcastRemove(ServerLevel level, UUID spanId) {
        SyncGarlandSpansPayload pkt = SyncGarlandSpansPayload.remove(spanId);
        for (ServerPlayer sp : level.players()) {
            Services.PLATFORM.sendToPlayer(sp, pkt);
        }
    }

    /** Handles click A (set anchor) or click B (drape span, optionally chaining into the next span). */
    public static InteractionResult tryAnchorOrDrape(Player player, InteractionHand hand, StrandKind kind,
                                                     BlockPos pos, Direction face) {
        Level level = player.level();
        if (!GarlandRules.canAnchorBlock(level, pos, face)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        ServerLevel sl = sp.serverLevel();
        BlockState clickedState = sl.getBlockState(pos);
        @Nullable Direction effectiveFace = GarlandRules.isPostBlock(clickedState) ? null : face;
        Vec3 anchorPt = GarlandRules.computeAnchorPoint(pos, clickedState, face, kind.layerYOffset());
        PendingAnchor pending = PENDING.get(sp.getUUID());

        if (pending == null || pending.kind() != kind || !pending.dimension().equals(sl.dimension())) {
            setPending(sp, new PendingAnchor(kind, pos.immutable(), effectiveFace, anchorPt, sl.dimension()));
            sl.playSound(null, pos, kind.placeSound(), SoundSource.BLOCKS, 0.7f, 1.25f);
            sp.displayClientMessage(Component.translatable("message.christmassurvival.garland.anchor_set")
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }

        // Clicking the exact same anchor while holding it cancels instead of creating a zero-length span
        if (pending.pos().equals(pos) && pending.anchor().distanceTo(anchorPt) < GarlandRules.MIN_SPAN_LENGTH) {
            clearPendingAnchor(sp, true);
            return InteractionResult.CONSUME;
        }

        double dist = pending.anchor().distanceTo(anchorPt);
        if (!GarlandRules.isValidSpan(pending.anchor(), anchorPt)) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.garland.too_far",
                    (int) GarlandRules.MAX_SPAN_LENGTH).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        int cost = GarlandRules.itemCostForDistance(dist);
        ItemStack held = sp.getItemInHand(hand);
        if (!sp.getAbilities().instabuild && held.getCount() < cost) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.garland.need_items", cost)
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        if (!sp.getAbilities().instabuild) {
            held.shrink(cost);
        }

        float sag = GarlandRules.autoSagFor(pending.anchor(), anchorPt);
        GarlandSpan span = new GarlandSpan(UUID.randomUUID(), kind, pending.pos(), pending.anchor(), pending.face(),
                pos.immutable(), anchorPt, effectiveFace, cost, sag);

        HangingGarlandSavedData data = HangingGarlandSavedData.get(sl);
        if (kind == StrandKind.LIGHTS) {
            UUID adopted = adoptGroupFromAnchors(sl, data, span.posA, span.posB);
            placeLightNodes(sl, span, LightApplier.powerFor(
                    adopted == null ? null : LightGroupsSavedData.get(sl.getServer()).get(adopted)));
            data.put(span);
            if (adopted != null) {
                LightLinker.relinkDrapedOrBlockRun(sl, span.id, adopted);
            }
        } else {
            data.put(span);
        }

        broadcastUpsert(sl, span);
        sl.playSound(null, pos, kind.placeSound(), SoundSource.BLOCKS, 0.9f, 1.0f);

        // Sneak-clicking point B keeps point B as the next anchor so players can string multi-post festoons smoothly!
        if (sp.isSecondaryUseActive() && (sp.getAbilities().instabuild || !held.isEmpty())) {
            setPending(sp, new PendingAnchor(kind, pos.immutable(), effectiveFace, anchorPt, sl.dimension()));
            sp.displayClientMessage(Component.translatable("message.christmassurvival.garland.chained", cost)
                    .withStyle(ChatFormatting.GREEN), true);
        } else {
            clearPendingAnchor(sp, false);
        }
        return InteractionResult.CONSUME;
    }

    private static void setPending(ServerPlayer player, PendingAnchor anchor) {
        PENDING.put(player.getUUID(), anchor);
        Services.PLATFORM.sendToPlayer(player, new SyncPendingAnchorPayload(true, anchor.kind(), anchor.pos(), anchor.anchor()));
    }

    @Nullable
    private static UUID adoptGroupFromAnchors(ServerLevel level, HangingGarlandSavedData data, BlockPos a, BlockPos b) {
        List<UUID> groups = new ArrayList<>();
        collectAnchorGroups(level, data, a, groups);
        collectAnchorGroups(level, data, b, groups);
        return LightLinker.adoptGroup(groups);
    }

    private static void collectAnchorGroups(ServerLevel level, HangingGarlandSavedData data, BlockPos pos, List<UUID> out) {
        for (GarlandSpan s : data.atAnchor(pos)) {
            if (s.kind == StrandKind.LIGHTS && s.lightGroup != null) out.add(s.lightGroup);
        }
        for (Direction d : Direction.values()) {
            BlockPos adj = pos.relative(d);
            if (level.getBlockEntity(adj) instanceof WallLightsBlockEntity be && be.lightGroup() != null) {
                out.add(be.lightGroup());
            }
        }
    }

    private static void placeLightNodes(ServerLevel level, GarlandSpan span, LightPower power) {
        span.lightNodes.clear();
        BlockState nodeState = ModBlocks.GARLAND_LIGHT_NODE.get().defaultBlockState().setValue(LightPower.PROPERTY, power);
        for (BlockPos p : GarlandRules.sampleLightNodePositions(span.anchorA, span.anchorB, span.sag)) {
            if (level.isInWorldBounds(p) && level.getBlockState(p).isAir()) {
                level.setBlock(p, nodeState, Block.UPDATE_CLIENTS);
                span.lightNodes.add(p);
            }
        }
    }

    private static void removeLightNodes(ServerLevel level, GarlandSpan span) {
        for (BlockPos p : span.lightNodes) {
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof GarlandLightNodeBlock) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        span.lightNodes.clear();
    }

    /** Clips a Bauble, Ornament, Bow, Wreath, or Stocking onto a draped strand at parameter t. */
    public static void clipDecor(ServerPlayer player, UUID spanId, float rawT, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan span = data.get(spanId);
        if (span == null) return;

        float t = Math.max(0.08f, Math.min(0.92f, rawT));
        Vec3 pt = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, t);
        if (player.getEyePosition().distanceToSqr(pt) > 64.0) return;

        ItemStack held = player.getItemInHand(hand);
        DecorKind decor = DecorKind.fromItem(held);
        if (decor == null) return;

        double spanLen = span.anchorA.distanceTo(span.anchorB);
        for (GarlandSpan.ClippedDecor existing : span.ornaments) {
            if (Math.abs(existing.t - t) * spanLen < GarlandRules.MIN_ORNAMENT_SPACING) {
                return;
            }
        }

        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        span.ornaments.add(new GarlandSpan.ClippedDecor(UUID.randomUUID(), decor, t, false, false));
        data.setDirty();
        broadcastUpsert(level, span);
        level.playSound(null, BlockPos.containing(pt), SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.75f, 1.2f);
    }

    /** Surgically cuts either a single clipped ornament OR an entire draped strand with full item refund. */
    public static void cutSpanOrOrnament(ServerPlayer player, UUID spanId, @Nullable UUID ornamentId, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan span = data.get(spanId);
        if (span == null) return;

        if (ornamentId != null) {
            GarlandSpan.ClippedDecor target = span.findOrnament(ornamentId);
            if (target == null) return;
            Vec3 pt = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, target.t);
            if (player.getEyePosition().distanceToSqr(pt) > 64.0) return;

            span.ornaments.remove(target);
            data.setDirty();
            broadcastUpsert(level, span);
            if (!player.getAbilities().instabuild) {
                ItemStack drop = new ItemStack(target.kind.item());
                if (!player.getInventory().add(drop)) {
                    Block.popResource(level, BlockPos.containing(pt), drop);
                }
            }
            if (player.getItemInHand(hand).getItem() instanceof ShearsItem) {
                player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            level.playSound(null, BlockPos.containing(pt), SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8f, 1.15f);
            return;
        }

        Vec3 mid = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, 0.5f);
        double maxDistSq = Math.pow(GarlandRules.MAX_SPAN_LENGTH + 8.0, 2.0);
        if (player.getEyePosition().distanceToSqr(span.anchorA) > maxDistSq
                && player.getEyePosition().distanceToSqr(mid) > maxDistSq) {
            return;
        }
        detachSpan(level, data, span, player, hand);
    }

    private static void detachSpan(ServerLevel level, HangingGarlandSavedData data, GarlandSpan span,
                                   @Nullable ServerPlayer breaker, @Nullable InteractionHand hand) {
        data.remove(span.id);
        removeLightNodes(level, span);
        broadcastRemove(level, span.id);

        Vec3 dropPos = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, 0.5f);
        BlockPos blockDrop = BlockPos.containing(dropPos);
        if (breaker == null || !breaker.getAbilities().instabuild) {
            giveOrDrop(level, breaker, blockDrop, new ItemStack(span.kind.item(), span.itemCost));
            for (GarlandSpan.ClippedDecor d : span.ornaments) {
                giveOrDrop(level, breaker, blockDrop, new ItemStack(d.kind.item()));
            }
        }
        if (breaker != null && hand != null && breaker.getItemInHand(hand).getItem() instanceof ShearsItem) {
            breaker.getItemInHand(hand).hurtAndBreak(1, breaker, LivingEntity.getSlotForHand(hand));
        }
        level.playSound(null, blockDrop, span.kind.breakSound(), SoundSource.BLOCKS, 0.85f, 1.0f);

        if (span.kind == StrandKind.LIGHTS && span.lightGroup != null) {
            LightLinker.recountMembers(level, span.lightGroup);
        }
    }

    private static void giveOrDrop(ServerLevel level, @Nullable ServerPlayer player, BlockPos fallback, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (player != null) {
            ItemStack copy = stack.copy();
            if (player.getInventory().add(copy) && copy.isEmpty()) return;
            Block.popResource(level, fallback, copy);
        } else {
            Block.popResource(level, fallback, stack);
        }
    }

    /** Handles cookie/milk treats and collecting filled gifts / Cursed Coal on garland-clipped stockings. */
    public static void useClippedStocking(ServerPlayer player, UUID spanId, UUID ornamentId, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan span = data.get(spanId);
        if (span == null) return;
        GarlandSpan.ClippedDecor decor = span.findOrnament(ornamentId);
        if (decor == null || decor.kind != DecorKind.STOCKING) return;

        Vec3 pt = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, decor.t);
        if (player.getEyePosition().distanceToSqr(pt) > 64.0) return;
        BlockPos pos = BlockPos.containing(pt);

        ItemStack stack = player.getItemInHand(hand);
        if (com.christmassurvival.food.SantaTreatRules.isSantaTreat(stack)) {
            int pts = com.christmassurvival.food.SantaTreatRules.treatPoints(stack, true);
            ChristmasStockingBlock.tryOfferTreat(player, stack, hand, level, pos, pts);
            return;
        }
        if (decor.filled) {
            boolean isNaughty = decor.naughty;
            decor.filled = false;
            decor.naughty = false;
            data.setDirty();
            broadcastUpsert(level, span);
            if (isNaughty) {
                Block.popResource(level, pos, new ItemStack(ModItems.CURSED_COAL.get(), 3 + level.random.nextInt(3)));
                if (level.random.nextFloat() < 0.12f) {
                    Block.popResource(level, pos, WearableLoot.cursedGloves(level.registryAccess()));
                }
                level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y - 0.25, pt.z, 16, 0.25, 0.25, 0.25, 0.04);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
            } else {
                KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(player));
                List<ItemStack> loot = GiftLootTable.rollLoot(tier.isNice() ? tier : KarmaTier.NICE,
                        false, false, false, false, false,
                        WearableLoot.giftBonusRolls(player, tier.isNaughty()), level.random);
                for (ItemStack item : loot) {
                    Block.popResource(level, pos, item);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pt.x, pt.y - 0.25, pt.z, 18, 0.3, 0.3, 0.3, 0.05);
                level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, 1.4f);
            }
        }
    }

    /** Syncs a light-strung wearable (Reindeer Antlers / sweater / pet costume) to a draped Christmas Lights span. */
    public static void linkWearable(ServerPlayer player, UUID spanId, InteractionHand hand) {
        ServerLevel level = player.serverLevel();
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan span = data.get(spanId);
        if (span == null || span.kind != StrandKind.LIGHTS) return;
        ItemStack stack = player.getItemInHand(hand);
        if (!WearableLightLink.canLink(stack)) return;

        UUID next = WearableLightLink.nextLink(stack.get(ModDataComponents.LIGHT_LINK.get()), span.lightGroup);
        if (next == null) stack.remove(ModDataComponents.LIGHT_LINK.get());
        else stack.set(ModDataComponents.LIGHT_LINK.get(), next);

        player.displayClientMessage(Component.translatable(next == null
                ? "message.christmassurvival.antlers_unlinked" : "message.christmassurvival.antlers_linked")
                .withStyle(ChatFormatting.YELLOW), true);
        level.playSound(null, BlockPos.containing(span.anchorA), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.7f, next == null ? 0.8f : 1.5f);
    }

    /** Periodically verifies loaded spans' anchors still exist and clears stale pending anchors. */
    public static void tickServer(ServerLevel level) {
        long time = level.getGameTime();
        if (time % 10 != 0) return;

        for (ServerPlayer sp : level.players()) {
            PendingAnchor pending = PENDING.get(sp.getUUID());
            if (pending != null && pending.dimension().equals(level.dimension())) {
                boolean holdingSame = StrandKind.fromItem(sp.getMainHandItem()) == pending.kind()
                        || StrandKind.fromItem(sp.getOffhandItem()) == pending.kind();
                if (!holdingSame || sp.position().distanceToSqr(pending.anchor()) > GarlandRules.MAX_ANCHOR_WALK_DISTANCE * GarlandRules.MAX_ANCHOR_WALK_DISTANCE) {
                    clearPendingAnchor(sp, false);
                }
            }
        }

        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        List<GarlandSpan> broken = new ArrayList<>();
        for (GarlandSpan span : data.all()) {
            if (!level.isLoaded(span.posA) || !level.isLoaded(span.posB)) continue;
            if (level.getBlockState(span.posA).isAir() || level.getBlockState(span.posB).isAir()) {
                broken.add(span);
            }
        }
        for (GarlandSpan span : broken) {
            detachSpan(level, data, span, null, null);
        }
    }

    /** Updates LightPower on every invisible light node of linked draped LIGHTS spans in a controller group. */
    public static void applyLightGroup(ServerLevel anyLevel, LightGroup group) {
        LightPower power = LightApplier.powerFor(group);
        for (ServerLevel level : anyLevel.getServer().getAllLevels()) {
            HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
            for (GarlandSpan span : data.all()) {
                if (span.kind == StrandKind.LIGHTS && group.id.equals(span.lightGroup)) {
                    setSpanPower(level, span, power);
                }
            }
        }
    }

    public static void setSpanPower(ServerLevel level, GarlandSpan span, LightPower power) {
        for (BlockPos p : span.lightNodes) {
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof GarlandLightNodeBlock && s.getValue(LightPower.PROPERTY) != power) {
                level.setBlock(p, s.setValue(LightPower.PROPERTY, power), Block.UPDATE_CLIENTS);
            }
        }
    }

    public static int countSpansInGroup(MinecraftServer server, UUID groupId) {
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (GarlandSpan span : HangingGarlandSavedData.get(level).all()) {
                if (span.kind == StrandKind.LIGHTS && groupId.equals(span.lightGroup)) count++;
            }
        }
        return count;
    }

    /** Fills the nearest unfilled garland-clipped stocking during morning gift/coal delivery, if one is in range. */
    public static boolean tryFillNearestClippedStocking(ServerLevel level, BlockPos center, int radius, boolean naughty) {
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan bestSpan = null;
        GarlandSpan.ClippedDecor bestDecor = null;
        double bestDistSq = (double) radius * radius;
        Vec3 c = Vec3.atCenterOf(center);
        for (GarlandSpan span : data.all()) {
            for (GarlandSpan.ClippedDecor d : span.ornaments) {
                if (d.kind != DecorKind.STOCKING || d.filled) continue;
                Vec3 pt = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, d.t);
                double distSq = pt.distanceToSqr(c);
                if (distSq <= bestDistSq) {
                    bestDistSq = distSq;
                    bestSpan = span;
                    bestDecor = d;
                }
            }
        }
        if (bestSpan == null || bestDecor == null) return false;
        bestDecor.filled = true;
        bestDecor.naughty = naughty;
        data.setDirty();
        broadcastUpsert(level, bestSpan);
        if (!naughty) {
            Vec3 pt = GarlandRules.sampleCatenary(bestSpan.anchorA, bestSpan.anchorB, bestSpan.sag, bestDecor.t);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pt.x, pt.y - 0.25, pt.z, 16, 0.3, 0.3, 0.3, 0.04);
        }
        return true;
    }

    /** Clears pending anchor if a player clicks in open air. */
    public static void cancelPendingOnAir(ServerPlayer player) {
        clearPendingAnchor(player, true);
    }

    /** Links/unlinks a draped LIGHTS span (and connected spans sharing anchors) with a Garland Controller. */
    public static LightLinker.LinkResult toggleSpanWithController(ServerPlayer player, ItemStack controller,
                                                                    UUID spanId, @Nullable String password) {
        return LightLinker.toggleDrapedSpan(player, controller, spanId, password);
    }

    /** Collects all connected draped LIGHTS spans starting from {@code startId} via shared anchor BlockPos. */
    public static List<GarlandSpan> walkConnectedLightSpans(ServerLevel level, UUID startId) {
        HangingGarlandSavedData data = HangingGarlandSavedData.get(level);
        GarlandSpan start = data.get(startId);
        if (start == null || start.kind != StrandKind.LIGHTS) return List.of();
        List<GarlandSpan> ordered = new ArrayList<>();
        Set<UUID> visited = new HashSet<>();
        List<GarlandSpan> stack = new ArrayList<>();
        stack.add(start);
        while (!stack.isEmpty() && ordered.size() < LightLinker.MAX_RUN) {
            GarlandSpan cur = stack.remove(stack.size() - 1);
            if (!visited.add(cur.id)) continue;
            ordered.add(cur);
            for (BlockPos anchor : new BlockPos[]{cur.posA, cur.posB}) {
                for (GarlandSpan nb : data.atAnchor(anchor)) {
                    if (nb.kind == StrandKind.LIGHTS && !visited.contains(nb.id)) {
                        stack.add(nb);
                    }
                }
            }
        }
        return ordered;
    }
}
