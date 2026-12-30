# Cold Storage as a layer 2 world: what it needs

**The plan** (**Decided**, james, 2026-12-28): after the 0.1.0 playtest, layer 2 is The Sandbox or Cold Storage, and layer 3 is [The Fine Print](fine_print/README.md). The Cache was to stand beside it and left the game in 0.2.2. **Until then nothing changes.** Cold Storage stays layer 3 in 0.1.0, and nobody edits it for this.
Everything below is what the move takes, found on 2026-12-28 by reading the code and by trying it once in a throwaway copy of the trunk at `dabc78ce`: route and cast changed, the whole `runGameTestServer` run.

## 1. What the trial said

It compiled, and all required tests passed but one, `aLayerPaysForMostOfIt` (since 0.2.2 `aLayerIsBoughtOutWithAllOfIt`, with other targets):

| A party of one on layer 2 | Earns | Of what it sells |
|---|---|---|
| **Cold Storage** | 520 of 802 | **65%.** The test wants 70 to 110% |
| The Sandbox, to compare | | 71% |

- **The Snow Globe is the main reason:** it pays 0 for fights, because it has none yet, and 80 for the rest. The Rink pays 253 and 116, Thaw 56 and 92.
- Its rooms are being built anew. **Measure again after that, before anybody touches a number.** Then bring The Rink down to about 250 as its brief says, if it isn't.
- **On layer 3, where it is now, it pays enough:** 78 to 90% (NEW_WORLD §2). It falls short only as layer 2.
- **Not measured:** parties of two and four here. The test stops at its first failure.

## 2. What changes by itself

It goes by the number of the layer in the run: prices and pay (`Economy`), health and damage of enemies and bosses, one modifier per wave instead of two, the odds of chests, and how far the shopkeeper is along.

## 3. What somebody has to change

| What | Where | How |
|---|---|---|
| The route | `Layers.ROUTE` | `cold_storage` from the third list to the second, `fine_print` into the third once it can be won |
| Its enemies' home | `Cast.HOMES` | 3 to 2 |
| **Who is met there first** | `Cast.LISTS`, ENEMIES §4 | Race Condition and Guardrail count as layer 3 kinds. **Claude's call:** they stay, and layer 2 is where they are new. The Fine Print brings Broadcaster and Captcha instead, so layer 3 still has two new ones |
| The table in the hub | `MiniWorld.ALL` | 3 to 2. `MiniatureGameTests` checks the first two layers, and HUB §4a says when a table appears |
| Docs that call it layer 3 | STORY §4, GAME_DESIGN, ENEMIES §4, BOSSES §1a, HUB §4a, NEW_WORLD §0, its own brief | In the same pull request as the route |

## 4. What has to be judged by playing

- **A party arrives with one layer behind it, not two:** probably one or two weapons each, a few items, maybe no movement item. Rooms that ask for something from the first minute have to be fair with that. The Thermostat has 160 health a round before difficulty. Look at how long it takes with a layer 2 party, next to the King of the Castle.
- **There is less in it than in The Sandbox:** three branches against six, and no Hookshot branch. As one of two worlds a run draws, people will see the same three every other time. The Ice Hotel, and then Cold Chain, matter more than they did.
- **Its first rooms are written for layer 3.** Nothing on the main path needs a movement item, so nobody can be stuck. The two *Leap* secrets will more often be out of reach.
- **The way in** is planned from The Sandbox and would come from The Terraces.
- **Two evenings in a row?** Cold Storage is a clear, cold night. The Fine Print is early evening by a warm lamp, and has to stay that, or a run goes from night to night.

## 5. Order

1. 0.1.0 as it is. 2. The Snow Globe and Thaw finished, the pay measured. 3. The Ice Hotel. 4. The Fine Print can be won. 5. **Then all of §3 in one pull request,** and james plays a run each way. Step 4 is done: after the move layer 3 is The Fine Print alone, until another world joins it.
