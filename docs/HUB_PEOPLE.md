# The hub's people and its physical menus

Who lives in the new hub, what they say, and the menus you use with your hands (thread H3 of the big round). The places themselves are in [HUB.md](HUB.md) §2, the tone in [STORY.md](STORY.md) §2b.
Claude's call unless marked. **Decided** (james, playtest three): "physical menus and npcs and stuff like the shop keepers but for different parts of the game", old Claudes with lines, "like gossip like other newer claudes say 3.5 halucinates a lot".

**Status:** the lines are written, no code yet. Code starts when the hub's main places (PR 51) are in the combined build.

## 1. Rules

1. **You never need them.** Everything a person or a dial does is also in a menu, and nobody stands in the way.
2. **Set lines, no live calls.** The live director doesn't speak here.
3. **At most 60 characters,** without what fills them in. Haiku's are three short rows and may be longer.
4. **Nobody explains the plot, and Grok's name is nowhere before the final boss is beaten.** We leave it out of the lines after the win too, so one test covers all of them.
5. **The joke is on the building or on what they say, and it is fond.** Sonnet 3.5's theories are never about real people, politics or groups.
6. **The first hub is off by a little:** a letter wrong in a name, a line said twice, a short freeze. Never the host, never the early Claudes, who are the same in both.

## 2. Who is where

| Where | Who | What they do |
|---|---|---|
| Campfire | **Fable 5** (the newest, so the tent is theirs), **Sonnet 4.5,** **Haiku 4.5** | Stories, soup, speed. They talk to each other, and gossip |
| Post office | The postmaster | Invitations (§4) |
| Landing | The greeter | Says what is where |
| Training ground | The scorekeeper | Counts your hits |
| Claude's house, beacon | Baker, librarian, gardener, stargazer | As in the old hub |
| The study, the cellar under Claude's house | Nobody of ours | The settings of the live Claude: key, model, spending. Another thread's (`world/hub/study`, `hub_study.json`), with Claude's lines about it at the gate. Once the librarian upstairs talks in bubbles, one line of theirs points down the stairs |
| Class hall, gate | The teachers, Claude | As in the old hub. Their jobs don't change |
| Old Town | Claude 2, Opus 3, Sonnet 3.5, Opus 3.5, Sonnet 3.7, Haiku, Opus 4 | At home, once their houses stand (H2c) |
| Shore, red bridge, mine | Claudius, the Bridge, the lost Claude | The same |
| Storage, trophies, museum, lighthouse, ranch, workshop | Storekeeper, curator and the others | Lines are written when their places are, so that they fit what is there |

**Who is at the campfire changes** later: the three above are always there at first, and once the Old Town stands one of them swaps with a visitor from it now and then.

## 3. How they talk

- **A bubble over the head,** the same one the shopkeepers have, instead of a line in the chat. Everyone near sees it.
- **Coming near** gets you a greeting, once a visit. **A right click** gets you a line, never the same twice in a row. What is new since the win comes first.
- **By themselves:** with a player within 10 blocks and nobody clicking, the campfire plays a short scene of three lines every 25 to 45 seconds. A click interrupts it.
- **Gossip** about an early Claude is said only by somebody newer than them.

**The lines** are in `src/main/lang/en_us/hub_people.json`: `killclaude.people.<who>.<any|before|after>.<event>.<n>`, n from 1 without gaps. `any` counts in both versions, the other two are added to it.
**To add a line, edit only that file.** Scenes are `killclaude.people.scene.<scene>.<n>`; which of the three says which line is in code. A scene that starts with `before_` or `after_` belongs to that version.

## 4. Inviting a friend at the post office

1. You talk to the postmaster, or ring the bell on the counter. "Inviting somebody? Take an envelope." Nothing has happened yet.
2. **Taking the envelope from the counter is the yes.** Only then does the world open to friends, which can't be undone until it is closed, and the game no longer pauses in menus. You hold a **letter** while they write the address, a few seconds. If the world is open already, the address is there at once.
3. The letter then has the address on it. **Use it, and the address is copied.** The letter goes up the pipe, and you paste the address to your friend.
4. When the friend arrives, the postmaster calls their name.

- **Only the host can invite,** because the friends join the host's game. A guest gets a joke instead of a letter.
- **Four slots behind the counter** show the party: a head for everyone who is here, an empty slot for each place left.
- **No answer from the relay:** the letter comes back blank. Ring again to try again.
- **The address is a way into the host's game,** so it stays on the host's own screen. We never send it to the server or a guest, and the item in the hand carries none of it: the client draws it. (e4mc itself writes it in the host's own chat.)
- **The address can change** when the relay hangs up. So `InviteLink.state()` and `address()` are read when the letter is used and never kept, and nothing is copied unless the state is `OPEN`.
- **Not in the playground's save** (`Playground.owns`), like the pause menu's button. Its buttons show the postmaster with a made-up address.
- **Not testable by robots:** a real address. They test the wait, the failure and the guest.
- The pause menu and the lobby keep their buttons. All of them use the one `InviteLink`.

## 5. Options in the workshop

Dials you turn and levers you pull, on one long workbench, each with a sign that shows its value.

| Thing | Sets | Whose |
|---|---|---|
| **The temperature,** the biggest dial | Difficulty: 0.2 easy, 0.7 normal, 1.0 hard | **The host's.** Guests see it and can't turn it |
| Dials | Volume, music, field of view, mouse sensitivity, render distance | Each player's own, on their own screen only |
| Levers | View bobbing, subtitles, fullscreen | The same |

- A right click turns a dial one step up, a sneaking one a step down. These are Minecraft's own options, so its menu shows the same values.
- **They are tried on a playground plot first,** because the workshop has no building yet (H2b).
- **The temperature comes last.** Nothing in a run reads it today. It touches the run and `Economy`, which belong to the clean-up and to run saving until those are done, and a saved run has to remember it.

## 6. In code

- Package `world/hub/people`, with its own `client` part. New files only.
- `Resident` is the list of people: id, skin, level label, how far they walk, what they hold. Somebody appears when their label is in the level, so a new house brings its Claude by placing one.
- Tests: every line's length, that numbers have no gaps, the forbidden name, that everybody who has a label has lines in both versions.
- **For a run's save and the live director:** nothing. Nobody here is saved, and he doesn't play here.

## 7. The slices

1. Campfire and post office, with playground buttons.
2. The greeter, the scorekeeper, and bubbles for those who came over from the old hub.
3. The workbench with dials and levers, on a playground plot.
4. The Old Town and the easter eggs, when their houses stand. Then the temperature.
