package com.killclaude.ranch;

import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Everything on the ranch that is built or gets better, in the order of the book (docs/RANCH.md §4, §5). A play thing starts at nothing, a room
 * of the house at level 1. Each has its texts in the language file of its own side of the ranch: {@code killclaude.ranch.building.<id>} and
 * {@code .1} to {@code .3}, what stands there or can be done there at that level.
 */
public enum Building {
    TRAMPOLINE(Boost.RECHARGE), SPARRING_STAGE(Boost.PUNCH), SWIMMING_POOL(Boost.SIZE), RAILWAY(Boost.LINGER), KITCHEN(null), SEWING_ROOM(null);

    /** The highest level of all of them. */
    public static final int TOP = 3;

    private final @Nullable Boost boost;
    /** Said by its own module when the game starts, and never changed after. */
    private volatile boolean open;

    Building(@Nullable Boost boost) {
        this.boost = boost;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What it makes better about every Subagent of its owner, or null for a room. */
    public @Nullable Boost boost() {
        return boost;
    }

    /** What everybody has of it from the start. */
    public int first() {
        return boost == null ? 1 : 0;
    }

    /** In timber, from the level below. */
    public int price(int level) {
        return boost == null ? RanchTuning.ROOM[level - 2] : RanchTuning.PLAY[level - 1];
    }

    /** How many layer bosses a player must ever have beaten for it. */
    public int bosses(int level) {
        return RanchTuning.BOSSES[level - 1];
    }

    public Component title() {
        return Component.translatable("killclaude.ranch.building." + id());
    }

    /** What stands there at that level, or can be done there. */
    public Component does(int level) {
        return Component.translatable("killclaude.ranch.building." + id() + "." + level);
    }

    /** Whether it can be built in the game yet. The book shows the others as coming soon. */
    public boolean open() {
        return open;
    }

    /** For the module that owns it, in its {@code init}, on both sides: from now on it can be bought. */
    public void openUp() {
        open = true;
    }

    /** Null for one of another build. */
    public static @Nullable Building byId(String id) {
        return Stream.of(values()).filter(one -> one.id().equals(id)).findFirst().orElse(null);
    }
}
