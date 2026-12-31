/**
 * The ranch as a place that grows (docs/RANCH.md): what runs pay for it, what is built on it, and what that does for a player's
 * Subagents. The Subagents themselves, and the rancher's book they are picked in, are in {@code subagent}.
 *
 * <ul>
 * <li>{@link com.killclaude.ranch.Materials} pays timber, cloth and crests while a run goes on.
 * <li>{@link com.killclaude.ranch.Built} is the profile part with the timber and the level of every {@link com.killclaude.ranch.Building}.
 * <li>{@link com.killclaude.ranch.Boosts} works out each player's {@link com.killclaude.ranch.Sheet} for a run.
 * <li>{@code play}, {@code food} and {@code sewing} are the three sides of it, each with a module of its own that opens its buildings.
 * </ul>
 *
 * Numbers are in {@link com.killclaude.ranch.RanchTuning}.
 */
package com.killclaude.ranch;
