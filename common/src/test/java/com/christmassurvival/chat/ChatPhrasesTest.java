package com.christmassurvival.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatPhrasesTest {
    @Test
    void yolochkaGoriMatchesLatinAndCyrillicWithPunctuation() {
        assertTrue(ChatPhrases.isYolochkaGori("Yolochka, gori!"));
        assertTrue(ChatPhrases.isYolochkaGori("  Elochka... GORI!! "));
        assertTrue(ChatPhrases.isYolochkaGori("Ёлочка, гори!"));
        assertTrue(ChatPhrases.isYolochkaGori("Раз, два, три — елочка гори!!!"));
        assertFalse(ChatPhrases.isYolochkaGori("Yolochka is pretty"));
    }

    @Test
    void dedMorozMatchesBothLanguages() {
        assertTrue(ChatPhrases.isDedMorozCall("Ded Moroz!"));
        assertTrue(ChatPhrases.isDedMorozCall("Come here, Dedushka Moroz!"));
        assertTrue(ChatPhrases.isDedMorozCall("Дед Мороз, приди!"));
        assertTrue(ChatPhrases.isDedMorozCall("Дедушка Мороз!"));
        assertFalse(ChatPhrases.isDedMorozCall("Santa Claus"));
    }

    @Test
    void morozAnswersDistinguishWarmAndCold() {
        assertTrue(ChatPhrases.isMorozWarmAnswer("Warm, grandfather!"));
        assertTrue(ChatPhrases.isMorozWarmAnswer("Тепло, дедушка!"));
        assertTrue(ChatPhrases.isMorozWarmAnswer("Teplo"));
        assertFalse(ChatPhrases.isMorozWarmAnswer("Not warm at all"));
        assertFalse(ChatPhrases.isMorozWarmAnswer("Не тепло"));

        assertTrue(ChatPhrases.isMorozColdAnswer("I'm freezing!"));
        assertTrue(ChatPhrases.isMorozColdAnswer("Холодно!"));
        assertTrue(ChatPhrases.isMorozColdAnswer("Мёрзну, дедушка"));
        assertTrue(ChatPhrases.isMorozColdAnswer("Not warm"));
        assertTrue(ChatPhrases.isMorozColdAnswer("не тепло"));
    }
}
