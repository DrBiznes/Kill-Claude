# The older melee skills in the pixel kit

The effects of the skills made before the kit, redrawn with its shapes ([../melee-kit.md](../melee-kit.md)). How they play, their numbers
and their tests are as before. Dust rings, balls of motes and smooth lines are gone. Block crumbs stay.

| Weapon | Tier | What one sees now |
|---|---|---|
| Brute Force | Common, steel | A glint over the club when it is full. The blow is a plain downward swipe and crumbs; a full one adds three cracks, a short running ring and chips |
| Backslash | Common, steel | One wide white swipe that stays where it was made while you leap back |
| Pointer | Common, steel | Chevrons running ahead of the charge, crumbs under the feet |
| Git Pull | Common, steel | Square iron links from the hand with a drawn hook at their end, chips where it bites |
| Tab and Shift | Uncommon, teal | Two cuts across from each other that go round with the dance |
| Force Quit | Uncommon, ember | A downward slash and a crack. Whoever is ended gets a drawn window with its cross over their head |
| Ping | Uncommon, teal | Chevrons along the way out and back, a signal drawing over whoever answers |
| Singularity | Legendary, night | The edges go dark, a maw as wide as the pull turns on the floor, a black sun stands in the sky, dust rains, cubes circle in. The great sword hangs ahead. Then spikes, cracks to the edge of the maw, bolts and eight swords falling in a ring |
| Hard Fork | Legendary, teal | Gloom and rain of light, lightning closing in, the giant trident, then forks of cracks with spikes, bolts at every split and drawn tridents rising and falling there |
| Reply All | Legendary, teal | Swings are a doubled crescent with letters fluttering off. Caught letters circle overhead. Sent together: gloom, a great @ on the floor and in the sky, eight pillars with bolts, and letters raining over 20 blocks |

Grander by tier: a Common shows steel and crumbs only, an Uncommon one colour and one drawing, a Legendary darkens the arena and fills it.

Ban Hammer, Legacy Code, Daisy Chain and Cron Job are not touched here, nor Zero Latency.

## In the code

- `kit/OldArt` holds the drawings of the weapons that have no `MeleeWeapon`. Effects name them `<id>:<drawing>`.
- `Fx.orbit` can circle a drawing instead of cubes.
- `MeleeFxScript` (the pictures) now also takes shots at 40 and 50 ticks, holds Brute Force to full, puts shots about Reply All, lowers
  somebody's health for Force Quit, and stands Ping, Git Pull and Hard Fork back on open floor.
