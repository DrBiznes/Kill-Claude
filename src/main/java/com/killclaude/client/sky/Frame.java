package com.killclaude.client.sky;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * One picture of the world as a {@link Scene} draws it.
 *
 * @param time in ticks, the same for every player
 * @param far  how far from the eye anything can be drawn at all
 */
record Frame(ClientLevel level, Camera camera, Vec3 eye, Matrix4f modelView, Matrix4f projection, double time, float far) {
    /** Turned as the camera is, with the eye at (0, 0, 0). */
    Matrix4f turned() {
        return pose().last().pose();
    }

    PoseStack pose() {
        PoseStack pose = new PoseStack();
        pose.mulPose(modelView);
        return pose;
    }
}
