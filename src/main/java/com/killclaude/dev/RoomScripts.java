package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.RoomReview;
import com.killclaude.world.Playground;
import java.util.Map;

/** The baked test rooms on the pad, for {@link PlaygroundSelfTest}. */
final class RoomScripts {
    private RoomScripts() {}

    /**
     * Rooms console: loads each specimen room in both skins and stands in it at fixed viewpoints,
     * so the screenshots are comparable from one kit change to the next and from skin to skin.
     * Positions are the room's local coordinates moved to where {@code /killclaude room load} puts it.
     */
    static void rooms(Map<String, PlacedButton> buttons) {
        double ox = -21, oz = -82, y = Playground.STAND_Y;
        // Far from the board its command block sleeps, and an old save starts anywhere.
        then(40, player -> com.killclaude.playground.PlaygroundBuilder.arrive(player, com.killclaude.playground.District.ROOMS));
        then(20, player -> {});
        // A room button pressed again loads the next skin; the next room comes up in the skin the last one had.
        String[] layer = {"onboarding"};
        for (String id : new String[] {"specimen", "specimen_deep"}) {
            for (int skin = 0; skin < 2; skin++) {
                if (skin == 1) layer[0] = other(layer[0]);
                press(buttons, "rooms/" + id, 60);
                expectRoom(id, id.contains("deep") ? "dev/specimen_deep" : "dev/specimen", layer[0]);
                view(45, ox + 15.5, y, oz + 14.5, 180, -5, false);  // from the door
                view(45, ox + 8.0, y, oz + 12.0, 180, -8, false);   // bay catalogue, left
                view(45, ox + 22.0, y, oz + 12.0, 180, -8, false);  // bay catalogue, right
                view(45, ox + 20.0, y, oz + 8.5, -90, -5, false);   // the steps and the upper level
                view(45, ox + 6.0, y, oz + 9.0, 0, 0, false);       // props, left
                view(45, ox + 22.0, y, oz + 9.0, 0, 0, false);      // props, right
                view(45, ox + 40.0, y + 2, oz + 8.5, 90, 0, false); // from the upper level
                view(45, ox + 2.5, y, oz + 2.5, -50, -25, false);   // ceiling, from a corner
            }
        }
        // The arena room in each skin: its markers as labels, then a wave at them.
        for (int skin = 0; skin < 2; skin++) {
            if (skin == 1) layer[0] = other(layer[0]);
            press(buttons, "rooms/arena", 80);
            expectRoom("arena", "dev/arena", layer[0]);
            press(buttons, "rooms/markers", 60);
            press(buttons, "rooms/markers", 10);
            press(buttons, "rooms/wave", 80);
            press(buttons, "fight/clear", 10);
        }
        // The physics rooms (ROOM_KIT §5a) in each skin: every body is built, the lift runs, and a reset brings them all back.
        String[][] physics = {{"push", "dev/phys_push"}, {"tool", "dev/phys_tool"}, {"phys_arena", "dev/phys_arena"}};
        for (String[] room : physics) {
            for (int skin = 0; skin < 2; skin++) {
                if (skin == 1) layer[0] = other(layer[0]);
                press(buttons, "rooms/" + room[0], 60);
                expectRoom(room[0], room[1], layer[0]);
                expectBodies(room[0], "after loading");
                then(120, player -> {});
                then(5, PhysicsScripts::logBodies);
                press(buttons, "rooms/reset", 40);
                expectBodies(room[0], "after a reset");
            }
        }
    }

    static String other(String layer) {
        return layer.equals("onboarding") ? "workshop" : "onboarding";
    }

    /** The room on the pad has one live body for each of its body markers. */
    static void expectBodies(String button, String when) {
        then(0, player -> {
            RoomReview.Loaded loaded = RoomReview.current();
            int want = loaded == null ? -1 : loaded.room().markers("body").size();
            int have = PhysicsRegistry.count(player.serverLevel(), RoomReview.OWNER);
            if (want > 0 && want == have) KillClaude.LOGGER.info("[selftest] PASS rooms/{}: {} physics bodies {}", button, have, when);
            else KillClaude.LOGGER.error("[selftest] FAIL rooms/{}: {} physics bodies {}, the room marks {}", button, have, when, want);
        });
    }

    /** The button put its room on the pad in this skin, and the player inside it. */
    static void expectRoom(String button, String room, String layer) {
        then(0, player -> {
            RoomReview.Loaded loaded = RoomReview.current();
            boolean inside = loaded != null && loaded.placed().box().isInside(player.blockPosition());
            if (loaded != null && loaded.room().id().equals(room) && loaded.layer().equals(layer) && inside) {
                KillClaude.LOGGER.info("[selftest] PASS rooms/{}: {} [{}] is loaded and the player is inside", button, room, layer);
            } else {
                KillClaude.LOGGER.error("[selftest] FAIL rooms/{}: wanted {} [{}], got {} [{}], player inside: {}", button, room, layer,
                        loaded == null ? "nothing" : loaded.room().id(), loaded == null ? "" : loaded.layer(), inside);
            }
        });
    }
}
