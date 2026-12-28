package com.killclaude.client.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Round the sled courses there is nothing but stars, the aurora and a little snow, and the whole course can be seen from its top
 * (docs/SKIES.md §4).
 */
final class VoidScene extends Scene {
    private static final Vec3 SNOW = new Vec3(0.85, 0.9, 1);
    /** What is left of the daylight. Brighter than a night: at this speed the ice has to be seen from far off. */
    private static final Vector3f LIGHT = new Vector3f(0.62f, 0.66f, 0.8f);

    private final NightSky sky = new NightSky();
    private final Flakes snow = new Flakes(new Flakes.Kind(26, 0.1f, 0, 0.5f, true), 1500, 0x51EDL);
    private final Vec3 haze;
    private final FarLevel level;

    VoidScene(String id, BlockPos origin, Vec3 haze) {
        super(origin, 215, 205);
        this.haze = haze;
        level = new FarLevel(id, new Vector3f(LIGHT).mul(1.1f));
    }

    @Override
    Vec3 haze(Vec3 eye) {
        return haze;
    }

    @Override
    boolean sunrise() {
        return false;
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        return new float[] {140, 620};
    }

    @Override
    boolean sky(Frame frame, Runnable setupFog) {
        sky.render((float) (frame.time() % 1_000_000), frame.modelView(), setupFog);
        return true;
    }

    @Override
    void behind(Frame frame) {
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        snow.draw(frame, 0.35, new Vec3(0.01, -0.05, 0.02), SNOW, 0.8f);
    }

    @Override
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {
        colors.sub(skyLight * (1 - LIGHT.x), skyLight * (1 - LIGHT.y), skyLight * (1 - LIGHT.z));
        colors.max(new Vector3f(0.05f, 0.05f, 0.08f));
    }
}
