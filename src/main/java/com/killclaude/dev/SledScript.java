package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.sled.Sled;
import com.killclaude.physics.sled.SledPlot;
import com.killclaude.physics.sled.Sledding;
import com.killclaude.physics.sled.Trough;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

/** The sled run, ridden by a real client, for {@link PlaygroundSelfTest}. */
final class SledScript {
    private SledScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} sled: {}", ok ? "ok" : "FAIL", what);
    }

    private static Sled sled(ServerPlayer player) {
        return SledPlot.sled(player.serverLevel());
    }

    private static void click(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    static void sled(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("sled")).findFirst().orElseThrow();
        BlockPos above = board.plot().at(-8, 48, -10);
        view(160, above.getX(), above.getY(), above.getZ(), -42, 34, true);
        then(0, p -> {
            var way = Trough.inTheWay(SledPlot.rut(board.plot()), p.serverLevel());
            result(way.isEmpty(), "in the way: " + way + ", the plot starts at " + board.plot().origin().toShortString());
        });
        press(buttons, "sled/ride", 40);
        then(0, p -> result(sled(p) != null && sled(p).crew(p.serverLevel()).contains(p), "on it at the start"));
        int[] off = new int[1];
        double[] fastest = new double[1];
        // Standing still, without a key: whoever is on it stays on it, up the rope and all the way down.
        for (int way = 0; way < 2; way++) {
            boolean down = way == 1;
            then(5, p -> {
                off[0] = 0;
                fastest[0] = 0;
                click(p, sled(p).bell());
            });
            for (int i = 0; i < (down ? 40 : 22); i++) {
                then(20, p -> {
                    Sled sled = sled(p);
                    Sledding at = sled.sledding();
                    if (!sled.crew(p.serverLevel()).contains(p)) off[0]++;
                    fastest[0] = Math.max(fastest[0], at.speed());
                    KillClaude.LOGGER.info("[selftest] sled: {} on it at {}, along {}, speed {}, side {}, flies {}", at.phase(), sled.onDeck(p.serverLevel(), p.position()), at.along(), at.speed(), at.side(), at.flies());
                });
            }
            then(0, p -> result(off[0] == 0 && sled(p).sledding().phase() == (down ? Sledding.Phase.BOTTOM : Sledding.Phase.TOP),
                    (down ? "down" : "up") + ": off it in " + off[0] + " looks, now " + sled(p).sledding().phase() + ", fastest " + fastest[0]));
        }
        // All the way on the right: the two gates on that side ring and the one on the left doesn't.
        press(buttons, "sled/ride", 40);
        then(10, p -> {
            BlockPos start = BlockPos.containing(p.position());
            p.teleportTo(p.serverLevel(), start.getX() + 0.5 - 0.75, p.getY(), p.getZ() - 1, 0, 8);
        });
        then(400, p -> click(p, sled(p).bell()));
        then(800, p -> click(p, sled(p).bell()));
        then(0, p -> result(sled(p).bestRide() == 2 && sled(p).crew(p.serverLevel()).contains(p), "leaning right all the way: " + sled(p).bestRide() + " gates, at " + sled(p).onDeck(p.serverLevel(), p.position())));
        press(buttons, "sled/top", 20);
        then(420, p -> click(p, SledPlot.bell(SledPlot.rut(board.plot()), Sledding.TOP)));
        then(0, p -> result(sled(p).sledding().phase() == Sledding.Phase.TOP, "comes up when the bell is rung: " + sled(p).sledding().phase()));
        press(buttons, "sled/reset", 40);
        then(0, p -> result(sled(p).sledding().phase() == Sledding.Phase.BOTTOM, "reset"));
    }
}
