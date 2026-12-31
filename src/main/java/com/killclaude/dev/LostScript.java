package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.run.RunManager;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Lost;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.client.RanchLife;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A lost Subagent with a real client, for {@link PlaygroundSelfTest}: each task done with the client's own right button and a weapon in the hand. */
final class LostScript {
    private LostScript() {}

    static void lost(Map<String, PlacedButton> buttons) {
        task(buttons, "count", () -> {
            round(-0.2);
        });
        task(buttons, "castle", () -> round(-0.2));
        task(buttons, "fires", () -> round(-0.2));
        task(buttons, "echo", () -> {
            then(100, p -> {});
            for (int i = 0; i < 4; i++) {
                int n = i;
                click(() -> Vec3.atCenterOf(world(Lost.state().spot().round().get(Lost.tune().get(n)))), 2);
            }
        });
        unpack(buttons);
    }

    /** Each of the five things round it, from the side it sits on: that is the ground somebody mowed. */
    private static void round(double up) {
        for (int i = 0; i < 5; i++) {
            int n = i;
            Supplier<Vec3> at = () -> Vec3.atCenterOf(world(Lost.state().spot().round().get(n))).add(0, up, 0);
            then(5, p -> {
                if (!there()) return;
                Vec3 to = at.get(), feet = Vec3.atBottomCenterOf(world(Lost.state().spot().feet()));
                Vec3 from = to.add(feet.subtract(to).multiply(1, 0, 1).normalize().scale(1.7));
                p.teleportTo(p.serverLevel(), from.x, feet.y, from.z, Set.of(), 0, 30);
            });
            for (int j = 0; j < 5; j++) then(1, p -> aim(p, q -> at.get(), q -> there()));
            then(1, p -> PlaygroundSelfTest.holdUse = aim(p, q -> at.get(), q -> there()));
            then(2, p -> PlaygroundSelfTest.holdUse = false);
            then(12, p -> {});
        }
    }

    /** Three bundles at the ranch, and one of them opened. */
    private static void unpack(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/bundles").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/bundles", 440);
        then(100, p -> check("three bundles", wrapped(p) == 3 && RanchLife.seen.all() == 3, RanchLife.seen.toString()));
        for (int i = 0; i < 5; i++) {
            click(LostScript::nearest, 1.8, p -> wrapped(p) == 3 && nearest(p) != null);
            then(20, p -> {});
        }
        then(5, p -> check("one is unpacked", wrapped(p) == 2, Profiles.get(p, Herd.PART).toString()));
        then(60, Playground::enter);
        then(40, p -> {});
    }

    private static long wrapped(ServerPlayer p) {
        return Profiles.get(p, Herd.PART).all().stream().filter(Herd.One::wrapped).count();
    }

    private static Vec3 nearest(ServerPlayer p) {
        return RanchLife.seen.awake().stream().min(Comparator.comparingDouble(p::distanceToSqr)).map(at -> at.add(0, 0.35, 0)).orElse(null);
    }

    private static void task(Map<String, PlacedButton> buttons, String id, Runnable work) {
        BlockPos front = buttons.get("lost/" + id).buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "lost/" + id, 20);
        // The levels are built first.
        for (int i = 0; i < 40; i++) then(20, p -> {});
        then(10, p -> check(id + " is there", there() && Lost.state().body() != null, String.valueOf(Lost.state())));
        then(60, p -> {});
        click(() -> Lost.state().body().position().add(0, 0.35, 0), 2);
        then(40, p -> {});
        work.run();
        then(20, p -> check(id + " is done", there() && Lost.state().helped(), String.valueOf(Lost.state())));
        then(60, p -> {});
        // It follows whoever helped it, also to the monument.
        then(10, p -> {
            if (there()) p.teleportTo(p.serverLevel(), world(BlockPos.ZERO).getX() + 6.5, world(RunManager.current().hub().site.monument.get(1)).getY(), world(BlockPos.ZERO).getZ() + 11.5, Set.of(), 180, 20);
        });
        then(80, p -> check(id + " follows to the monument", there() && Lost.state().body() != null && Lost.state().body().distanceTo(p) < 12, String.valueOf(Lost.state())));
        // A second click borrows it, and a third gives it back.
        if (id.equals("count")) {
            // It walks, so a miss gets another go.
            for (int go = 0; go < 3; go++) click(q -> Lost.state().body().position().add(0, 0.35, 0), 1.8, q -> there() && !borrowed(q));
            then(60, p -> check("it is lent", borrowed(p), String.valueOf(Subagents.body(p))));
            then(60, p -> {});
            for (int go = 0; go < 3; go++) click(q -> Lost.state().body().position().add(0, 0.35, 0), 1.8, q -> there() && borrowed(q));
            then(40, p -> check("it is given back", !borrowed(p), String.valueOf(Subagents.body(p))));
        }
        then(5, p -> RunManager.quit());
        then(300, p -> {});
    }

    /** The lost kind is one the player doesn't own, so only a loan puts it at their side. */
    private static boolean borrowed(ServerPlayer p) {
        return there() && Subagents.body(p) != null && Subagents.body(p).kind() == Lost.state().body().kind();
    }

    private static boolean there() {
        return Lost.state() != null && Lost.state().spot() != null;
    }

    private static BlockPos world(BlockPos local) {
        return RunManager.current().hub().site.world(local);
    }

    private static void click(Supplier<Vec3> at, double from) {
        click(p -> at.get(), from, p -> there());
    }

    /** From this far to the south. */
    private static void click(Function<ServerPlayer, Vec3> at, double from, Predicate<ServerPlayer> now) {
        then(5, p -> {
            if (!now.test(p)) return;
            Vec3 to = at.apply(p);
            p.teleportTo(p.serverLevel(), to.x, Math.floor(to.y), to.z + from, Set.of(), 180, 30);
        });
        for (int i = 0; i < 5; i++) then(1, p -> aim(p, at, now));
        then(1, p -> PlaygroundSelfTest.holdUse = aim(p, at, now));
        then(2, p -> PlaygroundSelfTest.holdUse = false);
        then(20, p -> {});
    }

    private static boolean aim(ServerPlayer p, Function<ServerPlayer, Vec3> at, Predicate<ServerPlayer> now) {
        if (!now.test(p)) return false;
        PlaygroundSelfTest.look(p, at.apply(p));
        return true;
    }
}
