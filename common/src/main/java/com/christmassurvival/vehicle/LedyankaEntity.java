package com.christmassurvival.vehicle;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Light, nimble single-seat Russian sliding saucer (ledyanka): spins easily, glides over thin ice,
 * takes no dog team, bells, or dye.
 */
public class LedyankaEntity extends SledEntity {
    public LedyankaEntity(EntityType<? extends LedyankaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public VehicleTuning tuning() {
        return VehicleTuning.LEDYANKA;
    }

    @Override
    protected int seatCount() {
        return 1;
    }

    @Override
    protected Vec3 seatOffset(int index) {
        return new Vec3(0.0, 0.16, 0.02);
    }

    @Override
    protected int maxTeam() {
        return 0;
    }

    @Override
    protected boolean hasHitchedHarnessBells() {
        return false;
    }

    @Override
    protected Item baseItem() {
        return ModVehicles.LEDYANKA_ITEM.get();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!level().isClientSide && canAddPassenger(player)) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
