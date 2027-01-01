package com.killclaude.combat.melee.kit.client;

import com.killclaude.KcIds;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Palette;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the effects of the Uncommon melee weapons ({@code kit/UncommonFx}): flat animated pixel art tinted with the weapon's three colours.
 * The places, sizes and timing are those of {@link MeleeFxClient}. A frame is {@link #begin}, any number of {@link #draw}, {@link #end}.
 * Rubble and the drawings that lie flat already are left to the usual renderer.
 */
final class UncommonFxClient {
    private UncommonFxClient() {}

    /** The order of {@code art/fx/uncommon_atlas.py}. */
    private enum Sprite { ARC90, ARC140, ARC180, ARC360, HEAVY90, HEAVY140, HEAVY180, HEAVY360, RING, MOTE, STAR, CHEVRON, LINE, SPIKE, PILLAR, CRACK, BEAM, LINKS, CORD, HOOK, HAND }

    private static final int FRAMES = 8, ROWS = Sprite.values().length * 3;
    private static final Vec3 Y = Voxels.Y;
    private static final ResourceLocation TEXTURE = KcIds.id("textures/fx/uncommon.png");
    private static final RenderType TYPE = RenderType.create("killclaude_uncommon_fx", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536,
            false, false, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    private static final ByteBufferBuilder MEMORY = new ByteBufferBuilder(1 << 16);

    private static BufferBuilder buffer;
    private static Vec3 eye, right, up;
    private static boolean ownEyes;

    static void begin(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
        ownEyes = !camera.isDetached();
        buffer = new BufferBuilder(MEMORY, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void end() {
        MeshData mesh = buffer.build();
        if (mesh == null) return;
        RenderSystem.depthMask(true);
        TYPE.draw(mesh);
    }

    /** @return false for what the usual renderer is to draw */
    static boolean draw(Voxels v, MeleeFxPayload p, Vec3 a, float t, float alpha, float partial, float worldTime) {
        int frame = Mth.clamp((int) (t * FRAMES / p.ticks()), 0, FRAMES - 1);
        // Out in steps, as the rest are.
        alpha = (float) Math.ceil(alpha * 4) / 4;
        switch (p.shape()) {
            case SLASH -> slash(p, a, frame, alpha);
            case THRUST -> thrust(p, t, alpha);
            case RING -> {
                float part = Mth.clamp(t / p.ticks(), 0, 1);
                double r = p.size() * (1 - (1 - part) * (1 - part)) / 0.94;
                flat(Sprite.RING, frame, p.a().add(0, 0.12, 0), new Vec3(r, 0, 0), new Vec3(0, 0, r), p.palette(), alpha);
            }
            case BURST -> burst(p, t, frame, alpha);
            case PILLAR -> pillar(p, t, frame, alpha);
            case SPIKES -> spikes(p, t, alpha);
            case CRACK -> crack(p, t, alpha);
            case BEAM -> {
                double half = p.size() * 1.6 * (((int) (t / 2)) % 2 == 0 ? 1 : 0.82);
                strip(Sprite.BEAM, (int) t % FRAMES, p.a(), p.b(), half, 1, p.palette(), alpha);
            }
            case LINKS -> {
                strip(Sprite.LINKS, 0, p.a(), p.b(), 0.12, 0.55, p.palette(), alpha);
                mote(p.b(), 0.17, 0, p.palette().core, alpha);
            }
            case PLANE -> plane(v, p, t, alpha);
            case SPIN -> spin(v, p, Math.min(1, t / Math.max(1, p.ticks() - 1)), partial, worldTime);
            case HAND -> hand(p, t, frame);
            case LASH -> lash(p, a, t, alpha);
            default -> {
                return false;
            }
        }
        return true;
    }

    // --- swings ---------------------------------------------------------------------------------

    private static void slash(MeleeFxPayload p, Vec3 middle, int frame, float alpha) {
        Fx.Way way = Fx.Way.values()[p.variant() & 7];
        boolean heavy = (p.variant() & 8) != 0;
        double arc = way == Fx.Way.ROUND ? 360 : p.variant() >> 4, reach = p.size();
        Vec3 ahead = p.b().normalize();
        Sprite sprite = Sprite.values()[(arc > 250 ? 3 : arc > 160 ? 2 : arc > 115 ? 1 : 0) + (heavy ? 4 : 0)];
        Palette c = p.palette();
        if (way == Fx.Way.DOWN || way == Fx.Way.RISE) {
            // Stood on end, facing the camera, off to the right so that it does not sit on the crosshair.
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 at = middle.add(ahead.scale(reach * 0.5)).add(side.scale(0.5));
            double half = Math.min(2.4, reach * 0.55) * (heavy ? 1.15 : 1);
            boolean down = way == Fx.Way.DOWN;
            // x is the middle of the arc; the head runs towards y.
            Vec3 x = right.scale(half), y = up.scale(down ? -half : half);
            flat(heavy ? Sprite.HEAVY140 : Sprite.ARC140, frame, at, x, y, c, alpha);
        } else if (way == Fx.Way.BOTH) {
            crescent(sprite, frame, middle, ahead, reach, arc, 1, 0.7, c, alpha);
            crescent(sprite, frame, middle, ahead, reach * 0.93, arc, -1, 0.7, c, alpha);
        } else if (way == Fx.Way.ROUND) {
            crescent(sprite, frame, middle, ahead, reach, 360, 1, 0.2, c, alpha);
        } else {
            crescent(sprite, frame, middle, ahead, reach, arc, way == Fx.Way.FROM_RIGHT ? 1 : -1, 0.55, c, alpha);
        }
    }

    /** Flat round the player, falling a little on its way across. @param side 1 from the right hand to the left */
    private static void crescent(Sprite sprite, int frame, Vec3 middle, Vec3 ahead, double reach, double arc, int side, double slope, Palette c, float alpha) {
        double half = reach * 0.95 / 0.94, fall = slope / Math.max(0.6, Math.sin(Math.toRadians(Math.min(180, arc) / 2)));
        Vec3 x = new Vec3(ahead.x, 0, ahead.z).normalize().scale(half);
        Vec3 y = new Vec3(x.z * side, -fall, -x.x * side);
        flat(sprite, frame, middle, x, y, c, alpha);
    }

    private static void thrust(MeleeFxPayload p, float t, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? Voxels.X : Y).normalize(), y = x.cross(dir).normalize();
        Palette c = p.palette();
        double head = length * Math.min(1, t / 2.0);
        double k = Mth.clamp((length - 1) / 4.5, 0.3, 1);
        strip(Sprite.LINE, 0, p.a(), p.a().add(dir.scale(head)), 0.06 * k, 1, c, alpha);
        for (double d = head; d > 0.3; d -= 0.75) {
            double size = (0.26 + 0.36 * d / length) * k;
            Vec3 at = p.a().add(dir.scale(d - size * 0.7));
            flat(Sprite.CHEVRON, 0, at, dir.scale(size), x.scale(size), c, alpha);
            // Nothing stands up: the way ahead stays clear to see.
            part(Sprite.CHEVRON, 0, at.add(y.scale(-size / 2)), dir.scale(size), y.scale(size / 2), 0.5f, 1, c, alpha);
        }
        if (t >= 2 && t < 5.5) {
            double half = 0.5 + 0.3 * k;
            flat(Sprite.STAR, (int) ((t - 2) * 2), p.a().add(dir.scale(length)), right.scale(half), up.scale(half), c, alpha);
        }
    }

    // --- shapes -----------------------------------------------------------------------------------

    private static void burst(MeleeFxPayload p, float t, int frame, float alpha) {
        Palette c = p.palette();
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 31 + p.a().z) ^ p.variant());
        double life = p.ticks();
        for (int i = 0; i < p.variant(); i++) {
            double yaw = random.nextDouble() * Math.PI * 2, rise = random.nextDouble() * 1.1 - 0.2, speed = p.size() * (0.4 + 0.6 * random.nextDouble()) / Math.max(1, life * 0.6);
            double gone = life * 0.6 * (1 - Math.exp(-t / (life * 0.6)));
            Vec3 v = new Vec3(Math.cos(yaw) * Math.cos(rise), Math.sin(rise), Math.sin(yaw) * Math.cos(rise)).scale(speed * gone * 1.5);
            Vec3 at = p.a().add(v).add(0, -0.006 * t * t, 0);
            double half = (1 + random.nextInt(3)) / 32.0 * 2.4;
            mote(at, half, frame, i % 3 == 0 ? c.core : i % 3 == 1 ? c.body : c.edge, alpha);
        }
    }

    private static void pillar(MeleeFxPayload p, float t, int frame, float alpha) {
        Palette c = p.palette();
        double part = t / p.ticks(), height = p.b().y * Math.min(1, t / 3.0), half = p.size() * (part > 0.6 ? 1 - (part - 0.6) * 1.5 : 1) * 1.2;
        Vec3 x = across(p.a()).scale(half);
        for (double y = 0; y < height; y += 1) {
            double tall = Math.min(1, height - y);
            part(Sprite.PILLAR, (int) t % FRAMES, p.a().add(0, y + tall / 2, 0), x, Y.scale(tall / 2), 0, (float) tall, c, alpha);
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + t * 0.2, y = (t * 0.45 + k * 0.7) % Math.max(1, p.b().y);
            mote(p.a().add(Math.cos(a) * (p.size() + 0.3), y, Math.sin(a) * (p.size() + 0.3)), 0.09, frame, k % 2 == 0 ? c.core : c.body, alpha);
        }
    }

    private static void spikes(MeleeFxPayload p, float t, float alpha) {
        int n = Math.max(1, p.variant());
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z * 7));
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 1 : i / (n - 1.0), born = t - i * 0.7;
            double jx = random.nextDouble() * 0.3 - 0.15, jz = random.nextDouble() * 0.3 - 0.15, tallness = 0.75 + random.nextDouble() * 0.45;
            double lean = random.nextDouble() * 0.24 - 0.12;
            if (born <= 0) continue;
            double height = p.size() * tallness * Math.min(1, born / 1.6) * Math.min(1, (p.ticks() - t) / 5.0);
            if (height <= 0) continue;
            Vec3 foot = p.a().lerp(p.b(), f).add(jx, 0, jz);
            Vec3 tip = new Vec3(lean * 3, height, lean * 1.8);
            flat(Sprite.SPIKE, 0, foot.add(tip.scale(0.5)), across(foot).scale(0.28 + p.size() * 0.07), tip.scale(0.5), p.palette(), alpha);
        }
    }

    private static void crack(MeleeFxPayload p, float t, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 13 + p.b().z));
        Vec3 last = p.a().add(0, 0.04, 0);
        double grown = length * Math.min(1, t / 3.0);
        for (double d = 0.5; d <= length && d <= grown; d += 0.5) {
            Vec3 next = p.a().add(dir.scale(d)).add(side.scale(Voxels.snap(random.nextDouble() * 0.6 - 0.3))).add(0, 0.04, 0);
            Vec3 half = next.subtract(last).scale(0.5);
            Vec3 wide = half.cross(Y).normalize().scale(d > length - 0.6 ? 0.18 : 0.3);
            flat(Sprite.CRACK, 0, last.add(half), half, wide, p.palette(), alpha);
            last = next;
        }
    }

    // --- drawings ---------------------------------------------------------------------------------

    /** A standing drawing, flat. */
    private static void plane(Voxels v, MeleeFxPayload p, float t, float alpha) {
        com.killclaude.combat.melee.kit.PixelArt art = MeleeFxClient.art(p.art());
        if (art == null) return;
        Fx.Motion motion = Fx.Motion.values()[p.variant()];
        Vec3 toward = new Vec3(p.b().x, 0, p.b().z);
        Vec3 facing = toward.lengthSqr() < 1e-6 ? Voxels.Z : toward.normalize();
        Vec3 x = new Vec3(-facing.z, 0, facing.x);
        double pixel = p.size() / art.height();
        double sunk = motion == Fx.Motion.RISE ? p.size() * Math.max(0, 1 - t / 7.0) : 0;
        double left = -art.width() * pixel / 2;
        MeleeFxClient.runs(art, p.palette(), (x0, x1, row, rgb) -> {
            double y = (art.height() - row - 1) * pixel - sunk;
            if (y < 0) return;
            Vec3 a = p.a().add(x.scale(left + x0 * pixel)).add(0, y, 0), b = p.a().add(x.scale(left + x1 * pixel)).add(0, y, 0);
            v.sheet(a, b, b.add(0, pixel, 0), a.add(0, pixel, 0), rgb, alpha);
        });
    }

    /** A thrown blade, flat: it turns in eighths, with two fainter ones behind it. */
    private static void spin(Voxels v, MeleeFxPayload p, float part, float partial, float worldTime) {
        com.killclaude.combat.melee.kit.PixelArt art = MeleeFxClient.art(p.art());
        Vec3 way = p.b().subtract(p.a());
        if (art == null || way.lengthSqr() < 1e-6) return;
        Vec3 flat = new Vec3(way.x, 0, way.z);
        Vec3 ahead = flat.lengthSqr() < 1e-6 ? Voxels.Z : flat.normalize();
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x), back = ahead.add(0, 0.8, 0).normalize();
        double pixel = p.size() * 2 / art.height();
        for (int i = 2; i >= 0; i--) {
            Vec3 middle = p.a().lerp(p.b(), Math.max(0, part - i * 0.09));
            double turn = Math.floor((worldTime - i * 0.7) * 3) * Math.PI / 4;
            Vec3 x = side.scale(Math.cos(turn)).add(back.scale(Math.sin(turn))), top = back.scale(Math.cos(turn)).subtract(side.scale(Math.sin(turn)));
            float alpha = i == 0 ? 1 : 0.5f - i * 0.15f;
            double l = -art.width() * pixel / 2, h = art.height() * pixel / 2;
            MeleeFxClient.runs(art, p.palette(), (x0, x1, row, rgb) -> {
                Vec3 a = middle.add(x.scale(l + x0 * pixel)).add(top.scale(h - (row + 1) * pixel)), b = middle.add(x.scale(l + x1 * pixel)).add(top.scale(h - (row + 1) * pixel));
                v.sheet(a, b, b.add(top.scale(pixel)), a.add(top.scale(pixel)), rgb, alpha);
            });
        }
    }

    // --- the hands and the cord -------------------------------------------------------------------

    private static void hand(MeleeFxPayload p, float t, int frame) {
        int bits = p.variant();
        boolean left = (bits >> 11 & 1) != 0, ghost = (bits >> 17 & 1) != 0, fade = (bits >> 18 & 1) != 0;
        double part = Mth.clamp(t / p.ticks(), 0, 1), ease = part * part * (3 - 2 * part);
        float alpha = ghost ? 0.78f : 1;
        if (fade && part > 0.7) alpha *= (float) ((1 - part) / 0.3);
        Vec3 wrist = p.a().lerp(p.b(), ease);
        double half = p.size() / 2;
        Vec3 x = across(wrist).scale(left ? -half : half);
        flat(Sprite.HAND, frame, wrist.add(0, half, 0), x, Y.scale(half), p.palette(), alpha);
    }

    private static void lash(MeleeFxPayload p, Vec3 middle, float t, float alpha) {
        int variant = p.variant();
        Fx.Stroke stroke = Fx.Stroke.values()[variant >> 2 & 3];
        boolean big = (variant & 16) != 0;
        Vec3 toward = p.b().normalize();
        Vec3 flat = new Vec3(toward.x, 0, toward.z);
        Vec3 level = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = new Vec3(-level.z, 0, level.x);
        Vec3 hand = middle.add(side.scale(0.42)).add(level.scale(0.45)).add(0, -0.12, 0);
        LashFx.Stroke s = new LashFx.Stroke(middle, toward, side, hand, p.size(), variant >> 5, stroke);
        Palette c = p.palette();
        int pieces = 20;
        Vec3 last = hand;
        for (int i = 1; i <= pieces; i++) {
            Vec3 next = s.at(i / (double) pieces, t);
            strip(Sprite.CORD, 0, last, next, big ? 0.14 : 0.11, 0.5, c, alpha);
            last = next;
        }
        Vec3 going = last.subtract(s.at(1 - 1.5 / pieces, t));
        Vec3 dir = going.lengthSqr() < 1e-8 ? level : going.normalize();
        Vec3 wide = dir.cross(eye.subtract(last)).normalize();
        double k = big ? 0.4 : 0.3;
        flat(Sprite.HOOK, 0, last.add(dir.scale(k * 0.6)), dir.scale(k), wide.scale(k), c, alpha);
        // Where the tip has just been.
        if (stroke != Fx.Stroke.STRAIGHT && t < 7) {
            for (int i = 1; i <= 10; i++) {
                double before = t - i * 0.28;
                if (before < 1) break;
                mote(s.at(1, before), (big ? 0.22 : 0.16) * (1 - i / 13.0), 0, i < 3 ? c.core : i < 7 ? c.body : c.edge, alpha);
            }
        }
        double when = stroke == Fx.Stroke.STRAIGHT ? 3 : 3.8;
        if (t >= when && t < when + 3.5) {
            double half = big ? 1.0 : 0.7;
            flat(Sprite.STAR, (int) ((t - when) / 3.5 * FRAMES), s.at(1, when + 0.8), right.scale(half), up.scale(half), c, alpha);
        }
    }

    // --- quads ------------------------------------------------------------------------------------

    /** Upright, turned about the vertical to face the camera. */
    private static Vec3 across(Vec3 at) {
        Vec3 to = new Vec3(at.x - eye.x, 0, at.z - eye.z);
        return to.lengthSqr() < 1e-6 ? right : new Vec3(-to.z, 0, to.x).normalize();
    }

    private static void mote(Vec3 at, double half, int frame, int rgb, float alpha) {
        quad(Sprite.MOTE, 0, frame, at, right.scale(half), up.scale(half), 0, 1, 0, 1, rgb, alpha);
    }

    /** A line from {@code a} to {@code b} turned to the camera, the drawing repeated every {@code every} blocks. */
    private static void strip(Sprite sprite, int frame, Vec3 a, Vec3 b, double half, double every, Palette c, float alpha) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 1e-4) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 side = dir.cross(eye.subtract(a.add(b).scale(0.5))).normalize().scale(half);
        for (double d = 0; d < length - 1e-4; d += every) {
            double piece = Math.min(every, length - d);
            Vec3 x = dir.scale(piece / 2), at = a.add(dir.scale(d + piece / 2));
            quad(sprite, 0, frame, at, x, side, 0, (float) (piece / every), 0, 1, c.core, alpha);
            quad(sprite, 1, frame, at, x, side, 0, (float) (piece / every), 0, 1, c.body, alpha);
            quad(sprite, 2, frame, at, x, side, 0, (float) (piece / every), 0, 1, c.edge, alpha);
        }
    }

    private static void flat(Sprite sprite, int frame, Vec3 at, Vec3 x, Vec3 y, Palette c, float alpha) {
        part(sprite, frame, at, x, y, 0, 1, c, alpha);
    }

    /** The whole width of a frame, from {@code from} to {@code to} of the way down it. */
    private static void part(Sprite sprite, int frame, Vec3 at, Vec3 x, Vec3 y, float from, float to, Palette c, float alpha) {
        frame = Mth.clamp(frame, 0, FRAMES - 1);
        quad(sprite, 0, frame, at, x, y, 0, 1, from, to, c.core, alpha);
        quad(sprite, 1, frame, at, x, y, 0, 1, from, to, c.body, alpha);
        quad(sprite, 2, frame, at, x, y, 0, 1, from, to, c.edge, alpha);
    }

    private static void quad(Sprite sprite, int tone, int frame, Vec3 at, Vec3 x, Vec3 y, float left, float wide, float top, float bottom, int rgb, float alpha) {
        // Whatever is close to one's own eyes thins out, so that it can be seen past.
        double near = ownEyes ? 1.9 : 1.2, d = at.distanceTo(eye);
        if (d < near) alpha *= (float) Math.max(0, (d - 0.5) / (near - 0.5));
        if (alpha < 0.09f) return;
        int row = sprite.ordinal() * 3 + tone;
        float u0 = (frame + left) / FRAMES, u1 = (frame + wide) / FRAMES;
        float v0 = (row + top) / ROWS, v1 = (row + bottom) / ROWS;
        int a = (int) (Math.min(1, alpha) * 240);
        vertex(at.subtract(x).subtract(y), u0, v1, rgb, a);
        vertex(at.add(x).subtract(y), u1, v1, rgb, a);
        vertex(at.add(x).add(y), u1, v0, rgb, a);
        vertex(at.subtract(x).add(y), u0, v0, rgb, a);
    }

    private static void vertex(Vec3 p, float u, float v, int rgb, int a) {
        buffer.addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, a);
    }
}
