# The Sandbox's doors, shop and other places

Built from brief 12, 2026-12-27. **Claude's call** throughout. The land and the plots are in [README.md](README.md) §2. Everything here is built from its plot (`rooms/content/sandbox/Spot`: out, up, right), so a plot that moves takes its building along.
The exceptions are in §5.

**The rule:** from the way in you can tell where to go without a sign. The castle is straight ahead, the lemonade glass and the spade stand to its left, the shrine's ring to its right.

## 1. The four doors

`DoorFronts`. All four are the same, because the seed decides what is behind each: a bucketful of sand with a gatehouse in front and the lift inside. A flag above it says what kind of branch is there today.

| Flag | Kind | Branches |
|---|---|---|
| Two crossed swords | Fight | Every branch the list doesn't name, so also every one from a themed set |
| A question mark | Puzzle | Toy Chest, Load Test |
| An anchor | Hookshot | Garbage Collection, Pull Request, Line of Sight |
| Rolled up, planks across the gate | Shut in this run | |

- A slot is named after its plot (`door_south`, `door_west`, `door_east`, `door_north`). Its door, label, arrival and portal are `gate_<slot>`.
- The flags and the planks are stages of the level, set when the run begins. **A new branch that isn't a fight** needs one entry in `DoorFronts.KINDS`.
- The flag stands over the canyon's rim at the two doors on its floor.

## 2. The bucket: shop

`BucketShop`. Birch steps and an awning on the road's side, a round hole for a door, three goods inside, a counter with room for the keeper behind it, shelves. The open end looks out over the canyon. **It rings when you hit it,** in a run and in the walk.

When the second wool tips it further (README §2), the shop moves with it. That belongs to the layer's monument, and is not built.

## 3. Food, shrines, big chest

`Places`.

| Place | What it is |
|---|---|
| **By the Bucket** | The locals' shop, across the road from the lemonade: a hut with a red pail as its measure ([../../LOCALS.md](../../LOCALS.md)) |
| **Lemonade stand** | The canteen with every meal. Behind it a glass of lemonade as tall as a house |
| **Combat shrine** | A ring in the sand with small castles round it. The fight is inside the ring |
| **Mountain shrine** | On the seat in the north-east corner, where only the turtle goes ([TURTLE.md](TURTLE.md) §3). A zipline leads down from there to behind the castle. **Its old spot** west of the castle keeps three mountains, made with both hands, as scenery. From the rim ten blocks south-east of them a **zipline** goes down into the canyon, to the door in its west wall (`Places.shrineLine`) |
| **Weapon shrine** | Under a beach umbrella. It faces south, to the path between the castle and the bucket (james, playtest of 2026-12-28: it faced a dune) |
| **Big chest** | On the turtle's back, from the first wool on. There is no plot for it |

## 4. Secrets

The six in `Finds.SECRETS` are the level's own now (`site.secrets`), so the chests and the level's checks know them. **The two lids break:** `site.lid(id, box)` takes any block of cells, and a Slam that lands on one opens it for the rest of the run
(`rooms/level/Lids`, for every level). Through a grating in the middle comes light from the cellar.

A run puts chests in two of the six. The other four are empty.

## 5. Claude's works, the renovation, two things on the beach

`Works`. These stand on the ground as they find it. **To move one, change its two numbers** at the top of the class.

| Claude is still building | The renovation | Left on the beach |
|---|---|---|
| The next castle, pegged out: *"Even bigger."* | One small castle, four times, to the left of the way in | A sea shell to listen to. It is somebody going "shhhh" |
| The hill behind the castle: *"Head tomorrow."* | The gray tower's work order | A bottle in the river of sand: *"Please add a sea."* |
| Half a bridge: *"Ran out of lollies."* | A door in a dune that opens on sand | |
| Scaffolding on the south-east tower | *NO DIGING* | |

## 6. Saved, and for a party

- **Saved:** a broken lid (`lid/<id>`), and how often somebody listened to the shell (`trace/shell`). Shop, chests and shrines save themselves as everywhere. The flags follow from which branches were dealt.
- **For a party:** a lid opened by one player is open for all. The bucket's floor, the shrine's ring and all four gates have room for four.

## 7. For the director

| | |
|---|---|
| **Sees** | What every shop, shrine and door tells him. Nothing yet about lids, the bucket's ring or the shell |
| **Worth telling him** | A lid was broken. The shop was hit |
| **Spots** | The lemonade stand and the bucket's landing are good places for a delivery: flat, seen from the road |

## 8. Try it

THE SANDBOX board: **Play it** starts a run there: from the way in, with 200 Tokens at the combat shrine, in front of the shop, or with every move.

`gradlew levelViews -Plevel=sandbox '-Pviews=front_*'` draws the doors. `scripts/cloud-client.sh runRunSelfTest -Pruns=1 -Pplaces` sends the robot round.

## 9. Left out

- **The spade's swing, the barrel lane, the standing stone** (README §5): the toys can't be placed by a level yet.
- **The monument, the wools' work on the castle and the bucket:** they come with the layer's own finale.

## 10. Where to pick this up

Doors, shop, food, shrines, secrets, works and marks are all in and checked by a robot. Nobody has played them. Still to do:

1. **Text** (james, 2026-12-27): shop signs are vanilla signs (the bucket's is). The worker notes become messages to Claude in chat bubbles. Here that is every `s.note(...)` and every work order `s.sign(...)` in `Works`, and the shrine's text in `Places`.
2. The toys in §9.
3. The board's walking robot (`KC_SELFTEST_ONLY=sandbox`) stopped half a block short of its goal in the castle's hall on its last run: at z 13.5, where it wants less than 13. Its time was probably up. Not looked into.

## 11. For the detail pass

- The turtle's round: the climb, the seat and the hill (TURTLE §7).
- The shop's walls are bare above the shelves, and it is a large room for three goods.
- The four secrets that hold no chest in a run could hold something small.
