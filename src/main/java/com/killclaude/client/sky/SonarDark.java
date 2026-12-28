package com.killclaude.client.sky;

import com.killclaude.rooms.content.branches.sonar.Sonar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/**
 * The dark in Sonar (docs/layers/cache/README.md §7d). The run world never gets dark by itself, so here what no lamp reaches loses most
 * of its light. It goes by where the camera is, as {@link CacheScene} does.
 */
final class SonarDark {
    private SonarDark() {}

    private static final AABB PLACE = new AABB(Sonar.ORIGIN).inflate(30, 24, 0).expandTowards(0, 0, 250).expandTowards(0, 0, -14);
    /** What is left where there is no light at all, and from which light level on nothing is taken. */
    private static final float LEAST = 0.16f, FULL = 9;

    static boolean here() {
        return PLACE.contains(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }

    static void light(int block, Vector3f colors) {
        colors.mul(LEAST + (1 - LEAST) * Math.min(1, block / FULL));
    }
}
