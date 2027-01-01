package com.killclaude.combat.melee.kit.client;

import com.killclaude.KcIds;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeFxPayload;
import com.killclaude.combat.melee.kit.Swipe;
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
import net.minecraft.world.phys.Vec3;

/**
 * Draws {@link MeleeFxPayload.Shape#SWIPE}: a few frames of pixel art on one flat piece, as the game's own sweep attack is. An arc faces
 * the camera a little ahead of the player, a full turn lies flat round them, and a thrust runs along its line. A frame is
 * {@link #begin}, any number of {@link #draw}, {@link #end}.
 */
final class SwipeFx {
    private SwipeFx() {}

    private static final int FRAMES = 8, ROWS = Swipe.values().length;
    private static final ResourceLocation TEXTURE = KcIds.id("textures/fx/swipe.png");
    private static final RenderType TYPE = RenderType.create("killclaude_swipe", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536,
            false, false, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    private static final ByteBufferBuilder MEMORY = new ByteBufferBuilder(1 << 12);

    private static BufferBuilder buffer;
    private static Vec3 eye, right, up;

    static void begin(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
        buffer = new BufferBuilder(MEMORY, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void end() {
        MeshData mesh = buffer.build();
        if (mesh == null) return;
        RenderSystem.depthMask(true); // render types assume it is on; the weather pass can leave it off
        TYPE.draw(mesh);
    }

    /** {@code at} is the player's middle, where the swing is anchored. */
    static void draw(MeleeFxPayload p, Vec3 at, float t) {
        Fx.Way way = Fx.Way.values()[p.variant() & 7];
        boolean heavy = (p.variant() & 8) != 0;
        Swipe swipe = Swipe.values()[p.variant() >> 4];
        int frame = Mth.clamp((int) (t * FRAMES / p.ticks()), 0, FRAMES - 1);
        double reach = p.size();
        Vec3 ahead = p.b().normalize();
        if (swipe.thrust()) {
            thrust(swipe, at, ahead, reach, heavy, frame);
            return;
        }
        if (way == Fx.Way.ROUND) {
            // Flat round the player, turned so that it begins in front.
            double half = reach * 1.02, turn = Math.atan2(ahead.z, ahead.x);
            Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)).scale(half), y = new Vec3(x.z, 0, -x.x);
            quad(Swipe.RING, frame, at, x, y, false);
            return;
        }
        Vec3 middle = at.add(ahead.scale(reach * 0.62));
        double half = Math.min(2.3, reach * 0.48) * (heavy ? 1.15 : 1);
        if (way == Fx.Way.BOTH) {
            facing(swipe, frame, middle.add(0, 0.15, 0), half, 24, false);
            facing(swipe, frame, middle.add(0, -0.2, 0), half, -24, true);
        } else if (way == Fx.Way.DOWN || way == Fx.Way.RISE) {
            // Stood on end, off to the right so that it does not sit on the crosshair.
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            boolean down = way == Fx.Way.DOWN;
            facing(swipe, frame, middle.add(side.scale(0.55)), half, down ? -90 : 90, down);
        } else {
            boolean left = way == Fx.Way.FROM_LEFT;
            facing(swipe, frame, middle.add(0, -0.1, 0), half, left ? 14 : -14, left);
        }
    }

    /** Facing the camera, turned by {@code tilt} degrees; {@code mirrored} swings the other way. */
    private static void facing(Swipe swipe, int frame, Vec3 at, double half, double tilt, boolean mirrored) {
        double a = Math.toRadians(tilt);
        Vec3 x = right.scale(Math.cos(a)).add(up.scale(Math.sin(a))).scale(half);
        Vec3 y = up.scale(Math.cos(a)).subtract(right.scale(Math.sin(a))).scale(half);
        quad(swipe, frame, at, x, y, mirrored);
    }

    private static void thrust(Swipe swipe, Vec3 from, Vec3 way, double reach, boolean heavy, int frame) {
        if (swipe == Swipe.FIST) {
            facing(swipe, frame, from.add(way.scale(reach * 0.85)), heavy ? 0.75 : 0.5, 0, false);
            return;
        }
        double length = reach - 0.6, half = (swipe == Swipe.SPEAR ? 0.6 : 0.4) * (heavy ? 1.25 : 1);
        Vec3 middle = from.add(way.scale(0.6 + length / 2)), x = way.scale(length / 2);
        Vec3 side = way.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        // Two pieces crossed, so that it shows from behind and from the side alike.
        quad(swipe, frame, middle, x, side.scale(half), false);
        quad(swipe, frame, middle, x, side.cross(way).scale(half), false);
    }

    private static void quad(Swipe swipe, int frame, Vec3 at, Vec3 x, Vec3 y, boolean mirrored) {
        float u0 = (frame + (mirrored ? 1 : 0)) / (float) FRAMES, u1 = (frame + (mirrored ? 0 : 1)) / (float) FRAMES;
        float v0 = swipe.ordinal() / (float) ROWS, v1 = (swipe.ordinal() + 1) / (float) ROWS;
        vertex(at.subtract(x).subtract(y), u0, v1);
        vertex(at.add(x).subtract(y), u1, v1);
        vertex(at.add(x).add(y), u1, v0);
        vertex(at.subtract(x).add(y), u0, v0);
    }

    private static void vertex(Vec3 p, float u, float v) {
        buffer.addVertex((float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v).setColor(255, 255, 255, 235);
    }
}
