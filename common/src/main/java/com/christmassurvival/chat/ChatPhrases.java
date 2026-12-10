package com.christmassurvival.chat;

import java.util.Locale;

/**
 * Pure, case-insensitive, Latin/Cyrillic, punctuation-tolerant phrase matcher
 * for Eastern European holiday chat triggers and Ded Moroz answers.
 */
public final class ChatPhrases {
    private ChatPhrases() {}

    public static String normalize(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String lower = raw.toLowerCase(Locale.ROOT).replace('ё', 'е');
        StringBuilder sb = new StringBuilder(lower.length());
        boolean prevSpace = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'а' && c <= 'я') || (c >= '0' && c <= '9')) {
                sb.append(c);
                prevSpace = false;
            } else if (!prevSpace) {
                sb.append(' ');
                prevSpace = true;
            }
        }
        int len = sb.length();
        if (len > 0 && sb.charAt(len - 1) == ' ') {
            sb.setLength(len - 1);
        }
        return sb.toString();
    }

    public static boolean isYolochkaGori(String raw) {
        String norm = normalize(raw);
        if (norm.isEmpty()) return false;
        return containsPhrase(norm, "yolochka gori")
                || containsPhrase(norm, "elochka gori")
                || containsPhrase(norm, "yolka gori")
                || containsPhrase(norm, "елочка гори")
                || containsPhrase(norm, "елка гори");
    }

    public static boolean isDedMorozCall(String raw) {
        String norm = normalize(raw);
        if (norm.isEmpty()) return false;
        return containsPhrase(norm, "ded moroz")
                || containsPhrase(norm, "dedushka moroz")
                || containsPhrase(norm, "дед мороз")
                || containsPhrase(norm, "дедушка мороз");
    }

    public static boolean isMorozWarmAnswer(String raw) {
        String norm = normalize(raw);
        if (norm.isEmpty()) return false;
        if (isMorozColdAnswer(raw)) return false;
        return containsWordOrPrefix(norm, "warm")
                || containsWordOrPrefix(norm, "teplo")
                || containsWordOrPrefix(norm, "тепло");
    }

    public static boolean isMorozColdAnswer(String raw) {
        String norm = normalize(raw);
        if (norm.isEmpty()) return false;
        return containsPhrase(norm, "not warm")
                || containsPhrase(norm, "не тепло")
                || containsWordOrPrefix(norm, "cold")
                || containsWordOrPrefix(norm, "freezing")
                || containsWordOrPrefix(norm, "holodno")
                || containsWordOrPrefix(norm, "kholodno")
                || containsWordOrPrefix(norm, "холодно")
                || containsWordOrPrefix(norm, "мерзну")
                || containsWordOrPrefix(norm, "замерз");
    }

    private static boolean containsPhrase(String norm, String phrase) {
        if (norm.equals(phrase)) return true;
        int idx = norm.indexOf(phrase);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || norm.charAt(idx - 1) == ' ';
            int end = idx + phrase.length();
            boolean rightOk = end == norm.length() || norm.charAt(end) == ' ';
            if (leftOk && rightOk) return true;
            idx = norm.indexOf(phrase, idx + 1);
        }
        return false;
    }

    private static boolean containsWordOrPrefix(String norm, String word) {
        int idx = norm.indexOf(word);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || norm.charAt(idx - 1) == ' ';
            if (leftOk) {
                if (idx >= 4 && norm.startsWith("not ", idx - 4)) return false;
                if (idx >= 3 && norm.startsWith("не ", idx - 3)) return false;
                return true;
            }
            idx = norm.indexOf(word, idx + 1);
        }
        return false;
    }
}
