package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.Plot;
import com.killclaude.world.tube.TubeModule;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubeStation;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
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

        // By hand: an address on the board, then onto the pad.
        press(buttons, "tubes/station", 20);
        then(20, player -> {
            BlockPos sign = TubeStation.address(TubeNets.of(player.level()), 0, 1);
            player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(sign.getCenter(), net.minecraft.core.Direction.NORTH, sign, false));
        });
        then(170, player -> {
            Vec3 feet = TubeNets.of(player.level()).stops().get(0).feet();
            player.teleportTo(feet.x, feet.y, feet.z);
        });
        then(5, player -> at(player, "an address picked on the board", 1));
    }

    /** Every line of the hub, there and back, on the new land. */
    static void hub(Map<String, PlacedButton> buttons) {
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
        int rides = player.serverLevel().getEntities(TubeModule.RIDE.get(), e -> true).size();
        check(what, !player.isPassenger() && off < 2.5 && rides == 0, "at " + player.blockPosition().toShortString() + ", " + off + " from the stop, " + rides + " carriers left");
    }
}
