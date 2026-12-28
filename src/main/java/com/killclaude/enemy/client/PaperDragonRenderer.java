package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.PaperDragonEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * The Paper Dragon's head and its neck: the hoops {@code neck_1} to {@code neck_14} lie along a curve from the back of the head to where
 * the neck leaves the body, however the head is turned and however far it has shot forward. art/scripts/paper_dragon.py has the same curve.
 */
public class PaperDragonRenderer extends BossRenderer<PaperDragonEntity> {
    private static final int HOOPS = 14;

    public PaperDragonRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, new Neck(id), shadowRadius);
    }

    /** The neck is far longer than what gets hit. */
    @Override
    public boolean shouldRender(PaperDragonEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 64 * 64 || super.shouldRender(boss, frustum, x, y, z));
    }

    private static final class Neck extends DefaultedEntityGeoModel<PaperDragonEntity> {
        Neck(ResourceLocation id) {
            super(id);
        }

        @Override
        public void setCustomAnimations(PaperDragonEntity boss, long instanceId, AnimationState<PaperDragonEntity> state) {
            float partial = state.getPartialTick();
            Vec3 base = boss.neckBase(partial);
            if (base == null) return;
            GeoBone head = getAnimationProcessor().getBone("head");
            // All in the model's own space, in pixels: -z is ahead.
            Vec3 from = new Vec3(head.getPivotX() - head.getPosX(), head.getPivotY() + head.getPosY(), head.getPivotZ() + head.getPosZ());
            float yaw = Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot);
            Vec3 to = base.subtract(boss.getPosition(partial)).yRot((yaw - 180) * Mth.DEG_TO_RAD).scale(16 / boss.getScale());
            Vec3 back = from.add(0, 18, 66), above = to.add(0, 80, 0);
            for (int i = 0; i < HOOPS; i++) {
                double t = (i + 0.35) / HOOPS, u = 1 - t;
                Vec3 at = from.scale(u * u * u).add(back.scale(3 * u * u * t)).add(above.scale(3 * u * t * t)).add(to.scale(t * t * t));
                Vec3 way = back.subtract(from).scale(u * u).add(above.subtract(back).scale(2 * u * t)).add(to.subtract(above).scale(t * t)).normalize();
                GeoBone hoop = getAnimationProcessor().getBone("neck_" + (i + 1));
                hoop.setPosX((float) (hoop.getPivotX() - at.x));
                hoop.setPosY((float) (at.y - hoop.getPivotY()));
                hoop.setPosZ((float) (at.z - hoop.getPivotZ()));
                hoop.setRotX((float) -Math.asin(way.y));
                hoop.setRotY((float) Mth.atan2(way.x, way.z));
                float wide = 0.92f + 0.32f * i / HOOPS;
                hoop.setScaleX(wide);
                hoop.setScaleY(wide);
            }
        }
    }
}
