# Holo-Arena

A **Holo-Projector** takes a game off the cabinet screen and draws it on the floor, one block for each cell, in glowing
light. Stand on an **Arena Pad** and you play it on foot: the figure in the game follows you as you walk.

![A game drawn on the floor around a Holo-Projector](https://raw.githubusercontent.com/Neroland/neroarcade/main/art/gallery/neroarcade_gallery_10_holo_arena.png)

The arena is only light. It places no blocks and changes no blocks, so you can set it into any floor you like and walk
straight through everything in it.

## The blocks

| Item | Recipe | What it does |
| --- | --- | --- |
| **Holo-Projector** | Glass, diamond, glass; Nero Alloy, Marquee Screen, Nero Alloy; iron ingot, Nero Alloy, iron ingot. | Draws the linked game on the floor around it. |
| **Arena Pad** (×2) | Glass pane, glowstone dust, glass pane; iron ingot, redstone, iron ingot. | A seat you stand on instead of sitting down. |

## Building an arena

1. Set a **Holo-Projector** into a flat floor, level with it. The arena is centred on it.
2. Run **Link Cables** from it to a [Link Bus](Multiplayer-and-the-Link-Bus.md). They can run under the floor.
3. Cable an **Arcade Cabinet** to the same bus and put a cartridge in it. The cabinet still runs the game.
4. Cable one **Arena Pad** for each player who wants to walk, and place the pads beside the arena.

The arena is as big as the game's board: Grid 16 needs 16 by 16 blocks, Grid 32 needs 32 by 32, and Strip 9 is only nine
blocks wide. See [the Arena chips](Modules-Arena.md). Keep three blocks of air above the floor: where something is in
the way, the game is drawn flat on the floor and the standing figures are left out.

A bus holds four seats in total, and an Arena Pad counts as one, just like a cabinet. Cabinet players and walkers can
play the same match.

## Playing on foot

![The arena from an Arena Pad](https://raw.githubusercontent.com/Neroland/neroarcade/main/art/gallery/neroarcade_gallery_11_arena_from_the_pad.png)

| Do this | In the game |
| --- | --- |
| Step on an Arena Pad | Take a seat (with [coin-op](Config.md) on, use the pad instead, so nobody pays by accident) |
| Jump | Ready, and rematch after the results |
| Walk | Your figure heads for the cell you stand on |
| Jump during a match | A |
| Sneak during a match | B |
| Look around | Aim, in twin-stick games |
| Walk off the arena | Leave, after three seconds |

Your figure moves at the speed the game sets, not at yours, so it can fall behind when you run. **Fast games are easier
to play seated at a cabinet**; slower games with a wide board suit walking best.

Scores from a pad count exactly like scores from a cabinet, on the same [leaderboards](Leaderboards.md).

## Redstone

A comparator reads the Holo-Projector: 0 with nothing on, 4 in the lobby, 8 during the countdown, 15 while a match is
played and 12 while the results are up. Use it to dim the lights, open a gate or ring a bell.

## Good to know

- The arena is drawn within 48 blocks. With several arenas close together, the two nearest show standing figures and the
  others are drawn flat.
- Breaking the projector ends nothing: the match goes on at the cabinet.
- Finishing a match on a pad completes the quest and the trophy **Larger Than Life**, when NeroQuests or NeroTrophies is
  installed.

## See also

- [Tournaments](Tournaments.md)
- [Multiplayer and the Link Bus](Multiplayer-and-the-Link-Bus.md)
