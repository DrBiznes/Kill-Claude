# Branch jobs

**DRAFT. Nothing here goes out** until james has played The Sandbox whole. james: "i think we could also have gemini work on combat branches unique and procedural system too" (2026-12-27).
Which jobs there are and what is in them is **Claude's call**.

Each row is a job for one agent, without the rest of its world. It is finished when it can be played from the playground. Its door in a world comes later, once james likes it. Rules, checks and pull requests: [../dev/OTHER_AGENTS.md](../dev/OTHER_AGENTS.md).

| # | Job | Kind | Where its design is | Its code | Size |
|---|---|---|---|---|---|
| **J1** | **The Rink** | Handmade combat branch | [Cold Storage](cold_storage/README.md) §4c, with §1 (three rules) and §7 | `rooms/content/branches/rink` | Six rooms, one boss |
| **J2** | **Finders Keepers** | Handmade combat branch | [The Cache](cache/README.md) §7c, with §1 (three rules) and §8 | `rooms/content/branches/finders_keepers` | Six rooms, one boss |
| **J3** | **The Cold Store** | Room set | §2 below | `rooms/content/sets/cold_store` | Ten rooms, two bosses |
| **J4** | **The Engine Room** | Room set | §3 below | `rooms/content/sets/engine_room` | Ten rooms, two bosses |

**Order:** J1 or J2 first. A set only after a handmade branch by the same agent has been played and liked: a set is ten rooms of the same quality, and its mistakes come ten times. J3 waits for J1 in any case, because it takes over its idea in a simple version.
**Two agents never share a job.** Whoever takes a world does not also build its J1 or J2 a second time: the world uses the finished branch.

## 1. What every job hands over

**A handmade branch**

1. Rooms in the order introduce, practise, twist, breather, exam (ROOMS §4a). One idea, told in a sentence, in every room and in the boss.
2. The numbers from its design as constants in one place, so that james can say "further" and somebody changes one line.
3. The boss's fight on a stand-in, three rounds, opened by every starting weapon from the place a player stands (BOSSES §1).
4. A board in the playground: whole branch, each room, the boss alone, the boss from each round.
5. A robot from door to wool, game tests for its one idea, pictures of every room.
6. A page `README.md` in `docs/layers/branches/<id>/`: how it works, what is tested, what is open.

**A room set** on top of that

- **Read [FIREWORK_SHED.md](../sets/FIREWORK_SHED.md) first and copy its way:** one `RoomSet`, rooms as methods on a `Piece`, one doorway at `(0, 1, 0)` going north, roles filled by the seed. Its §3 has the checks.
- **At least:** one first room that teaches the twist, six fights, two breathers, one room before the boss, two boss rooms.
- **The twist is simple and works in any order.** It needs no teaching beyond the first room.
- **No loose bodies, lifts, chests, ziplines or launch pads:** the generator refuses them today. Don't change the generator.
- **300 layouts pass the level checks,** and eight pass with a robot. A layout that fails is a bug in a room. Mend that, don't skip the seed.
- Plain inside (ROOM_KIT §3c). The work goes into rooms that fight differently.
- Its page is `docs/sets/<SET>.md`, on the shape of the Firework Shed's.

**Themes that are taken:** the Firework Shed (powder kegs). "Build the combat branch generator" makes a second set; its theme gets added here before J3 or J4 goes out, and one that is too close to it is changed.

## 2. J3: The Cold Store

The walk-in freezer where Claude keeps what doesn't fit into the snow: shelves, plastic curtains, pallets, breath in the air. Belongs to Cold Storage.

**The twist: slick floors.** Marked lanes and patches of clear ice, always between walls or shelves. On them you slide, and enemies that are hit slide on until something stops them: 8 for the wall, 8 for both if it is another enemy. The numbers are The Rink's. No stones here.

| Role | Ideas. Better ones are welcome |
|---|---|
| First | One slick lane, one paper-thin ice wall at its end, and a sack to hit down the lane. The wall breaks |
| Fights | A cross of two lanes with shelves in the corners · A slope that ends in a pit, which costs enemies their life and you a heart and a half · Islands of grip in a slick floor · A ring round a block of shelves · A narrow aisle with shooters at the end and doorways at the side · Two floors, the upper one with a slick edge |
| Breathers | The packing table, with supplies and a window · A shelf slalom to slide down, nothing to win |
| Before the boss | The coat rack. Supplies |

