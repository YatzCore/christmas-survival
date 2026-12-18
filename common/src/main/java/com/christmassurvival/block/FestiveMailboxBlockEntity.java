package com.christmassurvival.block;

import com.christmassurvival.delivery.WishlistData;
import com.christmassurvival.delivery.WishlistTheme;
import com.christmassurvival.item.DeniedLetterItem;
import com.christmassurvival.item.WishlistLetterItem;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Stores posted signed Wishlist Letters (awaited by Santa / Ded Moroz) and incoming Denied Letters
 * for pickup from a Festive Mailbox.
 */
public class FestiveMailboxBlockEntity extends BlockEntity {
    public record PostedWish(UUID authorUuid, String authorName, String themeId, String note) {}

    private final List<PostedWish> pendingWishes = new ArrayList<>();
    private final List<ItemStack> inboxReplies = new ArrayList<>();

    public FestiveMailboxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FESTIVE_MAILBOX.get(), pos, state);
    }

    public boolean addWishLetter(ItemStack stack, Player sender) {
        if (!(stack.getItem() instanceof WishlistLetterItem) || ModDataComponents.WISHLIST_DATA == null) return false;
        WishlistData data = stack.get(ModDataComponents.WISHLIST_DATA.get());
        if (data == null || !data.signed()) return false;
        pendingWishes.removeIf(w -> w.authorUuid().equals(data.authorUuid()));
        pendingWishes.add(new PostedWish(data.authorUuid(), data.authorName(), data.themeId(), data.note()));
        syncFlag();
        setChanged();
        return true;
    }

    public void addDeniedReply(ItemStack deniedStack) {
        if (deniedStack.getItem() instanceof DeniedLetterItem) {
            inboxReplies.add(deniedStack.copy());
            syncFlag();
            setChanged();
        }
    }

    @Nullable
    public WishlistTheme consumeWishFor(UUID playerUuid) {
        Iterator<PostedWish> it = pendingWishes.iterator();
        while (it.hasNext()) {
            PostedWish w = it.next();
            if (w.authorUuid().equals(playerUuid)) {
                it.remove();
                syncFlag();
                setChanged();
                return WishlistTheme.byId(w.themeId());
            }
        }
        return null;
    }

    public ItemStack popInboxReply() {
        if (inboxReplies.isEmpty()) return ItemStack.EMPTY;
        ItemStack next = inboxReplies.removeFirst();
        syncFlag();
        setChanged();
        return next;
    }

    public boolean hasInboxReplies() {
        return !inboxReplies.isEmpty();
    }

    public int pendingCount() {
        return pendingWishes.size();
    }

    public int replyCount() {
        return inboxReplies.size();
    }

    private void syncFlag() {
        if (level == null || level.isClientSide()) return;
        BlockState st = getBlockState();
        if (st.getBlock() instanceof FestiveMailboxBlock) {
            boolean hasMail = !pendingWishes.isEmpty() || !inboxReplies.isEmpty();
            if (st.getValue(FestiveMailboxBlock.HAS_MAIL) != hasMail) {
                level.setBlock(worldPosition, st.setValue(FestiveMailboxBlock.HAS_MAIL, hasMail), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag wishes = new ListTag();
        for (PostedWish w : pendingWishes) {
            CompoundTag wt = new CompoundTag();
            wt.putUUID("Author", w.authorUuid());
            wt.putString("Name", w.authorName());
            wt.putString("Theme", w.themeId());
            wt.putString("Note", w.note());
            wishes.add(wt);
        }
        tag.put("Wishes", wishes);

        ListTag replies = new ListTag();
        for (ItemStack st : inboxReplies) {
            if (!st.isEmpty()) replies.add(st.save(registries));
        }
        tag.put("Replies", replies);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pendingWishes.clear();
        ListTag wishes = tag.getList("Wishes", Tag.TAG_COMPOUND);
        for (int i = 0; i < wishes.size(); i++) {
            CompoundTag wt = wishes.getCompound(i);
            if (wt.hasUUID("Author")) {
                pendingWishes.add(new PostedWish(wt.getUUID("Author"), wt.getString("Name"),
                        wt.getString("Theme"), wt.getString("Note")));
            }
        }
        inboxReplies.clear();
        ListTag replies = tag.getList("Replies", Tag.TAG_COMPOUND);
        for (int i = 0; i < replies.size(); i++) {
            ItemStack.parse(registries, replies.getCompound(i)).ifPresent(inboxReplies::add);
        }
    }
}
