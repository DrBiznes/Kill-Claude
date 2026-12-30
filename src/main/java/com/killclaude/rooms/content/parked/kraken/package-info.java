/**
 * Parked: the squid and the elevator of The Cache, kept for a later world of the sea (docs/ROADMAP.md §3c).
 *
 * <p>The Cache was layer 3's sunken cavern and left the game in 0.2.2 (james, 2026-12-30). Its land and branches went with it. This one
 * scene stayed: a little copper submarine on rails ({@link com.killclaude.rooms.content.parked.kraken.Elevator}) sinks through a ring of
 * falling water into a closed deep ({@link com.killclaude.rooms.content.parked.kraken.Deep}), past a reef and three wrecks, to a lost city.
 * On the way a squid on the wall, whose eye has followed the cabin, takes hold of it, shakes it and lets it fall. james asked for the elevator
 * and for "20,000 leagues under the sea like the disneysea ride"; Claude designed and built the scene.
 *
 * <p>No run goes here and no layer owns it. {@link com.killclaude.rooms.content.parked.kraken.KrakenDeep} is the least stage it needs,
 * and the playground starts it (WORLDS, THE DEEP). A world that takes it over moves these classes into its own package, gives the
 * elevator its stops, and drops the stage from {@link com.killclaude.layout.Layers#PARKED}. The blue haze is
 * {@code client/sky/DeepScene}.
 */
package com.killclaude.rooms.content.parked.kraken;
