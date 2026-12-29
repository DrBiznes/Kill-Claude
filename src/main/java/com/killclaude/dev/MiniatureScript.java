package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubWorlds;
import com.killclaude.world.Playground;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.Unveiled;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The buttons of the miniature worlds' board, for {@link PlaygroundSelfTest}: what a player finds in the hub's workshop, and the sheet coming off. */
final class MiniatureScript {
    private MiniatureScript() {}

    static void miniatures(Map<String, PlacedButton> buttons) {
        look(buttons, "covered", MiniWorld.COVERED, MiniWorld.COVERED);
        look(buttons, "visited", MiniWorld.UNFINISHED, MiniWorld.COVERED);
        look(buttons, "beaten", MiniWorld.FINISHED, MiniWorld.COVERED);
        look(buttons, "both", MiniWorld.FINISHED, MiniWorld.FINISHED);
        look(buttons, "all", MiniWorld.FINISHED, MiniWorld.FINISHED, MiniWorld.FINISHED, MiniWorld.FINISHED, MiniWorld.FINISHED);
        look(buttons, "renovated", MiniWorld.UNFINISHED, MiniWorld.COVERED);
    }

    private static void look(Map<String, PlacedButton> buttons, String key, int... stages) {
        // Up to it: a button far from everybody does nothing.
        BlockPos front = buttons.get("miniatures/" + key).buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "miniatures/" + key, key.equals("covered") || key.equals("renovated") ? 440 : 60);
        then(40, player -> check(key + " leads to the tables", player.position().distanceTo(HubLayout.LAND.world(HubWorlds.BEFORE_THEM).with(net.minecraft.core.Direction.Axis.Y, player.getY())) < 2,
                "at " + player.blockPosition().toShortString()));
        for (int i = 0; i < stages.length; i++) {
            int world = i;
            BlockPos table = HubWorlds.at(i);
            net.minecraft.core.Direction faces = HubWorlds.of(i).faces(), beside = faces.getClockWise();
            // Close by, where the sheet comes off, and then from further into the room.
            for (double[] far : new double[][] {{3.4, 130}, {8, 40}}) {
                then((int) far[1], player -> {
                    PlaygroundSelfTest.closeUp = key.equals("beaten") && world == 0 && far[0] < 4;
                    player.setGameMode(GameType.SPECTATOR);
                    Vec3 at = HubLayout.LAND.world(Vec3.atBottomCenterOf(table)), eye = at.add(faces.getStepX() * far[0] + beside.getStepX() * far[0] * 0.35, 2.2, faces.getStepZ() * far[0] + beside.getStepZ() * far[0] * 0.35), d = at.add(0, 1.9, 0).subtract(eye);
                    player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
                });
            }
            then(0, player -> {
                int is = Profiles.get(player, Unveiled.PART).get(MiniWorld.ALL.get(world).id());
                check(key + ", " + MiniWorld.ALL.get(world).id(), is == stages[world], "stage " + is + ", expected " + stages[world]);
            });
        }
        // A table is in everybody's way, as a world's or as a bench.
        if (key.equals("covered")) {
            bump(0);
            bump(1);
        }
        then(60, player -> Playground.enter(player));
    }

    /** Walks at a table from two and a half blocks beside it, on the player's own keys. */
    private static void bump(int world) {
        Vec3 table = HubLayout.LAND.world(Vec3.atBottomCenterOf(HubWorlds.at(world)));
        then(20, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), table.x, table.y, table.z + 2.4, Set.of(), 180, 0);
        });
        then(12, player -> PlaygroundSelfTest.walk = "w");
        then(10, player -> PlaygroundSelfTest.walk = "");
        then(0, player -> check(MiniWorld.ALL.get(world).id() + " is in the way", player.getZ() - table.z > 1.2, "ended " + (player.getZ() - table.z) + " blocks from its middle"));
    }
}
