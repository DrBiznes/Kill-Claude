package com.killclaude.client.sky;

import net.minecraft.core.BlockPos;

/** Everywhere without a scene of its own, such as round the closed rooms: the sea of clouds. */
final class OpenScene extends Scene {
    private final CloudSea sea = new CloudSea();

    OpenScene() {
        super(BlockPos.ZERO, 0, 0);
    }

    @Override
    void behind(Frame frame) {
        Backdrop drop = Backdrop.behind(frame, CloudSea.REACH);
        sea.behind(drop, frame, frame.level().getCloudColor(0));
        drop.done();
    }

    @Override
    void among(Frame frame) {
        sea.among(frame, frame.level().getCloudColor(0));
    }
}
