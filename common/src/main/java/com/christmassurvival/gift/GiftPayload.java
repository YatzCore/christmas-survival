package com.christmassurvival.gift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Immutable payload stored on a PlayerGiftBoxItem (via ModDataComponents.GIFT_PAYLOAD)
 * and on PlayerGiftBoxBlockEntity (via NBT).
 */
public record GiftPayload(
        boolean sealed,
        PayloadKind kind,
        List<ItemStack> items,
        Optional<CompoundTag> mobNbt,
        String mobEntityId,
        boolean mobHostile,
        String mobSoundId,
        Optional<GiftHazardType> hazard,
        Optional<UUID> senderUuid,
        String senderName,
        String recipientName,
        String note,
        GiftWrapStyle wrapStyle
) {
    public static final int MAX_RECIPIENT_LENGTH = 24;
    public static final int MAX_NOTE_LENGTH = 64;

    public static final GiftPayload EMPTY = new GiftPayload(
            false,
            PayloadKind.EMPTY,
            List.of(),
            Optional.empty(),
            "",
            false,
            "",
            Optional.empty(),
            Optional.empty(),
            "",
            "",
            "",
            GiftWrapStyle.NONE
    );

    public enum PayloadKind implements StringRepresentable {
        EMPTY("empty"),
        ITEMS("items"),
        MOB("mob"),
        HAZARD("hazard");

        public static final Codec<PayloadKind> CODEC = StringRepresentable.fromEnum(PayloadKind::values);
        private final String id;

        PayloadKind(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public static PayloadKind byId(String id) {
            for (PayloadKind k : values()) {
                if (k.id.equals(id)) return k;
            }
            return EMPTY;
        }
    }

    public GiftPayload {
        kind = kind == null ? PayloadKind.EMPTY : kind;
        items = items == null ? List.of() : items.stream()
                .filter(s -> s != null && !s.isEmpty())
                .map(ItemStack::copy)
                .toList();
        mobNbt = mobNbt == null ? Optional.empty() : mobNbt.map(CompoundTag::copy);
        mobEntityId = mobEntityId == null ? "" : mobEntityId;
        mobSoundId = mobSoundId == null ? "" : mobSoundId;
        hazard = hazard == null ? Optional.empty() : hazard;
        senderUuid = senderUuid == null ? Optional.empty() : senderUuid;
        senderName = senderName == null ? "" : senderName;
        recipientName = sanitize(recipientName, MAX_RECIPIENT_LENGTH);
        note = sanitize(note, MAX_NOTE_LENGTH);
        wrapStyle = wrapStyle == null ? GiftWrapStyle.NONE : wrapStyle;
    }

    public static String sanitize(String value, int maxLen) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    public static GiftPayload draftLabels(String recipientName, String note) {
        return new GiftPayload(
                false, PayloadKind.EMPTY, List.of(),
                Optional.empty(), "", false, "",
                Optional.empty(), Optional.empty(), "",
                recipientName, note, GiftWrapStyle.NONE
        );
    }

    public static GiftPayload ofItems(List<ItemStack> items, UUID senderUuid, String senderName,
                                      String recipientName, String note) {
        return new GiftPayload(
                true, PayloadKind.ITEMS, items,
                Optional.empty(), "", false, "",
                Optional.empty(), Optional.ofNullable(senderUuid), senderName,
                recipientName, note, GiftWrapStyle.NONE
        );
    }

    public static GiftPayload ofMob(CompoundTag mobNbt, String mobEntityId, boolean mobHostile, String mobSoundId,
                                    UUID senderUuid, String senderName, String recipientName, String note) {
        return new GiftPayload(
                true, PayloadKind.MOB, List.of(),
                Optional.of(mobNbt.copy()), mobEntityId, mobHostile, mobSoundId,
                Optional.empty(), Optional.ofNullable(senderUuid), senderName,
                recipientName, note, GiftWrapStyle.NONE
        );
    }

    public static GiftPayload ofHazard(GiftHazardType hazard, UUID senderUuid, String senderName,
                                       String recipientName, String note) {
        return new GiftPayload(
                true, PayloadKind.HAZARD, List.of(),
                Optional.empty(), "", false, "",
                Optional.of(hazard), Optional.ofNullable(senderUuid), senderName,
                recipientName, note, GiftWrapStyle.NONE
        );
    }

    public GiftPayload withWrapStyle(GiftWrapStyle newWrap) {
        return new GiftPayload(
                sealed, kind, items, mobNbt, mobEntityId, mobHostile, mobSoundId,
                hazard, senderUuid, senderName, recipientName, note, newWrap
        );
    }

    public GiftPayload withRecipientIfBlank(String newRecipient) {
        if (!recipientName.isEmpty() || newRecipient == null || newRecipient.isBlank()) {
            return this;
        }
        return new GiftPayload(
                sealed, kind, items, mobNbt, mobEntityId, mobHostile, mobSoundId,
                hazard, senderUuid, senderName, newRecipient, note, wrapStyle
        );
    }

    public boolean isWrapped() {
        return wrapStyle.isWrapped();
    }

    public boolean hasContent() {
        return switch (kind) {
            case ITEMS -> !items.isEmpty();
            case MOB -> mobNbt.isPresent();
            case HAZARD -> hazard.isPresent();
            case EMPTY -> false;
        };
    }

    public static final Codec<GiftPayload> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.BOOL.optionalFieldOf("sealed", false).forGetter(GiftPayload::sealed),
            PayloadKind.CODEC.optionalFieldOf("kind", PayloadKind.EMPTY).forGetter(GiftPayload::kind),
            ItemStack.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(GiftPayload::items),
            CompoundTag.CODEC.optionalFieldOf("mob_nbt").forGetter(GiftPayload::mobNbt),
            Codec.STRING.optionalFieldOf("mob_entity_id", "").forGetter(GiftPayload::mobEntityId),
            Codec.BOOL.optionalFieldOf("mob_hostile", false).forGetter(GiftPayload::mobHostile),
            Codec.STRING.optionalFieldOf("mob_sound_id", "").forGetter(GiftPayload::mobSoundId),
            GiftHazardType.CODEC.optionalFieldOf("hazard").forGetter(GiftPayload::hazard),
            UUIDUtil.CODEC.optionalFieldOf("sender_uuid").forGetter(GiftPayload::senderUuid),
            Codec.STRING.optionalFieldOf("sender_name", "").forGetter(GiftPayload::senderName),
            Codec.STRING.optionalFieldOf("recipient_name", "").forGetter(GiftPayload::recipientName),
            Codec.STRING.optionalFieldOf("note", "").forGetter(GiftPayload::note),
            GiftWrapStyle.CODEC.optionalFieldOf("wrap_style", GiftWrapStyle.NONE).forGetter(GiftPayload::wrapStyle)
    ).apply(inst, GiftPayload::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GiftPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public GiftPayload decode(RegistryFriendlyByteBuf buf) {
            boolean sealed = buf.readBoolean();
            PayloadKind kind = PayloadKind.byId(buf.readUtf());
            List<ItemStack> items = ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf);
            Optional<CompoundTag> mobNbt = ByteBufCodecs.optional(ByteBufCodecs.COMPOUND_TAG).decode(buf);
            String mobEntityId = buf.readUtf();
            boolean mobHostile = buf.readBoolean();
            String mobSoundId = buf.readUtf();
            String hazardId = buf.readUtf();
            Optional<GiftHazardType> hazard = Optional.ofNullable(GiftHazardType.byId(hazardId));
            Optional<UUID> senderUuid = ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC).decode(buf);
            String senderName = buf.readUtf();
            String recipientName = buf.readUtf();
            String note = buf.readUtf();
            GiftWrapStyle wrapStyle = GiftWrapStyle.byId(buf.readUtf());
            return new GiftPayload(sealed, kind, items, mobNbt, mobEntityId, mobHostile, mobSoundId,
                    hazard, senderUuid, senderName, recipientName, note, wrapStyle);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, GiftPayload value) {
            buf.writeBoolean(value.sealed());
            buf.writeUtf(value.kind().getSerializedName());
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, value.items());
            ByteBufCodecs.optional(ByteBufCodecs.COMPOUND_TAG).encode(buf, value.mobNbt());
            buf.writeUtf(value.mobEntityId());
            buf.writeBoolean(value.mobHostile());
            buf.writeUtf(value.mobSoundId());
            buf.writeUtf(value.hazard().map(GiftHazardType::getId).orElse(""));
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC).encode(buf, value.senderUuid());
            buf.writeUtf(value.senderName());
            buf.writeUtf(value.recipientName());
            buf.writeUtf(value.note());
            buf.writeUtf(value.wrapStyle().getId());
        }
    };

    /** Serializes this payload into a CompoundTag for BlockEntity persistence. */
    public CompoundTag saveToTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("sealed", sealed);
        tag.putString("kind", kind.getSerializedName());
        if (!items.isEmpty()) {
            ListTag list = new ListTag();
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    list.add(stack.save(registries));
                }
            }
            tag.put("items", list);
        }
        mobNbt.ifPresent(nbt -> tag.put("mob_nbt", nbt.copy()));
        if (!mobEntityId.isEmpty()) tag.putString("mob_entity_id", mobEntityId);
        if (mobHostile) tag.putBoolean("mob_hostile", true);
        if (!mobSoundId.isEmpty()) tag.putString("mob_sound_id", mobSoundId);
        hazard.ifPresent(h -> tag.putString("hazard", h.getId()));
        senderUuid.ifPresent(uuid -> tag.putUUID("sender_uuid", uuid));
        if (!senderName.isEmpty()) tag.putString("sender_name", senderName);
        if (!recipientName.isEmpty()) tag.putString("recipient_name", recipientName);
        if (!note.isEmpty()) tag.putString("note", note);
        if (wrapStyle != GiftWrapStyle.NONE) tag.putString("wrap_style", wrapStyle.getId());
        return tag;
    }

    /** Deserializes a payload from a CompoundTag. */
    public static GiftPayload loadFromTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null || tag.isEmpty()) return EMPTY;
        boolean sealed = tag.getBoolean("sealed");
        PayloadKind kind = PayloadKind.byId(tag.getString("kind"));
        List<ItemStack> items = new ArrayList<>();
        if (tag.contains("items", Tag.TAG_LIST)) {
            ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                ItemStack.parse(registries, list.getCompound(i)).ifPresent(items::add);
            }
        }
        Optional<CompoundTag> mobNbt = tag.contains("mob_nbt", Tag.TAG_COMPOUND)
                ? Optional.of(tag.getCompound("mob_nbt").copy())
                : Optional.empty();
        String mobEntityId = tag.getString("mob_entity_id");
        boolean mobHostile = tag.getBoolean("mob_hostile");
        String mobSoundId = tag.getString("mob_sound_id");
        Optional<GiftHazardType> hazard = Optional.ofNullable(GiftHazardType.byId(tag.getString("hazard")));
        Optional<UUID> senderUuid = tag.hasUUID("sender_uuid")
                ? Optional.of(tag.getUUID("sender_uuid"))
                : Optional.empty();
        String senderName = tag.getString("sender_name");
        String recipientName = tag.getString("recipient_name");
        String note = tag.getString("note");
        GiftWrapStyle wrapStyle = GiftWrapStyle.byId(tag.getString("wrap_style"));
        return new GiftPayload(sealed, kind, items, mobNbt, mobEntityId, mobHostile, mobSoundId,
                hazard, senderUuid, senderName, recipientName, note, wrapStyle);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GiftPayload other)) return false;
        if (sealed != other.sealed || kind != other.kind || mobHostile != other.mobHostile
                || wrapStyle != other.wrapStyle
                || !mobEntityId.equals(other.mobEntityId)
                || !mobSoundId.equals(other.mobSoundId)
                || !hazard.equals(other.hazard)
                || !senderUuid.equals(other.senderUuid)
                || !senderName.equals(other.senderName)
                || !recipientName.equals(other.recipientName)
                || !note.equals(other.note)
                || !mobNbt.equals(other.mobNbt)) {
            return false;
        }
        if (items.size() != other.items.size()) return false;
        for (int i = 0; i < items.size(); i++) {
            if (!ItemStack.matches(items.get(i), other.items.get(i))) return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sealed, kind, items.size(), mobEntityId, mobHostile, mobSoundId,
                hazard, senderUuid, senderName, recipientName, note, wrapStyle);
    }
}
