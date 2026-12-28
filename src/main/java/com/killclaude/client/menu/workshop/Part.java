package com.killclaude.client.menu.workshop;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Something in the workshop that can stand, turn and hide: boxes of one texture, and the parts that move with it. One unit is a pixel of a block. */
final class Part {
    /** The parts of a texture on a box, each {@code {x, y, width, height}} in its pixels: front (-z), back, left (+x), right, top, bottom. */
    record Skin(int width, int height, float[]... faces) {
        static Skin block(float w, float h, float d) {
            float a = Math.min(16, w), b = Math.min(16, h), c = Math.min(16, d);
            float[] front = {0, 0, a, b}, side = {0, 0, c, b}, top = {0, 0, a, c};
            return new Skin(16, 16, front, front, side, side, top, top);
        }

        /** How Minecraft unfolds a model's box. */
        static Skin unfolded(int width, int height, float u, float v, float w, float h, float d) {
            return new Skin(width, height, new float[] {u + d, v + d, w, h}, new float[] {u + 2 * d + w, v + d, w, h}, new float[] {u, v + d, d, h},
                    new float[] {u + d + w, v + d, d, h}, new float[] {u + d, v, w, d}, new float[] {u + d + w, v, w, d});
        }
    }

    /** @param corners x, y, z, u, v of each of the four */
    private record Quad(float[] corners, float nx, float ny, float nz, float shade) {}

    final Vector3f at = new Vector3f(), turn = new Vector3f(), size = new Vector3f(1);
    final Matrix4f world = new Matrix4f();
    final List<Part> parts = new ArrayList<>();
    final @Nullable ResourceLocation texture;
    boolean shown = true, glows;
    /** Seconds left of the little hop when it was put down. */
    float pop;
    private float red = 1, green = 1, blue = 1;
    private List<Quad> quads = new ArrayList<>();

    Part(@Nullable ResourceLocation texture) {
        this.texture = texture;
    }

    /** Holds other parts together. */
    static Part group() {
        return new Part(null);
    }

    static ResourceLocation block(String name) {
        return ResourceLocation.withDefaultNamespace("textures/block/" + name + ".png");
    }

    /** A plain box of a block's texture, standing on its middle. */
    static Part solid(String block, float x, float y, float z, float w, float h, float d) {
        return new Part(block(block)).box(-w / 2, 0, -d / 2, w, h, d, Skin.block(w, h, d), 0).at(x, y, z);
    }

    Part at(float x, float y, float z) {
        at.set(x, y, z);
        return this;
    }

    Part add(Part part) {
        parts.add(part);
        return part;
    }

    /** @param r up to 2, as the others: over 1 it is brighter than its texture */
    Part tint(float r, float g, float b) {
        red = r;
        green = g;
        blue = b;
        return this;
    }

    /** Looks like that one from now on. Only for parts of the same texture. */
    void copy(Part other) {
        quads = other.quads;
    }

    Part box(float x, float y, float z, float w, float h, float d, Skin skin, float grow) {
        float x0 = x - grow, y0 = y - grow, z0 = z - grow, x1 = x + w + grow, y1 = y + h + grow, z1 = z + d + grow;
        quad(skin, 0, 0, 0, -1, 0.8f, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0);
        quad(skin, 1, 0, 0, 1, 0.8f, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1);
        quad(skin, 2, 1, 0, 0, 0.62f, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1);
        quad(skin, 3, -1, 0, 0, 0.62f, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0);
        quad(skin, 4, 0, 1, 0, 1, x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0);
        quad(skin, 5, 0, -1, 0, 0.5f, x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1);
        return this;
    }

    private void quad(Skin skin, int face, float nx, float ny, float nz, float shade, float... p) {
        float[] f = skin.faces[face];
        // A hair inside, so that the pixel next door never shows.
        float e = 0.02f, u0 = (f[0] + e) / skin.width, u1 = (f[0] + f[2] - e) / skin.width, v0 = (f[1] + e) / skin.height, v1 = (f[1] + f[3] - e) / skin.height;
        quads.add(new Quad(new float[] {p[0], p[1], p[2], u0, v0, p[3], p[4], p[5], u1, v0, p[6], p[7], p[8], u1, v1, p[9], p[10], p[11], u0, v1}, nx, ny, nz, shade));
    }

