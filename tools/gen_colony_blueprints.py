#!/usr/bin/env python3
"""Generate NeroArcade's colony building for NeroColonies: the Arcade Hall (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0 or later) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroArcade ships one chain there, the Arcade Hall, levels I to III, and a building morale file
(``data/neroarcade/nerocolonies/morale/arcade_hall.json``) that raises the morale target of a colony with a
finished Arcade Hall, more for each level. Both are data only: NeroArcade never depends on NeroColonies, and
nothing here gates a NeroArcade block, item, recipe or game.

What it is: a hall where the colony's Nerans spend their evenings. A Neroland Core shell (starsteel floor, Nero
Alloy walls, a Plasma Glass skylight down the middle and Plasma Glass windows), a three-wide door on the south
side and Arcade Cabinets in pairs facing the aisles, under Marquee Screens on the north wall. It has the ``social``
role (Nerans gather there in the evening) and opens no trade. Every level is as deep as the plot and only grows
wider, so the north wall and its marquees never move:

- Level I: 9 x 13, four cabinets and one marquee.
- Level II: 13 x 13, eight cabinets and three marquees.
- Level III: 17 x 13, twelve cabinets, five wall marquees and a linked row: four more cabinets on a Link Bus
  against the north wall, with a Marquee Screen on the hub that shows the linked game and its top ten. The Link
  Cables run in the floor under the row, hidden by the cabinets and the hub.

Each level only adds: every cabinet, marquee, hub and cable of a lower level stands on the same plot cell, in the
same state, in every higher level (NeroColonies never replaces a block with a block entity during an upgrade).

What a colony places, and why it is safe:

- Arcade Cabinet: both halves are listed (``half=lower`` and ``half=upper``, same ``facing``); the colony builds
  the lower layer first, so the pair stands as one cabinet. It is placed empty, with the strip OFF: no cartridge,
  no seat, nothing saved but an empty cartridge slot. Players bring their own cartridges; using a colony cabinet is
  ordinary play (boards are written only by a finished match, as anywhere). The block entity mirrors its blockstate
  from what it holds every two ticks, and NeroColonies' repair survey treats the same block in any state as sound.
- Marquee Screen: placed at scale 1. Off a bus it shows the static NEROARCADE card (block light 7); nothing saved
  but a bus id hint.
- Link Bus and Link Cable (level III): the hub saves nothing and finds its cabinets by walking the cables every
  second, so no placer is needed. Cable arms are cosmetic and hidden under the row.

Never placed: the Game Bench (a loaded draft keeps its author and credit), the Cartridge Duplicator (it holds
cartridges) and the Arcade Exchange (the server's publishing kiosk). No cartridge, chip or item NBT is ever placed.

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``neroarcade:``,
``nerolandcore:`` and ``nerocolonies:`` blocks plus air, only those namespaces as materials, at least one material,
never ``"stage": "founding"``, ``upgrade_to`` only inside ``neroarcade``); every NeroArcade block on the safe list,
with a blockstate and an item, and every property one the block declares with a value it has; both halves of every
cabinet; the Link Bus row discovered as exactly four cabinets and one marquee; NeroColonies' default size limits; a
full floor; a south entrance; every standing cell and the front of every cabinet reachable on foot; block light of
at least 1 on every roofed standing cell; no floating block; upgrades never shrink; lower fittings standing in every
higher level; more fittings and a rising bill per level; the role on every level; display names in ``en_us``; and the
building morale file, one entry per level with a rising ``bonus`` of 1 to 10. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands
centred on X and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "neroarcade", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE_FILE = os.path.join(DATA, "morale", "arcade_hall.json")
LANG = os.path.join(RES, "assets", "neroarcade", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "neroarcade", "blockstates")
ITEMS = os.path.join(RES, "assets", "neroarcade", "items")

OWN = "neroarcade"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
SOCIAL = "social"


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


# --------------------------------------------------------------------------- blocks

# The shell: Neroland Core's plain full cubes, no block entity, nothing that moves, spreads or ticks.
FLOOR = core("starsteel_block")
WALL = core("nero_alloy_block")
TRIM = core("starsteel_block")          # corner posts, the eaves and the door lintel
WINDOW = core("plasma_glass_block")     # a steady block light of 4
SKYLIGHT = core("plasma_glass_block")   # the roof strip over the middle aisle
ROOF = core("nero_alloy_block")
LIGHT = core("void_crystal_block")      # a steady block light of 6, set into the floor and beside the door
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block"}

# The fittings: NeroArcade's cabinets, marquees, and at level III one Link Bus with its cables.
CABINET = ns("arcade_cabinet")
MARQUEE = ns("marquee_screen")
HUB = ns("link_bus")
CABLE = ns("link_cable")
FIXTURES = {CABINET, MARQUEE, HUB, CABLE}
# Priced one item per block: a cabinet is one item for its two halves (only the lower half is counted).
NEVER_PLACED = {ns("game_bench"), ns("cartridge_duplicator"), ns("arcade_exchange")}

# Block light each light source gives (Core blocks, and NeroArcade's from ModBlocks). An empty cabinet is OFF: 0.
LIGHTS = {LIGHT: 6, WINDOW: 4, MARQUEE: 7}

BOOL = ("true", "false")
FACINGS = ("north", "east", "south", "west")
# Every NeroArcade block a colony may place, with the properties it may set and their values
# (block/ArcadeBlockProperties). Nothing here starts out holding an item or anything about a player.
SAFE = {
    CABINET: {"facing": FACINGS, "half": ("lower", "upper"),
              "status": ("off", "ready", "playing", "linked", "locked", "no_power"),
              "pad": ("none", "n", "s", "e", "w"), "btn_a": BOOL, "btn_b": BOOL, "cartridge": BOOL, "linked": BOOL},
    MARQUEE: {"facing": FACINGS, "scale": ("1", "2", "3", "4")},
    HUB: {"facing": FACINGS},
    CABLE: {d: BOOL for d in ("north", "south", "east", "west", "up", "down", "active")},
}

# --------------------------------------------------------------------------- the chain

H = 5                          # floor, three layers of room, roof
PLOT = (17, 13)
CX = 8                         # the middle column: the door, the skylight and the hub
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge (z = 12); every
# level is the plot's full depth, so the north wall (z = 0) and its marquees stay put.
FOOTPRINTS = {1: (4, 0, 12, 12), 2: (2, 0, 14, 12), 3: (0, 0, 16, 12)}
DOOR = (CX - 1, CX + 1)

# Solo cabinets: (level first placed, plot x, plot z, facing). Pairs facing an aisle; each level adds a pair of
# columns nearer the side walls.
CABINETS = [
    (1, 5, 6, "east"), (1, 5, 7, "east"), (1, 11, 6, "west"), (1, 11, 7, "west"),
    (2, 3, 6, "east"), (2, 3, 7, "east"), (2, 13, 6, "west"), (2, 13, 7, "west"),
    (3, 1, 6, "east"), (3, 1, 7, "east"), (3, 15, 6, "west"), (3, 15, 7, "west"),
]
# Wall marquees: (level first placed, plot x), on the north wall's inner face at y = 3, facing south.
WALL_MARQUEES = [(1, CX), (2, 5), (2, 11), (3, 2), (3, 14)]
MARQUEE_Y = 3
# The level III linked row: four cabinets facing south against the north wall, the hub between them with a
# marquee on top, and cables in the floor under the whole row.
BUS_Z = 1
BUS_CABINETS = [6, 7, 9, 10]
BUS_LEVEL = 3

NAMES = {1: "Arcade Hall I", 2: "Arcade Hall II", 3: "Arcade Hall III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
MAX_PER_COLONY = 1
# Morale points a finished level adds to its colony's morale target while it is the colony's best morale building.
MORALE_BONUS = {1: 2, 2: 3, 3: 4}
MAX_MORALE_BONUS = 10         # NeroColonies' MoraleBonusRules.MAX_BONUS


def bid_of(level):
    return "arcade_hall_%d" % level


def cabinet(facing, half):
    if half == "upper":
        return "%s[facing=%s,half=upper]" % (CABINET, facing)
    return ("%s[btn_a=false,btn_b=false,cartridge=false,facing=%s,half=lower,linked=false,pad=none,status=off]"
            % (CABINET, facing))


def marquee(facing="south"):
    return "%s[facing=%s,scale=1]" % (MARQUEE, facing)


class B:
    """A voxel grid of one level in its own coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.c = {}

    def inside(self, x, z):
        return 0 <= x < self.w and 0 <= z < self.d

    def set(self, x, y, z, s):
        if not self.inside(x, z) or y < 0 or y >= H:
            raise SystemExit("%s: cell (%d,%d,%d) outside %dx%dx%d" % (bid_of(self.level), x, y, z, self.w, H, self.d))
        self.c[(x, y, z)] = s

    def plot(self, px, y, pz, s):
        """Sets a cell given in plot coordinates."""
        self.set(px - self.x0, y, pz - self.z0, s)

    def get(self, x, y, z):
        return self.c.get((x, y, z))


