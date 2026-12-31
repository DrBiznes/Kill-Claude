# Run modifiers

Rules that change a whole run, switched on before it starts. What Risk of Rain 2 calls artifacts. The first is **Greed**.
Not the modifiers of enemies: those are in [ENEMIES.md](ENEMIES.md) §5.

## 1. What james decided (2026-12-28)

- **Modifiers like the artifacts of Risk of Rain 2:** "ways of making the game harder and easier and changing coop especially".
- **Unlocked the cool way,** by an alternative to the boss fight on the last layer, a wave rush as Risk of Rain 2 has for its artifacts. That comes with the permanent layer 4.
- **For now** they are simply there to switch on in the UI at the start of a run.
- **The first is Greed:** "chests arent shared anymore and each chest can only be opened once by one person so people will have to ration chests".

The rest is Claude's call: change it for a good reason and say why.

## 2. How they work

- **The host switches them** on the start screen at the gate, in the three sockets under "Modifiers". A click switches one on or off. Friends see the same sockets and can't change them.
- **The choice belongs to the world,** like the difficulty: it stays for the next run until somebody changes it.
- **A run keeps what it began with,** through every layer, a save and a lost connection. Switching a socket while a run is on, or was left, counts from the next one.
- **Everyone always sees what is on.**

| Where | What shows |
|---|---|
| The start screen, before the run | The socket has a gold edge and its picture is bright. The mouse over it says what it does |
| The chat, when the run begins | "Modifier: Greed", and under it what it does, for everybody |
| The HUD, all through the run | Its picture to the left of Claude's face in the top right corner |
| The pause screen | A line under the difficulty: picture, name, and what it does in four words |
| At the thing it changes | With Greed: a chest somebody took is open and empty for you, and using it says who took it |

- **Any number can be on at once.** Each has to make sense alone and with the others.
- **They are not difficulty levels.** The difficulty says how hard enemies hit and how fast they grow. A modifier changes a rule.

## 3. Greed

**Each chest opens once, for whoever pays first. For everyone else it is empty from then on.** Without Greed every player has their own loot in every chest (CHESTS §1).

| Thing | With Greed | Why |
|---|---|---|
| Small, weapon, medical, large and golden chests, hidden and secret ones too | **One player** | That is the modifier |
| Supply chests in branches | Everyone, as before | They are free and keep you alive and shooting in a fight. Rationing them would punish whoever carries a gun, and nobody would call that greed |
| The big chest of the first wool | Everyone, as before | The party earned it together, and each already takes only one thing of three |
| Shop shelves, the canteen, the locals' shops | As before | You see what you buy, and each player can buy each thing once. They are where the spare Tokens go |
| The mystery box, the hammer and the reels | As before, but **each further gamble adds 20 Tokens instead of 10** when two or more play | See "Is it fair" |
| Shrine of Combat, Challenge of the Mountain | As before | They were for the whole party already |
| Playing alone | **Nothing changes** | Alone every chest was yours once anyway. It can still be switched on: a friend who joins later plays by it |

**Who gets a chest that several reach for.** The server takes one click after the other, so the first click that arrives and can pay has it. Nobody pays for a chest that is gone, and nobody can reserve one.
Whoever can't pay doesn't take it either: the chest stays shut for all.

**What the others see.** The chest opens with the glow of its best item, as when a friend opens one. Then it stays open, dark and empty for them, and its shaft of light is gone for everybody. The chat says "james took the Golden Chest."
Using it says "james already took what was in here."

