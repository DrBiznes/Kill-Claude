package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLedge;
import com.killclaude.world.plane.PaperPlaneEntity;
import com.killclaude.world.plane.Planes;
import java.util.Map;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Flies the paper plane with a real client, in the playground and from the hub's ledge, for {@link PlaygroundSelfTest}. */
final class PlaneScript {
    private PlaneScript() {}

    private static Vec3 start = Vec3.ZERO;

    static void plane(Map<String, PlacedButton> buttons) {
        // The plane on its deck, from behind and from the side.
        press(buttons, "plane/deck", 60);
        then(40, player -> {
            Planes.Pad pad = Planes.field(player.level()).pads().get(0);
            check("a plane waits on the deck", Planes.waiting(player.serverLevel(), pad) != null, pad.at().toString());
            player.teleportTo(pad.at().x + 2.2, pad.at().y + 0.3, pad.at().z - 3.2);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, pad.at().add(0, 0.5, 0.3));
        });
        then(40, player -> {});
        // By hand: looked at and clicked with the real use key.
        press(buttons, "plane/deck", 20);
        then(10, player -> {
            Vec3 at = Planes.field(player.level()).pads().get(0).at();
            player.teleportTo(at.x, at.y, at.z - 2.4);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0, 0.4, 0));
        });
        then(20, player -> PlaygroundSelfTest.walk = "k");
        then(4, player -> PlaygroundSelfTest.walk = "5");
        flight("a click on the plane");
        // And by the button, turning on the way.
        press(buttons, "plane/fly", 2);
        flight("the button");
        then(2, player -> PlaygroundSelfTest.walk = "5");
        then(4, player -> PlaygroundSelfTest.walk = "");
        then(2, player -> PlaygroundSelfTest.walk = "5");
        then(4, player -> PlaygroundSelfTest.walk = "");
    }

    /** From just after boarding to standing on the ground. */
    private static void flight(String how) {
        then(30, player -> {
            PlaygroundSelfTest.walk = "";
            start = player.position();
            check(how + " puts them in it", player.getVehicle() instanceof PaperPlaneEntity plane && plane.isFlying(), String.valueOf(player.getVehicle()));
        });
        then(60, player -> {
            check("it leaves the deck", player.getVehicle() instanceof PaperPlaneEntity && player.position().distanceTo(start) > 8, (int) player.position().distanceTo(start) + " blocks");
            turn(player, 70, 12);
        });
        then(80, player -> turn(player, 0, 40));
        then(60, player -> turn(player, -60, 8));
        then(700, player -> turn(player, 0, 30));
        then(5, player -> check("it comes down and lets them out", !player.isPassenger() && player.isAlive() && player.position().distanceTo(start) > 60,
                (int) player.position().distanceTo(start) + " blocks away, " + (int) (start.y - player.getY()) + " lower, health " + player.getHealth()));
    }

    /** Looks so many degrees to the side of where the plane points, and so many down. */
    private static void turn(ServerPlayer player, float aside, float down) {
        if (!(player.getVehicle() instanceof PaperPlaneEntity plane)) return;
        Vec3 way = Vec3.directionFromRotation(down, plane.getYRot() + aside);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition().add(way.scale(30)));
    }

    /** The ledge in the hub: what stands there, and a flight down to the island. */
    static void hub(Map<String, PlacedButton> buttons) {
        press(buttons, "hub/land_after", 600);
        Planes.Pad pad = HubLedge.inWorld().pads().get(0);
        Vec3 p = pad.at();
        then(0, player -> check("on the new land", com.killclaude.world.hub.Hub.isHub(player.level()), player.blockPosition().toShortString()));
        view(80, p.x + 16, p.y + 11, p.z + 8, 125, 28, true);
        view(80, p.x - 20, p.y + 4, p.z - 4, -75, 8, true);
        view(80, p.x, p.y + 2.4, p.z - 15, 0, 12, true);
        view(80, p.x + 2.4, p.y + 0.4, p.z - 3.4, 35, 8, true);
        then(80, player -> {
            check("a plane waits on the ledge", Planes.waiting(player.serverLevel(), pad) != null, p.toString());
            player.setGameMode(GameType.ADVENTURE);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            check("the ledge throws them off", Planes.launch(player, pad), p.toString());
        });
        then(4, player -> PlaygroundSelfTest.walk = "5");
        flight("the ledge");
        then(40, player -> check("a new plane lies ready", Planes.waiting(player.serverLevel(), pad) != null || player.position().distanceTo(p) > 96, p.toString()));
        then(2, player -> PlaygroundSelfTest.walk = "5");
        then(4, player -> PlaygroundSelfTest.walk = "");
        then(2, player -> PlaygroundSelfTest.walk = "5");
        then(4, player -> PlaygroundSelfTest.walk = "");
    }
}
