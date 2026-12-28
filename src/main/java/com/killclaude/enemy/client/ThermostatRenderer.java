package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.ThermostatEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The Thermostat with its needle, its walls of frost, the icicles on their way down and the beam of its lamp. */
public class ThermostatRenderer extends BossRenderer<ThermostatEntity> {
    private static final int FROST = 0x1668C7, CREST = 0xFFFFFF, ICICLE = 0xA9DDF5, HEAT = 0xFF9A3C;
    /** How far the needle leans at either end of the dial, in degrees. */
    private static final float LEANS = 66;
    private static final Component CUE = Component.translatable("killclaude.boss.thermostat.cue");

    public ThermostatRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, new Dial(id), shadowRadius);
        addRenderLayer(new Glow(this));
    }

    /** What it does happens all over the arena, also behind one's back. */
    @Override
    public boolean shouldRender(ThermostatEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 64 * 64 || super.shouldRender(boss, frustum, x, y, z));
    }

    /** Its needle is where the fight has it. Blue is on the left of whoever looks at it. */
    private static final class Dial extends DefaultedEntityGeoModel<ThermostatEntity> {
        Dial(ResourceLocation id) {
            super(id);
        }

        @Override
        public void setCustomAnimations(ThermostatEntity boss, long instanceId, AnimationState<ThermostatEntity> state) {
            getAnimationProcessor().getBone("needle").setRotZ(boss.needle(state.getPartialTick()) * LEANS * Mth.DEG_TO_RAD);
        }
    }

    @Override
    public void render(ThermostatEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        Vec3 here = boss.getPosition(partialTick);
        float time = boss.tickCount + partialTick;
        for (ThermostatEntity.Wall wall : boss.walls(partialTick)) wall(wall, here, time, pose, buffers);
        float fall = boss.icicleFall(partialTick);
        if (fall > -9) for (Vec3 spot : boss.icicleSpots()) icicle(spot.subtract(here).add(0, 9 * (1 - Math.max(0, fall) * Math.max(0, fall)), 0), pose, buffers.getBuffer(KcRenderTypes.SOLID));
        float lamp = boss.lampShines(partialTick);
        if (!Float.isNaN(lamp)) beam(lamp, time, pose, buffers.getBuffer(KcRenderTypes.GLOW));
        if (!boss.isCreeping()) return;
        Cues.words(CUE, true, time, boss.getBbHeight() + 1.5, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** Teal round the needle, for as long as hits move it. In the needle's own place, so that it goes along with everything the body does. */
    private static final class Glow extends GeoRenderLayer<ThermostatEntity> {
        Glow(ThermostatRenderer renderer) {
            super(renderer);
        }

        @Override
        public void renderForBone(PoseStack pose, ThermostatEntity boss, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
            if (!boss.isCreeping() || !bone.getName().equals("needle")) return;
            float beat = 0.5f + 0.5f * Mth.sin((boss.tickCount + partialTick) * 0.35f);
            KcRenderTypes.box(buffers.getBuffer(KcRenderTypes.GLOW), pose.last(), -0.5f, 2.65f, -1.2f, 0.5f, 5.3f, -0.75f, Cues.R << 16 | Cues.G << 8 | Cues.B, 90 + (int) (90 * beat));
        }
    }

    private static void wall(ThermostatEntity.Wall wall, Vec3 here, float time, PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = wall.at().subtract(here);
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(-wall.yaw()));
        int pieces = Math.max(2, (int) wall.half());
        float wide = wall.half() / pieces, high = (float) ThermostatEntity.WALL_HIGH;
        for (int i = -pieces; i < pieces; i++) {
            float x = i * wide, up = high - 0.12f + 0.12f * Mth.sin(i * 1.7f + time * 0.6f);
            KcRenderTypes.box(solid, pose.last(), x, 0, -0.35f, x + wide, up * 0.55f, 0.35f, FROST, 255);
            KcRenderTypes.box(solid, pose.last(), x, up * 0.55f, -0.25f, x + wide, up, 0.25f, CREST, 255);
        }
        pose.popPose();
    }

    /** Point down. */
    private static void icicle(Vec3 at, PoseStack pose, VertexConsumer out) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        for (int i = 0; i < 6; i++) {
            float half = 0.12f + 0.14f * i;
            KcRenderTypes.box(out, pose.last(), -half, i * 0.6f, -half, half, i * 0.6f + 0.6f, half, i == 5 ? CREST : ICICLE, 255);
        }
        pose.popPose();
    }

    private static void beam(float yaw, float time, PoseStack pose, VertexConsumer out) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        for (int i = 1; i <= 12; i++) {
            float z = i * 2, half = z * 0.176f, flicker = 0.1f * Mth.sin(time * 1.3f + i);
            KcRenderTypes.box(out, pose.last(), -half, 0.05f, z, half, 3.4f + flicker, z + 2, HEAT, 60 - 3 * i);
        }
        pose.popPose();
    }
}
