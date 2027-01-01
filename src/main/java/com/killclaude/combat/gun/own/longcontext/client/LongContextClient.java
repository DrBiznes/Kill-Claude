package com.killclaude.combat.gun.own.longcontext.client;

import static com.killclaude.combat.gun.own.longcontext.LongContextTuning.*;

import com.killclaude.combat.gun.own.client.GunDraw;
import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.client.GunVisuals;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.longcontext.LongContext;
import com.killclaude.net.GunFxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The lance, the paper it leaves in the air, the rings round whom it went through, the giant scroll, and the small one its kills end in. */
public final class LongContextClient extends OwnGunClient {
    private static final GunModel NIB = new GunModel(LongContext.GUN, "nib"), LINK = new GunModel(LongContext.GUN, "link"), GIANT = new GunModel(LongContext.GUN, "giant"), FILED = new GunModel(LongContext.GUN, "filed");
    private static final ResourceLocation PAGE = GunDraw.texture(LongContext.GUN, "page"), WORDS = GunDraw.texture(LongContext.GUN, "words"), STRIP = GunDraw.texture(LongContext.GUN, "strip"), HALO = GunDraw.texture(LongContext.GUN, "halo");
    /** Blocks between two links, and how long one page is. */
    private static final float LINK_LONG = 0.62f, PAGE_LONG = 4.2f;
    /** After the roll has come to its end: the writing burns, then all is gone. */
    private static final float BURN = 9, GONE = 24;

    /** Scrolls on their way, by who shot them. */
    private static final Map<Integer, Scroll> ROLLING = new HashMap<>();

    public LongContextClient() {
        super(LongContext.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, LongContext.LANCE, LanceRenderer::new);
    }

    @Override
    protected void show(ClientLevel level, GunFxPayload fx) {
        switch (fx.what()) {
            case LongContext.HALO -> GunVisuals.add(fx.at(), 13, (pose, buffers, camera, eye, age) -> halo(pose, buffers, fx.to().subtract(fx.at()), age, fx.size()));
            case LongContext.STRIP, LongContext.STUCK -> {
                Vec3 way = fx.to().subtract(fx.at());
                GunVisuals.add(fx.at(), 20, (pose, buffers, camera, eye, age) -> strip(pose, buffers, way, eye, age / 20));
                if (fx.what() == LongContext.STUCK) GunVisuals.add(fx.to(), 26, (pose, buffers, camera, eye, age) -> stuck(pose, buffers, way, age / 26, age, (int) fx.size()));
            }
            case LongContext.PAGE -> {
                Scroll scroll = fx.size() == 0 ? null : ROLLING.get(fx.shooter());
                if (scroll == null) {
                    Scroll fresh = new Scroll(fx.at());
                    ROLLING.put(fx.shooter(), fresh);
                    GunVisuals.add(fx.at(), SCROLL_STEPS + (int) GONE + 6, (pose, buffers, camera, eye, age) -> fresh.draw(pose, buffers, eye, age));
                    scroll = fresh;
                }
                scroll.points.add(fx.to().subtract(scroll.home));
            }
            case LongContext.END -> ROLLING.remove(fx.shooter());
            case LongContext.FILED -> GunVisuals.add(fx.at(), 30, (pose, buffers, camera, eye, age) -> filed(pose, buffers, age, fx.size(), (float) fx.to().x));
            default -> {}
        }
    }

