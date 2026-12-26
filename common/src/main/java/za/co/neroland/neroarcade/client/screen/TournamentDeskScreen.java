package za.co.neroland.neroarcade.client.screen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.client.ArcadeColours;
import za.co.neroland.neroarcade.client.widget.ArcadeButton;
import za.co.neroland.neroarcade.tournament.BracketLayout;
import za.co.neroland.neroarcade.tournament.BracketView;
import za.co.neroland.neroarcade.tournament.DeskStatus;
import za.co.neroland.neroarcade.tournament.Tournament;
import za.co.neroland.neroarcade.tournament.TournamentDeskMenu;

/**
 * The Tournament Desk's screen: the game and nine prize slots on the left, the bracket (or the score table, or how it
 * works before sign-up) on the right, one row of buttons and one sentence saying what happens next. Entrants are
 * numbers; the viewer's own number is lit. CLIENT-ONLY.
 */
public class TournamentDeskScreen extends AbstractContainerScreen<TournamentDeskMenu> {

    private static final int W = TournamentDeskMenu.WIDTH;
    private static final int H = TournamentDeskMenu.HEIGHT;
    private static final int PAD = 8;
    private static final int PANEL_X = 98;
    private static final int PANEL_Y = 28;
    private static final int PANEL_W = W - PAD - PANEL_X;
    private static final int PANEL_H = 78;
    private static final int BUTTON_Y = 110;
    private static final int STATUS_Y = 127;

    private @Nullable ArcadeButton main;
    private @Nullable ArcadeButton start;
    private @Nullable ArcadeButton cancel;
    private @Nullable ArcadeButton potLess;
    private @Nullable ArcadeButton potMore;

    public TournamentDeskScreen(TournamentDeskMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
    }

    @Override
    protected void init() {
        super.init();
        main = button(PAD, BUTTON_Y, 84, "open", b -> send(menu.view() == null ? TournamentDeskMenu.BUTTON_OPEN
                : TournamentDeskMenu.BUTTON_JOIN));
        start = button(PAD + 88, BUTTON_Y, 70, "start", b -> send(TournamentDeskMenu.BUTTON_START));
        cancel = button(PAD + 162, BUTTON_Y, 70, "cancel", b -> send(TournamentDeskMenu.BUTTON_CANCEL)).danger(true);
        potLess = button(PANEL_X + PANEL_W - 34, PANEL_Y + PANEL_H - 16, 14, "less",
                b -> send(TournamentDeskMenu.BUTTON_POT_LESS));
        potMore = button(PANEL_X + PANEL_W - 17, PANEL_Y + PANEL_H - 16, 14, "more",
                b -> send(TournamentDeskMenu.BUTTON_POT_MORE));
        refresh();
    }

    private ArcadeButton button(int x, int y, int width, String name, java.util.function.Consumer<ArcadeButton> press) {
        ArcadeButton button = addRenderableWidget(new ArcadeButton(leftPos + x, topPos + y, width, 14,
                Component.translatable("neroarcade.tournament.button." + name), press));
        button.setHelp(Component.translatable("neroarcade.tournament.help." + name));
        return button;
    }

    private void send(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        if (main == null || start == null || cancel == null || potLess == null || potMore == null) {
            return;
        }
        BracketView view = menu.view();
        boolean signUp = view != null && view.phase() == Tournament.Phase.SIGN_UP;
        boolean mine = menu.mine() > 0;
        String name = view == null ? "open" : mine ? "leave" : "join";
        main.setMessage(Component.translatable("neroarcade.tournament.button." + name));
        main.setHelp(Component.translatable("neroarcade.tournament.help." + name));
        if (view == null) {
            able(main, menu.hasCartridge() && !menu.locked(), DeskStatus.NO_CARTRIDGE.langKey());
        } else if (view.phase() == Tournament.Phase.DONE) {
            main.disable(Component.translatable("neroarcade.tournament.why.done"));
        } else if (signUp) {
            able(main, mine || view.entrants() < Tournament.MAX_ENTRANTS, DeskStatus.FULL.langKey());
        } else {
            able(main, mine, "neroarcade.tournament.why.started");
        }
        if (!signUp) {
            start.disable(Component.translatable("neroarcade.tournament.why.no_sign_up"));
        } else if (!menu.manages()) {
            start.disable(Component.translatable(DeskStatus.NOT_ORGANISER.langKey()));
        } else {
            able(start, view.entrants() >= menu.minimum(), DeskStatus.TOO_FEW.langKey());
        }
        if (view == null || view.phase() == Tournament.Phase.DONE) {
            cancel.disable(Component.translatable("neroarcade.tournament.why.nothing_on"));
        } else {
            able(cancel, menu.manages(), DeskStatus.NOT_ORGANISER.langKey());
        }
        boolean pot = view == null && menu.potAllowed();
        //? if >=26.4 {
        potLess.setVisible(pot);
        potMore.setVisible(pot);
        //?} else {
        /*potLess.visible = pot;
        potMore.visible = pot;
        *///?}
    }

