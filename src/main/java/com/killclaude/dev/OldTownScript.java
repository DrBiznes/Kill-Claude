package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Every button of the board OLD TOWN, for {@link PlaygroundSelfTest}: each leads to its own place in the hub. */
final class OldTownScript {
    private OldTownScript() {}

    private record Way(String button, String arrival, boolean after) {}

    static void oldTown(Map<String, PlacedButton> buttons) {
        for (Way way : List.of(new Way("before", "old_town", false), new Way("after", "old_town", true), new Way("shed", "shed", true), new Way("bridge", "red_bridge", true),
                new Way("stall", "stall", true), new Way("lost", "lost", true), new Way("jetty", "jetty", true))) {
            String key = "old_town/" + way.button();
            BlockPos front = buttons.get(key).buttonPos();
            PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, key, 20);
            arrive(way, 120);
            // For the picture: the land has to be drawn first.
            then(100, player -> {});
            then(20, Playground::enter);
        }
    }

    /** The land is worked out and put down first, which takes a slow machine a while: looks again every second, this many times at most. */
    private static void arrive(Way way, int tries) {
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> again(player, way, tries)));
    }

    private static void again(ServerPlayer player, Way way, int tries) {
        Vec3 to = HubLayout.LAND.world(Levels.get(HubLayout.LAND.id(way.after())).join().arrivals.get(way.arrival()).pos());
        boolean there = player.level().dimension() == HubLayout.LAND.dimension(way.after()) && player.position().distanceTo(to) < 1.5 && !player.isInWater();
        if (there || tries == 0) PlaygroundSelfTest.check("old town", there, way.button() + " leads to " + player.blockPosition().toShortString());
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> again(p, way, tries - 1)));
    }
}
