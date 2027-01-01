package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.talk.Speaker;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** The page PEOPLE TALKING: each of its conversations, in pictures from behind and through the player's eyes. For {@link PlaygroundSelfTest}. */
final class TalkScript {
    private TalkScript() {}

    static void talk(Map<String, PlacedButton> buttons) {
        then(1, player -> PlaygroundSelfTest.namedOnly = true);
        scene(buttons, "keeper", true, 340);
        scene(buttons, "keeper", false, 340);
        scene(buttons, "local", true, 640);
        scene(buttons, "crowd", true, 200);
        scene(buttons, "crowd", false, 200);
        // From across the square, where names are smallest.
        then(1, player -> PlaygroundSelfTest.ourView = true);
        view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
        pressHere(buttons, "crowd");
        view(60, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z - 10, 0, 0, false);
        shot("crowd_far");
        pressHere(buttons, "stop");
        then(20, player -> PlaygroundSelfTest.check("talk", people(player).isEmpty(), "they are gone again"));
        then(1, player -> PlaygroundSelfTest.namedOnly = false);
        then(40, player -> {});
    }

    private static void scene(Map<String, PlacedButton> buttons, String button, boolean behind, int ticks) {
        then(1, player -> PlaygroundSelfTest.ourView = behind);
        view(40, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 0, false);
        pressHere(buttons, button);
        then(0, player -> PlaygroundSelfTest.check("talk", people(player).size() == (button.equals("crowd") ? 3 : 2), button + ": they are there"));
        int[] most = new int[1];
        for (int t = 0; t < ticks; t += 20) {
            shot(button + (behind ? "_behind_" : "_eyes_") + String.format("%03d", t));
            then(18, player -> most[0] = Math.max(most[0], (int) people(player).stream().filter(Speaker::talking).count()));
        }
        then(0, player -> PlaygroundSelfTest.check("talk", most[0] >= 2, button + ": a line is still up when the next one begins, " + most[0] + " at most"));
    }

    private static void pressHere(Map<String, PlacedButton> buttons, String button) {
        PlaygroundSelfTest.press(buttons, "talk/" + button, 2);
    }

    private static void shot(String name) {
        then(2, player -> PlaygroundSelfTest.shotName = "talk_" + name);
    }

    private static List<Speaker> people(ServerPlayer player) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(14), m -> m instanceof Speaker && m.isAlive()).stream().map(Speaker.class::cast).toList();
    }
}
