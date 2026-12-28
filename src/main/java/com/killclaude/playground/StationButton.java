package com.killclaude.playground;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One button on a page of the playground's menu.
 *
 * @param id     lower case, one word, unique on its page
 * @param label  what it is, {@value #LABEL} characters at most
 * @param sub    a few words under it, {@value #SUB} characters at most
 * @param command what it runs, or null if {@code action} does the work. {@code @p} is whoever pressed it
 * @param action what happens for the player who pressed it
 * @param state  shown instead of {@code sub}, and kept up to date after every press: for a switch
 * @param icon   the item it is about, or null
 */
public record StationButton(String id, String label, String sub, @Nullable String command, @Nullable Consumer<ServerPlayer> action,
        @Nullable Supplier<String> state, @Nullable Supplier<ItemStack> icon) {
    public static final int LABEL = 30, SUB = 24;

    /** Does something for the player who pressed it. */
    public static StationButton action(String id, String label, String sub, Consumer<ServerPlayer> action) {
        return new StationButton(id, label, sub, null, action, null, null);
    }

    /** The same, with a second line that says what it is set to now. */
    public static StationButton toggle(String id, String label, Supplier<String> state, Consumer<ServerPlayer> action) {
        return new StationButton(id, label, "", null, action, state, null);
    }

    /** Runs a command as the player who pressed it, with every permission. */
    public static StationButton command(String id, String label, String sub, String command) {
        return new StationButton(id, label, sub, command, null, null, null);
    }

    /** The same. */
    public static StationButton asPlayer(String id, String label, String sub, String command) {
        return command(id, label, sub, command);
    }

    /** With a picture of an item. */
    public StationButton with(Supplier<ItemStack> icon) {
        return new StationButton(id, label, sub, command, action, state, icon);
    }

    String commandFor(Station station) {
        return command != null ? command : "killclaude playground press " + station.id() + " " + id;
    }

    /** A name from one of the game's lists, cut to what a button holds. */
    public static String fit(String text, int most) {
        return text.length() <= most ? text : text.substring(0, most - 1).stripTrailing() + ".";
    }

    /** What an id says: cold_storage is Cold storage. */
    public static String words(String id) {
        return id.isEmpty() ? id : Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' ');
    }

    public String subNow() {
        return state != null ? state.get() : sub;
    }
}
