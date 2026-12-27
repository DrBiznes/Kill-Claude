package com.killclaude.world.shop;

import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;

/**
 * Where the shopkeepers' lines are: {@code killclaude.shopkeeper.<stage>.<event>.<n>} in src/main/lang/en_us/shopkeepers.json, n from 1, as many as
 * there are. To add a line, add the key. The cook's own lines have {@code _food} after the event; without any he
 * uses the shop's.
 */
public final class ShopLines {
    private ShopLines() {}

    /** The longest a line may be, what fills it in not counted: it has to fit on a sign (docs/STORY.md §2b). */
    public static final int MAX = 60;

    public enum Event {
        /** Somebody comes in, for the first time or again. */
        GREET, BACK,
        /** They look at something. Filled in with its name. */
        LOOK,
        /** They look at what was put aside for them. Filled in with its name. */
        ASIDE,
        BUY,
        /** Filled in with how many Tokens are missing. */
        POOR,
        /** They already have one. */
        HAD, BYE, HIT,
        /** They talk to him. */
        CHAT,
        /** What the shelves are mostly about today, said once to whoever talks to him. */
        RANGED, STURDY;

        String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Every line for this event, as translation keys. */
    public static List<String> of(Stage stage, Site.Trade trade, Event event) {
        String base = "killclaude.shopkeeper." + stage.number() + "." + event.key();
        List<String> own = trade == Site.Trade.FOOD ? count(base + "_food.") : List.of();
        return own.isEmpty() ? count(base + ".") : own;
    }

    private static List<String> count(String base) {
        List<String> out = new ArrayList<>();
        while (Language.getInstance().has(base + (out.size() + 1))) out.add(base + (out.size() + 1));
        return out;
    }
}
