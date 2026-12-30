package com.killclaude.physics;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What Tool Use leaves in the air, for everyone near: the server only says where. The beam and the marks are drawn by physics/client/ToolUseClient. */
public final class ToolFx {
    private ToolFx() {}

    /** The tool's own colour, as on its crosshair and its model. */
    public static final int TEAL = 0x1FE0CC;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0x1F / 255f, 0xE0 / 255f, 0xCC / 255f), 0.9f);

    /** The grip closes on something. */
    public static void taken(ServerLevel level, Vec3 at) {
        level.sendParticles(DUST, at.x, at.y, at.z, 10, 0.45, 0.45, 0.45, 0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 4, 0.4, 0.4, 0.4, 0.02);
    }

    /** A throw: a ring where it left, and a short trail the way it goes. */
    public static void thrown(ServerLevel level, Vec3 from, Vec3 way) {
        Vec3 side = way.cross(Math.abs(way.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            Vec3 at = from.add(side.scale(Math.cos(a) * 0.8)).add(up.scale(Math.sin(a) * 0.8));
            level.sendParticles(DUST, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        for (int i = 1; i <= 5; i++) {
            Vec3 at = from.add(way.scale(i * 0.6));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0.01);
        }
    }

    /** A shove: a puff that opens out in front of the tool. */
    public static void shoved(ServerLevel level, Vec3 eye, Vec3 look) {
        Vec3 side = look.cross(Math.abs(look.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(look);
        for (int ring = 1; ring <= 3; ring++) {
            int count = 4 + ring * 3;
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count + ring;
                Vec3 at = eye.add(look.scale(0.8 + ring * 0.8)).add(side.scale(Math.cos(a) * 0.35 * ring)).add(up.scale(Math.sin(a) * 0.35 * ring));
                level.sendParticles(DUST, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }
}
