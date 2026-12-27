/**
 * The hub's mail tubes (docs/HUB.md §3): glass pipes between stations, request cards that rush through them, and players
 * who ride along. A {@link com.killclaude.world.tube.TubeNet} says where the pipes run; both sides know it from code, so
 * a network costs no entity and no traffic, only a rider does. Nothing in here changes during a run or is saved.
 */
package com.killclaude.world.tube;
