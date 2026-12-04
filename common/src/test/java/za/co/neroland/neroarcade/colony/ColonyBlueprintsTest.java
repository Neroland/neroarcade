package za.co.neroland.neroarcade.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.level.block.state.properties.Property;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroarcade.TestFiles;
import za.co.neroland.neroarcade.block.ArcadeBlockProperties;

/**
 * The Arcade Hall NeroArcade ships for NeroColonies under {@code data/neroarcade/nerocolonies/blueprints/}: three
 * levels of a hall of Arcade Cabinets under Marquee Screens, with a Link Bus row at level III. It is data only
 * (NeroArcade never depends on NeroColonies), so this test checks the contract NeroColonies applies when it loads
 * it: only {@code neroarcade:}, {@code nerolandcore:} and {@code nerocolonies:} blocks (or air), only those
 * namespaces as materials, at least one material, never a Starter Works, {@code upgrade_to} only inside
 * {@code neroarcade}; plus what the generator promises: the {@code social} role on every level; only cabinets,
 * marquees, the hub and cables from this mod (never the Game Bench, Duplicator or Exchange), every property one the
 * block declares (via {@link ArcadeBlockProperties}) with a value it has; every cabinet placed empty and in two
 * matching halves; the Link Bus reaching exactly four cabinets and one marquee; more cabinets and marquees per level;
 * and a lower level's fittings on the same plot cells in the levels above. {@code tools/gen_colony_blueprints.py
 * --check} is the fuller structural check (reachability, light, floating blocks). The building morale file beside the
 * blueprints names every level once with a rising {@code bonus} of 1 to 10.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("neroarcade", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final List<String> LEVELS = List.of("arcade_hall_1", "arcade_hall_2", "arcade_hall_3");
    private static final String CABINET = "neroarcade:arcade_cabinet";
    private static final String MARQUEE = "neroarcade:marquee_screen";
    private static final String HUB = "neroarcade:link_bus";
    private static final String CABLE = "neroarcade:link_cable";
    /** The only NeroArcade blocks a colony builder may place: nothing that holds an item or a player's draft. */
    private static final Set<String> FITTINGS = Set.of(CABINET, MARQUEE, HUB, CABLE);
    /** The Neroland Core blocks the generator builds with. */
    private static final Set<String> CORE = Set.of("nerolandcore:nero_alloy_block", "nerolandcore:starsteel_block",
            "nerolandcore:plasma_glass_block", "nerolandcore:void_crystal_block");
    /** NeroColonies' MoraleBonusRules.MAX_BONUS. */
    private static final int MAX_MORALE_BONUS = 10;
    /** Cabinets (lower halves) and marquees per level. */
    private static final int[] CABINETS = {4, 8, 16};
    private static final int[] MARQUEES = {1, 3, 6};

    private static Path resources() {
        return TestFiles.repoRoot().resolve("common/src/main/resources");
    }

    private static JsonObject read(Path file) {
        return JsonParser.parseString(TestFiles.read(file)).getAsJsonObject();
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = resources().resolve("data/neroarcade/nerocolonies/blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> list = Files.list(folder)) {
            list.filter(p -> p.toString().endsWith(".json")).forEach(files::add);
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5), read(file));
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static Map<String, String> props(String state) {
        Map<String, String> out = new TreeMap<>();
        int bracket = state.indexOf('[');
        if (bracket < 0) {
            return out;
        }
        for (String pair : state.substring(bracket + 1, state.length() - 1).split(",")) {
            if (!pair.isEmpty()) {
                String[] kv = pair.split("=", 2);
                out.put(kv[0], kv[1]);
            }
        }
        return out;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static int width(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().get(0).getAsString().length();
    }

    private static int depth(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().size();
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    /** Every placed cell as "x,y,z" to its full state. */
    private static Map<String, String> grid(JsonObject blueprint) {
        JsonObject palette = blueprint.getAsJsonObject("palette");
        JsonArray layers = blueprint.getAsJsonArray("layers");
        Map<String, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String c = String.valueOf(row.charAt(x));
                    if (palette.has(c)) {
                        out.put(key(x, y, z), palette.get(c).getAsString());
                    }
                }
            }
        }
        return out;
    }

    /** Every fitted cell as "state@x,y,z" in plot cells: centred on X, flush with the plot's south edge. */
    private static Set<String> fittedCells(JsonObject blueprint, int plotWidth, int plotDepth) {
        int x0 = (plotWidth - width(blueprint)) / 2;
        int z0 = plotDepth - depth(blueprint);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid(blueprint).entrySet()) {
            if (FITTINGS.contains(blockId(cell.getValue()))) {
                String[] c = cell.getKey().split(",");
                out.add(cell.getValue() + "@" + (Integer.parseInt(c[0]) + x0) + "," + c[1] + ","
                        + (Integer.parseInt(c[2]) + z0));
            }
        }
        return out;
    }

    private static int count(JsonObject blueprint, String block, String half) {
        int n = 0;
        for (String state : grid(blueprint).values()) {
            if (block.equals(blockId(state)) && (half == null || half.equals(props(state).get("half")))) {
                n++;
            }
        }
        return n;
    }

    @Test
    @DisplayName("three Arcade Hall levels, each keeping NeroColonies' mod-building rules, with the social role")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(new TreeSet<>(LEVELS), all.keySet());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            assertFalse("founding".equals(json.get("stage").getAsString()), id + " is a Starter Works");
            assertEquals("civic", json.get("category").getAsString(), id + " category");
            JsonArray roles = json.getAsJsonArray("roles");
            assertEquals(1, roles.size(), id + " roles");
            assertEquals("social", roles.get(0).getAsString(), id + " roles");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String state = palette.getValue().getAsString();
                String block = blockId(state);
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
                if (AIR.contains(block)) {
                    continue;
                }
                if ("neroarcade".equals(namespace(block))) {
                    assertTrue(FITTINGS.contains(block), id + " places " + block
                            + ": only cabinets, marquees, the Link Bus and Link Cables are safe for a colony builder");
                    assertTrue(Files.exists(resources().resolve("assets/neroarcade/blockstates/" + path(block)
                            + ".json")), block + " has no blockstate");
                    assertTrue(Files.exists(resources().resolve("assets/neroarcade/items/" + path(block)
                            + ".json")), block + " has no item");
                    Map<String, Property<?>> declared = new HashMap<>();
                    for (Property<?> property : ArcadeBlockProperties.BY_BLOCK.get(path(block))) {
                        declared.put(property.getName(), property);
                    }
                    for (Map.Entry<String, String> prop : props(state).entrySet()) {
                        Property<?> property = declared.get(prop.getKey());
                        assertNotNull(property, id + ": " + block + " has no property " + prop.getKey());
                        assertTrue(property.getValue(prop.getValue()).isPresent(),
                                id + ": " + block + " " + prop.getKey() + "=" + prop.getValue() + " is not a value");
                    }
                    if (CABINET.equals(block) && "lower".equals(props(state).get("half"))) {
                        assertEquals("false", props(state).get("cartridge"), id + ": a cabinet is placed empty");
                        assertEquals("off", props(state).get("status"), id + ": a cabinet is placed OFF");
                    }
                } else {
                    assertTrue(CORE.contains(block), id + " places " + block);
                }
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            boolean own = false;
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                String item = m.get("item").getAsString();
                assertTrue(ALLOWED.contains(namespace(item)), id + " material " + m);
                if ("neroarcade".equals(namespace(item))) {
                    own = true;
                    assertTrue(FITTINGS.contains(item), id + " material " + item);
                } else {
                    assertTrue(CORE.contains(item), id + " material " + item);
                }
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            assertTrue(own, id + " lists no NeroArcade material");
            int level = LEVELS.indexOf(id) + 1;
            assertEquals(level, json.get("level").getAsInt(), id + " level");
            if (level < LEVELS.size()) {
                assertEquals("neroarcade:" + LEVELS.get(level), json.get("upgrade_to").getAsString(), id);
            } else {
                assertFalse(json.has("upgrade_to"), id + " is the top level");
            }
        }
        Path data = resources().resolve("data/neroarcade/nerocolonies");
        for (String folder : List.of("tending", "crops", "export_sales", "wonders")) {
            assertFalse(Files.exists(data.resolve(folder)), "the Arcade Hall ships no " + folder + " file");
        }
        assertFalse(Files.exists(resources().resolve("data/nerocolonies")),
                "NeroArcade ships nothing in NeroColonies' namespace");
    }

    @Test
    @DisplayName("every cabinet stands in two matching halves, and the Link Bus reaches four cabinets and one marquee")
    void cabinetsAndBus() throws IOException {
        for (Map.Entry<String, JsonObject> entry : blueprints().entrySet()) {
            String id = entry.getKey();
            Map<String, String> grid = grid(entry.getValue());
            List<String> hubs = new ArrayList<>();
            for (Map.Entry<String, String> cell : grid.entrySet()) {
                String[] c = cell.getKey().split(",");
                int x = Integer.parseInt(c[0]);
                int y = Integer.parseInt(c[1]);
                int z = Integer.parseInt(c[2]);
                String block = blockId(cell.getValue());
                if (HUB.equals(block)) {
                    hubs.add(cell.getKey());
                }
                if (!CABINET.equals(block)) {
                    continue;
                }
                Map<String, String> p = props(cell.getValue());
                boolean lower = "lower".equals(p.get("half"));
                String other = grid.get(key(x, lower ? y + 1 : y - 1, z));
                assertNotNull(other, id + ": the cabinet half at " + cell.getKey() + " stands alone");
                assertEquals(CABINET, blockId(other), id + ": the cabinet half at " + cell.getKey() + " stands alone");
                assertEquals(lower ? "upper" : "lower", props(other).get("half"), id + " at " + cell.getKey());
                assertEquals(p.get("facing"), props(other).get("facing"), id + " at " + cell.getKey());
            }
            assertTrue(hubs.size() <= 1, id + " has " + hubs.size() + " hubs");
            assertEquals("arcade_hall_3".equals(id) ? 1 : 0, hubs.size(), id + ": the Link Bus row is level III's");
            for (String hub : hubs) {
                int[] found = busWalk(grid, hub);
                assertEquals(4, found[0], id + ": cabinets on the Link Bus");
                assertEquals(1, found[1], id + ": marquees on the Link Bus");
                assertTrue(found[2] <= 16, id + ": cables on the Link Bus");
            }
        }
    }

    /** BusTopology.discover over the blueprint: {cabinet lower halves, marquees, cables} the hub reaches. */
    private static int[] busWalk(Map<String, String> grid, String hub) {
        int[][] offsets = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        seen.add(hub);
        queue.add(hub);
        int[] found = new int[3];
        while (!queue.isEmpty()) {
            String[] c = queue.removeFirst().split(",");
            for (int[] o : offsets) {
                String next = key(Integer.parseInt(c[0]) + o[0], Integer.parseInt(c[1]) + o[1],
                        Integer.parseInt(c[2]) + o[2]);
                if (!seen.add(next) || !grid.containsKey(next)) {
                    continue;
                }
                String state = grid.get(next);
                String block = blockId(state);
                if (CABLE.equals(block)) {
                    found[2]++;
                    queue.addLast(next);
                } else if (CABINET.equals(block) && "lower".equals(props(state).get("half"))) {
                    found[0]++;
                } else if (MARQUEE.equals(block)) {
                    found[1]++;
                }
            }
        }
        return found;
    }

    @Test
    @DisplayName("the building morale file names every Arcade Hall level once, with a rising bonus of 1 to 10")
    void moraleFile() throws IOException {
        Path file = resources().resolve("data/neroarcade/nerocolonies/morale/arcade_hall.json");
        assertTrue(Files.exists(file), "the Arcade Hall ships no building morale file");
        List<Path> present = new ArrayList<>();
        try (Stream<Path> list = Files.list(file.getParent())) {
            list.forEach(present::add);
        }
        assertEquals(List.of(file), present, "the morale folder holds only arcade_hall.json");
        JsonObject json = read(file);
        assertEquals(Set.of("buildings"), json.keySet(), "unknown fields in the building morale file");
        JsonArray buildings = json.getAsJsonArray("buildings");
        assertEquals(LEVELS.size(), buildings.size(), "one entry per level");
        int last = 0;
        for (int i = 0; i < buildings.size(); i++) {
            JsonObject entry = buildings.get(i).getAsJsonObject();
            assertEquals(Set.of("building", "bonus"), entry.keySet(), "entry " + i);
            assertEquals("neroarcade:" + LEVELS.get(i), entry.get("building").getAsString(), "entry " + i);
            assertTrue(entry.get("bonus").getAsJsonPrimitive().isNumber(), "entry " + i + " bonus");
            int bonus = entry.get("bonus").getAsInt();
            assertEquals(entry.get("bonus").getAsDouble(), bonus, "entry " + i + " bonus is a whole number");
            assertTrue(bonus >= 1 && bonus <= MAX_MORALE_BONUS, "entry " + i + " bonus must be 1 to "
                    + MAX_MORALE_BONUS);
            assertTrue(bonus > last, LEVELS.get(i) + "'s bonus does not rise");
            last = bonus;
        }
    }

    @Test
    @DisplayName("every level has a full floor, a south door, fits NeroColonies' default limits, never shrinks and has a name")
    void shapeAndNames() throws IOException {
        Map<String, String> lang = TestFiles.lang();
        Map<String, JsonObject> all = blueprints();
        int width = 0;
        int depth = 0;
        int bill = 0;
        for (String id : LEVELS) {
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            String name = json.get("name").getAsString();
            assertEquals("blueprint.neroarcade." + id, name);
            assertTrue(lang.containsKey(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String k = String.valueOf(c);
                    assertTrue(palette.has(k) && !AIR.contains(blockId(palette.get(k).getAsString())),
                            id + " has a hole in its floor");
                }
            }
            JsonArray front = layers.get(1).getAsJsonArray();
            String southRow = front.get(front.size() - 1).getAsString();
            boolean open = false;
            for (char c : southRow.toCharArray()) {
                String k = String.valueOf(c);
                open |= palette.has(k) && AIR.contains(blockId(palette.get(k).getAsString()));
            }
            assertTrue(open, id + " has no south entrance");
            assertTrue(width(json) >= width && depth(json) >= depth, id + " shrinks");
            width = width(json);
            depth = depth(json);
            int total = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                total += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(total > bill, id + "'s bill does not rise");
            bill = total;
        }
    }

    @Test
    @DisplayName("each level adds cabinets and marquees and keeps the ones below in place")
    void fittingsGrowAndStay() throws IOException {
        Map<String, JsonObject> all = blueprints();
        JsonObject top = all.get(LEVELS.get(LEVELS.size() - 1));
        int plotWidth = width(top);
        int plotDepth = depth(top);
        for (int i = 0; i < LEVELS.size(); i++) {
            JsonObject level = all.get(LEVELS.get(i));
            String id = LEVELS.get(i);
            assertEquals(CABINETS[i], count(level, CABINET, "lower"), id + " cabinets");
            assertEquals(CABINETS[i], count(level, CABINET, "upper"), id + " cabinet tops");
            assertEquals(MARQUEES[i], count(level, MARQUEE, null), id + " marquees");
            int billed = 0;
            for (JsonElement material : level.getAsJsonArray("materials")) {
                JsonObject m = material.getAsJsonObject();
                if (CABINET.equals(m.get("item").getAsString())) {
                    billed = m.get("count").getAsInt();
                }
            }
            int below = i == 0 ? 0 : CABINETS[i - 1];
            assertEquals(CABINETS[i] - below, billed, id + ": one cabinet item per cabinet the level adds");
            for (int j = i + 1; j < LEVELS.size(); j++) {
                Set<String> lower = fittedCells(level, plotWidth, plotDepth);
                Set<String> upper = fittedCells(all.get(LEVELS.get(j)), plotWidth, plotDepth);
                assertTrue(upper.containsAll(lower), id + "'s fittings move in " + LEVELS.get(j));
            }
        }
    }
}
