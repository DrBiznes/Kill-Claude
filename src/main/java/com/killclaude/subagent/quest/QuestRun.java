package com.killclaude.subagent.quest;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * A quest as it is being played. Nothing of it is saved but that it was won: whoever comes back to a run starts it again. Whatever
 * it changes must be undone on every way out of a run, so blocks go through {@code LiveSite.set} and entities carry
 * {@code Site.RUN_TAG}, are {@code noSave}, and are discarded in {@link #close}.
 */
public interface QuestRun {
    /** Puts its things into the main area and registers its clicks. Once, at the start of the layer. */
    void put();

    /** Each tick until it is won, with those in the main area who are not spectators. The list can be empty. */
    default void tick(List<ServerPlayer> here) {}

    /** A click on the lost one before it is won. It has already said what it wants ({@code killclaude.quest.<kind>.ask}). */
    default void asked(ServerPlayer player) {}

    /** Won, or the run is over. May be called twice. */
    default void close() {}
}
