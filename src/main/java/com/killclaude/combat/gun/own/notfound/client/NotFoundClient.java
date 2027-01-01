package com.killclaude.combat.gun.own.notfound.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.notfound.LostShot;
import com.killclaude.combat.gun.own.notfound.NotFound;
import com.killclaude.combat.gun.own.notfound.NotFoundTuning;
import com.killclaude.net.GunFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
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

/**
 * What 404 does to the picture of the one it finds. Hit, their body slips sideways in the world. Deleted, it isn't drawn at all: a block of missing
 * texture stands in its place and bursts. Killed, that is all there is left of them. Only the picture: they stand where they stand.
 */
public final class NotFoundClient extends OwnGunClient {
    /** Ticks the body slips, is gone, and until its remains have fallen apart. A dead one is not drawn again until it is removed. */
    private static final int SLIPS = 7, GONE = 11, REMAINS = 26, NEVER = 60;
    /** When the three digits arrive, from the moment the server told. */
    private static final int FIRST = NotFoundTuning.LOST_SHOWS, SNAPS = NotFoundTuning.LOST_SHOWS + NotFoundTuning.LOST_DELETE_AFTER;

    private record Trouble(long slipsUntil, long goneFrom, long goneUntil) {}

    /** By entity id, in game time. */
    private static final Map<Integer, Trouble> TROUBLE = new HashMap<>();
    private static boolean listening;

    private final GunModel block = new GunModel(NotFound.GUN, "missing"), four = new GunModel(NotFound.GUN, "four"), zero = new GunModel(NotFound.GUN, "zero");
    private final ResourceLocation portal = GunDraw.texture(NotFound.GUN, "portal"), sign = GunDraw.texture(NotFound.GUN, "sign");

