package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.KeeperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Keeper. No glowing parts. */
public class KeeperRenderer extends GeoEntityRenderer<KeeperEntity> {
    public KeeperRenderer(EntityRendererProvider.Context context, ResourceLocation id) {
        super(context, new DefaultedEntityGeoModel<>(id));
        this.shadowRadius = 0.3f;
    }
}
