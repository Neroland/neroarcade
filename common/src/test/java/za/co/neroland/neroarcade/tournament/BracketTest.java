package za.co.neroland.neroarcade.tournament;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroarcade.TestFiles;
import za.co.neroland.neroarcade.game.CartridgeValidator;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.module.TestModules;
import za.co.neroland.neroarcade.runtime.Budgets;

/** What screens get from a tournament: the packed view, the menu's 16-bit halves, the bracket's places, the words. */
class BracketTest {

    @Test
    void theViewSurvivesPackingAndRefusesRubbish() {
        BracketView view = new BracketView(Tournament.Phase.RUNNING, Tournament.Format.KNOCKOUT, 5, 2, 3, 41, 0,
                new int[] {0, BracketView.WAITING, 1, 2});
        BracketView back = BracketView.unpack(view.pack());
        assertArrayEquals(view.pack(), back.pack());
        assertNull(BracketView.unpack(null));
        assertNull(BracketView.unpack(new int[3]));
        assertNull(BracketView.unpack(new int[] {9, 0, 0, 0, 0, 0, 0}));
        assertNull(BracketView.unpack(new int[] {0, -1, 0, 0, 0, 0, 0}));
        assertEquals(Tournament.MAX_ENTRANTS * 2, BracketView.unpack(new int[4_000]).board().length);
    }

    @Test
    void scoresCrossTheMenuInTwoShorts() {
        for (int value : new int[] {0, 1, -1, 32_767, 32_768, 65_535, 65_536, -40_000, 1_234_567, Integer.MAX_VALUE,
                BracketView.WAITING}) {
            int low = (short) TournamentDeskMenu.low(value);
            int high = (short) TournamentDeskMenu.high(value);
            assertEquals(value, TournamentDeskMenu.join(low, high));
        }
    }

    @Test
    void everyBracketCellHasItsOwnPlace() {
        for (int length : new int[] {8, 16, 32}) {
            Set<Integer> places = new HashSet<>();
            for (int cell = 1; cell < length; cell++) {
                int column = BracketLayout.column(cell, length);
                int y = BracketLayout.centreY(cell, 160);
                assertTrue(column >= 0 && column < BracketLayout.columns(length));
                assertTrue(y > 0 && y < 160);
                assertTrue(places.add(column * 1_000 + y), "cell " + cell + " of " + length);
            }
            assertEquals(BracketLayout.columns(length) / 2, BracketLayout.column(1, length), "the champion's column");
            assertEquals(length / 4, BracketLayout.rows(length));
        }
    }

    @Test
    void theRankingPutsTheUnplayedLast() {
        assertEquals(List.of(3, 1, 2, 4), new BracketView(Tournament.Phase.RUNNING, Tournament.Format.SCORE_ATTACK, 4,
                1, 0, 9, 0, new int[] {5, 5, 9, BracketView.WAITING}).ranking());
    }

    @Test
    void theGameDecidesTheFormat() throws Exception {
        TestModules.installShipped();
        assertEquals(Optional.of(Tournament.Format.SCORE_ATTACK), DeskRules.formatOf(game("serpent_garden")));
        assertEquals(Optional.of(Tournament.Format.KNOCKOUT), DeskRules.formatOf(game("paddle_duel")));
        assertEquals(Optional.empty(), DeskRules.formatOf(game("hot_seat_orbs")), "turns share one seat");
        assertEquals(Optional.empty(), DeskRules.formatOf(game("four_way_rally")), "four seats");
        assertEquals(Optional.empty(), DeskRules.formatOf(game("tandem_sweep")), "a co-op game has no loser");
        assertEquals(Optional.empty(), DeskRules.formatOf(null));
    }

    private static ResolvedGame game(String slug) throws Exception {
        return CartridgeValidator.validate(CartridgeValidator.decodeJson(TestFiles.cartridge(slug + ".json"),
                Budgets.MAX_IMPORT_JSON_BYTES));
    }

    @Test
    void everyStatusHasItsSentence() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(TestFiles.repoRoot()
                .resolve("common/src/main/resources/assets/neroarcade/lang/en_us.json"))).getAsJsonObject();
        for (DeskStatus status : DeskStatus.values()) {
            assertEquals(status, DeskStatus.of(status.ordinal()));
            assertTrue(status == DeskStatus.NONE || lang.has(status.langKey()), status.langKey());
        }
        assertEquals(DeskStatus.NONE, DeskStatus.of(99));
    }
}