    public NotFoundClient() {
        super(NotFound.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, NotFound.LOST, LostRenderer::new);
        if (listening) return;
        listening = true;
        // Most enemies are GeckoLib's, which has an event of its own.
        NeoForge.EVENT_BUS.addListener((RenderLivingEvent.Pre<?, ?> pre) -> disturb(pre.getEntity(), pre.getPoseStack(), pre));
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Pre pre) -> disturb(pre.getEntity(), pre.getPoseStack(), pre));
    }

    private static void disturb(Entity entity, PoseStack pose, ICancellableEvent event) {
        Trouble trouble = TROUBLE.isEmpty() ? null : TROUBLE.get(entity.getId());
        if (trouble == null) return;
        long now = entity.level().getGameTime();
        if (now >= trouble.goneFrom && now < trouble.goneUntil) event.setCanceled(true);
        else if (now < trouble.slipsUntil) {
            // It jumps from one wrong place to the next and doesn't glide there.
            pose.translate(0.28 * Mth.sin(now * 2.9f), 0.06 * Mth.sin(now * 5.3f), 0.28 * Mth.cos(now * 3.7f));
            pose.scale(1 + 0.18f * Mth.sin(now * 4.1f), 1 - 0.12f * Mth.sin(now * 4.1f), 1);
        }
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        long now = level.getGameTime();
        TROUBLE.values().removeIf(t -> t.goneUntil < now && t.slipsUntil < now || t.goneFrom > now + 100);
        Entity target = level.getEntity(fx.target());
        if (target == null) return;
        float wide = target.getBbWidth(), high = target.getBbHeight();
        switch (fx.what()) {
            case NotFound.SLIP -> {
                Trouble was = TROUBLE.get(target.getId());
                TROUBLE.put(target.getId(), was == null ? new Trouble(now + SLIPS, 0, 0) : new Trouble(now + SLIPS, was.goneFrom, was.goneUntil));
            }
            case NotFound.DELETE -> {
                TROUBLE.put(target.getId(), new Trouble(0, now + SNAPS, now + SNAPS + GONE));
                GunVisuals.add(fx.at(), SNAPS, (pose, buffers, camera, eye, age) -> close(target, fx.at(), pose, buffers, camera, age));
                GunVisuals.add(fx.at(), SNAPS + GONE + 4, (pose, buffers, camera, eye, age) -> {
                    if (age < SNAPS) return;
                    follow(target, fx.at(), pose);
                    float t = age - SNAPS;
                    if (t < GONE) standIn(pose, buffers, wide, high, t);
                    page(pose, buffers, camera, high, 1.7f, t / (GONE + 4));
                });
            }
            case NotFound.KILL -> {
                TROUBLE.put(target.getId(), new Trouble(0, now, now + NEVER));
                GunVisuals.add(fx.at(), REMAINS, (pose, buffers, camera, eye, age) -> {
                    if (age < 5) standIn(pose, buffers, wide, high, age);
                    else fallApart(pose, buffers, wide, high, age - 5);
                    if (age < 16) page(pose, buffers, camera, high, 1.1f, age / 16);
                });
            }
            default -> {}
        }
    }

    private static void follow(Entity target, Vec3 from, PoseStack pose) {
        if (target.isRemoved()) return;
        Vec3 off = target.getBoundingBox().getCenter().subtract(from);
        pose.translate(off.x, off.y, off.z);
    }

    /** Three windows round them, and out of each a digit that goes in: a 4, a 0, a 4. */
    private void close(Entity target, Vec3 from, PoseStack pose, MultiBufferSource buffers, Camera camera, float age) {
        pose.pushPose();
        follow(target, from, pose);
        double far = 1.7 + target.getBbWidth() / 2, right = Math.toRadians(camera.getYRot());
        for (int i = 0; i < 3; i++) {
            float arrives = FIRST + i * 2.5f, t = age - i * 1.2f;
            if (t < 0) continue;
            // Left of them, over them and right of them, as whoever shot sees it.
            double side = (i - 1) * far;
            Vec3 out = new Vec3(-Math.cos(right) * side, i == 1 ? 0.9 + target.getBbHeight() / 2 : 0.35, -Math.sin(right) * side);
            pose.pushPose();
            pose.translate(out.x, out.y, out.z);
            GunDraw.billboard(pose, GunDraw.solid(buffers, portal), camera, 1.9f, 0, 0xFFFFFFFF, Math.min(7, (int) (t * 8 / (SNAPS - 2))), 8);
            pose.popPose();
            if (age >= arrives) continue;
            float in = Mth.clamp(1 - (arrives - age) / 2.5f, 0, 1);
            pose.pushPose();
            pose.translate(out.x * (1 - in), out.y * (1 - in), out.z * (1 - in));
            pose.mulPose(Axis.YP.rotationDegrees(180 - camera.getYRot()));
            pose.scale(2.4f, 2.4f, 2.4f);
            LostRenderer.number(i == 1 ? zero : four, pose, buffers, age, 0.04f);
            pose.popPose();
        }
        pose.popPose();
    }

    /** What the game shows for something it hasn't got. */
    private void standIn(PoseStack pose, MultiBufferSource buffers, float wide, float high, float age) {
        int step = (int) (age * 0.8f);
        float w = 1.15f * wide * (1 + 0.25f * Mth.sin(step * 2.7f)), h = 1.05f * high * (1 - 0.2f * Mth.sin(step * 2.7f));
        pose.pushPose();
        pose.translate(0.12 * Mth.sin(step * 5.1f), 0, 0.12 * Mth.cos(step * 3.3f));
        pose.scale(w * 2, h * 2, w * 2);
        block.draw(pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private void fallApart(PoseStack pose, MultiBufferSource buffers, float wide, float high, float age) {
        float life = REMAINS - 5, size = 0.5f * Math.min(1, (life - age) / 9), one = Math.max(0.3f, Math.min(wide, 1.4f) / 2.2f);
        for (int i = 0; i < 12; i++) {
            float x = i % 2 - 0.5f, y = i / 4 - 1, z = i / 2 % 2 - 0.5f, speed = 0.09f + (i * 7 % 5) * 0.02f;
            pose.pushPose();
            pose.translate(x * (wide * 0.5f + 1.6f * age * speed), Math.max(-high / 2 + 0.1f, y * high / 3 + age * 0.16f - age * age * 0.016f), z * (wide * 0.5f + 1.6f * age * speed));
            pose.mulPose(Axis.YP.rotationDegrees(age * (9 + i)));
            pose.mulPose(Axis.XP.rotationDegrees(age * (17 - i)));
            pose.scale(size * one * 4, size * one * 4, size * one * 4);
            block.draw(pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    /** Over their head, so that it hides nobody. */
    private void page(PoseStack pose, MultiBufferSource buffers, Camera camera, float high, float size, float part) {
        pose.pushPose();
        pose.translate(0, high / 2 + 0.55 * size, 0);
        GunDraw.billboard(pose, GunDraw.solid(buffers, sign), camera, size, 0, 0xFFFFFFFF, Mth.clamp((int) (part * 6), 0, 5), 6);
        pose.popPose();
    }
}
