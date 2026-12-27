package com.killclaude.subagent.client;

import com.killclaude.subagent.Clothes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * How the clothes look: a few blocks squeezed small, as Minecraft's own textures need no model. Measured in the pixels of the
 * Subagent's model: y is up, and its face looks to -z.
 */
final class ClothesArt {
    private ClothesArt() {}

    /** @param x the middle, like y and z */
    private record Part(Block block, double x, double y, double z, double wide, double high, double deep, boolean glows) {
        Part(Block block, double x, double y, double z, double wide, double high, double deep) {
            this(block, x, y, z, wide, high, deep, false);
        }
    }

    /** The body is ten wide and seven deep, and a scarf goes round it under the face. */
    private static final double HALF_WIDE = 5, FRONT = -3, BACK = 4, LOW = 3.1, HIGH = 1.7;

    /** Standing on y = 0. */
    private static final Map<Clothes, List<Part>> HATS = new EnumMap<>(Map.of(
            Clothes.STRAW, List.of(new Part(Blocks.HAY_BLOCK, 0, 0.4, 0, 12.5, 0.8, 10.5), new Part(Blocks.HAY_BLOCK, 0, 2.2, 0, 7, 3, 6), new Part(Blocks.RED_WOOL, 0, 1.3, 0, 7.4, 1, 6.4)),
            Clothes.PARTY, List.of(new Part(Blocks.PINK_WOOL, 0, 0.9, 0, 5.6, 1.8, 5.6), new Part(Blocks.YELLOW_WOOL, 0, 2.7, 0, 4.2, 1.8, 4.2), new Part(Blocks.CYAN_WOOL, 0, 4.5, 0, 2.8, 1.8, 2.8),
                    new Part(Blocks.PINK_WOOL, 0, 6, 0, 1.5, 1.4, 1.5), new Part(Blocks.WHITE_WOOL, 0, 7.3, 0, 2.1, 1.7, 2.1)),
            Clothes.CROWN, List.of(new Part(Blocks.GOLD_BLOCK, 0, 0.9, -3, 8, 1.8, 0.8), new Part(Blocks.GOLD_BLOCK, 0, 0.9, 3, 8, 1.8, 0.8), new Part(Blocks.GOLD_BLOCK, -3.6, 0.9, 0, 0.8, 1.8, 5.2),
                    new Part(Blocks.GOLD_BLOCK, 3.6, 0.9, 0, 0.8, 1.8, 5.2), new Part(Blocks.GOLD_BLOCK, -3.5, 2.6, -3, 1, 1.6, 0.8), new Part(Blocks.GOLD_BLOCK, 0, 2.9, -3, 1.4, 2.2, 0.8),
                    new Part(Blocks.GOLD_BLOCK, 3.5, 2.6, -3, 1, 1.6, 0.8), new Part(Blocks.GOLD_BLOCK, -3.5, 2.6, 3, 1, 1.6, 0.8), new Part(Blocks.GOLD_BLOCK, 0, 2.6, 3, 1.4, 1.6, 0.8), new Part(Blocks.GOLD_BLOCK, 3.5, 2.6, 3, 1, 1.6, 0.8),
                    new Part(Blocks.REDSTONE_BLOCK, 0, 1.1, -3.5, 1.4, 1.2, 0.6), new Part(Blocks.LAPIS_BLOCK, -2.5, 1, -3.5, 0.9, 0.9, 0.5), new Part(Blocks.LAPIS_BLOCK, 2.5, 1, -3.5, 0.9, 0.9, 0.5)),
            Clothes.BEANIE, List.of(new Part(Blocks.WHITE_WOOL, 0, 0.7, 0, 9.4, 1.5, 7.6), new Part(Blocks.ORANGE_WOOL, 0, 2.5, 0, 8.4, 2.2, 6.6), new Part(Blocks.ORANGE_WOOL, 0, 4.1, 0, 6, 1.1, 4.8), new Part(Blocks.WHITE_WOOL, 0, 5.6, 0, 2.6, 2.3, 2.6)),
            // The blades are drawn apart, because they turn.
            Clothes.PROPELLER, List.of(new Part(Blocks.RED_WOOL, -1.8, 1.2, 0, 3.6, 2.4, 6.2), new Part(Blocks.BLUE_WOOL, 1.8, 1.2, 0, 3.6, 2.4, 6.2), new Part(Blocks.YELLOW_WOOL, 0, 0.3, -4, 5, 0.6, 2.4),
                    new Part(Blocks.YELLOW_WOOL, 0, 2.7, 0, 2, 0.6, 2), new Part(Blocks.IRON_BLOCK, 0, 3.6, 0, 0.5, 1.6, 0.5)),
            Clothes.TOP_HAT, List.of(new Part(Blocks.BLACK_WOOL, 0, 0.4, 0, 10, 0.8, 8.4), new Part(Blocks.BLACK_WOOL, 0, 3.4, 0, 6.4, 5.6, 5.6), new Part(Blocks.ORANGE_WOOL, 0, 1.5, 0, 6.8, 1.3, 6))));

