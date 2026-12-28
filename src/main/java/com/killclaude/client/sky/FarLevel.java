package com.killclaude.client.sky;

import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.sculpt.Volume;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * The parts of a world where no chunks are sent. The worlds are wider than most people's view reaches, and what you walk toward stands on the
 * other side. So the level is drawn a second time out of blocks two wide, with its lamps lit, behind everything real.
 * It shows the level as authored: far off nobody sees what a run changed.
 */
final class FarLevel {
    /** Blocks to a cell, and cells to a piece that is drawn or left out as a whole. */
    private static final int CELL = 2, TILE = 16;
    /** The furthest corner of a level from anywhere in it. */
    private static final float REACH = 460;
    /** The color of a lit window. */
    private static final Vector3f LAMP = new Vector3f(0.98f, 0.93f, 0.72f);
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private record Built(int x, int z, MeshData mesh, ByteBufferBuilder memory) {}

    private record Tile(int x, int z, VertexBuffer buffer) {}

    private final String id;
    private final Vector3f daylight;
    private @Nullable CompletableFuture<List<Built>> building;
    private @Nullable List<Tile> tiles;
    private volatile BlockPos origin = BlockPos.ZERO;

    /** @param daylight what is left of a color where the sky reaches, as bright as the game's own light makes it on real blocks */
    FarLevel(String id, Vector3f daylight) {
        this.id = id;
        this.daylight = daylight;
    }

    /** @param haze where it starts and where it has taken everything: the same as on the real blocks, or the seam would show */
    void draw(Frame frame, float[] haze) {
        if (ready()) render(frame.eye(), frame.camera().getLookVector(), frame.modelView(), frame.projection(), haze, false);
    }

    /** Only how far off it is, for what is drawn after the real blocks and would cover it otherwise. */
    void depth(Frame frame, float[] haze) {
        if (tiles != null) render(frame.eye(), frame.camera().getLookVector(), frame.modelView(), frame.projection(), haze, true);
    }

    /** Built away from the render thread, once for as long as the game runs. */
    private boolean ready() {
        if (tiles != null) return true;
        if (building == null) {
            var biomes = Minecraft.getInstance().level.registryAccess().registryOrThrow(Registries.BIOME);
            building = Levels.get(id).thenApplyAsync(site -> {
                origin = site.origin;
                return new Builder(site.volume, daylight, site.biome == null ? null : biomes.get(site.biome)).build();
            });
            building.exceptionally(problem -> {
                KillClaude.LOGGER.error("[far] could not build the far side of {}", id, problem);
                return List.of();
            });
        }
        if (!building.isDone() || building.isCompletedExceptionally()) return false;
        tiles = new ArrayList<>();
        for (Built built : building.join()) {
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(built.mesh);
            built.memory.close();
            tiles.add(new Tile(built.x, built.z, buffer));
        }
        VertexBuffer.unbind();
        building = CompletableFuture.completedFuture(List.of());
        return true;
    }

