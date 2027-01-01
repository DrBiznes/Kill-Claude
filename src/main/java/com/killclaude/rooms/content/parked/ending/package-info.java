/**
 * Parked: the end of the game, the way home and the last fight, kept for a later release or a rework (docs/FINALE.md).
 *
 * <p>No run meets it: a run is won with its last layer. {@code road} is the way home (the level {@code long_way}), {@code boss} the last
 * fight (the level {@code last_town}), {@code drive} the Guardians a player can sit in, {@code arm} the mech's arm that lies down as a
 * ramp, and the blocks nobody sees that make it walkable.
 *
 * <p>Both levels are named in {@link com.killclaude.layout.Layers#PARKED}, the playground starts them (THE LONG WAY HOME, THE LAST FIGHT),
 * and the game tests and robots keep them working. To put them back into runs, name them in {@link com.killclaude.layout.Layers#ENDING}
 * instead. What {@link com.killclaude.run.Run} does for stages after the last layer, {@code road/PortalHome} included, is still there.
 * Its text is in {@code lang/en_us/parked/ending}.
 */
package com.killclaude.rooms.content.parked.ending;
