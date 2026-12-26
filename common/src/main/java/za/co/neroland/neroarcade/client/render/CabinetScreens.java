package za.co.neroland.neroarcade.client.render;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroarcade.NeroArcadeCommon;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;
import za.co.neroland.neroarcade.block.CabinetStatus;
import za.co.neroland.neroarcade.bus.HoloProjectorBlockEntity;
import za.co.neroland.neroarcade.bus.MarqueeScreenBlockEntity;
import za.co.neroland.neroarcade.cabinet.ArcadeCabinetBlockEntity;
import za.co.neroland.neroarcade.cabinet.BusPhase;
import za.co.neroland.neroarcade.cabinet.BusRole;
import za.co.neroland.neroarcade.cabinet.CabinetClientInfo;
import za.co.neroland.neroarcade.cabinet.HotSeat;
import za.co.neroland.neroarcade.client.ArcadeClientConfig;
import za.co.neroland.neroarcade.client.board.ClientBoards;
import za.co.neroland.neroarcade.client.match.ClientMatch;
import za.co.neroland.neroarcade.client.match.ClientMatches;
import za.co.neroland.neroarcade.bench.GameBenchBlockEntity;
import za.co.neroland.neroarcade.client.bench.BenchPreview;
import za.co.neroland.neroarcade.client.screen.AttractPlayer;
import za.co.neroland.neroarcade.exchange.ArcadeExchangeBlockEntity;
import za.co.neroland.neroarcade.exchange.KioskBoard;
import za.co.neroland.neroarcade.client.screen.EntityPositions;
import za.co.neroland.neroarcade.client.screen.ScreenRenderer;
import za.co.neroland.neroarcade.client.screen.ScreenStatus;
import za.co.neroland.neroarcade.client.screen.SpriteMap;
import za.co.neroland.neroarcade.client.screen.ThemePalettes;
import za.co.neroland.neroarcade.game.CartridgeValidator;
import za.co.neroland.neroarcade.game.GameDef;
import za.co.neroland.neroarcade.game.ResolvedGame;
import za.co.neroland.neroarcade.game.ValidationError;
import za.co.neroland.neroarcade.network.MatchPhasePayload;
import za.co.neroland.neroarcade.runtime.ArcadeRuntime;
import za.co.neroland.neroarcade.runtime.MatchResult;
import za.co.neroland.neroarcade.runtime.MatchState;
import za.co.neroland.neroarcade.tournament.BracketView;
import za.co.neroland.neroarcade.tournament.TournamentDeskBlockEntity;

/**
 * What each cabinet's screen shows and the pool of textures that show it. Decided per cabinet from its block state
 * (the server's status mirror), its synced cartridge view and the client's mirror of its match:
 *
 * <ul>
 *   <li>no cartridge: "NO CARTRIDGE"; {@code locked}: "UNREADABLE HERE" + the reason; {@code no_power}: "NO POWER"
 *       (blinking); {@code linked}: "LINKED — WAITING";</li>
 *   <li>{@code ready} = a readable cartridge and no match: the attract loop, drawn client-locally from the synced
 *       {@code GameDef} whether or not the server host is awake (004 A3 — sleep governs simulation, not the title
 *       card); {@code playing}: the latest snapshot, interpolated, with
 *       the seated player's own pawn predicted, plus the countdown digit, the result banner or "NO POWER" when
 *       paused.</li>
 * </ul>
 *
 * Each screen is redrawn at most once per client tick and re-uploaded only when its pixels change. At most
 * {@link TextureLru#DEFAULT_CAP} screens hold a texture; the rest draw nothing until a slot frees; Holo-Arenas
 * have {@link RenderPlan#ARENA_TEXTURES} of their own. Render thread only. CLIENT-ONLY.
 */
public final class CabinetScreens {

