package com.killclaude.camera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A boss gets up: over to it, a slow move past its front from low down, and back before it can do anything. */
final class BossFilm extends Film {
    private static final double IN = 0.5, OUT = 0.45, DRIFT = 9, PUSH = 0.1;
    /** Degrees to the side of the line from the boss to the player, best first. */
    private static final int[] SIDES = {24, -24, 42, -42, 8, -8, 65, -65};

    private final int id;
    private final double length;
    private @Nullable Entity boss;
    private double angle, far, sign;

    BossFilm(int id, int ticks) {
        this.id = id;
        this.length = ticks / 20.0;
    }

    @Override
    double length() {
        return length;
    }

    @Override
    boolean ready(Minecraft mc) {
        boss = mc.level.getEntity(id);
        if (boss == null) return false;
        Vec3 to = mc.player.position().subtract(boss.position());
        double line = Math.atan2(to.z, to.x), wants = distance();
        far = 0;
        for (int side : SIDES) {
            double a = line + Math.toRadians(side);
            Vec3 way = place(a, wants).subtract(middle(1));
            double room = way.length() * ShoulderView.free(boss, middle(1), way);
            if (room < far + 0.5) continue;
            far = room;
            angle = a;
            sign = -Math.signum(side);
            if (room >= way.length() * 0.95) break;
        }
        far = Math.min(wants, far);
        return true;
    }

    private double distance() {
        return Math.max(4.5, boss.getBbHeight() * 1.45 + boss.getBbWidth() * 0.6);
    }

    private Vec3 middle(float partialTick) {
        return boss.getPosition(partialTick).add(0, boss.getBbHeight() * 0.55, 0);
    }

    /** Below its middle, so that it stands tall. */
    private Vec3 place(double a, double away) {
        return boss.getPosition(1).add(Math.cos(a) * away, Math.max(0.9, boss.getBbHeight() * 0.32), Math.sin(a) * away);
    }

    @Override
    View shoot(double t, View from, View live, float partialTick) {
        double way = t / length;
        View shot = View.towards(place(angle + Math.toRadians(DRIFT * sign * way), far * (1 - PUSH * way)), middle(partialTick), 55);
        if (t < IN) return from.lerp(shot, View.ease(t / IN));
        return shot.lerp(live, View.ease((t - (length - OUT)) / OUT));
    }
}
