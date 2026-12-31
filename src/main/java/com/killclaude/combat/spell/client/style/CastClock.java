package com.killclaude.combat.spell.client.style;

import com.killclaude.motion.client.MotionClient;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The last cast each player was heard to make, and when: the server names a motion ({@code magic_<style>_<pose>}), and what is
 * drawn beside the body, your own hands and the floating book, goes by the same name.
 */
final class CastClock {
    private CastClock() {}

    /**
     * @param pose  what follows the style: "basic_1", "finisher_slam", "charge" and so on
     * @param at    the game time it began
     * @param ticks how long it takes, or 0 as drawn
     */
    record Cast(String pose, long at, int ticks) {
        /** Ticks since it began. */
        float age(AbstractClientPlayer player, float partialTick) {
            return player.level().getGameTime() - at + partialTick;
        }
    }

    private static final Map<Integer, Cast> CASTS = new HashMap<>();

    static void init() {
        MotionClient.heard = (player, motion, ticks) -> {
            int style = motion.indexOf('_', "magic_".length());
            if (!motion.startsWith("magic_") || style < 0) CASTS.remove(player.getId());
            else CASTS.put(player.getId(), new Cast(motion.substring(style + 1), player.level().getGameTime(), ticks));
        };
    }

    static @Nullable Cast of(AbstractClientPlayer player) {
        return CASTS.get(player.getId());
    }

    static void clear() {
        CASTS.clear();
    }
}
