package com.killclaude.sound.client;

import com.killclaude.KcIds;
import com.killclaude.sound.Jukebox;
import com.killclaude.sound.Jukebox.JukeboxBlockEntity;
import com.killclaude.sound.Track;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The jukebox, with the middle of its record in the colour of the song that is on. */
final class JukeboxRenderer extends GeoBlockRenderer<JukeboxBlockEntity> {
    JukeboxRenderer() {
        super(new DefaultedBlockGeoModel<>(KcIds.id("hub_jukebox")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void renderRecursively(PoseStack pose, JukeboxBlockEntity jukebox, GeoBone bone, RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
            float partialTick, int light, int overlay, int colour) {
        Track on = bone.getName().equals("record_label") ? Jukebox.onNow.get() : null;
        super.renderRecursively(pose, jukebox, bone, type, buffers, buffer, again, partialTick, light, overlay, on == null ? colour : 0xFF000000 | on.colour());
    }
}
