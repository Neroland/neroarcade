package za.co.neroland.neroarcade.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

/** A cup's plate: plain short text, blank when nobody is named, and a way back to blank. */
class CupEngravingTest {

    @Test
    void textIsPlainAndShort() {
        CupEngraving cup = new CupEngraving(" \u00a7cAda\n ", "x".repeat(200));
        assertEquals("cAda", cup.name());
        assertEquals(48, cup.game().length());
        assertEquals(new CupEngraving("", cup.game()), cup.withoutName());
        assertFalse(cup.withoutName().blank());
        assertTrue(CupEngraving.BLANK.blank());
    }

    @Test
    void itRoundTripsAndAnEmptyTagIsBlank() {
        CupEngraving cup = new CupEngraving("Ada", "Paddle Duel");
        var json = CupEngraving.CODEC.encodeStart(JsonOps.INSTANCE, cup).result().orElseThrow();
        assertEquals(cup, CupEngraving.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
        assertEquals(CupEngraving.BLANK,
                CupEngraving.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).result().orElseThrow());
    }
}
