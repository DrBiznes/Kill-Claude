package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubTables;
import com.killclaude.world.Playground;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.Unveiled;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The buttons of the miniature worlds' board, for {@link PlaygroundSelfTest}: what a player finds on the hub's path, and the sheet coming off. */
final class MiniatureScript {
    private MiniatureScript() {}

    static void miniatures(Map<String, PlacedButton> buttons) {
        look(buttons, "covered", MiniWorld.COVERED, MiniWorld.COVERED);
        look(buttons, "visited", MiniWorld.UNFINISHED, MiniWorld.COVERED);
        look(buttons, "beaten", MiniWorld.FINISHED, MiniWorld.COVERED);
        look(buttons, "both", MiniWorld.FINISHED, MiniWorld.FINISHED);
        look(buttons, "renovated", MiniWorld.UNFINISHED, MiniWorld.COVERED);
    }

    private static void look(Map<String, PlacedButton> buttons, String key, int... stages) {
        press(buttons, "miniatures/" + key, key.equals("covered") || key.equals("renovated") ? 500 : 80);
        then(40, player -> check(key + " leads to the tables", player.position().distanceTo(HubLayout.LAND.world(HubTables.BEFORE_THEM).with(net.minecraft.core.Direction.Axis.Y, player.getY())) < 2,
                "at " + player.blockPosition().toShortString()));
        for (int i = 0; i < stages.length; i++) {
            int world = i;
            BlockPos table = HubTables.at(i);
            // From the path, and then close by.
            for (double[] far : new double[][] {{8, 130}, {3.4, 60}}) {
                then((int) far[1], player -> {
                    player.setGameMode(GameType.SPECTATOR);
                    Vec3 at = HubLayout.LAND.world(Vec3.atBottomCenterOf(table)), eye = at.add(-Math.signum(at.x) * far[0], 2.2, far[0] * 0.35), d = at.add(0, 1.9, 0).subtract(eye);
                    player.teleportTo(player.serverLevel(), eye.x, eye.y - player.getEyeHeight(), eye.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
                });
            }
            then(0, player -> {
                int is = Profiles.get(player, Unveiled.PART).get(MiniWorld.ALL.get(world).id());
                check(key + ", " + MiniWorld.ALL.get(world).id(), is == stages[world], "stage " + is + ", expected " + stages[world]);
            });
        }
        then(60, player -> Playground.enter(player));
    }
}
