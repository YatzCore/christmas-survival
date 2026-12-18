package com.christmassurvival.block;

import com.christmassurvival.delivery.WishlistMailRules;
import com.christmassurvival.network.SyncAdventCalendarPayload;
import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.MenuProvider;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Stores 24 numbered countdown doors, daily unlock state, and up to 24 custom packed multiplayer gifts.
 */
public class AdventCalendarBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DOOR_COUNT = 24;

    private final NonNullList<ItemStack> customSlots = NonNullList.withSize(DOOR_COUNT, ItemStack.EMPTY);
    private int openedMask = 0;
    private long startDay = -1L;
    @Nullable
    private UUID ownerUuid;
    private String packerName = "";

    public AdventCalendarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ADVENT_CALENDAR.get(), pos, state);
    }

    public void initStartDayIfNeeded(long currentDay, @Nullable Player placer) {
        if (startDay < 0) {
            startDay = currentDay;
        }
        if (ownerUuid == null && placer != null) {
            ownerUuid = placer.getUUID();
            packerName = placer.getScoreboardName();
        }
        setChanged();
    }

    public boolean canPack(Player player) {
        return ownerUuid == null || ownerUuid.equals(player.getUUID()) || player.hasPermissions(2);
    }

    public int packedMask() {
        int mask = 0;
        for (int i = 0; i < DOOR_COUNT; i++) {
            if (!customSlots.get(i).isEmpty()) mask |= (1 << i);
        }
        return mask;
    }

    public SyncAdventCalendarPayload buildSyncPayload(long currentDay) {
        initStartDayIfNeeded(currentDay, null);
        return new SyncAdventCalendarPayload(worldPosition, startDay, currentDay, openedMask,
                packedMask(), packerName == null ? "" : packerName);
    }

    public boolean tryOpenDoor(ServerPlayer player, int doorIndex) {
        if (!(level instanceof ServerLevel sl) || doorIndex < 0 || doorIndex >= DOOR_COUNT) return false;
        long currentDay = sl.getDayTime() / 24000L;
        initStartDayIfNeeded(currentDay, null);

        if (WishlistMailRules.isDoorOpen(openedMask, doorIndex)) return false;
        if (!WishlistMailRules.isDoorUnlocked(currentDay, startDay, doorIndex)) {
            long daysLeft = (doorIndex + 1L) - (Math.max(0L, currentDay - startDay) + 1L);
            player.displayClientMessage(Component.translatable("message.christmassurvival.advent_locked",
                    doorIndex + 1, Math.max(1L, daysLeft)).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        openedMask = WishlistMailRules.openDoor(openedMask, doorIndex);
        ItemStack reward = customSlots.get(doorIndex);
        if (!reward.isEmpty()) {
            customSlots.set(doorIndex, ItemStack.EMPTY);
        } else {
            reward = WishlistMailRules.defaultAdventReward(doorIndex, sl.random);
        }
        setChanged();

        if (!reward.isEmpty() && !player.getInventory().add(reward.copy())) {
            player.drop(reward.copy(), false);
        }
        sl.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.85f,
                1.0f + (doorIndex % 8) * 0.06f);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                10, 0.25, 0.25, 0.25, 0.03);

        player.sendSystemMessage(Component.translatable("message.christmassurvival.advent_opened",
                doorIndex + 1,
                Component.translatable("advent.christmassurvival.fortune." + (doorIndex % 8)))
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    public SimpleContainer createPackContainer(Player packer) {
        this.packerName = packer.getScoreboardName();
        SimpleContainer box = new SimpleContainer(DOOR_COUNT) {
            @Override
            public void setChanged() {
                super.setChanged();
                for (int i = 0; i < DOOR_COUNT; i++) {
                    customSlots.set(i, this.getItem(i));
                }
                AdventCalendarBlockEntity.this.setChanged();
            }
        };
        for (int i = 0; i < DOOR_COUNT; i++) {
            box.setItem(i, customSlots.get(i));
        }
        return box;
    }

    public NonNullList<ItemStack> customSlots() {
        return customSlots;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.christmassurvival.advent_calendar");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new AdventCalendarMenu(containerId, playerInventory, createPackContainer(player), worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, customSlots, registries);
        tag.putInt("OpenedMask", openedMask);
        tag.putLong("StartDay", startDay);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        if (packerName != null && !packerName.isEmpty()) tag.putString("PackerName", packerName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, customSlots, registries);
        openedMask = tag.getInt("OpenedMask");
        startDay = tag.contains("StartDay") ? tag.getLong("StartDay") : -1L;
        ownerUuid = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        packerName = tag.getString("PackerName");
    }
}
