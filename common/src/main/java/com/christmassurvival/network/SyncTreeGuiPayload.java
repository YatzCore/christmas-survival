package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record SyncTreeGuiPayload(
        BlockPos treePos,
        String stageId,
        int decorationPercent,
        int effectiveRadius,
        List<ItemStack> slotItems
) implements CustomPacketPayload {

    public static final Type<SyncTreeGuiPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_tree_gui"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncTreeGuiPayload> STREAM_CODEC = StreamCodec.of(
            SyncTreeGuiPayload::encode,
            SyncTreeGuiPayload::decode
    );

    public static SyncTreeGuiPayload from(BlockPos pos, ChristmasTreeBlockEntity be) {
        List<ItemStack> items = new ArrayList<>();
        for (TreeDecorationSlot slot : TreeDecorationSlot.values()) {
            items.add(be.getDecoration(slot).copy());
        }
        return new SyncTreeGuiPayload(
                pos,
                be.getStage().getId(),
                be.getDecorationPercent(),
                be.getEffectiveDeliveryRadius(),
                items
        );
    }

    private static void encode(RegistryFriendlyByteBuf buf, SyncTreeGuiPayload payload) {
        buf.writeBlockPos(payload.treePos);
        buf.writeUtf(payload.stageId);
        buf.writeVarInt(payload.decorationPercent);
        buf.writeVarInt(payload.effectiveRadius);
        buf.writeVarInt(payload.slotItems.size());
        for (ItemStack stack : payload.slotItems) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
        }
    }

    private static SyncTreeGuiPayload decode(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String stageId = buf.readUtf();
        int pct = buf.readVarInt();
        int rad = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), 16);
        List<ItemStack> items = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
        }
        return new SyncTreeGuiPayload(pos, stageId, pct, rad, items);
    }

    public TreeStage getStage() {
        return TreeStage.byId(stageId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
