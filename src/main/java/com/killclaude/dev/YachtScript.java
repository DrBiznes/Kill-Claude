package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.yacht.Sailing;
import com.killclaude.physics.yacht.Yacht;
import com.killclaude.physics.yacht.YachtPlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The sand yacht, ridden by a real client, for {@link PlaygroundSelfTest}. */
final class YachtScript {
    private YachtScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} yacht: {}", ok ? "ok" : "FAIL", what);
    }

    private static String state(ServerPlayer player) {
        Sailing at = YachtPlot.yacht(player.serverLevel()).sailing();
        return "along " + at.along() + ", speed " + at.speed() + ", sail " + at.sail() + ", sent " + at.sent();
    }

    /** At the winch, from a step behind it, without moving on the deck. */
    private static void look(ServerPlayer player) {
        Yacht yacht = YachtPlot.yacht(player.serverLevel());
        Vec3 way = com.killclaude.physics.SableBridge.toWorld(player.serverLevel(), yacht.winch().getCenter()).subtract(player.getEyePosition());
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
    }

    private static void click(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    static void yacht(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("yacht")).findFirst().orElseThrow();
        BlockPos above = board.plot().at(-6, 26, -8);
        view(120, above.getX(), above.getY(), above.getZ(), -40, 32, true);
        then(0, p -> {
            var way = YachtPlot.rut(board.plot()).inTheWay(p.serverLevel());
            result(way.isEmpty(), "in the way: " + way + ", the plot starts at " + board.plot().origin().toShortString());
        });
        press(buttons, "yacht/ride", 40);
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()) != null && YachtPlot.yacht(p.serverLevel()).crew(p.serverLevel()).contains(p), "on the deck at the start"));
        // The real mouse button on the winch, with whatever is in hand: once lying still, once under way.
        for (int click = 1; click <= 2; click++) {
            int want = click;
            then(5, p -> look(p));
            then(3, p -> PlaygroundSelfTest.walk = "u");
            then(20, p -> PlaygroundSelfTest.walk = "");
            then(0, p -> {
                int sail = YachtPlot.yacht(p.serverLevel()).sailing().sail();
                result(sail == want, "right click " + want + " on the winch, holding " + p.getMainHandItem().getItem() + ": sail " + sail);
            });
        }
        // Each sail for 26 seconds, without a key: whoever stands on the deck stays there.
        int[] off = new int[1];
        double[] fastest = new double[1];
        for (int sail = 1; sail <= Sailing.FULL; sail++) {
            int step = sail;
            press(buttons, "yacht/ride", 40);
            then(5, p -> p.teleportTo(p.serverLevel(), p.getX() - 1, p.getY(), p.getZ() + 1, 0, 8));
            then(5, p -> {
                off[0] = 0;
                fastest[0] = 0;
                });
            for (int i = 0; i < step; i++) then(10, p -> click(p, YachtPlot.yacht(p.serverLevel()).winch()));
            for (int i = 0; i < 26; i++) {
                then(20, p -> {
                    Yacht yacht = YachtPlot.yacht(p.serverLevel());
                    if (!yacht.crew(p.serverLevel()).contains(p)) off[0]++;
                    KillClaude.LOGGER.info("[selftest] yacht: on deck {}, along {}, speed {}, flies {}, tracked {}", yacht.onDeck(p.serverLevel(), p.position()), yacht.sailing().along(),
                            yacht.sailing().speed(), yacht.sailing().flies(), com.killclaude.physics.SableBridge.bodyUnder(p) != null);
                    fastest[0] = Math.max(fastest[0], yacht.sailing().speed());
                });
            }
            then(0, p -> result(off[0] == 0 && YachtPlot.yacht(p.serverLevel()).sailing().sail() == step,
                    "sail " + step + ": off the deck in " + off[0] + " of 26 looks, fastest " + fastest[0]));
        }
        // Gone overboard: it sails home alone.
        then(5, p -> {
            Vec3 spot = Vec3.atBottomCenterOf(board.plot().at(30, 15, 37));
            p.teleportTo(p.serverLevel(), spot.x, spot.y, spot.z, 90, 22);
        });
        for (int i = 0; i < 7; i++) then(100, p -> KillClaude.LOGGER.info("[selftest] yacht alone: {}", state(p)));
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(0), "home by itself: " + state(p)));
        press(buttons, "yacht/second", 20);
        then(0, p -> click(p, YachtPlot.bell(YachtPlot.rut(board.plot()), 1)));
        then(400, p -> {});
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(1), "comes when the bell is rung: " + state(p)));
        press(buttons, "yacht/reset", 40);
        then(0, p -> result(YachtPlot.yacht(p.serverLevel()).sailing().liesAt(0), "reset"));
    }
}
