package com.killclaude.camera.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** From in front of the party, where everybody picks what they start with, up over the player's shoulder and down into their eyes. */
public final class EntranceFilm extends Film {
    public static final double SECONDS = 2.3;
    private final View start;

    public EntranceFilm(Vec3 at, float pitch, float yaw, float fov) {
        this.start = new View(at, pitch, yaw, 0, fov);
    }

    @Override
    double length() {
        return SECONDS;
    }

    /** It is the way from the lobby's picture into your own eyes: cut short, the view would jump. */
    @Override
    boolean skippable() {
        return false;
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        double s = t / SECONDS, go = View.ease(s);
        Vec3 back = start.at().subtract(live.at()).multiply(1, 0, 1).normalize();
        Vec3 over = live.at().add(back.scale(2.6)).add(back.z * 1.5, 2.1, -back.x * 1.5);
        Vec3 at = start.at().lerp(over, go).lerp(over.lerp(live.at(), go), go);
        // Watches the player until it is above them, then looks where they look.
        View watching = View.towards(at, live.at().subtract(0, 0.5, 0).subtract(back.scale(1.5)), start.fov());
        View early = start.lerp(watching, View.ease(s / 0.5) * 0.7);
        View now = early.lerp(live, View.ease((s - 0.35) / 0.6));
        return new View(at, now.pitch(), now.yaw(), now.roll(), (float) Mth.lerp(View.ease(s), start.fov(), live.fov()));
    }
}
