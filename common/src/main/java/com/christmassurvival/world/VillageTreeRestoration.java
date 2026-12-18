package com.christmassurvival.world;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.tree.TreeDecorationSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Predicate;

public final class VillageTreeRestoration {
    private VillageTreeRestoration() {}

    public static boolean ready(boolean unfinishedVillageTree, boolean lit, Predicate<TreeDecorationSlot> has) {
        return unfinishedVillageTree && lit && has.test(TreeDecorationSlot.LIGHTS) && has.test(TreeDecorationSlot.STAR)
                && (has.test(TreeDecorationSlot.ORNAMENTS) || has.test(TreeDecorationSlot.BAUBLES));
    }

    public static void celebrate(ServerLevel level, BlockPos tree, ServerPlayer player) {
        KarmaManager.recordDeed(player, DeedType.RESTORE_VILLAGE_TREE);
        level.playSound(null, tree, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6f, 1.25f);
        level.sendParticles(ParticleTypes.FIREWORK, tree.getX() + 0.5, tree.getY() + 3, tree.getZ() + 0.5,
                48, 0.8, 0.6, 0.8, 0.09);
        for (Villager villager : level.getEntitiesOfClass(Villager.class, new AABB(tree).inflate(24, 8, 24),
                v -> v.isAlive() && !v.isSleeping() && !v.isTrading())) {
            // Use the brain's walking goal so normal activities can resume after the celebration.
            villager.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET, new WalkTarget(tree, 0.55f, 3), 200);
            villager.playSound(SoundEvents.VILLAGER_YES, 0.7f, 1.2f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getEyeY() + 0.4,
                    villager.getZ(), 8, 0.35, 0.25, 0.35, 0.02);
        }
        Block.popResource(level, tree.above(), new ItemStack(ModItems.PRYANIKI.get(), 3 + level.random.nextInt(3)));
        player.sendSystemMessage(Component.translatable("message.christmassurvival.village_tree_restored")
                .withStyle(ChatFormatting.GOLD));
    }

    /**
     * Dusk Tree Huddle: around dusk (dayTime 11500..13500) in calm/clear/light-snow winter weather,
     * adult villagers near a lit Christmas Tree gently stroll to the tree perimeter (4-6 blocks) to
     * admire the holiday lights together before bedtime.
     */
    public static void tickDuskHuddle(ServerLevel level, List<ServerPlayer> players, WinterWeatherPhase phase, long gameTime) {
        if ((gameTime & 63L) != 0L) return; // Check every ~3.2 seconds
        if (ModBlocks.CHRISTMAS_TREE == null) return;
        if (phase != WinterWeatherPhase.CLEAR && phase != WinterWeatherPhase.AFTER_BLIZZARD_CALM
                && phase != WinterWeatherPhase.LIGHT_SNOW) {
            return;
        }
        long timeOfDay = level.getDayTime() % 24000L;
        if (timeOfDay < 11500L || timeOfDay > 13500L) return;

        for (ServerPlayer player : players) {
            List<Villager> villagers = level.getEntitiesOfClass(
                    Villager.class,
                    player.getBoundingBox().inflate(40.0, 12.0, 40.0),
                    v -> v.isAlive() && !v.isBaby() && !v.isSleeping() && !v.isTrading()
            );
            if (villagers.isEmpty()) continue;

            BlockPos litTree = findNearestLitTree(level, player.blockPosition(), 36);
            if (litTree == null) continue;

            for (Villager v : villagers) {
                double distSqr = v.blockPosition().distSqr(litTree);
                if (distSqr > 24.0 * 24.0) continue;
                if (distSqr < 3.5 * 3.5) {
                    // Already standing by the tree: look up warmly at the lights
                    v.getLookControl().setLookAt(litTree.getX() + 0.5, litTree.getY() + 2.5, litTree.getZ() + 0.5);
                    if (level.random.nextFloat() < 0.08f) {
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                v.getX(), v.getEyeY() + 0.35, v.getZ(), 2, 0.2, 0.15, 0.2, 0.01);
                    }
                    continue;
                }
                // Pick a deterministic spot 4..6 blocks from the tree trunk so villagers form a cozy circle
                double angle = ((v.getUUID().getLeastSignificantBits() & 0xFF) / 255.0) * Math.PI * 2.0;
                double radius = 4.2 + ((v.getId() % 3) * 0.7);
                BlockPos target = BlockPos.containing(
                        litTree.getX() + 0.5 + Math.cos(angle) * radius,
                        litTree.getY(),
                        litTree.getZ() + 0.5 + Math.sin(angle) * radius
                );
                v.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.45f, 2), 140);
            }
        }
    }

    private static BlockPos findNearestLitTree(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int step = 2; // Trees are large landmarks; check every block in range? Wait - trunks are 1x1! Use exact scan with tighter vertical bounds.
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -6; dy <= 6; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(cursor);
                    if (st.is(ModBlocks.CHRISTMAS_TREE.get()) && st.getValue(ChristmasTreeBlock.LIT)) {
                        double d = cursor.distSqr(center);
                        if (d < bestDist) {
                            bestDist = d;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }
}
