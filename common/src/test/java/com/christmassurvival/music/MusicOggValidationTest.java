package com.christmassurvival.music;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MusicOggValidationTest {

    @Test
    void allGramophoneTracksAreCleanAudioOnlyOggVorbis() throws IOException {
        Path ritualDir = Path.of("src/main/resources/assets/christmassurvival/sounds/ritual");
        for (MusicTrack track : MusicTrack.values()) {
            assertCleanVorbis(ritualDir.resolve(track.id() + ".ogg"));
        }
    }

    @Test
    void customBackgroundThemeAndRareDiscAreValid() throws IOException {
        assertCleanVorbis(Path.of("src/main/resources/assets/christmassurvival/sounds/music/christmas_survival_theme.ogg"));
        assertCleanVorbis(Path.of("src/main/resources/assets/christmassurvival/sounds/records/christmas_survival.ogg"));

        assertTrue(Files.exists(Path.of("src/main/resources/assets/christmassurvival/textures/item/music_disc_christmas_survival.png")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/christmassurvival/models/item/music_disc_christmas_survival.json")));
        Path songJson = Path.of("src/main/resources/data/christmassurvival/jukebox_song/christmas_survival.json");
        assertTrue(Files.exists(songJson));
        JsonObject song = JsonParser.parseString(Files.readString(songJson)).getAsJsonObject();
        assertEquals("christmassurvival:music_disc.christmas_survival", song.get("sound_event").getAsString());
        assertTrue(song.get("length_in_seconds").getAsDouble() > 300.0);
    }

    private static void assertCleanVorbis(Path ogg) throws IOException {
        assertTrue(Files.exists(ogg), "Missing Ogg file: " + ogg);
        byte[] headerBytes = Files.readAllBytes(ogg);
        int probeLen = Math.min(4096, headerBytes.length);
        String probe = new String(headerBytes, 0, probeLen, StandardCharsets.ISO_8859_1);
        assertTrue(probe.startsWith("OggS"), "Invalid Ogg container header in " + ogg);
        assertTrue(probe.contains("\u0001vorbis"), "Missing Vorbis audio header in " + ogg);
        assertFalse(probe.contains("theora"), "Unexpected Theora video stream in " + ogg);
    }
}
