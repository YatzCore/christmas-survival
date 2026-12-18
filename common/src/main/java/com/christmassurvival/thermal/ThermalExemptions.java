package com.christmassurvival.thermal;

import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.entity.wildlife.BlizzWispEntity;
import com.christmassurvival.entity.wildlife.BullfinchEntity;
import com.christmassurvival.entity.wildlife.FriendlySnowmanEntity;
import com.christmassurvival.entity.wildlife.HearthSpiritEntity;
import com.christmassurvival.entity.wildlife.NutcrackerEntity;
import com.christmassurvival.entity.wildlife.WildReindeerEntity;
import com.christmassurvival.vehicle.SledHitch;
import com.christmassurvival.wearable.PetGear;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/**
 * Classifies entities for the Ice Crystal freezing system.
 */
public final class ThermalExemptions {
    private ThermalExemptions() {}

    public enum MobFreezeBehavior {
        FREEZE_TO_CRYSTAL,
        CHILL_DAMAGE_ONLY,
        IMMUNE
    }

    public static MobFreezeBehavior classify(LivingEntity entity) {
        if (!(entity instanceof Mob) || entity instanceof Player) {
            return MobFreezeBehavior.IMMUNE;
        }
        // Cold-native & boss entities
        if (entity instanceof PolarBear
                || entity instanceof SnowGolem
                || entity instanceof Stray
                || entity instanceof EvilSnowmanEntity
                || entity instanceof KrampusEntity
                || entity instanceof BullfinchEntity
                || entity instanceof FriendlySnowmanEntity
                || entity instanceof WildReindeerEntity
                || entity instanceof HearthSpiritEntity
                || entity instanceof NutcrackerEntity
                || entity instanceof BlizzWispEntity
                || entity instanceof Warden
                || entity instanceof WitherBoss
                || entity instanceof EnderDragon
                || entity.getType().is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES)) {
            return MobFreezeBehavior.IMMUNE;
        }
        // Aquatic mobs stay safe in water
        if (entity.isInWater() && (entity instanceof WaterAnimal
                || entity instanceof Guardian
                || entity instanceof Drowned
                || entity instanceof Axolotl)) {
            return MobFreezeBehavior.IMMUNE;
        }
        // Pets wearing winter costumes or hitched to a sled team
        if (PetGear.preventsFreezing(entity) || SledHitch.isHitched(entity)) {
            return MobFreezeBehavior.IMMUNE;
        }
        // Fire / Nether mobs take gentle chill damage instead of crystal encasement
        if (entity instanceof Blaze
                || entity instanceof MagmaCube
                || entity instanceof Strider
                || entity instanceof Ghast) {
            return MobFreezeBehavior.CHILL_DAMAGE_ONLY;
        }
        return MobFreezeBehavior.FREEZE_TO_CRYSTAL;
    }
}
