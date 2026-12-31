package com.killclaude.combat.gun.own.notfound.client;

import com.killclaude.combat.gun.own.notfound.LostShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** The number itself, which faces you and falls apart as it goes. */
final class LostRenderer extends ShotRenderer<LostShot> {
    private static final String[][] DIGITS = {{"#.#", "#.#", "###", "..#", "..#"}, {"###", "#.#", "#.#", "#.#", "###"}, {"#.#", "#.#", "###", "..#", "..#"}};

    LostRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(LostShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (shot.state() == LostShot.State.GONE) return;
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        for (int row = 0; row < 5; row++) {
            // Rows slip sideways, more on the way out.
            float slip = Mth.sin(row * 2.4f + (int) age * 1.7f) * (shot.state() == LostShot.State.BACK ? 0.2f : 0.5f);
            for (int digit = 0; digit < 3; digit++) for (int column = 0; column < 3; column++) {
                if (DIGITS[digit][row].charAt(column) != '#') continue;
                float x = digit * 4 + column - 5.5f + slip, y = 1.5f - row;
                box(solid, pose, new float[] {x, y, -0.5f, x + 1, y + 1, 0.5f}, digit == 1 ? 0xB8FFF6 : TEAL, 255);
            }
        }
    }
}