**Cast:** Token, Ping, Uploader, Scraper, Fork, Daemon, later Drift.

| Boss | How it opens | Three attacks | Round 1, 2, 3 |
|---|---|---|---|
| **The Forklift,** eager, on small wheels. Bolted on: a gray crate it carries as a shield. Room: patches of slick and grip, 34 by 34 | It rushes at you, and only on grip can it brake. Lure it over a slick lane: it spins, drops the crate, 6 s open | **Rush** 1.0 s, a line, 4. **Pallet:** sets one down as a wall, 0.8 s. **Horn:** a ring along the floor, 1.0 s, 2.4 | Wide lanes · its pallets cover part of them · it lays grip over one lane after each rush |
| **The Compressor,** a round machine that hums to itself, fixed in the middle. Bolted on: a gray grille over its fan. Room: slick ring, 36 across | Send something into its fan: every enemy that slides into the opening jams it. Two jams, and the grille flies off, 6 s open | **Gust:** pushes everybody outwards, 1.0 s. **Icicles:** four circles, 1.0 s, 3. **Cold beam:** turns slowly once round, 1.2 s, jump, 3 | It stands still · it turns, so the opening moves · two gusts in a row, and Tokens come from two sides |

Freed: the Forklift lifts the wool down from the top shelf. The Compressor blows it out, with a rubber duck.

## 3. J4: The Engine Room

Below the wreck, with everything still under steam: copper pipes, gauges, gratings, plank floors. Belongs to The Cache.

**The twist: steam.** Valves with a wheel, at walls and on posts. Hit one, with any weapon: the pipe shakes for 0.8 s, a white field shows on the floor or wall, and a jet comes out for 2 s. It throws enemies 7 far or 6 up and does 10. A player it only pushes, for 1. After 6 s the valve is ready again and glows softly.

| Role | Ideas. Better ones are welcome |
|---|---|
| First | One valve, one grating, a crate lid stuck in the door above it. The jet throws it out |
| Fights | A gallery round a pit, jets that blow across · A corridor with jets from both sides, one after the other · Gratings in a chessboard floor · A tall boiler in the middle with four valves · Two floors: the lower one's jets come up through the upper one's gratings · A bridge with a jet from below at its middle |
| Breathers | The stoker's bench, with supplies and a kettle · An organ of eight pipes to play on |
| Before the boss | The gauge wall. Supplies. All needles point the way |

**Cast:** Token, Pop-up, Speculator, Linter, Crawler, Daemon.

| Boss | How it opens | Three attacks | Round 1, 2, 3 |
|---|---|---|---|
| **The Kettle,** stout, on three feet, always about to boil over. Bolted on: a gray lid, screwed shut. Room: 34 across, six gratings, a valve for each on the wall | A jet from below while it stands on a grating: it goes over on its back, the lid springs up, 6 s open. It stops for a moment before each attack | **Spout:** a cone of steam, 0.9 s, 3. **Stamp:** a ring along the floor, 1.0 s, 2.4. **Boiling drops:** five circles, 1.0 s, 2.4 | It walks over gratings by itself · it goes round them, so lure it · it closes a valve for 10 s with each stamp |
| **The Pressure Gauge,** a round face with a needle, rolling on its rim. Bolted on: a gray pipe collar with four hoses. Room: a square of 34, a valve in each corner | Too much pressure: open all four valves within 12 s. The needle goes past red, the collar bursts, 6 s open. The needle shows how far you are | **Roll:** along a line, off a wall once, 1.0 s, 4. **Needle:** throws three in a fan, 0.8 s, 2.4. **Vent:** a jet out of one corner, 0.8 s, 3 | Valves stay open · it rolls to one and shuts it · it shuts them two at a time, but its roll can be steered |

Freed: the Kettle makes tea and keeps the wool warm under its lid. The Gauge points at the wool. It has always pointed at the wool.

## 4. Models for these

The Goalkeeper and The Magpie are in their worlds' lists. For the sets: The Forklift, The Compressor, The Kettle, The Pressure Gauge, and a valve with a wheel if the Greenhouse's doesn't fit. They go into the queue (ENEMIES §8) when their job goes out, not before.
