package com.christmassurvival.sports;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HockeyGoalMessageTest {
    @Test
    void scoreOrderIsIndependentOfScorerAndOwnGoal() throws IOException {
        for (var team : IceSportsTeam.values()) for (boolean own : new boolean[]{false, true}) {
            int red = team == IceSportsTeam.RED ? 1 : 0;
            int blue = 1 - red;
            var msg = SportsMatchManager.goalMessage(red, blue, team, own, "Alex", 61);
            var score = assertInstanceOf(TranslatableContents.class, msg.getContents());
            var text = assertInstanceOf(TranslatableContents.class, msg.getSiblings().getLast().getContents());
            assertArrayEquals(new Object[]{red, blue}, score.getArgs());
            assertArrayEquals(new Object[]{"Alex", 61}, text.getArgs());
            assertEquals("message.christmassurvival.hockey_" + (own ? "own_goal" : "goal"), text.getKey());
            for (String language : List.of("en_us", "ru_ru")) {
                var file = Path.of("src/main/resources/assets/christmassurvival/lang", language + ".json");
                var translations = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                String prefix = translations.get(score.getKey()).getAsString().formatted(score.getArgs());
                assertEquals(language.equals("en_us") ? "[RED " + red + " - " + blue + " BLUE]"
                        : "[КРАСНЫЕ " + red + " - " + blue + " СИНИЕ]", prefix);
                String description = translations.get(text.getKey()).getAsString().formatted(text.getArgs());
                assertTrue(description.contains("Alex") && description.contains("61"));
            }
        }
    }
}
