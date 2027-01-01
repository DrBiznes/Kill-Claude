package com.killclaude.combat.melee.kit.client;

import static com.killclaude.combat.melee.kit.client.Voxels.X;
import static com.killclaude.combat.melee.kit.client.Voxels.Y;
import static com.killclaude.combat.melee.kit.client.Voxels.Z;
import static com.killclaude.combat.melee.kit.client.Voxels.snap;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.melee.kit.UncommonFx;
import com.killclaude.combat.spell.client.FxCanvas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Draws the {@link MeleeFxPayload}s: one short-lived thing for each. Client thread only. */
public final class MeleeFxClient {
    private MeleeFxClient() {}

    private static final int MAX = 220;

    private static final class Live {
        final MeleeFxPayload p;
        /** Where it began, away from its owner, so that it goes along with them. */
        Vec3 offset;
        int age;

        Live(MeleeFxPayload p) {
            this.p = p;
        }
    }

    private static final List<Live> LIVE = new ArrayList<>();
    private static final Voxels V = new Voxels();
    private static ClientLevel level;

    public static void init() {
        MeleeFxPayload.onClient = MeleeFxClient::spawn;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> LIVE.clear());
        NeoForge.EVENT_BUS.addListener(MeleeFxClient::render);
        NeoForge.EVENT_BUS.addListener(MeleeFxClient::gloom);
        LegendaryFxClient.init();
    }

    private static void spawn(MeleeFxPayload p) {
        if (LegendaryFxClient.take(p)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.level != level) {
            level = mc.level;
            LIVE.clear();
        }
        if (LIVE.size() >= MAX) LIVE.removeFirst();
        Live live = new Live(p);
        Entity owner = p.owner() < 0 ? null : level.getEntity(p.owner());
        if (owner != null) live.offset = p.a().subtract(owner.position());
        LIVE.add(live);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            LIVE.clear();
        }
        if (level == null || mc.isPaused()) return;
        LIVE.removeIf(l -> ++l.age >= l.p.ticks());
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || LIVE.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        V.begin(event.getCamera());
        SwipeFx.begin(event.getCamera());
        UncommonFxClient.begin(event.getCamera());
        RareFxClient.begin(event.getCamera());
        for (Live live : LIVE) draw(live, live.age + partial, partial);
        V.end();
        SwipeFx.end();
        UncommonFxClient.end();
        RareFxClient.end();
        RubbleFx.flush();
    }

    private static void draw(Live live, float t, float partial) {
        MeleeFxPayload p = live.p;
        float part = Mth.clamp(t / p.ticks(), 0, 1);
        // Whole for two thirds, then out in steps.
        float alpha = part < 0.62f ? 1 : (1 - part) / 0.38f;
        Vec3 a = p.a();
        Entity owner = p.owner() < 0 ? null : level.getEntity(p.owner());
        if (owner != null && live.offset != null) a = owner.getPosition(partial).add(live.offset);
        if (UncommonFx.isMarked(p)) {
            p = UncommonFx.unmark(p);
            if (UncommonFxClient.draw(V, p, a, t, alpha, partial, level.getGameTime() % 24000 + partial)) return;
        }
        if (!p.art().isEmpty() && p.art().charAt(0) == MeleeFxPayload.RARE) {
            RareFxClient.draw(V, p, a, owner == null ? p.a() : owner.getPosition(partial), t, partial, alpha);
            return;
        }
        switch (p.shape()) {
            case SLASH -> slash(p, a, t, alpha);
            case SWIPE -> SwipeFx.draw(p, a, t);
            case THRUST -> thrust(p, t, alpha);
            case RING -> ring(p, part, alpha);
            case BURST -> burst(p, t, alpha);
            case PILLAR -> pillar(p, t, part, alpha);
            case SPIKES -> spikes(p, t, alpha);
            case CRACK -> crack(p, t, alpha);
            case BOLT -> bolt(p, t, alpha);
            case BEAM -> beam(p, t, alpha);
            case LINKS -> links(p, alpha);
            case ORBIT -> orbit(p, owner == null ? p.a() : owner.getPosition(partial), t, alpha);
            case FLY -> fly(p, part);
            case FLOOR_ART -> floorArt(p, t, alpha);
            case SPRITE -> sprite(p, part, t, alpha);
            case PLANE -> plane(p, t, alpha);
            case STORM -> storm(p, t, part);
            case GLOOM -> {}
            case HAND -> PhantomHand.draw(V, p, t);
            // There one tick before its time is up, and stays: sent in pieces, the next one takes over without a gap.
            case SPIN -> spin(p, Math.min(1, t / Math.max(1, p.ticks() - 1)), partial, 1);
            case CIRCLE -> circle(p, owner == null ? p.a() : owner.getPosition(partial), partial, alpha);
            case LASH -> LashFx.draw(V, p, a, t, alpha);
            case HOVER -> {
                PixelArt drawing = art(p.art());
                if (drawing != null) facing(drawing, p.palette(), a, p.size(), 1);
            }
            case RUBBLE -> RubbleFx.draw(p, t);
            case TREE -> TreeFx.tree(V, p, t);
            case ROOT -> TreeFx.root(V, p, t, alpha);
            case LEAVES -> TreeFx.leaves(V, p, level.getGameTime() % 24000 + partial, t);
        }
    }

    // --- swings ---------------------------------------------------------------------------------

    private static void slash(MeleeFxPayload p, Vec3 middle, float t, float alpha) {
        Fx.Way way = Fx.Way.values()[p.variant() & 7];
        boolean heavy = (p.variant() & 8) != 0;
        double arc = p.variant() >> 4;
        Vec3 ahead = p.b().normalize();
        if (way == Fx.Way.BOTH) {
            crescent(middle, ahead, p.size(), arc, 1, 0.7, heavy, t, p.ticks(), alpha, p.palette());
            crescent(middle, ahead, p.size() * 0.93, arc, -1, 0.7, heavy, t, p.ticks(), alpha, p.palette());
        } else if (way == Fx.Way.DOWN || way == Fx.Way.RISE) {
            upright(middle, ahead, p.size(), way == Fx.Way.DOWN, heavy, t, p.ticks(), alpha, p.palette());
        } else if (way == Fx.Way.ROUND) {
            crescent(middle, ahead, p.size(), 360, 1, 0.2, heavy, t, p.ticks(), alpha, p.palette());
        } else {
            crescent(middle, ahead, p.size(), arc, way == Fx.Way.FROM_RIGHT ? 1 : -1, 0.55, heavy, t, p.ticks(), alpha, p.palette());
        }
    }

    /**
     * Flat stair steps round the player: the head of it sweeps across in three ticks and its tail follows.
     *
     * @param side  1 from the right hand to the left, -1 the other way
     * @param slope how far it falls on the way, in blocks above and below the middle
     */
    private static void crescent(Vec3 middle, Vec3 ahead, double reach, double arc, int side, double slope, boolean heavy, float t, int ticks, float alpha, Palette c) {
        double head = Mth.clamp(t / 2.6, 0, 1), tail = Mth.clamp((t - ticks * 0.45) / (ticks * 0.55), 0, 1);
        int steps = Math.max(4, (int) Math.ceil(arc / 11));
        double wide = heavy ? 1.35 : 0.9;
        for (int i = 0; i < steps; i++) {
            double f0 = i / (double) steps, f1 = (i + 1) / (double) steps, f = (f0 + f1) / 2;
            if (f > head + 0.02 || f < tail - 0.02) continue;
            // Thin at the tail, broad just behind the head, in whole pixels.
            double width = snap(wide * (0.25 + 0.75 * Math.min(1, f * 1.5)) * (f > 0.9 ? 0.6 : 1));
            if (width < 0.0625) continue;
            double outer = snap(reach * 0.95), y = snap(slope * (1 - 2 * f));
            double a0 = Math.toRadians(side * (-arc / 2 + arc * f0)), a1 = Math.toRadians(side * (-arc / 2 + arc * f1));
            Vec3 d0 = ahead.yRot((float) a0), d1 = ahead.yRot((float) a1);
            band(middle.add(0, y, 0), d0, d1, outer - width * 0.25, outer, c.core, alpha);
            band(middle.add(0, y - 0.03, 0), d0, d1, outer - width * 0.75, outer - width * 0.25, c.body, alpha);
            band(middle.add(0, y - 0.06, 0), d0, d1, outer - width, outer - width * 0.75, c.edge, alpha);
            // A standing lip, so that it shows from the side as well.
            Vec3 o0 = middle.add(d0.scale(outer)).add(0, y, 0), o1 = middle.add(d1.scale(outer)).add(0, y, 0);
            double lip = snap(width * 0.34);
            V.sheet(o0.add(0, -lip * 0.5, 0), o1.add(0, -lip * 0.5, 0), o1.add(0, lip * 0.5, 0), o0.add(0, lip * 0.5, 0), c.core, alpha);
            V.sheet(o0.add(0, -lip, 0), o1.add(0, -lip, 0), o1.add(0, -lip * 0.5, 0), o0.add(0, -lip * 0.5, 0), c.body, alpha);
            V.sheet(o0.add(0, -lip - 0.0625, 0), o1.add(0, -lip - 0.0625, 0), o1.add(0, -lip, 0), o0.add(0, -lip, 0), c.edge, alpha);
            if (heavy && i % 3 == 1) {
                double fly = outer + 0.15 + t * 0.09;
                V.cube(middle.add(d0.scale(fly)).add(0, y + (i % 2 == 0 ? 0.2 : -0.1), 0), 0.0625, i % 2 == 0 ? c.core : c.body, alpha);
            }
        }
    }

    private static void band(Vec3 middle, Vec3 d0, Vec3 d1, double inner, double outer, int rgb, float alpha) {
        V.sheet(middle.add(d0.scale(inner)), middle.add(d1.scale(inner)), middle.add(d1.scale(outer)), middle.add(d0.scale(outer)), rgb, alpha);
    }

    /** Over the head and down in front, or up from below. */
    private static void upright(Vec3 middle, Vec3 ahead, double reach, boolean down, boolean heavy, float t, int ticks, float alpha, Palette c) {
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        double head = Mth.clamp(t / 2.6, 0, 1), tail = Mth.clamp((t - ticks * 0.45) / (ticks * 0.55), 0, 1);
        int steps = 12;
        double from = down ? 115 : -45, to = down ? -25 : 105;
        double wide = heavy ? 1.0 : 0.65, half = heavy ? 0.28 : 0.16;
        for (int i = 0; i < steps; i++) {
            double f0 = i / (double) steps, f1 = (i + 1) / (double) steps, f = (f0 + f1) / 2;
            if (f > head + 0.02 || f < tail - 0.02) continue;
            double width = snap(wide * (0.25 + 0.75 * Math.min(1, f * 1.5)));
            double a0 = Math.toRadians(from + (to - from) * f0), a1 = Math.toRadians(from + (to - from) * f1);
            double outer = snap(reach * 0.92);
            Vec3 d0 = ahead.scale(Math.cos(a0)).add(0, Math.sin(a0), 0), d1 = ahead.scale(Math.cos(a1)).add(0, Math.sin(a1), 0);
            // A blade's width, off to the right a little so that it does not sit on the crosshair.
            Vec3 off = side.scale(0.35);
            for (int k = -1; k <= 1; k += 2) {
                Vec3 m = middle.add(off).add(side.scale(half * k));
                band(m, d0, d1, outer - width * 0.3, outer, c.core, alpha);
                band(m, d0, d1, outer - width * 0.75, outer - width * 0.3, c.body, alpha);
                band(m, d0, d1, outer - width, outer - width * 0.75, c.edge, alpha);
            }
            Vec3 o0 = middle.add(off).add(d0.scale(outer)), o1 = middle.add(off).add(d1.scale(outer));
            V.sheet(o0.add(side.scale(-half)), o1.add(side.scale(-half)), o1.add(side.scale(half)), o0.add(side.scale(half)), c.core, alpha);
        }
    }

    private static void thrust(MeleeFxPayload p, float t, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        Palette c = p.palette();
        double head = length * Math.min(1, t / 2.0);
        // A short weapon's is small and slight, a spear's long reach is bold.
        double k = Mth.clamp((length - 1) / 4.5, 0.3, 1);
        V.line(p.a(), p.a().add(dir.scale(head)), 0.1 * k, c.edge, alpha);
        V.line(p.a(), p.a().add(dir.scale(head)), 0.055 * k, c.core, alpha);
        for (double d = head; d > 0.3; d -= 0.75) {
            double size = snap((0.26 + 0.36 * d / length) * k);
            Vec3 tip = p.a().add(dir.scale(d));
            int rgb = d > head - 0.1 ? c.core : d > head - 1.6 ? c.body : c.edge;
            // Nothing stands up: the way ahead stays clear to see.
            for (Vec3 arm : new Vec3[] {x, x.scale(-1), y.scale(-1)}) {
                Vec3 end = tip.add(arm.scale(size)).add(dir.scale(-size * 1.4));
                V.line(tip.add(arm.scale(0.05)), end, 0.1 * k, c.edge, alpha);
                V.line(tip.add(arm.scale(0.05)), end, 0.055 * k, rgb, alpha);
            }
        }
        V.box(p.a().add(dir.scale(head)), x.scale(0.14 * k), y.scale(0.14 * k), dir.scale(0.26 * k), c.core, alpha);
        // Where it strikes, a star of blocks that opens and is gone.
        if (t >= 2 && t < 5.5) {
            Vec3 tip = p.a().add(dir.scale(length));
            double open = 0.2 + (t - 2) * 0.17;
            for (Vec3 arm : new Vec3[] {x, x.scale(-1), y, y.scale(-1)}) {
                V.cube(tip.add(arm.scale(open)), 0.11, c.core, alpha);
                V.cube(tip.add(arm.scale(open * 1.7)), 0.07, c.body, alpha);
            }
        }
    }

    // --- shapes -----------------------------------------------------------------------------------

    private static void ring(MeleeFxPayload p, float part, float alpha) {
        Palette c = p.palette();
        double r = p.size() * (1 - (1 - part) * (1 - part));
        int n = Math.max(8, (int) (r * Math.PI * 2 / 0.55));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-out.z, 0, out.x);
            double tall = i % 2 == 0 ? 0.19 : 0.09;
            V.box(p.a().add(out.scale(r)).add(0, tall, 0), along.scale(0.2), Y.scale(tall), out.scale(0.09), i % 2 == 0 ? c.body : c.core, alpha);
            if (r > 0.6) V.box(p.a().add(out.scale(r - 0.28)).add(0, 0.05, 0), along.scale(0.18), Y.scale(0.04), out.scale(0.09), c.edge, alpha);
        }
    }

    private static void burst(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 31 + p.a().z) ^ p.variant());
        double life = p.ticks();
        for (int i = 0; i < p.variant(); i++) {
            double yaw = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 1.1 - 0.2, speed = p.size() * (0.4 + 0.6 * random.nextDouble()) / Math.max(1, life * 0.6);
            double gone = life * 0.6 * (1 - Math.exp(-t / (life * 0.6)));
            Vec3 v = new Vec3(Math.cos(yaw) * Math.cos(up), Math.sin(up), Math.sin(yaw) * Math.cos(up)).scale(speed * gone * 1.5);
            Vec3 at = p.a().add(v).add(0, -0.012 * t * t * 0.5, 0);
            double half = (1 + random.nextInt(3)) / 32.0 * (1 - 0.4 * t / life);
            V.cube(new Vec3(snap(at.x), snap(at.y), snap(at.z)), Math.max(1 / 32.0, half * 1.5), i % 3 == 0 ? c.core : i % 3 == 1 ? c.body : c.edge, alpha);
        }
    }

    private static void pillar(MeleeFxPayload p, float t, float part, float alpha) {
        Palette c = p.palette();
        double height = p.b().y * Math.min(1, t / 3.0), half = p.size() * (part > 0.6f ? 1 - (part - 0.6) * 1.5 : 1);
        int i = 0;
        for (double y = 0; y < height; y += 0.5, i++) {
            double w = snap(half * (i % 2 == 0 ? 1 : 0.72));
            double tall = Math.min(0.5, height - y);
            V.box(p.a().add(0, y + tall / 2, 0), X.scale(w), Y.scale(tall / 2), Z.scale(w), i % 2 == 0 ? c.body : c.edge, alpha * 0.66f);
            V.box(p.a().add(0, y + tall / 2, 0), X.scale(w * 0.45), Y.scale(tall / 2), Z.scale(w * 0.45), c.core, alpha);
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + t * 0.2, y = (t * 0.45 + k * 0.7) % Math.max(1, p.b().y);
            V.cube(p.a().add(Math.cos(a) * (half + 0.3), y, Math.sin(a) * (half + 0.3)), 0.07, k % 2 == 0 ? c.core : c.body, alpha);
        }
    }

    private static void spikes(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        int n = Math.max(1, p.variant());
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z * 7));
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 1 : i / (n - 1.0);
            double born = t - i * 0.7;
            double jx = random.nextDouble() * 0.3 - 0.15, jz = random.nextDouble() * 0.3 - 0.15, tallness = 0.75 + random.nextDouble() * 0.45;
            double lean = random.nextDouble() * 0.24 - 0.12;
            if (born <= 0) continue;
            double rise = Math.min(1, born / 1.6) * Math.min(1, (p.ticks() - t) / 5.0);
            double height = p.size() * tallness * rise;
            Vec3 foot = p.a().lerp(p.b(), f).add(jx, 0, jz);
            double w = 0.26 + p.size() * 0.07;
            for (int s = 0; s < 4; s++) {
                double tall = height / 4, half = snap(w * (1 - s * 0.23));
                V.box(foot.add(lean * s, tall * (s + 0.5), lean * s * 0.6), X.scale(half), Y.scale(tall / 2 + 0.01), Z.scale(half), s == 3 ? c.core : s == 2 ? c.body : c.edge, alpha);
            }
        }
    }

    private static void crack(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 13 + p.b().z));
        Vec3 last = p.a().add(0, 0.04, 0);
        double grown = length * Math.min(1, t / 3.0);
        for (double d = 0.5; d <= length; d += 0.5) {
            Vec3 next = p.a().add(dir.scale(d)).add(side.scale(snap(random.nextDouble() * 0.6 - 0.3))).add(0, 0.04, 0);
            if (d > grown) break;
            Vec3 across = next.subtract(last).cross(Y).normalize();
            double wide = d > length - 0.6 ? 0.0625 : 0.125;
            V.sheet(last.add(across.scale(wide * 2)), next.add(across.scale(wide * 2)), next.subtract(across.scale(wide * 2)), last.subtract(across.scale(wide * 2)), c.edge, alpha);
            V.sheet(last.add(across.scale(wide)).add(0, 0.015, 0), next.add(across.scale(wide)).add(0, 0.015, 0), next.subtract(across.scale(wide)).add(0, 0.015, 0),
                    last.subtract(across.scale(wide)).add(0, 0.015, 0), c.body, alpha);
            if (((int) (d * 2)) % 3 == 0) V.cube(next.add(0, 0.1, 0), 0.08, c.core, alpha);
            last = next;
        }
    }

    private static FxCanvas.Palette canvas(Palette c) {
        return new FxCanvas.Palette(c.core, c.body, c.edge, FxCanvas.Cell.RUNE_LIGHT);
    }

    private static void bolt(MeleeFxPayload p, float t, float alpha) {
        V.canvas.lightning(p.a(), p.b(), p.size(), Double.doubleToLongBits(p.a().x + p.b().z) + (long) (t / 2), 2, canvas(p.palette()), alpha);
    }

    private static void beam(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        double half = p.size() * (((int) (t / 2)) % 2 == 0 ? 1 : 0.82);
        V.line(p.a(), p.b(), half, c.edge, alpha * 0.5f);
        V.line(p.a(), p.b(), half * 0.66, c.body, alpha);
        V.line(p.a(), p.b(), half * 0.3, c.core, alpha);
        Vec3 way = p.b().subtract(p.a());
        for (int i = 0; i < way.length(); i++) {
            double d = (i + t * 0.6) % way.length();
            V.cube(p.a().add(way.normalize().scale(d)).add(0, (i % 2 == 0 ? 1 : -1) * half * 1.2, 0), 0.07, c.core, alpha);
        }
    }

    private static void links(MeleeFxPayload p, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        int n = Math.max(1, (int) (length / 0.26));
        for (int i = 0; i <= n; i++) {
            Vec3 at = p.a().add(way.scale(i / (double) n));
            boolean flat = i % 2 == 0;
            V.box(at, (flat ? x : y).scale(0.1), (flat ? y : x).scale(0.04), dir.scale(0.15), flat ? p.palette().body : p.palette().edge, alpha);
        }
        V.cube(p.b(), 0.14, p.palette().core, alpha);
    }

    private static void orbit(MeleeFxPayload p, Vec3 foot, float t, float alpha) {
        Palette c = p.palette();
        int n = Math.max(1, p.variant());
        Vec3 middle = foot.add(p.b());
        PixelArt art = art(p.art());
        if (art != null) {
            // Goes by the world's clock, so that one sent again every tick keeps turning.
            double turn = (level.getGameTime() % 100000 + t - (int) t) * 0.22;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + turn;
                facing(art, c, middle.add(Math.cos(a) * p.size(), 0.25 * Math.sin(a * 2), Math.sin(a) * p.size()), 0.22, alpha);
            }
            return;
        }
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + t * 0.22;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-out.z, 0, out.x);
            Vec3 at = middle.add(out.scale(p.size()));
            V.box(at, along.scale(0.2), Y.scale(0.07), out.scale(0.07), c.body, alpha);
            V.box(at.add(along.scale(0.22)), along.scale(0.07), Y.scale(0.04), out.scale(0.04), c.core, alpha);
            V.cube(middle.add(new Vec3(Math.cos(a - 0.35), 0, Math.sin(a - 0.35)).scale(p.size())), 0.05, c.edge, alpha);
        }
    }

    private static void fly(MeleeFxPayload p, float part) {
        Palette c = p.palette();
        Vec3 at = p.a().lerp(p.b(), part);
        PixelArt art = art(p.art());
        for (int i = p.variant() == 0 ? 3 : 0; i >= 1; i--) {
            Vec3 behind = p.a().lerp(p.b(), Math.max(0, part - i * 0.07));
            V.cube(behind, p.size() * (0.55 - i * 0.12), i == 1 ? c.body : c.edge, 1 - i * 0.2f);
        }
        if (art != null) facing(art, p.palette(), at, p.size(), 1);
        else {
            V.cube(at, p.size(), c.body, 1);
            V.cube(at, p.size() * 0.55, c.core, 1);
            V.cube(at.add(0, p.size(), 0), p.size() * 0.4, c.core, 1);
        }
    }

    // --- drawings --------------------------------------------------------------------------------

    static PixelArt art(String name) {
        int colon = name.indexOf(':');
        if (colon < 0) return null;
        MeleeWeapon weapon = MeleeWeapons.get(name.substring(0, colon));
        return weapon == null ? com.killclaude.combat.melee.kit.OldArt.get(name.substring(0, colon), name.substring(colon + 1)) : weapon.art().get(name.substring(colon + 1));
    }

    private static int colour(Palette c, char pixel) {
        return switch (pixel) {
            case 'c' -> c.core;
            case 'b' -> c.body;
            case 'e' -> c.edge;
            case 'k' -> 0x0B0E15;
            case 'w' -> 0xFFFFFF;
            // Plain stone, for what is carved: light and dark.
            case 'g' -> 0x969CA3;
            case 'd' -> 0x454B52;
            default -> -1;
        };
    }

    /** One run of pixels of one colour: from {@code x0} to {@code x1} in pixels, in row {@code y} from the top. */
    interface Run {
        void run(int x0, int x1, int y, int rgb);
    }

    static void runs(PixelArt art, Palette c, Run into) {
        for (int y = 0; y < art.height(); y++) {
            String row = art.rows()[y];
            for (int x = 0; x < row.length(); ) {
                int rgb = colour(c, row.charAt(x)), end = x + 1;
                while (end < row.length() && row.charAt(end) == row.charAt(x)) end++;
                if (rgb >= 0) into.run(x, end, y, rgb);
                x = end;
            }
        }
    }

    private static void facing(PixelArt art, Palette c, Vec3 at, double half, float alpha) {
        double pixel = half * 2 / Math.max(art.width(), art.height());
        Vec3 x = V.left.scale(-1), y = V.up;
        double left = -art.width() * pixel / 2, top = art.height() * pixel / 2;
        runs(art, c, (x0, x1, row, rgb) -> {
            Vec3 a = at.add(x.scale(left + x0 * pixel)).add(y.scale(top - (row + 1) * pixel)), b = at.add(x.scale(left + x1 * pixel)).add(y.scale(top - (row + 1) * pixel));
            V.sheet(a, b, b.add(y.scale(pixel)), a.add(y.scale(pixel)), rgb, alpha);
        });
    }

    private static void sprite(MeleeFxPayload p, float part, float t, float alpha) {
        PixelArt art = art(p.art());
        if (art == null) return;
        double pop = t < 2 ? 0.6 + 0.2 * Math.floor(t * 2) / 2 : 1;
        facing(art, p.palette(), p.a().add(p.b().scale(part)), p.size() * pop, alpha);
    }

    private static void floorArt(MeleeFxPayload p, float t, float alpha) {
        PixelArt art = art(p.art());
        if (art == null) return;
        double half = p.size() * Math.min(1, 0.4 + t * 0.2);
        double pixel = half * 2 / Math.max(art.width(), art.height());
        double turn = Math.toRadians(Math.floor(p.variant() * t / 7.5) * 7.5);
        Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), z = new Vec3(-x.z, 0, x.x);
        Vec3 middle = p.a().add(0, 0.05, 0);
        double left = -art.width() * pixel / 2, top = -art.height() * pixel / 2;
        runs(art, p.palette(), (x0, x1, row, rgb) -> {
            Vec3 a = middle.add(x.scale(left + x0 * pixel)).add(z.scale(top + row * pixel)), b = middle.add(x.scale(left + x1 * pixel)).add(z.scale(top + row * pixel));
            V.sheet(a, b, b.add(z.scale(pixel)), a.add(z.scale(pixel)), rgb, alpha * 0.85f);
        });
    }

    private static void plane(MeleeFxPayload p, float t, float alpha) {
        PixelArt art = art(p.art());
        if (art == null) return;
        Fx.Motion motion = Fx.Motion.values()[p.variant()];
        Vec3 flatFacing = new Vec3(p.b().x, 0, p.b().z);
        Vec3 facing = flatFacing.lengthSqr() < 1e-6 ? Z : flatFacing.normalize();
        Vec3 x = new Vec3(-facing.z, 0, facing.x);
        double pixel = p.size() / art.height();
        Vec3 foot = p.a();
        Vec3 up = Y, out = facing;
        double sunk = 0;
        if (motion == Fx.Motion.FALL) foot = foot.add(0, 14 * Math.max(0, 1 - t / 5.0) * Math.max(0, 1 - t / 5.0), 0);
        if (motion == Fx.Motion.RISE) sunk = p.size() * Math.max(0, 1 - t / 7.0);
        if (motion == Fx.Motion.TOPPLE) {
            double f = Mth.clamp((t - 3) / 5.0, 0, 1);
            double angle = Math.toRadians(-14 + 100 * f * f);
            up = new Vec3(facing.x * Math.sin(angle), Math.cos(angle), facing.z * Math.sin(angle));
            out = up.cross(x).normalize();
        }
        double left = -art.width() * pixel / 2;
        Vec3 base = foot, high = up, deep = out;
        double under = sunk;
        runs(art, p.palette(), (x0, x1, row, rgb) -> {
            double y = (art.height() - row - 0.5) * pixel - under;
            if (y < 0) return;
            V.box(base.add(x.scale(left + (x0 + x1) * pixel / 2)).add(high.scale(y)), x.scale((x1 - x0) * pixel / 2), high.scale(pixel / 2), deep.scale(Math.min(0.14, pixel * 0.7)), rgb, alpha);
        });
    }

    // --- turning drawings --------------------------------------------------------------------------

    /** A drawing about its own middle, {@code x} to its right and {@code up} to its top. */
    private static void standing(PixelArt art, Palette c, Vec3 middle, Vec3 x, Vec3 up, double pixel, float alpha) {
        Vec3 deep = x.cross(up).normalize().scale(Math.min(0.07, pixel * 0.6));
        double left = -art.width() * pixel / 2, top = art.height() * pixel / 2;
        runs(art, c, (x0, x1, row, rgb) -> V.box(middle.add(x.scale(left + (x0 + x1) * pixel / 2)).add(up.scale(top - (row + 0.5) * pixel)),
                x.scale((x1 - x0) * pixel / 2), up.scale(pixel / 2), deep, rgb, alpha));
    }

    private static void spin(MeleeFxPayload p, float part, float partial, float alpha) {
        PixelArt art = art(p.art());
        Vec3 way = p.b().subtract(p.a());
        if (art == null || way.lengthSqr() < 1e-6) return;
        Vec3 flat = new Vec3(way.x, 0, way.z);
        Vec3 ahead = flat.lengthSqr() < 1e-6 ? Z : flat.normalize();
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x), back = ahead.add(0, 0.8, 0).normalize();
        float now = level.getGameTime() % 24000 + partial;
        double pixel = p.size() * 2 / art.height();
        // Itself, and two fainter ones behind it.
        for (int i = 2; i >= 0; i--) {
            double at = Math.max(0, part - i * 0.09);
            double turn = Math.floor((now - i * 0.7) * 3) * Math.PI / 4;
            Vec3 x = side.scale(Math.cos(turn)).add(back.scale(Math.sin(turn))), up = back.scale(Math.cos(turn)).subtract(side.scale(Math.sin(turn)));
            standing(art, p.palette(), p.a().lerp(p.b(), at), x, up, pixel, i == 0 ? 1 : 0.5f - i * 0.15f);
        }
    }

    private static void circle(MeleeFxPayload p, Vec3 foot, float partial, float alpha) {
        PixelArt art = art(p.art());
        if (art == null) return;
        Palette c = p.palette();
        int n = Math.max(1, p.variant() & 255);
        double tall = (p.variant() >> 8) / 16.0, pixel = tall / art.height();
        float now = level.getGameTime() % 24000 + partial;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + now * 0.2;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-out.z, 0, out.x);
            Vec3 at = foot.add(p.b()).add(out.scale(p.size())).add(0, (i % 2 == 0 ? 0.14 : -0.14), 0);
            // Point first, the way it goes: leaned well over, flat side to whoever stands in the middle.
            Vec3 up = Y.scale(Math.cos(0.9)).add(along.scale(Math.sin(0.9)));
            Vec3 x = along.scale(Math.cos(0.9)).subtract(Y.scale(Math.sin(0.9)));
            standing(art, c, at, x, up, pixel, 1);
            // Where it has been: a trail of square drops that fall.
            for (int k = 1; k <= 4; k++) {
                double b = a - k * 0.11;
                double fall = ((now * 0.09 + k * 0.31 + i * 0.57) % 1) * 0.5;
                V.cube(foot.add(p.b()).add(Math.cos(b) * p.size(), -0.15 - fall * k * 0.3, Math.sin(b) * p.size()), 0.075 - k * 0.012, k < 3 ? c.body : c.edge, 1);
            }
        }
    }

    // --- the whole arena ---------------------------------------------------------------------------

    private static void storm(MeleeFxPayload p, float t, float part) {
        Palette c = p.palette();
        float alpha = Math.min(1, Math.min(t / 6f, (p.ticks() - t) / 10f));
        double r = p.size();
        int n = (int) Mth.clamp(r * r * 0.9, 20, 150);
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z));
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r, offset = random.nextDouble() * 20, speed = 0.55 + random.nextDouble() * 0.35;
            double cycle = (t * speed + offset) % 10;
            Vec3 ground = p.a().add(Math.cos(a) * d, 0, Math.sin(a) * d);
            double y = 9 - cycle * 1.15;
            if (y > 0) {
                Vec3 head = ground.add(0, y, 0);
                V.line(head, head.add(0, 0.75, 0), 0.035, c.body, alpha);
                V.cube(head, 0.06, c.core, alpha);
            } else {
                double open = -y * 0.4;
                for (int k = 0; k < 4; k++) {
                    Vec3 side = new Vec3(k < 2 ? (k * 2 - 1) : 0, 0, k < 2 ? 0 : (k * 2 - 5));
                    V.cube(ground.add(side.scale(0.1 + open)).add(0, 0.1, 0), 0.045, c.edge, alpha);
                }
            }
        }
    }

    private static void gloom(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float strength = 0;
        Palette palette = null;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Live live : LIVE) {
            if (live.p.shape() != MeleeFxPayload.Shape.GLOOM || mc.player.position().distanceTo(live.p.a()) > live.p.size()) continue;
            float t = live.age + partial, s = Math.min(1, Math.min(t / 5f, (live.p.ticks() - t) / 8f));
            if (s > strength) {
                strength = s;
                palette = live.p.palette();
            }
        }
        if (palette == null) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), steps = 3, band = Math.max(3, h / 40);
        for (int i = 0; i < steps; i++) {
            int a = (int) (Math.ceil(strength * 4) / 4 * (95 - i * 30));
            if (a <= 0) continue;
            int argb = a << 24 | palette.edge, o = i * band;
            g.fill(o, o, w - o, o + band, argb);
            g.fill(o, h - o - band, w - o, h - o, argb);
            g.fill(o, o + band, o + band, h - o - band, argb);
            g.fill(w - o - band, o + band, w - o, h - o - band, argb);
        }
    }
}
