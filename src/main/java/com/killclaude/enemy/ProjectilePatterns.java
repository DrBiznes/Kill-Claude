package com.killclaude.enemy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Direction math for projectile patterns (TECH_ARCHITECTURE §5). Pure functions returning unit
 * directions; the caller feeds them to {@link EnemyProjectiles#spawn}. Angles are Minecraft yaw degrees.
 */
public final class ProjectilePatterns {
    private ProjectilePatterns() {}

    /** Straight at a point. */
    public static Vec3 aimed(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return d.lengthSqr() < 1.0e-8 ? new Vec3(0, 0, 1) : d.normalize();
    }

    /** At a point, flattened to the horizontal plane. */
    public static Vec3 aimedFlat(Vec3 from, Vec3 to) {
        Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
        return d.lengthSqr() < 1.0e-8 ? new Vec3(0, 0, 1) : d.normalize();
    }

    /** {@code count} evenly spaced horizontal directions, the first at {@code phaseDeg}. */
    public static List<Vec3> ring(int count, float phaseDeg) {
        List<Vec3> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            out.add(flat(phaseDeg + i * 360f / count));
        }
        return out;
    }

    /** Volley number {@code volley} of a spiral with {@code arms} arms that turns {@code stepDeg} per volley. */
    public static List<Vec3> spiralStep(int arms, float startDeg, float stepDeg, int volley) {
        return ring(arms, startDeg + stepDeg * volley);
    }

    /** Horizontal unit vector for a yaw. */
    public static Vec3 flat(float yawDeg) {
        float rad = yawDeg * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }
}
