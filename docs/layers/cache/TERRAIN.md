# The Cache — Terrain & Stand-in Massing (Step 2)

First-pass land and stand-in massing for layer 3's world, **The Cache** (`docs/layers/cache/README.md` §12 step 2). Everything standing on the 14 plots is a stand-in in `CacheMassing.java` and is omitted when `Cache.build(true)` (`bare`) runs.

## Topography

- **Origin & biome:** `(0, 48, -3072)`, `Biomes.WARM_OCEAN`. Pit volume `(-300, -32, -300)` to `(300, 10, 300)` with solid terrain down to `y = 12`.
- **Cavern & ceiling:** Round cavern wall at radius `140` sculpted with `CachePalette.ROCK` (calm deep prismarine in few wide, slowly undulating uneven beds, with muted tuff/stone only in a few broad pockets) and a domed `CachePalette.CEILING` (`y = 170` near the center tapering smoothly to `y = 110` at the outer wall, keeping >= 80 blocks clear over `tall_spot`).
  - When `!openRoof`: circular skylight hole of radius `38` over `(0, 0)` with hanging stalactites/kelp curtains and 3 slender vertical waterfalls (`(-36, -16)`, `(0, -39)`, `(36, -16)`) falling from the hole rim onto the mound's back and flanks.
  - When `openRoof`: ceiling dome omitted above `y = 95` so the entire cavern floor, lagoon, shelf, and stand-ins can be photographed from above.
- **Mound, lagoon & causeway:**
  - Central mound flat at `y = 48` out to radius `45.5`.
  - Lagoon ring (`46 <= r <= 57`) carved to `y = 38` with ankle-deep source water at `y = 39`, and a walkable sandy outer bank sloping smoothly from `y = 38` up to `y = 44` over `r = 57..62` so nobody is trapped.
  - Dry south causeway (`|x| <= 5`, `z = 34..64`) rising gently from `y = 44` at `z = 60` to `y = 48` at `z = 47`, always dry at low and high tide and never more than a 1-block step.
- **Entry ledge & ramp:** Wooden ledge at `(0, 58, 126)` with a wall crack behind it and a 9-block-wide dark-oak stair descending north (`z = 115..102`) from `y = 58` to `y = 44`.
- **NE shelf & wall stair:** Elevated smooth-stone shelf at `y = 78` around `door_high` `(96, 78, -84)` with a west landing covering `VISITS "shelf"` `(84.5, 79, -84.5)`, reached by a continuous walkable stone stair hugging the east cavern wall (`r = 126..132`) from `(126, 44, 31)` up to `(106, 78, -74)`.
- **Grotto & long stair:** Underground stone chamber at `y = 26` spanning `reroll_shrine` `(74, 26, -112)` and the space beneath `diving_bell` `(56, 26, -88)`, keeping a solid roof below `y = 44` and `reroll_shrine` flat and dry in `bare = true`. A shallow 1-block-deep glowing grotto pool (dark prismarine & sea lantern floor at `y = 25`, water at `y = 26`) wraps the north, east, and south-east rim outside the shrine plot, fed by two slender back-wall waterfalls (`(85, -118)` and `(85, -106)`). Reached by a lighted 5-block-wide stone stair descending from sand `(30, 44, -112)` east to `(66, 26, -112)` at 1 block down every 2 blocks.
- **Safety & colour rules:** All falling sand is settled onto sandstone (`Cache.settle`), `client/SeaLight` lights the cavern floor while warm lanterns mark paths and doorways, and teal/blue/purple/red/gold stay off walkable fight floors.

## All 14 Plots (`Cache.PLOTS`)

