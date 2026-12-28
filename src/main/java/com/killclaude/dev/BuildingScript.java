package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;

/** Our building blocks, from where a player looks at them and from close by, for {@link PlaygroundSelfTest}. */
final class BuildingScript {
    private BuildingScript() {}

    static void blocks(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("building_blocks")).findFirst().orElseThrow();
        BlockPos front = buttons.get("building_blocks/terraces").buttonPos().relative(board.facing(), 5);
        view(60, front.getX() + 0.5, front.getY(), front.getZ() + 0.5, board.facing().getOpposite().toYRot(), -5, false);
        for (int x0 : new int[] {0, 19, 38, 57}) {
            look(board, x0 + 8.5, 3, 7, 0, 12);
            look(board, x0 + 3, 1, 14.5, 0, 2);
            look(board, x0 + 4.5, 3, 9, 0, 45);
            look(board, x0 + 13, 1, 13, 0, 8);
        }
        look(board, 18, 2, 21.5, 0, 8);
        look(board, 8, 6, 23.5, 0, 45);
        press(buttons, "building_blocks/puzzle", 60);
        press(buttons, "building_blocks/moving", 60);
        then(5, player -> check("blocks: a lift and a sliding wall", PhysicsRegistry.count(player.serverLevel(), PlaygroundBuilder.OWNER + "/building_blocks") == 2, ""));
    }

    private static void look(Board board, double x, double y, double z, float yaw, float pitch) {
        BlockPos o = board.plot().origin();
        view(60, o.getX() + x, o.getY() + y, o.getZ() + z, yaw, pitch, true);
    }
}
