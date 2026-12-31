package com.killclaude.combat.gun.own.shipit.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.shipit.ShipIt;
import com.killclaude.net.GunFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

/** Boards out of the blast, and what becomes of whoever it kills: a crate closes round them, gets its stamp, and is sent off through the roof. */
public final class ShipItClient extends OwnGunClient {
    /** Ticks a crate stands before it goes, and how long all of it lasts. */
    private static final int PACKED = 9, SENT = 34, BOARDS = 24;

    /** The dead who are in a crate, by entity id, and until when in game time. */
    private static final Map<Integer, Long> PACKED_UP = new HashMap<>();
    private static boolean listening;

    private final GunModel crate = new GunModel(ShipIt.GUN, "rocket"), plank = new GunModel(ShipIt.GUN, "plank");
    private final ResourceLocation stamp = GunDraw.texture(ShipIt.GUN, "stamp"), fire = GunDraw.texture(ShipIt.GUN, "flash");

    public ShipItClient() {
        super(ShipIt.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, ShipIt.ROCKET, context -> new RocketRenderer<>(context, "rocket", 1.25f, 14));
        draw(event, ShipIt.HOTFIX, context -> new RocketRenderer<>(context, "hotfix", 1.3f, 20));
        draw(event, ShipIt.CONTAINER, ContainerRenderer::new);
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> pre) -> hide(pre.getEntity(), pre));
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Pre pre) -> hide(pre.getEntity(), pre));
    }

    private static void hide(Entity entity, ICancellableEvent event) {
        Long until = PACKED_UP.isEmpty() ? null : PACKED_UP.get(entity.getId());
        if (until != null && entity.level().getGameTime() < until) event.setCanceled(true);
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        if (fx.what() == ShipIt.PLANKS) {
            GunVisuals.add(fx.at(), BOARDS, (pose, buffers, camera, eye, age) -> boards(pose, buffers, fx.size(), age));
            return;
        }
        long now = level.getGameTime();
        PACKED_UP.values().removeIf(until -> until < now || until > now + 200);
        PACKED_UP.put(fx.target(), now + 60);
        Entity target = level.getEntity(fx.target());
        float high = target == null ? 1.6f : target.getBbHeight(), size = Mth.clamp(high / 2 * 1.9f, 1.3f, 5);
        GunVisuals.add(fx.at().add(0, size * 0.55, 0), SENT, (pose, buffers, camera, eye, age) -> send(pose, buffers, camera, size, age));
    }

    private void send(PoseStack pose, MultiBufferSource buffers, Camera camera, float size, float age) {
        float up = Math.max(0, age - PACKED), rise = 0.012f * up * up * up * 0.35f + 0.05f * up;
        pose.pushPose();
        // Shut with a snap, a shiver, and off.
        float shut = 1 + 0.5f * (float) Math.exp(-age * 0.9f);
        pose.translate(age > 5 && up < 3 ? 0.05 * Mth.sin(age * 9) : 0, rise, 0);
        pose.pushPose();
        pose.scale(size * shut, size * shut, size * shut);
        pose.mulPose(Axis.YP.rotationDegrees(30 + up * up * 0.9f));
        // The rocket's own model, on its tail.
        pose.mulPose(Axis.XP.rotationDegrees(90));
        crate.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            if (!bone.equals("flame")) return;
            if (up <= 0) at.scale(0, 0, 0);
            else at.scale(1, 1, 1.2f + 0.4f * Mth.sin(age * 3));
        });
        pose.popPose();
        if (up > 0 && up < 8) {
            pose.pushPose();
            pose.translate(0, -0.6 * size - rise * 0.7, 0);
            GunDraw.billboard(pose, GunDraw.solid(buffers, fire), camera, size * 1.3f, 0, 0xFFFFFFFF, Math.min(4, (int) (up * 5 / 8)), 5);
            pose.popPose();
        }
        pose.popPose();
        // The stamp comes down on it from big to small, and stays when the crate goes.
        if (age < 3 || age > 24) return;
        float hit = Mth.clamp((age - 3) / 2.5f, 0, 1), fade = Mth.clamp((24 - age) / 5, 0, 1);
        pose.pushPose();
        var way = camera.getLookVector();
        pose.translate(-way.x() * size * 0.75, -way.y() * size * 0.75, -way.z() * size * 0.75);
        GunDraw.billboard(pose, GunDraw.solid(buffers, stamp), camera, size * (2.9f - 1.8f * hit), 0, (int) (255 * fade * (0.3f + 0.7f * hit)) << 24 | 0xFFFFFF, 0, 1);
        pose.popPose();
    }

    private void boards(PoseStack pose, MultiBufferSource buffers, float size, float age) {
        for (int i = 0; i < 11; i++) {
            float a = i * 2.4f, speed = 0.17f + i % 4 * 0.05f, up = 0.30f + i % 3 * 0.09f, small = Math.min(1, (BOARDS - age) / 6);
            pose.pushPose();
            pose.translate(Mth.cos(a) * speed * age * size, up * age - 0.024f * age * age, Mth.sin(a) * speed * age * size);
            pose.mulPose(Axis.YP.rotationDegrees(age * (14 + i * 2)));
            pose.mulPose(Axis.XP.rotationDegrees(age * (23 - i)));
            pose.scale(size * small, size * small, size * small);
            plank.draw(pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
