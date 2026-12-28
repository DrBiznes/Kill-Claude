package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.FreeSled;
import com.killclaude.physics.slide.SledRun;
import com.killclaude.physics.slide.SlidePlot;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The loose sled on its run in the playground, ridden by a real client with real keys, for {@link PlaygroundSelfTest}. */
final class SlideScript {
    private SlideScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} sled: {}", ok ? "ok" : "FAIL", what);
    }

    private static FreeSled mine(ServerPlayer player) {
        SledRun run = SledRun.of(player.serverLevel(), SlidePlot.OWNER);
        return run == null ? null : run.sleds().stream().filter(s -> s.riders().contains(player)).findFirst().orElse(null);
    }

    static void sled(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("sled")).findFirst().orElseThrow();
        Chute chute = SlidePlot.chute(board.plot());
        BlockPos above = board.plot().at(-14, 72, -14);
        view(120, above.getX(), above.getY(), above.getZ(), -42, 34, true);
        press(buttons, "sled/ride", 60);
        then(0, p -> result(mine(p) != null, "sits on it at the start"));
        double[] fastest = new double[1];
        int[] off = new int[1];
        boolean[] down = new boolean[1];
        for (int i = 0; i < 420; i++) {
            int step = i;
            then(2, p -> {
                if (down[0]) return;
                FreeSled sled = mine(p);
                if (sled == null) {
                    off[0]++;
                    PlaygroundSelfTest.walk = "";
                    return;
                }
                double along = SledRun.of(p.serverLevel(), SlidePlot.OWNER).along(sled);
                Vec3 at = sled.position(p.serverLevel()), v = SableBridge.velocity(p.serverLevel(), sled.id);
                double[] hands = SlideRobot.hands(chute, along, at, sled.nose(p.serverLevel()), v);
                // Keys: forward all the way, and left or right.
                PlaygroundSelfTest.walk = "w" + (hands[0] > 0.2 ? "a" : hands[0] < -0.2 ? "d" : "");
                Vec3 look = chute.at(Math.min(chute.length(), along + 14)).subtract(p.getEyePosition());
                if (step % 2 == 0) p.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition().x + look.x, p.getEyePosition().y + look.y, p.getEyePosition().z + look.z));
                fastest[0] = Math.max(fastest[0], v.length());
                if (step % 6 == 0) KillClaude.LOGGER.info("[selftest] sled: along {} speed {} runners {} keys {}", Math.round(along), Math.round(v.length() * 10) / 10.0, sled.runnersDown(), PlaygroundSelfTest.walk);
                if (along > chute.length() - 12) down[0] = true;
            });
        }
        then(0, p -> {
            PlaygroundSelfTest.walk = "";
            result(down[0], "down with real keys, off it in " + off[0] + " looks, fastest " + fastest[0]);
        });
    }
}
