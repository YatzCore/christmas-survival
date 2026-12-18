package com.christmassurvival.karma;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerKarmaRecord {
    public static final int MIN_SCORE = -1000;
    public static final int MAX_SCORE = 1000;
    public static final int MAX_HISTORY = 25;
    private static final long COALESCE_WINDOW_TICKS = 20L * 120L; // 2 minutes

    private int score = 0;
    private long lastDeliveryDay = -999L;
    private long lastTreatDay = -999L;
    private long lastMorozVisitDay = -999L;
    private boolean hasPassedMorozko = false;
    private boolean hasReceivedAlmanac = false;
    private int lastEpiphanyYear = -1;
    private boolean pendingMorningDelivery = false;
    private final Deque<DeedEntry> history = new ArrayDeque<>();
    private final Map<String, Long> cooldowns = new HashMap<>();

    public int getScore() {
        return score;
    }

    public void setScore(int newScore) {
        this.score = clamp(newScore);
    }

    public KarmaTier getTier() {
        return KarmaTier.fromScore(score);
    }

    public long getLastDeliveryDay() {
        return lastDeliveryDay;
    }

    public void setLastDeliveryDay(long day) {
        this.lastDeliveryDay = day;
    }

    public long getLastTreatDay() {
        return lastTreatDay;
    }

    public void setLastTreatDay(long day) {
        this.lastTreatDay = day;
    }

    public boolean isPendingMorningDelivery() {
        return pendingMorningDelivery;
    }

    public void setPendingMorningDelivery(boolean pending) {
        this.pendingMorningDelivery = pending;
    }

    public long getLastMorozVisitDay() {
        return lastMorozVisitDay;
    }

    public void setLastMorozVisitDay(long day) {
        this.lastMorozVisitDay = day;
    }

    public boolean hasPassedMorozko() {
        return hasPassedMorozko;
    }

    public void setHasPassedMorozko(boolean passed) {
        this.hasPassedMorozko = passed;
    }

    public boolean hasReceivedAlmanac() {
        return hasReceivedAlmanac;
    }

    public void setHasReceivedAlmanac(boolean received) {
        this.hasReceivedAlmanac = received;
    }

    public int getLastEpiphanyYear() {
        return lastEpiphanyYear;
    }

    public void setLastEpiphanyYear(int year) {
        this.lastEpiphanyYear = year;
    }

    public List<DeedEntry> getHistory() {
        return new ArrayList<>(history);
    }

    public boolean isOnCooldown(String deedId, long currentTick) {
        Long until = cooldowns.get(deedId);
        return until != null && currentTick < until;
    }

    public boolean recordDeed(String deedId, int delta, long currentTick, int cooldownTicks) {
        if (cooldownTicks > 0 && isOnCooldown(deedId, currentTick)) {
            return false;
        }
        if (cooldownTicks > 0) {
            cooldowns.put(deedId, currentTick + cooldownTicks);
        }

        this.score = clamp(this.score + delta);

        DeedEntry latest = history.peekFirst();
        if (latest != null && latest.deedId().equals(deedId) && (currentTick - latest.gameTime()) <= COALESCE_WINDOW_TICKS) {
            history.pollFirst();
            history.addFirst(new DeedEntry(deedId, latest.delta() + delta, currentTick, latest.count() + 1));
        } else {
            history.addFirst(new DeedEntry(deedId, delta, currentTick, 1));
            while (history.size() > MAX_HISTORY) {
                history.pollLast();
            }
        }
        return true;
    }

    public void reset() {
        this.score = 0;
        this.lastDeliveryDay = -999L;
        this.lastTreatDay = -999L;
        this.lastMorozVisitDay = -999L;
        this.hasPassedMorozko = false;
        this.lastEpiphanyYear = -1;
        this.pendingMorningDelivery = false;
        this.history.clear();
        this.cooldowns.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("score", score);
        tag.putLong("lastDeliveryDay", lastDeliveryDay);
        tag.putLong("lastTreatDay", lastTreatDay);
        tag.putLong("lastMorozVisitDay", lastMorozVisitDay);
        tag.putBoolean("hasPassedMorozko", hasPassedMorozko);
        tag.putBoolean("hasReceivedAlmanac", hasReceivedAlmanac);
        tag.putInt("lastEpiphanyYear", lastEpiphanyYear);
        tag.putBoolean("pendingMorningDelivery", pendingMorningDelivery);

        ListTag historyList = new ListTag();
        for (DeedEntry entry : history) {
            historyList.add(entry.save());
        }
        tag.put("history", historyList);
        return tag;
    }

    public static PlayerKarmaRecord load(CompoundTag tag) {
        PlayerKarmaRecord record = new PlayerKarmaRecord();
        record.score = clamp(tag.getInt("score"));
        record.lastDeliveryDay = tag.contains("lastDeliveryDay") ? tag.getLong("lastDeliveryDay") : -999L;
        record.lastTreatDay = tag.contains("lastTreatDay") ? tag.getLong("lastTreatDay") : -999L;
        record.lastMorozVisitDay = tag.contains("lastMorozVisitDay") ? tag.getLong("lastMorozVisitDay") : -999L;
        record.hasPassedMorozko = tag.getBoolean("hasPassedMorozko");
        record.hasReceivedAlmanac = tag.getBoolean("hasReceivedAlmanac");
        record.lastEpiphanyYear = tag.contains("lastEpiphanyYear") ? tag.getInt("lastEpiphanyYear") : -1;
        record.pendingMorningDelivery = tag.getBoolean("pendingMorningDelivery");

        ListTag historyList = tag.getList("history", Tag.TAG_COMPOUND);
        for (int i = 0; i < historyList.size() && i < MAX_HISTORY; i++) {
            record.history.addLast(DeedEntry.load(historyList.getCompound(i)));
        }
        return record;
    }

    private static int clamp(int value) {
        return Math.max(MIN_SCORE, Math.min(MAX_SCORE, value));
    }
}
