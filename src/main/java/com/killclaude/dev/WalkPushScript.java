package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.filming;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.KillClaude;
import com.killclaude.physics.PlayerPush;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.PlacedButton;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * A player with a real client walks a crate along (GAME_DESIGN §1b, docs/MOTION.md §1a): how evenly it goes, how soon it stops, and what
 * the pose looks like from behind, at a walk and at a slant. {@code KC_SELFTEST_ONLY=push}, for {@link PlaygroundSelfTest}.
 */
final class WalkPushScript {
    private WalkPushScript() {}

    private static UUID crate;
    private static Vec3 ahead, was, crateWas, crateFrom;
    private static final List<Double> crateSpeeds = new ArrayList<>(), playerSpeeds = new ArrayList<>(), gaps = new ArrayList<>(), besides = new ArrayList<>();
    private static int shown, run;

    static void push(Map<String, PlacedButton> buttons) {
        then(40, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        });
        then(3, player -> walk = "v");
        then(12, player -> walk = "");
        for (String keys : new String[] {"w", "wd"}) {
            boolean walks = keys.equals("w");
            press(buttons, "toys/push", 50);
            then(10, player -> {
                find(player);
                // At a slant they slide along its side: from the left of it, so they are on that side for a while.
                if (!walks) {
                    Vec3 at = player.position().subtract(new Vec3(-ahead.z, 0, ahead.x).scale(0.75));
                    player.teleportTo(player.serverLevel(), at.x, at.y, at.z, player.getYRot(), player.getXRot());
                    was = at;
                }
            });
            then(0, player -> {
                filming = true;
                walk = keys;
            });
            for (int i = 0; i < (keys.equals("wd") ? 14 : 30); i++) then(0, WalkPushScript::sample);
            then(0, player -> {
                walk = "";
                crateWas = SableBridge.position(player.serverLevel(), crate);
                run = crateSpeeds.size();
            });
            for (int i = 0; i < 12; i++) then(0, WalkPushScript::sample);
            then(13, player -> {
                Vec3 at = SableBridge.position(player.serverLevel(), crate);
                List<Double> run = crateSpeeds.subList(Math.min(WalkPushScript.run, 14), WalkPushScript.run);
                double least = run.stream().mapToDouble(d -> d).min().orElse(0), most = run.stream().mapToDouble(d -> d).max().orElse(0);
                double slid = at.subtract(crateWas).dot(ahead), aside = Math.abs(at.subtract(crateWas).dot(new Vec3(-ahead.z, 0, ahead.x)));
                KillClaude.LOGGER.info("[selftest] push {}, let go after {} ticks: crate {} player {} gap {} beside {} went aside {}", keys, WalkPushScript.run, crateSpeeds, playerSpeeds, gaps, besides, at.subtract(crateFrom).dot(new Vec3(-ahead.z, 0, ahead.x)));
                if (!keys.equals("wd")) {
                    check(keys + ": a pushed crate goes at their pace", least > 3.0 && most < 4.4, least + " to " + most + " blocks a second");
                    check(keys + ": a pushed crate goes evenly", most - least < 0.5, least + " to " + most + " blocks a second");
                    check(keys + ": the pusher stays behind it", gaps.subList(0, WalkPushScript.run).stream().allMatch(gap -> gap > -0.05), String.valueOf(gaps));
                } else {
                    check("at a slant the crate goes on, not aside", at.subtract(crateFrom).dot(ahead) > 0.5 && Math.abs(at.subtract(crateFrom).dot(new Vec3(-ahead.z, 0, ahead.x))) < 0.15, at.subtract(crateFrom).toString());
                }
                // Both go on a little after the key is let go. What shows is how far ahead of them it ends.
                check(keys + ": a pushed crate stops with its pusher", gaps.getLast() < 0.8 && aside < 0.2, "it ends " + gaps.getLast() + " ahead of them, " + slid + " on, " + aside + " aside");
                check(keys + ": the server says they push", shown > WalkPushScript.run / 3, shown + " of " + crateSpeeds.size() + " ticks");
                besides.clear();
                crateSpeeds.clear();
                playerSpeeds.clear();
                gaps.clear();
                shown = 0;
                filming = false;
            });
        }
    }

    /** The crate straight in front of them. */
    private static void find(ServerPlayer player) {
        ahead = Vec3.directionFromRotation(0, player.getYRot());
        was = player.position();
        besides.clear();
        crate = SableBridge.bodies(player.serverLevel()).stream().filter(body -> {
            Vec3 to = body.position().subtract(player.position());
            return to.dot(ahead) > 0 && to.dot(ahead) < 4 && Math.abs(to.x * -ahead.z + to.z * ahead.x) < 0.6;
        }).min(Comparator.comparingDouble(body -> body.position().distanceToSqr(player.position()))).map(SableBridge.Body::id).orElse(null);
        check("a crate stands in front of the button's spot", crate != null, String.valueOf(crate));
        if (crate != null) crateFrom = SableBridge.position(player.serverLevel(), crate);
    }

    private static void sample(ServerPlayer player) {
        Vec3 speed = crate == null ? null : SableBridge.velocity(player.serverLevel(), crate);
        if (speed == null) return;
        crateSpeeds.add(Math.round(speed.dot(ahead) * 100) / 100.0);
        playerSpeeds.add(Math.round(player.position().subtract(was).dot(ahead) * 2000) / 100.0);
        gaps.add(Math.round((SableBridge.position(player.serverLevel(), crate).subtract(player.position()).dot(ahead) - 0.8) * 100) / 100.0);
        besides.add(Math.round(SableBridge.position(player.serverLevel(), crate).subtract(player.position()).dot(new Vec3(-ahead.z, 0, ahead.x)) * 100) / 100.0);
        was = player.position();
        if (PlayerPush.pushing(player)) shown++;
    }
}
