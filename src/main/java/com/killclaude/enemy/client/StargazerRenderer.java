package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.enemy.boss.StargazerEntity.Advice;
import com.killclaude.physics.SableBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Stargazer, and what the Hookshot can do to it right now: a teal ring round the part to hook while it can be hooked from
 * where you are, teal on the floor where to stand for the handle on its back, and in words over it.
 */
public class StargazerRenderer extends BossRenderer<StargazerEntity> {
    private static final int R = 70, G = 235, B = 215;
    private static final int TEXT_NOW = 0xFF6DF5E0, TEXT = 0xFFF4EBD6, TEXT_BACK = 0x90101418;
    private static final float TEXT_SCALE = 0.055f;
    private static final int SEGMENTS = 32;
    private static final float FAR = 48;

    public StargazerRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** The place on the floor is looked at with the boss out of the picture. */
    @Override
    public boolean shouldRender(StargazerEntity boss, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(boss, frustum, x, y, z) || boss.round() == 2 && boss.distanceToSqr(x, y, z) < FAR * FAR;
    }

    @Override
    public void render(StargazerEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        Player player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.distanceToSqr(boss) > FAR * FAR) return;
        Advice advice = boss.advice(player);
        if (advice == null) return;
        float time = boss.tickCount + partialTick;
        if (advice.isNow()) ring(boss, advice, time, partialTick, pose, buffers);
        if (advice == Advice.BEHIND) floor(boss, time, pose, buffers);
        if (advice.isNow() || advice == Advice.FRONT || boss.spellsItOut()) words(advice, time, pose, buffers);
    }

    /** Round the eye it closes in as the time runs out. Round a handle it beats. */
    private void ring(StargazerEntity boss, Advice advice, float time, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float beat = Mth.sin(time * 0.35f) * 0.12f;
        float r = advice == Advice.EYE ? Mth.lerp(boss.openFor(partialTick), 2.1f, 0.75f) : 0.95f + beat;
        Vec3 at = boss.aimPoint().subtract(boss.position());
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        // Before the part and not in it.
        pose.translate(0, 0, 0.7f);
        VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
        ring(glow, pose.last(), r - 0.06f, r + 0.2f, 12, 20, 24, 150);
        ring(glow, pose.last(), r, r + 0.14f, R, G, B, 255);
        pose.popPose();
    }

    private static void ring(VertexConsumer out, PoseStack.Pose pose, float from, float to, int r, int g, int b, int a) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / SEGMENTS;
            KcRenderTypes.quad(out, pose, Mth.cos(a0) * from, Mth.sin(a0) * from, 0, Mth.cos(a0) * to, Mth.sin(a0) * to, 0,
                    Mth.cos(a1) * to, Mth.sin(a1) * to, 0, Mth.cos(a1) * from, Mth.sin(a1) * from, 0, r, g, b, a);
        }
    }

    /** Where to stand for the handle on its back: a fan on the floor that turns with it. */
    private void floor(StargazerEntity boss, float time, PoseStack pose, MultiBufferSource buffers) {
        int alpha = (int) (95 + 45 * Mth.sin(time * 0.2f));
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        if (boss.slabs() > 0) {
            slabs(boss, alpha, pose, out);
            return;
        }
        Vec3 from = boss.position();
        BlockHitResult hit = boss.level().clip(new ClipContext(from, from.add(0, -16, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
        if (hit.getType() == HitResult.Type.MISS) return;
        float y = (float) (SableBridge.toWorld(boss.level(), hit.getLocation()).y - from.y) + 0.04f;
        float back = (boss.getYRot() - 90) * Mth.DEG_TO_RAD, half = 60 * Mth.DEG_TO_RAD;
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = back - half + 2 * half * i / SEGMENTS, a1 = back - half + 2 * half * (i + 1) / SEGMENTS;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            KcRenderTypes.quad(out, pose.last(), c0 * 3, y, s0 * 3, c0 * 7, y, s0 * 7, c1 * 7, y, s1 * 7, c1 * 3, y, s1 * 3, R, G, B, alpha);
            KcRenderTypes.quad(out, pose.last(), c0 * 6.8f, y + 0.01f, s0 * 6.8f, c0 * 7, y + 0.01f, s0 * 7, c1 * 7, y + 0.01f, s1 * 7, c1 * 6.8f, y + 0.01f, s1 * 6.8f, R, G, B, 255);
        }
    }

    /** On a floor of slabs: the parts of the slabs that are there from which the handle can be hooked. */
    private void slabs(StargazerEntity boss, int alpha, PoseStack pose, VertexConsumer out) {
        Vec3 centre = boss.floorCentre().subtract(boss.position());
        Vector3f shape = boss.slabShape();
        float y = (float) centre.y + 0.04f, half = shape.z * Mth.DEG_TO_RAD;
        int across = 10, along = 8;
        for (int slab = 0; slab < boss.slabs(); slab++) {
            if (!boss.isUp(slab)) continue;
            float middle = (boss.slabYaw(slab) + 90) * Mth.DEG_TO_RAD;
            for (int i = 0; i < across; i++) {
                float a0 = middle - half + 2 * half * i / across, a1 = middle - half + 2 * half * (i + 1) / across;
                float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
                for (int j = 0; j < along; j++) {
                    float r0 = Mth.lerp(j / (float) along, shape.x, shape.y), r1 = Mth.lerp((j + 1) / (float) along, shape.x, shape.y), r = (r0 + r1) / 2, a = (a0 + a1) / 2;
                    Vec3 spot = boss.floorCentre().add(Mth.cos(a) * r, 0, Mth.sin(a) * r);
                    if (!boss.wellPlaced(spot, true)) continue;
                    float x = (float) centre.x, z = (float) centre.z;
                    KcRenderTypes.quad(out, pose.last(), x + c0 * r0, y, z + s0 * r0, x + c0 * r1, y, z + s0 * r1, x + c1 * r1, y, z + s1 * r1, x + c1 * r0, y, z + s1 * r0, R, G, B, alpha);
                }
            }
        }
    }

    private void words(Advice advice, float time, PoseStack pose, MultiBufferSource buffers) {
        Font font = getFont();
        Component text = advice.text();
        float scale = TEXT_SCALE * (advice.isNow() ? 1.25f + 0.08f * Mth.sin(time * 0.35f) : 1);
        pose.pushPose();
        pose.translate(0, 5.2, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(scale, -scale, scale);
        float left = -font.width(text) / 2f;
        int colour = advice.isNow() ? TEXT_NOW : TEXT;
        // Faint through walls, and then the full colour, as name tags do it.
        font.drawInBatch(text, left, -4, colour, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, TEXT_BACK, LightTexture.FULL_BRIGHT);
        font.drawInBatch(text, left, -4, colour, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
