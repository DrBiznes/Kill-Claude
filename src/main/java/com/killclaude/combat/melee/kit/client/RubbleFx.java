package com.killclaude.combat.melee.kit.client;

import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Flung chunks of real blocks ({@code Fx.rubble}): small blocks with the floor's own texture, that tumble, land and crumble away. */
final class RubbleFx {
    private RubbleFx() {}

    /** Nearer to the eye than this a chunk is left out, so that none ever fills the view. */
    private static final double CLOSE = 2.4;

    static void draw(MeleeFxPayload p, float t) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        BlockState state = Block.stateById(p.variant() & 0xFFFFF);
        int count = p.variant() >> 20;
        double arc = p.b().y, facing = Math.atan2(p.b().z, p.b().x);
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 31 + p.a().z) ^ p.ticks());
        for (int i = 0; i < count; i++) {
            // Spread evenly from side to side, so that the cone reads as one; the rest by chance.
            double side = count == 1 ? 0 : (i + random.nextDouble()) / count - 0.5;
            double angle = facing + Math.toRadians(arc) * side;
            double far = p.size() * (0.3 + 0.7 * random.nextDouble());
            double flight = 6 + far * 0.8 + random.nextDouble() * 3;
            double high = 0.2 + random.nextDouble() * 1.0;
            float size = 0.16f + random.nextFloat() * (i % 5 == 0 ? 0.28f : 0.18f);
            float spin = (random.nextFloat() - 0.5f) * 50, turn = random.nextFloat() * 360, born = random.nextFloat() * 2;
            double f = Mth.clamp((t - born) / flight, 0, 1);
            if (t < born) continue;
            double d = 0.4 + (far - 0.4) * f;
            Vec3 at = p.a().add(Math.cos(angle) * d, size / 2 + high * 4 * f * (1 - f), Math.sin(angle) * d);
            if (at.distanceTo(eye) < CLOSE) continue;
            // Crumbles: smaller in whole steps at the end.
            float left = Mth.clamp((p.ticks() - t) / 8f, 0, 1);
            float shown = size * (float) Math.ceil(left * 4) / 4;
            if (shown <= 0) continue;
            float rolled = turn + spin * (float) Math.min(t - born, flight);
            pose.pushPose();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            // At rest they lie flat, any way round.
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            if (f < 1) {
                pose.mulPose(Axis.XP.rotationDegrees(rolled));
                pose.mulPose(Axis.ZP.rotationDegrees(rolled * 0.6f));
            }
            pose.scale(shown, shown, shown);
            pose.translate(-0.5, -0.5, -0.5);
            // Every third one comes from deeper down and is darker, so that the heap shows on a floor of one colour.
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + 0.3, at.z));
            if (i % 3 == 0) light = LightTexture.pack(LightTexture.block(light), LightTexture.sky(light) * 2 / 3);
            mc.getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    static void flush() {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
}
