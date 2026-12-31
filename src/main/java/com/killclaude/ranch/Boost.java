package com.killclaude.ranch;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What the ranch makes better about a Subagent's ability, in percent (docs/RANCH.md §4). Each has a play thing of its own. */
public enum Boost {
    /** The wait is shorter. */
    RECHARGE(RanchTuning.MOST_RECHARGE, RanchTuning.SMALL),
    /** Damage and healing. */
    PUNCH(RanchTuning.MOST_PUNCH, RanchTuning.SMALL),
    /** Reach and radius. */
    SIZE(RanchTuning.MOST_SIZE, RanchTuning.BIG),
    /** How long it lasts. */
    LINGER(RanchTuning.MOST_LINGER, RanchTuning.BIG);

    private final int most;
    private final int[] levels;

    Boost(int most, int[] levels) {
        this.most = most;
        this.levels = levels;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** No player ever has more percent than this, whatever adds up. */
    public int most() {
        return most;
    }

    /** What its play thing gives at this level, in percent. */
    public int at(int level) {
        return level < 1 ? 0 : levels[Math.min(level, levels.length) - 1];
    }

    public Component title() {
        return Component.translatable("killclaude.ranch.boost." + id());
    }

    /** "4% shorter wait". */
    public Component says(int percent) {
        return Component.translatable("killclaude.ranch.boost." + id() + ".gives", percent);
    }
}
