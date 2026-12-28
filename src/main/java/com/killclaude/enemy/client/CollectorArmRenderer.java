package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.CollectorArmEntity;
import com.killclaude.enemy.boss.CollectorArmEntity.Phase;
import com.killclaude.enemy.boss.CollectorArmEntity.Thing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** An arm of The Collector with what it holds or has let go, and what that does: the bell's ring, the hose's jet, the gold. */
public class CollectorArmRenderer extends GeoEntityRenderer<CollectorArmEntity> {
    private static final int BRASS = 0xD9A441, GOLD = 0xFFD24A, RING = 0x2E9BFF, WATER = 0x8FD4F2;
    private static final Component CUE = Component.translatable("killclaude.boss.collector.cue");
    /** How far out in front of the arm the thing lies, in blocks. */
    private static final float LIES_AHEAD = 1.25f;

    public CollectorArmRenderer(EntityRendererProvider.Context context) {
        super(context, new Arm());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** The more it has been hit, the further its fingers are off what it holds. */
    private static final class Arm extends DefaultedEntityGeoModel<CollectorArmEntity> {
        Arm() {
            super(KcIds.id("collector_arm"));
        }

        @Override
        public void setCustomAnimations(CollectorArmEntity arm, long instanceId, AnimationState<CollectorArmEntity> state) {
            if (arm.isEmpty()) return;
            float open = (1 - arm.grip()) * 60 * Mth.DEG_TO_RAD;
            getAnimationProcessor().getBone("finger_1").setRotX(-open);
            getAnimationProcessor().getBone("finger_2").setRotZ(open);
            getAnimationProcessor().getBone("finger_3").setRotZ(-open);
        }
    }

    /** Its ring, its jet and its gold are far from it. */
    @Override
    public boolean shouldRender(CollectorArmEntity arm, Frustum frustum, double x, double y, double z) {
        return arm.distanceToSqr(x, y, z) < 64 * 64;
    }

    @Override
    public void preRender(PoseStack pose, CollectorArmEntity arm, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        // The hand is open after 0.1 s of letting go.
        boolean dropped = arm.isEmpty() && (arm.phase() == Phase.FELT_FOR || arm.ticks(partialTick) >= 2);
        for (Thing thing : Thing.values()) {
            String name = thing.name().toLowerCase(Locale.ROOT);
            boolean its = thing == arm.thing();
            model.getBone("hold_" + name).ifPresent(bone -> bone.setHidden(!its || dropped));
            model.getBone("drop_" + name).ifPresent(bone -> bone.setHidden(!its || !dropped));
        }
        super.preRender(pose, arm, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    protected float getDeathMaxRotation(CollectorArmEntity arm) {
        return 0;
    }

    @Override
    public void render(CollectorArmEntity arm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (arm.phase() == Phase.UNDER) return;
        super.render(arm, yaw, partialTick, pose, buffers, light);
        float time = arm.tickCount + partialTick, ticks = arm.ticks(partialTick);
        if (arm.phase() == Phase.ATTACK && arm.thing() == Thing.BELL) ring((float) CollectorArmEntity.ringOut(ticks), pose, buffers.getBuffer(KcRenderTypes.SOLID));
        if (arm.phase() == Phase.ATTACK && arm.thing() == Thing.HOSE && ticks < Thing.HOSE.attack - 8) {
            pose.pushPose();
            pose.translate(0, JET_HIGH, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, arm.yBodyRotO, arm.yBodyRot)));
            jet(time, JET_HIGH, pose, buffers.getBuffer(KcRenderTypes.GLOW));
            pose.popPose();
        }
        float falls = arm.goldFalls(partialTick);
        if (falls > 0) for (Vec3 spot : arm.spotsAt()) gold(spot.subtract(arm.getPosition(partialTick)), falls, pose, buffers.getBuffer(KcRenderTypes.SOLID));
        float left = arm.lying(partialTick);
        if (left >= 0) {
            Vec3 at = KcEnemyEntity.dirOfYaw(arm.yBodyRot).scale(LIES_AHEAD);
            Cues.ring((float) at.x, 0.06f, (float) at.z, 1.2f + 1.8f * left, 1.5f + 1.8f * left, 0, 230, pose, buffers);
        }
        if (arm.asks() && isNearest(arm)) Cues.words(CUE, true, time, 6.6, pose, buffers, entityRenderDispatcher, getFont());
    }

    private static final float JET_HIGH = 2.6f;

    /** One set of words is enough. */
    private static boolean isNearest(CollectorArmEntity arm) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null) return false;
        return viewer.level().getEntitiesOfClass(CollectorArmEntity.class, arm.getBoundingBox().inflate(40), CollectorArmEntity::asks).stream()
                .allMatch(other -> other == arm || other.distanceToSqr(viewer) >= arm.distanceToSqr(viewer));
    }

    private static void jet(float time, float high, PoseStack stack, VertexConsumer out) {
        for (int i = 0; i < 13; i++) {
            float z = 1.3f + i, half = 0.15f + 0.19f * i * 0.9f, fall = (high - 0.4f) * i * i / 144f, wave = 0.12f * Mth.sin(time * 1.9f - i);
            KcRenderTypes.box(out, stack.last(), -half, -fall - 0.25f - i * 0.05f + wave, z, half, -fall + 0.25f + i * 0.05f + wave, z + 1, WATER, 170 - 7 * i);
        }
    }

    /** Low enough to jump over. */
    private static void ring(float radius, PoseStack stack, VertexConsumer out) {
        if (radius < 0) return;
        int parts = 56;
        float half = radius * Mth.PI / parts + 0.02f;
        for (int i = 0; i < parts; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(i * 360f / parts));
            stack.translate(0, 0, radius);
            KcRenderTypes.box(out, stack.last(), -half, 0, -0.22f, half, 0.5f, 0.22f, i % 2 == 0 ? RING : 0x7CC0FF, 255);
            stack.popPose();
        }
    }

    private static void gold(Vec3 at, float falls, PoseStack stack, VertexConsumer out) {
        float high = 12 * (1 - falls * falls);
        for (int i = 0; i < 9; i++) {
            float x = (float) at.x + Mth.sin(i * 2.4f) * 0.35f * (i % 4), z = (float) at.z + Mth.cos(i * 2.4f) * 0.35f * (i % 4), y = (float) at.y + high + (i % 3) * 0.7f;
            KcRenderTypes.box(out, stack.last(), x - 0.18f, y, z - 0.18f, x + 0.18f, y + 0.1f, z + 0.18f, i % 2 == 0 ? GOLD : BRASS, 255);
        }
    }
}
