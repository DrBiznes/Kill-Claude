package com.killclaude.combat.melee.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.client.fx.ImpactFx;
import com.killclaude.combat.arsenal.client.WeaponAura;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.ZeroLatencyPayload;
import com.killclaude.combat.spell.client.FxCanvas;
import com.killclaude.combat.spell.client.FxCanvas.Cell;
import com.killclaude.combat.spell.client.FxCanvas.Layer;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What Zero Latency's magic looks like (docs/m1b/arsenal.md §4e): the clock that stands round where time stopped, the cuts that hang in it,
 * the bang, the sword that goes all the way round, and the ghost of the blade behind every cut. Client thread only.
 */
public final class ZeroLatencyClient {
    private ZeroLatencyClient() {}

    private static final int WHITE = 0xFFFFFF, PALE = 0xC9FFF6, TEAL = 0x2CF5DE, DEEP = 0x0B8C93, DARK = 0x05303A;
    private static final ResourceLocation VIGNETTE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    /** The marks round the edge, one of them gone for every little while. */
    private static final int MARKS = 60;
    private static final int MOTES = 90;

    /** Something with an end. {@code age} counts ticks. */
    private abstract static class Fx {
        int age;
        final int life;

        Fx(int life) {
            this.life = life;
        }

        void tick() {}

        abstract void draw(FxCanvas c, Vec3 eye, float t);
    }

    /** Time standing still round one player. */
    private static final class Field {
        final Vec3 middle;
        final float reach;
        final int lasts;
        final boolean sharp;
        int age, closedAt = -1, closing;
        final List<Cut> cuts = new ArrayList<>();
        final Map<Integer, Mark> marks = new HashMap<>();
        final Vec3[] motes = new Vec3[MOTES];

        Field(ZeroLatencyPayload p) {
            middle = p.a();
            reach = p.size();
            lasts = p.ticks();
            sharp = p.n() == 1;
            for (int i = 0; i < MOTES; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, r = Math.sqrt(RANDOM.nextDouble()) * reach * 0.97;
                motes[i] = middle.add(Math.cos(a) * r, 0.2 + RANDOM.nextDouble() * 4, Math.sin(a) * r);
            }
        }
    }

    /** One that hangs in the air. */
    private static final class Cut {
        final Vec3 a, tilt;
        Vec3 b;
        final int opens;
        int age;

        Cut(Vec3 a, Vec3 b, int opens, int n) {
            double lean = (n % 2 == 0 ? 1 : -1) * (0.25 + RANDOM.nextDouble() * 0.3);
            this.tilt = new Vec3(0, lean, 0);
            this.a = a.subtract(tilt).add(0, 0.1, 0);
            this.b = b.add(tilt).add(0, 0.1, 0);
            this.opens = Math.max(1, opens);
        }
    }

    private static final class Mark {
        Vec3 at;
        double half;
        int cuts, age;
    }

    static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Integer, Field> FIELDS = new HashMap<>();
    private static final List<Fx> LIVE = new ArrayList<>();
    private static @Nullable FxCanvas canvas;
    private static @Nullable ClientLevel level;

    public static void init() {
        ZeroLatencyPayload.onClient = ZeroLatencyClient::receive;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener(ZeroLatencyClient::render);
        NeoForge.EVENT_BUS.addListener(ZeroLatencyClient::edges);
    }

