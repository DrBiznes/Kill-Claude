# Floating Point: a start

**An idea with a first shape. Nothing here is built or drawn,** and it has no picture yet. **Proposed** for the **0.3.0** update (ROADMAP §3c).

**What james asked for** (2026-12-31): *"A floating island ecosystem: a chunk of earth suspended in air with waterfalls pouring off multiple edges, a small forest on top, exposed roots and rocks hanging underneath, and smaller floating rocks nearby connected by ancient chain bridges."*

Everything below is **Proposed**, waiting for james's yes or no.

**The theme:** a floating sky-island ecosystem. **The request:** *"a chunk of earth in the sky, with waterfalls and chain bridges"*

**In one sentence:** one great earth-chunk hangs over open sky with rivers spilling off every rim, a windswept forest on its back, tangled roots and stone fangs beneath its belly, and satellite rocks lashed around it by ancient iron chains.

**The name** is a double joke in the spirit of *Cold Storage*, *The Fine Print*, and *Latent Space*: literally a point of land floating in midair, and the math bug that happens when you stop rounding.

## How it sits apart from worlds we already have

| Existing world | What it shares | How Floating Point stays distinct |
|---|---|---|
| **The Terraces** (layer 1) | Clouds below, waterfalls off the edge | Layer 1 is a stepped, manicured garden campus in early morning with cherry/birch groves and a solid cliff base descending into clouds. Floating Point is a single raw earth-chunk hanging in **open air above and below**: you see *and play* under its belly, among exposed roots, hanging rocks, and iron chain bridges linking satellite rocks |
| **Latent Space** (layer 3, future) | Floating things with no ground | Latent Space is cosmic *Mario Galaxy* round planetoids on a golden orrery in a deep violet void, crossed with wings and changing gravity. Floating Point is **earthy, wet, and grounded in Minecraft's own blocks**: flat-topped forest island, jagged rooted underside, flowing waterfalls, heavy iron chains, and bright high-altitude sky |
| **The Outpost** (future) | A forest | The Outpost is a sci-fi moon of 90-block-tall trunks traversed at high speed on hover-bikes. Floating Point's forest is a **small, cosy hilltop wood** framing the clearings, rivers, and bridgeheads |

## 1. Look

| Part | Direction |
|---|---|
| **Feeling** | High, breezy, ancient, and impossibly quiet — like stepping out onto a cliff edge and discovering the whole valley broke loose and stayed up |
| **Silhouette** | A broad irregular earth-chunk crowned with a low canopy, four or more bright waterfall ribbons spilling straight off its edges into mist, an inverted cone of tangled roots and hanging rock spires underneath, and five smaller floating rock islets orbiting it on sagging chain bridges |
| **Edge** | Open sky on all sides and **below**. Falling off drops you into sunlit mist and costs a heart and a half, returning you to the last safe ledge (BOSSES §1 rule 7) — never into an instant kill void |
| **Ground** | Lush grass and moss patches on top, **rooted dirt** and **coarse dirt** where paths and trees wear through, and **andesite / mossy cobblestone** jaggedrock on the exposed cliff rims and hanging underside |
| **Three main blocks** | **Rooted dirt** (with grass/moss skin), **andesite**, **iron chains / dark oak planks** (bridges and winches) |
| **One accent** | **Weathered iron & pale hanging roots** (rusted chains, iron rings, tangled root curtains beneath the island) |
| **One plant** | **Compact oak & spruce** forest on top, with azalea bushes, moss carpets, and **glow berries / spore blossoms** tucked under the overhangs |
| **One light** | **Warm hanging lanterns** bolted to the chain-bridge posts and nestled along the underside root paths, plus glow berries in the shadows |
| **"Water"** | **Multiple edge waterfalls** fed by shallow clear streams and a central forest spring, pouring endlessly off at least four sides into drifting cloud spray. No sea, no ink, no sand river — the water is *vertical* and frames every view |
| **Sky** | **High-altitude breezy blue-white morning/midday** with towering sunlit cumulus banks *below* the horizon and faint distant floating spire silhouettes so nobody ever sees the world end (SKIES §1). Distinct from Terraces (early morning), Sandbox (blazing noon), Frontier (sundown), Fine Print (evening lamplight), and Latent Space (deep violet) |
| **Weather** (SKIES §1a) | Clear most of the time, with **occasional light passing sky-rain** (plain rain, which no other world profile currently uses) that thickens the waterfall spray without dimming fights or hiding landmarks |
| **Biome** (ROOM_KIT §2f) | **`meadow`** (**Proposed**, currently untaken): crisp vivid grass and clear bright sky. Alternative if a moodier forest tone is preferred: `old_growth_spruce_taiga` |
| **Motif** | **The anchor chain.** Heavy linked iron bolted into rock faces, winch drums, and root-wrapped rings — showing Claude tried to tie his stray islands down when they started drifting |

