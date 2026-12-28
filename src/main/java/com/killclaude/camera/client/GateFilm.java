package com.killclaude.camera.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** The gate takes the party: the camera steps out of the player, sees them before the light, and is drawn into it. */
public final class GateFilm extends Film {
    private static final double OUT = 1.2, SECONDS = 3.4, FROM_FAR = 70;

    /** How far above their eyes the camera stands, as low as it can. */
    private static final double[] UP = {1, 2.2, 3.6, 5.2};

    private final Vec3 gate;
    private final Vec3 front;
    private final BooleanSupplier holds;
    private Vec3 stand;
    private boolean flies;

    /**
     * @param gate  the middle of the light
     * @param front the way it faces
     * @param holds stays in the light while this is true
     */
    public GateFilm(Vec3 gate, Vec3 front, BooleanSupplier holds) {
        this.gate = gate;
        this.front = front;
        this.holds = holds;
    }

    @Override
    double length() {
        return SECONDS;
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

    @Override
    boolean ready(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition(), to = gate.subtract(eye), flat = to.multiply(1, 0, 1).normalize();
        Vec3 low = null;
        // Whoever called the run stands beside Claude's counter, so over it if need be.
        for (double up : UP) {
            for (int hand : new int[] {1, -1}) {
                Vec3 way = flat.scale(-5.5).add(-flat.z * 1.5 * hand, up, flat.x * 1.5 * hand);
                stand = eye.add(way.scale(ShoulderView.free(mc.player, eye, way) * 0.95));
                if (low == null) low = stand;
                // Not from behind the gate, from across the island or through a house.
                Vec3 fly = gate.subtract(stand);
                flies = fly.length() < FROM_FAR && fly.dot(front) < -2 && ShoulderView.free(mc.player, stand, fly.scale(0.95)) > 0.97;
                if (flies) return true;
            }
        }
        stand = low;
        return true;
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        // Between the light and the player, so that both are in the picture.
        View standing = View.towards(stand, live.at().lerp(gate, 0.35), live.fov());
        if (t < OUT) return from.lerp(standing, View.ease(t / OUT));
        double s = Math.min(1, (t - OUT) / (SECONDS - OUT));
        Vec3 to = flies ? gate.add(front.scale(0.6)) : stand.add(0, 5, 0);
        double way = flies ? Math.pow(s, 2.4) : View.ease(s);
        View now = View.towards(stand.lerp(to, way), gate.subtract(front.scale(6)), (float) (live.fov() + (flies ? 22 * way : 0)));
        // The first moment turns from the player to the light.
        View turned = standing.lerp(now, View.ease(s / 0.3));
        return new View(now.at(), turned.pitch(), turned.yaw(), 0, now.fov());
    }
}