    /** Puts itself and what it holds in place, and lists all that can be seen by texture. */
    void place(Matrix4f parent, Map<ResourceLocation, List<Part>> seen) {
        if (!shown) return;
        parent.translate(at, world).rotateX(turn.x).rotateY(turn.y).rotateZ(turn.z).scale(size);
        if (texture != null && !quads.isEmpty()) seen.computeIfAbsent(texture, t -> new ArrayList<>()).add(this);
        for (Part part : parts) part.place(world, seen);
    }

    void draw(VertexConsumer out) {
        Vector3f p = new Vector3f();
        for (Quad quad : quads) {
            world.transformDirection(quad.nx, quad.ny, quad.nz, p).normalize();
            float nx = p.x, ny = p.y, nz = p.z;
            for (int i = 0; i < 20; i += 5) {
                world.transformPosition(quad.corners[i], quad.corners[i + 1], quad.corners[i + 2], p);
                // The shader reads the strength as shade up to a half, and as "lit by itself" above.
                out.addVertex(p.x, p.y, p.z).setUv(quad.corners[i + 3], quad.corners[i + 4]).setColor(red / 2, green / 2, blue / 2, glows ? 1 : quad.shade / 2).setNormal(nx, ny, nz);
            }
        }
    }

    // ---- Our models --------------------------------------------------------------------------------

    /** One of the little worlds, or the table: its bones by name, with each box a part of its own. */
    record Model(Part all, Map<String, Part> bones) {
        /** A bone the model may have lost since: then there is simply nothing to see. */
        Part bone(String name) {
            return bones.computeIfAbsent(name, n -> group());
        }
    }

    static Model model(String name, Set<String> without) {
        ResourceLocation texture = KcIds.id("textures/block/world_" + name + ".png");
        Part all = group();
        Map<String, Part> bones = new HashMap<>();
        try (Reader in = Minecraft.getInstance().getResourceManager().openAsReader(KcIds.id("geo/block/world_" + name + ".geo.json"))) {
            JsonObject geometry = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject about = geometry.getAsJsonObject("description");
            int width = about.get("texture_width").getAsInt(), height = about.get("texture_height").getAsInt();
            for (JsonElement one : geometry.getAsJsonArray("bones")) {
                JsonObject bone = one.getAsJsonObject();
                String id = bone.get("name").getAsString();
                if (without.contains(id)) continue;
                Part held = all.add(group());
                bones.put(id, held);
                if (!bone.has("cubes")) continue;
                for (JsonElement cubeJson : bone.getAsJsonArray("cubes")) {
                    JsonObject cube = cubeJson.getAsJsonObject();
                    float[] from = floats(cube.getAsJsonArray("origin")), size = floats(cube.getAsJsonArray("size")), uv = floats(cube.getAsJsonArray("uv"));
                    float grow = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
                    Skin skin = Skin.unfolded(width, height, uv[0], uv[1], (float) Math.floor(size[0]), (float) Math.floor(size[1]), (float) Math.floor(size[2]));
                    held.add(new Part(texture).box(-size[0] / 2, 0, -size[2] / 2, size[0], size[1], size[2], skin, grow).at(-from[0] - size[0] / 2, from[1], from[2] + size[2] / 2));
                }
            }
        } catch (IOException | RuntimeException e) {
            // The menu must open whatever a resource pack does.
            KillClaude.LOGGER.warn("[menu] no model for {}", name, e);
        }
        return new Model(all, bones);
    }

    private static float[] floats(JsonArray json) {
        float[] out = new float[json.size()];
        for (int i = 0; i < out.length; i++) out[i] = json.get(i).getAsFloat();
        return out;
    }
}
