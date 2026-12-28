package com.killclaude.dev;

import com.killclaude.physics.slide.Chute;
import net.minecraft.world.phys.Vec3;

/** How a robot steers a sled: it looks a second ahead down the ice and turns the nose there, as anyone would, with keys that are down or up. */
final class SlideRobot {
    private SlideRobot() {}

    static double[] hands(Chute chute, double along, Vec3 at, Vec3 nose, Vec3 speed) {
        Vec3 aim = chute.at(along + 6 + speed.length() * 0.7).subtract(at);
        double off = Math.atan2(aim.x, aim.z) - Math.atan2(nose.x, nose.z);
        off = Math.atan2(Math.sin(off), Math.cos(off));
        return new double[] {Math.abs(off) < 0.08 ? 0 : Math.signum(off), 1};
    }
}