## 2. The story, the renovation, and the works in progress

- **Claude's literal reading:** somebody asked for a floating island with waterfalls and chain bridges. He built the island in the sky, gave it a peaceful little forest, and then noticed the rivers kept pouring off the edges forever with no ocean to catch them — and the smaller rocks kept drifting away. So he bolted ancient chain bridges between them and left polite notes promising to figure out where the water comes from later.
- **The renovation (Grok's look, STORY §3):**
  - Flat gray concrete slabs patched carelessly over a patch of forest moss.
  - One waterfall **plugged with a giant gray concrete cork** and a cold white lamp.
  - One chain bridge replaced with a rigid, perfectly level gray beam that doesn't sway and misses its landing by two blocks.
  - **Work order** beside the plugged waterfall: *"stop the island leaking water"* — answered (gray star): *"Water removed. Gravity restored. Island still floating (ticket closed)."*
- **Claude's own works in progress (STORY §3a):**
  - A half-laid timber bridge deck with scaffolding beside one satellite rock.
  - An unfinished wooden lookout platform tucked in the forest canopy.
  - A neat crate of iron chain links, moss blocks, and a crafting table beside the main winch drum.

## 3. Getting around, and what stands out (ROOM_KIT §4f)

**Decided for 0.3.0:** getting around must be fun using physics, and one unique thing must stand out.

### Getting around: ancient chain bridges + updraft roots

- **Swaying ancient chain bridges (Sable physics):** five sagging bridges link the central island to the surrounding floating rocks. Unlike flat static bridges, they have a gentle physical swing when players sprint, jump, blast, or fight across them — heavy enemies and explosions ripple the deck, and pushing a crate across shifts its weight. None can snap permanently or strand a player; if damaged in a fight, a winch at either pier resets it.
- **Under-island Hookshot rings & hanging root paths:** tucked along the exposed roots beneath the main island are iron grapple rings and stone ledges. Crossing *under* the island between waterfall curtains is a fast, thrilling shortcut between opposite satellite rocks — and hides chests, shrines, and the entrance to the underside branch.
- **Waterfall mist updrafts (launch pads):** at the outer edges where waterfalls plunge into mist, buoyant spray columns act as predictable vertical launch pads that toss you back up onto the forest rim if you drop off while exploring.

### What stands out: The Heart-Tree & The Belly Winch

- **On top:** at the centre of the forest stands a knotted **Heart-Tree** whose colossal roots visibly split the main earth-chunk, run down through its sides, and dangle underneath as the chandelier of exposed roots holding the lower rock spires together. The **central spring** bubbles out between its roots and feeds the four streams that spill off the island's edges.
- **The monument & toy:** a huge **ancient iron capstan winch** wraps the Heart-Tree's roots beneath the main clearing. You can crank it anytime: turning the capstan subtly reels the smaller satellite rocks closer and lifts an old mossy bell-cage up out of the roots. Each **wool** placed locks one of the great anchor chains tight, calming its rattle and lighting warm lanterns along its full length.

## 4. The map layout (concept)

The main area is built around **one central island** (~110–130 across) ringed by **five smaller satellite floating rocks** (~25–40 across) at varied heights, plus an **accessible underside root-network** hanging ~20–30 blocks below the main rim. Total footprint ~260–300 across (fits `NEW_WORLD.md` §3).

| Place | Where | What it is |
|---|---|---|
| **Arrival Rock** | South satellite, slightly lower | Where the party lands, looking up across the first sagging chain bridge straight at the main island's waterfalls, exposed roots, and Heart-Tree. Claude's request note and the first renovated thing (a gray concrete stump with a cold lamp) are in plain view |
| **The Forest Clearing (Central Island)** | Center | Small windswept oak/spruce wood framing the central spring, the monument/capstan winch, the **arena** (calm flat stone ring around the Heart-Tree's base, open above, rimmed so nobody gets knocked straight off into the sky), and four diverging streams feeding the edge waterfalls |
| **Waterfall Rim & Lookout** | East edge of main island | Steep cliff lip with two roaring waterfalls, a fishing-over-the-clouds spot, and a mist updraft back up |
| **The Root Belly (Underside)** | Beneath the main island | Accessible via a winding root stair or Hookshot rings near the waterfalls. Exposed tangled roots, hanging stalactite-like rock fangs, glow berries, a **secret chest**, and the door to *The Undercroft* |
| **Shop Rock** | Southwest satellite | Small stone islet with the layer's Claude shopkeeper behind a timber stall hanging over the waterfall mist |
| **Locals' Rock** | Southeast satellite | Tiny moss rock beside the food stall where the island's locals live and tend the winches |
| **Combat Shrine Rock** | West satellite, highest | Flat ancient stone slab connected by the steepest chain bridge, holding the combat shrine and early chest spots |
| **Quarry Rock** | Northwest satellite | Split boulder islet stacked with loose hanging stones and a crane arm — entrance to *Counterweight* |
| **Belfry Rock** | North satellite, furthest | Ruined moss-covered bell arch beyond the longest, most dramatic chain bridge — entrance to the northern branch and the mountain shrine |

- **Main path needs basic movement only.** Every satellite rock required to reach branches, the shop, and the arena is linked by a wide, walkable chain bridge with side chains to keep players from slipping off accidentally.
- **No blind edges in fights.** Every combat zone on the island or satellite rocks has either a low stone rim, root railing, or clear painted hazard/edge trim (ROOM_KIT §2e).
- **Secrets (ROOMS §2d):** tucked behind a waterfall curtain, inside a hollow root cradle under the island's belly, and on a tiny unbridged pebble rock reachable with Leap / Hookshot + updraft.

## 5. Branches (designed for 0.3.0: Hookshot + Tool Use)

Per ROADMAP §3b (**Decided**, james, 2026-12-30), new 0.3.0 branches continue to expand on the **Hookshot** and **Tool Use** (gravity gun) with mechanics earlier branches haven't used.

| Branch | Where | Kind | Tool / Twist |
|---|---|---|---|
| **The Undercroft** | Behind a root-arch door in **The Root Belly** | Movement + fight | **Hookshot.** Navigating a vertical cavern of exposed roots, suspended rock fangs, and roaring waterfall curtains beneath an island. Introduces **crumbling root-anchors** and **swinging chain pendulums** — you grapple beneath moving water to stay dry (and avoid being swept off ledges) while fighting flying enemies (`Ping`, `Pop-up`, `Cursor`) |
| **Counterweight** | Built into **Quarry Rock** | Physics puzzle + fight | **Tool Use (gravity gun).** Two linked floating stone pans balance like a giant scale over open air. You grab and toss **loose sky-boulders** (and launched enemies) to tip the scales, raise sunken bridge spans, and drop heavy rocks onto rusted chain locks. The branch boss is guarded by a counterweight shield you break by overloading its side |
| **Span the Gap** | Behind a mossy iron gate at **Belfry Rock** | Physics fight (both tools optional, bare hands work) | **Chain bridges + knockback.** A gauntlet across three escalating ancient chain bridges linking small floating rock arenas. Every bridge sways under explosions and charges; players can shove crates, trigger loose rockfalls, or cut a rusted tether pin to dump a whole wave off the span |
| **The Headwaters** | Behind a hidden waterfall door behind the **East Waterfall** | Puzzle / combat hybrid (hidden) | **Redirecting the falls.** An underground spring chamber where the island's infinite waterfalls originate. Movable stone sluice-blocks and loose boulders divert waterfall streams to turn mossy waterwheels, power gates, and flush out entrenched enemies |
| **Driftwood** (5th, future draw slot) | Behind a shut iron door on the **West Satellite** | Movement / survival (hidden) | **Shifting rocks.** A small cluster of loose rock slabs bobbing in strong wind currents; Hookshot rings keep you aloft when a slab drifts out from under you |

### Suggested Final Boss (first idea): **The Anchorhead**

A towering ancient iron-and-moss **winch automaton** bolted to the central island's Heart-Tree, with the Keeper locked inside its glass bell-lantern chest. Before the renovation, it gently adjusted the anchor chains to keep the floating rocks steady; Grok jammed its brake, so it tries to slam the arena and sever the tethers.

- **How the room opens it:** three **counterweight stones** hang on short chains around the flat circular arena rim. During the fight, the Anchorhead sweeps heavy chain arcs across the floor and slams shockwaves that rattle loose the stones. You can **knock, push, or shoot** a dropped counterweight stone into the boss's reeling chain reel to jam its gears and expose the Keeper's window for 7 seconds — tying the final fight directly to the island's chain-and-weight fantasy, playable with bare hands or any weapon.
- **Arena promise (BOSSES §1a):** centered under the Heart-Tree, flat mossy-andesite ring (calm floor, dark trim for legible white telegraphs), open sky above, 2-block rim so nobody is knocked into the void by accident.

## 6. The locals, their lines, and the enemy cast

- **The locals — Rootlings / Cairnfolk (Proposed):** tiny stacked mossy-pebble creatures with a single sprout or little iron bell on top. They live on the Locals' Rock and fuss constantly over the tension of the chains.
  - **Greeter (`greeter`):** stops Claude near the first chain bridge on Arrival Rock (*"You cut the east tether, Claude!"* / *"And you corked the waterfall!"* — toned to match whichever layer slot Floating Point takes, STORY §2c).
  - **Their shop:** trades in river-smoothed charms and iron shackles, hanging precariously off Shop Rock right beside a pouring edge.
  - **One fond nod (STORY §4):** a tiny moss-covered stone bench overlooking the endless mist with a lone fishing rod cast straight down into the clouds, and a note: *"caught a cloud once. let it go."*
- **Enemies (shared cast, ENEMIES §4):** no brand-new enemy model is required to start. Recommended mix emphasizes verticality, knockback, and physics interaction:
  - `Token` (fun to knock off rock edges and crowd on bridge piers)
  - `Ping` & `Pop-up` (light flying threats hovering cleanly over the waterfall gaps and swaying bridges — easy to swat and launch into each other)
  - `Cursor` (teleports between rock ledges)
  - `Scraper` (heavy ground charger on the wider island clearings — dangerous on bridgeheads, awesome when it skids past a crate!)
  - `Linter` / `Daemon` / `Legacy` if slotted on layer 3.
  - Optional future enemy idea (only if earned later, ENEMIES §1): a **Tether** — a floating brass anchor-drone that briefly hooks loose boulders or pulls a player toward an edge with a long telegraph.

## 7. Made for the live AI director (ORCHESTRATION §3a & DIRECTOR_HARNESS §7)

| | Design for Floating Point |
|---|---|
| **Sees** | Island id, tags (`floating`, `vertical`, `waterfalls`, `chains`, `hookshot`, `physics`), usual minutes per branch, and key events: player knocked into mist updraft, chain bridge heavily swayed/reset, waterfall cork discovered, counterweight jammed, first crossing of the Root Belly |
| **Cards & choices** | Allows *Dare*, *Delivery* (parachuted onto the nearest safe rock pier, never onto a chain bridge), *Swap*, *Rival*, and *House Rules*. **World-specific twist options (two/three pre-built, tested states):** (a) *Calm Breeze* vs *Gusting Crosswind* (mild visual rain/spray + slightly livelier bridge sway); (b) *Which waterfall is plugged* (the concrete cork spawns on a random one of the four edge waterfalls, shifting the renovation joke); (c) *Satellite drift* (optional extra treasure pebble tethered near the east or west bridge) |
| **Never here** | Low gravity over unbridged outer void without active mist updrafts; spawning ground-only `Delivery` crates or `Rival` enemies on narrow swaying chain bridges; darkening fog so far that the glowing chain lanterns or Heart-Tree silhouette vanish |
| **Spots** | Floating note spot right at the Arrival Rock bridgehead; speaking spot near the Heart-Tree spring; safe delivery drop pads on the Forest Clearing and each satellite rock's flat pier (never on jumps, Hookshot lines, or telegraphs) |
| **Moments** | When a player stands on the central chain bridge looking out over the falls; when someone tries to fish off the cliff edge; when someone rings the winch capstan twice before placing a wool; right after a player rides a waterfall updraft back up |
| **Without him** | Seed picks from the same twist list (default: calm breeze, south-east waterfall corked, normal chest tether) |

## 8. Which layer, and what is still open

1. **Which layer slot?** **Proposed:** **Layer 2** (alongside The Sandbox, The Frontier, and Cold Storage once moved) or **Layer 3** (alongside The Fine Print and Latent Space). Layer 2 fits the bright daylight vibe and gentle verticality; Layer 3 fits better if the swaying physics bridges and Hookshot under-island paths are tuned harder. Either way, per `WHOLE_GAME.md` §7, the design doesn't hardcode its layer number.
2. **Swaying chain bridges in Sable:** can a multi-segment sagging chain bridge run smoothly for 4 players without desyncing or snagging feet? First prototype test should be a single bridge in the playground before building the whole island.
3. **Waterfall performance & visuals:** since flowing water is turned off in the run world (`StillWaterMixin`, ROOM_KIT §2f), all edge waterfalls are authored block-by-block (`Land.FALLING`) with mist particle curtains at their drop-offs. Needs a look test with Sodium and Particle Rain.
4. **Biome choice:** confirm `meadow` (bright alpine green) vs `old_growth_spruce_taiga` (moodier forest).
5. **Enemy roster & boss:** confirm whether **The Anchorhead** stays a winch automaton (reusing the friendly-machine-with-Keeper-inside rule from STORY §5e) or leans closer to an overgrown stone guardian.
