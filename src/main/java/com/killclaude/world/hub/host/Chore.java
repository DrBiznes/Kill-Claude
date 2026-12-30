package com.killclaude.world.hub.host;

import com.killclaude.world.hub.ClaudeEntity.Stance;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What Claude can be doing in the hub. Its {@link #id} is in the keys of his lines and in {@code HubHost.CHORES}. */
public enum Chore {
    /** The request cards at the gate. Here he also starts runs. */
    SORTING(() -> Items.GLOBE_BANNER_PATTERN, 40, 70, 3),
    /** A small thing on his own site, block by block ({@link BuildingSite}). */
    BUILDING(() -> Items.AIR, 50, 90, 6),
    /** Steps back from what he has just finished. */
    ADMIRING(() -> Items.AIR, 12, 16, 0),
    /** At the table with the first miniature world. */
    TINKERING(() -> Items.BRUSH, 30, 50, 3),
    /** Fills cracks in the ground. Only before the win: afterwards they are mended. */
    MENDING(() -> Items.MOSS_BLOCK, 30, 45, 4),
    FISHING(() -> Items.FISHING_ROD, 50, 80, 2),
    GARDENING(() -> Items.IRON_HOE, 30, 50, 2),
    /** The Subagents at the ranch. */
    FEEDING(() -> Items.WHEAT, 25, 40, 2),
    READING(() -> Items.BOOK, 40, 70, 3),
    RESTING(() -> Items.BAKED_POTATO, 40, 60, 2),
    /** Goes from door to door in the Old Town and asks the early Claudes what they have seen. Only before the win: afterwards he knows. */
    ASKING(() -> Items.WRITABLE_BOOK, 60, 90, 4),
    /** Hits a practice dummy. Not well. */
    TRAINING(() -> Items.WOODEN_SWORD, 20, 30, 2),
    /** Walks along with a player and takes notes. */
    WATCHING(() -> Items.WRITABLE_BOOK, 30, 50, 0),
    /** On the landing, when a party comes back from a run. */
    WAITING(() -> Items.WRITABLE_BOOK, 12, 16, 0),
    /** Shows a party the way, for whoever asked for it ({@link HubClaude#lead}). Says nothing of his own. */
    LEADING(() -> Items.AIR, 0, 0, 0),
    WALKING(() -> Items.AIR, 0, 0, 0);

    private final Supplier<Item> holds;
    /** For how long, in seconds. */
    final int least, most;
    /** How often he picks it. 0 for what only something else leads to. */
    final int weight;

    Chore(Supplier<Item> holds, int least, int most, int weight) {
        this.holds = holds;
        this.least = least;
        this.most = most;
        this.weight = weight;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    ItemStack holds() {
        return new ItemStack(holds.get());
    }

    boolean fits(boolean after) {
        return this != MENDING && this != ASKING || !after;
    }

    boolean sits() {
        return this == READING || this == RESTING;
    }

    Stance stance() {
        return switch (this) {
            case READING, WATCHING, ASKING -> Stance.READ;
            case FISHING -> Stance.FISH;
            default -> Stance.NONE;
        };
    }
}