def hall(level):
    """One level of the Arcade Hall, in its own coordinates."""
    b = B(level)
    w, d = b.w, b.d
    for x in range(w):
        for z in range(d):
            b.set(x, 0, z, FLOOR)
            edge = x in (0, w - 1) or z in (0, d - 1)
            corner = x in (0, w - 1) and z in (0, d - 1)
            for y in (1, 2, 3):
                b.set(x, y, z, (TRIM if corner else WALL) if edge else AIR)
            if edge:
                side = x in (0, w - 1)
                # Windows: every other cell of the side walls, never beside a corner.
                if side and 2 <= z <= d - 3 and z % 2 == 0:
                    b.set(x, 2, z, WINDOW)
                b.set(x, 4, z, TRIM)
            else:
                b.set(x, 4, z, SKYLIGHT if x + b.x0 == CX else ROOF)
    # The door: three wide, two high, through the south wall, under a starsteel lintel, a lamp either side.
    for px in rng(*DOOR):
        for y in (1, 2):
            b.plot(px, y, d - 1, AIR)
        b.plot(px, 3, d - 1, TRIM)
    for px in (DOOR[0] - 1, DOOR[1] + 1):
        b.plot(px, 2, d - 1, LIGHT)
    for tier, px, pz, facing in CABINETS:
        if tier <= level:
            b.plot(px, 1, pz, cabinet(facing, "lower"))
            b.plot(px, 2, pz, cabinet(facing, "upper"))
    for tier, px in WALL_MARQUEES:
        if tier <= level:
            b.plot(px, MARQUEE_Y, BUS_Z, marquee())
    if level >= BUS_LEVEL:
        for px in BUS_CABINETS:
            b.plot(px, 1, BUS_Z, cabinet("south", "lower"))
            b.plot(px, 2, BUS_Z, cabinet("south", "upper"))
        b.plot(CX, 1, BUS_Z, "%s[facing=south]" % HUB)
        b.plot(CX, 2, BUS_Z, marquee())
        for px in rng(min(BUS_CABINETS), max(BUS_CABINETS)):
            b.plot(px, 0, BUS_Z, CABLE)
        connect_cables(b)
    return b


