package com.christmassurvival.fishing;

import com.christmassurvival.entity.SeatEntity;
import com.christmassurvival.network.SyncIceFishingPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side orchestrator for active winter ice fishing sessions, jigging, bite windows,
 * Trophy Tug-of-War battles, and passive Tip-Up catches.
 */
public final class IceFishingManager {
    private static final double MAX_RANGE_SQR = 5.5 * 5.5;

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    /** Game time of each player's last rod click or session end: a held button must not open the tackle screen. */
    private static final Map<UUID, Long> LAST_ROD_ACTIVITY = new ConcurrentHashMap<>();
    private static final int TACKLE_CLICK_QUIET_TICKS = 10;

    private static final class Session {
        final UUID playerId;
        final ServerLevel level;
        final BlockPos holePos;
        byte phase; // 1 = WAITING, 2 = BITE, 3 = TUG
        int timer;
        long lastJigTick;
        FishingBait bait;
        FishingLure lure = FishingLure.NONE;
        int waterDepth;
        /** Level of the Lure enchantment (speeds bites); not the lure item fitted to the rod. */
        int lureLevel;
        int luckLevel;
        boolean fromTipUp;
        @Nullable WinterFishSpecies hookedSpecies;
        float hookedWeightKg;
        IceFishingRules.CatchCategory hookedCategory;
        @Nullable IceFishingRules.TugState tug;
        boolean reeling;
        int syncTick;

        Session(UUID playerId, ServerLevel level, BlockPos holePos) {
            this.playerId = playerId;
            this.level = level;
            this.holePos = holePos;
        }
    }

    private IceFishingManager() {}

    /** Called when a player Right-Clicks an IceHoleBlock with an IceFishingRodItem. */
    public static void handleHoleClick(ServerPlayer player, BlockPos holePos, ItemStack rod, BlockState holeState) {
        touch(player);
        Session existing = SESSIONS.get(player.getUUID());
        if (existing != null) {
            if (existing.holePos.equals(holePos)) {
                interactExisting(player, existing, rod);
                return;
            }
            cancel(player);
        }

        int slush = holeState.getValue(IceHoleBlock.SLUSH);
        if (slush >= 3) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.hole_frozen").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        int depth = IceHoleBlock.measureWaterDepth(player.serverLevel(), holePos);
        if (depth <= 0) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.auger_no_water").withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        ServerLevel level = player.serverLevel();
        FishingBait bait = RodTackle.bait(rod);
        FishingLure lureItem = RodTackle.lure(rod);
        int lure = getEnchantLevel(level, rod, Enchantments.LURE);
        int luck = getEnchantLevel(level, rod, Enchantments.LUCK_OF_THE_SEA);
        boolean seated = isSeatedOnIceStool(player);

        Session s = new Session(player.getUUID(), level, holePos.immutable());
        s.phase = SyncIceFishingPayload.PHASE_WAITING;
        s.bait = bait;
        s.lure = lureItem;
        s.waterDepth = depth;
        s.lureLevel = lure;
        s.luckLevel = luck;
        s.timer = IceFishingRules.computeBiteTicks(lure, bait, slush, seated, level.random.nextDouble());
        s.lastJigTick = level.getGameTime() - IceFishingRules.JIG_COOLDOWN_TICKS;
        SESSIONS.put(player.getUUID(), s);

        swingRodHand(player);
        updateHoleBobber(level, holePos, true, false, 0L, player.getUUID());
        level.playSound(null, holePos, SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.7f, 1.15f);
        level.sendParticles(ParticleTypes.SPLASH, holePos.getX() + 0.5, holePos.getY() + 0.94, holePos.getZ() + 0.5,
                5, 0.12, 0.04, 0.12, 0.02);
        syncClient(player, s);
    }

