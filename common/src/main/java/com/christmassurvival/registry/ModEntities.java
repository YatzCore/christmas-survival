package com.christmassurvival.registry;

import com.christmassurvival.entity.EvilSnowballEntity;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.entity.ThrownFruitcakeEntity;
import com.christmassurvival.entity.moroz.DedMorozEntity;
import com.christmassurvival.entity.moroz.MorozTroikaEntity;
import com.christmassurvival.entity.moroz.SnegurochkaEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

public final class ModEntities {
    public static Supplier<EntityType<EvilSnowmanEntity>> EVIL_SNOWMAN;
    public static Supplier<EntityType<EvilSnowballEntity>> EVIL_SNOWBALL;
    public static Supplier<EntityType<KrampusEntity>> KRAMPUS;
    public static Supplier<EntityType<ThrownFruitcakeEntity>> THROWN_FRUITCAKE;
    public static Supplier<EntityType<DedMorozEntity>> DED_MOROZ;
    public static Supplier<EntityType<SnegurochkaEntity>> SNEGUROCHKA;
    public static Supplier<EntityType<MorozTroikaEntity>> MOROZ_TROIKA;
    public static Supplier<EntityType<com.christmassurvival.entity.SeatEntity>> SEAT;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.BullfinchEntity>> BULLFINCH;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.WildReindeerEntity>> REINDEER;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity>> DOMOVOI;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity>> BANNIK;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.NutcrackerEntity>> NUTCRACKER;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.BlizzWispEntity>> BLIZZ_WISP;
    public static Supplier<EntityType<com.christmassurvival.entity.wildlife.FriendlySnowmanEntity>> FRIENDLY_SNOWMAN;
    public static Supplier<EntityType<com.christmassurvival.entity.SkyLanternEntity>> SKY_LANTERN;
    public static Supplier<EntityType<com.christmassurvival.entity.HockeyPuckEntity>> HOCKEY_PUCK;
    public static Supplier<EntityType<com.christmassurvival.entity.CurlingStoneEntity>> CURLING_STONE;
    public static Supplier<EntityType<com.christmassurvival.entity.WinterPeddlerEntity>> WINTER_PEDDLER;

    private ModEntities() {}

    public static EntityType.Builder<com.christmassurvival.entity.SkyLanternEntity> skyLanternBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.SkyLanternEntity::new, MobCategory.MISC)
                .sized(0.6f, 0.75f)
                .clientTrackingRange(12)
                .updateInterval(2);
    }

    public static EntityType.Builder<com.christmassurvival.entity.HockeyPuckEntity> hockeyPuckBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.HockeyPuckEntity::new, MobCategory.MISC)
                .sized(0.40f, 0.16f)
                .clientTrackingRange(10)
                .updateInterval(1);
    }

    public static EntityType.Builder<com.christmassurvival.entity.CurlingStoneEntity> curlingStoneBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.CurlingStoneEntity::new, MobCategory.MISC)
                .sized(0.68f, 0.30f)
                .clientTrackingRange(10)
                .updateInterval(1);
    }

    public static EntityType.Builder<EvilSnowmanEntity> evilSnowmanBuilder() {
        return EntityType.Builder.of(EvilSnowmanEntity::new, MobCategory.MONSTER)
                .sized(0.7f, 1.9f)
                .clientTrackingRange(8);
    }

    public static EntityType.Builder<EvilSnowballEntity> evilSnowballBuilder() {
        return EntityType.Builder.<EvilSnowballEntity>of(EvilSnowballEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .updateInterval(10);
    }

    public static EntityType.Builder<KrampusEntity> krampusBuilder() {
        return EntityType.Builder.of(KrampusEntity::new, MobCategory.MONSTER)
                .sized(0.95f, 2.45f)
                .fireImmune()
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<ThrownFruitcakeEntity> thrownFruitcakeBuilder() {
        return EntityType.Builder.<ThrownFruitcakeEntity>of(ThrownFruitcakeEntity::new, MobCategory.MISC)
                .sized(0.32f, 0.32f)
                .clientTrackingRange(4)
                .updateInterval(10);
    }

    public static EntityType.Builder<DedMorozEntity> dedMorozBuilder() {
        return EntityType.Builder.of(DedMorozEntity::new, MobCategory.CREATURE)
                .sized(0.75f, 2.05f)
                .clientTrackingRange(10);
    }

    /** The invisible seat a player rides while sitting on a banya bench. */
    public static EntityType.Builder<com.christmassurvival.entity.SeatEntity> seatBuilder() {
        return EntityType.Builder.<com.christmassurvival.entity.SeatEntity>of(com.christmassurvival.entity.SeatEntity::new, MobCategory.MISC)
                .sized(0.001f, 0.001f)
                .noSummon()
                .clientTrackingRange(10)
                .updateInterval(20);
    }

    public static EntityType.Builder<SnegurochkaEntity> snegurochkaBuilder() {
        return EntityType.Builder.of(SnegurochkaEntity::new, MobCategory.CREATURE)
                .sized(0.6f, 1.85f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<MorozTroikaEntity> morozTroikaBuilder() {
        return EntityType.Builder.of(MorozTroikaEntity::new, MobCategory.MISC)
                .sized(2.6f, 1.6f)
                .clientTrackingRange(12)
                .updateInterval(1);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.BullfinchEntity> bullfinchBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.BullfinchEntity::new, MobCategory.CREATURE)
                .sized(0.45f, 0.45f)
                .clientTrackingRange(8);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.WildReindeerEntity> reindeerBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.WildReindeerEntity::new, MobCategory.CREATURE)
                .sized(1.1f, 1.45f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.HearthSpiritEntity> hearthSpiritBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.HearthSpiritEntity::new, MobCategory.CREATURE)
                .sized(0.55f, 0.90f)
                .clientTrackingRange(8);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.NutcrackerEntity> nutcrackerBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.NutcrackerEntity::new, MobCategory.CREATURE)
                .sized(0.45f, 0.90f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.BlizzWispEntity> blizzWispBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.BlizzWispEntity::new, MobCategory.MONSTER)
                .sized(0.65f, 0.85f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<com.christmassurvival.entity.wildlife.FriendlySnowmanEntity> friendlySnowmanBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.wildlife.FriendlySnowmanEntity::new, MobCategory.CREATURE)
                .sized(0.7f, 1.9f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<com.christmassurvival.entity.WinterPeddlerEntity> winterPeddlerBuilder() {
        return EntityType.Builder.of(com.christmassurvival.entity.WinterPeddlerEntity::new, MobCategory.CREATURE)
                .sized(0.6f, 1.95f)
                .clientTrackingRange(10);
    }
}
