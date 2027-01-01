package com.killclaude.combat.gun.client;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.items.Tier;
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
import net.minecraft.core.registries.BuiltInRegistries;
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
 * How much a gun glows says its tier (docs/m1b/gun_rework.md §3). Common: not at all. Uncommon: a little, always the same. Rare: more, and it grows, on one of our own guns with
 * its {@link Charge}, on an Iron's Arms frame with every round that is gone from the magazine. Legendary: bright, breathing, brighter still with its charge.
 *
 * <p>The model is drawn a second time at full brightness: one of ours with its {@code _glowmask.png}, and over that its {@code _charged.png}, if it has one, as far as
 * it is charged. An Iron's Arms frame has a map of its texture's bright pixels in the build's colour, made in memory from the installed texture; none of its files are shipped.
 */
final class GunGlowLayer extends GeoRenderLayer<GunItem> {
    private static final String LIGHT = "charge_";

    private static final Map<ResourceLocation, ResourceLocation> HIGHLIGHTS = new HashMap<>();
    /** Which guns have a texture for their charge. */
    private static final Map<ResourceLocation, Boolean> CHARGED = new HashMap<>();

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
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Item.Pre event) -> {
            OwnGun gun = OwnGuns.of(event.getItemStack());
            if (gun != null && gun.charge() > 0) lights(event.getModel(), Charge.part(event.getItemStack()));
        });
    }

    /** Shows as many of the bones {@code charge_1}, {@code charge_2}... as the gun is charged. All of them stand for a full charge. */
    private static void lights(BakedGeoModel model, float part) {
        int all = 0;
        while (model.getBone(LIGHT + (all + 1)).isPresent()) all++;
        for (int i = 1; i <= all; i++) {
            boolean dark = i > Math.round(part * all);
            model.getBone(LIGHT + i).ifPresent(bone -> bone.setHidden(dark));
        }
    }

    @Override
    public void render(PoseStack poseStack, GunItem item, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource buffers,
                       @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        ItemStack stack = gun.getCurrentItemStack();
        String id = stack == null ? null : GunBuilds.buildId(stack);
        GunBuild build = id == null ? null : GunBuilds.get(id);
        ResourceLocation name = BuiltInRegistries.ITEM.getKey(item);
        boolean ours = name.getNamespace().equals(KillClaude.MODID);
        // One of ours that is no gun of a run, as the Pea Shooter, glows as it was painted.
        if (build == null && !ours) return;
        Tier tier = build == null ? Tier.UNCOMMON : build.tier();
        if (tier == Tier.COMMON) return;
        float charge = ours ? Charge.part(stack) : 1 - GunItem.getMagazine(stack).count() / (float) Math.max(1, GunKit.magazineCapacity(stack));
        int alpha = Mth.clamp(strength(tier, ours, charge), 0, 255);
        if (!ours) {
            draw(poseStack, item, model, buffers, HIGHLIGHTS.computeIfAbsent(getTextureResource(item), GunGlowLayer::highlights), partialTick, alpha << 24 | build.colour());
            return;
        }
        draw(poseStack, item, model, buffers, name.withPath(path -> "textures/item/" + path + "_glowmask.png"), partialTick, alpha << 24 | 0xFFFFFF);
        ResourceLocation charged = name.withPath(path -> "textures/item/" + path + "_charged.png");
        if (charge > 0 && CHARGED.computeIfAbsent(charged, file -> Minecraft.getInstance().getResourceManager().getResource(file).isPresent()))
            draw(poseStack, item, model, buffers, charged, partialTick, (int) (255 * charge) << 24 | 0xFFFFFF);
    }

    /** From 0 to 255. A frame of Iron's Arms has the map all over it, so it gets less than the few lamps of one of ours. */
    private static int strength(Tier tier, boolean ours, float charge) {
        return switch (tier) {
            case COMMON -> 0;
            case UNCOMMON -> ours ? 150 : 90;
            case RARE -> (int) (ours ? 175 + 80 * charge : 110 + 120 * charge);
            case LEGENDARY -> (int) (205 + 30 * Math.sin(Util.getMillis() / 450.0) + 40 * charge);
        };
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
