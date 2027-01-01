# Voice chat

**Parked** (**Decided**, james, 2026-12-31): the game ships without voice chat, to be explored again later. Everything below is how it worked up to 0.2.4 with e4all, and our code for it
is still in `voice/`: without Simple Voice Chat installed, no setup page, button or mark of it shows. `-PvoiceChat` puts the mod into a dev client.

**To bring it back:** e4mc doesn't carry the mod's own voice connection. The way looked at is to send voice over the game connection through Simple Voice Chat's socket API
(`ClientVoicechatInitializationEvent` and `VoicechatServerStartingEvent`, `setSocketImplementation`), as [E4mcVoiceLink](https://github.com/Travelboy22/E4mcVoiceLink) (MIT) does.
[svco](https://github.com/marayd/svco) was looked at and is no use to us: it does nothing for the player who hosts.

## 1. How it plays

- **It is proximity voice** (**Decided**, james, 2026-12-30: "you shouldn't be able to hear them if you are too far away, like in normal Simple Voice Chat").
  You hear whoever stands near you, quieter with distance. A party that splits up over two branches does not hear each other.
  We don't put the party in a group, and the game has no way into the mod's groups.
- **Whether it is on, and how you talk, is asked once,** in the first-time setup ([HUD_AND_UI.md](HUD_AND_UI.md) §6e). We recommend **on, with an open microphone**
  (**Claude's call**): both hands are busy in a fight. Whoever sits in a loud room holds a key instead.
- **Alone, nothing of it shows.** The pause menu's Voice chat room and the pill under the party frames appear only with company.
- **Nothing is recorded** and nothing goes to us or to Claude. He hears only what is typed to him ([AI_DIRECTOR.md](AI_DIRECTOR.md)).

## 2. Keys

Simple Voice Chat's own keys sit on ours (V is the view, M the map, N one of Claude's offers), so they start elsewhere. Once per game folder, and only a key
that is still where the mod put it (`client/FirstOptions`, set 4):

| Key | Does |
|---|---|
| **J** | Opens the voice menu |
| **K** | Mutes your microphone |
| **Caps Lock** | Talk, for those who hold a key. The mod itself leaves it without one |
| none | Its groups, hiding its icons and switching voice off: no key. The menu does the last |

## 3. What you see

- **Party frames** ([HUD_AND_UI.md](HUD_AND_UI.md) §2d): a friend who talks has an ivory edge and three moving bars after their name. One who has voice off, or is not connected, has a crossed-out mark. Your own badge (muted, voice off, talking) shows only with somebody else in the game.
  Under the frames a small pill is your own: the bars while you are heard, "Muted", "Voice off".
- **The party's screen** ([HUD_AND_UI.md](HUD_AND_UI.md) §2h): the same bars on a plate while someone talks, the crossed-out mark for voice off, and with company a **Voice chat** button under Play that opens the menu.
- **The voice menu** (J, or pause menu > Voice chat): voice on or off, microphone on or muted, open microphone or hold a key, how loud everybody is, which microphone and speakers,
  and a volume for each friend, with their face and the bars when they talk. The line under the title says whether voices pass, and if not, why.
- **None of the mod's own screens, and none of its icons on the HUD.** Whatever would open one of its screens opens our menu.
  e4all's chat lines about voice (`[e4all voice] ...`) stay: they say why a voice connection failed.

## 4. How it is built

| Class | Job |
|---|---|
| `voice.KcVoicePlugin` | Our plugin for the mod's API: keeps the client API and whether voice is connected |
| `voice.client.Voice` | Everything we ask the mod and tell it. The only class that names its classes, all of them inside `Voice.Svc`, which is loaded only when the mod is there |
| `voice.client.VoiceClient` | Swaps its screens for ours, moves its keys, hides its HUD icons, takes the setup's answer |
| `voice.client.VoiceScreen` | The menu |
| `voice.client.VoiceMark` | The bars and the crossed-out mark |

- **The mod is optional and never in our jar.** Its licence is "All Rights Reserved": the pack downloads it from Modrinth (`gradle/playtest-pack.gradle`, the publish workflow).
  Without it the game runs, and no voice button shows anywhere.
- **What the API gives** we take from the API: who talks, who is muted, off or not connected.
- **What it does not give** we take from the mod's inside: its client settings (on, muted, how you talk, volumes, devices), reloading the sound devices, its key mappings, and
  the package of its screens. **These can change with any update.** The version is pinned (`voicechat_version` in `gradle.properties`); on a bump, open the voice menu, change every row, and talk.
- **Voices need a direct connection.** e4all negotiates one for the mod; where two players can only reach each other through its relay, the game works and voice does not, and e4all says so in chat.
- **A dedicated server** would need the mod and an open UDP port of its own. We don't make one ([LOBBY.md](LOBBY.md) §3).

## 5. Not done

- **Nobody has spoken through it.** The cloud has no microphone, no second machine and no way out to another player: the menu and the marks were looked at in pictures, with nobody connected.
- No push-to-talk hint on the HUD. The first-time setup shows the microphone hearing you; the voice menu has no such bar.
- The volume of one friend is kept by the mod per player, for good, not per run.
