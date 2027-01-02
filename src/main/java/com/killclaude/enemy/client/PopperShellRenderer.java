package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.PopperShellEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Party Popper's shell. A dud has the same shape in a sick green. */
final class PopperShellRenderer extends GeoEntityRenderer<PopperShellEntity> {
    private static final ResourceLocation LIVE = KcIds.id("textures/entity/popper_shell.png"), DUD = KcIds.id("textures/entity/popper_shell_dud.png");

    PopperShellRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("popper_shell")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public ResourceLocation getTextureLocation(PopperShellEntity shell) {
        return shell.isDud() ? DUD : LIVE;
    }

    /** The fill inside the ring lets the floor through. */
    @Override
    public RenderType getRenderType(PopperShellEntity shell, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
