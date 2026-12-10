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

    private ModEntities() {}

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
}
