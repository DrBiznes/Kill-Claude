/**
 * Leaving a run and coming back (GAME_DESIGN §2.4a, TECH_ARCHITECTURE §8a). A save holds facts, never the world: the seed
 * builds the same levels again and {@link com.killclaude.run.save.Facts} says what the party has done in them.
 * What new content has to do: docs/dev/SAVING.md.
 */
package com.killclaude.run.save;
