package com.killclaude.camera.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Stands between somebody's renderer and the screen and sees every quad it draws, whatever draws it: the body, armor, what is worn and what is held. */
abstract class Quads implements MultiBufferSource {
    static final class Corner {
        float x, y, z, u, v, nx, ny, nz;
        int color = -1, overlay, light;

        private static Corner between(Corner a, Corner b, float t) {
            Corner c = new Corner();
            c.x = Mth.lerp(t, a.x, b.x);
            c.y = Mth.lerp(t, a.y, b.y);
            c.z = Mth.lerp(t, a.z, b.z);
            c.u = Mth.lerp(t, a.u, b.u);
            c.v = Mth.lerp(t, a.v, b.v);
            c.nx = a.nx;
            c.ny = a.ny;
            c.nz = a.nz;
            c.color = FastColor.ARGB32.lerp(t, a.color, b.color);
            c.overlay = a.overlay;
            c.light = a.light;
            return c;
        }

        private void write(VertexConsumer to) {
            to.addVertex(x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        }
    }

    private final class Reader implements VertexConsumer {
        private final RenderType type;
        /** Whether what it reads goes on to the screen. */
        private boolean drawn;
        private final Corner[] corners = {new Corner(), new Corner(), new Corner(), new Corner()};
        private int count;

        private Reader(RenderType type) {
            this.type = type;
        }

        /** A corner is only known to be whole once the next one begins, or nothing more comes. */
        private void flush() {
            // Asked for again each time: a gun draws its parts with other buffers in between, and those may have ended this one.
            if (count == 4) quad(type, drawn ? to.getBuffer(type) : null, corners);
            count = 0;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (count == 4) flush();
            Corner c = corners[count++];
            c.x = x;
            c.y = y;
            c.z = z;
            c.color = -1;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            corners[count - 1].color = FastColor.ARGB32.color(a, r, g, b);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            corners[count - 1].u = u;
            corners[count - 1].v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            corners[count - 1].overlay = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            corners[count - 1].light = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            corners[count - 1].nx = x;
            corners[count - 1].ny = y;
            corners[count - 1].nz = z;
            return this;
        }
    }

    private final @Nullable MultiBufferSource to;
    private final Map<RenderType, Reader> readers = new LinkedHashMap<>();

    /** @param to where it goes on to, or null if nothing should be drawn */
    Quads(@Nullable MultiBufferSource to) {
        this.to = to;
    }

    /** Whether what isn't made of quads, a line or a ribbon, goes through as it is. */
    boolean others() {
        return true;
    }

    abstract void quad(RenderType type, @Nullable VertexConsumer to, Corner[] corners);

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        // The game ends one buffer when the next is asked for, so everything has to be in it by then.
        finish();
        boolean quads = type.mode() == VertexFormat.Mode.QUADS;
        if (to != null && !quads && others()) return to.getBuffer(type);
        Reader reader = readers.computeIfAbsent(type, Reader::new);
        reader.drawn = to != null && quads;
        return reader;
    }

    void finish() {
        readers.values().forEach(Reader::flush);
    }

    /**
     * Lets only what is below a height through, cut off clean.
     *
     * @param all nothing is above it. Only then what isn't made of quads is drawn
     */
    static Quads below(MultiBufferSource to, float height, boolean all) {
        return new Quads(to) {
            private final Corner[] cut = new Corner[8];

            @Override
            boolean others() {
                return all;
            }

            @Override
            void quad(RenderType type, @Nullable VertexConsumer to, Corner[] corners) {
                if (to == null) return;
                int n = 0;
                boolean whole = true;
                for (int i = 0; i < 4; i++) {
                    Corner a = corners[i], b = corners[(i + 1) % 4];
                    boolean in = a.y <= height;
                    whole &= in;
                    if (in) cut[n++] = a;
                    if (in != b.y <= height) cut[n++] = Corner.between(a, b, (height - a.y) / (b.y - a.y));
                }
                if (whole) {
                    for (Corner c : corners) c.write(to);
                    return;
                }
                // Three to five corners, as one or two quads.
                for (int i = 1; i + 1 < n; i += 2) {
                    cut[0].write(to);
                    cut[i].write(to);
                    cut[i + 1].write(to);
                    cut[Math.min(i + 2, n - 1)].write(to);
                }
            }
        };
    }
}
