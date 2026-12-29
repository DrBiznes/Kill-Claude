package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubArena;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.arena.Arena;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The board PVP ARENA, for {@link PlaygroundSelfTest}: to the arch with a made-up score on the board, then down into the ring and out. */
final class ArenaScript {
    private ArenaScript() {}

    static void arena(Map<String, PlacedButton> buttons) {
        press(buttons, "hub_arena/ring_score", 20);
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> arrive(player, 120)));
        // For the picture: the land and the board have to be drawn first.
        then(100, player -> {});
        then(5, player -> {
            Vec3 in = HubLayout.LAND.world(HubArena.MIDDLE).add(0, 0, 4);
            player.teleportTo(player.serverLevel(), in.x, in.y, in.z, java.util.Set.of(), 180, -10);
        });
        then(60, player -> PlaygroundSelfTest.check("arena", Arena.fights(player), "walking down puts you in the ring"));
        then(5, player -> {
            Vec3 out = HubLayout.LAND.world(HubArena.ARCH);
            player.teleportTo(player.serverLevel(), out.x, out.y, out.z, java.util.Set.of(), 180, 0);
        });
        then(20, player -> PlaygroundSelfTest.check("arena", !Arena.fights(player), "walking out takes you out of it"));
        then(20, Playground::enter);
    }

    private static void arrive(ServerPlayer player, int tries) {
        boolean there = player.level().dimension() == HubLayout.LAND.dimension(true) && player.position().distanceTo(HubLayout.LAND.world(HubArena.ARCH)) < 1.5;
        if (there || tries == 0) PlaygroundSelfTest.check("arena", there, "the button leads to " + player.blockPosition().toShortString());
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> arrive(p, tries - 1)));
    }
}
