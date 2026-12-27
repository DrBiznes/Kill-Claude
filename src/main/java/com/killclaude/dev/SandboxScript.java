package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Sandbox, crossed on foot by a real client, for {@link PlaygroundSelfTest}. */
final class SandboxScript {
    private SandboxScript() {}

    private static Vec3 at(ServerPlayer player) {
        return player.position().subtract(Vec3.atLowerCornerOf(Sandbox.ORIGIN));
    }

    private static void look(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        Vec3 to = new Vec3(x, y, z).add(Vec3.atLowerCornerOf(Sandbox.ORIGIN));
        player.teleportTo(player.serverLevel(), to.x, to.y, to.z, Set.of(), yaw, pitch);
    }

    static void walk(Map<String, PlacedButton> buttons) {
        // Far from the board its command block sleeps.
        BlockPos board = buttons.get("sandbox/in").buttonPos();
        view(120, board.getX() + 0.5, board.getY() + 6, board.getZ() + 0.5, 0, 40, true);
        press(buttons, "sandbox/in", 5);
        // Sculpted and put up on the way: a slow machine needs a while.
        then(300, p -> {});
        then(5, p -> check("in The Sandbox", p.level().dimension() == KcIds.RUN && at(p).distanceTo(new Vec3(0.5, 61, 134.5)) < 3, "at " + at(p)));
        // Straight on: over the shore, the bridge and the hill, into the castle's hall. Only the forward key, and jump where that is not enough.
        double[] last = {999};
        for (int i = 0; i < 70; i++) then(10, p -> {
            double z = at(p).z;
            PlaygroundSelfTest.walk = z < 12 ? "" : last[0] - z < 0.8 ? "wj" : "w";
            last[0] = z;
        });
        then(5, p -> {
            PlaygroundSelfTest.walk = "";
            check("walked from the way in to the castle's hall", at(p).z < 13 && at(p).y > 72, "at " + at(p));
        });
        // Off the bridge: it is deep, and costs nothing.
        float[] health = new float[1];
        then(100, p -> {
            health[0] = p.getHealth();
            look(p, 6.5, 64, 72.5, -60, 15);
        });
        then(5, p -> check("a fall into the canyon costs nothing", p.getHealth() >= health[0] && at(p).y < 30, p.getHealth() + " of " + health[0] + " health, at " + at(p)));
        // Out through the gap in the frame.
        then(100, p -> look(p, 151.5, 30, -60, -90, 20));
        then(5, p -> check("the clouds bring you back", at(p).distanceTo(new Vec3(0.5, 61, 134.5)) < 3, "at " + at(p)));
        for (double[] v : new double[][] {{-76, 28, 48, -120, -10}, {8, 63, 92, -120, 5}, {-20, 28, 66, -5, -25}, {48, 65, 60, 150, 0}, {-46, 66, -14, 150, -5}, {0, 74, 40, 180, -10}}) {
            then(60, p -> look(p, v[0] + 0.5, v[1], v[2] + 0.5, (float) v[3], (float) v[4]));
        }
        then(20, p -> look(p, 4.5, 61, 134, 0, 30));
        then(40, p -> {
            BlockPos button = Sandbox.ORIGIN.offset(4, 62, 136);
            p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(button.getCenter(), Direction.UP, button, false));
        });
        then(5, p -> check("back in the playground", Playground.isPlayground(p.level()), "in " + p.level().dimension().location()));
    }
}
