package com.killclaude.camera.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Leaving a layer: the camera steps out of the player, up and behind, and sees them go. It stays there while the light is over the screen, and
 * {@link ArrivalFilm} comes back down the same way on the other side.
 */
final class LeaveFilm extends Film {
    private static final double OUT = 0.9;

    private final BooleanSupplier holds;
    private double room;

    /** @param holds stays out of the player while this is true */
    LeaveFilm(BooleanSupplier holds) {
        this.holds = holds;
    }

    @Override
    double length() {
        return OUT;
    }

    @Override
    boolean holds(Minecraft mc) {
        return holds.getAsBoolean();
    }

    /** They are gone in a moment anyway. */
    @Override
    boolean skippable() {
        return false;
    }

    /** Under a low roof it only goes as far as there is room. Too near, and their own body isn't drawn. */
    @Override
    boolean ready(Minecraft mc) {
        room = ShoulderView.free(mc.player, mc.player.getEyePosition(), way(mc.player.getYRot())) * 0.95;
        return true;
    }

    private static Vec3 way(float yaw) {
        return Vec3.directionFromRotation(0, yaw).scale(-3.6).add(0, 2.2, 0);
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        View above = View.towards(live.at().add(way(live.yaw()).scale(room)), live.at().subtract(way(live.yaw()).multiply(1.2, 0.1, 1.2)), live.fov() + 8);
        return t >= OUT ? above : from.lerp(above, View.ease(t / OUT));
    }
}