def connects(state):
    """LinkCableBlock.connects: cables, the hub, a marquee and a cabinet's lower half."""
    if state is None:
        return False
    bid = block_id(state)
    if bid in (CABLE, HUB, MARQUEE):
        return True
    return bid == CABINET and props_of(state).get("half") == "lower"


def connect_cables(b):
    """Writes each cable's arms exactly as the block computes them from its neighbours (``active`` off)."""
    dirs = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0),
            "up": (0, 1, 0), "down": (0, -1, 0)}
    for (x, y, z), s in list(b.c.items()):
        if block_id(s) != CABLE:
            continue
        props = {d: "true" if connects(b.get(x + dx, y + dy, z + dz)) else "false" for d, (dx, dy, dz) in dirs.items()}
        props["active"] = "false"
        b.c[(x, y, z)] = CABLE + "[" + ",".join("%s=%s" % (k, props[k]) for k in sorted(props)) + "]"


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each (a cabinet is one
    item for its two halves): the standing ones are kept, never re-laid. Lights and glass one for one; bulk building
    blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR or (bid == CABINET and props_of(s).get("half") == "upper"):
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in (LIGHT, WINDOW):
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.neroarcade.%s" % bid_of(level), "category": "civic", "stage": STAGE[level],
           "priority": 70 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "neroarcade:%s" % bid_of(level + 1)
    doc["unlocks"] = []
    doc["roles"] = [SOCIAL]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_text():
    lines = ["{", '  "buildings": [']
    for i, level in enumerate(LEVELS):
        lines.append('    {"building": "neroarcade:%s", "bonus": %d}%s'
                     % (bid_of(level), MORALE_BONUS[level], "," if i < len(LEVELS) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every fitting blocks the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; the hall is
    open inside)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.get(fx, 1, fz) == AIR and b.get(fx, 0, fz) == FLOOR]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS


