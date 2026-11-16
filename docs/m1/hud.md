# M1 — HUD, damage numbers, client hit-stop

Owner: HUD agent. Code: `client/hud/**` (GUI layers, vanilla-layer hiding) and `client/fx/**`
(damage numbers, impact feel). Everything is client-only and active only while
`CombatZones.isCombatZone(localPlayer)`; outside it the vanilla HUD is untouched. F1 (`hideGui`)
hides all of it, including damage numbers.

| Class | Job |
|---|---|
| `hud/HudClient` | Entry. Registers layers and listeners, assigns `KcNetwork.onHitFeedback`, clears state on level change / logout |
| `hud/CombatHud` | Health bar, cooldown slots, crosshair widgets, hurt vignette |
| `hud/VanillaHudHider` | Cancels vanilla layers, suppresses the attack indicator |
| `hud/HudTuning` | HUD layout / colour / timing constants |
| `fx/DamageNumbers` | World-space numbers |
| `fx/ImpactFx` | Camera shake, FOV punch, vignette timer, arm hold |
| `fx/FxTuning` | Damage-number and impact-feel constants |

## Layout

All positions come from the scaled screen size (`guiWidth/guiHeight`), so the HUD follows GUI scale.
`cx = w/2`, hotbar is the vanilla 182 × 22 at the bottom centre.

```
                                  +                      <- crosshair (vanilla), centre
                             [==========  ]              <- charge bar 24x2, cy+10 (only while charging)
                               == == ==                  <- combo pips 3 x (5x2), cy+15 (Blade held or combo > 0)
                                 [] []                   <- air-jump pips 3x3, cy+20 (only in the air)



              +----------------------------------------+
              |##########################::::|         |   <- health bar 182x11, 4 px above hotbar
              +-------------- 73 / 100 ----------------+      # fill   : ghost   | 10-HP dividers
              +----------------------------------------+ +----++----+ +---++---++---+
              |  vanilla hotbar (182 x 22)             | | P  || S  | | R || F || C |
              +----------------------------------------+ +----++----+ +---++---++---+
                                                     6px  20x20 20x20  16x16 placeholders
```

- **Health bar**: 1 px dark border, dark backing, fill green → amber (50 %) → red (0 %), 1 px
  highlight/shade rows, a divider every 10 HP, `ceil(hp) / max` centred with shadow. On damage the lost
  chunk stays as a pale-yellow ghost for 0.5 s, then drains at 0.9 bar/s; the whole filled part flashes
  white for 180 ms. Under 25 % the border and backing pulse red on a 1.2 s period.
- **PRIMARY slot**: held main-hand item icon with a constant dim. **SECONDARY slot**: label from
  `hud.killclaude.slot.secondary`. Both: dark bottom-anchored sweep from
  `ClientCombatState.cooldownFraction`, remaining seconds (one decimal) while > 0.5 s, white flash for
  250 ms when the cooldown ends.
- **ABILITY / TOOL / MOVEMENT**: greyed 16 px slots showing the bound key of `key.killclaude.ability`,
  `.tool`, `.movement` (looked up by name in `Options.keyMappings`, so the kit's classes are not
  referenced; long names become initials, e.g. "Left Control" → "LC"). They already run the same
  cooldown sweep. If the trio does not fit to the right (scaled width < ~400) it stacks above the big pair.
- **Crosshair widgets** are drawn only in first person, small and translucent. The charge bar blinks
  gold/white at 1.0. The third combo pip turns all lit pips gold.
- Not handled: a left-handed main arm puts the vanilla off-hand slot on the right, where it would
  overlap the PRIMARY slot if an off-hand item is held (the arena kit has none).

## Vanilla layers

Cancelled via `RenderGuiLayerEvent.Pre` by `VanillaGuiLayers` id: `PLAYER_HEALTH`, `ARMOR_LEVEL`,
`FOOD_LEVEL`, `AIR_LEVEL`, `EXPERIENCE_BAR`, `EXPERIENCE_LEVEL`.

Kept: hotbar, crosshair, chat, selected item name, effects, boss bar, titles, and also `JUMP_METER` /
`VEHICLE_HEALTH` (no mounts in the zone).

**Attack-cooldown indicator.** It has no layer id: vanilla draws it inside the `CROSSHAIR` and `HOTBAR`
layers. For those two layers only, `Pre` sets `options.attackIndicator` to `OFF` and `Post` restores the
player's value (also restored in `RenderGuiEvent.Post` and on level change as a failsafe). The option is
never left changed outside those two draw calls, so the options screen and `options.txt` keep the
player's setting.

