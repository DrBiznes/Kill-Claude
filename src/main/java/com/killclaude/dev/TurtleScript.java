package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.turtle.TurtlePlot;
import com.killclaude.physics.turtle.TurtleShape;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The sand turtle with a real client, for {@link PlaygroundSelfTest}: on its hill, up with it, a lap, its chest, off it, the bell, and in its way. */
final class TurtleScript {
    private TurtleScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} turtle: {}", ok ? "ok" : "FAIL", what);
    }

    private static Turtle turtle(ServerPlayer player) {
        return TurtlePlot.turtle(player.serverLevel());
    }

    private static boolean rides(ServerPlayer player) {
        return turtle(player) != null && turtle(player).riders(player.serverLevel()).contains(player);
    }

    private static String state(ServerPlayer player) {
        Turtle turtle = turtle(player);
        if (turtle == null) return "no turtle";
        return "along " + turtle.crawl().along() + ", speed " + turtle.crawl().speed() + ", on it at " + turtle.on(player.serverLevel(), player.position()) + ", health " + player.getHealth();
    }

    /** Where somebody hovers to look at a point of it from there, both counted from its belly. */
    private static void from(int delay, Vec3 eye, Vec3 at) {
        then(delay, player -> {
            Turtle turtle = turtle(player);
            Vec3 here = turtle.body() == null ? turtle.bed().add(eye) : turtle.point(player.serverLevel(), eye);
            Vec3 there = turtle.body() == null ? turtle.bed().add(at) : turtle.point(player.serverLevel(), at);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            Vec3 way = there.subtract(here.add(0, player.getEyeHeight(), 0));
            player.teleportTo(player.serverLevel(), here.x, here.y, here.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
        });
    }

    static void turtle(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("turtle")).findFirst().orElseThrow();
        BlockPos above = board.plot().at(-6, 34, -8);
        view(100, above.getX(), above.getY(), above.getZ(), -40, 32, true);
        then(0, p -> {
            var way = Turtle.inTheWay(p.serverLevel(), TurtlePlot.way(board.plot()));
            result(way.isEmpty(), "in its way: " + way + ", the plot starts at " + board.plot().origin().toShortString());
        });
        press(buttons, "turtle/reset", 10);
        from(40, new Vec3(-16, 10, -24), new Vec3(0, 5, 0));

        // On the hill, and up it on foot: from beside it, straight at the cross.
        press(buttons, "turtle/hill", 30);
        then(0, p -> {
            p.setGameMode(GameType.ADVENTURE);
            result(turtle(p).sleeps() && p.position().distanceTo(turtle(p).cross()) < 1, "on the cross: " + p.position());
        });
        then(5, p -> {
            Vec3 foot = turtle(p).bed().add(0, 3.1, -20);
            p.teleportTo(p.serverLevel(), foot.x, foot.y, foot.z, 0, 5);
            PlaygroundSelfTest.aimAt = null;
        });
        // Jumping at every step, as a player without auto jump has to.
        then(90, p -> PlaygroundSelfTest.walk = "wj");
        then(10, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> result(p.position().distanceTo(turtle(p).cross()) < 8 && p.getY() > turtle(p).bed().y + 6, "walked up the hill to " + p.position().subtract(turtle(p).bed())));

        press(buttons, "turtle/hill", 30);
        float[] health = new float[1];
        then(0, p -> health[0] = p.getHealth());
        press(buttons, "turtle/wake", 1);
        for (int i = 0; i < 15; i++) then(8, p -> KillClaude.LOGGER.info("[selftest] turtle wakes: at {} from its bed, bodies {}, health {}", p.position().subtract(turtle(p).bed()), PhysicsRegistry.count(p.serverLevel(), TurtlePlot.OWNER), p.getHealth()));
        then(0, p -> result(rides(p) && p.getHealth() >= health[0] && turtle(p).crawls(), "carried up by it: " + state(p)));

        // The waking once more, from beside it.
        press(buttons, "turtle/reset", 20);
        from(5, new Vec3(15, 6, 24), new Vec3(0, 4, 2));
        press(buttons, "turtle/wake", 1);
        then(130, p -> {});
        from(20, new Vec3(-13, 5, 24), new Vec3(0, 3, 4));
        from(20, new Vec3(-20, 9, -14), new Vec3(0, 2, 0));
        from(20, new Vec3(0, 24, -1), new Vec3(0, 0, 0));

        // A lap, without a key: whoever stands on its back stays there.
        press(buttons, "turtle/ride", 20);
        int[] off = new int[1];
        double[] slid = new double[1], fastest = new double[1];
        Vec3[] stood = new Vec3[1];
        then(20, p -> {
            p.setGameMode(GameType.ADVENTURE);
            p.getInventory().clearContent();
            stood[0] = turtle(p).on(p.serverLevel(), p.position());
        });
        for (int i = 0; i < 56; i++) then(20, p -> {
            Vec3 at = turtle(p).on(p.serverLevel(), p.position());
            if (!rides(p)) off[0]++;
            slid[0] = Math.max(slid[0], at.subtract(stood[0]).horizontalDistance());
            fastest[0] = Math.max(fastest[0], turtle(p).crawl().speed());
            KillClaude.LOGGER.info("[selftest] turtle: {}, stop 1 {}, stop 2 {}, tracked {}", state(p), turtle(p).crawl().restsAt(0), turtle(p).crawl().restsAt(1), SableBridge.bodyUnder(p) != null);
        });
        then(0, p -> result(off[0] == 0 && slid[0] < 1, "a lap: off its back in " + off[0] + " of 56 looks, slid " + slid[0] + ", fastest look " + fastest[0]));

        // The chest under way, with the real mouse button.
        press(buttons, "turtle/ride", 10);
        then(10, p -> {
            Turtle turtle = turtle(p);
            PlaygroundSelfTest.aimAt = () -> turtle.point(p.serverLevel(), new Vec3(TurtleShape.CHEST.getX(), TurtleShape.CHEST.getY() + 1, TurtleShape.CHEST.getZ()));
        });
        then(3, p -> PlaygroundSelfTest.walk = "r");
        then(90, p -> PlaygroundSelfTest.walk = "");
        then(20, p -> {
            Turtle turtle = turtle(p);
            // The middle one of three hangs in front of it, 1.36 from its middle and 1.55 up.
            PlaygroundSelfTest.aimAt = () -> turtle.point(p.serverLevel(), new Vec3(TurtleShape.CHEST.getX(), TurtleShape.CHEST.getY() + 1.55, TurtleShape.CHEST.getZ() - 1.36));
        });
        then(3, p -> PlaygroundSelfTest.walk = "r");
        then(25, p -> PlaygroundSelfTest.walk = "");
        then(5, p -> {
            PlaygroundSelfTest.aimAt = null;
            var has = p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList();
            result(!has.isEmpty() && rides(p), "out of the chest on its back came " + has + "; " + state(p));
        });

        // Down its side on foot, wherever it is.
        then(2, p -> {
            Vec3 side = turtle(p).point(p.serverLevel(), new Vec3(20, 3, 0)).subtract(p.position());
            p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-side.x, side.z)), 20);
        });
        then(60, p -> PlaygroundSelfTest.walk = "w");
        then(20, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> result(!rides(p) && p.getHealth() >= p.getMaxHealth() - 1, "walked off it: " + state(p)));

        Rut way = TurtlePlot.way(board.plot());
        press(buttons, "turtle/second", 20);
        then(0, p -> {
            BlockPos bell = com.killclaude.physics.turtle.Stop.bell(way, 1);
            PlaygroundSelfTest.aimAt = bell::getCenter;
        });
        then(5, p -> {});
        then(3, p -> PlaygroundSelfTest.walk = "r");
        then(5, p -> PlaygroundSelfTest.walk = "");
        then(5, p -> {
            PlaygroundSelfTest.aimAt = null;
            result(turtle(p).crawl().called() || turtle(p).crawl().restsAt(1), "rang the bell: " + state(p));
        });
        int[] waited = new int[1];
        RunScripts.until("turtle at stop 2", 900, p -> {
            waited[0]++;
            return turtle(p).crawl().restsAt(1);
        });
        then(0, p -> result(turtle(p).crawl().restsAt(1), "came to the bell after " + waited[0] + " looks: " + state(p)));
        // On again from there, over the edge of its shell.
        then(5, p -> {
            Vec3 spot = turtle(p).point(p.serverLevel(), new Vec3(-12, 0.5, 0)), side = turtle(p).point(p.serverLevel(), Vec3.ZERO).subtract(spot);
            p.teleportTo(p.serverLevel(), spot.x, spot.y, spot.z, (float) Math.toDegrees(Math.atan2(-side.x, side.z)), 0);
        });
        then(45, p -> PlaygroundSelfTest.walk = "wj");
        then(10, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> result(rides(p), "climbed on at a stop: " + state(p)));

        // In its way: thrown aside, not hurt, not stuck.
        for (int i = 0; i < 2; i++) {
            press(buttons, "turtle/way", 5);
            double[] least = {1e9};
            boolean[] inside = new boolean[1];
            for (int look = 0; look < 65; look++) then(3, p -> {
                Vec3 at = turtle(p).on(p.serverLevel(), p.position());
                least[0] = Math.min(least[0], at.horizontalDistance());
                if (TurtleShape.high(at.x, at.z) > at.y + 0.9) inside[0] = true;
                if (p.tickCount % 12 < 3) KillClaude.LOGGER.info("[selftest] turtle comes: {}", state(p));
            });
            then(0, p -> result(!inside[0] && p.getHealth() >= p.getMaxHealth() - 1, "in its way: it came as near as " + least[0] + ", inside it " + inside[0] + ", " + state(p)));
        }
        press(buttons, "turtle/ride", 40);
        press(buttons, "turtle/reset", 40);
        then(0, p -> result(turtle(p).sleeps() && PhysicsRegistry.count(p.serverLevel(), TurtlePlot.OWNER) == 0 && p.onGround(), "reset from under a rider: " + p.position().subtract(turtle(p).bed())));
    }
}
