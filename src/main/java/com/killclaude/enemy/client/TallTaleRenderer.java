package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.TallTaleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/**
 * Tall Tale is a shadow, so it is drawn on the screen behind its strip and not where it can be hit, which is in front of that. The paw
 * and the jaws that hit are shadows of their own, as large as what they hit.
 */
public class TallTaleRenderer extends BossRenderer<TallTaleEntity> {
    private static final ResourceLocation PAW = KcIds.id("textures/entity/tall_tale_paw.png"), JAWS = KcIds.id("textures/entity/tall_tale_jaws.png");
    /** How far before the screen, so that the two don't share a plane. */
    private static final float BEFORE_SCREEN = 0.06f;
    /** The paw's picture is 112 by 200, the jaws' 176 by 64 each, the upper one above the lower. */
    private static final float ARM = 200 / 112f, JAW = 64 / 176f;

    public TallTaleRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /**
     * The model is drawn at twice its size, for finer edges. And near the lamp its shadow is far larger than what stands there: only as a
     * puppy, when it can be hurt, is it as big as it looks.
     */
    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack pose, TallTaleEntity boss, BakedGeoModel model, boolean isReRender, float partialTick, int light, int overlay) {
        float grown = Mth.clamp((boss.getScale() - 1) / (TallTaleEntity.BIG - 1), 0, 1), size = 0.5f * (1 + 0.8f * grown);
        super.scaleModelForRender(widthScale * size, heightScale * size, pose, boss, model, isReRender, partialTick, light, overlay);
    }

    @Override
    public boolean shouldRender(TallTaleEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 64 * 64 || super.shouldRender(boss, frustum, x, y, z));
    }

    @Override
    public Vec3 getRenderOffset(TallTaleEntity boss, float partialTick) {
        return super.getRenderOffset(boss, partialTick).add(0, 0, BEFORE_SCREEN - boss.half());
    }

    @Override
    public void render(TallTaleEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        if (!boss.paws() && !boss.bites()) return;
        EnemyState state = boss.getEnemyState();
        float ticks = boss.clientTelegraphTicks(partialTick), begins = (float) (boss.from() - Mth.lerp(partialTick, boss.xo, boss.getX())), length = boss.length();
        // How far along it is with coming, hitting and going away again.
        float comes = state == EnemyState.TELEGRAPH ? boss.telegraphProgress(partialTick) : 1;
        float hits = state == EnemyState.TELEGRAPH ? 0 : state == EnemyState.ATTACK ? Math.min(1, ticks / 2) : 1;
        float goes = state == EnemyState.RECOVER ? Math.min(1, ticks / 8) : 0;
        if (goes >= 1) return;
        if (boss.paws()) {
            float y = 16 - 6 * Mth.sqrt(comes) - 10 * hits + 18 * goes * goes;
            quad(buffers.getBuffer(RenderType.entityCutoutNoCull(PAW)), pose.last(), begins, y, begins + length, y + length * ARM, 0, 0, 1, 1);
            return;
        }
        // The tip of the snout, as a share of the way it goes. What hasn't come in yet isn't drawn: there is a wall.
        float tip = (0.3f * Mth.sqrt(comes) + 0.7f * hits) * (1 - goes), high = length * JAW, open = 1 - hits;
        boolean fromLeft = boss.fromLeft();
        float edge = fromLeft ? begins : begins + length, reach = edge + (fromLeft ? tip : -tip) * length;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(JAWS));
        quad(out, pose.last(), edge, -0.7f + 3.2f * open, reach, -0.7f + 3.2f * open + high, 1 - tip, 0, 1, 0.5f);
        quad(out, pose.last(), edge, -0.4f - 0.6f * open, reach, -0.4f - 0.6f * open + high, 1 - tip, 0.5f, 1, 1);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        corner(out, pose, x0, y0, u0, v1);
        corner(out, pose, x1, y0, u1, v1);
        corner(out, pose, x1, y1, u1, v0);
        corner(out, pose, x0, y1, u0, v0);
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v) {
        out.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
