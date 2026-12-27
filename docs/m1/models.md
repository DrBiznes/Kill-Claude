# Token, Cursor, Spinner: the models

Second look, 2026-12-27, **decided** by james from pictures: the UI's style on the same three enemies. Fights, hitboxes, telegraph times
and animation names are those of M1. Pictures: `starting-enemies-designs.png` in the project files.

**Source:** `art/scripts/crew_models.py` writes `art/models/<name>.bbmodel` and the textures. Geometry and animations are exported from
Blockbench (`geckolib_validate_model` first). Change the script, not its output.

Coordinates are Blockbench's: 16 px a block, origin at the feet, front -Z, the model's own left -X. The exported geo mirrors X.

## The style, for the rest of the crew too

- **Palette** of `docs/HUD_AND_UI.md` §1: ivory casing, slate poles and feet, oat undersides. One light and one dark edge a part, flat colour, no noise.
- **A dark screen with a pixel face.** Two flat planes, `face` (calm) and `face_mad` (angry); on the Cursor `eye` and `eye_mad`. An animation shows one by
  scaling the other to 0. So **every animation except `hurt` keys both**, or an enemy shows two faces at once.
- **Orange is the attack.** It fills the face from early in the telegraph. At rest only the Cursor's eye and the shooting ends of brackets and arms have it. The Token
  has none until its mouth opens.
- **The mistake copied into all of them: one part from the wrong box,** light where it should be dark. A foot, a bracket, a piece of the wheel.
- Glowmask: orange everywhere, ivory only on the face planes.

## Token: hitbox 0.6 × 0.6

A printer's letter block, 10 × 10 × 8 px, like the coins it drops. Bones: `root`, `rig`, `body` (with `teeth`, `face`, `face_mad`, `jaw`), four `leg_*`.
The thick brown lower edge is the jaw, hinged at the back; teeth and an orange mouth are hidden until it opens.

- **Five letters** (a, e, &, ?, !) on top, where a player looking down sees them: `token.png` and `token_<letter>.png`, chosen by entity id in `TokenRenderer`.
- `telegraph_bite`: rears back 30°, jaw 45° open. The front feet stay down, so nothing covers the mouth.
- `attack_bite`: the lunge is 7 px and the jaw shuts at 0.1 s, as before.

## Cursor: hitbox 0.6 × 1.6

A text cursor from y 4 to 26 px. Bones: `root`, `body` (pole and split serifs), `core` (head, with `eye`, `eye_mad`), `fragments` with `frag_left` and `frag_right`,
the two brackets that circle it.

- `telegraph_beam`: the brackets drop level with the head by 0.3 s and close in on the eye, which opens to a ring. Aimed means: brackets level, eye wide.
- `attack_beam`: kicks at 0.05, 0.20 and 0.35 s, one tick after each shot. Shots start where the code says, not at a bone.

## Spinner: hitbox 1.0 × 1.4

A loading wheel on a stand. Bones: `root`, `base`, `neck`, `head` with `face`, `face_mad`, six `seg_*` and `arm_left`, `arm_right`, which are the wheel's sides.

- `idle` and `move`: the pieces swell one after another, a lap in 2 s, while the head looks round.
- `telegraph_spiral`: the head rises 2 px and starts to turn, the arms push out 3.5 px, the smile goes. The angry face is on the back as well, because the head turns.
- `attack_spiral`: 360° in 1.4 s. The arms' middle is 16 px = 1.0 block up; shots fly at 0.9.