    private static final Map<Clothes, IntFunction<Block>> SCARVES = new EnumMap<>(Map.of(
            Clothes.ORANGE, i -> Blocks.ORANGE_WOOL,
            Clothes.STRIPES, i -> i % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL,
            Clothes.CHECKS, i -> i % 2 == 0 ? Blocks.BLACK_WOOL : Blocks.LIGHT_GRAY_WOOL,
            Clothes.LEAVES, i -> i % 3 == 1 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES,
            Clothes.LIGHTS, i -> i % 3 == 0 ? Blocks.REDSTONE_BLOCK : i % 3 == 1 ? Blocks.GOLD_BLOCK : Blocks.LAPIS_BLOCK,
            Clothes.TAPE, i -> Blocks.YELLOW_CONCRETE));

    /** @param age ticks, for what turns */
    static void hat(PoseStack pose, MultiBufferSource buffers, Clothes hat, float age, int light) {
        for (Part part : HATS.get(hat)) draw(pose, buffers, part, light);
        if (hat != Clothes.PROPELLER) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 23));
        draw(pose, buffers, new Part(Blocks.ORANGE_WOOL, 0, 4.5, 0, 11, 0.4, 1.6), light);
        pose.popPose();
    }

    /** Round the body of whoever wears it, with an end hanging down in front. */
    static void scarf(PoseStack pose, MultiBufferSource buffers, Clothes scarf, int light) {
        int n = 0, along = 5, deep = 4;
        double y = LOW + HIGH / 2, wide = (HALF_WIDE * 2 + 1.4) / along, side = (BACK - FRONT) / deep;
        for (int i = 0; i < along; i++) piece(pose, buffers, scarf, n++, -HALF_WIDE - 0.7 + wide * (i + 0.5), y, FRONT - 0.35, wide, HIGH, 0.7, light);
        for (int i = 0; i < deep; i++) piece(pose, buffers, scarf, n++, HALF_WIDE + 0.35, y, FRONT + side * (i + 0.5), 0.7, HIGH, side, light);
        for (int i = 0; i < along; i++) piece(pose, buffers, scarf, n++, HALF_WIDE + 0.7 - wide * (i + 0.5), y, BACK + 0.35, wide, HIGH, 0.7, light);
        for (int i = 0; i < deep; i++) piece(pose, buffers, scarf, n++, -HALF_WIDE - 0.35, y, BACK - side * (i + 0.5), 0.7, HIGH, side, light);
        for (int i = 0; i < 3; i++) piece(pose, buffers, scarf, i + 1, 2.6, LOW + 0.5 - 1.25 * i, FRONT - 0.95, 2, 1.25, 0.5, light);
    }

    /** On its hook in the wardrobe: both ends hang down from y = 0, in front of z = 0. */
    static void hanging(PoseStack pose, MultiBufferSource buffers, Clothes scarf, int light) {
        for (int i = 0; i < 6; i++) {
            piece(pose, buffers, scarf, i, -1.7, -1 - 1.7 * i, 0.4, 2.6, 1.7, 0.7, light);
            if (i < 5) piece(pose, buffers, scarf, i + 1, 1.7, -1 - 1.7 * i, 0.4, 2.6, 1.7, 0.7, light);
        }
        piece(pose, buffers, scarf, 0, 0, 0.3, 0.5, 6, 1.4, 0.9, light);
    }

    private static void piece(PoseStack pose, MultiBufferSource buffers, Clothes scarf, int i, double x, double y, double z, double wide, double high, double deep, int light) {
        Block block = SCARVES.get(scarf).apply(i);
        if (scarf == Clothes.LIGHTS) {
            // A wire with a bulb on every piece of it.
            draw(pose, buffers, new Part(Blocks.GREEN_WOOL, x, y, z, Math.max(wide, 0.5), 0.45, Math.min(deep, 0.5) == deep || deep > 1 ? deep : 0.4), light);
            draw(pose, buffers, new Part(block, x, y - 0.4, z + (z < 0 ? -0.2 : 0.2), 1, 1.1, 1, true), light);
            return;
        }
        draw(pose, buffers, new Part(block, x, y, z, wide, high, deep), light);
        if (scarf == Clothes.TAPE) draw(pose, buffers, new Part(Blocks.BLACK_CONCRETE, x, y + high * 0.2, z, wide > deep ? 0.3 : deep > 1 ? wide + 0.1 : 0.3, high * 0.6, wide > deep ? deep + 0.1 : 0.3), light);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Part part, int light) {
        pose.pushPose();
        pose.translate(part.x / 16, part.y / 16, part.z / 16);
        RanchToys.box(pose, buffers, part.block, part.wide / 16, part.high / 16, part.deep / 16, part.glows ? LightTexture.FULL_BRIGHT : light);
        pose.popPose();
    }
}
