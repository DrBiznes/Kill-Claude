package com.killclaude.ai;

import com.killclaude.director.FightRules;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** His rules for one fight (docs/AI_DIRECTOR.md §4). First guesses, to be tuned from playtests. */
enum House {
    PAYDAY(new FightRules(1.4, 1, 1, true, null), 0, "Payday: more enemies in the next fight, and all of them pay double."),
    FEW_AND_BIG(new FightRules(0.65, 1.3, 1.7, false, null), 6, "Few and big: fewer enemies in the next fight, but larger and tougher. 6 Tokens each for winning."),
    MANY_AND_SMALL(new FightRules(1.6, 0.7, 0.6, false, null), 6, "Many and small: a crowd of little ones in the next fight. 6 Tokens each for winning.");

    final FightRules rules;
    /** Tokens for everyone once it is won. */
    final int pays;
    final String says;

    House(FightRules rules, int pays, String says) {
        this.rules = rules;
        this.pays = pays;
        this.says = says;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static @Nullable House byId(String id) {
        for (House h : values()) if (h.id().equals(id)) return h;
        return null;
    }
}
