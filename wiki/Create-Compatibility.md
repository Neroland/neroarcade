# Create Compatibility

Since 0.7.0, NeroArcade ships optional data for [Create](https://github.com/Creators-of-Create/Create): a block tag
that tells Create's contraptions (mechanical pistons, bearings, gantries, rope pulleys, carts and the like) which
NeroArcade blocks they must leave where they are.

It is **data only**. NeroArcade has no dependency on Create, adds no block, item or recipe for it, and changes nothing
when Create is not installed: the tag lives in Create's own namespace and is only read by Create.

## Which Create versions

Create ships for Minecraft 1.20.1 (Forge, and Create Fabric) and Minecraft 1.21.1 (NeoForge). The tag is in every
NeroArcade build, so it takes effect wherever Create itself is installed; on every other Minecraft line it is simply
unused.

## Blocks a contraption will not move

A contraption lifts a block out of the world and puts it back somewhere else with a copy of its saved data. NeroArcade
keeps its live games in memory by position: a Link Bus records every cable, cabinet and marquee on it by position, and
a seated player's seat (at a cabinet, or test-playing at a Game Bench) is claimed by the block's position. A
contraption moves the block without going through those records, so a bus could keep members that are gone, or a
player could stay seated at a spot where nothing stands. These blocks are in `create:non_movable`, so Create will not
move them:

| Block | Why it stays put |
| --- | --- |
| Arcade Cabinet | Seats are claimed by its position, and a bus host or node is a bus member by position; a move mid-match would strand the players and the match. |
| Link Bus | The hub records its bus members by position and runs the bus's discovery from where it stands. |
| Link Cable | A bus member by position; moving one would leave the bus's topology out of date. |
| Marquee Screen | A bus member by position; it shows the bus's board from there. |
| Game Bench | A test play claims the player's seat and the awake slot by the bench's position. |

The Cartridge Duplicator and the Arcade Exchange kiosk move with a contraption as normal: the duplicator keeps its
slots and copy progress in its own saved data, and the kiosk holds no items (each viewer's tray belongs to their open
screen).

## Moving one anyway

Break the block and place it again where you want it, the same as without Create. A cabinet, cable or marquee placed
again is found by the Link Bus it touches.

## For pack makers

The tag file is `data/create/tags/block/non_movable.json` with `"replace": false`, so a data pack can add to it.
Removing a NeroArcade block from it is not supported: the reasons above still apply.
