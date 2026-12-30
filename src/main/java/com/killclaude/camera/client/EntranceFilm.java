package com.killclaude.camera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * From in front of the party, where everybody picks what they start with, round the player and over their shoulder into their own
 * view. They face the hub already, with the port behind them, so the camera is what turns: half a circle, from the sea to the island.
 */
public final class EntranceFilm extends Film {
    public static final double SECONDS = 2.3;
    /** How far over the straight way the camera rises as it goes round. */
    private static final double RISE = 1.1;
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
        Minecraft mc = Minecraft.getInstance();
        double s = t / SECONDS, go = View.ease(s);
        Vec3 head = mc.player == null ? live.at() : mc.player.getEyePosition(partialTick);
        Vec3 out = start.at().subtract(head), in = live.at().subtract(head);
        double far = out.horizontalDistance(), near = in.horizontalDistance(), first = Math.atan2(out.x, out.z);
        // Round to where the player's own view is; from inside their eyes that has no side, so it ends straight behind them. Always the same way round.
        double turn = near > 0.2 ? Mth.positiveModulo(Math.atan2(in.x, in.z) - first, Math.PI * 2) : Math.PI;
        if (turn < 0.5) turn += Math.PI * 2;
        double angle = first + turn * go, reach = Mth.lerp(go, far, near);
        Vec3 at = new Vec3(head.x + Math.sin(angle) * reach, Mth.lerp(go, start.at().y, live.at().y) + Math.sin(Math.PI * go) * RISE, head.z + Math.cos(angle) * reach);
        // Looks at the player all the way round, and then where they look.
        View watching = View.towards(at, head.subtract(0, 0.3, 0), start.fov());
        View now = start.lerp(watching, View.ease(s / 0.25)).lerp(live, View.ease((s - 0.55) / 0.45));
        return new View(at, now.pitch(), now.yaw(), now.roll(), (float) Mth.lerp(View.ease(s), start.fov(), live.fov()));
    }
}
