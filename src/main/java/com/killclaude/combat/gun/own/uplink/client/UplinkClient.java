package com.killclaude.combat.gun.own.uplink.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.uplink.Uplink;
import com.killclaude.combat.gun.own.uplink.UplinkTuning;
import com.killclaude.net.GunFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.event.GeoRenderEvent;

/** The light as wide as it gets, the satellite on its way out, and the dead, who go up in a beam. */
public final class UplinkClient extends OwnGunClient {
    private static final int FULL = 16, LEAVES = 18, BEAMED = 22;

    /** Who is on the way up, by entity id, and since when in game time. */
    private static final Map<Integer, Long> RISING = new HashMap<>();
    private static boolean listening;

    private final ResourceLocation soft = GunDraw.kit("soft"), ring = GunDraw.kit("ring"), spark = GunDraw.kit("spark"), flash = GunDraw.kit("flash");

    public UplinkClient() {
        super(Uplink.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, Uplink.PILLAR, PillarRenderer::new);
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> pre) -> lift(pre.getEntity(), pre.getPartialTick(), pre.getPoseStack(), pre));
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Pre pre) -> lift(pre.getEntity(), pre.getPartialTick(), pre.getPoseStack(), pre));
    }

    private static void lift(Entity entity, float partial, PoseStack pose, ICancellableEvent event) {
        Long since = RISING.isEmpty() ? null : RISING.get(entity.getId());
        if (since == null) return;
        float age = entity.level().getGameTime() - since + partial, left = 1 - age / (BEAMED - 5);
        if (left <= 0.02f) {
            event.setCanceled(true);
            return;
        }
        pose.translate(0, age * age * 0.022f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * age * 1.6f));
        // Longer and thinner the higher it is.
        pose.scale(left, left * (1 + 0.05f * age), left);
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        Entity about = level.getEntity(fx.target());
        switch (fx.what()) {
            case Uplink.FULL -> {
                GunVisuals.add(fx.at(), FULL, (pose, buffers, camera, eye, age) -> full(pose, buffers, camera, height(level, fx), fx.size(), age));
            }
            case Uplink.LEAVES -> {
                GunVisuals.add(fx.at(), LEAVES, (pose, buffers, camera, eye, age) -> {
                    float high = height(level, fx), t = age / LEAVES, folded = Mth.clamp(age / 7, 0, 1), gone = Mth.clamp((age - 5) / (LEAVES - 5), 0, 1);
                    Sky.light(pose, buffers, high, (float) UplinkTuning.UPLINK_RADIUS * (1 - Math.min(1, t * 3)), 1 - Math.min(1, t * 3), fx.size() + age);
                    Sky.ground(pose, buffers, (float) UplinkTuning.UPLINK_RADIUS, -fx.size() * 5, 1 - t, 0);
                    if (gone < 0.98f) Sky.satellite(pose, buffers, high, fx.size() + age, 1 - gone, 1 - folded);
                });
            }
            case Uplink.KILL -> {
                long now = level.getGameTime();
                RISING.values().removeIf(since -> now - since > 100 || since > now);
                RISING.put(fx.target(), now);
                float wide = about == null ? 1 : about.getBbWidth();
                GunVisuals.add(fx.at(), BEAMED, (pose, buffers, camera, eye, age) -> beam(pose, buffers, camera, eye, wide, age));
            }
            default -> {}
        }
    }

    private static float height(ClientLevel level, GunFxPayload fx) {
        return Sky.height(level, fx.at(), Minecraft.getInstance().player);
    }

    /** Full signal: a column as wide as a room, up through the satellite and out of sight. */
    private void full(PoseStack pose, MultiBufferSource buffers, Camera camera, float high, float radius, float age) {
        float in = Mth.clamp(age / 2, 0, 1), out = 1 - Mth.clamp((age - 5) / (FULL - 5), 0, 1), part = in * out;
        Sky.light(pose, buffers, high + 40, radius * (0.75f + 0.25f * out), part, age * 2);
        for (int i = 0; i < 3; i++) {
            float t = Mth.clamp((age - i * 2) / 9, 0, 1);
            if (t <= 0 || t >= 1) continue;
            pose.pushPose();
            pose.translate(0, 0.1 + 0.02 * i, 0);
            GunDraw.floor(pose, GunDraw.solid(buffers, ring), radius * 2.6f * t, (int) (255 * (1 - t * t)) << 24 | (i == 1 ? 0xFFFFFF : Sky.BLUE));
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0, high, 0);
        if (age < 8) GunDraw.billboard(pose, GunDraw.lit(buffers, flash), camera, 9 * (1 - age / 8) + 2, age * 6, 0xFFB0ECFF, Math.min(2, (int) (age / 2.7f)), 3);
        pose.popPose();
    }

    private void beam(PoseStack pose, MultiBufferSource buffers, Camera camera, Vec3 eye, float wide, float age) {
        float part = Mth.clamp(age / 3, 0, 1) * (1 - Mth.clamp((age - 13) / (BEAMED - 13), 0, 1));
        pose.pushPose();
        pose.translate(0, 0.05, 0);
        GunDraw.floor(pose, GunDraw.solid(buffers, soft), wide * 3, (int) (230 * part) << 24 | Sky.BLUE);
        pose.popPose();
        // Straight up, turned to the eye, thin at the end.
        for (int i = 0; i < 2; i++) GunDraw.ribbon(pose, GunDraw.solid(buffers, GunDraw.kit("beam")), Vec3.ZERO, new Vec3(0, 14, 0), eye, wide * (i == 0 ? 2.2f : 0.9f) * part, 0.9f, 0.05f, (int) ((i == 0 ? 110 : 190) * part) << 24 | (i == 0 ? Sky.BLUE : Sky.WHITE));
        for (int i = 0; i < 14; i++) {
            float up = age * (0.16f + i % 5 * 0.05f) + age * age * 0.012f, a = i * 2.4f + age * 0.25f;
            pose.pushPose();
            pose.translate(Mth.cos(a) * wide * 0.6f, up + i % 4 * 0.35f, Mth.sin(a) * wide * 0.6f);
            GunDraw.billboard(pose, GunDraw.solid(buffers, spark), camera, 0.22f * (1 - age / BEAMED) + 0.05f, 0, (int) (255 * (1 - age / BEAMED)) << 24 | (i % 3 == 0 ? Sky.WHITE : Sky.BLUE), 0, 1);
            pose.popPose();
        }
    }
}
