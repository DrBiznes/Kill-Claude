package com.killclaude.combat.spell.client;

import com.killclaude.KcIds;
import com.killclaude.net.SpellFxPayload.School;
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
 * What spell effects draw with: textured quads in world space, unlit, in three layers painted in this
 * order. Item effects draw with it too ({@code items/fx/client}). SOLID writes depth (ice, rock). ALPHA covers what is behind it, so colour survives a bright
 * wall or sky. ADD is light on top. A frame is {@link #begin}, any number of shapes, {@link #end}.
 * Everything has about 16 pixels to a block, like the rest of the game: see {@link Cut}.
 */
public final class FxCanvas {
    public enum Layer { SOLID, ALPHA, ADD }

    /** The cells of textures/fx/spell.png, in the order art/fx/spell_atlas.py draws them. */
    public enum Cell {
        GLOW, WAVE, RUNE_SHOCK, RUNE_FIRE, RUNE_FROST, RUNE_VOID, FLAME0, FLAME1, FLAME2, FLAME3, STAR, SMOKE, SWIRL, CRACKS, BEAM,
        WHITE, ICE, ROCK, RUNE_LIGHT;

        /** Soft shapes that turn into a plain square when they are only a few pixels wide. */
        private boolean square() {
            return switch (this) {
                case GLOW, STAR, SMOKE, BEAM, FLAME0, FLAME1, FLAME2, FLAME3 -> true;
                default -> false;
            };
        }

        private boolean rune() {
            return this == RUNE_SHOCK || this == RUNE_FIRE || this == RUNE_FROST || this == RUNE_VOID || this == RUNE_LIGHT;
        }

        static Cell flame(int frame) {
            return values()[FLAME0.ordinal() + (frame & 3)];
        }
    }

    /** The sheet holds every cell at four sizes. This picks the one with 16 pixels to a block, or the nearest below it. */
    private enum Cut {
        LARGE(64, 0, 0), MIDDLE(32, 256, 0), SMALL(16, 256, 160), TINY(8, 256, 240);

        final int size, left, top;

        Cut(int size, int left, int top) {
            this.size = size;
            this.left = left;
            this.top = top;
        }

        static Cut of(double blocks) {
            for (Cut cut : values()) if (blocks * 16 >= cut.size * 0.75) return cut;
            return TINY;
        }

        // A little in from the edge, so neighbours never bleed in.
        float u(Cell cell, int side) {
            return (left + (cell.ordinal() % 4 + side) * size + (side == 0 ? 0.05f : -0.05f)) / 384f;
        }

        float v(Cell cell, int side) {
            return (top + (cell.ordinal() / 4 + side) * size + (side == 0 ? 0.05f : -0.05f)) / 320f;
        }
    }

    /** Core, body and edge colour of a school. No enemy orange and no parry purple (COMBAT §1). */
    public record Palette(int core, int body, int edge, Cell rune) {
        static Palette of(School school) {
            return switch (school) {
                case SHOCK -> new Palette(0xEBFFFC, 0x2CF5DE, 0x0787A0, Cell.RUNE_SHOCK);
                case FIRE -> new Palette(0xFFF7CC, 0xFFC93A, 0xDE3F1B, Cell.RUNE_FIRE);
                case FROST -> new Palette(0xFFFFFF, 0xA8E6FF, 0x3C86DC, Cell.RUNE_FROST);
                case VOID -> new Palette(0xFFE6F2, 0xFF5CA6, 0x7D0D46, Cell.RUNE_VOID);
                case LIGHT -> new Palette(0xFFFFFF, 0x7DFFEA, 0x11A79C, Cell.RUNE_LIGHT);
                // Sand and stone, well away from the enemies' orange.
                case EARTH -> new Palette(0xFFF6DE, 0xD8C08A, 0x57493A, Cell.RUNE_LIGHT);
                // Green glass, which no other wand and no enemy warning uses.
                case HOP -> new Palette(0xF4FFE0, 0x8CF25A, 0x1F8A3C, Cell.RUNE_LIGHT);
                // Black with a silver rim, never purple.
                case NIGHT -> new Palette(0xF6F8FC, 0xB4BECC, 0x0B0E15, Cell.RUNE_VOID);
            };
        }
    }

    private static final ResourceLocation TEXTURE = KcIds.id("textures/fx/spell.png");
    private static final RenderType[] TYPES = {
            type("solid", RenderStateShard.NO_TRANSPARENCY, true),
            type("alpha", RenderStateShard.TRANSLUCENT_TRANSPARENCY, false),
            type("add", RenderStateShard.LIGHTNING_TRANSPARENCY, false)};
    private static final ByteBufferBuilder[] MEMORY = {new ByteBufferBuilder(1 << 15), new ByteBufferBuilder(1 << 16), new ByteBufferBuilder(1 << 16)};

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard blend, boolean depth) {
        return RenderType.create("killclaude_fx_" + name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                        .setTransparencyState(blend)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(depth ? RenderStateShard.COLOR_DEPTH_WRITE : RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** Effects fade in this many visible steps. */
    private static final int FADES = 6;

    private final BufferBuilder[] builders = new BufferBuilder[3];
    Vec3 eye = Vec3.ZERO;
    Vec3 look = Vec3.ZERO;
    Vec3 up = Vec3.ZERO;
    Vec3 left = Vec3.ZERO;

    public void begin(Camera camera) {
        eye = camera.getPosition();
        look = new Vec3(camera.getLookVector());
        up = new Vec3(camera.getUpVector());
        left = new Vec3(camera.getLeftVector());
        for (int i = 0; i < 3; i++) builders[i] = new BufferBuilder(MEMORY[i], VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    public void end() {
        RenderSystem.depthMask(true); // render types assume it is on; the weather pass can leave it off
        for (int i = 0; i < 3; i++) {
            MeshData mesh = builders[i].build();
            if (mesh != null) TYPES[i].draw(mesh);
        }
    }

    // --- shapes ---------------------------------------------------------------------------------

    private void vertex(Layer layer, Vec3 p, float u, float v, int rgb, float alpha) {
        builders[layer.ordinal()].addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v)
                .setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Math.round(Mth.clamp(alpha, 0f, 1f) * FADES) * 255 / FADES);
    }

    /** a and b along the bottom of the cell, c and d along the top. */
    public void quad(Layer layer, Cell cell, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int bottom, float bottomAlpha, int top, float topAlpha) {
        quad(layer, cell, Math.max(a.distanceTo(b), c.distanceTo(d)), a, b, c, d, bottom, bottomAlpha, top, topAlpha);
    }

    /** {@code blocks} is how wide the drawing ends up, which decides how many pixels it gets. */
    private void quad(Layer layer, Cell cell, double blocks, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int bottom, float bottomAlpha, int top, float topAlpha) {
        if (cell.square() && blocks * 16 < 4.5) cell = Cell.WHITE;
        // A rune circle needs 16 pixels to be one at all, so a small one is finer than the rest.
        Cut cut = Cut.of(cell.rune() ? Math.max(1, blocks) : blocks);
        float u0 = cut.u(cell, 0), u1 = cut.u(cell, 1), v0 = cut.v(cell, 0), v1 = cut.v(cell, 1);
        vertex(layer, a, u0, v1, bottom, bottomAlpha);
        vertex(layer, b, u1, v1, bottom, bottomAlpha);
        vertex(layer, c, u1, v0, top, topAlpha);
        vertex(layer, d, u0, v0, top, topAlpha);
    }

    /** Half a width, rounded to whole pixels; never less than one pixel across. */
    static double pixels(double half) {
        return Math.max(1, Math.round(half * 32)) / 32.0;
    }

    /** A square lying in the plane of two unit vectors. {@code half} is half its width. */
    public void plane(Layer layer, Cell cell, Vec3 at, Vec3 x, Vec3 y, double half, double turn, int rgb, float alpha) {
        if (alpha <= 0.004f) return;
        double c = Math.cos(turn) * half, s = Math.sin(turn) * half;
        Vec3 px = x.scale(c).add(y.scale(s));
        Vec3 py = y.scale(c).subtract(x.scale(s));
        quad(layer, cell, at.subtract(px).subtract(py), at.add(px).subtract(py), at.add(px).add(py), at.subtract(px).add(py), rgb, alpha, rgb, alpha);
    }

    /** Faces the camera. */
    public void sprite(Layer layer, Cell cell, Vec3 at, double half, double turn, int rgb, float alpha) {
        plane(layer, cell, at, left.scale(-1), up, half, turn, rgb, alpha);
    }

    /** Lies on the floor. */
    public void floor(Layer layer, Cell cell, Vec3 at, double half, double turn, int rgb, float alpha) {
        plane(layer, cell, at, new Vec3(1, 0, 0), new Vec3(0, 0, 1), half, turn, rgb, alpha);
    }

    /** A strip from a to b that turns to face the camera. */
    public void strip(Layer layer, Cell cell, Vec3 a, Vec3 b, double halfA, double halfB, int rgbA, float alphaA, int rgbB, float alphaB) {
        Vec3 dir = b.subtract(a);
        Vec3 side = dir.cross(a.add(b).scale(0.5).subtract(eye));
        if (side.lengthSqr() < 1e-8) return;
        side = side.normalize();
        quad(layer, cell, a.subtract(side.scale(halfA)), a.add(side.scale(halfA)), b.add(side.scale(halfB)), b.subtract(side.scale(halfB)), rgbA, alphaA, rgbB, alphaB);
    }

    /** A plain sphere that writes depth, so that whatever goes round it goes behind it. */
    public void ball(Vec3 at, double r, int rgb) {
        int rows = 8, cols = 14;
        for (int i = 0; i < rows; i++) {
            double a0 = Math.PI * i / rows - Math.PI / 2, a1 = Math.PI * (i + 1) / rows - Math.PI / 2;
            for (int j = 0; j < cols; j++) {
                double b0 = Math.PI * 2 * j / cols, b1 = Math.PI * 2 * (j + 1) / cols;
                quad(Layer.SOLID, Cell.WHITE, on(at, r, a0, b0), on(at, r, a0, b1), on(at, r, a1, b1), on(at, r, a1, b0), rgb, 1, rgb, 1);
            }
        }
    }

    private static Vec3 on(Vec3 at, double r, double a, double b) {
        return at.add(Math.cos(a) * Math.cos(b) * r, Math.sin(a) * r, Math.cos(a) * Math.sin(b) * r);
    }

    /** A soft light with a coloured body, readable on dark and bright backgrounds. */
    public void light(Vec3 at, double half, Palette p, float alpha) {
        sprite(Layer.ALPHA, Cell.GLOW, at, half, 0, p.edge, alpha * 0.55f);
        sprite(Layer.ADD, Cell.GLOW, at, half * 0.8, 0, p.body, alpha * 0.8f);
        sprite(Layer.ADD, Cell.GLOW, at, half * 0.4, 0, p.core, alpha * 0.7f);
    }

    /** A four-sided crystal from its base to its tip. */
    public void crystal(Cell cell, Vec3 base, Vec3 tip, double half, int low, int high) {
        Vec3 axis = tip.subtract(base);
        Vec3 dir = axis.normalize();
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 y = dir.cross(x);
        Vec3 waist = base.add(axis.scale(0.62));
        Vec3[] corner = {x, y, x.scale(-1), y.scale(-1)};
        int mid = mix(low, high, 0.6f);
        for (int i = 0; i < 4; i++) {
            Vec3 a = corner[i].scale(half), b = corner[(i + 1) & 3].scale(half);
            // Two lit sides, two darker ones: enough to read as solid without real light.
            float shade = 0.72f + 0.14f * i % 0.3f;
            quad(Layer.SOLID, cell, base.add(a), base.add(b), waist.add(b.scale(0.8)), waist.add(a.scale(0.8)), dim(low, shade), 1, dim(mid, shade), 1);
            quad(Layer.SOLID, cell, waist.add(a.scale(0.8)), waist.add(b.scale(0.8)), tip, tip, dim(mid, shade), 1, dim(high, Math.min(1, shade + 0.15f)), 1);
        }
    }

    // --- lightning ------------------------------------------------------------------------------

    /** A jagged arc. The same seed gives the same arc; change it every tick or two and it crackles. */
    public void lightning(Vec3 a, Vec3 b, double width, long seed, int branches, Palette p, float alpha) {
        RandomSource random = RandomSource.create(seed * 0x9E3779B97F4A7C15L);
        random.nextLong();
        double length = a.distanceTo(b);
        if (length < 0.05) return;
        int n = Mth.clamp((int) length, 3, 20); // few, long, straight pieces
        Vec3 dir = b.subtract(a).scale(1 / length);
        Vec3 x = dir.cross(Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 y = dir.cross(x);
        double wander = Math.min(1.1, 0.16 + length * 0.045);
        Vec3 last = a;
        double ox = 0, oy = 0;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            double hold = Math.min(1, Math.min(t, 1 - t) * 5); // both ends stay put
            ox = ox * 0.45 + (random.nextDouble() * 2 - 1) * wander;
            oy = oy * 0.45 + (random.nextDouble() * 2 - 1) * wander;
            Vec3 next = a.add(dir.scale(length * t)).add(x.scale(ox * hold)).add(y.scale(oy * hold));
            bolt(last, next, width, p, alpha);
            if (branches > 0 && i > 1 && i < n && random.nextInt(n) < branches * 2) {
                Vec3 off = dir.scale(0.7).add(x.scale(random.nextDouble() * 2 - 1)).add(y.scale(random.nextDouble() * 2 - 1)).normalize();
                double reach = Math.min(3.5, length * 0.25) * (0.5 + random.nextDouble());
                lightning(next, next.add(off.scale(reach)), width * 0.5, random.nextLong(), 0, p, alpha * 0.8f);
            }
            last = next;
        }
    }

    /** A white line of whole pixels with a coloured pixel or more on both sides. */
    private void bolt(Vec3 a, Vec3 b, double w, Palette p, float alpha) {
        double core = pixels(w * 0.6), body = core + pixels(w * 0.6), edge = body + pixels(w * 0.6);
        strip(Layer.ALPHA, Cell.WHITE, a, b, edge, edge, p.edge, alpha * 0.5f, p.edge, alpha * 0.5f);
        strip(Layer.ALPHA, Cell.WHITE, a, b, body, body, p.body, alpha, p.body, alpha);
        strip(Layer.ALPHA, Cell.WHITE, a, b, core, core, p.core, alpha, p.core, alpha);
    }

    // --- colour ---------------------------------------------------------------------------------

    public static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    static int dim(int c, float f) {
        return mix(0, c, f);
    }
}
