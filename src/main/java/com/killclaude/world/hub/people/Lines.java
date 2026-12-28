package com.killclaude.world.hub.people;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;

/**
 * Where the lines of the hub's people are: {@code killclaude.people.<who>.<any|before|freed|after>.<event>.<n>} in
 * src/main/lang/en_us/hub_people.json, n from 1, as many as there are. To add a line, add the key. {@code freed} is for a
 * player who has freed a Keeper and not won yet, and {@code first.greet} is said once in a player's life.
 */
public final class Lines {
    private Lines() {}

    public static final String BASE = "killclaude.people.";
    /** The longest a line may be, what fills it in not counted. Haiku's are three rows and Old Man Mythos' a riddle and its answer, so theirs have {@link #MAX_ROWS}. */
    public static final int MAX = 60, MAX_ROWS = 90;

    /** Every line for this event in this version of the hub, as translation keys: first those that only this version has. */
    public static List<String> of(String who, boolean after, String event) {
        List<String> out = count(BASE + who + (after ? ".after." : ".before.") + event + ".");
        out.addAll(count(BASE + who + ".any." + event + "."));
        return out;
    }

    /** What there is to say about a freed Keeper while the rest is still to do. */
    static List<String> freed(String who, String event) {
        return count(BASE + who + ".freed." + event + ".");
    }

    /** How they introduce themselves. */
    public static List<String> first(String who) {
        return count(BASE + who + ".first.greet.");
    }

    /** The lines of a short scene, in order. */
    static List<String> scene(String id) {
        return count(BASE + "scene." + id + ".");
    }

    private static List<String> count(String base) {
        List<String> out = new ArrayList<>();
        while (Language.getInstance().has(base + (out.size() + 1))) out.add(base + (out.size() + 1));
        return out;
    }
}
