package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.Plot;
import com.killclaude.world.tube.Mailman;
import com.killclaude.world.tube.MailmanEntity;
import com.killclaude.world.tube.TubeMap;
import com.killclaude.world.tube.TubeModule;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubeStation;
import java.util.Map;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Rides the playground's mail tubes, for {@link PlaygroundSelfTest}. */
final class TubeScript {
    private TubeScript() {}

    static void tubes(Map<String, PlacedButton> buttons) {
        Plot plot = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("tubes")).findFirst().map(Board::plot).orElseThrow();
        for (double[] look : new double[][] {{-12, 16, -8, -40, 18}, {50, 18, 40, 100, 14}, {6.5, 2, -1, 0, -10}, {22, 12, 20, -95, 0}}) {
            BlockPos o = plot.origin();
            view(60, o.getX() + look[0], o.getY() + look[1], o.getZ() + look[2], (float) look[3], (float) look[4], true);
        }
        then(0, player -> player.setGameMode(GameType.ADVENTURE));
        press(buttons, "tubes/ride", 200);
        then(5, player -> at(player, "ride to the end", 2));
        press(buttons, "tubes/back", 200);
        then(5, player -> at(player, "ride back", 0));

        // Out at the stop between.
        press(buttons, "tubes/ride", 5);
        // The keyboard is the client's, so this calls what sneaking calls. TubeGameTests has the key itself.
        then(160, player -> {
            if (player.getVehicle() instanceof com.killclaude.world.tube.TubeRideEntity ride) ride.leaveAtNext(player);
        });
        then(5, player -> at(player, "sneaking gets you out at the next stop", 1));

        // By hand: into the cabin, a look at the map from inside, a real click on it.
        press(buttons, "tubes/station", 40);
        then(40, player -> {
            Vec3 feet = TubeNets.of(player.level()).stops().get(0).feet();
            player.teleportTo(feet.x, feet.y, feet.z);
        });
        aim(0, 1);
        then(10, player -> check("nobody leaves without a click", !player.isPassenger(), player.blockPosition().toShortString()));
        then(6, player -> PlaygroundSelfTest.walk = "k");
        then(170, player -> PlaygroundSelfTest.walk = "");
        then(5, player -> at(player, "a place clicked on the map", 1));

        // The mailman, coming and going.
        press(buttons, "tubes/mailman", 300);
        then(60, player -> {
            MailmanEntity body = Mailman.body(player.serverLevel());
            check("the mailman comes when he is called", body != null && !body.isPassenger() && body.distanceTo(player) < 6, body == null ? "nobody" : body.blockPosition().toShortString());
            if (body != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, body.getEyePosition());
        });
        then(100, player -> {
            if (Mailman.body(player.serverLevel()) instanceof MailmanEntity body) body.interact(player, InteractionHand.MAIN_HAND);
        });
    }

    /** Turns to a station's mark on the map of another. */
    private static void aim(int from, int to) {
        then(40, player -> {
            TubeNet net = TubeNets.of(player.level());
            TubeNet.Stop stop = net.stops().get(from);
            Vec3 mark = new TubeMap(net).stop(to);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, TubeStation.map(stop).add(stop.right().scale(mark.x)).add(0, mark.y, 0));
        });
    }

    /** Every line of the hub, there and back, on the new land. */
    static void hub(Map<String, PlacedButton> buttons) {
        // A button far from everybody does nothing.
        then(60, player -> {
            Vec3 at = buttons.get("hub/land_after").buttonPos().getCenter();
            player.teleportTo(at.x, at.y, at.z);
        });
        press(buttons, "hub/land_after", 600);
        then(0, player -> check("on the new land", com.killclaude.world.hub.Hub.isHub(player.level()), player.blockPosition().toShortString()));
        double x = com.killclaude.rooms.content.hub.Homestead.ORIGIN.getX();
        view(80, x + 60, 158, 60, 140, 28, true);
        view(80, x + 9, 126, -28, -35, 5, true);
        view(80, x + 4, 146, -66, -140, 5, true);
        // The post office from its door and from above, and where the cards come out over the gate's wall.
        view(80, x + 31, 116, 77, 18, -5, true);
        view(80, x + 14, 138, 68, -40, 25, true);
        view(80, x + 8, 146, -80, 185, 5, true);
        then(5, player -> player.getInventory().clearContent());
        // The gate's station from the road, and its map from inside the cabin with a place looked at.
        then(100, player -> {
            Vec3 at = TubeNets.of(player.level()).stops().get(1).at(-1.5, 9);
            player.teleportTo(at.x, at.y + 1, at.z);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, TubeNets.of(player.level()).stops().get(1).feet().add(0, 2.5, 0));
        });
        for (int stop : new int[] {1, 0}) {
            then(20, player -> {
                Vec3 feet = TubeNets.of(player.level()).stops().get(stop).feet();
                player.teleportTo(feet.x, feet.y, feet.z);
            });
            aim(stop, 4);
            then(60, player -> {});
        }
        // The mailman at home, from his front and from the side with the bag.
        for (double[] at : new double[][] {{-1.6, 4.6}, {0.6, 3.6}}) then(60, player -> {
            TubeNet net = TubeNets.of(player.level());
            TubeNet.Stop stop = net.stops().get(Math.max(0, Mailman.stop(player.serverLevel())));
            Vec3 from = stop.at(at[0], at[1]);
            player.teleportTo(from.x, from.y, from.z);
            if (Mailman.body(player.serverLevel()) instanceof MailmanEntity body) player.lookAt(EntityAnchorArgument.Anchor.EYES, body.position().add(0, 1.2, 0));
        });
        for (TubeNet.Line line : com.killclaude.rooms.content.hub.HubTubes.net(false).lines()) {
            for (int[] way : new int[][] {{line.from(), line.to()}, {line.to(), line.from()}}) {
                then(200, player -> {
                    player.setGameMode(GameType.ADVENTURE);
                    TubeNet net = TubeNets.of(player.level());
                    Vec3 out = net.stops().get(way[0]).out();
                    player.teleportTo(out.x, out.y, out.z);
                    com.killclaude.world.tube.Tubes.send(player, net, way[0], way[1]);
                });
                then(0, player -> at(player, "from " + way[0] + " to " + way[1], way[1]));
            }
        }
    }

    private static void at(ServerPlayer player, String what, int stop) {
        TubeNet net = TubeNets.of(player.level());
        double off = player.position().distanceTo(net.stops().get(stop).out());
        // The mailman may be on his round.
        int rides = player.serverLevel().getEntities(TubeModule.RIDE.get(), e -> !(e.getFirstPassenger() instanceof MailmanEntity)).size();
        check(what, !player.isPassenger() && off < 2.5 && rides == 0, "at " + player.blockPosition().toShortString() + ", " + off + " from the stop, " + rides + " carriers left");
    }
}
