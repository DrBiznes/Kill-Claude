/**
 * The chests of a run (docs/CHESTS.md): seven kinds, own loot for every player, shown over the open chest until it is taken.
 * {@link com.killclaude.rooms.chest.Chests} holds what is in them on the server; which chest stands where is dealt in
 * {@link com.killclaude.rooms.level.ChestDeal}. What a player sees is drawn in {@code client} from one packet.
 */
package com.killclaude.rooms.chest;
