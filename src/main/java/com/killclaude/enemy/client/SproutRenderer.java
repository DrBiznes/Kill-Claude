package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.SproutEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/** The Gardener's bloom without the Gardener: a model of its own (art/scripts/sprout.py), its animations and its texture. */
final class SproutRenderer extends KcEnemyRenderer<SproutEntity> {
    SproutRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<SproutEntity>(KcIds.id("sprout")).withAltAnimations(KcIds.GARDENER).withAltTexture(KcIds.GARDENER), 0.8f);
    }
}
