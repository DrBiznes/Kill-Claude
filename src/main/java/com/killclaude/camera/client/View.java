package com.killclaude.camera.client;

import io.github.leawind.perspectiveapi.api.PerspectiveMath;
import io.github.leawind.perspectiveapi.api.PerspectiveState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Where the camera is and what it looks at, in Minecraft's angles: degrees, pitch down, yaw clockwise from south, roll clockwise. */
record View(Vec3 at, float pitch, float yaw, float roll, float fov) {
    static View of(PerspectiveState state) {
        Vector3f euler = PerspectiveMath.toEulerDeg(state.rotation(), new Vector3f());
        return new View(new Vec3(state.position().x(), state.position().y(), state.position().z()), euler.x, euler.y, euler.z, state.getFovDeg());
    }

    static View towards(Vec3 at, Vec3 target, float fov) {
        Vec3 way = target.subtract(at);
        return new View(at, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 0, fov);
    }

    /** Turns the short way round. */
    View lerp(View to, double t) {
        return new View(at.lerp(to.at, t), (float) Mth.lerp(t, pitch, to.pitch), Mth.rotLerp((float) t, yaw, to.yaw), (float) Mth.lerp(t, roll, to.roll), (float) Mth.lerp(t, fov, to.fov));
    }

    View at(Vec3 place) {
        return new View(place, pitch, yaw, roll, fov);
    }

    void write(PerspectiveState.Mutable state) {
        state.position().set(at.x, at.y, at.z);
        PerspectiveMath.eulerDegToQuat(pitch, yaw, roll, state.rotation()).normalize();
        state.setFovDeg(Mth.clamp(fov, 5, 150));
    }

    static double ease(double t) {
        return Mth.smoothstep(Mth.clamp(t, 0, 1));
    }

    static double easeOut(double t) {
        double left = 1 - Mth.clamp(t, 0, 1);
        return 1 - left * left * left;
    }
}