Our layers (`RegisterGuiLayersEvent`): `killclaude:hurt_vignette` above `CAMERA_OVERLAYS` (under the
crosshair and everything else), `killclaude:combat_hud` above `AIR_LEVEL`.

## Damage numbers

- Stage: **`RenderLevelStageEvent.Stage.AFTER_LEVEL`** — after the whole level (entities, translucents,
  particles, weather, and the Fabulous transparency composite, so the main target is bound in every
  graphics mode) and before the first-person hand, which therefore draws over numbers. The model-view
  stack is identity at that point, so the event's model-view matrix is applied to our own `PoseStack`.
- Depth: **depth test off** (`Font.DisplayMode.SEE_THROUGH`, full-bright). Numbers read through
  enemies and walls. Numbers behind the camera plane are skipped.
- Text: whole number, min 1; crits use `hud.killclaude.damage.crit` (`%s!`). 8-direction dark outline
  drawn first, fill last.
- Motion: rise 0.8 block over 16 ticks with ease-out cubic, random sideways drift up to ±0.35 block
  along the camera's left axis, ±0.12 block spawn jitter, back-ease pop-in over 4 ticks, linear fade
  over the last 40 %.
- Size: constant apparent size between 3 and 28 blocks (scale ∝ distance, clamped).
- Styles: normal white ×1.0; crit gold ×1.45 with `!`; kill ×1.2 on top and a much bigger pop
  overshoot; `targetIsPlayer` red ×0.85.
- Cap 64 (oldest dropped). Cleared on level change and logout. Ageing pauses with the game.

## Impact feel (client hit-stop)

From `HitFeedbackPayload`, cosmetic only — input, movement and the client tick are never frozen.

| Case | Shake | FOV | Other |
|---|---|---|---|
| local player is attacker, `hitStopTicks > 0` | 0.9° | −1.2 % (zoom in) | swing hold for `hitStopTicks` |
| … and `killed` | 1.6° | −2.5 % | swing hold +1 tick |
| local player is target | 2.6° | +2.0 % (widen) | red edge vignette, 380 ms |

- Shake (`ViewportEvent.ComputeCameraAngles`): pitch kick up + 26 Hz pitch/yaw wobble + roll, quadratic
  decay over `hitStopTicks × 50 ms + 130 ms`. Camera only; aim is not moved. Scaled by the vanilla
  "Distortion Effects" accessibility option.
- FOV (`ViewportEvent.ComputeFov`): world pass only (the hand pass is left alone), decays over
  `hitStopTicks × 50 ms + 110 ms`. Scaled by the vanilla "FOV Effects" option.
- Swing hold: `ClientTickEvent.Pre` records `swinging/swingTime/attackAnim`; `Post` puts them back if
  the swing only advanced by one step, so the first-person arm/item hangs on the impact frame. A swing
  started during the hold is not touched. Switch: `FxTuning.ARM_HOLD_ENABLED`.
- Stacking: a new hit replaces a running effect only if it is at least as strong as what is left of it
  (max, never a sum). Hold ticks take the max too.
- Attacker hits with `hitStopTicks == 0` produce a number but no impact feel (lets the core send
  damage-over-time ticks quietly). Being hit always gives feedback (treated as at least 2 ticks).
- Vanilla's own hurt tilt still plays when the player is damaged; ours adds to it.

## Tuning constants

### `client/fx/FxTuning`

