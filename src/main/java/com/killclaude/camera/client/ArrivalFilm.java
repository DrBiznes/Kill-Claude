package com.killclaude.camera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** The other side of the gate, or of the way between two layers: from above and behind into the player's eyes while the screen opens. They can walk already. */
public final class ArrivalFilm extends Film {
    private static final double SECONDS = 1.7;
    /** Of how far it wants to be; with less there is only a wall to see. */
    private static final double ENOUGH = 0.45;

    /** How long it stays up there first, to see them put together (docs/CAMERA.md §4d). */
    private final double stays;
    private double room;

    public ArrivalFilm() {
        this(0);
    }

    ArrivalFilm(double stays) {
        this.stays = stays;
    }

    @Override
    double length() {
        return stays + SECONDS;
    }

    @Override
    boolean locks() {
        return false;
    }

    @Override
    boolean bars() {
        return false;
    }

    @Override
    boolean ready(Minecraft mc) {
        room = ShoulderView.free(mc.player, mc.player.getEyePosition(), way(mc.player.getYRot())) * 0.95;
        return room > ENOUGH;
    }

    private static Vec3 way(float yaw) {
        return Vec3.directionFromRotation(0, yaw).scale(-3.6).add(0, 2.2, 0);
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        View above = View.towards(live.at().add(way(live.yaw()).scale(room)), live.at().subtract(way(live.yaw()).multiply(1.2, 0.1, 1.2)), live.fov() + 8);
        return above.lerp(live, View.ease((t - stays) / SECONDS));
    }
}
