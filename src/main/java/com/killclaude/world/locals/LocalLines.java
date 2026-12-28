package com.killclaude.world.locals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;

/**
 * Where the locals' lines are: {@code killclaude.local.<world>.<id>.<event>.<n>} in src/main/lang/en_us/locals.json, n from 1, as many
 * as there are. Events: {@code worried} and {@code glad}, and for whoever keeps the shop {@code buy}, {@code poor} and {@code had}.
 */
public final class LocalLines {
    private LocalLines() {}

    public static final String BASE = "killclaude.local.", WORRIED = "worried", GLAD = "glad", BUY = "buy", POOR = "poor", HAD = "had";
    /** The longest a line may be, what fills it in not counted. */
    public static final int MAX = 60;

    /** @param who the world and the id, as {@code terraces.sweeper} */
    public static List<String> of(String who, String event) {
        List<String> out = new ArrayList<>();
        String base = BASE + who + "." + event + ".";
        while (Language.getInstance().has(base + (out.size() + 1))) out.add(base + (out.size() + 1));
        return out;
    }

    public static String name(String who) {
        return BASE + who + ".name";
    }
}