| Plot | Kind | Center `(x, y, z)` | Radius | Faces | Approach (feet) |
|---|---|---|---:|---|---|
| `entry` | `ENTRY` | `(0, 58, 126)` | 9 | `NORTH` | `(0, 59, 116)` |
| `combat_shrine` | `SHRINE` | `(40, 44, 106)` | 11 | `WEST` | `(28, 45, 106)` |
| `food` | `SHOP` | `(-30, 44, 102)` | 5 | `EAST` | `(-24, 45, 102)` |
| `tide_wheel` | `LANDMARK` | `(16, 44, 74)` | 4 | `WEST` | `(11, 45, 74)` |
| `shop` | `SHOP` | `(66, 44, 64)` | 8 | `WEST` | `(57, 45, 64)` |
| `wide_spot` | `BRANCH` | `(-88, 44, -33)` | 24 | `EAST` | `(-63, 45, -33)` |
| `tall_spot` | `BRANCH` | `(98, 46, -14)` | 22 | `WEST` | `(75, 47, -14)` |
| `door_west` | `BRANCH` | `(-106, 46, 52)` | 10 | `EAST` | `(-95, 47, 52)` |
| `door_east` | `BRANCH` | `(110, 46, 54)` | 10 | `WEST` | `(99, 47, 54)` |
| `door_north` | `BRANCH` | `(0, 46, -116)` | 10 | `SOUTH` | `(0, 47, -105)` |
| `door_high` | `BRANCH` | `(96, 78, -84)` | 10 | `WEST` | `(85, 79, -84)` |
| `diving_bell` | `TRAVEL` | `(56, 44, -88)` | 14 | `SOUTH` | `(56, 45, -73)` |
| `mountain_shrine` | `SHRINE` | `(-34, 44, 64)` | 5 | `EAST` | `(-28, 45, 64)` |
| `reroll_shrine` | `SHRINE` | `(74, 26, -112)` | 4 | `WEST` | `(69, 27, -112)` |

## Stand-ins (`CacheMassing.java`, `!bare` only)

- **Giant chest:** `(0, 0)`, `66 × 62` (`x -33..33`, `z -31..31`), `y = 49..72`, dark oak with gold trim, south lock with 3 keyholes at `z = 32`, arched lid (`y = 73..86`) on 4 chains up to the skylight rim, open flat dark-oak arena (radius 26) inside at `y = 48`.
- **Hanging shipwreck:** Hull over `x -118..-59`, `z -52..-14`, `y = 54..74` with masts, tattered sails, portholes, and 4 chains up to the ceiling; sand underneath (`y = 44`) kept completely clear.
- **Copper pump house:** Upgraded pump tower on `tall_spot` `(98, 46, -14)` with a wider stepped stone-brick/copper foot (`r = 16 -> 12`), riveted waxed-copper shaft with glowing portholes, 4 big flanged 3×3 intake/outflow pipes arching out and plunging into the sand, a large external spoked flywheel (`r = 8`) on the SW flank facing the cavern center, and a pitched conical copper roof (`y = 88..102`) with overhanging eaves and a glowing lantern cupola (`y = 102..114`).
- **Diving bell & blue hole:** Radius-8 shallow reflective blue pool stand-in at `(56, 44, -88)` (water at `y = 43` over dark prismarine at `y = 42`, flush with the sand; Step 3 replaces this with the deep diving-bell shaft to `y = 26`), and a waxed-copper diving bell hovering at `y = 54..63` on a chain up to the ceiling.
- **Door hatches:** Round rock-ringed waxed-copper hatches with wheels at `door_west`, `door_east`, `door_north`, and `door_high`.
- **Grotto sunken anchor:** Giant half-buried weathered copper and deepslate ship's anchor leaning against the far east grotto wall (`x = 82..86, z = -117..-107, y = 26..37`) behind the glowing pool, draped with hanging moss and warm lanterns, visible straight ahead from the grotto stair door.
- **Flora:** Dry-safe single-colour coral clusters hugging the outer cavern walls, and tall slender swaying kelp stalks (`height 8..20`, walls tapering to green stained glass panes) grouped in 6 distinct dense stands with wide open pale sand between them via `CachePalette.kelpColumn`.

## Cameras

`arrive`, `hero`, `map_above`, `cavern_high`, `lagoon`, `wreck`, `pump_house`, `shelf`, `grotto`, `doors` (plus `open_roof.png` rendered with `openRoof = true`).

## Checked / Unchecked

- **Checked:** `./gradlew build` and `./gradlew levelViews -Plevel=cache` (`0 problems`; `arrive.png`, `hero.png`, `pump_house.png`, `grotto.png` inspected).
- **Not checked:** No human has walked the land in-client or judged cavern scale, lighting feel on Moody/Bright, or frame rate.

## For the detail pass

- Replace the stand-in chest lid, lock, and interior rim with the staged opening animation and Collector arena details (`README.md` §4).
- Wire the diving bell lift, deep water shaft, swinging physics, and dry-interior water-window effect (`README.md` §5, Step 3).
- Add the six movement secrets (Leap, Wall Kick, Slam), the leaning anchor, cannon on wheels, barrels, and Claude/Grok storytelling details (`README.md` §2, §6, §10).
- Tune `RunSky` green cavern haze and sunlight shaft once the cavern is viewed in-client.
