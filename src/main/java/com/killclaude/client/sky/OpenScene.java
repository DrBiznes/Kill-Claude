package com.killclaude.client.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Everywhere without a scene of its own, such as round the closed rooms, and on the way home: the sea of clouds, and clouds above it. */
class OpenScene extends Scene {
    private final CloudSea sea = new CloudSea();
    private final @Nullable HighClouds clouds;
    private final Vec3 tint;

    OpenScene() {
        super(BlockPos.ZERO, 0, 0);
        clouds = null;
        tint = new Vec3(1, 1, 1);
    }

    /** The last hour of light: long clouds, lit from the side. */
    OpenScene(BlockPos middle, double alongX, double alongZ, Vec3 tint) {
        super(middle, alongX, alongZ);
        clouds = new HighClouds(0x40AD, 320, 0.45f, 0.04f);
        this.tint = tint;
    }

    @Override
    void behind(Frame frame) {
        Vec3 color = frame.level().getCloudColor(0).multiply(tint);
        Backdrop drop = Backdrop.behind(frame, clouds == null ? CloudSea.REACH : HighClouds.REACH);
        if (clouds != null) clouds.draw(drop, frame, color, 0.85);
        sea.behind(drop, frame, color);
        drop.done();
    }

    @Override
    void among(Frame frame) {
        sea.among(frame, frame.level().getCloudColor(0).multiply(tint));
    }
}
