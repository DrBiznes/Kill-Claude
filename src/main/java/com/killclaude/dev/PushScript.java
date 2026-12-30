package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.filming;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.KillClaude;
import com.killclaude.camera.Films;
import com.killclaude.camera.SideZone;
import com.killclaude.physics.PlayerPush;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.PlacedButton;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A player with a real client walks a crate along (GAME_DESIGN §1b, docs/MOTION.md §1a): how evenly it goes, how soon it stops, and what
 * the pose looks like from the side and over the shoulder. {@code KC_SELFTEST_ONLY=push}, for {@link PlaygroundSelfTest}.
 */
final class PushScript {
    private PushScript() {}

    private static UUID crate;
    private static Vec3 ahead, was, crateWas;
    private static final List<Double> crateSpeeds = new ArrayList<>(), playerSpeeds = new ArrayList<>(), gaps = new ArrayList<>();
    private static int shown;

    static void push(Map<String, PlacedButton> buttons) {
        then(40, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        for (boolean side : new boolean[] {true, false}) {
            press(buttons, "toys/push", 50);
            then(1, player -> {
                find(player);
                if (!side) return;
                // From their right, a little ahead: the whole push passes through the picture.
                Vec3 right = new Vec3(-ahead.z, 0, ahead.x), at = player.position();
                Films.sideViews(player, List.of(new SideZone(new AABB(at, at).inflate(14), at.add(ahead.scale(3.5)).add(right.scale(5.5)).add(0, 1.3, 0),
                        Direction.getNearest(-right.x, 0, -right.z), 55)));
            });
            then(15, player -> {
                filming = true;
                walk = "w";
            });
            for (int i = 0; i < 30; i++) then(1, PushScript::sample);
            then(1, player -> {
                walk = "";
                crateWas = SableBridge.position(player.serverLevel(), crate);
            });
            then(25, player -> {
                Vec3 at = SableBridge.position(player.serverLevel(), crate);
                List<Double> run = crateSpeeds.subList(12, crateSpeeds.size());
                double least = run.stream().mapToDouble(d -> d).min().orElse(0), most = run.stream().mapToDouble(d -> d).max().orElse(0);
                double slid = at.subtract(crateWas).dot(ahead), aside = Math.abs(at.subtract(crateWas).dot(new Vec3(-ahead.z, 0, ahead.x)));
                KillClaude.LOGGER.info("[selftest] push {}: crate {} player {} gap {}", side ? "side" : "shoulder", crateSpeeds, playerSpeeds, gaps);
                check("a walked crate goes at a walk", least > 3.0 && most < 4.8, least + " to " + most + " blocks a second");
                check("a walked crate goes evenly", most - least < 0.8, least + " to " + most + " blocks a second");
                check("a walked crate stops with its pusher", slid < 0.7 && aside < 0.2, slid + " on, " + aside + " aside");
                check("the server says they push", shown > 20, shown + " of 30 ticks");
                crateSpeeds.clear();
                playerSpeeds.clear();
                gaps.clear();
                shown = 0;
                filming = false;
                Films.sideViews(player, List.of());
            });
        }
    }

    /** The crate straight in front of them. */
    private static void find(ServerPlayer player) {
        ahead = Vec3.directionFromRotation(0, player.getYRot());
        was = player.position();
        crate = SableBridge.bodies(player.serverLevel()).stream().filter(body -> {
            Vec3 to = body.position().subtract(player.position());
            return to.dot(ahead) > 0 && to.dot(ahead) < 4 && Math.abs(to.x * -ahead.z + to.z * ahead.x) < 0.6;
        }).min(Comparator.comparingDouble(body -> body.position().distanceToSqr(player.position()))).map(SableBridge.Body::id).orElse(null);
        check("a crate stands in front of the button's spot", crate != null, String.valueOf(crate));
    }

    private static void sample(ServerPlayer player) {
        Vec3 speed = crate == null ? null : SableBridge.velocity(player.serverLevel(), crate);
        if (speed == null) return;
        crateSpeeds.add(Math.round(speed.dot(ahead) * 100) / 100.0);
        playerSpeeds.add(Math.round(player.position().subtract(was).dot(ahead) * 2000) / 100.0);
        gaps.add(Math.round((SableBridge.position(player.serverLevel(), crate).subtract(player.position()).dot(ahead) - 0.8) * 100) / 100.0);
        was = player.position();
        if (PlayerPush.pushing(player)) shown++;
    }
}
