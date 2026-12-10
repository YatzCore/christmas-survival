package com.christmassurvival.gift;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GiftPayloadTest {
    private static RegistryAccess registries;

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    @Test
    void itemPayloadRoundTripsThroughNbtWithWrapStyle() {
        UUID sender = UUID.randomUUID();
        GiftPayload original = GiftPayload.ofItems(
                List.of(new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.COOKIE, 8)),
                sender, "Santa", "Player", "Merry Christmas!"
        ).withWrapStyle(GiftWrapStyle.GOLD);

        CompoundTag tag = original.saveToTag(registries);
        GiftPayload loaded = GiftPayload.loadFromTag(tag, registries);

        assertTrue(loaded.sealed());
        assertEquals(GiftPayload.PayloadKind.ITEMS, loaded.kind());
        assertEquals(2, loaded.items().size());
        assertEquals(3, loaded.items().get(0).getCount());
        assertTrue(loaded.items().get(0).is(Items.DIAMOND));
        assertEquals(sender, loaded.senderUuid().orElseThrow());
        assertEquals("Santa", loaded.senderName());
        assertEquals("Player", loaded.recipientName());
        assertEquals("Merry Christmas!", loaded.note());
        assertEquals(GiftWrapStyle.GOLD, loaded.wrapStyle());
        assertTrue(loaded.isWrapped());
    }

    @Test
    void hazardAndMobPayloadsRoundTripThroughNbt() {
        UUID sender = UUID.randomUUID();
        GiftPayload hazard = GiftPayload.ofHazard(GiftHazardType.SHORT_FUSE_TNT, sender, "Prankster", "Victim", "Surprise!")
                .withWrapStyle(GiftWrapStyle.RED);
        GiftPayload loadedHazard = GiftPayload.loadFromTag(hazard.saveToTag(registries), registries);
        assertEquals(GiftPayload.PayloadKind.HAZARD, loadedHazard.kind());
        assertEquals(GiftHazardType.SHORT_FUSE_TNT, loadedHazard.hazard().orElseThrow());
        assertEquals(GiftWrapStyle.RED, loadedHazard.wrapStyle());

        CompoundTag mobTag = new CompoundTag();
        mobTag.putString("id", "minecraft:creeper");
        mobTag.putBoolean("powered", true);
        GiftPayload mob = GiftPayload.ofMob(mobTag, "minecraft:creeper", true, "minecraft:entity.creeper.primed",
                sender, "Prankster", "Victim", "");
        GiftPayload loadedMob = GiftPayload.loadFromTag(mob.saveToTag(registries), registries);
        assertEquals(GiftPayload.PayloadKind.MOB, loadedMob.kind());
        assertTrue(loadedMob.mobHostile());
        assertEquals("minecraft:creeper", loadedMob.mobEntityId());
        assertEquals("minecraft:entity.creeper.primed", loadedMob.mobSoundId());
        assertTrue(loadedMob.mobNbt().orElseThrow().getBoolean("powered"));
    }

    @Test
    void recipientAutoFillOnlyWhenBlank() {
        UUID sender = UUID.randomUUID();
        GiftPayload unlabeled = GiftPayload.ofItems(List.of(new ItemStack(Items.APPLE)), sender, "A", "", "");
        assertEquals("Bob", unlabeled.withRecipientIfBlank("Bob").recipientName());

        GiftPayload labeled = GiftPayload.ofItems(List.of(new ItemStack(Items.APPLE)), sender, "A", "Charlie", "");
        assertEquals("Charlie", labeled.withRecipientIfBlank("Bob").recipientName());
    }
}
