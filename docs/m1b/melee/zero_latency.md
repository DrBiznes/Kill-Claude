# Zero Latency: how it looks

The rules are [../arsenal.md](../arsenal.md) §4e and the numbers `ZeroLatencyTuning`. james has played it and says it feels great:
**how it plays is not to be changed** by work on its looks. This page is only what one sees. **Claude's call, awaiting playtest.**

## The look

Hard pixels and flat colour steps in white, four teals and an ink rim ([../../MAGIC.md](../../MAGIC.md) §4). Nothing see-through, nothing that
glows. What goes away gets smaller or loses pixels, in steps. It stays the grandest sword of the forty, and the middle of the view stays
open while one has to see to fight.

| Moment | What one sees |
|---|---|
| Held | Pixels flicker along the blade and leave it (`arsenal/client/WeaponAura`) |
| Swing | The kit's trail, then the ghost: a stair-stepped crescent and a katana of pixels with two late, holed pictures of itself. In your own eyes the late ones are left out |
| In the sheath | Pixels are drawn to the hilt. At the glint a pixel star stands on it, big and with four chips while letting go is right on it. In your own eyes it sits by the hilt one sees, smaller |
| Time stops | A wave of standing blocks, a ring of 60 block marks that goes out one by one, a great pixel clock over the far side whose second hand is put back, dust that hangs, a stepped dark frame and the corners of a paused picture |
| Shots that hang | Four pixel corners and a pause sign |
| Dash | The cut stays as a jagged stair of ink, teal and white with a star running along it. A crossed one stands on whoever was passed |
| Sheathed | Everything trembles, dust falls in to the middle |
| The bang | Each cut bursts longer with small ones out of it, shards, a star on each enemy, the clock flies to pieces |
| Perfect draw | The item's own model, 16 blocks long, comes down through two stepped crescents and leaves a split with slabs standing in it |

## In the code

- `client/ZeroLatencyClient` says what is drawn and when, `client/ZeroLatencyPixels` has the shapes. No texture.
- `ZeroLatencyPayload.Kind.SHEATHE` and `PUT_AWAY` tell the clients about the sheath. They carry nothing back to the server.

## Seeing it

```bash
KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=melee_fx KC_HELD=zero_latency scripts/cloud-client.sh
```

`run/screenshots/kc_fx_zero_latency_<behind|eyes>_<swing|draw|open|dash|held|close|bang|split>*.png`, from `dev/MeleeFxScript`.

## Weak, as a robot's pictures show it

- As the great sword comes level its dark blade lies across the middle of the view for a moment.
- In your own eyes the top of the great clock is above the screen when one looks level.
- From behind, the bang is still busy for about half a second.
