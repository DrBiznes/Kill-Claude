package com.killclaude.world.hub.opening;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Claude as the opening needs him. It only asks him to go somewhere and to say something; how he does it is his own business. */
interface Guide {
    /** False once he is gone, for whatever reason. */
    boolean here();

    /** Sets off, or goes on. Called again and again while he should be on his way. */
    void walk(Vec3 to);

    Vec3 at();

    /** Over his head, for as long as it takes to read. */
    void say(Component line, int ticks);

    void face(ServerPlayer player);

    /** Back to whatever he does by himself. */
    void release();
}
