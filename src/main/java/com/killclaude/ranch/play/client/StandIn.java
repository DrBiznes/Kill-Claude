package com.killclaude.ranch.play.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Things built of boxes in the game's own block pictures, for whatever moves on the play things until its model is made (docs/ENEMIES.md §8,
 * Batch R). Where the pose is, one is a block.
 */
public final class StandIn {
    private StandIn() {}

    /** The picture of that block, the one of its broken bits. */
    public static TextureAtlasSprite sprite(Block block) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(block.defaultBlockState());
    }

    /** From an entity's renderer or {@code AFTER_ENTITIES}: what every box here is drawn with. */
    public static VertexConsumer solid(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
    }

    public static int light(BlockAndTintGetter level, Vec3 at) {
        return LevelRenderer.getLightColor(level, BlockPos.containing(at));
    }

    /** A box, both corners in blocks. Its picture is as fine as on a block and starts at the corner of each side. */
    public static void box(PoseStack pose, VertexConsumer to, Block block, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        box(pose, to, sprite(block), 0xFFFFFFFF, x0, y0, z0, x1, y1, z1, light);
    }

    /** @param tint 0xFFRRGGBB over the picture, white for none */
    public static void box(PoseStack pose, VertexConsumer to, TextureAtlasSprite sprite, int tint, double x0, double y0, double z0, double x1, double y1, double z1, int light) {
        for (Direction side : Direction.values()) {
            float[][] c = switch (side) {
                case DOWN -> new float[][] {{f(x0), f(y0), f(z1)}, {f(x0), f(y0), f(z0)}, {f(x1), f(y0), f(z0)}, {f(x1), f(y0), f(z1)}};
                case UP -> new float[][] {{f(x0), f(y1), f(z0)}, {f(x0), f(y1), f(z1)}, {f(x1), f(y1), f(z1)}, {f(x1), f(y1), f(z0)}};
                case NORTH -> new float[][] {{f(x1), f(y1), f(z0)}, {f(x1), f(y0), f(z0)}, {f(x0), f(y0), f(z0)}, {f(x0), f(y1), f(z0)}};
                case SOUTH -> new float[][] {{f(x0), f(y1), f(z1)}, {f(x0), f(y0), f(z1)}, {f(x1), f(y0), f(z1)}, {f(x1), f(y1), f(z1)}};
                case WEST -> new float[][] {{f(x0), f(y1), f(z0)}, {f(x0), f(y0), f(z0)}, {f(x0), f(y0), f(z1)}, {f(x0), f(y1), f(z1)}};
                case EAST -> new float[][] {{f(x1), f(y1), f(z1)}, {f(x1), f(y0), f(z1)}, {f(x1), f(y0), f(z0)}, {f(x1), f(y1), f(z0)}};
            };
            float wide = f(side.getAxis() == Direction.Axis.X ? z1 - z0 : x1 - x0), high = f(side.getAxis() == Direction.Axis.Y ? z1 - z0 : y1 - y0);
            quad(pose, to, sprite, tint, c, Math.min(1, wide), Math.min(1, high), side.getStepX(), side.getStepY(), side.getStepZ(), light);
        }
    }

    /**
     * One side of something: four corners against the clock, the first at the picture's upper left.
     *
     * @param u how much of the picture it shows across, 0 to 1, and v down
     */
    public static void quad(PoseStack pose, VertexConsumer to, TextureAtlasSprite sprite, int tint, float[][] corners, float u, float v, float nx, float ny, float nz, int light) {
        float[][] uv = {{0, 0}, {0, v}, {u, v}, {u, 0}};
        for (int i = 0; i < 4; i++) {
            to.addVertex(pose.last(), corners[i][0], corners[i][1], corners[i][2]).setColor(tint).setUv(sprite.getU(uv[i][0]), sprite.getV(uv[i][1]))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), nx, ny, nz);
        }
    }

    private static float f(double d) {
        return (float) d;
    }
}