**What the opener leaves in it stays theirs,** as without Greed. They can come back for it, and nobody else can take it.
(**Open:** letting friends take what the opener leaves would make Greed kinder and more about sharing. james's words say one person, so that is what it does.)

**The director's notes** (AI_DIRECTOR §4). A note on a chest is for one player. If somebody else takes that chest, the note is gone with it, also one that showed what was inside. No note goes on a chest that is gone.

**Leaving and coming back.** A chest belongs to whoever took it for the rest of the layer, also while they are away. Every layer has new chests.

### Is it fair

Checked with the thread that balanced the prices (2026-12-28, arithmetic, not played):

- **Prices and the number of chests stay.** A layer has 14 chests, more with luck (LOOT), whatever the party. With Greed a party of four shares what one player would have alone. That is the point: it is a harder way to play.
- **Tokens are not the limit, chests are.** Each player still earns a full income: 506 on layer 1 with two branches and the combat shrine, where all chests together cost 355 and the shop 156. After an equal share of the chests and the whole shop a player in a party of two has about 173 Tokens to spare on layer 1, in a party of four about 261.
- **So the gamble costs more.** At 15 Tokens and 10 more each time, that spare money bought five or six gambles a layer. With a step of 20 it buys three or four (`Economy.REROLL_STEP_GREED`). Since 2026-12-29 everybody has three a layer and then pays 100, 300, 900 (COMBAT §2.2a), so with Greed the step only makes those three dearer: 15, 35, 55. The hammer's update and the shops are not changed.
- **Chest prices are not multiplied by the party:** a golden chest for two would cost 240, more than the 200 a branch pays, and one branch must buy anything (`EconomyGameTests.oneBranchBuysAnything`).

**To watch in a playtest**
1. One fast player can empty the three starter chests by the combat shrine before the others have a Token. Is that fun, or does the party need a moment to agree first?
2. Somebody who never gets a weapon chest has only the shop and the box for weapons.
3. Does a party of four find enough to stay alive on a later layer?

## 4. In code

| Piece | Where |
|---|---|
| The list, the choice for the next run, names and texts | `run/RunModifier` |
| What a run began with, saved | `run/Progress.modifiers`; ask with `run.has(RunModifier.GREED)` |
| Switching on the start screen | `GateActionPayload.Action.MODIFIER`, `GateCall`, `GateScreen.modifiers`; what is chosen travels in `GatePayload.modifiers` |
| In the run: HUD, pause screen | `RunStatusPayload.modifiers`, drawn by `client/hud/RunModifierIcon`, `DifficultyFace`, `RunPanel` |
| Greed's chests | `Chests.Host.forOne` and `first`; in a run `rooms/level/RunChests`. `Chests.gone(spot, player)` says whether somebody else has it |
| Greed's gamble step | `Run.tick` sets `WeaponShrine.setStep` |
| Pictures | `textures/gui/run_modifier/<id>.png`, 16 × 16, from `art/scripts/run_modifier_icons.py` |
| Texts | `src/main/lang/en_us/modifiers.json` |

**A new modifier** is a line in `RunModifier`, three texts (`killclaude.run_modifier.<id>`, `.what`, `.short`), a picture, and `run.has(...)` where it changes something.
The start screen, chat, HUD, pause screen and the save take it from the list. The start screen has three sockets: a fourth modifier needs more room there.
Keep the rule itself where the thing lives (chests in `rooms/chest`, not in `run`), and ask the run only whether it is on.

**A chest that is gone needs no new state on the block or the client.** It is sent as "open, with nothing in it", which is how a chest already looks to somebody who emptied it.
Who took it is the first player in the run's facts for that chest, which were saved already.

## 5. Unlocking them (not built)

**Where they will be** (**Decided**, james, 2026-12-31): the stones in the hub ([HUB.md](HUB.md) §2f), one standing stone for each modifier, Greed's awake and eight blank (`HubStones.STONES`), and a hooded Claude who will hand them out. The place stands; nothing there does anything yet.

Today `RunModifier.unlocked` says yes to all. It is the one place to ask once they are earned.
The plan is james's: on the last layer there is another way than the boss fight, a rush of waves, and winning it unlocks a modifier. That belongs to the permanent layer 4 and its design doc.
Until then a locked socket has nothing to show, so the start screen draws only what exists.

## 6. Trying it

- **Playground, CHESTS:** **Greed** switches it for the row of seven. Open one, then **Go to them** shuts all of them again. **A friend took them** shows how a taken chest looks and what it says, alone.
- **Playground, PLAY A RUN:** **Greed** switches it for the next run, like the temperature.
- **At the gate:** click the first socket under "Modifiers".
- **Rules:** `ChestGameTests.greedGivesItToOne`.
- **Two real clients:** `./gradlew runRunSelfTest -Pguest=greed` with `./gradlew runRunGuest`. They take turns at four chests of a run, one loses the connection and comes back.