    private static void clear() {
        FIELDS.clear();
        LIVE.clear();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            clear();
        }
        if (level == null || mc.isPaused()) return;
        FIELDS.values().removeIf(field -> {
            field.age++;
            field.cuts.forEach(cut -> cut.age++);
            field.marks.values().forEach(mark -> mark.age++);
            // The end is always said. This is for a message that never came.
            return field.age > field.lasts + 60;
        });
        List<Fx> now = new ArrayList<>(LIVE);
        for (Fx fx : now) {
            fx.age++;
            fx.tick();
        }
        LIVE.removeIf(fx -> fx.age >= fx.life);
    }

    private static void receive(ZeroLatencyPayload p) {
        if (level == null) return;
        Field field = FIELDS.get(p.owner());
        boolean own = own(p.owner());
        switch (p.kind()) {
            case OPEN -> {
                FIELDS.put(p.owner(), new Field(p));
                LIVE.add(new Wall(p.a(), 0.5, p.size(), 6, 2.6, 1));
                WeaponAura.flare(p.owner(), p.ticks() + 30);
                if (own) {
                    ImpactFx.kick(1.2f, 4);
                    CameraClient.shake(0.15);
                }
            }
            case CUT -> {
                if (field != null) field.cuts.add(new Cut(p.a(), p.b(), p.ticks(), p.n()));
                sparks(p.a().lerp(p.b(), 0.2), 10, 0.25, 0.12);
            }
            case CUT_END -> {
                if (field == null || field.cuts.isEmpty()) return;
                Cut last = field.cuts.get(field.cuts.size() - 1);
                last.b = p.b().add(last.tilt);
            }
            case MARK -> {
                if (field == null) return;
                Mark mark = field.marks.computeIfAbsent(p.n(), id -> new Mark());
                Entity entity = level.getEntity(p.n());
                mark.at = p.a();
                mark.half = entity == null ? 1 : Math.max(entity.getBbWidth(), entity.getBbHeight() * 0.7) * 0.5 + 0.6;
                mark.cuts = p.ticks();
                mark.age = 0;
                sparks(p.a(), 14, 0.4, 0.16);
                if (own) ImpactFx.kick(0.5f, 2);
            }
            case CLOSE -> {
                if (field == null) return;
                field.closedAt = field.age;
                field.closing = Math.max(1, p.ticks());
                if (own) quiet();
            }
            case BURST -> burst(p, field, own);
            case SPLIT -> LIVE.add(new Split(p.owner(), p.a(), p.b(), p.size(), p.ticks()));
            case GONE -> {
                FIELDS.remove(p.owner());
                WeaponAura.flare(p.owner(), 0);
                if (own) quiet();
            }
            case GHOST -> LIVE.add(new Ghost(p));
        }
    }

    private static void burst(ZeroLatencyPayload p, @Nullable Field field, boolean own) {
        FIELDS.remove(p.owner());
        Vec3 middle = field == null ? p.a() : field.middle;
        LIVE.add(new Wall(middle, 1, p.size() + 1.5, 9, 3.4, 1));
        if (field != null) {
            for (Cut cut : field.cuts) {
                LIVE.add(new CutBurst(cut));
                for (int i = 0; i < 9; i++) sparks(cut.a.lerp(cut.b, i / 8.0), 3, 0.15, 0.32);
            }
            for (Mark mark : field.marks.values()) {
                LIVE.add(new MarkBurst(mark));
                sparks(mark.at, 10 + mark.cuts * 8, 0.3, 0.42);
            }
        }
        if (own) {
            ImpactFx.kick(3, 7);
            CameraClient.shake(0.5);
        }
    }

    /** What the buttons do isn't true any more. An empty message would leave its box. */
    private static void quiet() {
        Minecraft.getInstance().gui.setOverlayMessage(null, false);
    }

    private static boolean own(int id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getId() == id;
    }

    private static void sparks(Vec3 at, int count, double spread, double speed) {
        if (LIVE.size() > 600) return;
        for (int i = 0; i < count; i++) LIVE.add(new Spark(at.add(gauss(spread), gauss(spread), gauss(spread)), new Vec3(gauss(speed), gauss(speed) + speed * 0.4, gauss(speed))));
    }

    private static double gauss(double size) {
        return RANDOM.nextGaussian() * size;
    }

    // --- drawing --------------------------------------------------------------------------------

    private static void render(RenderLevelStageEvent event) {
        // After the clouds, as the spells are drawn.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || FIELDS.isEmpty() && LIVE.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        for (Fx fx : LIVE) if (fx instanceof Split split) split.sword(eye, split.age + partial);
        if (canvas == null) canvas = new FxCanvas();
        canvas.begin(event.getCamera());
        for (Field field : FIELDS.values()) draw(canvas, eye, field, partial);
        for (Fx fx : LIVE) fx.draw(canvas, eye, fx.age + partial);
        canvas.end();
    }

    private static void draw(FxCanvas c, Vec3 eye, Field f, float partial) {
        float age = f.age + partial, closing = f.closedAt < 0 ? 0 : Mth.clamp((age - f.closedAt) / f.closing, 0, 1);
        float in = Math.min(1, age / 6), out = 1 - closing;
        // A clock face of standing marks. One after another goes out, and the hand is where the next one will.
        float left = 1 - Mth.clamp(age / f.lasts, 0, 1);
        for (int i = 0; i < MARKS; i++) {
            double a = i * Math.PI * 2 / MARKS - Math.PI / 2;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), foot = f.middle.add(way.scale(f.reach * in)).add(0, 0.08, 0);
            boolean lit = 1 - i / (float) MARKS <= left + 0.001f, big = i % 5 == 0;
            double tall = (big ? 1.5 : 0.8) * (lit ? 1 : 0.35), half = big ? 0.11 : 0.06;
            float alpha = (lit ? 0.95f : 0.35f) * out * clear(eye, foot, foot.add(0, tall, 0), 2, 6);
            c.strip(Layer.ALPHA, Cell.WHITE, foot, foot.add(0, tall, 0), half + 0.05, half + 0.05, DARK, alpha * 0.7f, DARK, 0);
            c.strip(Layer.ALPHA, Cell.WHITE, foot, foot.add(0, tall, 0), half, half, lit ? TEAL : DEEP, alpha, lit ? TEAL : DEEP, 0);
            if (lit) c.strip(Layer.ADD, Cell.WHITE, foot, foot.add(0, tall * 0.6, 0), half * 0.5, half * 0.5, PALE, alpha, PALE, 0);
        }
        wall(c, f.middle, f.reach * in, 1.1, DEEP, 0.34f * out);
        // Dust that has stopped in the air.
        for (int i = 0; i < f.motes.length; i++) {
            Vec3 at = f.motes[i];
            if (at.distanceToSqr(eye) < 2.5) continue;
            float glint = 0.55f + 0.45f * Mth.sin(age * 0.12f + i * 2.1f);
            Vec3 to = closing > 0 ? at.lerp(f.middle.add(0, 1, 0), closing * closing) : at;
            c.sprite(Layer.ALPHA, Cell.WHITE, to, 0.045, 0.78, TEAL, in * 0.8f);
            c.sprite(Layer.ADD, Cell.WHITE, to, 0.03, 0.78, PALE, in * glint);
        }
        // In the sheath: everything holds its breath, and trembles.
        float strain = closing > 0 ? 1 + closing * 0.5f * (((int) (age * 2) & 1) == 0 ? 1 : 0.6f) : 1;
        for (Cut cut : f.cuts) {
            float open = Mth.clamp((cut.age + partial) / cut.opens, 0, 1);
            cut(c, eye, cut.a, cut.a.lerp(cut.b, open), 0.2 * strain, 1, age + cut.opens);
        }
        for (var entry : f.marks.entrySet()) {
            Mark mark = entry.getValue();
            Entity entity = level.getEntity(entry.getKey());
            if (entity != null) mark.at = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.5, 0);
            float open = Mth.clamp((mark.age + partial) / 3, 0, 1);
            for (int i = 0; i < mark.cuts; i++) slash(c, eye, mark.at, mark.half * (i == mark.cuts - 1 ? open : 1), ANGLES[i % 3], 0.13 * strain, 1);
        }
        StasisClient.eachShot(level, shot -> {
            if (shot.position().distanceTo(f.middle) > f.reach + 2) return;
            Vec3 at = shot.getPosition(partial).add(0, shot.getBbHeight() * 0.5, 0);
            double half = shot.getBbWidth() * 0.6 + 0.35;
            c.sprite(Layer.ALPHA, Cell.WAVE, at, half + 0.08, 0, DEEP, 0.7f * out);
            c.sprite(Layer.ADD, Cell.WAVE, at, half, 0, PALE, 0.8f * out);
        });
    }

    private static final double[] ANGLES = {0.6, -0.75, 1.45};

    /** A tear in the air from a to b, widest a little before its end. */
    private static void cut(FxCanvas c, Vec3 eye, Vec3 a, Vec3 b, double half, float alpha, float flow) {
        if (a.distanceToSqr(b) < 0.01) return;
        alpha *= clear(eye, a, b, 0.7 + half, 2.6 + half);
        if (alpha <= 0.01f) return;
        Vec3 waist = a.lerp(b, 0.6);
        c.strip(Layer.ALPHA, Cell.GLOW, a, b, half * 3.2, half * 3.2, DEEP, alpha * 0.65f, DEEP, alpha * 0.65f);
        both(c, Layer.ALPHA, a, waist, b, half + 0.09, DARK, alpha * 0.85f);
        both(c, Layer.ALPHA, a, waist, b, half, TEAL, alpha);
        both(c, Layer.ALPHA, a, waist, b, half * 0.45, WHITE, alpha);
        // Light runs along it.
        float at = flow * 0.045f % 1;
        c.sprite(Layer.ADD, Cell.STAR, a.lerp(b, at), 0.55, flow * 0.1, PALE, alpha * 0.9f);
    }

    private static void both(FxCanvas c, Layer layer, Vec3 a, Vec3 waist, Vec3 b, double half, int rgb, float alpha) {
        c.strip(layer, Cell.WHITE, a, waist, 0.01, half, rgb, alpha, rgb, alpha);
        c.strip(layer, Cell.WHITE, waist, b, half, 0.01, rgb, alpha, rgb, alpha);
    }

    /** The same across somebody, always seen from its side. */
    private static void slash(FxCanvas c, Vec3 eye, Vec3 at, double half, double angle, double wide, float alpha) {
        Vec3 to = at.subtract(eye);
        if (to.lengthSqr() < 1.5) return;
        to = to.normalize();
        Vec3 side = to.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(to);
        // In front of whoever it cuts, or it would be inside them.
        Vec3 near = at.subtract(to.scale(half * 0.75));
        alpha *= clear(eye, near, at, 1.5, 4);
        if (alpha <= 0.01f) return;
        Vec3 way = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(half);
        Vec3 a = near.subtract(way), b = near.add(way);
        both(c, Layer.ALPHA, a, near, b, wide + 0.07, DARK, alpha * 0.85f);
        both(c, Layer.ALPHA, a, near, b, wide, TEAL, alpha);
        both(c, Layer.ALPHA, a, near, b, wide * 0.45, WHITE, alpha);
    }

    /** 0 for what is so near the eye that it would hide the fight, 1 from {@code full} blocks on. */
    private static float clear(Vec3 eye, Vec3 a, Vec3 b, double none, double full) {
        Vec3 along = b.subtract(a);
        double t = along.lengthSqr() < 1e-6 ? 0 : Mth.clamp(eye.subtract(a).dot(along) / along.lengthSqr(), 0, 1);
        return (float) Mth.clamp((eye.distanceTo(a.add(along.scale(t))) - none) / (full - none), 0, 1);
    }

    /** A low curtain of light that ends in nothing at the top. */
    private static void wall(FxCanvas c, Vec3 middle, double r, double tall, int rgb, float alpha) {
        int n = 48;
        for (int i = 0; i < n; i++) {
            Vec3 a = on(middle, r, i * Math.PI * 2 / n), b = on(middle, r, (i + 1) * Math.PI * 2 / n);
            c.quad(Layer.ALPHA, Cell.WHITE, a, b, b.add(0, tall, 0), a.add(0, tall, 0), rgb, alpha, rgb, 0);
        }
    }

    private static Vec3 on(Vec3 middle, double r, double a) {
        return middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    /** A blade's trail: an arc in the plane of x and y, thin at its tail. */
    private static void arc(FxCanvas c, Vec3 middle, Vec3 x, Vec3 y, double inner, double outer, double from, double to, int body, int core, float alpha) {
        int n = Math.max(6, (int) (Math.abs(to - from) * 7));
        for (int i = 0; i < n; i++) {
            float t0 = i / (float) n, t1 = (i + 1) / (float) n;
            double a0 = Mth.lerp(t0, from, to), a1 = Mth.lerp(t1, from, to);
            Vec3 w0 = x.scale(Math.cos(a0)).add(y.scale(Math.sin(a0))), w1 = x.scale(Math.cos(a1)).add(y.scale(Math.sin(a1)));
            double i0 = Mth.lerp(t0, outer, inner), i1 = Mth.lerp(t1, outer, inner), rim = (outer - inner) * 0.16;
            Vec3 o0 = middle.add(w0.scale(outer)), o1 = middle.add(w1.scale(outer));
            c.quad(Layer.ALPHA, Cell.WHITE, middle.add(w0.scale(i0)), middle.add(w1.scale(i1)), o1, o0, DEEP, 0, body, alpha * 0.75f * (t0 + t1) / 2);
            c.quad(Layer.ALPHA, Cell.WHITE, middle.add(w0.scale(Math.max(i0, outer - rim * t0))), middle.add(w1.scale(Math.max(i1, outer - rim * t1))), o1, o0, core, alpha * t0, core, alpha * t1);
        }
    }

    /** A whole cut at once, thickest in its middle: dark behind, teal, and a white rim. */
    private static void crescent(FxCanvas c, Vec3 middle, Vec3 x, Vec3 y, double inner, double outer, double from, double to, float alpha) {
        int n = 14;
        for (int i = 0; i < n; i++) {
            double t0 = i / (double) n, t1 = (i + 1) / (double) n, a0 = Mth.lerp(t0, from, to), a1 = Mth.lerp(t1, from, to);
            Vec3 w0 = x.scale(Math.cos(a0)).add(y.scale(Math.sin(a0))), w1 = x.scale(Math.cos(a1)).add(y.scale(Math.sin(a1)));
            double d0 = (outer - inner) * Math.sin(Math.PI * t0), d1 = (outer - inner) * Math.sin(Math.PI * t1);
            Vec3 o0 = middle.add(w0.scale(outer)), o1 = middle.add(w1.scale(outer));
            c.quad(Layer.ALPHA, Cell.WHITE, middle.add(w0.scale(outer - d0)), middle.add(w1.scale(outer - d1)), o1, o0, DEEP, alpha * 0.3f, TEAL, alpha * 0.8f);
            c.quad(Layer.ALPHA, Cell.WHITE, middle.add(w0.scale(outer - d0 * 0.22)), middle.add(w1.scale(outer - d1 * 0.22)), o1, o0, PALE, alpha, WHITE, alpha);
        }
    }

    // --- what comes and goes --------------------------------------------------------------------

    private static final class Spark extends Fx {
        Vec3 at, before, speed;

        Spark(Vec3 at, Vec3 speed) {
            super(8 + RANDOM.nextInt(10));
            this.at = this.before = at;
            this.speed = speed;
        }

        @Override
        void tick() {
            before = at;
            at = at.add(speed);
            speed = speed.scale(0.86).add(0, -0.012, 0);
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            float partial = t - age, left = 1 - t / life;
            Vec3 now = before.lerp(at, partial), tail = now.subtract(speed.scale(1.6));
            if (now.distanceToSqr(eye) < 1) return;
            c.strip(Layer.ALPHA, Cell.WHITE, tail, now, 0.01, 0.05, TEAL, left * 0.6f, TEAL, left);
            c.sprite(Layer.ADD, Cell.WHITE, now, 0.035, 0.78, WHITE, left);
        }
    }

    /** A wave of light that runs out along the floor, standing up. Teal and high, not the flat ring that enemies warn with. */
    private static final class Wall extends Fx {
        final Vec3 middle;
        final double from, to, tall;
        final float strength;

        Wall(Vec3 middle, double from, double to, int life, double tall, float strength) {
            super(life);
            this.middle = middle;
            this.from = from;
            this.to = to;
            this.tall = tall;
            this.strength = strength;
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            float part = Mth.clamp(t / life, 0, 1), eased = 1 - (1 - part) * (1 - part), alpha = (1 - part * part) * strength;
            double r = Mth.lerp(eased, from, to);
            wall(c, middle, r, tall, TEAL, alpha * 0.7f);
            wall(c, middle, r, tall * 0.35, WHITE, alpha * 0.8f);
            wall(c, middle, Math.max(0.1, r - 0.9), tall * 0.7, DEEP, alpha * 0.4f);
        }
    }

    private static final class CutBurst extends Fx {
        final Cut cut;
        final double[] angles = new double[7];

        CutBurst(Cut cut) {
            super(13);
            this.cut = cut;
            for (int i = 0; i < angles.length; i++) angles[i] = RANDOM.nextDouble() * Math.PI;
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            float open = Math.min(1, t / 2), left = Mth.clamp(1 - (t - 3) / (life - 3), 0, 1);
            Vec3 more = cut.b.subtract(cut.a).normalize().scale(1.6 * open);
            Vec3 a = cut.a.subtract(more), b = cut.b.add(more);
            cut(c, eye, a, b, 0.2 + 0.4 * open * left, left, t);
            float shine = left * 0.8f * clear(eye, a, b, 1.5, 4.5);
            c.strip(Layer.ADD, Cell.GLOW, a, b, 1.6 * open, 1.6 * open, TEAL, shine, TEAL, shine);
            // Smaller ones break out of it.
            for (int i = 0; i < angles.length; i++) {
                float late = Mth.clamp((t - 1 - i * 0.4f) / 3, 0, 1);
                if (late > 0) slash(c, eye, a.lerp(b, (i + 0.5) / angles.length), 1.5 * late, angles[i], 0.08 * left, left);
            }
        }
    }

    private static final class MarkBurst extends Fx {
        final Mark mark;

        MarkBurst(Mark mark) {
            super(12);
            this.mark = mark;
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            float open = Math.min(1, t / 2.5f), left = Mth.clamp(1 - (t - 3) / (life - 3), 0, 1);
            for (int i = 0; i < mark.cuts; i++) slash(c, eye, mark.at, mark.half * (1 + open * 1.1), ANGLES[i % 3], 0.13 + 0.2 * open * left, left);
            c.sprite(Layer.ADD, Cell.STAR, mark.at, 0.8 + mark.cuts * 0.5 * open, t * 0.12, PALE, left);
        }
    }

    /** The sword itself, as long as the arena is wide: it stands up in the sky ahead, broadside, comes down across everything, and the air stays split. */
    private static final class Split extends Fx {
        /** Until when it comes, and until when it stands there for one to see it. */
        private static final int COMES = 4, WAITS = 8;
        /** How high its tip is at first and at last, as an angle from the floor, how far ahead it comes down, and how high the hand is that isn't there. */
        private static final double UP = 1.2, DOWN = -0.03, AHEAD = 8, HAND = 1.1;
        final int owner, hits;
        final double reach;
        final Vec3 way, side;
        Vec3 middle;

        Split(int owner, Vec3 middle, Vec3 way, double reach, int hits) {
            super(hits + 16);
            this.owner = owner;
            this.middle = middle;
            this.reach = reach;
            this.hits = Math.max(WAITS + 1, hits);
            this.way = way;
            this.side = new Vec3(-way.z, 0, way.x);
        }

        /** Where the hand would be, to the left. */
        private Vec3 hand() {
            return middle.add(way.scale(AHEAD)).add(side.scale(-reach * 0.55)).add(0, HAND, 0);
        }

        @Override
        void tick() {
            Entity entity = level == null ? null : level.getEntity(owner);
            if (entity != null && age < COMES) middle = entity.position();
            if (age != hits) return;
            Vec3 a = hand();
            for (int i = 0; i <= 24; i++) sparks(a.add(side.scale(reach * i / 24)).add(0, 0.2 - HAND, 0), 5, 0.15, 0.4);
            LIVE.add(new Wall(middle, 3, reach + 2, 10, 4.5, 1));
            if (own(owner)) {
                ImpactFx.kick(5, 9);
                CameraClient.shake(0.8);
            }
        }

        private double angle(float t) {
            float part = Mth.clamp((t - WAITS) / (hits - WAITS), 0, 1);
            // Drawn back a little before it falls.
            double back = t < WAITS ? 0.12 * Mth.clamp((t - COMES) / (WAITS - COMES), 0, 1) : 0.12 * (1 - part);
            return Mth.lerp(part * part * part, UP, DOWN) + back;
        }

        private Vec3 out(double angle) {
            return side.scale(Math.cos(angle)).add(0, Math.sin(angle), 0);
        }

        /** The item's own model, many times as long as it is in a hand. */
        void sword(Vec3 eye, float t) {
            float size = Math.min(1, t / COMES);
            if (t > hits + 4) size = Math.max(0, 1 - (t - hits - 4) / 4);
            if (size <= 0.02f) return;
            Minecraft mc = Minecraft.getInstance();
            // Two of its three blocks are blade.
            float scale = (float) (reach / 2) * size;
            double angle = angle(t);
            Vec3 at = hand().subtract(eye);
            Vector3f along = out(angle).toVector3f(), back = out(angle + Math.PI / 2).toVector3f();
            PoseStack pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            // The blade is the model's y, and its edge looks along -z: that is where it goes.
            pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(along).cross(back), along, back)));
            pose.scale(scale, scale, scale);
            // From the guard on it is above the hand.
            pose.translate(0, 0.5f, 0);
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            mc.getItemRenderer().renderStatic(new ItemStack(MeleeModule.ZERO_LATENCY.get()), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            buffers.endBatch();
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            Vec3 hand = hand(), up = new Vec3(0, 1, 0);
            float left = t <= hits ? 1 : Mth.clamp(1 - (t - hits) / (life - hits), 0, 1);
            double now = angle(t), top = UP + 0.12;
            if (t > WAITS && now < top - 0.03) {
                arc(c, hand, side, up, reach * 0.3, reach + 0.6, top, now, TEAL, WHITE, left);
                arc(c, hand.subtract(way.scale(0.3)), side, up, reach * 0.75, reach + 0.3, top, now, PALE, WHITE, left * 0.6f);
            }
            if (t < hits + 5) {
                Vec3 out = out(now), a = hand.add(out.scale(0.5)), b = hand.add(out.scale(reach + 1));
                float lit = Math.min(1, t / COMES) * left;
                c.strip(Layer.ALPHA, Cell.GLOW, a, b, 2.6, 2.6, DEEP, lit * 0.7f, DEEP, lit * 0.7f);
                c.strip(Layer.ADD, Cell.GLOW, a, b, 2.1, 2.1, TEAL, lit * 0.9f, TEAL, lit * 0.9f);
                // The glint runs up it before it falls.
                if (t < WAITS + 1) c.sprite(Layer.ADD, Cell.STAR, a.lerp(b, Mth.clamp((t - 2) / (WAITS - 2), 0.05f, 1)), 2.4, t * 0.2, WHITE, lit);
            }
            // The split it leaves, from one side to the other, with light standing in it.
            if (t > hits) {
                Vec3 middle = hand.add(side.scale(reach * 0.55)).add(0, 0.15 - HAND, 0);
                double wide = reach * Math.min(1, (t - hits) / 3);
                Vec3 a = middle.subtract(side.scale(wide)), b = middle.add(side.scale(wide));
                c.quad(Layer.ALPHA, Cell.WHITE, a, b, b.add(0, 5 * left, 0), a.add(0, 5 * left, 0), TEAL, 0.55f * left, TEAL, 0);
                c.quad(Layer.ADD, Cell.WHITE, a, b, b.add(0, 1.6 * left, 0), a.add(0, 1.6 * left, 0), PALE, 0.8f * left, TEAL, 0);
                cut(c, eye, a, b, 0.3 * left + 0.05, left, t);
            }
        }
    }

    /** A cut of the chain once more, by a blade that nobody holds. */
    private static final class Ghost extends Fx {
        private static final int BEFORE = 3;
        final int owner, hits;
        final Vec3 way;
        final double reach;
        final Hit.Way kind;
        Vec3 at;

        Ghost(ZeroLatencyPayload p) {
            super(p.ticks() + 8);
            owner = p.owner();
            hits = p.ticks();
            way = p.b();
            reach = p.size();
            at = p.a();
            Hit.Way[] ways = Hit.Way.values();
            kind = ways[Mth.clamp(p.n(), 0, ways.length - 1)];
        }

        @Override
        void draw(FxCanvas c, Vec3 eye, float t) {
            float since = t - (hits - BEFORE);
            if (since < 0) return;
            Entity entity = level == null ? null : level.getEntity(owner);
            if (entity != null && t < hits) at = entity.getPosition(t - age);
            float swung = Math.min(1, since / BEFORE), left = Mth.clamp(1 - (t - hits) / (life - hits), 0, 1), eased = 1 - (1 - swung) * (1 - swung);
            Vec3 side = new Vec3(-way.z, 0, way.x), up = new Vec3(0, 1, 0);
            // It stands across the view, or one would only see its edge, and hangs through below the middle of it.
            boolean down = kind != Hit.Way.FROM_RIGHT && kind != Hit.Way.FROM_LEFT;
            double lean = down ? 1.25 : 0.42, hand = kind == Hit.Way.FROM_LEFT ? -1 : 1;
            Vec3 start = side.scale(hand * Math.cos(lean)).add(up.scale(Math.sin(lean))), belly = side.scale(hand * Math.sin(lean)).subtract(up.scale(Math.cos(lean)));
            Vec3 middle = at.add(way.scale(reach * 0.62)).add(0, down ? 1.5 : 1.9, 0).subtract(belly.scale(down ? 1.2 : 0.6));
            double r = down ? 2.9 : 2.7;
            crescent(c, middle, belly, start.scale(-1), r - 1.1, r, -1.3, Mth.lerp(eased, -1.3, 1.3), left);
            // The point of the blade that nobody holds.
            if (t < hits) {
                double now = Mth.lerp(eased, -1.3, 1.3);
                c.sprite(Layer.ADD, Cell.STAR, middle.add(belly.scale(Math.cos(now) * r)).subtract(start.scale(Math.sin(now) * r)), 0.6, t * 0.3, PALE, 0.9f);
            }
        }
    }

    // --- the edge of the screen -----------------------------------------------------------------

    /** For whoever stopped the time, the world is dark and teal at its edges. */
    private static void edges(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Field field = mc.player == null ? null : FIELDS.get(mc.player.getId());
        if (field == null) return;
        float age = field.age + event.getPartialTick().getGameTimeDeltaPartialTick(false), strength = Math.min(1, age / 5) * 0.75f;
        if (field.closedAt >= 0) strength += 0.25f * Mth.clamp((age - field.closedAt) / field.closing, 0, 1);
        int w = event.getGuiGraphics().guiWidth(), h = event.getGuiGraphics().guiHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        // As vanilla's own: it takes away what is given here. Mostly red, so that teal is left.
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        event.getGuiGraphics().setColor(strength, strength * 0.45f, strength * 0.42f, 1);
        event.getGuiGraphics().blit(VIGNETTE, 0, 0, -90, 0, 0, w, h, w, h);
        event.getGuiGraphics().setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
