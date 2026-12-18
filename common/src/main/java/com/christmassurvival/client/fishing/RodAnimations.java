package com.christmassurvival.client.fishing;

import com.christmassurvival.fishing.IceFishingRodItem;
import com.christmassurvival.fishing.IceHoleBlock;
import com.christmassurvival.fishing.IceHoleBlockEntity;
import com.christmassurvival.network.SyncIceFishingPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

import static com.christmassurvival.client.fishing.IceRodMotion.Phase.*;

/** Local load comes from server tension. Nearby anglers use the visible bobber and winding transitions. */
public final class RodAnimations {
    private static final Map<Player, RodAnimations> PLAYERS = new WeakHashMap<>();
    private final IceRodMotion motion = new IceRodMotion();
    private BlockPos hole;
    private Vec3 guide;
    private int guideTick = -1;

    private RodAnimations() {}

    private static RodAnimations of(Player player) {
        return PLAYERS.computeIfAbsent(player, ignored -> new RodAnimations());
    }

    static void clear() { PLAYERS.clear(); }

    private static boolean activeHand(Player player, boolean left) {
        boolean mainHand = (player.getMainArm() == HumanoidArm.LEFT) == left;
        return mainHand == (player.getMainHandItem().getItem() instanceof IceFishingRodItem);
    }

    public static IceRodMotion.Pose pose(Player player, boolean left, float partial) {
        if (!activeHand(player, left)) return IceRodMotion.Pose.REST;
        return of(player).motion.sample(partial);
    }

    static void guide(Player player, boolean left, Vec3 position) {
        if (!activeHand(player,left)) return;
        var anim = of(player);
        anim.guide = position;
        anim.guideTick = player.tickCount;
    }

    static Vec3 guide(Player player) {
        var anim = of(player);
        return anim.guideTick == player.tickCount ? anim.guide : null;
    }

    static void observe(Player player, BlockPos pos) {
        of(player).hole = pos;
    }

    static void retrieve() {
        var player = Minecraft.getInstance().player;
        if (player != null) of(player).motion.retrieve();
    }

    static void tick(SyncIceFishingPayload state, boolean winding) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        if (mc.player.isHolding(stack -> stack.getItem() instanceof IceFishingRodItem)) of(mc.player);
        PLAYERS.entrySet().removeIf(e -> e.getKey().isRemoved() || e.getKey().level() != mc.level
                || !e.getKey().isHolding(stack -> stack.getItem() instanceof IceFishingRodItem));
        PLAYERS.forEach((player, anim) -> {
            if (player == mc.player) {
                var phase = switch (state.phase()) {
                    case SyncIceFishingPayload.PHASE_APPROACH -> APPROACH;
                    case SyncIceFishingPayload.PHASE_BITE -> BITE;
                    case SyncIceFishingPayload.PHASE_TUG -> FIGHT;
                    default -> state.active() ? WAIT : IDLE;
                };
                if (state.active() && mc.level.getBlockState(state.holePos()).getBlock() instanceof IceHoleBlock
                        && mc.level.getBlockState(state.holePos()).getValue(IceHoleBlock.HAS_TIPUP)) phase = IDLE;
                if (anim.motion.tick(phase, state.tension(), state.surging(), winding)) {
                    mc.level.playLocalSound(player.getX(),player.getEyeY(),player.getZ(),
                            SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, .095f, 1.5f - .35f * state.tension(), false);
                }
            } else if (anim.hole != null && mc.level.getBlockEntity(anim.hole) instanceof IceHoleBlockEntity be
                    && player.getUUID().equals(be.getActiveAnglerUuid())) {
                anim.motion.tick(be.isWinding() ? FIGHT : be.isBobberBiting() ? BITE : WAIT, .58f, false, be.isWinding());
            } else {
                anim.hole = null;
                anim.motion.tick(IDLE,0,false,false);
            }
        });
    }
}
