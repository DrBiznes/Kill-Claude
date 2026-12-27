package com.killclaude.combat.gun.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.irons_artifice.item.GunItem;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * A slow coloured glow over the pool's guns, so a find never looks like the plain Iron's Arms gun whose
 * model it uses. The model is drawn a second time at full brightness with a map of its texture's bright pixels,
 * tinted. That map is made in memory from the installed texture; none of its files are shipped.
 */
final class GunGlowLayer extends GeoRenderLayer<GunItem> {
    private static final String TOKEN_STREAM = "token_stream";
    /** The teal parts of Token Stream's own texture. */
    private static final ResourceLocation TOKEN_STREAM_GLOW = KcIds.id("textures/item/token_stream_glowmask.png");

    /** Build id to colour. Token Stream has a model and a glow texture of its own. */
    private static final Map<String, Integer> COLOURS = Map.of(
            "hot_path", 0x1E8CFF,
            "breaking_change", 0xFFC23A,
            "full_stop", 0xF2F6FF,
            "edge_case", 0x7CFF5A,
            "long_context", 0x1AF2D9);

    private static final Map<ResourceLocation, ResourceLocation> HIGHLIGHTS = new HashMap<>();

    private final GeoItemRenderer<GunItem> gun;

    private GunGlowLayer(GeoItemRenderer<GunItem> renderer) {
        super(renderer);
        this.gun = renderer;
    }

    @SuppressWarnings("unchecked")
    static void init() {
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Item.CompileRenderLayers event) -> {
            GeoItemRenderer<?> renderer = (GeoItemRenderer<?>) event.getRenderer();
            if (renderer.getClass().getName().startsWith("io.redspace.irons_artifice")) event.addLayer(new GunGlowLayer((GeoItemRenderer<GunItem>) renderer));
        });
    }

    @Override
    public void render(PoseStack poseStack, GunItem item, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource buffers,
                       @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        ItemStack stack = gun.getCurrentItemStack();
        String id = stack == null ? null : GunBuilds.buildId(stack);
        if (TOKEN_STREAM.equals(id)) {
            draw(poseStack, item, model, buffers, TOKEN_STREAM_GLOW, partialTick, 0xFFFFFFFF);
            return;
        }
        Integer colour = id == null ? null : COLOURS.get(id);
        if (colour == null) return;
        int alpha = (int) (185 + 55 * Math.sin(Util.getMillis() / 450.0));
        draw(poseStack, item, model, buffers, HIGHLIGHTS.computeIfAbsent(getTextureResource(item), GunGlowLayer::highlights), partialTick, alpha << 24 | colour);
    }

    /** White where the texture is bright, clear where it is dark, relative to the texture's own range. */
    private static ResourceLocation highlights(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage from = NativeImage.read(in)) {
            NativeImage to = new NativeImage(from.getWidth(), from.getHeight(), true);
            float mean = 0, top = 1;
            int solid = 0;
            for (int pass = 0; pass < 2; pass++) {
                for (int x = 0; x < from.getWidth(); x++) {
                    for (int y = 0; y < from.getHeight(); y++) {
                        int abgr = from.getPixelRGBA(x, y);
                        if (FastColor.ABGR32.alpha(abgr) < 128) continue;
                        float light = Math.max(FastColor.ABGR32.red(abgr), Math.max(FastColor.ABGR32.green(abgr), FastColor.ABGR32.blue(abgr)));
                        if (pass == 0) {
                            mean += light;
                            solid++;
                            top = Math.max(top, light);
                        } else {
                            float strength = Mth.clamp((light - mean * 0.7f) / (Math.min(top, mean * 1.8f) - mean * 0.7f), 0.12f, 1f);
                            to.setPixelRGBA(x, y, FastColor.ABGR32.color((int) (255 * strength), 0xFFFFFF));
                        }
                    }
                }
                if (pass == 0) mean /= Math.max(1, solid);
            }
            return Minecraft.getInstance().getTextureManager().register("killclaude_gun_glow", new DynamicTexture(to));
        } catch (IOException e) {
            KillClaude.LOGGER.warn("No glow for {}: {}", texture, e.toString());
            return texture;
        }
    }

    private void draw(PoseStack poseStack, GunItem item, BakedGeoModel model, MultiBufferSource buffers, ResourceLocation texture, float partialTick, int argb) {
        RenderType glow = RenderType.entityTranslucentEmissive(texture);
        getRenderer().reRender(model, poseStack, buffers, item, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, argb);
    }
}
