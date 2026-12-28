package com.killclaude.combat.gun.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnGuns;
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
 * A slow coloured glow over our builds, so a find never looks like the plain Iron's Arms gun whose
 * model it uses. The model is drawn a second time at full brightness with a map of its texture's bright pixels,
 * tinted. That map is made in memory from the installed texture; none of its files are shipped.
 */
final class GunGlowLayer extends GeoRenderLayer<GunItem> {
    /** The teal parts of Token Stream's own texture. */
    private static final ResourceLocation TOKEN_STREAM_GLOW = KcIds.id("textures/item/token_stream_glowmask.png");

    /** Build id to colour. Token Stream has a model and a glow texture of its own. */
    private static final Map<String, Integer> COLOURS = Map.ofEntries(
            Map.entry("hot_path", 0x1E8CFF),
            Map.entry("breaking_change", 0xFFC23A),
            Map.entry("full_stop", 0xF2F6FF),
            Map.entry("edge_case", 0x7CFF5A),
            Map.entry("long_context", 0x1AF2D9),
            Map.entry("hello_world", 0xFFE9B0),
            Map.entry("quick_reply", 0xFFB84D),
            Map.entry("long_poll", 0x9AD0FF),
            Map.entry("hard_stop", 0xD8D8E0),
            Map.entry("batch_job", 0xFFD27A),
            Map.entry("steady_state", 0xB8F0C8),
            Map.entry("straight_line", 0xE8F0FF),
            Map.entry("live_wire", 0xFFF04A),
            Map.entry("deep_copy", 0x6FA8FF),
            Map.entry("air_gapped", 0xBFF7FF),
            Map.entry("cold_cache", 0x8FE4FF),
            Map.entry("linked_list", 0xC9B7FF),
            Map.entry("pull_request", 0xFF9E6B),
            Map.entry("spray_pray", 0xFF7A7A),
            Map.entry("bounce_rate", 0xA6FF7A),
            Map.entry("heuristic", 0xE07BFF),
            Map.entry("autopilot", 0x7FD6C2),
            Map.entry("garbage_collector", 0xB44DFF),
            Map.entry("spin_up", 0xFF6A2A),
            Map.entry("ghost_in_the_machine", 0x49F2DA),
            Map.entry("packet_storm", 0xF7F06B),
            Map.entry("freeze_frame", 0x5FC8FF),
            Map.entry("flame_war", 0xFF5A1E),
            Map.entry("infinite_loop", 0xD9A6FF),
            Map.entry("zero_day", 0xFF3B6B),
            Map.entry("context_collapse", 0x8A4DFF),
            Map.entry("monolith", 0xB9C6FF),
            Map.entry("remote_call", 0x4DE0C0),
            Map.entry("final_answer", 0xFFFFFF),
            Map.entry("cold_start", 0x7ADFFF),
            Map.entry("random_seed", 0xFF8AD8),
            Map.entry("edge_network", 0x2FD0A8));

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
        if (item == OwnGuns.TOKEN_STREAM.get()) {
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