    private void render(Vec3 eye, Vector3f look, Matrix4f modelView, Matrix4f projection, float[] haze, boolean depthOnly) {
        FogRenderer.levelFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        // Nothing further than this is drawn at all, so it is brought closer and made smaller, which looks the same.
        float scale = Math.min(1, Minecraft.getInstance().gameRenderer.getDepthFar() * 0.95f / REACH);
        RenderSystem.setShaderFogStart(haze[0] * scale);
        RenderSystem.setShaderFogEnd(haze[1] * scale);
        RenderSystem.setShaderTexture(0, WHITE);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getRendertypeCloudsShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        if (depthOnly) RenderSystem.colorMask(false, false, false, false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ShaderInstance shader = RenderSystem.getShader();
        double seen = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 - 16;
        for (Tile tile : tiles) {
            // Only what reaches out of the real world's view. Its blocks are coarser and would stick out close by.
            double x = origin.getX() + tile.x - eye.x, z = origin.getZ() + tile.z - eye.z, wide = CELL * TILE;
            if (Math.hypot(Math.max(Math.abs(x), Math.abs(x + wide)), Math.max(Math.abs(z), Math.abs(z + wide))) < seen) continue;
            // Nor what is behind the camera. A piece is as high as the whole level.
            if ((x + wide / 2) * look.x + (origin.getY() + 90 - eye.y) * look.y + (z + wide / 2) * look.z < -180) continue;
            PoseStack pose = new PoseStack();
            pose.mulPose(modelView);
            pose.scale(scale, scale, scale);
            pose.translate(x, origin.getY() - eye.y, z);
            tile.buffer.bind();
            if (shader != null) tile.buffer.drawWithShader(pose.last().pose(), projection, shader);
        }
        VertexBuffer.unbind();
        if (depthOnly) RenderSystem.colorMask(true, true, true, true);
        else RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    /** Makes the coarse level out of the real one. */
    private static final class Builder {
        private final Volume volume;
        private final Vector3f daylight;
        /** Whose water, grass and leaves these are. */
        private final @Nullable Biome biome;
        /** The corner in blocks, and the size in cells. */
        private final int x0, y0, z0, wide, high, deep;
        private final BlockState[] cells;
        /** How many of a cell's blocks give light: four are a whole side of it. */
        private final byte[] lamps;
        /** Lamp light in the open cells, and whether the sky can be reached from there. */
        private final byte[] light;
        private final boolean[] open;
        private final Map<BlockState, Vector3f> colors = new IdentityHashMap<>();

        Builder(Volume volume, Vector3f daylight, @Nullable Biome biome) {
            this.daylight = daylight;
            this.biome = biome;
            this.volume = volume;
            int[] b = volume.bounds();
            x0 = Math.floorDiv(b[0], CELL * TILE) * CELL * TILE;
            y0 = Math.floorDiv(b[1], CELL) * CELL;
            z0 = Math.floorDiv(b[2], CELL * TILE) * CELL * TILE;
            wide = (b[3] - x0) / CELL + 1;
            high = (b[4] - y0) / CELL + 2;
            deep = (b[5] - z0) / CELL + 1;
            cells = new BlockState[wide * high * deep];
            lamps = new byte[cells.length];
            light = new byte[cells.length];
            open = new boolean[cells.length];
        }

        private int index(int x, int y, int z) {
            return (y * deep + z) * wide + x;
        }

        private boolean inside(int x, int y, int z) {
            return x >= 0 && y >= 0 && z >= 0 && x < wide && y < high && z < deep;
        }

        List<Built> build() {
            fill();
            flood();
            shine();
            List<Built> out = new ArrayList<>();
            for (int tx = 0; tx < wide; tx += TILE) for (int tz = 0; tz < deep; tz += TILE) tile(out, tx, tz);
            return out;
        }

        private void fill() {
            volume.forEachSection((key, states) -> {
                int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
                for (int i = 0; i < 4096; i++) {
                    BlockState state = states[i];
                    if (state == null || !shows(state)) continue;
                    int at = index((sx + (i & 15) - x0) / CELL, (sy + (i >> 8) - y0) / CELL, (sz + (i >> 4 & 15) - z0) / CELL);
                    BlockState had = cells[at];
                    int glow = glow(state);
                    if (glow > 6) lamps[at]++;
                    light[at] = (byte) Math.max(light[at], glow);
                    // Later ones lie higher up. Glass gives way to anything, and so does a lamp: it is mixed in again.
                    if (had == null || glass(had) || !glass(state) && glow <= 6) cells[at] = state;
                }
            });
        }

        private static boolean shows(BlockState state) {
            return !state.isAir() && (state.canOcclude() || glass(state) || !state.getFluidState().isEmpty() || glow(state) > 6);
        }

        private static int glow(BlockState state) {
            return state.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        }

        private static boolean glass(BlockState state) {
            return state.getBlock() instanceof TransparentBlock;
        }

        /** From above into everything open, so that nobody pays for the inside of a mountain. */
        private void flood() {
            ArrayDeque<Integer> todo = new ArrayDeque<>();
            for (int x = 0; x < wide; x++) for (int z = 0; z < deep; z++) todo.add(index(x, high - 1, z));
            todo.forEach(i -> open[i] = true);
            while (!todo.isEmpty()) {
                int i = todo.poll(), x = i % wide, z = i / wide % deep, y = i / wide / deep;
                for (Direction d : Direction.values()) {
                    int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
                    if (!inside(nx, ny, nz)) continue;
                    int n = index(nx, ny, nz);
                    if (open[n] || cells[n] != null && !glass(cells[n])) continue;
                    open[n] = true;
                    todo.add(n);
                }
            }
        }

        private void shine() {
            ArrayDeque<Integer> todo = new ArrayDeque<>();
            for (int i = 0; i < cells.length; i++) if (light[i] > 1) todo.add(i);
            while (!todo.isEmpty()) {
                int i = todo.poll(), x = i % wide, z = i / wide % deep, y = i / wide / deep, next = light[i] - CELL;
                if (next <= 0) continue;
                for (Direction d : Direction.values()) {
                    int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
                    if (!inside(nx, ny, nz)) continue;
                    int n = index(nx, ny, nz);
                    if (!open[n] || light[n] >= next) continue;
                    light[n] = (byte) next;
                    todo.add(n);
                }
            }
        }

        private void tile(List<Built> out, int tx, int tz) {
            ByteBufferBuilder memory = new ByteBufferBuilder(1 << 16);
            BufferBuilder mesh = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
            // What can be seen through comes last.
            for (int pass = 0; pass < 2; pass++) {
                for (int x = tx; x < Math.min(wide, tx + TILE); x++) for (int z = tz; z < Math.min(deep, tz + TILE); z++) for (int y = 0; y < high; y++) {
                    BlockState state = cells[index(x, y, z)];
                    if (state == null || glass(state) != (pass == 1)) continue;
                    for (Direction d : Direction.values()) {
                        int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
                        if (!inside(nx, ny, nz)) continue;
                        int n = index(nx, ny, nz);
                        if (open[n] && (pass == 0 || cells[n] == null)) face(mesh, x - tx, y, z - tz, d, state, lamps[index(x, y, z)], light[n], pass == 1 ? 0.3f : 1);
                    }
                }
            }
            MeshData made = mesh.build();
            if (made == null) memory.close();
            else out.add(new Built(x0 + tx * CELL, z0 + tz * CELL, made, memory));
        }

        private void face(BufferBuilder mesh, int x, int y, int z, Direction d, BlockState state, int lamps, int lamp, float alpha) {
            float side = d == Direction.UP ? 1 : d == Direction.DOWN ? 0.5f : d.getAxis() == Direction.Axis.Z ? 0.8f : 0.6f;
            float level = lamp / 15f, warm = level / (4 - 3 * level);
            Vector3f c = new Vector3f(colors.computeIfAbsent(state, this::color));
            c.mul(side * Mth.clamp(daylight.x + warm, 0, 1), side * Mth.clamp(daylight.y + warm * 0.9f, 0, 1), side * Mth.clamp(daylight.z + warm * 0.7f, 0, 1));
            c.lerp(LAMP, Math.min(1, lamps / 4f));
            for (int i = 0; i < 4; i++) {
                float a = i == 0 || i == 3 ? 0 : 1, b = i < 2 ? 0 : 1, out = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
                float px = d.getAxis() == Direction.Axis.X ? out : a, py = d.getAxis() == Direction.Axis.Y ? out : b, pz = d.getAxis() == Direction.Axis.Z ? out : d.getAxis() == Direction.Axis.X ? a : b;
                mesh.addVertex((x + px) * CELL, y0 + (y + py) * CELL, (z + pz) * CELL).setUv(0.5f, 0.5f).setColor(c.x, c.y, c.z, alpha).setNormal(d.getStepX(), d.getStepY(), d.getStepZ());
            }
        }

        /** The mean color of its texture. */
        private Vector3f color(BlockState state) {
            Minecraft mc = Minecraft.getInstance();
            TextureAtlasSprite sprite = mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
            Vector3f sum = new Vector3f();
            int count = 0;
            for (int x = 0; x < sprite.contents().width(); x++) for (int y = 0; y < sprite.contents().height(); y++) {
                int abgr = sprite.getPixelRGBA(0, x, y);
                if ((abgr >>> 24) < 128) continue;
                sum.add((abgr & 255) / 255f, (abgr >> 8 & 255) / 255f, (abgr >> 16 & 255) / 255f);
                count++;
            }
            if (count > 0) sum.div(count);
            int tint = mc.getBlockColors().getColor(state, null, null, 0);
            if (!state.getFluidState().isEmpty()) tint = biome == null ? 0x3F76E4 : biome.getWaterColor();
            // Without a place the game answers with the plains' green. Spruce and birch have one of their own, the same everywhere.
            else if (biome != null && tint == GrassColor.getDefaultColor()) tint = biome.getGrassColor(0, 0);
            else if (biome != null && tint == FoliageColor.getDefaultColor()) tint = biome.getFoliageColor();
            return tint == -1 ? sum : sum.mul((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f);
        }
    }
}
