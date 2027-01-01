package com.killclaude.combat.melee.kit.client;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.combat.melee.kit.OldArt;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.melee.kit.client.LegendarySprites.Row;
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
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Draws what {@link LegendaryFx} sends: each shape of {@link MeleeFxClient}, with its size and timing, as flat animated pixel art
 * ({@link LegendarySprites}). Client thread only.
 */
final class LegendaryFxClient {
    private LegendaryFxClient() {}

    private static final int MAX = 260;
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    private static final int BARK_DARK = 0x3A2412, BARK = 0x5E3D20, BARK_LIGHT = 0x8A6034, HEART = 0xB98C52, LEAF_MID = 0x4E9A3A;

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
    private static ClientLevel level;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> LIVE.clear());
        NeoForge.EVENT_BUS.addListener(LegendaryFxClient::render);
    }

    /** Takes a payload of a Legendary's to draw; false leaves it to {@link MeleeFxClient}. */
    static boolean take(MeleeFxPayload p) {
        if (!p.art().startsWith(LegendaryFx.MARK)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return true;
        if (mc.level != level) {
            level = mc.level;
            LIVE.clear();
        }
        if (LIVE.size() >= MAX) LIVE.removeFirst();
        Live live = new Live(p);
        Entity owner = p.owner() < 0 ? null : level.getEntity(p.owner());
        if (owner != null) live.offset = p.a().subtract(owner.position());
        LIVE.add(live);
        return true;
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
        LegendarySprites.begin(event.getCamera());
        for (Live live : LIVE) draw(live, live.age + partial, partial);
        LegendarySprites.end();
    }

    private static void draw(Live live, float t, float partial) {
        MeleeFxPayload p = live.p;
        float part = Mth.clamp(t / p.ticks(), 0, 1);
        float alpha = part < 0.62f ? 1 : (1 - part) / 0.38f;
        Vec3 a = p.a();
        Entity owner = p.owner() < 0 ? null : level.getEntity(p.owner());
        if (owner != null && live.offset != null) a = owner.getPosition(partial).add(live.offset);
        String art = p.art().substring(LegendaryFx.MARK.length());
        switch (p.shape()) {
            case SLASH -> slash(p, a, t, part, alpha);
            case THRUST -> thrust(p, t, part, alpha);
            case RING -> ring(p, t, part, alpha);
            case BURST -> burst(p, t, part, alpha);
            case PILLAR -> pillar(p, t, part, alpha);
            case SPIKES -> spikes(p, t, alpha);
            case CRACK -> crack(p, t, alpha);
            case BOLT -> bolt(p, t, alpha);
            case BEAM -> beam(p, t, alpha);
            case ORBIT -> orbit(p, art(art), owner == null ? p.a() : owner.getPosition(partial), t, alpha);
            case FLY -> fly(p, art(art), t, part);
            case FLOOR_ART -> floorArt(p, art(art), t, alpha);
            case SPRITE -> sprite(p, art(art), part, t, alpha);
            case PLANE -> plane(p, art(art), t, alpha);
            case STORM -> storm(p, t);
            case HAND -> hand(p, t);
            case TREE -> tree(p, t);
            case ROOT -> root(p, t, alpha);
            case LEAVES -> leaves(p, level.getGameTime() % 24000 + partial);
            default -> {}
        }
    }

    private static int frame(float part) {
        return Mth.clamp((int) (part * LegendarySprites.FRAMES), 0, LegendarySprites.FRAMES - 1);
    }

    private static int loop(float t, double speed) {
        return Math.floorMod((int) Math.floor(t * speed), LegendarySprites.FRAMES);
    }

    private static void quad(Row row, int frame, Vec3 at, Vec3 x, Vec3 y, Palette c, float alpha) {
        LegendarySprites.quad(row, frame, at, x, y, c.core, c.body, c.edge, alpha);
    }

    private static void facing(Row row, int frame, Vec3 at, double half, double turn, Palette c, float alpha) {
        LegendarySprites.facing(row, frame, at, half, turn, c.core, c.body, c.edge, alpha);
    }

    // --- swings ---------------------------------------------------------------------------------

    private static void slash(MeleeFxPayload p, Vec3 middle, float t, float part, float alpha) {
        Fx.Way way = Fx.Way.values()[p.variant() & 7];
        boolean heavy = (p.variant() & 8) != 0;
        double arc = p.variant() >> 4;
        Vec3 ahead = p.b().normalize();
        Palette c = p.palette();
        int frame = frame(part);
        if (way == Fx.Way.DOWN || way == Fx.Way.RISE) {
            // Over the head and down in front, or up from below: two pieces a blade's width apart, a little to the right.
            boolean down = way == Fx.Way.DOWN;
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            double middleAngle = Math.toRadians(down ? 45 : 30), half = heavy ? 0.28 : 0.16;
            double start = middleAngle + (down ? Math.PI / 2 : -Math.PI / 2);
            Vec3 forward = ahead.scale(Math.cos(middleAngle)).add(0, Math.sin(middleAngle), 0);
            Vec3 across = ahead.scale(Math.cos(start)).add(0, Math.sin(start), 0);
            for (int k = -1; k <= 1; k += 2) {
                Vec3 at = middle.add(side.scale(0.35 + half * k));
                LegendarySprites.arc(at, forward, across, p.size() * 0.92, 150, heavy, frame, c.core, c.body, c.edge, alpha);
            }
        } else if (way == Fx.Way.BOTH) {
            flat(middle, ahead, p.size(), arc, 1, 0.7, heavy, frame, t, c, alpha);
            flat(middle, ahead, p.size() * 0.93, arc, -1, 0.7, heavy, frame, t, c, alpha);
        } else if (way == Fx.Way.ROUND) {
            flat(middle, ahead, p.size(), 360, 1, 0.2, heavy, frame, t, c, alpha);
        } else {
            flat(middle, ahead, p.size(), arc, way == Fx.Way.FROM_RIGHT ? 1 : -1, 0.55, heavy, frame, t, c, alpha);
        }
    }

    /** Flat round the player, higher where it begins than where it ends. {@code side} 1 is from the right hand to the left. */
    private static void flat(Vec3 middle, Vec3 ahead, double reach, double arc, int side, double slope, boolean heavy, int frame, float t, Palette c, float alpha) {
        double outer = reach * 0.95;
        Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 across = right.scale(side).add(0, slope / Math.max(1, outer), 0);
        LegendarySprites.arc(middle, ahead, across, outer, arc, heavy, frame, c.core, c.body, c.edge, alpha);
        if (!heavy) return;
        // Chips flung off its edge.
        for (double a = -arc / 2 + 16; a < arc / 2; a += 33) {
            Vec3 d = ahead.yRot((float) Math.toRadians(side * a));
            facing(Row.SPARK, frame, middle.add(d.scale(outer + 0.15 + t * 0.09)).add(0, slope * (-2 * a / Math.max(1, arc)), 0), 0.11, 0, c, alpha);
        }
    }

    private static void thrust(MeleeFxPayload p, float t, float part, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        Palette c = p.palette();
        double k = Mth.clamp((length - 1) / 4.5, 0.3, 1), half = 0.7 * k;
        Vec3 middle = p.a().add(way.scale(0.5)), along = way.scale(0.5);
        quad(Row.THRUST, frame(part), middle, along, x.scale(half), c, alpha);
        // Only downwards, so that the way ahead stays clear to see.
        LegendarySprites.part(Row.THRUST, frame(part), middle, along, y.scale(half), -1, -1, 1, 0, c.core, c.body, c.edge, alpha);
        if (t >= 2 && t < 5.5) facing(Row.POP, frame((t - 2) / 3.5f), p.a().add(way), 0.35 + 0.5 * k, 0, c, alpha);
    }

    // --- shapes -----------------------------------------------------------------------------------

    private static void ring(MeleeFxPayload p, float t, float part, float alpha) {
        Palette c = p.palette();
        double r = p.size() * (1 - (1 - part) * (1 - part));
        int n = Math.max(8, (int) (r * Math.PI * 2 / 0.55));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3 foot = p.a().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            double tall = i % 2 == 0 ? 0.42 : 0.22;
            LegendarySprites.standing(Row.WAVE, (loop(t, 1) + i * 3) % 8, foot, 0.3, tall, c.core, i % 2 == 0 ? c.body : c.core, c.edge, alpha);
        }
    }

    private static void burst(MeleeFxPayload p, float t, float part, float alpha) {
        Palette c = p.palette();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 31 + p.a().z) ^ p.variant());
        double life = p.ticks();
        for (int i = 0; i < p.variant(); i++) {
            double yaw = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 1.1 - 0.2, speed = p.size() * (0.4 + 0.6 * random.nextDouble()) / Math.max(1, life * 0.6);
            double gone = life * 0.6 * (1 - Math.exp(-t / (life * 0.6)));
            Vec3 v = new Vec3(Math.cos(yaw) * Math.cos(up), Math.sin(up), Math.sin(yaw) * Math.cos(up)).scale(speed * gone * 1.5);
            double half = (1 + random.nextInt(3)) / 14.0;
            int own = random.nextInt(3);
            LegendarySprites.facing(Row.SPARK, Math.min(7, frame(part) + own), p.a().add(v).add(0, -0.006 * t * t, 0), half, 0,
                    c.core, i % 3 == 0 ? c.core : c.body, i % 3 == 2 ? c.body : c.edge, alpha);
        }
    }

    private static void pillar(MeleeFxPayload p, float t, float part, float alpha) {
        Palette c = p.palette();
        double height = p.b().y * Math.min(1, t / 3.0), half = p.size() * (part > 0.6f ? 1 - (part - 0.6) * 1.5 : 1);
        double tile = Math.max(1, p.size() * 3);
        for (double y = 0; y < height; y += tile) {
            double tall = Math.min(tile, height - y);
            Vec3 foot = p.a().add(0, y, 0);
            Vec3 side = new Vec3(LegendarySprites.eye.z - foot.z, 0, foot.x - LegendarySprites.eye.x);
            side = side.lengthSqr() < 1e-6 ? X : side.normalize();
            Vec3 middle = foot.add(0, tile / 2, 0);
            LegendarySprites.part(Row.COLUMN, loop(t, 1), middle, side.scale(half * 1.25), Y.scale(tile / 2), -1, -1, 1, tall / tile * 2 - 1,
                    c.core, c.body, c.edge, LegendarySprites.thin(middle, alpha));
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + t * 0.2, y = (t * 0.45 + k * 0.7) % Math.max(1, p.b().y);
            facing(Row.SPARK, 2 + k % 3, p.a().add(Math.cos(a) * (half + 0.3), y, Math.sin(a) * (half + 0.3)), 0.13, 0, c, alpha);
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
            if (born <= 0) continue;
            double height = p.size() * tallness * Math.min(1, born / 1.6) * Math.min(1, (p.ticks() - t) / 5.0);
            if (height <= 0.05) continue;
            LegendarySprites.standing(Row.SPIKE, (loop(t, 0.5) + i) % 8, p.a().lerp(p.b(), f).add(jx, 0, jz), 0.28 + p.size() * 0.08, height,
                    c.core, c.body, c.edge, alpha);
        }
    }

    private static void crack(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
        Vec3 from = p.a().add(0, 0.05, 0);
        LegendarySprites.strip(Row.CRACK, loop(t, 0.5), from, from.add(dir.scale(length * Math.min(1, t / 3.0))), 0.45, 1.6,
                side.lengthSqr() < 1e-6 ? X : side.normalize(), c.core, c.body, c.edge, alpha);
    }

    private static void bolt(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        double half = Math.max(0.16, p.size() * 3);
        int shift = (int) Math.floorMod(Double.doubleToLongBits(p.a().x + p.b().z), 8L);
        LegendarySprites.strip(Row.BOLT, (loop(t, 0.5) + shift) % 8, p.a(), p.b(), half, half * 3.5, null, c.core, c.body, c.edge, alpha);
    }

    private static void beam(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        LegendarySprites.strip(Row.BEAM, loop(t, 1), p.a(), p.b(), p.size() * 1.15, Math.max(1, p.size() * 6), null, c.core, c.body, c.edge, alpha);
    }

    private static void orbit(MeleeFxPayload p, PixelArt art, Vec3 foot, float t, float alpha) {
        Palette c = p.palette();
        int n = Math.max(1, p.variant());
        Vec3 middle = foot.add(p.b());
        double turn = art == null ? t * 0.22 : (level.getGameTime() % 100000 + t - (int) t) * 0.22;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + turn;
            if (art != null) {
                drawing(art, c, middle.add(Math.cos(a) * p.size(), 0.25 * Math.sin(a * 2), Math.sin(a) * p.size()), 0.22, alpha);
                continue;
            }
            for (int k = 0; k < 3; k++) {
                double b = a - k * 0.18;
                facing(Row.SPARK, 1 + k * 2, middle.add(Math.cos(b) * p.size(), 0, Math.sin(b) * p.size()), 0.22, 0, c, alpha);
            }
        }
    }

    private static void fly(MeleeFxPayload p, PixelArt art, float t, float part) {
        Palette c = p.palette();
        for (int i = 3; i >= 1; i--) {
            Vec3 behind = p.a().lerp(p.b(), Math.max(0, part - i * 0.07));
            facing(Row.SPARK, 2 + i, behind, p.size() * (0.75 - i * 0.12), 0, c, 1 - i * 0.2f);
        }
        Vec3 at = p.a().lerp(p.b(), part);
        if (art != null) drawing(art, c, at, p.size(), 1);
        else facing(Row.SPARK, loop(t, 0.5) % 3, at, p.size() * 1.5, 0, c, 1);
    }

    // --- drawings --------------------------------------------------------------------------------

    private static PixelArt art(String name) {
        int colon = name.indexOf(':');
        if (colon < 0) return null;
        MeleeWeapon weapon = MeleeWeapons.get(name.substring(0, colon));
        return weapon == null ? OldArt.get(name.substring(0, colon), name.substring(colon + 1)) : weapon.art().get(name.substring(colon + 1));
    }

    /** A drawing that faces whoever looks, {@code half} from its middle to its side. */
    private static void drawing(PixelArt art, Palette c, Vec3 at, double half, float alpha) {
        LegendarySprites.drawing(art, c.core, c.body, c.edge, at, LegendarySprites.right, LegendarySprites.up, half * 2 / Math.max(art.width(), art.height()), 0, alpha);
    }

    private static void sprite(MeleeFxPayload p, PixelArt art, float part, float t, float alpha) {
        if (art == null) return;
        double pop = t < 2 ? 0.6 + 0.2 * Math.floor(t * 2) / 2 : 1;
        drawing(art, p.palette(), p.a().add(p.b().scale(part)), p.size() * pop, alpha);
    }

    private static void floorArt(MeleeFxPayload p, PixelArt art, float t, float alpha) {
        if (art == null) return;
        double half = p.size() * Math.min(1, 0.4 + t * 0.2);
        double pixel = half * 2 / Math.max(art.width(), art.height());
        double turn = Math.toRadians(Math.floor(p.variant() * t / 7.5) * 7.5);
        Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), down = new Vec3(-x.z, 0, x.x);
        Palette c = p.palette();
        LegendarySprites.drawing(art, c.core, c.body, c.edge, p.a().add(0, 0.05, 0), x, down.scale(-1), pixel, 0, alpha * 0.85f);
    }

    private static void plane(MeleeFxPayload p, PixelArt art, float t, float alpha) {
        if (art == null) return;
        Fx.Motion motion = Fx.Motion.values()[p.variant()];
        Vec3 flatFacing = new Vec3(p.b().x, 0, p.b().z);
        Vec3 facing = flatFacing.lengthSqr() < 1e-6 ? Z : flatFacing.normalize();
        Vec3 x = new Vec3(-facing.z, 0, facing.x);
        double pixel = p.size() / art.height();
        Vec3 foot = p.a(), up = Y;
        double sunk = 0;
        if (motion == Fx.Motion.FALL) foot = foot.add(0, 14 * Math.max(0, 1 - t / 5.0) * Math.max(0, 1 - t / 5.0), 0);
        if (motion == Fx.Motion.RISE) sunk = p.size() * Math.max(0, 1 - t / 7.0);
        if (motion == Fx.Motion.TOPPLE) {
            double f = Mth.clamp((t - 3) / 5.0, 0, 1);
            double angle = Math.toRadians(-14 + 100 * f * f);
            up = new Vec3(facing.x * Math.sin(angle), Math.cos(angle), facing.z * Math.sin(angle));
        }
        Palette c = p.palette();
        LegendarySprites.drawing(art, c.core, c.body, c.edge, foot.add(up.scale(p.size() / 2 - sunk)), x, up, pixel, sunk, alpha);
    }

    // --- the whole arena ---------------------------------------------------------------------------

    private static void storm(MeleeFxPayload p, float t) {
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
                LegendarySprites.standing(Row.DROP, i % 8, ground.add(0, y, 0), 0.45, 0.9, c.core, c.body, c.edge, alpha);
            } else {
                quad(Row.SPLASH, frame((float) (-y / 2.5)), ground.add(0, 0.1, 0), X.scale(0.6), Z.scale(0.6), c, alpha);
            }
        }
    }

    // --- phantom hands -----------------------------------------------------------------------------

    /** The hand's sprite covers 21 of its sixteenths each way, its middle 6.5 up from the wrist. */
    private static void hand(MeleeFxPayload p, float t) {
        int bits = p.variant();
        double yaw = Math.toRadians(bits & 511);
        Fx.Reach reach = Fx.Reach.values()[bits >> 9 & 3];
        boolean left = (bits >> 11 & 1) != 0, clip = (bits >> 16 & 1) != 0, ghost = (bits >> 17 & 1) != 0, fade = (bits >> 18 & 1) != 0;
        double part = Mth.clamp(t / p.ticks(), 0, 1), ease = part * part * (3 - 2 * part);
        int curl = Mth.clamp((int) Math.round(Mth.lerp(ease, bits >> 12 & 3, bits >> 14 & 3)), 0, 3);
        Vec3 up = reach == Fx.Reach.UP ? Y : reach == Fx.Reach.DOWN ? Y.scale(-1) : new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 wrist = p.a().lerp(p.b(), ease);
        double unit = p.size() / 16, half = 10.5 * unit;
        Vec3 middle = wrist.add(up.scale(6.5 * unit));
        // Flat, and turned about its own length to whoever looks; the thumb of a left hand is on the other side.
        Vec3 side = LegendarySprites.across(middle, up);
        if (side.dot(LegendarySprites.right) < 0) side = side.scale(-1);
        if (!left) side = side.scale(-1);
        float alpha = ghost ? 0.78f : 1;
        if (fade && part > 0.7) alpha *= (float) ((1 - part) / 0.3);
        double v0 = -1, v1 = 1;
        if (clip && reach != Fx.Reach.FORWARD) {
            // Whatever is below the higher of the two points is not there yet.
            double cut = (Math.max(p.a().y, p.b().y) - 0.05 - middle.y) / (half * up.y);
            if (up.y > 0) v0 = Math.max(v0, cut);
            else v1 = Math.min(v1, cut);
            if (v0 >= v1) return;
        }
        Palette c = p.palette();
        LegendarySprites.part(Row.values()[Row.HAND0.ordinal() + curl], loop(t, 0.6), middle, side.scale(half), up.scale(half), -1, v0, 1, v1,
                c.core, c.body, c.edge, LegendarySprites.thin(middle, alpha));
    }

    // --- living wood --------------------------------------------------------------------------------

    private static double ease(double f) {
        f = Mth.clamp(f, 0, 1);
        return 1 - (1 - f) * (1 - f);
    }

    private static void tree(MeleeFxPayload p, float t) {
        Palette c = p.palette();
        int total = p.variant() >> 12;
        double age = (p.variant() & 4095) + t;
        Vec3 foot = p.a();
        double height = p.size(), spread = p.b().x;
        RandomSource random = RandomSource.create(Double.doubleToLongBits(foot.x * 17 + foot.z));
        double up = ease(age / 15.0);
        double left = Mth.clamp((total - age) / 16.0, 0, 1);
        double sunk = (1 - left) * (1 - left) * height;
        // It never stands between the eye and what one looks at: ghostly when close, or when looked straight at.
        Vec3 to = new Vec3(foot.x - LegendarySprites.eye.x, 0, foot.z - LegendarySprites.eye.z);
        double far = to.length();
        double straight = far < 0.1 ? 1 : to.normalize().dot(new Vec3(LegendarySprites.look.x, 0, LegendarySprites.look.z).normalize());
        float wood = (float) Math.min(Mth.clamp((far - 3) / 9, 0.3, 1), straight > 0.985 ? 0.5 : straight > 0.965 ? 0.75 : 1);

        // Roots that flare out at the foot.
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7 + random.nextDouble() * 0.5, long_ = 3.4 + random.nextDouble() * 2;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 from = foot.add(out.scale(1.2)).add(0, 0.7 - Math.min(sunk, 1.5), 0);
            Vec3 end = foot.add(out.scale(1.5 + long_ * Math.min(1, age / 14.0))).add(0, 0.15 - Math.min(sunk, 1.5), 0);
            LegendarySprites.stretch(Row.BARK, 0, from, end, 0.55, BARK_LIGHT, BARK, BARK_DARK, wood);
        }
        double trunk = height * 0.64 * up - sunk;
        if (trunk > 0.2) LegendarySprites.standing(Row.TRUNK, 0, foot, 2.2, trunk, BARK_LIGHT, BARK, BARK_DARK, wood);
        // The sap in it.
        for (double y = 2.5; y < trunk; y += 4) {
            Vec3 side = LegendarySprites.across(foot.add(0, y, 0), Y);
            facing(Row.SPARK, loop((float) age, 0.25) % 3, foot.add(0, y, 0).add(side.scale((int) y % 8 == 2 ? 1.1 : -1.1)), 0.4, 0, c, wood);
        }
        int boughs = 7;
        double[][] ends = new double[boughs + 1][];
        for (int i = 0; i < boughs; i++) {
            double a = Math.PI * 2 * i / boughs + random.nextDouble() * 0.4;
            double from = height * (0.40 + 0.2 * random.nextDouble()), reach = spread * (0.62 + 0.38 * random.nextDouble());
            double rise = height * (0.20 + 0.18 * random.nextDouble());
            double grown = ease((age - 7 - i * 0.6) / 13.0);
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 last = foot.add(0, from - sunk, 0);
            for (int s = 1; s <= 4; s++) {
                double f = Math.min(grown, s / 4.0);
                if (f <= (s - 1) / 4.0) break;
                Vec3 at = foot.add(out.scale(reach * f)).add(0, from + rise * Math.sin(f * Math.PI / 2) - sunk, 0);
                LegendarySprites.stretch(Row.BARK, 0, last, at, 0.75 - 0.13 * s, BARK_LIGHT, BARK, BARK_DARK, wood);
                last = at;
            }
            // A vine with a commit of light on it, hanging.
            if (grown >= 1) {
                Vec3 at = foot.add(out.scale(reach * 0.72)).add(0, from + rise * 0.9 - sunk, 0);
                double long_ = 1.2 + i % 3 * 0.7, bob = Math.sin(age * 0.12 + i * 2) * 0.12;
                Vec3 end = at.add(0, -long_ - 0.2 + bob, 0);
                LegendarySprites.stretch(Row.BARK, 0, at, end, 0.08, 0x4E9A3A, 0x2A6B2C, 0x1E4A1F, wood * (float) left);
                facing(Row.SPARK, 1, end, 0.4, 0, c, wood * (float) left);
            }
            ends[i] = new double[] {out.x * reach, from + rise, out.z * reach, 1.0 + 0.45 * random.nextDouble()};
        }
        ends[boughs] = new double[] {0, height * 0.86, 0, 2.0};
        float leaf = wood >= 1 ? 1 : wood + 0.1f;
        for (int i = 0; i < ends.length; i++) {
            double grown = ease((age - 13 - i) / 13.0) * left;
            if (grown <= 0.02) continue;
            double[] e = ends[i];
            cluster(foot.add(e[0], e[1] - sunk * 0.5, e[2]), e[3] * 1.15 * grown, i, c, leaf, age);
            if (i < boughs) cluster(foot.add(e[0] * 0.55, e[1] + 0.8 - sunk * 0.5, e[2] * 0.55), e[3] * 0.85 * grown, i + 3, c, leaf, age);
        }
    }

    private static void cluster(Vec3 at, double k, int seed, Palette c, float alpha, double age) {
        double sway = Math.sin(age * 0.07 + seed) * 0.08;
        LegendarySprites.facing(Row.CLUMP, (loop((float) age, 0.2) + seed) % 8, at.add(sway, 0, -sway), 2.4 * k, 0, c.body, LEAF_MID, c.edge, alpha);
    }

    private static void root(MeleeFxPayload p, float t, float alpha) {
        Palette c = p.palette();
        Vec3 way = p.b().subtract(p.a());
        double length = way.horizontalDistance();
        int grow = Math.max(1, p.variant());
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.b().x * 13 + p.b().z));
        double sink = Mth.clamp((p.ticks() - t) / 6.0, 0, 1);
        if (length > 0.8) {
            Vec3 dir = new Vec3(way.x, 0, way.z).scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
            double head = length * Math.min(1, t / grow);
            double bend = random.nextDouble() * 6;
            Vec3 last = p.a();
            for (double d = 0.7; d < head; d += 0.7) {
                double f = d / length;
                double hump = Math.abs(Math.sin(d * 1.7 + bend)) * 0.3 - (1 - sink) * 0.6;
                Vec3 at = p.a().lerp(p.b(), f).add(side.scale(Math.sin(f * 9 + bend) * 0.45 * Math.sin(f * Math.PI))).add(0, hump + 0.2, 0);
                double half = Math.min(0.42 - 0.24 * f, 0.05 + at.distanceTo(LegendarySprites.eye) * 0.04);
                LegendarySprites.stretch(Row.BARK, 0, last, at, half, BARK_LIGHT, BARK, BARK_DARK, 1);
                if ((int) (d / 0.7) % 3 == 2) facing(Row.SPARK, 2, at.add(0, half + 0.1, 0), 0.16, 0, c, 1);
                last = at;
            }
        }
        double born = t - grow;
        if (born < 0) return;
        double rise = Math.min(1, born / 2.0) * sink, tall = p.size();
        // Sharpened wood: one in the middle and three round it.
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 2 * i / 3 + random.nextDouble();
            Vec3 out = i == 3 ? Vec3.ZERO : new Vec3(Math.cos(a), 0, Math.sin(a));
            double h = tall * (i == 3 ? 1.15 : 0.6 + 0.2 * random.nextDouble()) * rise;
            if (h <= 0.05) continue;
            LegendarySprites.standing(Row.SPIKE, i, p.b().add(out.scale(0.75)), i == 3 ? 0.4 : 0.3, h, HEART, BARK, BARK_DARK, alpha);
        }
    }

    private static void leaves(MeleeFxPayload p, float now) {
        Palette c = p.palette();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z * 3));
        double height = p.b().y, radius = p.size();
        for (int i = 0; i < p.variant(); i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * radius;
            double offset = random.nextDouble() * height, speed = 0.06 + random.nextDouble() * 0.07;
            double y = height - (now * speed + offset) % height;
            double swing = now * 0.09 + i;
            Vec3 at = p.a().add(Math.cos(a) * d + Math.sin(swing) * 0.5, y, Math.sin(a) * d + Math.cos(swing * 0.7) * 0.5);
            int rgb = i % 4 == 0 ? 0xC8F07A : i % 4 == 1 ? c.body : i % 4 == 2 ? LEAF_MID : c.edge;
            LegendarySprites.facing(Row.LEAF, (loop((float) swing, 3) + i) % 8, at, i % 3 == 0 ? 0.17 : 0.12, 0, 0xC8F07A, rgb, c.edge, y < 0.4 ? 0.6f : 1);
        }
    }
}
