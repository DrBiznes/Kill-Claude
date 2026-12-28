package com.killclaude.client.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** What one world of the run dimension has over it, round it and in the air. A client doesn't know which level it stands in, so it goes by the place. */
abstract class Scene {
    final AABB place;
    final Vec3 origin;

    /** @param around how far it goes from the site's origin, along x and along z */
    Scene(BlockPos origin, double alongX, double alongZ) {
        this.origin = Vec3.atLowerCornerOf(origin);
        place = new AABB(this.origin, this.origin).inflate(alongX, 0, alongZ).setMinY(-64).setMaxY(400);
    }

    /** Instead of the game's own sky. False: draw that one. */
    boolean sky(Frame frame, Runnable setupFog) {
        return false;
    }

    /** Right after the sky, behind every real block. */
    void behind(Frame frame) {}

    /** Solid things between the real blocks. */
    void among(Frame frame) {}

    /** What can be seen through: storm, light, and what falls. Last of all. */
    void veil(Frame frame) {}

    /** The colour of the haze, or null for the biome's. */
    @Nullable Vec3 haze(Vec3 eye) {
        return null;
    }

    /**
     * Where the haze on real blocks starts and where it has taken everything, or null for the game's.
     *
     * @param seen how far chunks are drawn
     */
    float @Nullable [] reach(Vec3 eye, float seen) {
        return null;
    }

    /** Whether the rising sun may colour the haze. */
    boolean sunrise() {
        return true;
    }

    /** @param skyLight how much daylight the game has put into {@code colors} */
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {}
}
