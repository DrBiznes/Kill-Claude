package com.killclaude.enemy.client;

import com.killclaude.enemy.KcEnemyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * GeckoLib renderer shared by all enemies. Assets resolve from the entity id:
 * geo/entity/&lt;name&gt;.geo.json, animations/entity/&lt;name&gt;.animation.json, textures/entity/&lt;name&gt;.png
 * and &lt;name&gt;_glowmask.png for the emissive layer. No bone is driven from code.
 */
public class KcEnemyRenderer<T extends KcEnemyEntity> extends GeoEntityRenderer<T> {
    public KcEnemyRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        this(context, new DefaultedEntityGeoModel<>(id), shadowRadius);
    }

    protected KcEnemyRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadowRadius) {
        super(context, model);
        this.shadowRadius = shadowRadius;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** The {@code death} animation is the death; no vanilla topple. */
    @Override
    protected float getDeathMaxRotation(T animatable) {
        return 0f;
    }
}
