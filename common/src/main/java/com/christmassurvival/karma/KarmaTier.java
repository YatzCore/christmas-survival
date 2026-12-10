package com.christmassurvival.karma;

import net.minecraft.ChatFormatting;

public enum KarmaTier {
    SAINT("saint", 150, 0x2E8B57, ChatFormatting.GOLD),
    NICE("nice", 30, 0x3CB371, ChatFormatting.GREEN),
    NEUTRAL("neutral", -29, 0x8B7355, ChatFormatting.YELLOW),
    NAUGHTY("naughty", -149, 0xC0392B, ChatFormatting.RED),
    WAR_CRIMINAL("war_criminal", Integer.MIN_VALUE, 0x7B0000, ChatFormatting.DARK_RED);

    private final String id;
    private final int minScore;
    private final int colorRgb;
    private final ChatFormatting chatColor;

    KarmaTier(String id, int minScore, int colorRgb, ChatFormatting chatColor) {
        this.id = id;
        this.minScore = minScore;
        this.colorRgb = colorRgb;
        this.chatColor = chatColor;
    }

    public String getId() {
        return id;
    }

    public int getMinScore() {
        return minScore;
    }

    public int getColorRgb() {
        return colorRgb;
    }

    public ChatFormatting getChatColor() {
        return chatColor;
    }

    public String getTranslationKey() {
        return "tier.christmassurvival." + id;
    }

    public String getNoteTranslationKey() {
        return "tier.christmassurvival." + id + ".note";
    }

    public boolean isNaughty() {
        return this == NAUGHTY || this == WAR_CRIMINAL;
    }

    public boolean isNice() {
        return this == NICE || this == SAINT;
    }

    public static KarmaTier fromScore(int score) {
        if (score >= 150) return SAINT;
        if (score >= 30) return NICE;
        if (score >= -29) return NEUTRAL;
        if (score >= -149) return NAUGHTY;
        return WAR_CRIMINAL;
    }

    public static KarmaTier byId(String id) {
        for (KarmaTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return NEUTRAL;
    }
}
