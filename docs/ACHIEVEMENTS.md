# Achievements

Our own achievements, in place of Minecraft's. The code is `meta/unlock`, beside the unlocks they are made of ([UNLOCKS.md](UNLOCKS.md)).

**Decided** (james, 2026-12-28): achievements replace Minecraft's advancements, with our own toasts, our own chat message, and a menu or a place in the hub. "Our achievements should be our unlocks for items and now weapons too." Whether they get a place of their own in the hub or the weapon and item places show them, with a separate screen for all of them together, was left to Claude.

The rest is Claude's call. **Built. Awaiting playtest.**

## 1. What an achievement is

- **One for every locked item and weapon,** and nothing else. It has a **name**, the **task** (what [UNLOCKS.md](UNLOCKS.md) §2 asks for) and a **reward**, the item. There is no achievement that gives nothing, so every one changes what a run can hold.
- **The name and the task are open from the start.** What it gives is hidden until you have it, as the gray shapes in the great hall are: "Unlocks a weapon", "Unlocks an item".
- **A new locked item is a new achievement by itself.** It needs its line in `Unlocks` and a name, `killclaude.achievement.<item>`, in `lang/en_us/achievements.json`. A game test fails without the name, and when two share one.
- **Names are software and AI jokes about the task,** short enough for a toast: two to four words.
- **Still to come:** modifiers such as Greed are unlocked another way, by the other fight on the last layer, and get their own place when that is built. If they should show in this list too, `AchievementsScreen.Entry` is where a second kind goes.

## 2. Where a player meets them

| Where | What |
|---|---|
| **Toast** | Our dark box with an edge in the reward's tier colour: the star and the achievement's name, under it "Unlocked" and the item, beside its picture. Six seconds, with two soft notes (`ui.achievement`; the level-up sound was "annoying", james, 2026-12-28). Several queue up |
| **Chat** | You: *Achievement [Name]! You unlocked Item.* Friends: *james earned [Name] and unlocked Item.* The name is clay; pointing at it in the chat says what it was for |
| **Pause menu** | A room **Achievements** on the floor plan, in the hub and in a run. Its tip says how many you have |
| **The list** (`client/AchievementsScreen`) | An ivory page, two columns, with a wheel, arrows or Page keys. An earned card is oat with the star and the item; an open one has the task and a clay line for how far you are. Point at a card for all of it, and for an earned one what the item does. **Show: all, to do, done** |
| **Great hall** | The card over a gray shape or an earned item now carries the achievement's name |

**No building of its own** (Claude, 2026-12-28). The great hall already is the place: every reward hangs there, gray until earned, with its task. A second room would show the same things twice, and the hub is being rebuilt for the mail tubes. What was missing was one page with all of them and how far you are, which is the list.

## 3. Minecraft's own never show

- **Toasts:** `client/menu/Leftovers` cancels advancement, recipe and tutorial toasts, and the advancements screen never opens.
- **Chat:** the game rule `announceAdvancements` is turned off whenever a server starts (`UnlockModule`), so also in an old save, the playground and on a dedicated server.
- **The pause menu** has no Advancements button (HUD_AND_UI §6).

## 4. The achievements

| Achievement | Task | Unlocks |
|---|---|---|
| Try, Try Again | Finish 3 runs. Losing counts | Retry |
| Cast Party | Defeat 40 enemies with a wand or a spellbook in your hand | Warm Cache |
| Overprovisioned | Carry 5 weapons at once in a run | Lazy Loading |
| Within Tolerance | Win a fight with two hearts or less left | Checksum Ring |
| All Downhill From Here | Finish the branch The Drop Tower | Gradient Descent |
| Heavy Lifting | Hit for 40 damage or more at once, 20 times | Warm Boot Band |
| Cold Start | Defeat 15 enemies while they are slowed | Cold Boot Band |
| Constructive Criticism | Land 100 crits | Positive Feedback |
| Feature Creep | Carry 10 different items at once | Bug Report |
| Stress Test | Win the fight at 2 combat shrines | Frost Wand |
| Learning Experience | Go down 3 times | Backprop |
| Memory Leak | Defeat 25 enemies while they are bleeding | Segfault |
| Performance Review | Defeat 3 bosses | Attention Head |
| Graceful Degradation | Win 3 fights with two hearts or less left | Circuit Breaker |
| Dependency Hell | Carry 15 different items at once | Swap Space |
| Race Condition | Defeat 5 enemies within 3 seconds | Orphan Process |
| Cascading Outage | Defeat 8 enemies within 3 seconds | Blast Radius |
| Gold Standard | Open 3 golden chests | Cherry-Pick |
| Subscribed | Carry 2 Webhooks at once | Fan-Out |
| Train of Thought | Carry 2 Chains of Thought at once | Broadcast Storm |
| Overconfident | Carry 4 High Confidences at once | Critical Path |
| Escalated to Management | Defeat 6 bosses | Reply All |
| Attention Is All You Need | Defeat 150 enemies with a wand or a spellbook in your hand | Full Attention |
| Ship It | Win a run | Long Context |
| Cloud Native | Defeat 15 enemies while you are in the air | Air Gapped |
| Works Remotely | Defeat 15 enemies from 20 blocks away or more | Remote Call |
| Rule of Thumb | Defeat 100 enemies with a gun in your hand | Heuristic |
| Lucky Guess | Open a golden chest | Random Seed |
| Second Opinion | Defeat 2 bosses | Final Answer |
| Merge Ready | Finish 4 branches | Pull Request |
| Low Latency | Defeat 40 enemies from 20 blocks away or more | Edge Network |
| Hot Take | Defeat 30 enemies while they are on fire | Flame War |
| Rate Limited | Defeat 30 enemies while they are slowed | Freeze Frame |
| Unplanned Downtime | Go down 5 times | Ghost in the Machine |
| While True | Finish 10 runs. Losing counts | Infinite Loop |
| Batch Job | Defeat 6 enemies within 3 seconds | Garbage Collector |
| Out of Context | Carry 20 different items at once | Context Collapse |
| Critical Vulnerability | Land 300 crits | Zero Day |
| Big Bang Release | Hit for 40 damage or more at once, 60 times | Monolith |
| Bullet Points | Defeat 400 enemies with a gun in your hand | Stream of Consciousness |
| Load Tested | Win the fight at 5 combat shrines | Packet Storm |
| Of Two Minds | Land 200 crits | Split Brain |
| It Does Everything | Defeat 10 enemies within 3 seconds | God Object |
| Trunk Based | Finish 10 branches | Main Branch |

## 5. Trying and testing it

- **Playground:** The hub, ITEM UNLOCKS. *Unlock one* shows the toast and the chat line, *Achievements* opens the list. Escape has it too.
- **Pictures:** `scripts/cloud-client.sh runHubSelfTest -Pland=unlocks` takes `unlock_toast`, `achievements`, `achievements_pause`, `achievements_end` and `achievements_chat`.
- **Game tests:** `UnlockGameTests.deedsHaveHints` checks the names.
- **Not tried:** a friend's chat line with two real players.
