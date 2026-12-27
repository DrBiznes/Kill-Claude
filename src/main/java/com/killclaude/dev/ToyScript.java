package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.toys.ToyPlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The physics toys, played by a real client, for {@link PlaygroundSelfTest}. */
final class ToyScript {
    private ToyScript() {}

    private static Vec3 inPlot(ServerPlayer player, Board board) {
        return player.position().subtract(Vec3.atLowerCornerOf(board.plot().origin()));
    }

    private static void toyResult(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} toys: {}", ok ? "ok" : "FAIL", what);
    }

    static void toys(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("toys")).findFirst().orElseThrow();
        java.util.function.Function<ServerPlayer, List<Entity>> tokens = p -> p.serverLevel().getEntities((Entity) null,
                net.minecraft.world.phys.AABB.of(board.plot().box()).inflate(4), e -> e instanceof KcEnemy && e.isAlive());
        BlockPos above = board.plot().at(17, 14, -12);
        view(120, above.getX(), above.getY(), above.getZ(), 0, 28, true);
        BlockPos side = board.plot().at(46, 9, 6);
        view(60, side.getX(), side.getY(), side.getZ(), 55, 15, true);
        then(5, p -> toyResult(PhysicsRegistry.count(p.serverLevel(), ToyPlot.OWNER) == 11,
                PhysicsRegistry.count(p.serverLevel(), ToyPlot.OWNER) + " bodies stand ready"));
        press(buttons, "toys/targets", 10);
        then(0, p -> toyResult(tokens.apply(p).size() == 5, tokens.apply(p).size() + " Tokens stand ready"));
        press(buttons, "toys/roll", 30);
        then(24, p -> PlaygroundSelfTest.walk = "w");
        then(160, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> toyResult(tokens.apply(p).size() < 5, "barrels left " + tokens.apply(p).size() + " of 5 Tokens, player at " + inPlot(p, board)));
        press(buttons, "toys/stone", 30);
        then(110, p -> PlaygroundSelfTest.walk = "w");
        then(60, p -> PlaygroundSelfTest.walk = "");
        then(0, p -> toyResult(tokens.apply(p).size() <= 3, "after the stone " + tokens.apply(p).size() + " Tokens, player at " + inPlot(p, board) + " health " + p.getHealth()));
        // Onto the stone and over.
        then(6, p -> PlaygroundSelfTest.walk = "wj");
        then(60, p -> PlaygroundSelfTest.walk = "w");
        then(0, p -> {
            PlaygroundSelfTest.walk = "";
            toyResult(inPlot(p, board).z > 27 && inPlot(p, board).y > 3.9, "over the bridge at " + inPlot(p, board));
        });
        swing(buttons, board);
        press(buttons, "toys/bang", 70);
        then(60, p -> toyResult(true, "bang"));
        press(buttons, "toys/reset", 40);
        view(40, side.getX(), side.getY(), side.getZ(), 55, 15, true);
        then(5, p -> toyResult(PhysicsRegistry.count(p.serverLevel(), ToyPlot.OWNER) == 11, "reset puts everything back"));
    }

    /** Jumps on, swings up, lets go on the way forward and double jumps onto the landing. */
    private static void swing(Map<String, PlacedButton> buttons, Board board) {
        press(buttons, "toys/swing", 20);
        double[] best = new double[3];
        for (int i = 0; i < 260; i++) {
            int now = i;
            then(0, p -> {
                Vec3 at = inPlot(p, board);
                if (now == 50) toyResult(p.isPassenger(), "jumped on the swing: " + p.isPassenger() + " at " + at);
                if (now < 50) {
                    PlaygroundSelfTest.walk = p.isPassenger() ? "" : at.z > 19.3 && at.z < 20.1 || at.z > 20.8 ? "wj" : "w";
                    return;
                }
                double fast = (at.z - best[2]) * 20;
                best[2] = at.z;
                if (now % 10 == 0 || best[1] > 0 && now < best[1] + 40) KillClaude.LOGGER.info("[selftest] swing: {} at {}, {} b/s", p.isPassenger(), at, fast);
                if (best[1] > 0) {
                    // Let go of the key, then a double jump at the top, and stand still once down.
                    PlaygroundSelfTest.walk = p.onGround() && now - best[1] > 14 ? "" : now - best[1] > 9 && now - best[1] < 14 ? "wj" : "w";
                    return;
                }
                best[0] = Math.max(best[0], at.z - 23);
                PlaygroundSelfTest.walk = "w";
                // On the way forward, fast and just past the bottom.
                if (now > 60 && p.isPassenger() && at.z > 25 && fast > 7.5) {
                    PlaygroundSelfTest.walk = "wj";
                    best[1] = now;
                }
            });
        }
        then(20, p -> {});
        then(0, p -> {
            PlaygroundSelfTest.walk = "";
            toyResult(best[1] > 0 && inPlot(p, board).z > 31.7 && inPlot(p, board).y > 2.9, "swung out " + best[0] + ", let go after " + best[1] + " ticks, landed at " + inPlot(p, board));
        });
    }
}