| Constant | Value | Meaning |
|---|---|---|
| `NUMBER_CAP` | 64 | live numbers |
| `NUMBER_LIFE_TICKS` | 16 | lifetime (0.8 s) |
| `NUMBER_RISE` | 0.8 | blocks risen |
| `NUMBER_DRIFT` | 0.35 | max sideways drift, blocks |
| `NUMBER_SPAWN_JITTER` | 0.12 | spawn jitter, blocks |
| `NUMBER_POP_TICKS` | 4 | pop-in duration |
| `NUMBER_POP_START` | 0.3 | scale at age 0 |
| `NUMBER_POP_OVERSHOOT` / `_KILL` | 2.2 / 4.5 | back-ease overshoot |
| `NUMBER_FADE_START` | 0.6 | fade begins (fraction of life) |
| `NUMBER_BASE_SCALE` | 0.03 | world size of a font pixel at the reference distance |
| `NUMBER_REF_DISTANCE` / `MIN` / `MAX` | 6 / 3 / 28 | constant-apparent-size range, blocks |
| `NUMBER_SIZE_NORMAL` / `CRIT` / `KILL_BONUS` / `PLAYER_HURT` | 1.0 / 1.45 / ×1.2 / 0.85 | style sizes |
| `NUMBER_COLOR_NORMAL` / `CRIT` / `PLAYER_HURT` / `OUTLINE` | FFFFFF / FFD23A / FF4638 / 141418 | colours |
| `SHAKE_DEG_HIT` / `KILL` / `HURT` | 0.9 / 1.6 / 2.6 | shake peak, degrees |
| `SHAKE_TAIL_MS` | 130 | shake time past the hit-stop |
| `SHAKE_FREQ_HZ` | 26 | wobble frequency |
| `SHAKE_KICK_SHARE` / `WOBBLE_SHARE` / `ROLL_SHARE` | 0.6 / 0.4 / 0.7 | split of the amplitude |
| `FOV_PUNCH_HIT` / `KILL` / `HURT` | −0.012 / −0.025 / +0.02 | FOV fraction |
| `FOV_TAIL_MS` | 110 | FOV time past the hit-stop |
| `VIGNETTE_ALPHA` / `VIGNETTE_MS` / `VIGNETTE_RGB` / `VIGNETTE_THICKNESS` | 0.55 / 380 / D01818 / 0.24 | hurt vignette |
| `ARM_HOLD_ENABLED` | true | swing hold switch |
| `MAX_HIT_STOP_TICKS` | 6 | cap on server-requested hit-stop |
| `KILL_EXTRA_HOLD_TICKS` | 1 | extra hold on a kill |

### `client/hud/HudTuning`

| Constant | Value | Meaning |
|---|---|---|
| `HEALTH_WIDTH` × `HEALTH_HEIGHT` | 182 × 11 | bar size incl. border |
| `HEALTH_GAP` | 4 | gap above the hotbar |
| `HEALTH_PER_SEGMENT` / `HEALTH_MAX_SEGMENTS` | 10 / 40 | dividers |
| `HEALTH_COLOR_FULL` / `MID` / `LOW` / `GHOST` | 3FD24A / F2B01E / E0352B / FFE9A0 | fill colours |
| `HEALTH_GHOST_HOLD_MS` | 500 | ghost wait |
| `HEALTH_GHOST_DRAIN_PER_S` | 0.9 | ghost drain, bars per second |
| `HEALTH_FLASH_MS` / `HEALTH_FLASH_ALPHA` | 180 / 0.75 | damage flash |
| `HEALTH_LOW_FRACTION` / `HEALTH_PULSE_PERIOD_MS` | 0.25 / 1200 | low-HP pulse |
| `SLOT_BIG` / `SLOT_SMALL` | 20 / 16 | slot sizes |
| `SLOT_HOTBAR_GAP` / `SLOT_GAP` / `SLOT_GROUP_GAP` | 6 / 2 / 5 | spacing |
| `SLOT_COLOR_ICON_DIM` / `SLOT_COLOR_SWEEP` | 48000000 / B0000000 | icon dim, cooldown sweep (ARGB) |
| `SLOT_SECONDS_MIN` | 0.5 | show seconds above this |
| `SLOT_READY_FLASH_MS` / `SLOT_READY_FLASH_ALPHA` | 250 / 0.8 | ready flash |
| `CHARGE_WIDTH` × `CHARGE_HEIGHT`, `CHARGE_OFFSET_Y` | 24 × 2, +10 | charge bar |
| `CHARGE_FULL_BLINK_MS` | 160 | blink half-period at full charge |
| `COMBO_PIP_WIDTH` × `HEIGHT`, `COMBO_PIP_GAP`, `COMBO_OFFSET_Y` | 5 × 2, 2, +15 | combo pips |
| `AIR_PIP_SIZE`, `AIR_PIP_GAP`, `AIR_OFFSET_Y`, `AIR_PIP_MAX` | 3, 2, +20, 6 | air-jump pips |

Remaining colour constants are listed in `HudTuning` itself.

## Lang keys

`hud.killclaude.health` (`%s / %s`), `hud.killclaude.slot.secondary` (`ALT`),
`hud.killclaude.damage.crit` (`%s!`).
