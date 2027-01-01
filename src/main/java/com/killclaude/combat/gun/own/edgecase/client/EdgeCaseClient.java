package com.killclaude.combat.gun.own.edgecase.client;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.edgecase.EdgeCase;
import com.killclaude.combat.gun.own.edgecase.EdgeCaseTuning;
import com.killclaude.net.GunFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The die, the web of light it draws, and the case that shuts on whoever it killed. */
public final class EdgeCaseClient extends OwnGunClient {
    static final ResourceLocation THREAD = GunDraw.texture(EdgeCase.GUN, "thread");
    private static final GunModel CLOSED = new GunModel(EdgeCase.GUN, "closed");

    /** One line of a web, until it fades or the web shuts. */
    private static final class Thread {
        final Vec3 from, way;
        final float life;
        float age;
        /** How old it was when the web shut, and where to. */
        float shut = -1;
        Vec3 into;

        Thread(Vec3 from, Vec3 to, float life) {
            this.from = from;
            this.way = to.subtract(from);
            this.life = life;
        }

        void draw(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float now) {
            age = now;
            Vec3 a = Vec3.ZERO, b = way;
            float strength = Math.min(1, 0.42f + 0.6f * (float) Math.exp(-now / 6)) * Mth.clamp((life - now) / 25, 0, 1), swing = 0.16f * (float) Math.exp(-now / 5), wide = 1;
            if (shut >= 0) {
                float t = (now - shut) / EdgeCaseTuning.WEB_SHUT;
                if (t > 1) return;
                // Tight first, then both ends fly to the middle.
                float gone = t * t * t;
                Vec3 middle = into.subtract(from);
                a = a.lerp(middle, gone);
                b = b.lerp(middle, gone);
                strength = 1;
                swing = 0.05f * (1 - t);
                wide = 1.6f + 1.4f * t;
            }
            Vec3 along = b.subtract(a), side = along.cross(eye.subtract(a));
            if (side.lengthSqr() < 1e-6) return;
            side = side.normalize();
            // Plucked: it swings like a string.
            int parts = swing < 0.01f ? 1 : 10;
            double wave = Math.sin(now * 2.6) * swing * Math.min(1, along.length() / 6);
            Vec3 last = a;
            for (int i = 1; i <= parts; i++) {
                double f = i / (double) parts;
                Vec3 next = a.add(along.scale(f)).add(side.scale(Math.sin(f * Math.PI) * wave));
                beam(pose, buffers, last, next, eye, wide, strength);
                last = next;
            }
        }
    }

    private static final Map<Integer, List<Thread>> WEBS = new HashMap<>();

    public EdgeCaseClient() {
        super(EdgeCase.GUN);
    }

    /** A line of light with a green one under it, so that it keeps its colour on a pale floor. */
    static void beam(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, Vec3 eye, float wide, float strength) {
        int a = (int) (255 * Mth.clamp(strength, 0, 1));
        // One that passes close by the camera would be a bar across the screen.
        Vec3 way = to.subtract(from);
        double f = way.lengthSqr() < 1e-6 ? 0 : Mth.clamp(eye.subtract(from).dot(way) / way.lengthSqr(), 0, 1);
        wide *= (float) Mth.clamp(from.add(way.scale(f)).distanceTo(eye) / 5, 0.12, 1);
        GunDraw.ribbon(pose, GunDraw.solid(buffers, THREAD), from, to, eye, 0.24f * wide, 1, 0, (int) (a * 0.9f) << 24 | 0x46C828);
        GunDraw.ribbon(pose, GunDraw.lit(buffers, THREAD), from, to, eye, 0.34f * wide, 1, 0, (int) (a * 0.35f) << 24 | EdgeCase.GUN.colour());
        GunDraw.ribbon(pose, GunDraw.solid(buffers, THREAD), from, to, eye, 0.07f * wide, 1, 0, a << 24 | 0xFFFFFF);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, EdgeCase.DIE, DieRenderer::new);
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        switch (fx.what()) {
            case EdgeCase.LINE -> {
                List<Thread> web = WEBS.computeIfAbsent(fx.shooter(), id -> new ArrayList<>());
                web.removeIf(thread -> thread.shut >= 0 || thread.age >= thread.life - 2);
                Thread thread = new Thread(fx.at(), fx.to(), fx.size());
                web.add(thread);
                GunVisuals.add(fx.at(), (int) fx.size(), (pose, buffers, camera, eye, age) -> thread.draw(pose, buffers, eye, age));
            }
            case EdgeCase.SHUT -> {
                List<Thread> web = WEBS.remove(fx.shooter());
                if (web == null) return;
                double far = 2.5;
                for (Thread thread : web) {
                    thread.shut = thread.age;
                    thread.into = fx.at();
                }
                GunVisuals.add(fx.at(), EdgeCaseTuning.WEB_SHUT + 1, (pose, buffers, camera, eye, age) -> box(pose, buffers, eye, age / EdgeCaseTuning.WEB_SHUT, far));
            }
            case EdgeCase.PACKED -> GunVisuals.add(fx.at(), 26, (pose, buffers, camera, eye, age) -> pack(pose, buffers, age, fx.size()));
            default -> {}
        }
    }

    /** The edges of a die that closes round the middle, turning. */
    private static void box(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float t, double far) {
        if (t > 1) return;
        double r = far * (1 - t * t) + 0.25, turn = t * 1.6;
        Vec3[] corners = new Vec3[8];
        for (int i = 0; i < 8; i++) corners[i] = new Vec3((i & 1) == 0 ? -r : r, (i & 2) == 0 ? -r : r, (i & 4) == 0 ? -r : r).yRot((float) turn).xRot((float) turn * 0.6f);
        for (int i = 0; i < 8; i++) for (int bit = 1; bit < 8; bit <<= 1) if ((i & bit) == 0) beam(pose, buffers, corners[i], corners[i | bit], eye, 1.6f, 0.4f + 0.6f * t);
    }

    /** Open round the body, shut with a clap, a little jump, and gone. */
    private static void pack(PoseStack pose, MultiBufferSource buffers, float age, float size) {
        float shut = Mth.clamp(age / EdgeCaseTuning.PACK_TICKS, 0, 1), after = Math.max(0, age - EdgeCaseTuning.PACK_TICKS);
        float open = 82 * (1 - shut * shut * shut), leave = Mth.clamp((after - 9) / 9, 0, 1);
        float scale = Math.max(0.8f, size) * 1.05f * Math.min(1, age / 2) * (1 - leave) * (1 + 0.18f * (float) (Math.exp(-after / 2) * Math.cos(after * 1.7)) * (after > 0 ? 1 : 0));
        pose.translate(0, 0.5 * Mth.sin(Mth.clamp(after / 9, 0, 1) * Mth.PI) - leave * 0.3, 0);
        pose.mulPose(Axis.YP.rotationDegrees(leave * leave * 540));
        pose.scale(scale, scale, scale);
        CLOSED.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            if (bone.equals("half_r")) at.mulPose(Axis.ZP.rotationDegrees(open));
            else if (bone.equals("half_l")) at.mulPose(Axis.ZP.rotationDegrees(-open));
            else if (bone.equals("handle") && open > 20) at.scale(0, 0, 0);
        });
    }
}
