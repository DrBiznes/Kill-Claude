package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.viewNow;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.KcIds;
import com.killclaude.camera.Films;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Our camera (docs/CAMERA.md), with the real keys. For {@link PlaygroundSelfTest}. */
final class CameraScript {
    private CameraScript() {}

    static void camera(Map<String, PlacedButton> buttons) {
        stand(0.5, -20.5, 0);
        // The world has just been built, and the ticks it cost are still being caught up on.
        then(60, player -> closeUp = true);
        sees("first_person", "to begin with");
        key("v");
        sees("shoulder", "V turns it on");
        // Sideways, on and stopping, a jump.
        for (String keys : new String[] {"d", "a", "w", "wj", ""}) then(14, player -> walk = keys);
        key("5");
        sees("first_person", "F5 leaves it");
        key("5");
        sees("third_person_back", "then F5 is Minecraft's");
        key("v");
        sees("shoulder", "V over F5's view");
        key("v");
        sees("third_person_back", "and back to it");
        key("5");
        sees("third_person_front", "F5 again");
        key("5");
        sees("first_person", "and once round");
        // With their back to a board, the camera has to come in.
        var wall = buttons.get("camera/shoulder").buttonPos();
        stand(wall.getX() + 0.5, wall.getZ() + 0.7, 0);
        press(buttons, "camera/shoulder", 20);
        sees("shoulder", "at a wall");
        press(buttons, "camera/shoulder", 20);
        sees("first_person", "by the button, off");
        stand(0.5, -20.5, 0);
        for (String keys : new String[] {"d", "a", "w", "wj", ""}) then(14, player -> walk = keys);
        for (String shake : new String[] {"shake_small", "shake_big"}) press(buttons, "camera/" + shake, 24);
        film(Kind.ENTRANCE, 46);
        film(Kind.GATE, 68);
        film(Kind.ARRIVAL, 34);
        then(12, player -> Films.play(player, Kind.ENTRANCE));
        key("J");
        sees("first_person", "jump skips");
        press(buttons, "camera/boss", 20);
        boolean[] seen = new boolean[2];
        for (int i = 0; i < 190; i++) then(4, player -> {
            Run run = RunManager.current();
            if (run == null || player.level().dimension() != KcIds.RUN) return;
            seen[0] |= fighting(player) && viewNow.equals("film");
            if (seen[1]) return;
            // Into the middle of its room, as somebody who has walked in.
            seen[1] = true;
            LiveSite site = run.sites().stream().filter(s -> s.site.id.equals("line_of_sight")).findFirst().orElseThrow();
            run.teleport(player, site.site.world(new Vec3(0.5, 9, 201.5)), 0);
        });
        then(5, player -> check("the boss is shown", seen[0], viewNow));
        sees("first_person", "and the fight has their eyes");
        then(10, player -> {
            closeUp = false;
            RunManager.leave();
        });
    }

    private static boolean fighting(ServerPlayer player) {
        return !player.serverLevel().getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(60)).isEmpty();
    }

    private static void stand(double x, double z, float yaw) {
        then(10, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z, yaw, 0);
        });
    }

    private static void key(String key) {
        then(3, player -> walk = key);
        then(12, player -> walk = "");
    }

    private static void sees(String view, String when) {
        then(2, player -> check("view: " + when, viewNow.equals(view), viewNow));
    }

    private static void film(Kind kind, int ticks) {
        then(8, player -> Films.play(player, kind));
        sees("film", kind + " runs");
        then(ticks, player -> {});
        sees("first_person", kind + " ends");
    }
}