    /** Called when a player Right-Clicks in air with an IceFishingRodItem while a session is active. */
    public static boolean handleRodAirClick(ServerPlayer player, ItemStack rod) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) return false;
        touch(player);
        interactExisting(player, s, rod);
        return true;
    }

    private static void touch(ServerPlayer player) {
        LAST_ROD_ACTIVITY.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    /**
     * Whether a rod click away from a hole may open the tackle screen: only a fresh press, not the repeats of a
     * button still held from setting the hook or reeling in. Every call counts as rod activity.
     */
    public static boolean mayOpenTackle(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long last = LAST_ROD_ACTIVITY.put(player.getUUID(), now);
        return last == null || now - last >= TACKLE_CLICK_QUIET_TICKS || now < last;
    }

    private static void interactExisting(ServerPlayer player, Session s, ItemStack rod) {
        if (s.phase == SyncIceFishingPayload.PHASE_TUG) {
            // Reeling is continuously driven by IceFishingReelPayload while keyUse is held
            return;
        }
        if (s.phase == SyncIceFishingPayload.PHASE_BITE) {
            swingRodHand(player);
            hookBite(player, s, rod);
            return;
        }
        // Waiting phase: Shift+Click reels up & cancels; normal click jigs the lure!
        if (player.isShiftKeyDown()) {
            swingRodHand(player);
            cancel(player);
            player.serverLevel().playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.7f, 1.1f);
            return;
        }
        long now = s.level.getGameTime();
        if (now - s.lastJigTick >= IceFishingRules.JIG_COOLDOWN_TICKS) {
            s.lastJigTick = now;
            s.timer = Math.max(12, s.timer - IceFishingRules.JIG_SPEEDUP_TICKS);
            swingRodHand(player);
            updateHoleBobber(s.level, s.holePos, true, false, now, player.getUUID());
            s.level.playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.35f, 1.45f);
            s.level.sendParticles(ParticleTypes.SPLASH, s.holePos.getX() + 0.5, s.holePos.getY() + 0.94, s.holePos.getZ() + 0.5,
                    4, 0.14, 0.03, 0.14, 0.01);
        }
    }

    /** Called when a player pulls up a triggered passive Tip-Up (Zherlitsa). */
    public static void resolveTipUpPull(ServerPlayer player, BlockPos holePos, FishingBait bait) {
        cancel(player);
        ServerLevel level = player.serverLevel();
        int depth = Math.max(1, IceHoleBlock.measureWaterDepth(level, holePos));
        boolean isNight = level.isNight();
        WinterWeatherPhase weather = ChristmasSeason.getServerPhase();
        if (weather == null) weather = WinterWeatherPhase.CLEAR;

        IceFishingRules.CatchCategory cat = IceFishingRules.rollCategory(0, depth, bait, true, level.random.nextDouble());
        if (cat != IceFishingRules.CatchCategory.FISH) {
            ItemStack reward = rollNonFish(cat, level.random);
            launchCatch(player, level, holePos, reward, false, 3);
            return;
        }

        WinterFishSpecies sp = IceFishingRules.rollSpecies(depth, isNight, weather, bait, true, 0, level.random.nextDouble());
        float weight = IceFishingRules.rollWeightKgScaled(sp, 0,
                com.christmassurvival.config.ModConfig.get().trophyFishChanceMultiplier, level.random::nextDouble);
        if (IceFishingRules.shouldStartTug(sp, weight)) {
            Session s = new Session(player.getUUID(), level, holePos.immutable());
            s.phase = SyncIceFishingPayload.PHASE_TUG;
            s.bait = bait;
            s.waterDepth = depth;
            s.fromTipUp = true;
            s.hookedCategory = IceFishingRules.CatchCategory.FISH;
            s.hookedSpecies = sp;
            s.hookedWeightKg = weight;
            s.tug = new IceFishingRules.TugState();
            s.reeling = false;
            SESSIONS.put(player.getUUID(), s);
            updateHoleBobber(level, holePos, true, true, level.getGameTime(), player.getUUID());
            level.playSound(null, holePos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.9f, 0.85f);
            syncClient(player, s);
            return;
        }

        ItemStack fish = createFishStack(sp, weight, player.getName().getString());
        launchCatch(player, level, holePos, fish, IceFishingRules.isTrophy(sp, weight), 4);
    }

    public static void setReeling(ServerPlayer player, boolean reeling) {
        Session s = SESSIONS.get(player.getUUID());
        if (s != null && s.phase == SyncIceFishingPayload.PHASE_TUG) {
            s.reeling = reeling;
            touch(player);
        }
    }

    public static void onServerTick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        Iterator<Map.Entry<UUID, Session>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> entry = it.next();
            Session s = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(s.playerId);
            if (player == null || !player.isAlive() || player.level() != s.level
                    || player.distanceToSqr(Vec3.atCenterOf(s.holePos)) > MAX_RANGE_SQR
                    || !(s.level.getBlockState(s.holePos).getBlock() instanceof IceHoleBlock)
                    || (!s.fromTipUp && !isHoldingIceRod(player))) {
                updateHoleBobber(s.level, s.holePos, false, false, 0L, null);
                if (player != null) {
                    Services.PLATFORM.sendToPlayer(player, SyncIceFishingPayload.NONE);
                    touch(player);
                }
                it.remove();
                continue;
            }

            if (s.phase == SyncIceFishingPayload.PHASE_WAITING) {
                s.timer--;
                if (s.timer > 0 && s.timer <= 34) {
                    if (s.timer % 4 == 0) {
                        double frac = s.timer / 34.0;
                        double r = 0.28 * frac;
                        double ang = s.timer * 0.48;
                        double px = s.holePos.getX() + 0.5 + Math.cos(ang) * r;
                        double pz = s.holePos.getZ() + 0.5 + Math.sin(ang) * r;
                        s.level.sendParticles(ParticleTypes.BUBBLE, px, s.holePos.getY() + 0.90, pz, 2, 0.0, 0.0, 0.0, 0.0);
                        s.level.sendParticles(ParticleTypes.SPLASH, px, s.holePos.getY() + 0.94, pz, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                    if (s.timer == 24) {
                        s.level.playSound(null, s.holePos, SoundEvents.FISH_SWIM, SoundSource.PLAYERS, 0.45f, 1.15f);
                    }
                }
                if (s.timer <= 0) {
                    triggerBite(player, s);
                }
            } else if (s.phase == SyncIceFishingPayload.PHASE_BITE) {
                s.timer--;
                if (s.timer % 6 == 0) {
                    s.level.sendParticles(ParticleTypes.SPLASH, s.holePos.getX() + 0.5, s.holePos.getY() + 0.94, s.holePos.getZ() + 0.5,
                            5, 0.16, 0.05, 0.16, 0.04);
                }
                if (s.timer <= 0) {
                    // Missed bite window: reset to waiting
                    s.phase = SyncIceFishingPayload.PHASE_WAITING;
                    ItemStack rodNow = heldRod(player);
                    s.bait = RodTackle.bait(rodNow);
                    s.lure = RodTackle.lure(rodNow);
                    int slush = s.level.getBlockState(s.holePos).getValue(IceHoleBlock.SLUSH);
                    s.timer = IceFishingRules.computeBiteTicks(s.lureLevel, s.bait, slush, isSeatedOnIceStool(player), s.level.random.nextDouble());
                    updateHoleBobber(s.level, s.holePos, true, false, 0L, player.getUUID());
                    syncClient(player, s);
                }
            } else if (s.phase == SyncIceFishingPayload.PHASE_TUG && s.tug != null && s.hookedSpecies != null) {
                boolean wasSurging = s.tug.surging;
                IceFishingRules.TugOutcome outcome = IceFishingRules.stepTug(
                        s.tug, s.reeling, isSeatedOnIceStool(player),
                        s.hookedSpecies.tugDifficulty() * com.christmassurvival.config.ModConfig.get().fishingTugDifficultyMultiplier,
                        s.level.random.nextDouble());
                if (!wasSurging && s.tug.surging) {
                    s.level.playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.7f, 0.78f);
                    s.level.sendParticles(ParticleTypes.SPLASH, s.holePos.getX() + 0.5, s.holePos.getY() + 0.96, s.holePos.getZ() + 0.5,
                            6, 0.18, 0.06, 0.18, 0.05);
                }
                if (s.tug.tension >= 0.82f && s.syncTick % 4 == 0) {
                    s.level.playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS,
                            0.42f, 1.45f + s.tug.tension * 0.45f);
                }
                if (s.syncTick++ % 2 == 0 || outcome != IceFishingRules.TugOutcome.ONGOING) {
                    syncClient(player, s);
                }
                if (s.tug.surging && s.syncTick % 6 == 0) {
                    s.level.sendParticles(ParticleTypes.SPLASH, s.holePos.getX() + 0.5, s.holePos.getY() + 0.96, s.holePos.getZ() + 0.5,
                            6, 0.18, 0.06, 0.18, 0.05);
                }
                if (outcome == IceFishingRules.TugOutcome.CAUGHT) {
                    ItemStack fish = createFishStack(s.hookedSpecies, s.hookedWeightKg, player.getName().getString());
                    boolean trophy = IceFishingRules.isTrophy(s.hookedSpecies, s.hookedWeightKg);
                    int xp = trophy ? (s.fromTipUp ? 12 : 16) : (s.fromTipUp ? 6 : 8);
                    launchCatch(player, s.level, s.holePos, fish, trophy, xp);
                    damageHeldRod(player, s);
                    updateHoleBobber(s.level, s.holePos, false, false, 0L, null);
                    Services.PLATFORM.sendToPlayer(player, SyncIceFishingPayload.NONE);
                    touch(player);
                    it.remove();
                } else if (outcome == IceFishingRules.TugOutcome.SNAPPED || outcome == IceFishingRules.TugOutcome.ESCAPED) {
                    String key = outcome == IceFishingRules.TugOutcome.SNAPPED
                            ? "message.christmassurvival.line_snapped"
                            : "message.christmassurvival.fish_escaped";
                    player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
                    s.level.playSound(null, s.holePos, SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6f, 1.3f);
                    damageHeldRod(player, s);
                    updateHoleBobber(s.level, s.holePos, false, false, 0L, null);
                    Services.PLATFORM.sendToPlayer(player, SyncIceFishingPayload.NONE);
                    touch(player);
                    it.remove();
                }
            }
        }
    }

    private static void triggerBite(ServerPlayer player, Session s) {
        s.phase = SyncIceFishingPayload.PHASE_BITE;
        s.timer = IceFishingRules.BITE_WINDOW_TICKS;
        int depth = Math.max(1, IceHoleBlock.measureWaterDepth(s.level, s.holePos));
        s.waterDepth = depth;
        WinterWeatherPhase weather = ChristmasSeason.getServerPhase();
        if (weather == null) weather = WinterWeatherPhase.CLEAR;

        s.hookedCategory = IceFishingRules.rollRodCategory(s.luckLevel, depth, s.lure != FishingLure.NONE, s.level.random.nextDouble());
        if (s.hookedCategory == IceFishingRules.CatchCategory.FISH) {
            s.hookedSpecies = IceFishingRules.rollRodSpecies(depth, s.level.isNight(), weather, s.lure, s.luckLevel, s.level.random.nextDouble());
            s.hookedWeightKg = IceFishingRules.rollWeightKgScaled(s.hookedSpecies, s.luckLevel,
                    com.christmassurvival.config.ModConfig.get().trophyFishChanceMultiplier, s.level.random::nextDouble);
        } else {
            s.hookedSpecies = null;
            s.hookedWeightKg = 0f;
        }

        updateHoleBobber(s.level, s.holePos, true, true, s.level.getGameTime(), player.getUUID());
        s.level.playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.85f, 1.05f);
        s.level.playSound(null, s.holePos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.55f, 1.4f);
        s.level.sendParticles(ParticleTypes.SPLASH, s.holePos.getX() + 0.5, s.holePos.getY() + 0.96, s.holePos.getZ() + 0.5,
                12, 0.18, 0.06, 0.18, 0.05);
        syncClient(player, s);
    }

    private static void hookBite(ServerPlayer player, Session s, ItemStack rod) {
        if (s.bait != null && s.bait != FishingBait.NONE && !player.getAbilities().instabuild) {
            ItemStack held = heldRod(player);
            if (RodTackle.bait(held) == s.bait) RodTackle.consumeBait(held);
        }
        if (s.hookedCategory == IceFishingRules.CatchCategory.FISH && s.hookedSpecies != null
                && IceFishingRules.shouldStartTug(s.hookedSpecies, s.hookedWeightKg)) {
            s.phase = SyncIceFishingPayload.PHASE_TUG;
            s.tug = new IceFishingRules.TugState();
            s.reeling = false;
            updateHoleBobber(s.level, s.holePos, true, true, s.level.getGameTime(), player.getUUID());
            s.level.playSound(null, s.holePos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.95f, 0.8f);
            syncClient(player, s);
            return;
        }

        ItemStack reward;
        boolean trophy = false;
        int xp;
        if (s.hookedCategory == IceFishingRules.CatchCategory.FISH && s.hookedSpecies != null) {
            reward = createFishStack(s.hookedSpecies, s.hookedWeightKg, player.getName().getString());
            trophy = IceFishingRules.isTrophy(s.hookedSpecies, s.hookedWeightKg);
            xp = trophy ? 12 : 5;
        } else {
            reward = rollNonFish(s.hookedCategory, s.level.random);
            xp = s.hookedCategory == IceFishingRules.CatchCategory.TREASURE ? 10 : 2;
        }

        launchCatch(player, s.level, s.holePos, reward, trophy, xp);
        damageHeldRod(player, s);
        updateHoleBobber(s.level, s.holePos, false, false, 0L, null);
        SESSIONS.remove(player.getUUID());
        touch(player);
        Services.PLATFORM.sendToPlayer(player, SyncIceFishingPayload.NONE);
    }

    private static ItemStack createFishStack(WinterFishSpecies species, float weightKg, String anglerName) {
        ItemStack stack = new ItemStack(species.toItem());
        if (ModDataComponents.FISH_CATCH != null) {
            stack.set(ModDataComponents.FISH_CATCH.get(),
                    new FishCatchData(weightKg, IceFishingRules.isTrophy(species, weightKg), anglerName));
        }
        return stack;
    }

    private static ItemStack rollNonFish(IceFishingRules.CatchCategory cat, RandomSource rand) {
        if (cat == IceFishingRules.CatchCategory.TREASURE) {
            return switch (rand.nextInt(7)) {
                case 0 -> new ItemStack(ModItems.SOVIET_GLASS_ORNAMENTS.get());
                case 1 -> new ItemStack(ModItems.FESTIVE_ORNAMENTS.get());
                case 2 -> new ItemStack(ModItems.FROSTBLOOM_FERTILIZER.get());
                case 3 -> new ItemStack(Items.GOLD_NUGGET, 3 + rand.nextInt(5));
                case 4 -> new ItemStack(Items.EMERALD, 1 + rand.nextInt(2));
                case 5 -> new ItemStack(ModItems.CANDY_CANE.get(), 2);
                default -> {
                    var patterns = com.christmassurvival.wearable.StencilPattern.values();
                    yield new ItemStack(ModWearables.stencilFor(patterns[rand.nextInt(patterns.length)]));
                }
            };
        }
        // Quirky winter junk
        return switch (rand.nextInt(5)) {
            case 0 -> new ItemStack(Items.LEATHER_BOOTS);
            case 1 -> new ItemStack(ModItems.CURSED_COAL.get());
            case 2 -> new ItemStack(ModItems.ICICLE.get());
            case 3 -> new ItemStack(Items.KELP);
            default -> new ItemStack(Items.STICK);
        };
    }

    private static void launchCatch(ServerPlayer player, ServerLevel level, BlockPos holePos,
                                    ItemStack reward, boolean trophy, int xp) {
        double sx = holePos.getX() + 0.5;
        double sy = holePos.getY() + 1.05;
        double sz = holePos.getZ() + 0.5;
        ItemEntity item = new ItemEntity(level, sx, sy, sz, reward);
        double dx = player.getX() - sx;
        double dy = player.getY() - sy;
        double dz = player.getZ() - sz;
        item.setDeltaMovement(dx * 0.10, dy * 0.10 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08, dz * 0.10);
        level.addFreshEntity(item);
        level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ(), xp));

        level.playSound(null, holePos, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.9f, 1.05f);
        level.sendParticles(ParticleTypes.SPLASH, sx, sy, sz, 14, 0.2, 0.1, 0.2, 0.06);

        FishCatchData data = ModDataComponents.FISH_CATCH != null ? reward.get(ModDataComponents.FISH_CATCH.get()) : null;
        if (trophy && data != null) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85f, 1.35f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, sx, sy + 0.2, sz, 14, 0.3, 0.25, 0.3, 0.04);
            player.displayClientMessage(Component.translatable("message.christmassurvival.caught_trophy",
                    reward.getHoverName(), data.formattedWeight()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        } else if (data != null) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.caught_fish",
                    reward.getHoverName(), data.formattedWeight()).withStyle(ChatFormatting.AQUA), true);
        }
    }

    private static void damageHeldRod(ServerPlayer player, Session s) {
        if (s.fromTipUp || player.getAbilities().instabuild) return;
        EquipmentSlot slot = player.getMainHandItem().getItem() instanceof IceFishingRodItem ? EquipmentSlot.MAINHAND
                : player.getOffhandItem().getItem() instanceof IceFishingRodItem ? EquipmentSlot.OFFHAND : null;
        if (slot == null) return;
        ItemStack rod = player.getItemBySlot(slot);
        java.util.List<ItemStack> tackle = RodTackle.read(rod);
        rod.hurtAndBreak(1, player, slot);
        // A rod that snapped hands its lure and bait back instead of taking them with it.
        if (rod.isEmpty() || player.getItemBySlot(slot).isEmpty()) RodTackle.giveAll(player, tackle);
    }

    /** The ice fishing rod in hand (main hand first), or an empty stack. */
    private static ItemStack heldRod(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof IceFishingRodItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof IceFishingRodItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static void swingRodHand(ServerPlayer player) {
        net.minecraft.world.InteractionHand hand = player.getMainHandItem().getItem() instanceof IceFishingRodItem
                ? net.minecraft.world.InteractionHand.MAIN_HAND
                : net.minecraft.world.InteractionHand.OFF_HAND;
        player.swing(hand, true);
    }

    private static int getEnchantLevel(ServerLevel level, ItemStack stack,
                                       net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        return level.registryAccess().lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
                .orElse(0);
    }

    private static boolean isHoldingIceRod(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof IceFishingRodItem
                || player.getOffhandItem().getItem() instanceof IceFishingRodItem;
    }

    private static boolean isSeatedOnIceStool(ServerPlayer player) {
        if (player.getVehicle() instanceof SeatEntity seat) {
            return player.level().getBlockState(seat.benchPos()).getBlock() instanceof IceStoolBlock;
        }
        return false;
    }

    private static void updateHoleBobber(ServerLevel level, BlockPos pos, boolean active, boolean biting,
                                         long jigTick, @Nullable UUID anglerUuid) {
        if (level.getBlockEntity(pos) instanceof IceHoleBlockEntity be) {
            be.setBobberState(active, biting, jigTick, active ? anglerUuid : null);
        }
    }

    private static void syncClient(ServerPlayer player, Session s) {
        float prog = s.tug != null ? s.tug.progress : 0f;
        float tens = s.tug != null ? s.tug.tension : 0f;
        boolean surg = s.tug != null && s.tug.surging;
        String spId = s.hookedSpecies != null ? s.hookedSpecies.id() : "";
        String baitId = s.bait != null ? s.bait.id() : FishingBait.NONE.id();
        String lureId = s.lure != null ? s.lure.id() : FishingLure.NONE.id();
        Services.PLATFORM.sendToPlayer(player, new SyncIceFishingPayload(
                true, s.phase, prog, tens, surg, spId, s.holePos, s.waterDepth, baitId, lureId));
    }

    public static void cancel(ServerPlayer player) {
        if (player == null) return;
        Session s = SESSIONS.remove(player.getUUID());
        if (s != null) {
            touch(player);
            updateHoleBobber(s.level, s.holePos, false, false, 0L, null);
            Services.PLATFORM.sendToPlayer(player, SyncIceFishingPayload.NONE);
        }
    }

    public static void clear() {
        SESSIONS.clear();
        LAST_ROD_ACTIVITY.clear();
    }
}
