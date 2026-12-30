package com.killclaude.motion;

import com.killclaude.net.MotionPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Moves of the player's body that others see (docs/MOTION.md). The server only names them; the files are the client's. */
public final class Motions {
    private Motions() {}

    /** The names in {@code assets/killclaude/player_animations}, from {@code art/motion/player_motions.py}. */
    public static final String BLADE_1 = "blade_1", BLADE_2 = "blade_2", BLADE_3 = "blade_3", BLADE_RISE = "blade_rise", REPLY_SWEEP = "reply_sweep",
            REPLY_ROUND = "reply_round", TUBE = "tube_fly", GLIDE = "glide", PLANE = "plane", ZIP = "zip_hang", DRINK = "drink", PUSH = "push";

    /** @param ticks how long it should take, or 0 for as long as it was drawn */
    public static void play(ServerPlayer player, String motion, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new MotionPayload(player.getId(), motion, ticks));
    }

    public static void stop(ServerPlayer player) {
        play(player, "", 0);
    }
}
