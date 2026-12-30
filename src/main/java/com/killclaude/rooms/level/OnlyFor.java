package com.killclaude.rooms.level;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * An entity that one player alone is told about, by a tag on it: what a shop's stand holds for them (docs/LOOT.md, "The shop").
 * The tag goes with the entity into its chunk and comes back with it. {@code mixin/OnlyForMixin} asks here.
 */
public final class OnlyFor {
    private OnlyFor() {}

    private static final String TAG = "kc_only_";

    public static String tag(UUID player) {
        return TAG + player;
    }

    /** Whether this player may be told about it: anyone, unless it is somebody else's. */
    public static boolean sees(Entity entity, ServerPlayer player) {
        if (entity.getTags().isEmpty()) return true;
        boolean someones = false;
        for (String tag : entity.getTags()) {
            if (!tag.startsWith(TAG)) continue;
            if (tag.regionMatches(TAG.length(), player.getStringUUID(), 0, 36)) return true;
            someones = true;
        }
        return !someones;
    }
}
