package com.killclaude.enemy.client;

import com.killclaude.enemy.OutlinerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.util.Color;

/** While it has no model of its own it is the Cursor's, in a pencil's yellow, so that nobody takes the one for the other. */
public class OutlinerRenderer extends KcEnemyRenderer<OutlinerEntity> {
    private static final Color PENCIL = Color.ofRGBA(255, 206, 84, 255);
    private final boolean borrowed;

    public OutlinerRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
        this.borrowed = !id.getPath().equals("outliner");
    }

    @Override
    public Color getRenderColor(OutlinerEntity outliner, float partialTick, int packedLight) {
        return borrowed && !ghost ? PENCIL : super.getRenderColor(outliner, partialTick, packedLight);
    }
}
