package com.christmassurvival.surveillance;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.SnowIcePhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public final class SurveillanceTracker {
    private static final Queue<PendingTreeCheck> PENDING_TREES = new ArrayDeque<>();
    private static final Map<BlockPos, Long> RECENTLY_BROKEN_SAPLINGS = new HashMap<>();
    private static final Map<String, Long> BILLED_BOXED_VILLAGERS = new HashMap<>();
    private static final Map<BlockPos, Long> BILLED_FLOATING_TREES = new HashMap<>();
    private static final Map<UUID, ShoveRecord> RECENT_SHOVERS = new HashMap<>();
    private static final Map<BlockPos, FeastRecord> RECENT_FEAST_EATERS = new HashMap<>();

    private record ShoveRecord(UUID attackerUuid, long expiresAtTick) {}
    private record FeastRecord(Set<UUID> eaters, long expiresAtTick) {}

    private SurveillanceTracker() {}

    public static void onBlockBroken(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (player.isSpectator()) return;
        long now = level.getGameTime();

        // 1. Floating treetop detection (5-second grace period; checks directly & diagonally above)
        if (state.is(BlockTags.LOGS)) {
            SnowIcePhysics.shakeSnowFromTreeLeaves(level, pos);
            BlockPos foundAbove = findLogAbove(level, pos);
            if (foundAbove != null) {
                PENDING_TREES.add(new PendingTreeCheck(level.dimension(), foundAbove.immutable(), player.getUUID(), now + 100L));
            }
            return;
        }

        // Anti-cheese sapling tracker
        if (state.is(BlockTags.SAPLINGS)) {
            RECENTLY_BROKEN_SAPLINGS.put(pos.immutable(), now + 400L);
            return;
        }

        // Seasonal leaf drops (Festive Sapling / Chestnuts) + realistic snow shower off shaken leaves
        if (state.is(BlockTags.LEAVES)) {
            SnowIcePhysics.shakeSnowFromTreeLeaves(level, pos);
            if (!hasSilkTouch(player, level) && !player.getMainHandItem().is(Items.SHEARS)) {
                ChristmasSeasonManager.onWinterLeavesBroken(level, pos, state, player);
            }
            return;
        }

        // 2. Ecological crime: breaking turtle eggs or beehives/bee nests without Silk Touch
        if (state.is(Blocks.TURTLE_EGG) || state.is(BlockTags.BEEHIVES)) {
            if (!hasSilkTouch(player, level)) {
                KarmaManager.recordDeed(player, DeedType.ECOLOGICAL_CRIME);
            }
            return;
        }

        // 3. Stealing village crops / hay (any growth stage!)
        if (state.is(BlockTags.CROPS) || state.is(Blocks.HAY_BLOCK)) {
            if (isInOrNearVillage(level, pos)) {
                KarmaManager.recordDeed(player, DeedType.STEAL_VILLAGE_CROPS);
            }
            return;
        }

        // 4. Vandalizing village property (chests, beds, bells)
        if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BELL) || state.is(BlockTags.BEDS)) {
            if (isInOrNearVillage(level, pos)) {
                KarmaManager.recordDeed(player, DeedType.VANDALIZE_VILLAGE);
            }
            return;
        }

        // 5. Extinguishing a village hearth during a blizzard
        boolean isLitHearth = (state.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock
                && state.hasProperty(net.minecraft.world.level.block.CampfireBlock.LIT)
                && state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT))
                || state.is(Blocks.FIRE)
                || (com.christmassurvival.registry.ModBlocks.PECH != null
                && state.is(com.christmassurvival.registry.ModBlocks.PECH.get())
                && state.hasProperty(com.christmassurvival.block.PechBlock.LIT)
                && state.getValue(com.christmassurvival.block.PechBlock.LIT));
        if (isLitHearth && isBlizzardWeather() && isInOrNearVillage(level, pos)) {
            KarmaManager.recordDeed(player, DeedType.EXTINGUISH_VILLAGE_HEARTH);
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.EXTINGUISH_VILLAGE_HEARTH);
        }
    }

    public static void onBlockPlaced(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (player.isSpectator()) return;
        long now = level.getGameTime();

        if (state.is(BlockTags.SAPLINGS)) {
            Long blockedUntil = RECENTLY_BROKEN_SAPLINGS.get(pos);
            if (blockedUntil == null || now >= blockedUntil) {
                KarmaManager.recordDeed(player, DeedType.PLANT_SAPLING);
            }
            return;
        }

        if (state.is(BlockTags.CROPS) && isInOrNearVillage(level, pos)) {
            KarmaManager.recordDeed(player, DeedType.REPLANT_CROPS);
            return;
        }

        boolean isWarmthBlock = state.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock
                || (com.christmassurvival.registry.ModBlocks.PECH != null && state.is(com.christmassurvival.registry.ModBlocks.PECH.get()))
                || (com.christmassurvival.registry.ModBlocks.GREENHOUSE_HEATER != null && state.is(com.christmassurvival.registry.ModBlocks.GREENHOUSE_HEATER.get()));
        if (isWarmthBlock && isSevereWinterWeather()) {
            net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(pos).inflate(8.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e == player) continue;
                if (e instanceof Villager || e instanceof ServerPlayer) {
                    boolean cold = e instanceof Villager || e.getTicksFrozen() > 0;
                    if (cold) {
                        KarmaManager.recordDeed(player, DeedType.WARM_STRANGER);
                        com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.WARM_STRANGER);
                        break;
                    }
                }
            }
        }
    }

    public static void onEntityKilled(ServerPlayer killer, LivingEntity victim) {
        if (killer.isSpectator()) return;

        if (victim instanceof Villager) {
            KarmaManager.recordDeed(killer, DeedType.KILL_VILLAGER);
            return;
        }
        if (victim instanceof IronGolem golem && !golem.isPlayerCreated()) {
            KarmaManager.recordDeed(killer, DeedType.KILL_VILLAGER);
            return;
        }
        if (victim instanceof WanderingTrader || victim instanceof TraderLlama) {
            KarmaManager.recordDeed(killer, DeedType.KILL_WANDERING_TRADER);
            return;
        }
        if (victim instanceof TamableAnimal pet && pet.isTame()) {
            KarmaManager.recordDeed(killer, DeedType.KILL_PET);
            return;
        }
        if (victim instanceof AbstractHorse horse && horse.isTamed()) {
            KarmaManager.recordDeed(killer, DeedType.KILL_PET);
            return;
        }
        if (victim instanceof Animal animal && animal.isBaby()) {
            KarmaManager.recordDeed(killer, DeedType.KILL_BABY_ANIMAL);
            return;
        }
        if (victim instanceof com.christmassurvival.entity.KrampusEntity) {
            com.christmassurvival.advancement.WinterEventTrigger.award(killer, com.christmassurvival.registry.ModCriteriaTriggers.KRAMPUS_DEFEATED);
        }
    }

    public static void onEntityHurt(ServerPlayer attacker, LivingEntity victim) {
        if (attacker.isSpectator() || !victim.isAlive()) return;
        if (victim instanceof Villager || victim instanceof ServerPlayer) {
            RECENT_SHOVERS.put(victim.getUUID(), new ShoveRecord(attacker.getUUID(), victim.level().getGameTime() + 60L));
        }
        if (victim instanceof Villager) {
            KarmaManager.recordDeed(attacker, DeedType.HARM_VILLAGER);
        }
    }

    public static void onThinIceVictimStep(Entity victim, ServerLevel level) {
        if (victim == null || level == null) return;
        ShoveRecord rec = RECENT_SHOVERS.get(victim.getUUID());
        if (rec == null || level.getGameTime() > rec.expiresAtTick()) {
            if (rec != null) RECENT_SHOVERS.remove(victim.getUUID());
            return;
        }
        if (rec.attackerUuid().equals(victim.getUUID())) return;
        ServerPlayer attacker = level.getServer().getPlayerList().getPlayer(rec.attackerUuid());
        if (attacker != null && !attacker.isSpectator()) {
            RECENT_SHOVERS.remove(victim.getUUID());
            KarmaManager.recordDeed(attacker, DeedType.SHOVE_INTO_THIN_ICE);
            com.christmassurvival.advancement.WinterEventTrigger.award(attacker, com.christmassurvival.registry.ModCriteriaTriggers.SHOVE_INTO_THIN_ICE);
        }
    }

    public static void onFeastEaten(ServerPlayer eater, ServerLevel level, BlockPos pos) {
        if (eater == null || level == null || pos == null) return;
        long now = level.getGameTime();
        FeastRecord rec = RECENT_FEAST_EATERS.get(pos);
        if (rec == null || now > rec.expiresAtTick()) {
            Set<UUID> set = new HashSet<>();
            set.add(eater.getUUID());
            RECENT_FEAST_EATERS.put(pos.immutable(), new FeastRecord(set, now + 6000L));
            return;
        }
        if (rec.eaters().add(eater.getUUID()) && rec.eaters().size() >= 2) {
            for (UUID id : rec.eaters()) {
                ServerPlayer participant = level.getServer().getPlayerList().getPlayer(id);
                if (participant != null) {
                    KarmaManager.recordDeed(participant, DeedType.HOST_FEAST);
                    com.christmassurvival.advancement.WinterEventTrigger.award(participant, com.christmassurvival.registry.ModCriteriaTriggers.HOST_FEAST);
                }
            }
        }
    }

    private static boolean isBlizzardWeather() {
        var phase = com.christmassurvival.season.ChristmasSeason.getServerPhase();
        return phase == com.christmassurvival.season.WinterWeatherPhase.BLIZZARD
                || phase == com.christmassurvival.season.WinterWeatherPhase.BLIZZARD_EASING;
    }

    private static boolean isSevereWinterWeather() {
        var phase = com.christmassurvival.season.ChristmasSeason.getServerPhase();
        return isBlizzardWeather() || phase == com.christmassurvival.season.WinterWeatherPhase.HEAVY_SNOW;
    }

    public static void onVillagerTrade(Player player, ItemStack tradedStack) {
        if (player instanceof ServerPlayer serverPlayer && !tradedStack.isEmpty()) {
            KarmaManager.recordDeed(serverPlayer, DeedType.FAIR_TRADE);
        }
    }

    public static void onAnimalFed(Player player, Animal animal) {
        if (player instanceof ServerPlayer serverPlayer) {
            KarmaManager.recordDeed(serverPlayer, DeedType.FEED_ANIMAL);
        }
    }

    public static void onInteractEntity(ServerPlayer player, Entity target, ItemStack stack) {
        if (player.isSpectator()) return;
        if (target instanceof ZombieVillager zv
                && zv.hasEffect(MobEffects.WEAKNESS)
                && stack.is(Items.GOLDEN_APPLE)) {
            KarmaManager.recordDeed(player, DeedType.CURE_VILLAGER);
            return;
        }
        if (target instanceof Sheep sheep && sheep.readyForShearing() && stack.is(Items.SHEARS)) {
            KarmaManager.recordDeed(player, DeedType.HELP_WILDLIFE);
            return;
        }
        if (target instanceof Dolphin && stack.is(ItemTags.FISHES)) {
            KarmaManager.recordDeed(player, DeedType.HELP_WILDLIFE);
        }
    }

    public static void onFarmlandTrampled(ServerPlayer player) {
        if (player.isSpectator()) return;
        KarmaManager.recordDeed(player, DeedType.TRAMPLE_CROPS);
    }

    public static void onTurtleEggStomped(ServerPlayer player) {
        if (player.isSpectator()) return;
        KarmaManager.recordDeed(player, DeedType.ECOLOGICAL_CRIME);
    }

    public static void onVillagerEvicted(ServerPlayer player) {
        if (player.isSpectator()) return;
        KarmaManager.recordDeed(player, DeedType.EVICT_VILLAGER);
    }

    public static void onPetTamed(ServerPlayer player) {
        if (player.isSpectator()) return;
        KarmaManager.recordDeed(player, DeedType.TAME_PET);
    }

    public static void onGolemBuilt(ServerLevel level, BlockPos pos) {
        Player nearest = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8.0, false);
        if (nearest instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()) {
            KarmaManager.recordDeed(serverPlayer, DeedType.BUILD_GOLEM);
        }
    }

    /**
     * Smart Arson detector: ignores Nether portals, campfires, candles, TNT, and netherrack/soul hearths.
     * Triggers when lighting trees, wood structures, wool, hay, bookshelves, or anything inside a village.
     */
    public static void onFireIgnited(ServerPlayer player, ServerLevel level, BlockPos clickedPos, BlockPos firePos) {
        if (player.isSpectator()) return;

        BlockState clickedState = level.getBlockState(clickedPos);
        if (clickedState.is(Blocks.OBSIDIAN)
                || clickedState.is(Blocks.CAMPFIRE)
                || clickedState.is(Blocks.SOUL_CAMPFIRE)
                || clickedState.is(Blocks.TNT)
                || clickedState.is(Blocks.NETHERRACK)
                || clickedState.is(Blocks.SOUL_SAND)
                || clickedState.is(Blocks.SOUL_SOIL)
                || clickedState.is(BlockTags.CANDLES)
                || clickedState.is(BlockTags.CANDLE_CAKES)) {
            return;
        }

        boolean hazardousTarget = isArsonTarget(clickedState) || isInOrNearVillage(level, firePos);
        if (!hazardousTarget) {
            for (Direction dir : Direction.values()) {
                if (isArsonTarget(level.getBlockState(firePos.relative(dir)))) {
                    hazardousTarget = true;
                    break;
                }
            }
        }

        if (hazardousTarget) {
            KarmaManager.recordDeed(player, DeedType.ARSON);
        }
    }

    /**
     * Smart Reckless TNT detector: ignores underground mining.
     * Triggers near villages, within 14 blocks of passive animals/villagers/traders,
     * or near sky-exposed surface trees.
     */
    public static void onTntIgnited(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.isSpectator()) return;

        if (isInOrNearVillage(level, pos)) {
            KarmaManager.recordDeed(player, DeedType.RECKLESS_TNT);
            return;
        }

        AABB mobBox = new AABB(pos).inflate(14.0);
        boolean nearInnocentMobs = !level.getEntitiesOfClass(Animal.class, mobBox, Entity::isAlive).isEmpty()
                || !level.getEntitiesOfClass(Villager.class, mobBox, Entity::isAlive).isEmpty()
                || !level.getEntitiesOfClass(WanderingTrader.class, mobBox, Entity::isAlive).isEmpty();
        if (nearInnocentMobs) {
            KarmaManager.recordDeed(player, DeedType.RECKLESS_TNT);
            return;
        }

        if (level.canSeeSky(pos.above()) && hasTreeNearby(level, pos, 6)) {
            KarmaManager.recordDeed(player, DeedType.RECKLESS_TNT);
        }
    }

    private static boolean isArsonTarget(BlockState state) {
        return state.is(BlockTags.LOGS)
                || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOOL)
                || state.is(BlockTags.WOODEN_FENCES)
                || state.is(BlockTags.WOODEN_STAIRS)
                || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(Blocks.HAY_BLOCK)
                || state.is(Blocks.BOOKSHELF)
                || state.is(BlockTags.BEEHIVES);
    }

    private static boolean hasTreeNearby(ServerLevel level, BlockPos center, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = -2; dy <= 6; dy += 2) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasSilkTouch(ServerPlayer player, ServerLevel level) {
        return level.registryAccess()
                .lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(Enchantments.SILK_TOUCH))
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, player.getMainHandItem()) > 0)
                .orElse(false);
    }

    public static void onServerTick(MinecraftServer server) {
        long gameTime = server.overworld().getGameTime();

        // 1. Evaluate expired floating-tree checks
        while (!PENDING_TREES.isEmpty() && PENDING_TREES.peek().checkAtTick() <= gameTime) {
            PendingTreeCheck check = PENDING_TREES.poll();
            ServerLevel level = server.getLevel(check.dimension());
            if (level == null || !level.isLoaded(check.startPos())) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(check.playerId());
            if (player == null) continue;

            BlockPos clusterKey = findFloatingTreeClusterKey(level, check.startPos());
            if (clusterKey != null) {
                Long alreadyBilled = BILLED_FLOATING_TREES.get(clusterKey);
                if (alreadyBilled == null || gameTime >= alreadyBilled) {
                    BILLED_FLOATING_TREES.put(clusterKey, gameTime + 20L * 180L);
                    KarmaManager.recordDeed(player, DeedType.FLOATING_TREE);
                }
            }
        }

        // 2. Periodic cleanup of dedup/anti-cheese maps
        if (gameTime % 600L == 0L) {
            RECENTLY_BROKEN_SAPLINGS.entrySet().removeIf(e -> e.getValue() <= gameTime);
            BILLED_BOXED_VILLAGERS.entrySet().removeIf(e -> e.getValue() <= gameTime);
            BILLED_FLOATING_TREES.entrySet().removeIf(e -> e.getValue() <= gameTime);
        }

        // 3. Staggered per-player 1x1 villager box check (every 2 seconds) & eerie sniper paranoia
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            if (player.isSpectator()) continue;
            long offset = Math.abs(player.getUUID().hashCode());

            if ((gameTime + offset) % 40L == 0L) {
                checkBoxedVillagers(player, gameTime);
            }

            if ((gameTime + offset) % 120L == 0L) {
                PlayerKarmaRecord record = KarmaManager.getRecord(player);
                if (com.christmassurvival.karma.KarmaManager.effectiveTier(record).isNaughty() && player.getRandom().nextFloat() < 0.04f) {
                    KarmaManager.maybeSendSniperGlint(player, false);
                }
            }
        }
    }

    private static BlockPos findLogAbove(ServerLevel level, BlockPos brokenPos) {
        BlockPos directlyAbove = brokenPos.above();
        if (level.getBlockState(directlyAbove).is(BlockTags.LOGS)) {
            return directlyAbove;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos diag = brokenPos.offset(dx, 1, dz);
                if (level.getBlockState(diag).is(BlockTags.LOGS)) {
                    return diag;
                }
            }
        }
        return null;
    }

    private static void checkBoxedVillagers(ServerPlayer player, long gameTime) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(16.0);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box, Entity::isAlive);

        for (Villager villager : villagers) {
            String key = player.getUUID() + ":" + villager.getUUID();
            Long billedUntil = BILLED_BOXED_VILLAGERS.get(key);
            if (billedUntil != null && gameTime < billedUntil) continue;

            if (isVillagerBoxed(level, villager)) {
                BILLED_BOXED_VILLAGERS.put(key, gameTime + 20L * 600L); // 10 min per villager
                KarmaManager.recordDeed(player, DeedType.VILLAGER_BOXED);
            }
        }
    }

    /**
     * Checks if a villager is confined to a tiny space (<= 2 walkable tiles, accounting for 1-block step up/down).
     */
    private static boolean isVillagerBoxed(ServerLevel level, Villager villager) {
        BlockPos start = villager.blockPosition();
        if (!level.isLoaded(start)) return false;

        if (isBlocking(level, start) && !isBlocking(level, start.above())) {
            start = start.above();
        }

        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && visited.size() < 3) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = current.relative(dir);
                for (int dy : new int[]{0, 1, -1}) {
                    BlockPos next = side.offset(0, dy, 0);
                    if (visited.contains(next)) continue;
                    if (dy == 1 && isBlocking(level, current.above(2))) continue;
                    if (isWalkableCell(level, next)) {
                        visited.add(next);
                        queue.add(next);
                        break;
                    }
                }
            }
        }

        return visited.size() <= 2;
    }

    private static boolean isWalkableCell(ServerLevel level, BlockPos feet) {
        if (isBlocking(level, feet) || isBlocking(level, feet.above())) {
            return false;
        }
        BlockState below = level.getBlockState(feet.below());
        return !below.getCollisionShape(level, feet.below()).isEmpty();
    }

    private static boolean isBlocking(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        return !state.getCollisionShape(level, pos).isEmpty();
    }

    private static BlockPos findFloatingTreeClusterKey(ServerLevel level, BlockPos startPos) {
        if (!level.getBlockState(startPos).is(BlockTags.LOGS)) {
            return null;
        }

        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(startPos);
        visited.add(startPos);

        BlockPos canonicalKey = startPos;
        boolean touchesLeaves = false;
        int maxNodes = 128;

        while (!queue.isEmpty() && visited.size() < maxNodes) {
            BlockPos cur = queue.poll();
            if (cur.getY() < canonicalKey.getY()
                    || (cur.getY() == canonicalKey.getY() && cur.compareTo(canonicalKey) < 0)) {
                canonicalKey = cur;
            }

            BlockPos below = cur.below();
            BlockState belowState = level.getBlockState(below);
            if (!belowState.isAir()
                    && !belowState.is(BlockTags.LOGS)
                    && !belowState.is(BlockTags.LEAVES)
                    && belowState.isFaceSturdy(level, below, Direction.UP)) {
                return null;
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = cur.offset(dx, dy, dz);
                        BlockState nextState = level.getBlockState(next);
                        if (nextState.is(BlockTags.LEAVES)) {
                            touchesLeaves = true;
                        } else if (nextState.is(BlockTags.LOGS) && visited.add(next)) {
                            queue.add(next);
                        }
                    }
                }
            }
        }

        return touchesLeaves ? canonicalKey.immutable() : null;
    }

    public static boolean isInOrNearVillage(ServerLevel level, BlockPos pos) {
        try {
            if (level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid()) {
                return true;
            }
        } catch (Exception ignored) {
        }
        AABB search = new AABB(pos).inflate(48.0);
        if (!level.getEntitiesOfClass(Villager.class, search, Entity::isAlive).isEmpty()) {
            return true;
        }
        return !level.getEntitiesOfClass(IronGolem.class, search, g -> g.isAlive() && !g.isPlayerCreated()).isEmpty();
    }

    private record PendingTreeCheck(ResourceKey<Level> dimension, BlockPos startPos, UUID playerId, long checkAtTick) {}
}
