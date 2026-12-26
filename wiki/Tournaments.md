# Tournaments

A **Tournament Desk** runs a tournament on one Link Bus: players sign up, the desk calls each match, and the best three
get their prizes and a cup.

![A Tournament Desk with its bracket](https://raw.githubusercontent.com/Neroland/neroarcade/main/art/gallery/neroarcade_gallery_12_tournament_desk.png)

| Item | Recipe | What it does |
| --- | --- | --- |
| **Tournament Desk** | Gold ingot, Marquee Screen, gold ingot; Nero Alloy, chest, Nero Alloy; three iron ingots. | Runs the tournament. Holds one cartridge and nine prize stacks. |
| **Champion's Cup** | Won, not crafted. | A trophy in gold, silver or bronze. |

## Running one

1. Cable the desk to a [Link Bus](Multiplayer-and-the-Link-Bus.md) with at least one cabinet, and leave the cabinet
   empty. For a two-player game the bus needs two seats: cabinets, [Arena Pads](Holo-Arena.md) or one of each.
2. Open the desk and put the **cartridge** in its slot.
3. Add **prizes** if you like. Each place has its own three slots.
4. Press **Open sign-up**. You are the organiser now. The desk puts the cartridge into the cabinet for you.
5. Players open the desk and press **Sign up**. Sign-up closes after five minutes, or when you press **Start now**.

The desk tells players in chat when it is their turn. They have **60 seconds** to take a seat; a player who does not
loses that match. Only the called players can take a seat during a match, and everybody can follow the bracket on the
desk.

## Two kinds of tournament

| The game | How it is played | Players |
| --- | --- | --- |
| **Two-player versus** | A knockout: the winner of each match goes on. Spare places are free passes to the next round. A draw is played again, twice at most; after that the earlier sign-up goes through. | 4 to 16 |
| **One-player** | A score attack: everyone plays three runs in turn, and the best one counts. A tie goes to the earlier sign-up. | 2 to 16 |

Turns, co-op, and versus games for more than two players can't be used, because they have no fair one-against-one
result.

Matches count for the [leaderboards](Leaderboards.md) as usual.

## Prizes and cups

![The three Champion's Cups](https://raw.githubusercontent.com/Neroland/neroarcade/main/art/gallery/neroarcade_gallery_13_champions_cups.png)

Winners get their prizes and a **Champion's Cup** straight into their inventory. A player who is offline at the end gets
no cup, and their prizes stay in the desk for the organiser.

A cup is a decoration. Use it to read it, and sneak-use it to wipe the name. It names the game, and it names the winner
**only if they turned credit on** with `/neroarcade privacy credit on`. Wiping is final.

With NeroEconomy, a server can also allow a **prize pot**: the organiser sets an amount before opening sign-up, and the
winner is paid from the organiser's own balance. It is off until a server owner sets `economy.tournamentPotMax`. There
are no entry fees.

## Good to know

- The desk remembers entrants only while the tournament runs. **A server restart cancels it.** The cartridge and the
  prizes are saved.
- A tournament ends after two hours at the latest.
- Nobody can mine the desk while a tournament is on.
- The organiser can press **Cancel** at any time. Prizes stay in the desk.
- **Withdraw** takes you out. After the start, you forfeit your remaining matches.
- The desk shows entrant numbers, never names.
- Winning completes the quest and the trophy **Champion**, and ten wins the trophy **Undisputed**, when NeroQuests or
  NeroTrophies is installed. The statistics screen counts your wins too.
- `tournament.enabled=false` stops desks from opening sign-ups. See [Config](Config.md).