    private static final Pool SCREENS = new Pool("cabinet_screen_", TextureLru.DEFAULT_CAP);
    /** The arenas' own few textures, so a hall full of cabinets never leaves an arena without its floor. */
    private static final Pool ARENAS = new Pool("arena_", RenderPlan.ARENA_TEXTURES);
    private static final Map<Long, GameCache> GAMES = new HashMap<>();
    /** Node → the host it last mirrored (for the 5 s "ABANDONED" frame after the host is gone). */
    private static final Map<Long, Long> LAST_HOST = new HashMap<>();
    /** How long a node keeps an abandoned match's results frame (003 §3.5: 5 s). */
    public static final int ABANDONED_TICKS = 100;
    private static @Nullable ScreenRenderer renderer;

    /** A fixed number of dynamic textures and what each one last showed. */
    private static final class Pool {
        final String name;
        final TextureLru lru;
        final ScreenTexture[] textures;
        final long[] drawnAt;
        final long[] drawnFor;

        Pool(String name, int cap) {
            this.name = name;
            lru = new TextureLru(cap);
            textures = new ScreenTexture[cap];
            drawnAt = new long[cap];
            drawnFor = new long[cap];
        }

        void releaseIdle(long now) {
            lru.releaseIdle(now, TextureLru.IDLE_TICKS, slot -> {
                if (textures[slot] != null) {
                    textures[slot].invalidate();
                }
            });
        }

        void clear() {
            lru.clear();
            for (int i = 0; i < textures.length; i++) {
                if (textures[i] != null) {
                    textures[i].close();
                    textures[i] = null;
                }
            }
        }
    }

    /** A cabinet's synced cartridge, resolved once: the game (null if unreadable here) and an attract arena. */
    private record GameCache(CabinetClientInfo info, @Nullable ResolvedGame game, @Nullable MatchState arena,
            SpriteMap map) {
    }

    private CabinetScreens() {
    }

    /** The resolved game of a cabinet's synced cartridge (for the seated player's prediction), or null. */
    public static @Nullable ResolvedGame gameOf(ArcadeCabinetBlockEntity be) {
        return cache(be).game();
    }

