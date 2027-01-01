package com.killclaude.camera.client;

import com.killclaude.camera.Films;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One player as small cubes (docs/CAMERA.md §4d), on the way into the next world or put together out of nothing, with all they wear and hold. A
 * cube has a color of the very place it comes from, on the skin or on an item, and begins or ends exactly where that is, in whatever pose: they are
 * drawn once for nobody to see, and the quads of it are read ({@link Quads}). They themselves are drawn up to {@link #line}, and the cubes are what
 * is above.
 */
final class Cubes {
    /** For one cube: where it belongs, from the feet; how big; where its color is on its texture; how it is turned. */
    private static final int X = 0, SIZE = 3, U = 4, TURN = 6, STRIDE = 10;
    /** For one cube: the quad it is of, its texture among {@link #textures}, its tint, and the light it has of its own. */
    private static final int QUAD = 0, TEXTURE = 1, TINT = 2, LIGHT = 3, FACTS = 4;
    /** For one quad: a corner, the way along it, the way down it, and the way out of it. */
    private static final int EDGES = 12;
    /** A cube is two pixels of a skin wide. What is worn and held has finer parts: about so many blocks, and never more than one cube in one place. */
    private static final int PIXELS = 2;
    private static final float FINE = 0.085f, PLACE = 0.07f, SMALLEST = 0.03f, BIGGEST = 0.13f;

    private static final double LEAVES = Films.DISSOLVE_TICKS / 20.0, FLIES = Films.FLIGHT_TICKS / 20.0;
    private static final double GATHERS = 0.45, STACKS = 0.75;
    /** No two cubes of the same height go in the same moment. */
    private static final double UNEVEN = 0.14;
    /** Nearer to the camera than this, one would fill the screen. */
    private static final double NEAR = 0.9;
    /** One click in this many milliseconds, whoever's cubes they are. */
    private static final long CLICK_MILLIS = 70;

    /** By the way a thing is drawn: with which texture. */
    private static final Map<RenderType, Optional<ResourceLocation>> TEXTURES = new HashMap<>();
    private static final Pattern TEXTURE_NAME = Pattern.compile("Optional\\[([a-z0-9_.-]+:[a-z0-9_./-]+)]");
    /** While a player is drawn by us and not by the game. */
    static boolean drawing;
    private static long clickedOut, clickedIn;

    final int entity;
    /** Into the model, or back together. */
    final boolean leaves;
    private final long begin;
    /** Where the cubes go when they leave. */
    private Vec3 target = Vec3.ZERO;
    private boolean intoModel;
    /** Where the player stood when it began. */
    private @Nullable Vec3 base;
    private double rise = 1.2;
    private int lightHere, lightThere;

    private float[] cubes = new float[0], quads = new float[0];
    /** Where on its quad a cube is, along and down, from 0 to 1. */
    private float[] spots = new float[0];
    private int[] facts = new int[0];
    private int count, quadCount, quadsPlanned = -1;
    private final List<ResourceLocation> textures = new ArrayList<>();
    private float low, high = 1.9f;
    private boolean read, ended;

    Cubes(int entity, boolean leaves, long begin) {
        this.entity = entity;
        this.leaves = leaves;
        this.begin = begin;
    }

    static void forget() {
        TEXTURES.clear();
        Pixels.forget();
    }

    private double time() {
        return (Util.getMillis() - begin) / 1000.0;
    }

    boolean begun() {
        return time() >= 0;
    }

    /** The last cube is where it belongs. */
    boolean done() {
        return doneFor() > 50;
    }

    /** How long that has been so, in milliseconds. */
    long doneFor() {
        return Util.getMillis() - begin - (long) ((leaves ? LEAVES + FLIES : GATHERS + STACKS) * 1000);
    }

    /** How high above their feet the body still is, or is again. */
    private double line() {
        double t = time(), part = leaves ? 1 - t / (LEAVES - UNEVEN) : (t - GATHERS) / STACKS;
        return part <= 0 ? low - 1 : part >= 1 ? high + 9 : low + part * (high - low);
    }

    /** How much of the body there is, from 0 to 1. */
    float whole() {
        return (float) Mth.clamp((line() - low) / (high - low), 0, 1);
    }

    // ---- What they are made of ----------------------------------------------------------------------

    /** Once a frame, before anything of it is drawn. Whoever leaves stands still and is read once. Whoever comes may walk, and is read as they are now. */
    void prepare(AbstractClientPlayer player, float partialTick, @Nullable Vec3 intake) {
        if (read || !begun() || player.isSpectator()) return;
        read = true;
        read(player, partialTick);
        if (base != null) return;
        base = player.getPosition(partialTick);
        lightHere = lightThere = LevelRenderer.getLightColor(player.level(), BlockPos.containing(player.getEyePosition()));
        rise = 1.5 * ShoulderView.free(player, base.add(0, player.getBbHeight() - 0.15, 0), new Vec3(0, 1.5, 0));
        if (!leaves) return;
        intoModel = intake != null;
        target = intake != null ? intake : ahead(player);
        lightThere = LevelRenderer.getLightColor(player.level(), BlockPos.containing(target));
    }

    /** Without a model they go to nowhere, a few blocks before them. */
    static Vec3 ahead(AbstractClientPlayer player) {
        Vec3 from = player.position().add(0, 1.3, 0), way = Vec3.directionFromRotation(0, player.getYRot()).scale(3);
        return from.add(way.scale(ShoulderView.free(player, from, way) * 0.9));
    }

    /** Everything that is drawn of them. What it is made of is worked out once, and where that is every time. */
    private void read(AbstractClientPlayer player, float partialTick) {
        gather(player, partialTick, quadsPlanned < 0);
        // They hold something else now, or have picked something up.
        if (quadCount != quadsPlanned) gather(player, partialTick, true);
        if (count == 0) return;
        low = Float.MAX_VALUE;
        high = -Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            put(i);
            float y = cubes[i * STRIDE + X + 1], half = cubes[i * STRIDE + SIZE] / 2;
            low = Math.min(low, y - half);
            high = Math.max(high, y + half);
        }
    }

    private void gather(AbstractClientPlayer player, float partialTick, boolean plan) {
        ResourceLocation skin = player.getSkin().texture();
        Map<Long, Integer> taken = new HashMap<>();
        quadCount = 0;
        if (plan) {
            count = 0;
            textures.clear();
        }
        // Drawn where the game would, from the camera: others watch where a worn item is drawn (items.fx.client.WornSpot).
        EntityRenderer<? super AbstractClientPlayer> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        Vec3 feet = player.getPosition(partialTick).subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()), at = feet.add(renderer.getRenderOffset(player, partialTick));
        float fx = (float) feet.x, fy = (float) feet.y, fz = (float) feet.z;
        Quads reader = new Quads(null) {
            @Override
            void quad(RenderType type, @Nullable VertexConsumer to, Corner[] c) {
                ResourceLocation texture = texture(type);
                if (texture == null) return;
                int q = quadCount++ * EDGES;
                if (q + EDGES > quads.length) quads = Arrays.copyOf(quads, Math.max(600 * EDGES, quads.length * 2));
                Corner o = c[1], a = c[0], b = c[2];
                quads[q] = o.x - fx;
                quads[q + 1] = o.y - fy;
                quads[q + 2] = o.z - fz;
                Vector3f right = new Vector3f(a.x - o.x, a.y - o.y, a.z - o.z), down = new Vector3f(b.x - o.x, b.y - o.y, b.z - o.z), out = new Vector3f(right).cross(down);
                if (out.lengthSquared() < 1e-14f) out.set(0, 1, 0);
                out.normalize();
                if (out.dot(o.nx, o.ny, o.nz) < 0) out.negate();
                quads[q + 3] = right.x;
                quads[q + 4] = right.y;
                quads[q + 5] = right.z;
                quads[q + 6] = down.x;
                quads[q + 7] = down.y;
                quads[q + 8] = down.z;
                quads[q + 9] = out.x;
                quads[q + 10] = out.y;
                quads[q + 11] = out.z;
                if (plan) cut(texture, texture.equals(skin), right.length(), down.length(), c, taken);
            }
        };
        PoseStack pose = new PoseStack();
        pose.translate(at.x, at.y, at.z);
        draw(renderer, player, partialTick, pose, reader, 0);
        if (plan) quadsPlanned = quadCount;
    }

    /** The texture of anything that is drawn as a body or an item is. Null for writing, a glint and the like. */
    private static @Nullable ResourceLocation texture(RenderType type) {
        return TEXTURES.computeIfAbsent(type, t -> {
            if (t.format() != DefaultVertexFormat.NEW_ENTITY) return Optional.empty();
            Matcher name = TEXTURE_NAME.matcher(t.toString());
            return name.find() ? Optional.of(ResourceLocation.parse(name.group(1))) : Optional.empty();
        }).orElse(null);
    }

    /** One face of the body or of an item into cubes that lie under it. */
    private void cut(ResourceLocation texture, boolean body, float wide, float tall, Quads.Corner[] c, Map<Long, Integer> taken) {
        Quads.Corner o = c[1], a = c[0], b = c[2];
        if (wide < 1e-4 || tall < 1e-4 || o.color >>> 24 < 25) return;
        Pixels pixels = Pixels.of(texture);
        int columns, rows;
        if (body) {
            // Counted in the pixels of a plain skin, 64 wide, however fine this one is.
            columns = Math.max(1, Math.round(Math.max(Math.abs(a.u - o.u), Math.abs(a.v - o.v) * pixels.high() / pixels.wide()) * 64 / PIXELS));
            rows = Math.max(1, Math.round(Math.max(Math.abs(b.u - o.u), Math.abs(b.v - o.v) * pixels.high() / pixels.wide()) * 64 / PIXELS));
        } else {
            columns = Math.max(1, Math.round(wide / FINE));
            rows = Math.max(1, Math.round(tall / FINE));
        }
        int which = textures.indexOf(texture);
        if (which < 0) {
            which = textures.size();
            textures.add(texture);
        }
        float[] color = new float[2];
        for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
                // One of its pixels gives the color, so that it is a color they have and not a mix.
                int first = i * 7 + j * 13 + count;
                boolean found = false;
                for (int k = 0; k < 16 && !found; k++) {
                    int q = k * 5 + first & 15;
                    float s = (i + ((q & 3) + 0.5f) / 4) / columns, t = (j + ((q >> 2) + 0.5f) / 4) / rows;
                    found = pixels.at(o.u + s * (a.u - o.u) + t * (b.u - o.u), o.v + s * (a.v - o.v) + t * (b.v - o.v), color);
                }
                if (!found) continue;
                int n = count, f = n * FACTS;
                if (f + FACTS > facts.length) {
                    int room = Math.max(1000, n * 2);
                    facts = Arrays.copyOf(facts, room * FACTS);
                    spots = Arrays.copyOf(spots, room * 2);
                    cubes = Arrays.copyOf(cubes, room * STRIDE);
                }
                facts[f + QUAD] = quadCount - 1;
                spots[n * 2] = (i + 0.5f) / columns;
                spots[n * 2 + 1] = (j + 0.5f) / rows;
                cubes[n * STRIDE + SIZE] = Mth.clamp((wide / columns + tall / rows) / 2, SMALLEST, BIGGEST);
                if (!body) {
                    put(n);
                    long place = BlockPos.asLong(Mth.floor(cubes[n * STRIDE + X] / PLACE), Mth.floor(cubes[n * STRIDE + X + 1] / PLACE), Mth.floor(cubes[n * STRIDE + X + 2] / PLACE));
                    Integer there = taken.putIfAbsent(place, n);
                    if (there != null) {
                        // What glows is drawn once more over the rest: then the cube glows.
                        if (LightTexture.block(o.light) <= LightTexture.block(facts[there * FACTS + LIGHT])) continue;
                        n = there;
                        f = n * FACTS;
                    }
                }
                if (n == count) count++;
                facts[f + TEXTURE] = which;
                facts[f + TINT] = o.color | 0xFF000000;
                facts[f + LIGHT] = o.light;
                cubes[n * STRIDE + U] = color[0];
                cubes[n * STRIDE + U + 1] = color[1];
            }
        }
    }

    /** A cube to where its quad is now. */
    private void put(int cube) {
        int at = cube * STRIDE, q = facts[cube * FACTS + QUAD] * EDGES;
        float s = spots[cube * 2], t = spots[cube * 2 + 1], deep = cubes[at + SIZE] / 2;
        for (int i = 0; i < 3; i++) cubes[at + X + i] = quads[q + i] + quads[q + 3 + i] * s + quads[q + 6 + i] * t - quads[q + 9 + i] * deep;
        Vector3f x = new Vector3f(quads[q + 3], quads[q + 4], quads[q + 5]).normalize(), out = new Vector3f(quads[q + 9], quads[q + 10], quads[q + 11]);
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(x, new Vector3f(out).cross(x), out));
        cubes[at + TURN] = turn.x;
        cubes[at + TURN + 1] = turn.y;
        cubes[at + TURN + 2] = turn.z;
        cubes[at + TURN + 3] = turn.w;
    }

    // ---- Drawing ------------------------------------------------------------------------------------

    /** They themselves, up to where they are whole. */
    void body(EntityRenderer<? super AbstractClientPlayer> renderer, AbstractClientPlayer player, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        double feet = pose.last().pose().m31() - renderer.getRenderOffset(player, partialTick).y;
        draw(renderer, player, partialTick, pose, Quads.below(buffers, (float) (feet + line()), whole() >= 1), light);
    }

    private static void draw(EntityRenderer<? super AbstractClientPlayer> renderer, AbstractClientPlayer player, float partialTick, PoseStack pose, Quads quads, int light) {
        drawing = true;
        try {
            renderer.render(player, player.getViewYRot(partialTick), partialTick, pose, quads, light);
            quads.finish();
        } finally {
            drawing = false;
        }
    }

    /** From 0 to 1, always the same for the same cube. */
    private static float chance(int cube, int what) {
        int h = cube * 0x9E3779B1 + what * 0x85EBCA6B;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return ((h ^ h >>> 15) & 0xFFFF) / 65536f;
    }

    void draw(AbstractClientPlayer player, float partialTick, Vec3 camera, MultiBufferSource.BufferSource buffers) {
        // The body of whoever comes is read anew in the next frame.
        if (!leaves) read = false;
        if (base == null) return;
        for (int i = 0; i < textures.size(); i++) {
            RenderType type = RenderType.entitySolid(textures.get(i));
            draw(i, player, partialTick, camera, buffers.getBuffer(type));
            buffers.endBatch(type);
        }
    }

    private void draw(int texture, AbstractClientPlayer player, float partialTick, Vec3 camera, VertexConsumer to) {
        Vec3 feet = leaves ? base : player.getPosition(partialTick);
        Quaternionf turn = new Quaternionf(), spin = new Quaternionf();
        Vector3f x = new Vector3f(), y = new Vector3f(), z = new Vector3f(), at = new Vector3f();
        double t = time(), line = line();
        for (int i = 0; i < count; i++) {
            int c = i * STRIDE, f = i * FACTS;
            if (facts[f + TEXTURE] != texture) continue;
            double part = (cubes[c + X + 1] - low) / (high - low), from, till;
            if (leaves) {
                from = (1 - part) * (LEAVES - UNEVEN) + UNEVEN * chance(i, 0);
                till = from + FLIES;
            } else {
                till = GATHERS + part * STACKS - UNEVEN * chance(i, 0);
                from = Math.max(0, till - GATHERS);
            }
            boolean flies = t >= from && t < till;
            if (leaves ? t >= till : t < from) continue;
            // In its place it is drawn only where the body isn't.
            if (!flies && cubes[c + X + 1] < line) continue;
            double hx = feet.x + cubes[c + X], hy = feet.y + cubes[c + X + 1], hz = feet.z + cubes[c + X + 2];
            float size = cubes[c + SIZE];
            int light = lightHere;
            turn.set(cubes[c + TURN], cubes[c + TURN + 1], cubes[c + TURN + 2], cubes[c + TURN + 3]);
            if (!flies) at.set((float) (hx - camera.x), (float) (hy - camera.y), (float) (hz - camera.z));
            else {
                double u = (t - from) / (till - from), loose;
                if (leaves) {
                    loose = Math.pow(u, 1.5);
                    into(at, loose, i, hx, hy, hz, camera);
                    // As small as what the model is made of by the time they get there.
                    size *= (float) (intoModel ? Mth.lerp(loose, 1, 0.45) : 1 - loose);
                    light = light(loose);
                } else {
                    double e = u * u * (3 - 2 * u);
                    loose = 1 - e;
                    outOf(at, e, i, hx, hy, hz, camera);
                    size *= (float) Math.min(1, u * 5);
                }
                spin.rotationAxis((float) (loose * (3 + 5 * chance(i, 1))), chance(i, 2) - 0.5f, chance(i, 3) - 0.5f, chance(i, 4) + 0.01f);
                spin.mul(turn, turn);
            }
            if (at.lengthSquared() < NEAR * NEAR) continue;
            float half = size / 2;
            if (half < 1e-4) continue;
            int own = facts[f + LIGHT], tint = facts[f + TINT];
            if (own != 0) light = LightTexture.pack(Math.max(LightTexture.block(own), LightTexture.block(light)), Math.max(LightTexture.sky(own), LightTexture.sky(light)));
            turn.transform(x.set(half, 0, 0));
            turn.transform(y.set(0, half, 0));
            turn.transform(z.set(0, 0, half));
            float tu = cubes[c + U], tv = cubes[c + U + 1];
            for (int sign = -1; sign <= 1; sign += 2) {
                side(to, at, x, y, z, sign, half, tint, tu, tv, light);
                side(to, at, y, z, x, sign, half, tint, tu, tv, light);
                side(to, at, z, x, y, sign, half, tint, tu, tv, light);
            }
        }
    }

    /** Up out of the body, over, and down into the model. */
    private void into(Vector3f at, double e, int i, double hx, double hy, double hz, Vec3 camera) {
        double dx = target.x - hx, dz = target.z - hz, far = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        double curl = (chance(i, 5) - 0.5) * 0.9, up = rise * (0.35 + 0.5 * chance(i, 6)), top = Math.max(hy, target.y) + up;
        double sx = -dz / far * curl, sz = dx / far * curl;
        bezier(at, e, hx, hy, hz,
                hx + sx + dx * 0.05, hy + up, hz + sz + dz * 0.05,
                hx + dx * 0.75 + sx, top, hz + dz * 0.75 + sz,
                target.x + (chance(i, 7) - 0.5) * 0.12, target.y + (chance(i, 8) - 0.5) * 0.12, target.z + (chance(i, 9) - 0.5) * 0.12, camera);
    }

    /** Out of the air round where they came to, onto the body, wherever that has walked to. */
    private void outOf(Vector3f at, double e, int i, double hx, double hy, double hz, Vec3 camera) {
        double a = chance(i, 5) * Math.PI * 2, r = 0.45 + 0.7 * chance(i, 6), cos = Math.cos(a), sin = Math.sin(a);
        double x = base.x + cos * r, y = base.y + 0.15 + chance(i, 7) * (1 + rise), z = base.z + sin * r;
        bezier(at, e, x, y, z,
                x - sin * 0.6, y + 0.2, z + cos * 0.6,
                hx + cos * 0.25, hy + 0.45, hz + sin * 0.25,
                hx, hy, hz, camera);
    }

    private static void bezier(Vector3f to, double t, double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, double dx, double dy, double dz, Vec3 camera) {
        double s = 1 - t, a = s * s * s, b = 3 * s * s * t, c = 3 * s * t * t, d = t * t * t;
        to.set((float) (ax * a + bx * b + cx * c + dx * d - camera.x), (float) (ay * a + by * b + cy * c + dy * d - camera.y), (float) (az * a + bz * b + cz * c + dz * d - camera.z));
    }

    private int light(double t) {
        return LightTexture.pack((int) Math.round(Mth.lerp(t, LightTexture.block(lightHere), LightTexture.block(lightThere))),
                (int) Math.round(Mth.lerp(t, LightTexture.sky(lightHere), LightTexture.sky(lightThere))));
    }

    /** One side of a cube, if the camera can see it. {@code out} is half a cube long, and {@code a} turns to {@code b} round it. */
    private static void side(VertexConsumer to, Vector3f at, Vector3f out, Vector3f a, Vector3f b, int sign, float half, int tint, float u, float v, int light) {
        float ox = out.x * sign, oy = out.y * sign, oz = out.z * sign, mx = at.x + ox, my = at.y + oy, mz = at.z + oz;
        if (mx * ox + my * oy + mz * oz >= 0) return;
        for (int i = 0; i < 4; i++) {
            float p = (i == 1 || i == 2 ? 1 : -1) * sign, q = i >= 2 ? 1 : -1;
            to.addVertex(mx + a.x * p + b.x * q, my + a.y * p + b.y * q, mz + a.z * p + b.z * q, tint, u, v, OverlayTexture.NO_OVERLAY, light, ox / half, oy / half, oz / half);
        }
    }

    // ---- Sound --------------------------------------------------------------------------------------

    /** Small stones, one after the other as they leave and as they arrive, higher and higher going, lower and lower coming. */
    void sounds(AbstractClientPlayer player) {
        double t = time();
        if (t < 0 || base == null) return;
        Vec3 here = player.position().add(0, 1, 0);
        long now = Util.getMillis();
        if (leaves && t < LEAVES && now - clickedOut >= CLICK_MILLIS) {
            clickedOut = now;
            play(player, here, SoundEvents.STONE_HIT, 0.45f, 0.8 + 0.8 * t / LEAVES);
        }
        boolean arrive = leaves ? t >= FLIES && t < LEAVES + FLIES : t >= GATHERS - UNEVEN && t < GATHERS + STACKS;
        if (arrive && now - clickedIn >= CLICK_MILLIS) {
            clickedIn = now;
            play(player, leaves ? target : here, SoundEvents.STONE_BUTTON_CLICK_ON, 0.3f, leaves ? 1.2 + 0.8 * (t - FLIES) / LEAVES : 1.8 - (t - GATHERS + UNEVEN) / (STACKS + UNEVEN));
        }
        if (ended || !done()) return;
        ended = true;
        play(player, leaves ? target : here, SoundEvents.STONE_PLACE, 0.5f, leaves ? 1.7 : 0.9);
    }

    private static void play(AbstractClientPlayer player, Vec3 at, SoundEvent sound, float volume, double pitch) {
        player.level().playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, (float) pitch, false);
    }
}
