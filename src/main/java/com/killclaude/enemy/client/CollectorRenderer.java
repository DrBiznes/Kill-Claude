package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.CollectorEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The Collector's head. Its arms are creatures of their own ({@link CollectorArmRenderer}). */
public class CollectorRenderer extends BossRenderer<CollectorEntity> {
    public CollectorRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** It pulls also when it is behind one's back. */
    @Override
    public boolean shouldRender(CollectorEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z));
    }
}
