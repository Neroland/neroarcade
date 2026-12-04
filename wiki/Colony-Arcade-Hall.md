# Colony Arcade Hall

Since 0.6.0 NeroArcade ships a building for NeroColonies: the **Arcade Hall**, a hall of Arcade Cabinets under
Marquee Screens that a colony can build in three levels. It is where the colony's Nerans spend their evenings, and
it lifts the colony's morale.

The Arcade Hall is **data only**. It adds no new block, item or recipe to NeroArcade, and NeroArcade does not depend
on NeroColonies: without NeroColonies 1.0.0 or later the files are simply never read.

## The building

| Level | Size (W x D x H) | Stage | What it adds |
| --- | --- | --- | --- |
| Arcade Hall I | 9 x 13 x 5 | Settled | The hall, four cabinets in two pairs facing the middle, and a Marquee Screen on the north wall |
| Arcade Hall II | 13 x 13 x 5 | Growing | Wider: four more cabinets and two more marquees |
| Arcade Hall III | 17 x 13 x 5 | Thriving | Wider again: four more cabinets, two more marquees, and a linked row of four cabinets on a [Link Bus](Multiplayer-and-the-Link-Bus.md) against the north wall |

The hall is built from Neroland Core blocks: a Starsteel floor, Nero Alloy walls and roof, Plasma Glass windows and
a Plasma Glass skylight down the middle, and Void Crystal lights set into the floor and beside the three-wide door
on the south side. Its fittings are NeroArcade's own:

- **Arcade Cabinets** in pairs, each facing an aisle you can walk along: 4 at level I, 8 at level II, 16 at level
  III.
- **Marquee Screens** along the top of the north wall: 1, 3 and 5. Off a Link Bus a marquee shows the NEROARCADE
  card, and it lights the hall.
- **The linked row** (level III): four cabinets facing south with the Link Bus hub between them and a sixth
  Marquee Screen on top of the hub. The Link Cables run in the floor under the row, out of sight. Play there works
  exactly like any linked row: the first cabinet given a cartridge hosts the game, the others become extra seats,
  and the marquee shows the game and its top ten.

Each level is an upgrade of the one before: every cabinet and marquee already standing stays where it is, and the
colony only adds what is new. The colony builds it like any other mod building: it starts only when the whole bill
is in colony storage, cabinets, marquees and (for level III) the Link Bus and five Link Cables included. A colony
may have one Arcade Hall.

## What it does for the colony

- It is a **social** building: in the evening the colony's Nerans walk to it and spend time there, the same as at
  NeroColonies' own gathering places. It opens no trade.
- It **raises the colony's morale**. While the Arcade Hall stands finished, the colony's morale target gains a
  bonus: **+2** for level I, **+3** for level II and **+4** for level III, in morale points on NeroColonies' 0 to
  100 scale. Morale moves toward the new target gradually, as it always does. Only the best morale building
  counts, never a sum, and a server can lower or turn off the bonus with NeroColonies' `moraleBuildingBonusCap`
  and `moraleBuildingBonus` settings. `/nerocolonies colony info` shows the bonus.

## Playing there

The cabinets are built **empty**, so a new Arcade Hall stands dark: every status strip reads OFF until somebody
brings a cartridge. Slide one of your own into any cabinet and play, exactly as with a cabinet you placed yourself
(see [Getting Started](Getting-Started.md)). Scores go on that game's board as usual, and your name appears on it
only if you turned credit on (see [Leaderboards](Leaderboards.md)).

The cabinets are shared, so **take your cartridge with you** when you leave: while nobody is seated, anyone can
take a cartridge out of a cabinet, as with any cabinet. A cartridge left in a colony cabinet stays in it, and the
colony's repairs never touch it.

## What is not in it, and why

- **No Game Bench.** A bench holding a draft keeps that draft's author and credit; a colony building keeps to
  blocks that start out holding nothing about anybody.
- **No Cartridge Duplicator.** It holds cartridges.
- **No Arcade Exchange.** The Exchange is a server's publishing and download kiosk, best placed where the server
  wants it.
- **No cartridges.** A colony never places items inside a block, so there are no games in the cabinets until
  players bring them.

You can still add any of them yourself: they work in a colony exactly as anywhere else.

## Privacy

The Arcade Hall stores nothing about anyone. An empty cabinet, a marquee, the hub and the cables keep no player data;
what happens when a player sits down and plays is the same as at any cabinet (see [Privacy](Privacy.md)).

## For pack makers

The blueprints are under `data/neroarcade/nerocolonies/blueprints/arcade_hall_{1,2,3}.json`, and the morale bonus is
in `data/neroarcade/nerocolonies/morale/arcade_hall.json`:

```json
{
  "buildings": [
    {"building": "neroarcade:arcade_hall_1", "bonus": 2},
    {"building": "neroarcade:arcade_hall_2", "bonus": 3},
    {"building": "neroarcade:arcade_hall_3", "bonus": 4}
  ]
}
```

A data pack can replace them; NeroColonies checks them when it loads them and drops a file that breaks its rules,
with the reason in its log. Each cabinet is listed as two blueprint cells, `half=lower` and `half=upper` with the
same `facing`, so it stands as one cabinet.
