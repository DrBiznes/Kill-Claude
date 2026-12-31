package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Snowbound, of Cold Storage: fur, wool and ice. */
final class FrostClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainHat();
            case FINE -> fineHat();
            case GRAND -> grandHat();
        };
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 2 == 0 ? Stitch.cloth(Blocks.LIGHT_BLUE_WOOL) : Stitch.of(Blocks.WHITE_WOOL), switch (tier) {
            case PLAIN -> List.of();
            case FINE -> fineMuffler();
            case GRAND -> grandMuffler();
        });
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainWings();
            case FINE -> fineWings();
            case GRAND -> grandWings();
        };
    }

    // ---- Hoods -------------------------------------------------------------------------------------------------

    private static List<ClothesPart> plainHat() {
        return List.of(box(Blocks.BLUE_WOOL, 0, 0.9, 0.6, 11, 1.8, 8).dye(), box(Blocks.BLUE_WOOL, 0, 2.8, 1, 8.6, 2, 6).dye(), box(Blocks.WHITE_WOOL, 0, 0.8, -3.9, 11.4, 2, 1.4),
                box(Blocks.WHITE_WOOL, -5.6, -2, -3.6, 1.6, 4.6, 1.6), box(Blocks.WHITE_WOOL, 5.6, -2, -3.6, 1.6, 4.6, 1.6), box(Blocks.BLUE_WOOL, -5.6, -2.4, 0.6, 1.2, 5, 7).dye(),
                box(Blocks.BLUE_WOOL, 5.6, -2.4, 0.6, 1.2, 5, 7).dye(), box(Blocks.BLUE_WOOL, 0, -2.4, 4.6, 11, 5.4, 1).dye(), box(Blocks.WHITE_WOOL, 0, 4.8, 1.6, 3, 2.4, 3));
    }

    /** Fur on every edge, a gem of ice on the brow and a snowball on top. */
    private static List<ClothesPart> fineHat() {
        List<ClothesPart> out = new ArrayList<>(plainHat().subList(0, 8));
        tufts(out);
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.SNOW_BLOCK, side * 5.8, -4.7, 0.6, 1.7, 1.2, 7.4));
            out.add(box(Blocks.SNOW_BLOCK, side * 4.6, 2, 1, 0.9, 0.9, 6.4));
            out.add(box(Blocks.PACKED_ICE, side * 5.8, -5, -3.6, 1.1, 1.6, 1.1));
        }
        out.add(box(Blocks.SNOW_BLOCK, 0, -4.9, 4.7, 11.4, 1.1, 1.4));
        out.add(box(Blocks.PACKED_ICE, 0, 2.2, -4.95, 1.9, 1.9, 0.6).turn(0, 0, 45));
        out.add(box(Blocks.SEA_LANTERN, 0, 2.2, -5.3, 0.9, 0.9, 0.4).turn(0, 0, 45));
        out.add(box(Blocks.SNOW_BLOCK, 0, 5.4, 1.6, 3.2, 3, 3.2));
        out.add(box(Blocks.WHITE_WOOL, 0, 5.4, 1.6, 4.2, 1.8, 1.8));
        out.add(box(Blocks.WHITE_WOOL, 0, 5.5, 1.6, 1.8, 1.8, 4.2));
        out.add(box(Blocks.WHITE_WOOL, 0, 5.6, 1.6, 2, 3.9, 2));
        return List.copyOf(out);
    }

    /** Uneven tufts along the fur of the brow. */
    private static void tufts(List<ClothesPart> out) {
        double[][] all = {{-4.9, 1.3, 1.6}, {-2.6, 1.8, 2}, {0, 1.5, 1.8}, {2.7, 1.9, 1.7}, {4.9, 1.2, 1.5}};
        for (int i = 0; i < all.length; i++) out.add(box(Blocks.SNOW_BLOCK, all[i][0], all[i][1], -4.2 - 0.11 * (i & 1), all[i][2], 1.2, 1.4));
    }

    /** A crown of icicles on the fur, and a snowflake turning over it. */
    private static List<ClothesPart> grandHat() {
        List<ClothesPart> out = new ArrayList<>(plainHat().subList(0, 8));
        tufts(out);
        // The crown's band, open in the middle so that the hood's colour shows.
        out.add(box(Blocks.SNOW_BLOCK, 0, 3.6, -1.9, 9.2, 1.1, 1));
        out.add(box(Blocks.SNOW_BLOCK, 0, 3.6, 3.9, 9.2, 1.1, 1));
        out.add(box(Blocks.SNOW_BLOCK, -4.4, 3.5, 1, 1, 1.1, 6));
        out.add(box(Blocks.SNOW_BLOCK, 4.4, 3.5, 1, 1, 1.1, 6));
        // Tall in front, lower at the sides and behind.
        icicle(out, 0, -2, 6, 0);
        for (int side = -1; side <= 1; side += 2) {
            icicle(out, side * 3, -1.9, 4.6, side * -13);
            icicle(out, side * 4.8, 0.6, 3.4, side * -30);
            icicle(out, side * 3.2, 3.8, 3.8, side * -16);
            out.add(box(Blocks.SNOW_BLOCK, side * 5.8, -4.7, 0.6, 1.7, 1.2, 7.4));
            out.add(box(Blocks.PACKED_ICE, side * 6, -5.7, -3.6, 1.2, 2.2, 1.2));
        }
        out.add(box(Blocks.PACKED_ICE, 0, 2.5, -5.05, 2.4, 2.4, 0.6).turn(0, 0, 45));
        out.add(box(Blocks.SEA_LANTERN, 0, 2.5, -5.4, 1.3, 1.3, 0.5).turn(0, 0, 45).glow());
        // The snowflake: six arms flat and one bar through them.
        for (int i = 0; i < 3; i++) out.add(box(Blocks.QUARTZ_BLOCK, 0, 10.9, 0.6, 4.6, 0.5 + 0.12 * i, 0.6).turn(0, 60 * i, 0).moves(Motion.SPIN));
        for (int i = 0; i < 2; i++) out.add(box(Blocks.QUARTZ_BLOCK, 0, 10.9, 0.6, 0.6, 3 - 1.2 * i, 0.6 + 1.6 * i).turn(0, 30, 0).moves(Motion.SPIN));
        out.add(box(Blocks.SEA_LANTERN, 0, 10.9, 0.6, 1.5, 1.5, 1.5).glow().moves(Motion.SPIN));
        return List.copyOf(out);
    }

    /** An icicle standing on the hood, leaning by {@code lean} degrees: a block of ice with a lit point. */
    private static void icicle(List<ClothesPart> out, double x, double z, double high, double lean) {
        double sin = -Math.sin(Math.toRadians(lean)), cos = Math.cos(Math.toRadians(lean)), foot = 3, low = high * 0.6, point = high * 0.45, at = low + point / 2 - 0.1;
        out.add(box(Blocks.PACKED_ICE, x + sin * low / 2, foot + cos * low / 2, z, 1.7, low, 1.7).turn(0, 0, lean));
        out.add(box(Blocks.SEA_LANTERN, x + sin * at, foot + cos * at, z, 0.85, point, 0.85).turn(0, 0, lean).glow());
    }

    // ---- Mufflers ----------------------------------------------------------------------------------------------

    /** An ice brooch, and tufts on the end. */
    private static List<ClothesPart> fineMuffler() {
        return List.of(box(Blocks.SNOW_BLOCK, -2.2, 3.95, -3.9, 2.4, 2.4, 0.5).turn(0, 0, 45), box(Blocks.PACKED_ICE, -2.2, 3.95, -4.2, 1.8, 1.8, 0.5),
                box(Blocks.SEA_LANTERN, -2.2, 3.95, -4.5, 0.8, 0.8, 0.4), box(Blocks.SNOW_BLOCK, 2.6, 1.1, -4.1, 2.4, 0.6, 0.9),
                box(Blocks.WHITE_WOOL, 1.9, 0.35, -3.95, 0.6, 0.7, 0.6), box(Blocks.WHITE_WOOL, 3.3, 0.35, -3.95, 0.6, 0.7, 0.6),
                box(Blocks.LIGHT_BLUE_WOOL, -3.9, 2.3, -3.9, 1.8, 2.4, 0.5).dye(), box(Blocks.SNOW_BLOCK, -3.9, 0.9, -3.95, 2.1, 0.6, 0.7));
    }

    /** Wound twice, two long ends, streamers behind and a snowflake for a clasp. */
    private static List<ClothesPart> grandMuffler() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.SNOW_BLOCK, 0, 4.95, 4.6, 11.6, 1.2, 1.4));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.SNOW_BLOCK, side * 5.8, 4.7, 1.9, 1, 0.9, 5));
            // Streamers, flung out to the sides.
            out.add(box(Blocks.LIGHT_BLUE_WOOL, side * 7.4, 3.5, 3.4, 4, 2, 0.9).turn(0, 0, side * -15).dye());
            out.add(box(Blocks.WHITE_WOOL, side * 10.3, 2.6, 3.4, 2.4, 1.9, 0.8).turn(0, 0, side * -22));
            out.add(box(Blocks.LIGHT_BLUE_WOOL, side * 11.7, 2.1, 3.4, 1.6, 1.8, 0.7).turn(0, 0, side * -28).dye());
        }
        out.add(box(Blocks.LIGHT_BLUE_WOOL, -3.6, 2.4, -4, 2.2, 2.6, 0.6).dye());
        out.add(box(Blocks.WHITE_WOOL, -3.6, 1.1, -4.1, 2.4, 0.8, 0.7));
        for (double x : new double[] {-4.3, -2.9, 1.9, 3.3}) out.add(box(Blocks.SNOW_BLOCK, x, 0.65, -4.1, 0.8, 1.1, 0.6).moves(Motion.SWAY));
        out.add(box(Blocks.LIGHT_BLUE_WOOL, 2.6, 1.6, -4.15, 2.5, 1, 0.6).dye());
        // The snowflake: three bars, each a hair before the last.
        for (int i = 0; i < 3; i++) out.add(box(Blocks.QUARTZ_BLOCK, -1.9, 3.4, -4.2 - 0.12 * i, 3.8, 0.55, 0.5).turn(0, 0, 90 + 60 * i));
        out.add(box(Blocks.SEA_LANTERN, -1.9, 3.4, -4.75, 1.3, 1.3, 0.5).turn(0, 0, 45).glow());
        return List.copyOf(out);
    }

    // ---- Wings -------------------------------------------------------------------------------------------------

    private static List<ClothesPart> plainWings() {
        return List.of(box(Blocks.PACKED_ICE, -3.4, 6, 1, 4, 3, 0.8), box(Blocks.PACKED_ICE, 3.4, 6, 1, 4, 3, 0.8), box(Blocks.BLUE_ICE, -7, 7.8, 1.3, 3.4, 4.6, 0.7).dye(),
                box(Blocks.BLUE_ICE, 7, 7.8, 1.3, 3.4, 4.6, 0.7).dye(), box(Blocks.PACKED_ICE, -9.6, 9.8, 1.5, 2, 4, 0.6), box(Blocks.PACKED_ICE, 9.6, 9.8, 1.5, 2, 4, 0.6),
                box(Blocks.SNOW_BLOCK, -5.4, 4.2, 1.2, 2.4, 1.6, 0.8), box(Blocks.SNOW_BLOCK, 5.4, 4.2, 1.2, 2.4, 1.6, 0.8), box(Blocks.SEA_LANTERN, 0, 5.8, 1, 1.6, 1.6, 1).glow());
    }

    /** Five feathers a side, hanging from a ridge of snow. */
    private static List<ClothesPart> fineWings() {
        List<ClothesPart> out = new ArrayList<>();
        // Where each one grows from the ridge, the way it points and how long it is.
        double[][] feathers = {{2.8, 7, -78, 4.2}, {4.3, 8.7, -68, 5.6}, {5.9, 10.2, -55, 6.4}, {7.4, 11.1, -37, 5.6}, {8.4, 11.6, -4, 3.4}};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < feathers.length; i++) {
                double[] f = feathers[i];
                double z = 1.2 + 0.13 * i;
                ClothesPart feather = along(i % 2 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE, side, f[0], f[1], f[2], 0, f[3], 2.2, z, 0.7);
                out.add(i % 2 == 0 ? feather.dye() : feather);
                out.add(along(Blocks.SNOW_BLOCK, side, f[0], f[1], f[2], f[3] - 1, 1.5, 1.3, z, 0.95));
            }
            out.add(along(Blocks.SNOW_BLOCK, side, 1.6, 6.2, 45, 0, 6.4, 1.6, 2.1, 0.9));
            out.add(along(Blocks.SNOW_BLOCK, side, 5.8, 10.4, 20, 0, 3.6, 1.3, 2.2, 0.9));
        }
        out.add(box(Blocks.PACKED_ICE, 0, 6.4, 1.2, 3, 3, 1.6).turn(0, 0, 45));
        out.add(box(Blocks.SEA_LANTERN, 0, 6.4, 2.2, 1.6, 1.6, 0.8).turn(0, 0, 45).glow());
        return List.copyOf(out);
    }

    /** Seven long feathers a side, each lit along its middle, and they beat. */
    private static List<ClothesPart> grandWings() {
        List<ClothesPart> out = new ArrayList<>();
        double[][] feathers = {{2.8, 7.6, -80, 5.6}, {4.2, 9.3, -73, 7.2}, {5.6, 10.9, -64, 8.6}, {6.8, 12.2, -55, 8.4}, {7.6, 12.9, -44, 5.8}, {8.7, 13.3, -20, 3.6}, {9.1, 13.5, 17, 3.2}};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < feathers.length; i++) {
                double[] f = feathers[i];
                double z = 1.6 + 0.13 * i;
                ClothesPart feather = along(i % 2 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE, side, f[0], f[1], f[2], 0, f[3], 2.2, z, 0.6);
                out.add((i % 2 == 0 ? feather.dye() : feather).moves(Motion.FLAP));
                out.add(along(Blocks.SEA_LANTERN, side, f[0], f[1], f[2], f[3] * 0.35, f[3] * 0.72, 0.7, z, 0.9).glow().moves(Motion.FLAP));
            }
            // Short ones over the roots of the long.
            for (int i = 1; i < 4; i++) {
                double[] f = feathers[i];
                out.add(along(Blocks.PACKED_ICE, side, f[0], f[1], f[2] + 6, 0, 3.6, 2.4, 2.45 + 0.12 * i, 0.6).moves(Motion.FLAP));
            }
            out.add(along(Blocks.SNOW_BLOCK, side, 1.4, 6.6, 47, 0, 6.8, 2, 2.9, 0.9).moves(Motion.FLAP));
            out.add(along(Blocks.SNOW_BLOCK, side, 5.6, 11.3, 25, 0, 5.4, 1.6, 3.05, 0.9).moves(Motion.FLAP));
        }
        out.add(box(Blocks.PACKED_ICE, 0, 7, 2, 3.8, 3.8, 2).turn(0, 0, 45));
        out.add(box(Blocks.SEA_LANTERN, 0, 7, 3.3, 2.2, 2.2, 0.9).turn(0, 0, 45).glow());
        out.add(box(Blocks.QUARTZ_BLOCK, 0, 7, 3.5, 0.6, 5.4, 0.6));
        out.add(box(Blocks.QUARTZ_BLOCK, 0, 7, 3.65, 5.4, 0.6, 0.6));
        return List.copyOf(out);
    }

    /**
     * A stretch of a wing: a feather, or a bone of it.
     *
     * @param side -1 or 1
     * @param x    where it starts, as on the right wing, like y
     * @param way  degrees it points up from level
     * @param from how far out from there this stretch begins
     */
    private static ClothesPart along(Block block, int side, double x, double y, double way, double from, double length, double high, double z, double deep) {
        double out = from + length / 2, angle = Math.toRadians(way);
        return box(block, side * (x + Math.cos(angle) * out), y + Math.sin(angle) * out, z, length, high, deep).turn(0, 0, side * way);
    }
}
