package com.killclaude.combat.melee.kit.client;

import static com.killclaude.combat.melee.kit.client.Voxels.X;
import static com.killclaude.combat.melee.kit.client.Voxels.Y;
import static com.killclaude.combat.melee.kit.client.Voxels.Z;

import com.killclaude.KcIds;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what {@link com.killclaude.combat.melee.kit.RareFx} sends: the shapes, timing, reach and colours of {@link MeleeFxClient}, out of
 * flat animated pixel art. A frame is {@link #begin}, any number of {@link #draw}, {@link #end}.
 */
final class RareFxClient {
    private RareFxClient() {}

    /** The rows of {@code textures/fx/rare.png}, in the order of {@code art/fx/rare_atlas.py}. */
    private enum Art { ARC, WIDE, ROUND, STREAK, STAR, SPARK, TUFT, COLUMN, SPIKE, CRACK, BOLT, BEAM, LINK, LANTERN, BLADE, DAISY }

    private static final int FRAMES = 8, TONES = 3;
    private static final ResourceLocation TEXTURE = KcIds.id("textures/fx/rare.png");
    private static final RenderType TYPE = RenderType.create("killclaude_rare_fx", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536,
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
        RenderSystem.depthMask(true); // render types assume it is on; the weather pass can leave it off
        TYPE.draw(mesh);
    }

    /** {@code a} goes along with the owner, {@code foot} is where the owner stands now. */
    static void draw(Voxels v, MeleeFxPayload p, Vec3 a, Vec3 foot, float t, float partial, float alpha) {
        Palette c = p.palette();
        String name = p.art().substring(1);
        switch (p.shape()) {
            case SLASH -> slash(p, a, t, alpha);
            case THRUST -> thrust(p, t, alpha);
            case RING -> ring(p, Mth.clamp(t / p.ticks(), 0, 1), alpha);
            case BURST -> burst(p, t, alpha);
            case PILLAR -> pillar(p, t, alpha);
            case SPIKES -> spikes(p, t, alpha);
            case CRACK -> crack(p, t, alpha);
            case BOLT -> bolt(p.a(), p.b(), Math.max(0.16, p.size() * 3.2), (int) (t / 2), c, alpha);
            case BEAM -> strip(Art.BEAM, p.a(), p.b(), p.size() * 2, (int) (t / 2), c, alpha);
            case LINKS -> links(p, alpha);
            case ORBIT -> orbit(p, foot, t, alpha);
            case STORM -> storm(p, t);
            case PLANE -> plane(v, p, name, t, alpha);
            case SPIN -> spin(v, p, name, Math.min(1, t / Math.max(1, p.ticks() - 1)), partial);
            case CIRCLE -> circle(v, p, name, foot, partial);
            case LASH -> lash(p, a, t, alpha);
            default -> {}
        }
    }

    // --- swings ---------------------------------------------------------------------------------

    private static void slash(MeleeFxPayload p, Vec3 middle, float t, float alpha) {
        Fx.Way way = Fx.Way.values()[p.variant() & 7];
        boolean heavy = (p.variant() & 8) != 0;
        double arc = p.variant() >> 4, reach = p.size() * (heavy ? 1.03 : 0.98);
        int frame = Mth.clamp((int) (t * FRAMES / p.ticks()), 0, FRAMES - 1);
        Palette c = p.palette();
        Vec3 ahead = p.b().normalize();
        Art art = arc > 140 ? Art.WIDE : Art.ARC;
        if (way == Fx.Way.ROUND) {
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            quad(Art.ROUND, frame, middle, side.scale(reach), ahead.scale(reach), false, c, alpha);
            if (heavy) quad(Art.ROUND, Math.max(0, frame - 1), middle.add(0, -0.25, 0), ahead.scale(-reach * 0.88), side.scale(reach * 0.88), false, c, alpha * 0.6f);
        } else if (way == Fx.Way.DOWN || way == Fx.Way.RISE) {
            // Stood on end, off to the right, and turned a little so that it is not edge on from behind.
            boolean down = way == Fx.Way.DOWN;
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            double centre = Math.toRadians(down ? 45 : 30), start = centre + Math.toRadians(down ? 90 : -90);
            for (int k = -1; k <= (heavy ? 1 : -1); k += 2) {
                Vec3 flat = ahead.yRot(k * 0.28f);
                Vec3 top = flat.scale(Math.cos(centre)).add(0, Math.sin(centre), 0), across = flat.scale(Math.cos(start)).add(0, Math.sin(start), 0);
                quad(Art.WIDE, frame, middle.add(side.scale(0.35 - k * 0.12)), across.scale(reach * 0.94), top.scale(reach * 0.94), false, c, k < 0 ? alpha : alpha * 0.7f);
            }
        } else if (way == Fx.Way.BOTH) {
            flatArc(art, frame, middle.add(0, 0.12, 0), ahead, reach, 1, 0.7, c, alpha);
            flatArc(art, frame, middle.add(0, -0.12, 0), ahead, reach * 0.93, -1, 0.7, c, alpha);
        } else {
            int side = way == Fx.Way.FROM_RIGHT ? 1 : -1;
            flatArc(art, frame, middle, ahead, reach, side, 0.55, c, alpha);
            if (heavy) flatArc(art, Math.max(0, frame - 1), middle.add(0, -0.28, 0), ahead, reach * 0.86, side, 0.55, c, alpha * 0.6f);
        }
    }

    /** Lying round the player, falling by {@code slope} above and below the middle on its way across; {@code side} -1 swings the other way. */
    private static void flatArc(Art art, int frame, Vec3 middle, Vec3 ahead, double reach, int side, double slope, Palette c, float alpha) {
        Vec3 x = new Vec3(-ahead.z, 0, ahead.x).scale(reach).add(0, side * slope, 0);
        quad(art, frame, middle, x, ahead.scale(reach), side < 0, c, alpha);
    }

    private static void thrust(MeleeFxPayload p, float t, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? X : Y).normalize(), y = x.cross(dir).normalize();
        double head = length * Math.max(0.15, Math.min(1, t / 2.0)), k = Mth.clamp((length - 1) / 4.5, 0.3, 1);
        int frame = Mth.clamp((int) (t * FRAMES / p.ticks()), 0, FRAMES - 1);
        Vec3 middle = p.a().add(dir.scale(head / 2));
        // Two pieces crossed, so that it shows from behind and from the side alike.
        quad(Art.STREAK, frame, middle, dir.scale(head / 2), x.scale(0.75 * k), false, p.palette(), alpha);
        quad(Art.STREAK, frame, middle, dir.scale(head / 2), y.scale(0.6 * k), false, p.palette(), alpha);
        if (t >= 2 && t < 5.5) billboard(Art.STAR, (int) ((t - 2) * 2), p.a().add(dir.scale(length)), 0.35 + 0.5 * k, p.palette(), alpha);
    }

    // --- shapes -----------------------------------------------------------------------------------

    private static void ring(MeleeFxPayload p, float part, float alpha) {
        double r = p.size() * (1 - (1 - part) * (1 - part));
        int n = Math.max(8, (int) (r * Math.PI * 2 / 0.6));
        int frame = (int) (part * (FRAMES - 1));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            double tall = i % 2 == 0 ? 0.24 : 0.15;
            standee(Art.TUFT, frame, p.a().add(out.scale(r)), tall * 2, 0.3, p.palette(), alpha);
            if (r > 0.6 && i % 3 == 0) billboard(Art.SPARK, (i + frame) % FRAMES, p.a().add(out.scale(r - 0.35)).add(0, 0.12, 0), 0.16, p.palette(), alpha);
        }
    }

    private static void burst(MeleeFxPayload p, float t, float alpha) {
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x * 31 + p.a().z) ^ p.variant());
        double life = p.ticks();
        int frame = Mth.clamp((int) (t * FRAMES / p.ticks()), 0, FRAMES - 1);
        if (p.variant() >= 8 && t < 4) billboard(Art.STAR, (int) (t * 2), p.a(), 0.25 + p.size() * 0.2, p.palette(), alpha);
        for (int i = 0; i < p.variant(); i++) {
            double yaw = random.nextDouble() * Math.PI * 2, climb = random.nextDouble() * 1.1 - 0.2, speed = p.size() * (0.4 + 0.6 * random.nextDouble()) / Math.max(1, life * 0.6);
            double gone = life * 0.6 * (1 - Math.exp(-t / (life * 0.6)));
            Vec3 way = new Vec3(Math.cos(yaw) * Math.cos(climb), Math.sin(climb), Math.sin(yaw) * Math.cos(climb)).scale(speed * gone * 1.5);
            double half = 0.07 + random.nextInt(3) * 0.035;
            billboard(Art.SPARK, Math.min(FRAMES - 1, frame + i % 2), p.a().add(way).add(0, -0.006 * t * t, 0), half, p.palette(), alpha);
        }
    }

    private static void pillar(MeleeFxPayload p, float t, float alpha) {
        double height = p.b().y * Math.min(1, t / 3.0), part = t / p.ticks(), half = p.size() * (part > 0.6 ? 1 - (part - 0.6) * 1.5 : 1);
        for (double y = 0; y < height; y += 1) {
            double tall = Math.min(1, height - y);
            standee(Art.COLUMN, (int) t % FRAMES, p.a().add(0, y, 0), tall, half * 1.7, p.palette(), alpha);
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + t * 0.2, y = (t * 0.45 + k * 0.7) % Math.max(1, p.b().y);
            billboard(Art.SPARK, ((int) t + k) % 6, p.a().add(Math.cos(a) * (half + 0.3), y, Math.sin(a) * (half + 0.3)), 0.14, p.palette(), alpha);
        }
    }

    private static void spikes(MeleeFxPayload p, float t, float alpha) {
        int n = Math.max(1, p.variant());
        RandomSource random = RandomSource.create(Double.doubleToLongBits(p.a().x + p.a().z * 7));
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 1 : i / (n - 1.0), born = t - i * 0.7;
            double jx = random.nextDouble() * 0.3 - 0.15, jz = random.nextDouble() * 0.3 - 0.15, tallness = 0.75 + random.nextDouble() * 0.45;
            if (born <= 0) continue;
            double height = p.size() * tallness * Math.min(1, born / 1.6) * Math.min(1, (p.ticks() - t) / 5.0);
            standee(Art.SPIKE, (int) born % FRAMES, p.a().lerp(p.b(), f).add(jx, 0, jz), height, 0.4 + p.size() * 0.11, p.palette(), alpha);
        }
    }

    private static void crack(MeleeFxPayload p, float t, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        Vec3 dir = way.scale(1 / length), side = new Vec3(-dir.z, 0, dir.x);
        double grown = length * Math.min(1, t / 3.0);
        int i = 0;
        for (double d = 0; d < grown; d += 1, i++) {
            double piece = Math.min(1, grown - d);
            quad(Art.CRACK, i % FRAMES, p.a().add(dir.scale(d + piece / 2)).add(0, 0.05 + i * 0.001, 0), dir.scale(piece / 2), side.scale(0.5), false, p.palette(), alpha);
        }
    }

    private static void bolt(Vec3 a, Vec3 b, double half, int frame, Palette c, float alpha) {
        strip(Art.BOLT, a, b, half, frame * 3, c, alpha);
        billboard(Art.STAR, 2 + frame % 2, b, half * 1.4, c, alpha);
    }

    private static void links(MeleeFxPayload p, float alpha) {
        Vec3 way = p.b().subtract(p.a());
        double length = way.length();
        if (length < 0.1) return;
        int n = Math.max(1, (int) (length / 0.26));
        Vec3 step = way.scale(1.0 / n);
        for (int i = 0; i < n; i++) {
            Vec3 at = p.a().add(step.scale(i + 0.5));
            ribbon(Art.LINK, i % 2, at, step.scale(0.65), 0.14, p.palette(), alpha);
        }
        billboard(Art.SPARK, 0, p.b(), 0.24, p.palette(), alpha);
    }

    private static void orbit(MeleeFxPayload p, Vec3 foot, float t, float alpha) {
        int n = Math.max(1, p.variant());
        Vec3 middle = foot.add(p.b());
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + t * 0.22;
            for (int k = 0; k < 3; k++) {
                double b = a - k * 0.28;
                billboard(Art.SPARK, k * 3, middle.add(Math.cos(b) * p.size(), 0, Math.sin(b) * p.size()), 0.2 - k * 0.04, p.palette(), alpha);
            }
        }
    }

    // --- the whole arena ---------------------------------------------------------------------------

    private static void storm(MeleeFxPayload p, float t) {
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
                ribbon(Art.STREAK, 7, head.add(0, 0.4, 0), new Vec3(0, -0.4, 0), 0.25, p.palette(), alpha);
                billboard(Art.SPARK, i % 4, head, 0.13, p.palette(), alpha);
            } else {
                billboard(Art.STAR, Math.min(FRAMES - 1, 2 + (int) (-y * 2)), ground.add(0, 0.15, 0), 0.25, p.palette(), alpha);
            }
        }
    }

    // --- a weapon's own drawings, flat -------------------------------------------------------------

    /** A drawing about its own middle, {@code x} to its right and {@code high} to its top, with no thickness. Rows under {@code cut} are left out. */
    private static void flat(Voxels v, PixelArt art, Palette c, Vec3 middle, Vec3 x, Vec3 high, double pixel, double cut, float alpha) {
        double left = -art.width() * pixel / 2, top = art.height() * pixel / 2;
        MeleeFxClient.runs(art, c, (x0, x1, row, rgb) -> {
            double y = top - (row + 1) * pixel;
            if (y + top < cut - pixel / 2) return;
            Vec3 a = middle.add(x.scale(left + x0 * pixel)).add(high.scale(y)), b = middle.add(x.scale(left + x1 * pixel)).add(high.scale(y));
            v.sheet(a, b, b.add(high.scale(pixel)), a.add(high.scale(pixel)), rgb, alpha);
        });
    }

    private static void plane(Voxels v, MeleeFxPayload p, String name, float t, float alpha) {
        PixelArt art = MeleeFxClient.art(name);
        if (art == null) return;
        Fx.Motion motion = Fx.Motion.values()[p.variant()];
        Vec3 flatFacing = new Vec3(p.b().x, 0, p.b().z);
        Vec3 facing = flatFacing.lengthSqr() < 1e-6 ? Z : flatFacing.normalize();
        Vec3 x = new Vec3(-facing.z, 0, facing.x), high = Y;
        double pixel = p.size() / art.height(), sunk = 0;
        Vec3 foot = p.a();
        if (motion == Fx.Motion.FALL) foot = foot.add(0, 14 * Math.max(0, 1 - t / 5.0) * Math.max(0, 1 - t / 5.0), 0);
        if (motion == Fx.Motion.RISE) sunk = p.size() * Math.max(0, 1 - t / 7.0);
        if (motion == Fx.Motion.TOPPLE) {
            double f = Mth.clamp((t - 3) / 5.0, 0, 1);
            double angle = Math.toRadians(-14 + 100 * f * f);
            high = new Vec3(facing.x * Math.sin(angle), Math.cos(angle), facing.z * Math.sin(angle));
        }
        flat(v, art, p.palette(), foot.add(high.scale(p.size() / 2 - sunk)), x, high, pixel, sunk, alpha);
        // What comes down from the sky lands in light.
        if (motion == Fx.Motion.FALL && t >= 5 && t < 9) billboard(Art.STAR, (int) ((t - 5) * 2), p.a().add(0, 0.3, 0), p.size() * 0.35, p.palette(), alpha);
    }

    private static void spin(Voxels v, MeleeFxPayload p, String name, float part, float partial) {
        PixelArt art = MeleeFxClient.art(name);
        Vec3 way = p.b().subtract(p.a());
        if (art == null || way.lengthSqr() < 1e-6) return;
        Vec3 level = new Vec3(way.x, 0, way.z);
        Vec3 ahead = level.lengthSqr() < 1e-6 ? Z : level.normalize();
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x), back = ahead.add(0, 0.8, 0).normalize();
        float now = Minecraft.getInstance().level.getGameTime() % 24000 + partial;
        double pixel = p.size() * 2 / art.height();
        // Itself, and two fainter ones behind it.
        for (int i = 2; i >= 0; i--) {
            double at = Math.max(0, part - i * 0.09);
            double turn = Math.floor((now - i * 0.7) * 3) * Math.PI / 4;
            Vec3 x = side.scale(Math.cos(turn)).add(back.scale(Math.sin(turn))), high = back.scale(Math.cos(turn)).subtract(side.scale(Math.sin(turn)));
            flat(v, art, p.palette(), p.a().lerp(p.b(), at), x, high, pixel, 0, i == 0 ? 1 : 0.5f - i * 0.15f);
        }
    }

    private static void circle(Voxels v, MeleeFxPayload p, String name, Vec3 foot, float partial) {
        PixelArt art = MeleeFxClient.art(name);
        if (art == null) return;
        int n = Math.max(1, p.variant() & 255);
        double pixel = (p.variant() >> 8) / 16.0 / art.height();
        float now = Minecraft.getInstance().level.getGameTime() % 24000 + partial;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + now * 0.2;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), along = new Vec3(-out.z, 0, out.x);
            Vec3 at = foot.add(p.b()).add(out.scale(p.size())).add(0, (i % 2 == 0 ? 0.14 : -0.14), 0);
            Vec3 high = Y.scale(Math.cos(0.9)).add(along.scale(Math.sin(0.9)));
            Vec3 x = along.scale(Math.cos(0.9)).subtract(Y.scale(Math.sin(0.9)));
            flat(v, art, p.palette(), at, x, high, pixel, 0, 1);
            for (int k = 1; k <= 4; k++) {
                double b = a - k * 0.11;
                double fall = ((now * 0.09 + k * 0.31 + i * 0.57) % 1) * 0.5;
                billboard(Art.SPARK, k + 2, foot.add(p.b()).add(Math.cos(b) * p.size(), -0.15 - fall * k * 0.3, Math.sin(b) * p.size()), 0.14 - k * 0.018, p.palette(), 1);
            }
        }
    }

    // --- whips --------------------------------------------------------------------------------------

    private static final int PIECES = 22;

    /** The path of {@link LashFx}, strung with drawings. */
    private static void lash(MeleeFxPayload p, Vec3 middle, float t, float alpha) {
        int variant = p.variant();
        Fx.Lash lash = Fx.Lash.values()[variant & 3];
        Fx.Stroke stroke = Fx.Stroke.values()[variant >> 2 & 3];
        boolean big = (variant & 16) != 0;
        double k = big ? 1.3 : 1;
        Vec3 toward = p.b().normalize();
        Vec3 level = new Vec3(toward.x, 0, toward.z);
        level = level.lengthSqr() < 1e-6 ? Z : level.normalize();
        Vec3 side = new Vec3(-level.z, 0, level.x);
        Vec3 hand = middle.add(side.scale(0.42)).add(level.scale(0.45)).add(0, -0.12, 0);
        LashFx.Stroke s = new LashFx.Stroke(middle, toward, side, hand, p.size(), variant >> 5, stroke);
        Palette c = p.palette();
        boolean daisy = lash == Fx.Lash.DAISY;

        Vec3 last = hand;
        for (int i = 1; i <= PIECES; i++) {
            Vec3 next = s.at(i / (double) PIECES, t);
            Vec3 at = last.add(next).scale(0.5);
            // A daisy chain right in front of one's own eyes is left out.
            if (!daisy || !ownEyes || at.distanceTo(eye) >= 2.4) {
                ribbon(Art.LINK, i % 2, at, next.subtract(last).scale(0.68), 0.15 * k, c, alpha);
                if (daisy && i % 4 == 2) billboard(Art.DAISY, (int) (t / 2) % FRAMES, at, 0.26 * k, c, alpha);
            }
            last = next;
        }
        Vec3 going = last.subtract(s.at(1 - 1.5 / PIECES, t));
        Vec3 dir = going.lengthSqr() < 1e-8 ? level : going.normalize();
        if (daisy) ribbon(Art.BLADE, 0, last.add(dir.scale(0.2 * k)), dir.scale(0.52 * k), 0.52 * k, c, alpha);
        else billboard(Art.LANTERN, (int) t % FRAMES, last, 0.4 * k, c, alpha);

        // Where the tip has just been.
        if (stroke != Fx.Stroke.STRAIGHT && t < 7) {
            for (int i = 1; i <= 9; i++) {
                double before = t - i * 0.3;
                if (before < LashFx.SWEEP * 0.4) break;
                billboard(Art.SPARK, Math.min(FRAMES - 1, i), s.at(1, before), (big ? 0.34 : 0.25) * (1 - i / 14.0), c, alpha * (1 - i / 12f));
            }
        }
        double when = stroke == Fx.Stroke.STRAIGHT ? 3 : 3.8;
        if (t >= when && t < when + 3.5) billboard(Art.STAR, (int) ((t - when) * 2), s.at(1, when + 0.8), 0.7 * k, c, alpha);
    }

    // --- pieces -------------------------------------------------------------------------------------

    /** Facing the camera. */
    private static void billboard(Art art, int frame, Vec3 at, double half, Palette c, float alpha) {
        quad(art, frame, at, right.scale(half), up.scale(half), false, c, alpha);
    }

    /** Standing on {@code foot}, turned to the camera about the upright. */
    private static void standee(Art art, int frame, Vec3 foot, double height, double halfWidth, Palette c, float alpha) {
        Vec3 x = new Vec3(right.x, 0, right.z).normalize().scale(halfWidth);
        quad(art, frame, foot.add(0, height / 2, 0), x, new Vec3(0, height / 2, 0), false, c, alpha);
    }

    /** {@code along} is half its length, and the drawing's right; it is turned about that to face the camera. */
    private static void ribbon(Art art, int frame, Vec3 at, Vec3 along, double half, Palette c, float alpha) {
        Vec3 across = eye.subtract(at).cross(along);
        if (across.lengthSqr() < 1e-8) return;
        quad(art, frame, at, along, across.normalize().scale(half), false, c, alpha);
    }

    /** A drawing repeated from {@code a} to {@code b}, a piece about as long as it is wide. */
    private static void strip(Art art, Vec3 a, Vec3 b, double half, int frame, Palette c, float alpha) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 0.05) return;
        int n = Mth.clamp((int) Math.round(length / Math.max(0.5, half * 2)), 1, 64);
        Vec3 step = way.scale(1.0 / n);
        for (int i = 0; i < n; i++) ribbon(art, frame + i, a.add(step.scale(i + 0.5)), step.scale(0.5), half, c, alpha);
    }

    /** One flat piece in the three tones of {@code c}. Close to the camera it thins out, as the blocks do. */
    private static void quad(Art art, int frame, Vec3 at, Vec3 x, Vec3 y, boolean mirrored, Palette c, float alpha) {
        double near = ownEyes ? 1.9 : 1.2, d = at.distanceTo(eye);
        // A great piece centred on the player is all round the camera, not before it: leave that whole.
        if (d < near && x.lengthSqr() < 1) alpha *= (float) Math.max(0, (d - 0.5) / (near - 0.5));
        int a = (int) (Mth.clamp(alpha, 0, 1) * 245);
        if (a < 20) return;
        frame = Math.floorMod(frame, FRAMES);
        float v0 = art.ordinal() / (float) Art.values().length, v1 = (art.ordinal() + 1) / (float) Art.values().length;
        Vec3 p0 = at.subtract(x).subtract(y), p1 = at.add(x).subtract(y), p2 = at.add(x).add(y), p3 = at.subtract(x).add(y);
        int[] tones = {c.core, c.body, c.edge};
        for (int tone = 0; tone < TONES; tone++) {
            float u0 = (tone * FRAMES + frame + (mirrored ? 1 : 0)) / (float) (FRAMES * TONES);
            float u1 = (tone * FRAMES + frame + (mirrored ? 0 : 1)) / (float) (FRAMES * TONES);
            int argb = a << 24 | tones[tone];
            vertex(p0, u0, v1, argb);
            vertex(p1, u1, v1, argb);
            vertex(p2, u1, v0, argb);
            vertex(p3, u0, v0, argb);
        }
    }

    private static void vertex(Vec3 p, float u, float v, int argb) {
        buffer.addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v).setColor(argb);
    }
}
