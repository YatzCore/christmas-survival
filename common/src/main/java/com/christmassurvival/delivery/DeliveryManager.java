package com.christmassurvival.delivery;

import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.GiftBoxBlock;
import com.christmassurvival.block.GiftBoxBlockEntity;
import com.christmassurvival.block.MilkAndCookiesPlateBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class DeliveryManager {
    private DeliveryManager() {}

    /**
     * Returns 2 if a Christmas Tree is within its effective anchor radius, 1 if a Stocking is nearby, 0 otherwise.
     */
    public static int findAnchorTypeNear(ServerLevel level, BlockPos center) {
        AnchorResult anchor = findBestAnchor(level, center);
        if (anchor == null) return 0;
        return anchor.isTree() ? 2 : 1;
    }

    public static boolean hasTinseledTreeNear(ServerLevel level, BlockPos center, int radius) {
        int yRange = Math.min(radius, 10);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -yRange; dy <= yRange; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.CHRISTMAS_TREE.get())) {
                        BlockEntity be = level.getBlockEntity(cursor);
                        if (be instanceof ChristmasTreeBlockEntity treeBe && treeBe.hasDecoration(TreeDecorationSlot.TINSEL)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static void onPlayerTick(ServerPlayer player) {
        if (!player.isSleeping() || player.getSleepTimer() != 45) return;

        ServerLevel level = player.serverLevel();
        if (level.isDay() && !level.isThundering()) return;

        PlayerKarmaRecord record = KarmaManager.getRecord(player);
        long currentDay = level.getDayTime() / 24000L;
        int interval = ModConfig.get().deliveryIntervalDays;
        if (record.getLastDeliveryDay() >= 0 && (currentDay - record.getLastDeliveryDay()) < interval) {
            return;
        }

        AnchorResult anchor = findBestAnchor(level, player.blockPosition());
        if (anchor == null) return;

        KarmaTier tier = KarmaManager.effectiveTier(record);
        if (tier == KarmaTier.WAR_CRIMINAL && ModConfig.get().enableKrampusRaid) {
            record.setLastDeliveryDay(currentDay);
            record.setPendingMorningDelivery(false);
            KarmaManager.markDirty(player);
            player.stopSleeping();
            launchRaid(player, true);
        } else if (tier == KarmaTier.NAUGHTY && ModConfig.get().enableEvilSnowmanRaids
                && (record.getScore() <= -90 || player.getRandom().nextFloat() < 0.55f)) {
            record.setLastDeliveryDay(currentDay);
            record.setPendingMorningDelivery(false);
            KarmaManager.markDirty(player);
            player.stopSleeping();
            launchRaid(player, false);
        } else {
            record.setPendingMorningDelivery(true);
            KarmaManager.markDirty(player);
        }
    }

    public static void onPlayerWakeUp(ServerPlayer player) {
        com.christmassurvival.wearable.WearableEffects.onWakeUp(player);
        if (com.christmassurvival.block.PechSleepTracker.consumeLitPechWake(player)) {
            com.christmassurvival.thermal.ThermalManager.applyWarmth(player, 100f, 100f, 100f);
            player.setTicksFrozen(0);
            player.displayClientMessage(
                    Component.translatable("message.christmassurvival.pech_warm_wake").withStyle(ChatFormatting.GOLD),
                    true);
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.PECH_SLEEP);
        }
        PlayerKarmaRecord record = KarmaManager.getRecord(player);
        if (!record.isPendingMorningDelivery()) return;
        record.setPendingMorningDelivery(false);

        ServerLevel level = player.serverLevel();
        long timeOfDay = level.getDayTime() % 24000L;
        if (timeOfDay > 6000L && timeOfDay < 23000L) {
            KarmaManager.markDirty(player);
            return;
        }

        long currentDay = level.getDayTime() / 24000L;
        record.setLastDeliveryDay(currentDay);
        KarmaManager.markDirty(player);

        AnchorResult anchor = findBestAnchor(level, player.blockPosition());
        KarmaTier tier = KarmaManager.effectiveTier(record);
        if (tier.isNaughty()) {
            deliverCursedCoal(player, anchor);
        } else {
            deliverGift(player, tier, anchor);
        }
    }

    public static void triggerManual(ServerPlayer player, String mode) {
        ServerLevel level = player.serverLevel();
        AnchorResult anchor = findBestAnchor(level, player.blockPosition());
        PlayerKarmaRecord record = KarmaManager.getRecord(player);
        KarmaTier tier = KarmaManager.effectiveTier(record);

        switch (mode.toLowerCase()) {
            case "gift" -> deliverGift(player, tier.isNice() ? tier : KarmaTier.SAINT, anchor);
            case "coal" -> deliverCursedCoal(player, anchor);
            case "snowmen" -> launchRaid(player, false);
            case "krampus" -> launchRaid(player, true);
            default -> {
                if (tier == KarmaTier.WAR_CRIMINAL && ModConfig.get().enableKrampusRaid) {
                    launchRaid(player, true);
                } else if (tier == KarmaTier.NAUGHTY) {
                    if (ModConfig.get().enableEvilSnowmanRaids && player.getRandom().nextBoolean()) {
                        launchRaid(player, false);
                    } else {
                        deliverCursedCoal(player, anchor);
                    }
                } else {
                    deliverGift(player, tier, anchor);
                }
            }
        }
    }

    private static void deliverGift(ServerPlayer player, KarmaTier tier, @Nullable AnchorResult anchor) {
        ServerLevel level = player.serverLevel();
        RandomSource rand = level.random;
        boolean placedAny = false;
        int bonusRolls = com.christmassurvival.wearable.WearableLoot.giftBonusRolls(player, tier.isNaughty());
        WishlistTheme wishedTheme = consumeNearbyWishlist(level, player, anchor);

        BlockPos plateCenter = anchor != null ? anchor.pos() : player.blockPosition();
        if (consumeMilkAndCookiesPlateNear(level, plateCenter, ModConfig.get().treeSearchRadius)) {
            bonusRolls += 1;
            KarmaManager.recordDeed(player, DeedType.LEAVE_TREATS, com.christmassurvival.food.SantaTreatRules.PLATE_TREAT_POINTS);
            player.sendSystemMessage(Component.translatable("message.christmassurvival.plate_enjoyed").withStyle(ChatFormatting.GOLD));
        }

        if (com.christmassurvival.wearable.WearableQuery.wears(player, com.christmassurvival.wearable.ModWearables.SANTAS_SACK)
                && deliverIntoSack(player, tier, anchor, bonusRolls, rand)) {
            return;
        }

        if (anchor != null && anchor.isTree()) {
            BlockEntity rawBe = level.getBlockEntity(anchor.pos());
            ChristmasTreeBlockEntity treeBe = rawBe instanceof ChristmasTreeBlockEntity tbe ? tbe : null;

            int giftCount = 1;
            TreeStage treeStage = TreeStage.SMALL;
            boolean baubles = false;
            boolean ornaments = false;
            boolean garland = false;
            boolean grandStar = false;

            if (treeBe != null) {
                TreeStage stage = treeBe.getStage();
                treeStage = stage;
                baubles = treeBe.hasDecoration(TreeDecorationSlot.BAUBLES);
                ornaments = treeBe.hasDecoration(TreeDecorationSlot.ORNAMENTS);
                garland = treeBe.hasDecoration(TreeDecorationSlot.GARLAND);
                boolean bows = treeBe.hasDecoration(TreeDecorationSlot.BOWS);
                StarTier mountedStar = treeBe.getMountedStarTier();
                grandStar = (mountedStar != null && mountedStar.countsAsGrandFor(stage)) || stage == TreeStage.HUGE;

                giftCount = GiftPlacement.giftCount(tier.isNice(), bows);
            }

            for (BlockPos giftPos : findGiftSpotsAroundTree(level, anchor.pos(), treeStage, giftCount, rand)) {
                BlockState giftState = ModBlocks.GIFT_BOX.get().defaultBlockState()
                        .setValue(GiftBoxBlock.VARIANT, rand.nextInt(3));
                level.setBlock(giftPos, giftState, Block.UPDATE_ALL);
                BlockEntity be = level.getBlockEntity(giftPos);
                if (be instanceof GiftBoxBlockEntity giftBe) {
                    giftBe.setTier(tier);
                    giftBe.setTreeBonus(true);
                    giftBe.setDecorationBonuses(baubles, ornaments, garland, grandStar);
                    giftBe.setBonusRolls(bonusRolls);
                    if (wishedTheme != null) giftBe.setWishlistTheme(wishedTheme);
                }
                level.sendParticles(ParticleTypes.END_ROD, giftPos.getX() + 0.5, giftPos.getY() + 0.6, giftPos.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.04);
                placedAny = true;
            }
        } else if (anchor != null && !anchor.isTree()) {
            BlockState state = level.getBlockState(anchor.pos());
            if (state.is(ModBlocks.CHRISTMAS_STOCKING.get())) {
                level.setBlock(anchor.pos(), state.setValue(ChristmasStockingBlock.FILLED, true).setValue(ChristmasStockingBlock.NAUGHTY, false), Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, anchor.pos().getX() + 0.5, anchor.pos().getY() + 0.5, anchor.pos().getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.04);
                placedAny = true;
            }
        } else if (com.christmassurvival.garland.GarlandManager.tryFillNearestClippedStocking(
                level, player.blockPosition(), ModConfig.get().stockingSearchRadius, false)) {
            placedAny = true;
        }

        if (!placedAny) {
            BlockPos giftPos = findFreeSpotAround(level, player.blockPosition(), 2);
            if (giftPos != null) {
                BlockState giftState = ModBlocks.GIFT_BOX.get().defaultBlockState()
                        .setValue(GiftBoxBlock.VARIANT, rand.nextInt(3));
                level.setBlock(giftPos, giftState, Block.UPDATE_ALL);
                BlockEntity be = level.getBlockEntity(giftPos);
                if (be instanceof GiftBoxBlockEntity giftBe) {
                    giftBe.setTier(tier);
                    giftBe.setTreeBonus(false);
                    giftBe.setBonusRolls(bonusRolls);
                    if (wishedTheme != null) giftBe.setWishlistTheme(wishedTheme);
                }
            } else {
                for (ItemStack item : GiftLootTable.rollLoot(tier, false, false, false, false, false, bonusRolls, rand)) {
                    Block.popResource(level, player.blockPosition(), item);
                }
            }
        }

        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 1.0f, 1.4f);
        String msgKey = tier == KarmaTier.SAINT
                ? "message.christmassurvival.delivery_saint"
                : (tier == KarmaTier.NICE ? "message.christmassurvival.delivery_nice" : "message.christmassurvival.delivery_neutral");
        player.sendSystemMessage(Component.translatable(msgKey).withStyle(tier.getChatColor()));
        if (wishedTheme != null && !tier.isNaughty()) {
            player.sendSystemMessage(Component.translatable("message.christmassurvival.wishlist_fulfilled",
                    Component.translatable(wishedTheme.translationKey())).withStyle(ChatFormatting.GOLD));
        }
    }

    /**
     * Santa's Sack worn at dawn: the gifts (with the same tree and decoration bonuses the boxes would carry) go
     * straight into it; whatever does not fit pops out at the player's feet. Returns false if nothing was rolled.
     */
    private static boolean deliverIntoSack(ServerPlayer player, KarmaTier tier, @Nullable AnchorResult anchor, int bonusRolls, RandomSource rand) {
        ServerLevel level = player.serverLevel();
        int giftCount = 1;
        boolean tree = false, baubles = false, ornaments = false, garland = false, grandStar = false;
        if (anchor != null && anchor.isTree() && level.getBlockEntity(anchor.pos()) instanceof ChristmasTreeBlockEntity treeBe) {
            tree = true;
            baubles = treeBe.hasDecoration(TreeDecorationSlot.BAUBLES);
            ornaments = treeBe.hasDecoration(TreeDecorationSlot.ORNAMENTS);
            garland = treeBe.hasDecoration(TreeDecorationSlot.GARLAND);
            StarTier mountedStar = treeBe.getMountedStarTier();
            grandStar = (mountedStar != null && mountedStar.countsAsGrandFor(treeBe.getStage())) || treeBe.getStage() == TreeStage.HUGE;
            giftCount = GiftPlacement.giftCount(tier.isNice(), treeBe.hasDecoration(TreeDecorationSlot.BOWS));
        }
        boolean rolledAny = false;
        for (int i = 0; i < giftCount; i++) {
            for (ItemStack item : GiftLootTable.rollLoot(tier, tree, baubles, ornaments, garland, grandStar, bonusRolls, rand)) {
                rolledAny = true;
                ItemStack left = com.christmassurvival.wearable.SantasSack.giftToWornSack(player, item);
                if (!left.isEmpty()) Block.popResource(level, player.blockPosition(), left);
            }
        }
        if (!rolledAny) return false;
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 1.0f, 1.4f);
        String msgKey = tier == KarmaTier.SAINT
                ? "message.christmassurvival.delivery_saint"
                : (tier == KarmaTier.NICE ? "message.christmassurvival.delivery_nice" : "message.christmassurvival.delivery_neutral");
        player.sendSystemMessage(Component.translatable(msgKey).withStyle(tier.getChatColor()));
        return true;
    }

    private static boolean consumeMilkAndCookiesPlateNear(ServerLevel level, BlockPos center, int radius) {
        if (ModBlocks.MILK_AND_COOKIES_PLATE == null) return false;
        int yRange = Math.min(radius, 8);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -yRange; dy <= yRange; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(cursor);
                    if (st.is(ModBlocks.MILK_AND_COOKIES_PLATE.get()) && !st.getValue(MilkAndCookiesPlateBlock.EATEN)) {
                        level.setBlock(cursor, st.setValue(MilkAndCookiesPlateBlock.EATEN, true), Block.UPDATE_ALL);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void deliverCursedCoal(ServerPlayer player, @Nullable AnchorResult anchor) {
        ServerLevel level = player.serverLevel();
        boolean filledStocking = false;

        if (anchor != null && !anchor.isTree()) {
            BlockState state = level.getBlockState(anchor.pos());
            if (state.is(ModBlocks.CHRISTMAS_STOCKING.get())) {
                level.setBlock(anchor.pos(), state.setValue(ChristmasStockingBlock.FILLED, true).setValue(ChristmasStockingBlock.NAUGHTY, true), Block.UPDATE_ALL);
                filledStocking = true;
            }
        } else if (com.christmassurvival.garland.GarlandManager.tryFillNearestClippedStocking(
                level, player.blockPosition(), ModConfig.get().stockingSearchRadius, true)) {
            filledStocking = true;
        }

        if (!filledStocking) {
            ItemStack coal = new ItemStack(ModItems.CURSED_COAL.get(), 3 + level.random.nextInt(4));
            Block.popResource(level, player.blockPosition(), coal);
            if (level.random.nextFloat() < 0.12f) { // Krampus leaves a pair of bound gloves in the pile
                Block.popResource(level, player.blockPosition(), com.christmassurvival.wearable.WearableLoot.cursedGloves(level.registryAccess()));
            }
        }

        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.5, 0.5, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 0.9f, 0.6f);
        player.sendSystemMessage(Component.translatable("message.christmassurvival.delivery_coal").withStyle(ChatFormatting.RED));
        KarmaManager.maybeSendSniperGlint(player, true);
        KarmaManager.recordDeed(player, DeedType.DEBT_PAID_COAL);
        deliverComplianceDenial(player);
    }

    @Nullable
    private static WishlistTheme consumeNearbyWishlist(ServerLevel level, ServerPlayer player, @Nullable AnchorResult anchor) {
        if (anchor != null && anchor.isTree()
                && level.getBlockEntity(anchor.pos()) instanceof ChristmasTreeBlockEntity treeBe) {
            WishlistTheme w = treeBe.consumeTreeWish(player.getUUID());
            if (w != null) return w;
        }
        com.christmassurvival.block.FestiveMailboxBlockEntity box = findNearestMailbox(level, player.blockPosition(), 24);
        if (box != null) {
            return box.consumeWishFor(player.getUUID());
        }
        return null;
    }

    @Nullable
    private static com.christmassurvival.block.FestiveMailboxBlockEntity findNearestMailbox(ServerLevel level, BlockPos center, int radius) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        com.christmassurvival.block.FestiveMailboxBlockEntity best = null;
        double bestSq = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -6; dy <= 6; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockEntity(cursor) instanceof com.christmassurvival.block.FestiveMailboxBlockEntity box) {
                        double dSq = cursor.distSqr(center);
                        if (dSq < bestSq) {
                            bestSq = dSq;
                            best = box;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static void deliverComplianceDenial(ServerPlayer player) {
        if (ModItems.DENIED_LETTER == null || com.christmassurvival.wearable.ModDataComponents.DENIED_DATA == null) return;
        ServerLevel level = player.serverLevel();
        com.christmassurvival.block.FestiveMailboxBlockEntity mailbox = findNearestMailbox(level, player.blockPosition(), 24);
        WishlistTheme consumed = mailbox != null ? mailbox.consumeWishFor(player.getUUID()) : null;
        if (mailbox == null && consumed == null && level.random.nextFloat() > 0.45f) return;

        PlayerKarmaRecord record = KarmaManager.getRecord(player);
        int invoice = 1000 + Math.floorMod(player.getUUID().hashCode() ^ (int) level.getGameTime(), 8999);
        DeniedData data = WishlistMailRules.buildDeniedData(record, player.getScoreboardName(), invoice);
        ItemStack letter = new ItemStack(ModItems.DENIED_LETTER.get());
        letter.set(com.christmassurvival.wearable.ModDataComponents.DENIED_DATA.get(), data);

        if (mailbox != null) {
            mailbox.addDeniedReply(letter);
            player.sendSystemMessage(Component.translatable("message.christmassurvival.denied_mailed").withStyle(ChatFormatting.RED));
        } else {
            Block.popResource(level, player.blockPosition(), letter);
        }
    }

    private static void launchRaid(ServerPlayer player, boolean includeKrampus) {
        ServerLevel level = player.serverLevel();
        RandomSource rand = level.random;

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.2f, 0.7f);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.2f, 0.55f);
        KarmaManager.maybeSendSniperGlint(player, true);
        com.christmassurvival.wearable.WearableEffects.onRaidStart(player);

        int snowmenCount = includeKrampus ? (3 + rand.nextInt(2)) : (3 + rand.nextInt(3));
        for (int i = 0; i < snowmenCount; i++) {
            BlockPos spawnPos = findRaidSpawnPos(level, player.blockPosition(), rand);
            EvilSnowmanEntity snowman = ModEntities.EVIL_SNOWMAN.get().create(level);
            if (snowman != null) {
                snowman.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, rand.nextFloat() * 360f, 0f);
                snowman.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                snowman.setTarget(player);
                level.addFreshEntity(snowman);
                level.sendParticles(ParticleTypes.SNOWFLAKE, spawnPos.getX() + 0.5, spawnPos.getY() + 1.0, spawnPos.getZ() + 0.5, 16, 0.5, 0.8, 0.5, 0.05);
            }
        }

        if (includeKrampus) {
            BlockPos krampusPos = findRaidSpawnPos(level, player.blockPosition(), rand);
            KrampusEntity krampus = ModEntities.KRAMPUS.get().create(level);
            if (krampus != null) {
                krampus.moveTo(krampusPos.getX() + 0.5, krampusPos.getY(), krampusPos.getZ() + 0.5, rand.nextFloat() * 360f, 0f);
                krampus.finalizeSpawn(level, level.getCurrentDifficultyAt(krampusPos), MobSpawnType.EVENT, null);
                krampus.setTarget(player);
                level.addFreshEntity(krampus);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, krampusPos.getX() + 0.5, krampusPos.getY() + 1.2, krampusPos.getZ() + 0.5, 30, 0.8, 1.0, 0.8, 0.06);
            }
            player.sendSystemMessage(Component.translatable("message.christmassurvival.raid_krampus").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            KarmaManager.recordDeed(player, DeedType.DEBT_PAID_KRAMPUS);
        } else {
            player.sendSystemMessage(Component.translatable("message.christmassurvival.raid_snowmen").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            KarmaManager.recordDeed(player, DeedType.DEBT_PAID_RAID);
        }
    }

    private static BlockPos findRaidSpawnPos(ServerLevel level, BlockPos center, RandomSource rand) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            double dist = 8.0 + rand.nextDouble() * 10.0;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            if (Math.abs(y - center.getY()) <= 10
                    && level.getBlockState(candidate).isAir()
                    && level.getBlockState(candidate.above()).isAir()) {
                return candidate;
            }
        }
        return center.offset(4, 0, 4);
    }

    /**
     * Ground spots for gifts around a tree: just outside the canopy (never inside the lowest boughs),
     * one gift per column, never on top of another gift, spread evenly around the trunk.
     */
    private static List<BlockPos> findGiftSpotsAroundTree(ServerLevel level, BlockPos treePos, TreeStage stage, int count, RandomSource rand) {
        List<int[]> candidates = GiftPlacement.candidateOffsets(stage);
        int reach = 1;
        for (int[] o : candidates) reach = Math.max(reach, Math.max(Math.abs(o[0]), Math.abs(o[1])));
        boolean[][] reachable = reachableFromTree(level, treePos, reach);

        List<int[]> offsets = new ArrayList<>();
        List<BlockPos> spots = new ArrayList<>();
        for (int[] o : candidates) {
            // Only spots you can walk to from the tree: never on the far side of a wall or fence
            if (!reachable[o[0] + reach][o[1] + reach]) continue;
            BlockPos ground = findGiftGround(level, treePos.offset(o[0], 0, o[1]));
            if (ground != null) {
                offsets.add(o);
                spots.add(ground);
            }
        }
        List<BlockPos> out = new ArrayList<>();
        for (int idx : GiftPlacement.pickSpread(offsets, count, rand.nextDouble() * Math.PI * 2.0)) {
            out.add(spots.get(idx));
        }
        return out;
    }

    /**
     * Flood fill outward from the tree's column through columns that are open at the tree's level (or one block up,
     * for gentle slopes). Index [dx + reach][dz + reach].
     */
    private static boolean[][] reachableFromTree(ServerLevel level, BlockPos treePos, int reach) {
        int size = reach * 2 + 1;
        boolean[][] seen = new boolean[size][size];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        seen[reach][reach] = true;
        queue.add(new int[]{0, 0});
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int[] d : dirs) {
                int nx = c[0] + d[0], nz = c[1] + d[1];
                if (Math.abs(nx) > reach || Math.abs(nz) > reach || seen[nx + reach][nz + reach]) continue;
                BlockPos col = treePos.offset(nx, 0, nz);
                if (isOpenColumn(level, col)) {
                    seen[nx + reach][nz + reach] = true;
                    queue.add(new int[]{nx, nz});
                }
            }
        }
        return seen;
    }

    /** Open at this level, or a plain step up (not a fence or wall) with open space above it. */
    private static boolean isOpenColumn(ServerLevel level, BlockPos pos) {
        if (isOpenForGift(level, pos)) return true;
        double top = level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y);
        return top <= 1.0 && isOpenForGift(level, pos.above());
    }

    private static boolean isOpenForGift(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() || state.is(ModBlocks.GIFT_BOX.get());
    }

    /** Finds a spot in this column (same level as {@code pos}, then one down, then one up) where a gift can stand. */
    @Nullable
    private static BlockPos findGiftGround(ServerLevel level, BlockPos pos) {
        for (int dy : new int[]{0, -1, 1}) {
            BlockPos candidate = pos.above(dy);
            if (canHoldGift(level, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean canHoldGift(ServerLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        boolean free = here.isAir() || (here.canBeReplaced() && here.getFluidState().isEmpty());
        if (!free) return false;
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        if (below.is(ModBlocks.GIFT_BOX.get()) || below.is(ModBlocks.CHRISTMAS_TREE.get()) || below.is(ModBlocks.CHRISTMAS_TREE_PART.get())) {
            return false;
        }
        return below.isFaceSturdy(level, belowPos, Direction.UP);
    }

    @Nullable
    private static BlockPos findFreeSpotAround(ServerLevel level, BlockPos center, int radius) {
        for (int r = 1; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    BlockPos ground = findGiftGround(level, center.offset(dx, 0, dz));
                    if (ground != null) {
                        return ground;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static AnchorResult findBestAnchor(ServerLevel level, BlockPos center) {
        // Scan up to max possible Huge+GrandStar radius (44 blocks) for decorated trees
        int maxScan = Math.max(ModConfig.get().treeSearchRadius, 44);
        int yRange = 12;
        BlockPos bestTree = null;
        int bestScore = -1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -maxScan; dx <= maxScan; dx++) {
            for (int dz = -maxScan; dz <= maxScan; dz++) {
                for (int dy = -yRange; dy <= yRange; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.CHRISTMAS_TREE.get())) {
                        BlockEntity be = level.getBlockEntity(cursor);
                        int effectiveRadius = ModConfig.get().treeSearchRadius;
                        int qualityScore = 10;
                        if (be instanceof ChristmasTreeBlockEntity treeBe) {
                            effectiveRadius = Math.max(effectiveRadius, treeBe.getEffectiveDeliveryRadius());
                            qualityScore = treeBe.getStage().ordinal() * 10 + treeBe.getDecorationCount() * 5;
                        }
                        if (cursor.distSqr(center) <= (double) effectiveRadius * effectiveRadius && qualityScore > bestScore) {
                            bestScore = qualityScore;
                            bestTree = cursor.immutable();
                        }
                    }
                }
            }
        }
        if (bestTree != null) {
            return new AnchorResult(bestTree, true);
        }

        BlockPos stocking = findNearestBlock(level, center, ModConfig.get().stockingSearchRadius, ModBlocks.CHRISTMAS_STOCKING.get());
        if (stocking != null) {
            return new AnchorResult(stocking, false);
        }
        return null;
    }

    @Nullable
    private static BlockPos findNearestBlock(ServerLevel level, BlockPos center, int radius, Block target) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        int yRange = Math.min(radius, 8);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -yRange; dy <= yRange; dy++) {
                    mutable.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(mutable).is(target)) {
                        double distSq = mutable.distSqr(center);
                        if (distSq < bestDistSq) {
                            bestDistSq = distSq;
                            best = mutable.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    private record AnchorResult(BlockPos pos, boolean isTree) {}
}
