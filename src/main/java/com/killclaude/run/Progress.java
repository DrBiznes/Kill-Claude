package com.killclaude.run;

import com.killclaude.combat.Move;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;

/**
 * What the party has done in a run as a whole, and all of it that a run has to remember beyond its levels. What happened at
 * one spot of a level is in {@link com.killclaude.run.save.Facts} instead. {@link Run} is the only one that changes it.
 *
 * <p>Plain fields, because the clock changes every tick. Nothing here may point at a player, an entity or a level.
 */
final class Progress {
    /** What the big chest teaches. */
    final Move prize;
    /** Branches whose wool was taken and not placed yet, in the order they were taken. */
    final Set<String> held = new LinkedHashSet<>();
    /** Monument slot to branch, in the order they were placed. */
    final Map<Integer, String> placed = new LinkedHashMap<>();
    boolean bigChestOpen;
    final Set<UUID> hadBigChest = new HashSet<>();
    /** Who has paid for a chest. */
    final Set<UUID> bought = new HashSet<>();
    /** Past choosing a starting set: somebody has been in a branch. */
    boolean wingsEntered;
    /** Second chances left. Only somebody who plays alone has one. */
    int drafts;
    /** Branches whose wool was taken, and ticks spent in the main area: what makes a layer harder. */
    int branches, clock;
    /** How often the last fight was made harder at a mountain shrine. */
    int mountains;
    // For the results.
    int kills, chests, rooms;
    final List<Component> finds = new ArrayList<>();

    Progress(Move prize) {
        this.prize = prize;
    }

    /** Whether this branch is done: its wool is in somebody's hands or on the monument. */
    boolean isDone(String wing) {
        return held.contains(wing) || placed.containsValue(wing);
    }
}
