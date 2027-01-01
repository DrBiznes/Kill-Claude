package com.killclaude.ranch;

import com.killclaude.meta.Profiles;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * What a world's wild grove gives (docs/RANCH.md §2b). Each player has their own of each node, once in a run, and it is in their profile
 * the moment they take it, so a lost run keeps it. The note of it lies in the same part as what it gave. Server thread only.
 */
public final class Finds {
    private Finds() {}

    private static String what(String world, int node) {
        return "node." + world + "." + node;
    }

    /** Whether this player has had that node in this run. */
    public static boolean taken(ServerPlayer player, UUID run, String world, int node) {
        String what = what(world, node);
        return Profiles.get(player, Gear.PART).paid().has(run, what) || Profiles.get(player, Pantry.PART).wild().has(run, what);
    }

    /**
     * Gives the player what that node has for them.
     *
     * @param food the node that gives food, not what outfits are sewn with
     * @return what they got, as "3 Honeycomb", or null if they have had it or the world has nothing of the kind
     */
    public static @Nullable Component take(ServerPlayer player, UUID run, String world, int node, boolean food) {
        if (!Profiles.ready(player) || taken(player, run, world, node)) return null;
        if (food) {
            Ingredient wild = Ingredient.of(world);
            if (wild == null) return null;
            Profiles.change(player, Pantry.PART, pantry -> pantry.found(run, what(world, node), wild, RanchTuning.NODE_FOOD));
            return Materials.some(RanchTuning.NODE_FOOD, wild.title());
        }
        GearSet set = GearSet.of(world);
        if (set == null) return null;
        Profiles.change(player, Gear.PART, gear -> gear.found(run, what(world, node), set, RanchTuning.NODE_FINDS));
        return Materials.some(RanchTuning.NODE_FINDS, set.find());
    }
}