    private static void look(PoseStack pose, Vec3 way) {
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Mth.atan2(way.y, way.horizontalDistance())));
    }

    /** The pen at the origin of the pose, looking to -Z, and its links behind it. */
    static void lance(PoseStack pose, MultiBufferSource buffers, int read, float roll) {
        pose.pushPose();
        float size = 1 + 0.08f * Math.min(6, read);
        pose.scale(size, size, size);
        NIB.draw(pose, buffers, LightTexture.FULL_BRIGHT);
        pose.translate(0, 0, 0.45);
        for (int i = 0; i <= Math.min(read, 7); i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(roll + i * 30));
            LINK.draw(pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
            pose.translate(0, 0, LINK_LONG);
        }
        pose.popPose();
    }

    private static int white(float alpha) {
        return (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | 0xFFFFFF;
    }

    /** Rings of writing across the way it went, that open and turn. */
    private static void halo(PoseStack pose, MultiBufferSource buffers, Vec3 way, float age, float size) {
        float t = age / 13, open = 1 - (1 - t) * (1 - t) * (1 - t);
        look(pose, way);
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.translate(0, 0, i == 0 ? -0.5 * open : 0.5 * open);
            pose.mulPose(Axis.ZP.rotationDegrees((i == 0 ? 1 : -1) * age * 9));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            float wide = size * (0.5f + 0.7f * open) * (i == 0 ? 1 : 0.72f);
            GunDraw.floor(pose, GunDraw.solid(buffers, HALO), wide, white(1.2f * (1 - t)));
            GunDraw.floor(pose, GunDraw.lit(buffers, HALO), wide, white(0.8f * (1 - t)));
            pose.popPose();
        }
    }

    /** The paper that ran after the lance. It flutters down and fades. */
    private static void strip(PoseStack pose, MultiBufferSource buffers, Vec3 way, Vec3 eye, float t) {
        VertexConsumer paper = GunDraw.solid(buffers, STRIP);
        int parts = Mth.clamp((int) (way.length() / 0.8), 2, 48);
        Vec3 last = Vec3.ZERO, side = new Vec3(-way.z, 0, way.x).normalize();
        for (int i = 1; i <= parts; i++) {
            double f = i / (double) parts, loose = Math.sin(f * Math.PI) * t;
            Vec3 next = way.scale(f).add(side.scale(Math.sin(i * 0.9 + t * 7) * 0.35 * loose)).add(0, -0.7 * t * loose + Math.cos(i * 0.7 + t * 5) * 0.2 * loose, 0);
            GunDraw.ribbon(pose, paper, last, next, eye, 0.2f * (1 - 0.5f * t), 0.35f, i * 0.35f, white(1.5f * (1 - t)));
            last = next;
        }
    }

    /** In the wall, trembling. */
    private static void stuck(PoseStack pose, MultiBufferSource buffers, Vec3 way, float t, float age, int read) {
        look(pose, way);
        pose.mulPose(Axis.XP.rotationDegrees(7 * (float) (Math.sin(age * 2.4) * Math.exp(-age / 5))));
        float size = t < 0.7f ? 1 : 1 - (t - 0.7f) / 0.3f;
        pose.scale(size, size, size);
        lance(pose, buffers, read, 0);
    }

    /** A sheet closes round the body, a seal lands on it, and it is filed upwards. */
    private static void filed(PoseStack pose, MultiBufferSource buffers, float age, float high, float wide) {
        float shut = Mth.clamp(age / FILE_TICKS, 0, 1), after = Math.max(0, age - FILE_TICKS), leave = Mth.clamp((after - 10) / 11, 0, 1);
        float tall = Math.max(0.9f, high) / 1.2f, thick = Mth.lerp(shut * shut, Math.max(1.4f, wide * 2.6f), 0.95f + 0.1f * tall) * (1 + 0.2f * (float) (Math.exp(-after / 2) * Math.sin(after * 1.6)));
        pose.translate(0, 0.25 * Mth.sin(Mth.clamp(after / 10, 0, 1) * Mth.HALF_PI) + 3.5 * leave * leave, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-500 * (1 - (1 - shut) * (1 - shut)) - 900 * leave * leave));
        float gone = 1 - leave * leave;
        pose.scale(thick * gone, tall * (0.35f + 0.65f * Math.min(1, age / 4)) * gone, thick * gone);
        FILED.draw(pose, buffers, LightTexture.FULL_BRIGHT, 0xFFFFFFFF, (bone, at) -> {
            if (!bone.equals("seal")) return;
            float seal = after <= 0 ? 0 : 1 + 1.4f * (float) Math.exp(-after / 1.2);
            at.scale(seal, after <= 0 ? 0 : 1 / tall * Math.min(1.6f, thick), seal);
        });
    }

    /** The road of paper and the roll at its end. */
    private static final class Scroll {
        final Vec3 home;
        final List<Vec3> points = new ArrayList<>(List.of(Vec3.ZERO));
        /** When the roll came to a stop, or before that a negative number. */
        float ended = -1;

        Scroll(Vec3 home) {
            this.home = home;
        }

        void draw(PoseStack pose, MultiBufferSource buffers, Vec3 eye, float age) {
            float way = Math.min(age, points.size() - 1);
            boolean running = ROLLING.containsValue(this) && age < SCROLL_STEPS + 4;
            if (!running && ended < 0 && age >= points.size() - 1) ended = age;
            float after = ended < 0 ? 0 : age - ended;
            if (after > GONE) return;
            // The paper goes dark as coal, and what is written on it burns.
            float burn = Mth.clamp(after / BURN, 0, 1), fade = Mth.clamp((GONE - after) / (GONE - BURN - 3), 0, 1);
            int sheet = FastColor.ARGB32.color((int) (255 * fade), (int) Mth.lerp(burn, 255, 70), (int) Mth.lerp(burn, 255, 34), (int) Mth.lerp(burn, 255, 26));
            for (int i = 0; i < way; i++) {
                float part = Math.min(1, way - i);
                Vec3 from = points.get(i), to = from.lerp(points.get(i + 1), part), over = from.add(0, 1000, 0);
                float at = i * (float) SCROLL_STEP / PAGE_LONG, along = part * (float) SCROLL_STEP / PAGE_LONG;
                float wide = 2 * (float) SCROLL_HALF;
                GunDraw.ribbon(pose, GunDraw.solid(buffers, PAGE), from, to, over, wide, along, at, sheet);
                // While it rolls, a light runs over the lines behind it.
                float fresh = Mth.clamp(1 - (way - i) / 5, 0, 1) * 0.5f;
                float blaze = Math.max(fresh, burn * fade * (0.8f + 0.2f * Mth.sin(age * 1.3f + i)));
                if (blaze <= 0.02f) continue;
                pose.pushPose();
                pose.translate(0, 0.03, 0);
                GunDraw.ribbon(pose, GunDraw.solid(buffers, WORDS), from, to, over, wide, along, at, white(blaze));
                pose.translate(0, 0.02 + 0.5 * burn * burn * (1 - fade), 0);
                GunDraw.ribbon(pose, GunDraw.lit(buffers, WORDS), from, to, over, wide, along, at, white(blaze));
                pose.popPose();
            }
            if (after > 7 || points.size() < 2) return;
            int leg = Math.min(points.size() - 2, (int) way);
            Vec3 head = points.get(leg).lerp(points.get(leg + 1), Math.min(1, way - leg)), ahead = points.get(leg + 1).subtract(points.get(leg));
            // Small as it leaves, or it would stand before one's eyes. At its end it is used up.
            float size = 1.1f * Math.min(1, 0.4f + 0.12f * way) * (1 - Mth.square(after / 7));
            pose.pushPose();
            pose.translate(head.x, head.y + 0.75 * size, head.z);
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-ahead.x, -ahead.z)));
            pose.scale(size, size, size);
            pose.mulPose(Axis.XP.rotation(-age * 1.1f));
            GIANT.draw(pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