    private static void able(ArcadeButton button, boolean can, String whyNot) {
        if (can) {
            button.enable();
        } else {
            button.disable(Component.translatable(whyNot));
        }
    }

    //? if >=26.4 {
    @Override
    public void extractContents(GuiGraphicsExtractor g) {
    //?} else {
    /*@Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    *///?}
        int x = leftPos;
        int y = topPos;
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, ArcadeColours.EDGE);
        g.fill(x, y, x + W, y + H, ArcadeColours.INNER);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, ArcadeColours.PANEL);
        g.text(font, title, x + PAD, y + 6, ArcadeColours.TITLE, false);
        g.text(font, Component.translatable("neroarcade.tournament.subtitle"), x + PAD, y + 17, ArcadeColours.SUBTLE,
                false);
        for (Slot slot : menu.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, ArcadeColours.BUTTON_EDGE);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, ArcadeColours.SLOT_FRAME);
        }
        g.text(font, Component.translatable("neroarcade.tournament.game"), x + TournamentDeskMenu.CARTRIDGE_X + 21,
                y + TournamentDeskMenu.CARTRIDGE_Y + 4, ArcadeColours.AMBER_TEXT, false);
        int[] medals = {ArcadeColours.AMBER_TEXT, ArcadeColours.TITLE, 0xFFD08A5A};
        for (int place = 0; place < 3; place++) {
            g.text(font, Component.translatable("neroarcade.tournament.place." + (place + 1)), x + PAD,
                    y + TournamentDeskMenu.PRIZE_Y + 5 + place * 18, medals[place], false);
        }
        int px = x + PANEL_X;
        int py = y + PANEL_Y;
        g.fill(px, py, px + PANEL_W, py + PANEL_H, ArcadeColours.EDGE);
        g.fill(px + 1, py + 1, px + PANEL_W - 1, py + PANEL_H - 1, ArcadeColours.INNER);
        BracketView view = menu.view();
        if (view == null) {
            drawRules(g, px + 5, py + 5);
        } else if (view.phase() == Tournament.Phase.SIGN_UP) {
            drawSignUp(g, view, px, py);
        } else if (view.format() == Tournament.Format.KNOCKOUT) {
            drawBracket(g, view, px + 3, py + 3, PANEL_W - 6, PANEL_H - 6);
        } else {
            drawScores(g, view, px + 5, py + 4);
        }
        //? if >=26.4 {
        super.extractContents(g);
        //?} else {
        /*super.extractContents(g, mouseX, mouseY, partialTick);
        *///?}
        DeskStatus status = menu.status();
        boolean told = status != DeskStatus.NONE;
        List<FormattedCharSequence> lines = font.split(told ? Component.translatable(status.langKey()) : nextStep(view),
                W - 2 * PAD);
        for (int i = 0; i < lines.size() && i < 2; i++) {
            g.text(font, lines.get(i), x + PAD, y + STATUS_Y + i * 10,
                    told ? ArcadeColours.DENY_TEXT : ArcadeColours.CYAN_TEXT, false);
        }
    }

    private void drawRules(GuiGraphicsExtractor g, int x, int y) {
        boolean pot = menu.potAllowed();
        List<FormattedCharSequence> lines = font.split(Component.translatable("neroarcade.tournament.rules"),
                PANEL_W - 10);
        for (int i = 0; i < lines.size() && i < (pot ? 5 : 7); i++) {
            g.text(font, lines.get(i), x, y + i * 10, ArcadeColours.SUBTLE, false);
        }
        if (pot) {
            g.text(font, Component.translatable("neroarcade.tournament.pot", menu.pot()), x, y + PANEL_H - 18,
                    ArcadeColours.AMBER_TEXT, false);
        }
    }

    /** One box for each place in the field, filled as players sign up. */
    private void drawSignUp(GuiGraphicsExtractor g, BracketView view, int x, int y) {
        centred(g, Component.translatable("neroarcade.tournament.signed_up", view.entrants(), Tournament.MAX_ENTRANTS),
                x, y + 7, ArcadeColours.TITLE);
        for (int i = 0; i < Tournament.MAX_ENTRANTS; i++) {
            int bx = x + (PANEL_W - 8 * 16 + 2) / 2 + i % 8 * 16;
            int by = y + 22 + i / 8 * 16;
            number(g, bx, by, 14, i < view.entrants() ? i + 1 : 0, i < view.entrants());
        }
        centred(g, Component.translatable("neroarcade.tournament.closes", clock(view.secondsLeft())), x, y + 61,
                ArcadeColours.CYAN_TEXT);
    }

    private void drawBracket(GuiGraphicsExtractor g, BracketView view, int x, int y, int w, int h) {
        int[] board = view.board();
        if (board.length < 4) {
            return;
        }
        int columns = BracketLayout.columns(board.length);
        int step = w / columns;
        int box = Math.min(14, step - 1);
        int left = x + (w - step * columns) / 2;
        for (int cell = 2; cell < board.length; cell++) {
            int cx = left + BracketLayout.column(cell, board.length) * step + step / 2;
            int cy = y + BracketLayout.centreY(cell, h);
            int parent = cell / 2;
            int ox = left + BracketLayout.column(parent, board.length) * step + step / 2;
            int oy = y + BracketLayout.centreY(parent, h);
            g.fill(cx, Math.min(cy, oy), cx + 1, Math.max(cy, oy) + 1, ArcadeColours.BUTTON_EDGE);
            g.fill(Math.min(cx, ox), oy, Math.max(cx, ox) + 1, oy + 1, ArcadeColours.BUTTON_EDGE);
        }
        for (int cell = 1; cell < board.length; cell++) {
            if (board[cell] == 0) {
                continue; // a bye
            }
            int cx = left + BracketLayout.column(cell, board.length) * step + step / 2;
            int cy = y + BracketLayout.centreY(cell, h);
            boolean known = board[cell] != BracketView.WAITING;
            if (cell == 1) {
                g.fill(cx - box / 2 - 2, cy - 7, cx - box / 2 + box + 2, cy + 7, ArcadeColours.AMBER_TEXT);
            }
            number(g, cx - box / 2, cy - 5, box, known ? board[cell] : 0, known);
        }
    }

    /** A box with an entrant's number; the viewer's is cyan, called entrants amber. */
    private void number(GuiGraphicsExtractor g, int x, int y, int w, int number, boolean known) {
        BracketView view = menu.view();
        boolean mine = known && number == menu.mine();
        boolean called = known && view != null && (number == view.first() || number == view.second());
        int edge = mine ? ArcadeColours.CYAN_TEXT : called ? ArcadeColours.AMBER_TEXT : ArcadeColours.BUTTON_EDGE;
        g.fill(x, y, x + w, y + 10, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + 9, known ? ArcadeColours.BUTTON_BODY : ArcadeColours.INNER);
        if (known) {
            String text = Integer.toString(number);
            g.text(font, text, x + (w - font.width(text) + 1) / 2, y + 1,
                    mine ? ArcadeColours.CYAN_TEXT : called ? ArcadeColours.AMBER_TEXT : ArcadeColours.TITLE, false);
        }
    }

    private void drawScores(GuiGraphicsExtractor g, BracketView view, int x, int y) {
        int[] board = view.board();
        List<Integer> order = view.ranking();
        for (int i = 0; i < order.size() && i < 16; i++) {
            int entrant = order.get(i);
            int score = board[entrant - 1];
            int cx = x + i / 8 * (PANEL_W / 2 - 2);
            int cy = y + i % 8 * 9;
            int colour = entrant == menu.mine() ? ArcadeColours.CYAN_TEXT
                    : entrant == view.first() ? ArcadeColours.AMBER_TEXT : ArcadeColours.TITLE;
            g.text(font, "#" + entrant, cx, cy, colour, false);
            String text = score == BracketView.WAITING ? "-" : Integer.toString(score);
            g.text(font, text, cx + PANEL_W / 2 - 12 - font.width(text), cy, colour, false);
        }
    }

    private void centred(GuiGraphicsExtractor g, Component text, int panelX, int y, int colour) {
        g.text(font, text, panelX + (PANEL_W - font.width(text)) / 2, y, colour, false);
    }

    private static String clock(int seconds) {
        int safe = Math.max(0, seconds);
        return safe / 60 + ":" + (safe % 60 < 10 ? "0" : "") + safe % 60;
    }

    /** The sentence under the buttons when nothing went wrong. */
    private Component nextStep(@Nullable BracketView view) {
        String key = "neroarcade.tournament.next.";
        if (view == null) {
            return Component.translatable(key + (menu.hasCartridge() ? "open" : "cartridge"));
        }
        int mine = menu.mine();
        if (view.phase() == Tournament.Phase.SIGN_UP) {
            return Component.translatable(key + (mine > 0 ? "signed_up" : "sign_up"), mine);
        }
        if (view.phase() == Tournament.Phase.DONE) {
            return view.champion() == 0 ? Component.translatable(key + "no_winner")
                    : Component.translatable(key + (view.champion() == mine ? "you_won" : "won"), view.champion());
        }
        String clock = clock(view.secondsLeft());
        if (mine > 0 && (mine == view.first() || mine == view.second())) {
            return Component.translatable(key + "your_turn", clock);
        }
        return view.second() > 0 ? Component.translatable(key + "match", view.first(), view.second(), clock)
                : Component.translatable(key + "run", view.first(), clock);
    }

    /** Draws nothing: the captions already say what every slot is. */
    //? if >=26.4 {
    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
    //?} else {
    /*@Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    *///?}
    }
}
