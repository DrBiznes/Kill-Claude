package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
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
}
