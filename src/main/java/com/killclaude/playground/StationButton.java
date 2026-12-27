package com.killclaude.playground;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * One button and its sign. The sign holds {@value #LINE} characters a line: up to two lines of label, then {@code sub}.
 *
 * @param id     lower case, one word, unique on its board
 * @param command what the command block under it runs, or null if {@code action} does the work
 * @param action what happens for the player who pressed it
 * @param state  shown instead of {@code sub}, and kept up to date after every press: for a switch
 */
public record StationButton(String id, String label, String sub, @Nullable String command, @Nullable Consumer<ServerPlayer> action,
        @Nullable Supplier<String> state) {
    public static final int LINE = 15;

    /** Does something for the player who pressed it. */
    public static StationButton action(String id, String label, String sub, Consumer<ServerPlayer> action) {
        return new StationButton(id, label, sub, null, action, null);
    }

    /** The same, with a third line that says what it is set to now. */
    public static StationButton toggle(String id, String label, Supplier<String> state, Consumer<ServerPlayer> action) {
        return new StationButton(id, label, "", null, action, state);
    }

    /** Runs a command as the server. */
    public static StationButton command(String id, String label, String sub, String command) {
        return new StationButton(id, label, sub, command, null, null);
    }

    /** Runs a command as the player who pressed it. */
    public static StationButton asPlayer(String id, String label, String sub, String command) {
        return command(id, label, sub, "execute as @p run " + command);
    }

    String commandFor(Station station) {
        return command != null ? command : "execute as @p run killclaude playground press " + station.id() + " " + id;
    }

    String subNow() {
        return state != null ? state.get() : sub;
    }
}
