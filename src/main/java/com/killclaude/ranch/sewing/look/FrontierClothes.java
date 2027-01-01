package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The Deputy, of The Frontier: felt, leather and a star. */
final class FrontierClothes implements OutfitLook {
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
        return new Weave(i -> i % 4 == 1 ? Stitch.of(Blocks.WHITE_WOOL) : Stitch.cloth(Blocks.RED_WOOL), switch (tier) {
            case PLAIN -> List.of();
            case FINE -> fineBandana();
            case GRAND -> grandBandana();
        });
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainBack();
            case FINE -> fineBack();
            case GRAND -> grandBack();
        };
    }

    // ---- Hats --------------------------------------------------------------------------------------------------

    private static List<ClothesPart> plainHat() {
        return List.of(box(Blocks.BROWN_WOOL, 0, 0.4, 0, 13, 0.8, 9.6), box(Blocks.BROWN_WOOL, -6, 1.3, 0, 1.6, 1.2, 8), box(Blocks.BROWN_WOOL, 6, 1.3, 0, 1.6, 1.2, 8),
                box(Blocks.BROWN_WOOL, 0, 2.8, 0, 7, 4, 6), box(Blocks.BLACK_WOOL, 0, 1.6, 0, 7.4, 1.2, 6.4).dye(), box(Blocks.GOLD_BLOCK, 0, 2.2, -3.4, 2, 2, 0.6).glow(),
                box(Blocks.BROWN_WOOL, -2, 5.4, 0, 2.6, 1.4, 6), box(Blocks.BROWN_WOOL, 2, 5.4, 0, 2.6, 1.4, 6));
    }

    /** A wider band with a braid over it, a stitched brim and a star for the badge. */
    private static List<ClothesPart> fineHat() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BROWN_WOOL, 0, 0.4, 0, 13.6, 0.8, 10), box(Blocks.BROWN_WOOL, 0, 3, 0, 7, 4.4, 6),
                box(Blocks.BROWN_WOOL, -2, 5.8, 0, 2.6, 1.4, 6), box(Blocks.BROWN_WOOL, 2, 5.8, 0, 2.6, 1.4, 6), box(Blocks.RED_WOOL, 0, 2, 0, 7.4, 2, 6.4).dye()));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.BROWN_WOOL, side * 6.3, 1.4, 0, 1.6, 1.4, 8.4));
            out.add(box(Blocks.STRIPPED_OAK_LOG, side * 6.3, 2.2, 0, 0.6, 0.4, 8.7));
            // The stitching along the front and the back of the brim.
            out.add(box(Blocks.STRIPPED_OAK_LOG, 0, 0.9, side * 4.7, 11, 0.4, 0.5));
            out.add(box(Blocks.STRIPPED_OAK_LOG, side * 2.6, 3.1, -3.2, 1.6, 0.5, 0.5));
        }
        for (int i = -1; i <= 1; i++) out.add(box(Blocks.OCHRE_FROGLIGHT, i * 2.7, 1.5, -3.35, 0.8, 0.8, 0.4).turn(0, 0, 45));
        star(out, Blocks.GOLD_BLOCK, 0, 2.7, -3.55, 1.9, false);
        out.replaceAll(p -> p.block() == Blocks.GOLD_BLOCK ? p.glow() : p);
        return List.copyOf(out);
    }

    /** Ten gallons, a star one sees from across the street and a feather. */
    private static List<ClothesPart> grandHat() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BROWN_WOOL, 0, 0.5, 0, 15.4, 1, 11.2), box(Blocks.BROWN_WOOL, 0, 4.6, 0, 8, 7.2, 6.6),
                box(Blocks.RED_WOOL, 0, 2.2, 0, 8.4, 2.4, 7).dye(), box(Blocks.GOLD_BLOCK, 0, 3.6, 0, 8.6, 0.5, 7.2),
                box(Blocks.BROWN_WOOL, -2.3, 8.8, 0, 3, 1.8, 6.6), box(Blocks.BROWN_WOOL, 2.3, 8.8, 0, 3, 1.8, 6.6)));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.BROWN_WOOL, side * 8.1, 1.5, 0, 2.8, 1.1, 10).turn(0, 0, side * 35));
            out.add(box(Blocks.GOLD_BLOCK, side * 9.3, 2.5, 0, 0.8, 0.8, 10.2).turn(0, 0, side * 35));
            out.add(box(Blocks.RED_WOOL, 0, 0.8, side * 5.6, 15, 0.9, 0.6).dye());
            out.add(box(Blocks.GOLD_BLOCK, side * 3, 2.2, -3.6, 0.9, 0.9, 0.5).turn(0, 0, 45).glow());
        }
        star(out, Blocks.GOLD_BLOCK, 0, 4.6, -3.85, 2.9, true);
        // The feather, stacked and bent back.
        out.add(box(Blocks.WHITE_WOOL, 4.6, 4.8, 1, 1, 2.8, 0.8).turn(0, 0, -15).moves(Motion.BOB));
        out.add(box(Blocks.RED_WOOL, 5.4, 7, 1.4, 1.8, 2.8, 0.7).turn(0, 0, -24).dye().moves(Motion.BOB));
        out.add(box(Blocks.RED_WOOL, 6.6, 9.2, 1.8, 2.2, 2.8, 0.6).turn(0, 0, -36).dye().moves(Motion.BOB));
        out.add(box(Blocks.WHITE_WOOL, 8.1, 10.9, 2.2, 1.5, 2.6, 0.5).turn(0, 0, -50).moves(Motion.BOB));
        out.add(box(Blocks.GOLD_BLOCK, 4.3, 4, 1, 1.4, 1.4, 1.2).glow());
        return List.copyOf(out);
    }

    /**
     * Five points round a middle, every box a hair off the others, so that none flickers.
     *
     * @param grand it shines, and each point narrows to a tip
     */
    private static void star(List<ClothesPart> out, Block block, double x, double y, double z, double reach, boolean grand) {
        for (int i = 0; i < 5; i++) {
            double way = Math.toRadians(90 + 72 * i), cos = Math.cos(way), sin = Math.sin(way), front = z - 0.11 * i, at = grand ? 0.34 : 0.48;
            ClothesPart point = box(block, x + cos * reach * at, y + sin * reach * at, front, reach * (grand ? 0.68 : 1), reach * 0.42, 0.5).turn(0, 0, 90 + 72 * i);
            out.add(grand ? point.glow() : point);
            if (grand) out.add(box(block, x + cos * reach * 0.84, y + sin * reach * 0.84, front, reach * 0.48, reach * 0.2, 0.28).turn(0, 0, 90 + 72 * i).glow());
        }
        ClothesPart middle = box(block, x, y, z - 0.57, reach * 0.66, reach * 0.66, 0.5);
        out.add(grand ? middle.glow() : middle);
    }

    // ---- Bandanas ----------------------------------------------------------------------------------------------

    /** The cloth's point under the chin, with a tin star on it. */
    private static List<ClothesPart> fineBandana() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.RED_WOOL, -1.8, 2.8, -3.9, 6, 1.4, 0.5).dye(), box(Blocks.RED_WOOL, -1.8, 1.6, -3.8, 3.8, 1.2, 0.5).dye(),
                box(Blocks.RED_WOOL, -1.8, 0.6, -3.9, 1.8, 0.9, 0.5).dye(),
                // The knot behind and its two ends.
                box(Blocks.RED_WOOL, 0, 4, 5, 2.2, 2, 1).dye(), box(Blocks.RED_WOOL, -1.6, 2.6, 5.1, 1.4, 2.8, 0.6).turn(0, 0, -25).dye(),
                box(Blocks.RED_WOOL, 1.6, 2.6, 5.2, 1.4, 2.8, 0.6).turn(0, 0, 25).dye()));
        star(out, Blocks.IRON_BLOCK, -1.8, 2.8, -4.2, 1.8, false);
        return List.copyOf(out);
    }

    private static List<ClothesPart> grandBandana() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.RED_WOOL, -1.9, 3, -3.9, 8.4, 1.5, 0.5).dye(), box(Blocks.RED_WOOL, -1.9, 1.8, -3.8, 5.8, 1.2, 0.5).dye(),
                box(Blocks.RED_WOOL, -1.9, 0.9, -3.9, 3, 0.9, 0.5).dye(),
                // The clasp.
                box(Blocks.GOLD_BLOCK, -1.9, 4.1, -4.3, 3.4, 2, 0.7).glow(), box(Blocks.GOLD_BLOCK, -1.9, 4.1, -4.55, 1.5, 1.5, 0.5).turn(0, 0, 45).glow(),
                box(Blocks.RED_WOOL, 0, 4.2, 5.2, 3, 2.4, 1.4).dye()));
        // Fringe down both edges of the point.
        double[][] fringe = {{-5.6, 1.8}, {-4.5, 1}, {-3.2, 0.4}, {-1.9, 0.35}, {-0.6, 0.4}, {0.7, 1}};
        for (double[] at : fringe) out.add(box(Blocks.SPRUCE_PLANKS, at[0], at[1] + 0.3, -4.3, 0.45, 1.2, 0.4).moves(Motion.SWAY));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.GOLD_BLOCK, side * 6, 3.95, -3.2, 0.9, 2.2, 1));
            out.add(box(Blocks.RED_WOOL, side * 3, 2.8, 5.4 + side * 0.15, 2, 4.6, 0.6).turn(0, 0, side * 35).dye());
            out.add(box(Blocks.WHITE_WOOL, side * 4.3, 0.95, 5.4 + side * 0.15, 2.2, 0.7, 0.8).turn(0, 0, side * 35));
        }
        return List.copyOf(out);
    }

    // ---- Packs -------------------------------------------------------------------------------------------------

    private static List<ClothesPart> plainBack() {
        return List.of(box(Blocks.BROWN_WOOL, 0, 3.4, 1.4, 7, 5.6, 2.4).dye(), box(Blocks.HAY_BLOCK, 0, 7.6, 1.8, 11, 3, 3), box(Blocks.BLACK_WOOL, -3, 7.6, 1.8, 0.8, 3.3, 3.3),
                box(Blocks.BLACK_WOOL, 3, 7.6, 1.8, 0.8, 3.3, 3.3), box(Blocks.IRON_BLOCK, 2.6, 3, 3, 2, 2.4, 1), box(Blocks.GOLD_BLOCK, -2, 4.4, 2.8, 1.2, 1.2, 0.5));
    }

    /** A flap with two buckles, a bedroll with its ends and straps, a lantern and a tin cup. */
    private static List<ClothesPart> fineBack() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BROWN_WOOL, 0, 3.4, 1.5, 7.6, 5.8, 2.6).dye(), box(Blocks.DARK_OAK_PLANKS, 0, 4.9, 2.9, 8, 2.6, 0.6),
                box(Blocks.HAY_BLOCK, 0, 7.9, 2, 11.6, 3.2, 3.2)));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.RED_WOOL, side * 6.1, 7.9, 2, 1.2, 3.6, 3.6).dye());
            out.add(box(Blocks.DARK_OAK_PLANKS, side * 3.2, 7.9, 2, 0.9, 3.6, 3.6));
            out.add(box(Blocks.DARK_OAK_PLANKS, side * 2.4, 3.4, 3.1, 0.9, 4, 0.5));
            out.add(box(Blocks.GOLD_BLOCK, side * 2.4, 3.8, 3.45, 1.3, 1.2, 0.5));
        }
        lantern(out, 5.6, 1.2, 2.4, false);
        out.add(box(Blocks.DARK_OAK_PLANKS, 4.6, 5.6, 2.4, 2.6, 0.5, 0.5));
        out.add(box(Blocks.DARK_OAK_PLANKS, -4.6, 5, 2.4, 2, 0.5, 0.5));
        out.add(box(Blocks.IRON_BLOCK, -5.2, 3.6, 2.4, 2.2, 2.4, 2.2).moves(Motion.SWAY));
        return List.copyOf(out);
    }

    /** Saddlebags, two blankets rolled, a coil of rope and a lit lantern. */
    private static List<ClothesPart> grandBack() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BROWN_WOOL, 0, 3.6, 1.8, 8, 6.2, 3.2).dye(), box(Blocks.DARK_OAK_PLANKS, 0, 5.4, 3.5, 8.4, 2.8, 0.7),
                box(Blocks.HAY_BLOCK, 0, 12.3, 2.2, 11, 2.8, 2.8)));
        star(out, Blocks.GOLD_BLOCK, 0, 4, 4.5, 1.8, false);
        out.replaceAll(p -> p.block() == Blocks.GOLD_BLOCK ? p.glow() : p);
        // The striped blanket.
        for (int i = -3; i <= 3; i++) {
            boolean dyed = i % 2 == 0;
            ClothesPart part = box(dyed ? Blocks.RED_WOOL : Blocks.WHITE_WOOL, i * 2.2, 9, 2.6, 2.2, dyed ? 4.2 : 4, dyed ? 4.2 : 4);
            out.add(dyed ? part.dye() : part);
        }
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.GOLD_BLOCK, side * 7.9, 9, 2.6, 0.6, 2, 2));
            out.add(box(Blocks.DARK_OAK_PLANKS, side * 3.3, 9, 2.6, 0.9, 4.5, 4.5));
            out.add(box(Blocks.DARK_OAK_PLANKS, side * 3.3, 12.3, 2.2, 0.9, 3.2, 3.2));
            out.add(box(Blocks.SPRUCE_PLANKS, side * 5.4, 3.4, 2, 2.8, 5, 3));
            out.add(box(Blocks.RED_WOOL, side * 5.4, 5.1, 2.15, 3.2, 2, 3.4).dye());
            out.add(box(Blocks.GOLD_BLOCK, side * 5.4, 4, 4, 1.1, 1.2, 0.5));
        }
        // A coil of rope, on a peg to the left.
        out.add(box(Blocks.DARK_OAK_PLANKS, -8.2, 6.6, 2.6, 3.8, 0.7, 0.7));
        out.add(box(Blocks.STRIPPED_OAK_LOG, -9.4, 6.3, 2.6, 2.6, 1.1, 1.8));
        out.add(box(Blocks.STRIPPED_OAK_LOG, -9.4, 2.1, 2.6, 2.6, 1.1, 1.8));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.STRIPPED_OAK_LOG, -9.4 + side * 1.8, 4.2, 2.7, 1.1, 2.6, 1.6));
            out.add(box(Blocks.STRIPPED_OAK_LOG, -9.4 + side * 1.35, 4.2 + side * 1.55, 2.5, 1.1, 1.7, 1.5).turn(0, 0, 45));
            out.add(box(Blocks.STRIPPED_OAK_LOG, -9.4 - side * 1.35, 4.2 + side * 1.55, 2.48, 1.1, 1.7, 1.4).turn(0, 0, -45));
        }
        out.add(box(Blocks.DARK_OAK_PLANKS, 8.9, 7.6, 3, 3.6, 0.9, 0.9));
        lantern(out, 10, 3.6, 3, true);
        return List.copyOf(out);
    }

    /** A cap, its light and a foot, with a ring on top. @param y the light's middle */
    private static void lantern(List<ClothesPart> out, double x, double y, double z, boolean big) {
        double s = big ? 1.3 : 1;
        ClothesPart light = box(Blocks.OCHRE_FROGLIGHT, x, y + 1.2, z, 2 * s, 2.2 * s, 2 * s);
        out.add(big ? light.glow() : light);
        out.add(box(Blocks.IRON_BLOCK, x, y + 1.2 + 1.35 * s, z, 2.5 * s, 0.7, 2.5 * s));
        out.add(box(Blocks.IRON_BLOCK, x, y + 1.2 - 1.3 * s, z, 2.3 * s, 0.6, 2.3 * s));
        out.add(box(Blocks.IRON_BLOCK, x, y + 1.6 + 1.75 * s, z, 0.7, 1, 0.7));
    }
}
