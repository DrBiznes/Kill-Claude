package com.killclaude.combat.gun.shot.client;

import com.killclaude.combat.thrown.JavelinShot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** The javelin of {@code art/items/melee_models.py}, in boxes: a long clay blade and a bead behind it, which is an exclamation mark, on a dark pole. */
final class JavelinRenderer extends ShotRenderer<JavelinShot> {
    private static final int POLE = 0x3C3A44, BRASS = 0xD6A040, CLAY = 0xD97757, LIGHT = 0xF6BA96;
    private static final float[][] BOXES = {
            {-0.8f, -0.8f, -16, 0.8f, 0.8f, 3}, {-1.2f, -1.2f, -17, 1.2f, 1.2f, -15}, {-1.4f, -1.4f, 2, 1.4f, 1.4f, 3.4f},
            {-1.6f, -1.6f, 4, 1.6f, 1.6f, 7}, {-0.8f, -0.8f, 7, 0.8f, 0.8f, 8.4f}, {-0.9f, -2.2f, 8.4f, 0.9f, 2.2f, 13}, {-0.7f, -1.5f, 13, 0.7f, 1.5f, 16}, {-0.5f, -0.7f, 16, 0.5f, 0.7f, 18.5f},
            {-0.4f, -2.7f, 8.8f, 0.4f, -2.2f, 13}, {-0.4f, 2.2f, 8.8f, 0.4f, 2.7f, 13}, {-1.3f, -0.5f, 9, 1.3f, 0.5f, 14}};
    private static final int[] COLOURS = {POLE, BRASS, BRASS, CLAY, BRASS, CLAY, CLAY, TEAL, TEAL, TEAL, LIGHT};

    JavelinRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    void draw(JavelinShot javelin, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        PickRenderer.along(pose, javelin.getDeltaMovement());
        boxes(pose, buffers, BOXES, COLOURS);
    }
}