    /**
     * The texture showing this cabinet's screen this frame, drawing and uploading it if this tick has not yet;
     * null = draw nothing.
     */
    public static @Nullable Identifier prepare(ArcadeCabinetBlockEntity be, long now) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(ArcadeBlockProperties.STATUS)) {
            return null;
        }
        CabinetStatus status = state.getValue(ArcadeBlockProperties.STATUS);
        boolean cartridge = state.getValue(ArcadeBlockProperties.CARTRIDGE);
        long key = be.getBlockPos().asLong();
        ArcadeCabinetBlockEntity shows = shownCabinet(be);
        GameCache game = cache(shows);
        return draw(key, now, game.map().theme(), r -> draw(r, be, shows, status, cartridge, game, (int) now));
    }

    /**
     * The cabinet whose game this one shows: itself, or — for a Link Bus node — the host it mirrors (003 §3.2:
     * nodes draw the host's frames verbatim).
     */
    static ArcadeCabinetBlockEntity shownCabinet(ArcadeCabinetBlockEntity be) {
        BlockPos host = be.clientRole() == BusRole.NODE ? be.clientDisplayOf() : null;
        if (host != null && be.getLevel() != null && be.getLevel().isLoaded(host)
                && be.getLevel().getBlockEntity(host) instanceof ArcadeCabinetBlockEntity h) {
            LAST_HOST.put(be.getBlockPos().asLong(), host.asLong());
            return h;
        }
        return be;
    }

    /** Takes (or keeps) {@code key}'s texture slot and redraws it once per client tick; null = no slot free. */
    private static @Nullable Identifier draw(long key, long now, ThemePalettes.Theme theme,
            java.util.function.Consumer<ScreenRenderer> painter) {
        return draw(SCREENS, key, now, theme, painter, 1, false);
    }

    /** As above, repainting at most every {@code every} ticks once the texture holds this screen. */
    private static @Nullable Identifier draw(long key, long now, ThemePalettes.Theme theme,
            java.util.function.Consumer<ScreenRenderer> painter, int every) {
        return draw(SCREENS, key, now, theme, painter, every, false);
    }

    /** As above, in {@code pool}; {@code cutout} leaves the picture's palette index 0 transparent. */
    private static @Nullable Identifier draw(Pool pool, long key, long now, ThemePalettes.Theme theme,
            java.util.function.Consumer<ScreenRenderer> painter, int every, boolean cutout) {
        int slot = pool.lru.acquire(key, now);
        if (slot < 0) {
            return null;
        }
        ScreenTexture texture = pool.textures[slot];
        if (texture == null) {
            texture = new ScreenTexture(Identifier.fromNamespaceAndPath(NeroArcadeCommon.MOD_ID,
                    "dynamic/" + pool.name + slot));
            pool.textures[slot] = texture;
        }
        boolean due = pool.drawnAt[slot] != now && (every <= 1 || Math.floorMod(now, every) == 0);
        if (due || pool.drawnFor[slot] != key || !texture.ready()) {
            pool.drawnAt[slot] = now;
            pool.drawnFor[slot] = key;
            ScreenRenderer r = renderer(theme);
            painter.accept(r);
            texture.upload(r, theme, ArcadeClientConfig.scanlines(), cutout);
        }
        return texture.ready() ? texture.id() : null;
    }

    // --- the bench holo-table preview (004 §4.2) and the Exchange listing screen (004 §4.5) -------------

    /** Salts that keep the bench preview and kiosk screens apart from a cabinet at the same position. */
    private static final long BENCH_KEY = 0x0BE7_0000_0000_0000L;
    private static final long KIOSK_KEY = 0x0C51_0000_0000_0000L;
    /** The holo preview repaints at 8 Hz (every third client tick, rounded). */
    public static final int BENCH_REPAINT_TICKS = 3;
    private static final Map<Long, Holo> HOLOS = new HashMap<>();

    /** One bench's floating preview: the synced draft, its headless demo and when it was last drawn. */
    private static final class Holo {
        final GameDef def;
        final BenchPreview preview = new BenchPreview();
        long lastUsed;

        Holo(GameDef def) {
            this.def = def;
            preview.setGame(resolve(def));
        }
    }

    /** The bench holo-table's preview texture while a player edits, or null (no draft, no slot free). */
    public static @Nullable Identifier prepareBench(GameBenchBlockEntity bench, long now) {
        GameDef def = bench.clientPreview();
        if (def == null) {
            return null;
        }
        long key = bench.getBlockPos().asLong();
        Holo holo = HOLOS.get(key);
        if (holo == null || !holo.def.equals(def)) {
            holo = new Holo(def);
            HOLOS.put(key, holo);
        }
        holo.lastUsed = now;
        MatchState state = holo.preview.state();
        if (state == null) {
            return null;
        }
        SpriteMap map = holo.preview.spriteMap();
        return draw(key ^ BENCH_KEY, now, map.theme(),
                r -> r.drawMatch(state, map, EntityPositions.AUTHORITATIVE, (int) now), BENCH_REPAINT_TICKS);
    }

    /** The kiosk's listing screen texture (titles and hearts, rolling), or null when no slot is free. */
    public static @Nullable Identifier prepareKiosk(ArcadeExchangeBlockEntity kiosk, long now) {
        // the rows are built inside the painter, which runs at most every tenth tick — not every frame
        return draw(kiosk.getBlockPos().asLong() ^ KIOSK_KEY, now, ThemePalettes.Theme.NEON_VOID, r -> {
            List<ClientBoards.Line> rows = new java.util.ArrayList<>();
            for (KioskBoard.Line line : kiosk.clientBoard()) {
                rows.add(new ClientBoards.Line(line.title(), Integer.toString(line.hearts())));
            }
            r.drawListings(rows, (int) now);
        }, 10);
    }

    // --- the Tournament Desk and the Holo-Arena ----------------------------------------------------------

    private static final long DESK_KEY = 0x0DE5_0000_0000_0000L;
    private static final long ARENA_KEY = 0x0A2E_0000_0000_0000L;
    private static final long FIGURES_KEY = 0x0F16_0000_0000_0000L;

    /** A desk's own screen: its bracket, or the title card while no tournament is on. Null = no slot free. */
    public static @Nullable Identifier prepareDesk(TournamentDeskBlockEntity desk, long now) {
        BracketView view = desk.view();
        return draw(desk.getBlockPos().asLong() ^ DESK_KEY, now, ThemePalettes.Theme.NEON_VOID, r -> {
            if (view == null) {
                r.drawDeskIdle((int) now);
            } else {
                r.drawBracket(view, (int) now);
            }
        }, 10);
    }

    /**
     * What an arena shows: the live match of its host, else the cartridge's attract run, else its empty board. Null
     * without a readable game.
     */
    public static ArenaGeometry.@Nullable Scene arenaScene(HoloProjectorBlockEntity projector) {
        BlockPos host = projector.clientDisplayOf();
        if (host == null || projector.getLevel() == null || !projector.getLevel().isLoaded(host)
                || !(projector.getLevel().getBlockEntity(host) instanceof ArcadeCabinetBlockEntity hostBe)) {
            return null;
        }
        GameCache game = cache(hostBe);
        if (game.game() == null) {
            return null;
        }
        ClientMatch match = ClientMatches.get(host);
        if (match != null && match.latest() != null && match.busPhase() != BusPhase.IDLE
                && match.busPhase() != BusPhase.LOBBY) {
            return new ArenaGeometry.Scene(match.latest(), match.spriteMap(),
                    match.positions(ClientMatches.now() << 8), match.walking() ? match.mySeat() : -1);
        }
        AttractPlayer demo = replayOf(game);
        if (demo != null && demo.showsMatch()) {
            return new ArenaGeometry.Scene(demo.state(), game.map(), EntityPositions.AUTHORITATIVE, -1);
        }
        return game.arena() == null ? null
                : new ArenaGeometry.Scene(game.arena(), game.map(), EntityPositions.AUTHORITATIVE, -1);
    }

    /** The arena's floor: the board alone while its figures stand on it, else the whole match lying flat. */
    public static @Nullable Identifier prepareArenaFloor(HoloProjectorBlockEntity projector,
            ArenaGeometry.Scene scene, boolean standing, long now) {
        return draw(ARENAS, projector.getBlockPos().asLong() ^ ARENA_KEY, now, scene.map().theme(), r -> {
            if (standing) {
                r.drawArenaFloor(scene.state(), scene.positions());
            } else {
                r.drawMatch(scene.state(), scene.map(), scene.positions(), (int) now);
            }
        }, 1, false);
    }

    /** The figure sprites of a theme and pawn, shared by every arena that uses them. */
    public static @Nullable Identifier prepareFigures(SpriteMap map, long now) {
        return draw(ARENAS, FIGURES_KEY ^ map.theme().ordinal() * 256L + map.pawnSprite(), now, map.theme(),
                r -> r.drawFigureAtlas(map), 40, true);
    }

    /** The bracket on the marquee's bus, or null when its desk has no tournament. */
    private static @Nullable BracketView marqueeBracket(MarqueeScreenBlockEntity marquee) {
        BlockPos desk = marquee.clientDeskPos();
        return desk != null && marquee.getLevel() != null && marquee.getLevel().isLoaded(desk)
                && marquee.getLevel().getBlockEntity(desk) instanceof TournamentDeskBlockEntity be ? be.view() : null;
    }

    // --- marquee (003 §5, 004 §4.6) --------------------------------------------------------------------

    /** Salt for the marquee's second (score strip) slot key. */
    private static final long STRIP_KEY = 0x5A17_0000_0000_0000L;

    /** The live match a marquee mirrors (countdown, play or results), or null when its host is idle. */
    public static @Nullable ClientMatch marqueeMatch(MarqueeScreenBlockEntity marquee) {
        BlockPos host = marquee.clientDisplayOf();
        if (host == null) {
            return null;
        }
        ClientMatch match = ClientMatches.get(host);
        if (match == null || match.latest() == null) {
            return null;
        }
        BusPhase phase = match.busPhase();
        return phase == BusPhase.COUNTDOWN || phase == BusPhase.PLAYING || phase == BusPhase.RESULTS ? match : null;
    }

    /**
     * The marquee's main square: the host's own screen texture while a match is on (shared, not redrawn), else
     * the rolling top ten of the host's cartridge. Null = no bus / no host (the BER shows the static card).
     */
    public static @Nullable Identifier prepareMarquee(MarqueeScreenBlockEntity marquee, long now) {
        BlockPos host = marquee.clientDisplayOf();
        if (host == null || marquee.getLevel() == null || !marquee.getLevel().isLoaded(host)
                || !(marquee.getLevel().getBlockEntity(host) instanceof ArcadeCabinetBlockEntity hostBe)) {
            return null;
        }
        if (marqueeMatch(marquee) != null) {
            return prepare(hostBe, now);
        }
        BracketView bracket = marqueeBracket(marquee);
        if (bracket != null) {
            return draw(marquee.getBlockPos().asLong(), now, ThemePalettes.Theme.NEON_VOID,
                    r -> r.drawBracket(bracket, (int) now)); // between a tournament's matches
        }
        GameCache game = cache(hostBe);
        AttractPlayer demo = replayOf(game);
        if (demo != null && demo.showsMatch()) {
            return prepare(hostBe, now); // an idle host playing its attract replay: the marquee shows it mid-match
        }
        String boardKey = game.info().def().map(GameDef::id).orElse(""); // boards are per cartridge id
        List<ClientBoards.Line> rows = ClientBoards.lines(ClientBoards.get(boardKey));
        return draw(marquee.getBlockPos().asLong(), now, game.map().theme(),
                r -> r.drawBoard("TOP 10", rows, (int) now));
    }

    /** The marquee's score strip (mode, timer, one line per seat) while a match is on; null otherwise. */
    public static @Nullable Identifier prepareStrip(MarqueeScreenBlockEntity marquee, long now) {
        ClientMatch match = marqueeMatch(marquee);
        if (match == null || match.latest() == null) {
            return prepareDemoStrip(marquee, now);
        }
        MatchState state = match.latest();
        ResolvedGame game = match.game();
        String mode = modeWord(game);
        String timer = state.timerTicks() <= 0 ? "" : clock(state.timerTicks());
        int[] scores = new int[Math.min(4, state.seatCount())];
        for (int s = 0; s < scores.length; s++) {
            scores[s] = state.score(s);
        }
        ThemePalettes.Theme theme = match.spriteMap().theme();
        return draw(marquee.getBlockPos().asLong() ^ STRIP_KEY, now, theme,
                r -> r.drawScoreStrip(mode, timer, scores, -1));
    }

    /** The score strip of the host's attract replay while it shows the match, else null. */
    private static @Nullable Identifier prepareDemoStrip(MarqueeScreenBlockEntity marquee, long now) {
        BlockPos host = marquee.clientDisplayOf();
        if (host == null || marquee.getLevel() == null || !marquee.getLevel().isLoaded(host)
                || marqueeBracket(marquee) != null
                || !(marquee.getLevel().getBlockEntity(host) instanceof ArcadeCabinetBlockEntity hostBe)) {
            return null;
        }
        GameCache game = cache(hostBe);
        AttractPlayer demo = replayOf(game);
        if (demo == null || !demo.showsMatch()) {
            return null;
        }
        MatchState state = demo.state();
        String timer = state.timerTicks() <= 0 ? "" : clock(state.timerTicks());
        int[] scores = new int[Math.min(4, state.seatCount())];
        for (int s = 0; s < scores.length; s++) {
            scores[s] = state.score(s);
        }
        String mode = modeWord(game.game());
        return draw(marquee.getBlockPos().asLong() ^ STRIP_KEY, now, game.map().theme(),
                r -> r.drawScoreStrip(mode, timer, scores, -1));
    }

    /** The marquee's mode word (pixel font, at most 4 characters). */
    static String modeWord(@Nullable ResolvedGame game) {
        if (game == null || game.seats() <= 1) {
            return "SOLO";
        }
        if (HotSeat.is(game)) {
            return "TURN";
        }
        return game.multiplayer().sharesLives(game.multiplayerProps()) ? "COOP" : "VS";
    }

    static String clock(int ticks) {
        int seconds = Math.max(0, (ticks + 19) / 20);
        return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
    }

    /** A shared renderer switched to the theme's sheets. */
    static ScreenRenderer renderer(ThemePalettes.Theme theme) {
        ScreenRenderer r = renderer;
        if (r == null) {
            r = new ScreenRenderer(ScreenAssets.sheets(theme), ScreenAssets.font());
            renderer = r;
        } else if (r.sheets().theme() != theme) {
            r.use(ScreenAssets.sheets(theme), ScreenAssets.font());
        }
        return r;
    }

    private static void draw(ScreenRenderer r, ArcadeCabinetBlockEntity be, ArcadeCabinetBlockEntity shows,
            CabinetStatus status, boolean cartridge, GameCache game, int ticks) {
        BusRole role = be.clientRole();
        switch (role) {
            case CONFLICT -> {
                r.drawStatus(ScreenStatus.LINKED_CONFLICT, "", ticks);
                return;
            }
            case FULL -> {
                r.drawStatus(ScreenStatus.BUS_FULL, "", ticks);
                return;
            }
            case NODE_NO_HOST -> {
                if (!drawAbandoned(r, be, ticks)) {
                    r.drawStatus(ScreenStatus.LINKED_WAITING, "", ticks);
                }
                return;
            }
            default -> {
            }
        }
        boolean node = shows != be;
        if (!cartridge && !node) {
            if (role == BusRole.NODE || !drawAbandoned(r, be, ticks)) {
                r.drawStatus(role == BusRole.NODE ? ScreenStatus.LINKED_WAITING : ScreenStatus.NO_CARTRIDGE, "", ticks);
            }
            return;
        }
        switch (status) {
            case LOCKED -> r.drawStatus(ScreenStatus.UNREADABLE, reason(game.info().errorCode()), ticks);
            case NO_POWER -> r.drawStatus(ScreenStatus.NO_POWER, "", ticks);
            case LINKED -> {
                if (!drawAbandoned(r, be, ticks)) {
                    r.drawStatus(ScreenStatus.LINKED_WAITING, "", ticks);
                }
            }
            case PLAYING -> {
                ClientMatch match = ClientMatches.get(shows.getBlockPos());
                if (match != null && match.latest() != null) {
                    drawMatch(r, match, ticks);
                } else {
                    drawAttract(r, game, ticks);
                }
            }
            default -> drawAttract(r, game, ticks);
        }
    }

    /**
     * The attract loop: the cartridge's shipped attract replay when it has one (the gallery's cartridges and every
     * copy of them, 008b Q8), else the title card, a pawn walking a square on the game's own arena and the scores.
     */
    private static void drawAttract(ScreenRenderer r, GameCache game, int ticks) {
        AttractPlayer player = replayOf(game);
        if (player == null) {
            r.drawAttract(game.info().title(), game.arena(), game.map(), ticks, scores(game));
            return;
        }
        switch (player.phase()) {
            case TITLE -> r.drawAttract(game.info().title(), null, game.map(), player.ticksInPhase(), scores(game));
            case PLAY -> r.drawMatch(player.state(), game.map(), EntityPositions.AUTHORITATIVE, ticks);
            case HOLD -> {
                r.drawMatch(player.state(), game.map(), EntityPositions.AUTHORITATIVE, ticks);
                r.drawBanner("GAME OVER", "", 15);
            }
            case SCORES -> r.drawAttract(game.info().title(), null, game.map(),
                    ScreenRenderer.ATTRACT_TICKS - AttractPlayer.SCORES_TICKS + player.ticksInPhase(), scores(game));
        }
    }

    /** The running shipped replay of a cabinet's readable cartridge, or null. */
    private static @Nullable AttractPlayer replayOf(GameCache game) {
        if (game.game() == null) {
            return null;
        }
        return AttractReplays.player(game.info().def().map(GameDef::id).orElse(""), ClientMatches.now());
    }

    /** The host cartridge's board rows, if this client has been sent them. */
    private static List<ClientBoards.Line> scores(GameCache game) {
        String boardKey = game.info().def().map(GameDef::id).orElse(""); // boards are per cartridge id
        return ClientBoards.lines(ClientBoards.get(boardKey));
    }

    /**
     * A node whose host just went away keeps the "MATCH ABANDONED" results frame for {@value #ABANDONED_TICKS}
     * ticks (003 §3.5) before it shows "LINKED — WAITING".
     */
    private static boolean drawAbandoned(ScreenRenderer r, ArcadeCabinetBlockEntity be, int ticks) {
        Long host = LAST_HOST.get(be.getBlockPos().asLong());
        if (host == null) {
            return false;
        }
        ClientMatch match = ClientMatches.get(BlockPos.of(host));
        MatchPhasePayload phase = match == null ? null : match.phase();
        if (match == null || phase == null || phase.phase() != BusPhase.RESULTS
                || phase.outcome() != MatchResult.Outcome.ABANDONED.ordinal()
                || ClientMatches.now() - match.phaseSince() > ABANDONED_TICKS || match.latest() == null) {
            return false;
        }
        drawMatch(r, match, ticks);
        return true;
    }

    /** A live match frame with its phase overlay; used by the cabinet and the bench test play. */
    public static void drawMatch(ScreenRenderer r, ClientMatch match, int ticks) {
        MatchState state = match.latest();
        if (state == null) {
            return;
        }
        r.drawMatch(state, match.spriteMap(), match.positions(ClientMatches.now() << 8), ticks);
        MatchPhasePayload phase = match.phase();
        if (phase == null) {
            return;
        }
        if (phase.phase() == BusPhase.COUNTDOWN) {
            r.drawCountdown(Math.max(1, phase.ticksLeftInPhase()));
        } else if (phase.phase() == BusPhase.RESULTS) {
            r.drawBanner(outcomeWord(phase.outcome()), "SCORE " + score(phase, state, match.mySeat()),
                    phase.outcome() == MatchResult.Outcome.WIN.ordinal() ? 11 : 15);
        } else if (phase.paused()) {
            if ((ticks / 20) % 2 == 0) {
                r.drawBanner("NO POWER", "", 15);
            }
        }
    }

    private static int score(MatchPhasePayload phase, MatchState state, int seat) {
        int s = Math.max(0, seat);
        int[] scores = phase.scores();
        if (s < scores.length) {
            return scores[s];
        }
        return s < state.seatCount() ? state.score(s) : 0;
    }

    /** The pixel screen's outcome word (bitmap font, upper case, at most 10 characters). */
    static String outcomeWord(int outcome) {
        if (outcome == MatchResult.Outcome.WIN.ordinal()) {
            return "YOU WIN";
        }
        if (outcome == MatchResult.Outcome.DRAW.ordinal()) {
            return "DRAW";
        }
        if (outcome == MatchResult.Outcome.ABANDONED.ordinal()) {
            return "ABANDONED";
        }
        return "GAME OVER";
    }

    /** A short reason for the UNREADABLE screen (the bitmap font has no localisation; the tooltip/chat does). */
    public static String reason(String errorCode) {
        ValidationError.Code code;
        try {
            code = ValidationError.Code.valueOf(errorCode);
        } catch (IllegalArgumentException e) {
            return "DAMAGED";
        }
        return switch (code) {
            case TOO_LARGE -> "TOO LARGE";
            case NEWER_SCHEMA -> "NEWER MOD";
            case MALFORMED -> "DAMAGED";
            case BAD_TITLE -> "BAD TITLE";
            case BAD_ID -> "BAD ID";
            case BAD_LINEAGE -> "BAD HISTORY";
            case BAD_CREDIT -> "BAD CREDIT";
            case UNKNOWN_SLOT -> "UNKNOWN SLOT";
            case STACK_OVERFLOW -> "TOO MANY CHIPS";
            case UNKNOWN_MODULE -> "MISSING CHIP";
            case WRONG_SLOT -> "WRONG SLOT";
            case BAD_PROPERTY -> "BAD SETTING";
            case OVER_BUDGET -> "TOO BIG HERE";
        };
    }

    private static GameCache cache(ArcadeCabinetBlockEntity be) {
        long key = be.getBlockPos().asLong();
        CabinetClientInfo info = be.clientInfo();
        GameCache cached = GAMES.get(key);
        if (cached != null && cached.info().equals(info)) {
            return cached;
        }
        ResolvedGame game = null;
        MatchState arena = null;
        if (info.readable() && info.def().isPresent()) {
            game = resolve(info.def().get());
            arena = game == null ? null : attractArena(game);
        }
        GameCache fresh = new GameCache(info, game, arena, SpriteMap.of(game));
        GAMES.put(key, fresh);
        ClientMatches.refreshGame(be.getBlockPos());
        return fresh;
    }

    static @Nullable ResolvedGame resolve(GameDef def) {
        try {
            return CartridgeValidator.validate(def);
        } catch (ValidationError | RuntimeException e) {
            return null;
        }
    }

    /** The arena the attract loop walks a pawn around: the game's own board, built once. */
    static @Nullable MatchState attractArena(ResolvedGame game) {
        try {
            ArcadeRuntime runtime = new ArcadeRuntime(game, ArcadeRuntime.newState(game, game.seats()), null);
            runtime.start(0x5EEDL);
            return runtime.state();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** One client tick: free the slots of screens nobody drew for {@link TextureLru#IDLE_TICKS}. */
    public static void tick(long now) {
        AttractReplays.tick(now);
        HOLOS.values().removeIf(h -> now - h.lastUsed > TextureLru.IDLE_TICKS);
        for (Holo holo : HOLOS.values()) {
            holo.preview.advance(1);
        }
        SCREENS.releaseIdle(now);
        ARENAS.releaseIdle(now);
        if (now % 200 == 0 && GAMES.size() > TextureLru.DEFAULT_CAP * 4) {
            GAMES.clear();
        }
        if (now % 200 == 0 && LAST_HOST.size() > TextureLru.DEFAULT_CAP * 4) {
            LAST_HOST.clear();
        }
    }

    /** Screens holding a texture now (budget readout). */
    public static int live() {
        return SCREENS.lru.size();
    }

    /** Disconnect / resource reload: free every texture. */
    public static void clear() {
        SCREENS.clear();
        ARENAS.clear();
        GAMES.clear();
        LAST_HOST.clear();
        AttractReplays.clear();
        DuplicatorRenderer.clear();
        HoloProjectorRenderer.clear();
        HOLOS.clear();
        renderer = null;
    }
}