def bus_walk(g, hub):
    """BusTopology.discover over the blueprint: (cabinet lower halves, marquees) the hub reaches."""
    offsets = ((0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1), (-1, 0, 0), (1, 0, 0))
    seen = {hub}
    q = deque([hub])
    cabinets, marquees, cables = [], [], 0
    while q:
        x, y, z = q.popleft()
        for dx, dy, dz in offsets:
            n = (x + dx, y + dy, z + dz)
            if n in seen:
                continue
            seen.add(n)
            s = g.get(n)
            bid = block_id(s) if s else None
            if bid == CABLE:
                cables += 1
                q.append(n)
            elif bid == CABINET:
                cabinets.append(n)
            elif bid == MARQUEE:
                marquees.append(n)
    return cabinets, marquees, cables


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != [SOCIAL]:
        problems.append("roles %r, not %s" % (doc.get("roles"), SOCIAL))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown NeroArcade block or block without an item: %s" % b)
            elif b in NEVER_PLACED or b not in SAFE:
                problems.append("NeroArcade block %s is not safe for a colony to place" % b)
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no NeroArcade material on the bill")
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    # Both halves of every cabinet, same facing.
    for (x, y, z), s in g.items():
        if block_id(s) != CABINET:
            continue
        p = props_of(s)
        other = g.get((x, y + 1, z) if p.get("half") == "lower" else (x, y - 1, z))
        op = props_of(other) if other and block_id(other) == CABINET else {}
        if not op or op.get("half") == p.get("half") or op.get("facing") != p.get("facing"):
            problems.append("cabinet half at %d,%d,%d has no matching other half" % (x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    for (x, y, z), s in g.items():
        if block_id(s) == CABINET and props_of(s).get("half") == "lower":
            dx, dz = STEP[props_of(s)["facing"]]
            if (x + dx, y, z + dz) not in seen:
                problems.append("the front of the cabinet at %d,%d,%d cannot be reached on foot" % (x, y, z))
    hubs = [p for p, s in g.items() if block_id(s) == HUB]
    if len(hubs) > 1:
        problems.append("%d Link Bus hubs" % len(hubs))
    for hub in hubs:
        cabs, marqs, cables = bus_walk(g, hub)
        if len(cabs) != 4 or len(marqs) != 1 or cables > 16:
            problems.append("the Link Bus reaches %d cabinets, %d marquees and %d cables, not 4, 1 and at most 16"
                            % (len(cabs), len(marqs), cables))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fitted_cells(doc, plot_w, plot_d):
    """Every fitted cell as (state, plot x, y, plot z): the level centred on X, flush with the south edge."""
    W, D, _ = dims(doc)
    x0, z0 = (plot_w - W) // 2, plot_d - D
    return {(s, x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def cabinets(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) == CABINET and props_of(s).get("half") == "lower")


def check_chain(docs):
    """A lower level's fittings stand, in the same state, in every higher level; each level adds fittings; the
    bill rises."""
    problems = []
    top = docs[bid_of(3)]
    pw, pd, _ = dims(top)
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for lower in LEVELS:
        for upper in LEVELS:
            if upper <= lower:
                continue
            a = fitted_cells(docs[bid_of(lower)], pw, pd)
            b = fitted_cells(docs[bid_of(upper)], pw, pd)
            if not a <= b:
                problems.append("%s: fittings move in %s: %s" % (bid_of(lower), bid_of(upper), sorted(a - b)[:3]))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if cabinets(doc) <= cabinets(below) or count(doc, {MARQUEE}) <= count(below, {MARQUEE}):
            problems.append("%s: no more cabinets and marquees than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def check_morale(text):
    problems = []
    doc = json.loads(text)
    entries = doc.get("buildings", [])
    if [e.get("building") for e in entries] != ["neroarcade:%s" % bid_of(level) for level in LEVELS]:
        problems.append("morale: names %r, not each level once in order" % [e.get("building") for e in entries])
    bonuses = [e.get("bonus") for e in entries]
    if any(not isinstance(v, int) or isinstance(v, bool) or not 1 <= v <= MAX_MORALE_BONUS for v in bonuses):
        problems.append("morale: bonus outside 1 to %d: %r" % (MAX_MORALE_BONUS, bonuses))
    elif any(b2 <= b1 for b1, b2 in zip(bonuses, bonuses[1:])):
        problems.append("morale: bonus does not rise per level: %r" % bonuses)
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-14s %-6s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-14s %-6s %-9s %-8s %5d %d cabinets, %d marquees, %d hub, %d cables" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            cabinets(d), count(d, {MARQUEE}), count(d, {HUB}), count(d, {CABLE})))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, hall(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale = morale_text()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + [(MORALE_FILE, morale)]):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        os.makedirs(os.path.dirname(MORALE_FILE), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + [(MORALE_FILE, morale)]:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and the building morale file" % len(docs))
    for path in list(texts) + [MORALE_FILE]:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.neroarcade.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s (add it to tools/lang/colony.en_us.json, then run tools/merge_lang.py)"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
