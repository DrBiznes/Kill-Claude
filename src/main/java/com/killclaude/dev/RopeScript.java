package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.rope.RopePlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;

/** The ropes, walked through by a real client, for {@link PlaygroundSelfTest}. */
final class RopeScript {
    private RopeScript() {}

    private static void look(Board board, int wait, int x, int y, int z, float yaw, float pitch) {
        BlockPos at = board.plot().at(x, y, z);
        view(wait, at.getX(), at.getY(), at.getZ(), yaw, pitch, true);
    }

    static void ropes(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("ropes")).findFirst().orElseThrow();
        look(board, 100, 12, 5, -7, 0, 12);
        look(board, 30, 17, 2, 3, 0, 5);
        look(board, 30, 19, 3, 8, 0, 0);
        look(board, 30, 7, 2, 3, 0, 5);
        then(5, p -> {
            int count = PhysicsRegistry.count(p.serverLevel(), RopePlot.OWNER);
            KillClaude.LOGGER.info("[selftest] {} ropes: {} bodies hang ready", count == 5 ? "ok" : "FAIL", count);
        });
        press(buttons, "ropes/walk", 20);
        then(8, p -> PlaygroundSelfTest.walk = "w");
        then(6, p -> PlaygroundSelfTest.walk = "");
        look(board, 1, 3, 3, 3, -30, 10);
        press(buttons, "ropes/shove", 14);
        look(board, 1, 22, 4, 8, 40, 2);
        look(board, 30, 12, 5, 21, 0, 40);
        press(buttons, "ropes/pair", 20);
        // The plates the ropes end in, close up, then the new props and the zipline.
        look(board, 20, 4, 4, 8, 120, 15);
        look(board, 30, 20, 9, 15, 150, -60);
        press(buttons, "ropes/props", 20);
        look(board, 30, 17, 2, 6, 180, 20);
        look(board, 30, 8, 10, 26, -60, 15);
        then(1, p -> p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE));
        press(buttons, "ropes/zip", 30);
        then(1, p -> PlaygroundSelfTest.backCamera = true);
        press(buttons, "ropes/zip_ride", 12);
        then(8, p -> KillClaude.LOGGER.info("[selftest] {} ropes: on the zipline {}", p.isPassenger() ? "ok" : "FAIL", p.position()));
        then(14, p -> {});
        then(60, p -> KillClaude.LOGGER.info("[selftest] {} ropes: off the zipline at {}", !p.isPassenger() ? "ok" : "FAIL", p.position()));
        then(1, p -> PlaygroundSelfTest.backCamera = false);
        press(buttons, "ropes/reset", 30);
    }
}
