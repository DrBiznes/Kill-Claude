package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The Gardener, of The Terraces: moss, leaves and blossoms. */
final class GardenClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainHat();
            case FINE -> fineHat();
            case GRAND -> grandHat();
        };
    }

    private static List<ClothesPart> plainHat() {
        return List.of(box(Blocks.AZALEA_LEAVES, 0, 0.6, -3.2, 9.4, 1.2, 1.2), box(Blocks.AZALEA_LEAVES, 0, 0.6, 3.2, 9.4, 1.2, 1.2), box(Blocks.AZALEA_LEAVES, -4.1, 0.6, 0, 1.2, 1.2, 5.4),
                box(Blocks.AZALEA_LEAVES, 4.1, 0.6, 0, 1.2, 1.2, 5.4), box(Blocks.PINK_WOOL, -3.2, 1.6, -3.3, 1.8, 1.6, 1.4).dye(), box(Blocks.YELLOW_WOOL, 0, 1.9, -3.4, 2.1, 2, 1.5),
                box(Blocks.WHITE_WOOL, 3.2, 1.6, -3.3, 1.8, 1.6, 1.4), box(Blocks.LIGHT_BLUE_WOOL, -3.8, 1.5, 2.6, 1.6, 1.4, 1.6),
                box(Blocks.PINK_WOOL, 3.8, 1.5, 2.4, 1.6, 1.4, 1.6).dye(), box(Blocks.OAK_LEAVES, 1.4, 3.2, -3.2, 2, 1.6, 0.6));
    }

    /** The same ring on a bed of moss: the middle blossom has opened, and more kinds sit between the others. */
    private static List<ClothesPart> fineHat() {
        List<ClothesPart> out = new ArrayList<>(plainHat());
        out.add(box(Blocks.MOSS_BLOCK, 0, 0.35, -3.35, 10.4, 0.7, 1.7));
        out.add(box(Blocks.MOSS_BLOCK, 0, 0.35, 3.35, 10.4, 0.7, 1.7));
        out.add(box(Blocks.MOSS_BLOCK, -4.35, 0.3, 0, 1.6, 0.6, 5));
        out.add(box(Blocks.MOSS_BLOCK, 4.35, 0.3, 0, 1.6, 0.6, 5));
        // Petals round the yellow heart.
        out.add(box(Blocks.PINK_WOOL, 0, 3.7, -3.8, 1.7, 1.7, 1).dye());
        out.add(box(Blocks.PINK_WOOL, -1.75, 2.1, -3.8, 1.6, 1.8, 1).dye());
        out.add(box(Blocks.PINK_WOOL, 1.75, 2.1, -3.8, 1.6, 1.8, 1).dye());
        out.add(box(Blocks.WHITE_WOOL, 4.9, 1.3, -2.9, 1.1, 1.1, 1.1));
        out.add(box(Blocks.CHERRY_LEAVES, -4.6, 1.8, -0.6, 1.8, 1.9, 2.1).dye());
        out.add(box(Blocks.CHERRY_LEAVES, 4.6, 1.8, -0.8, 1.8, 1.9, 2.1).dye());
        out.add(box(Blocks.FLOWERING_AZALEA_LEAVES, 0, 1.6, 3.4, 2.8, 2, 1.6));
        out.add(box(Blocks.WHITE_WOOL, -4.9, 1.4, -2.9, 1.1, 1.1, 1.1));
        out.add(box(Blocks.OAK_LEAVES, -1.8, 3.3, -3, 1.6, 1.2, 0.7).turn(0, 0, 30));
        return List.copyOf(out);
    }

    /** A tall wreath: a crest of blossom in front, two sprigs with soft buds, trailing vines, petals in the air and a butterfly. */
    private static List<ClothesPart> grandHat() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.MOSS_BLOCK, 0, 0.6, -3.5, 11.6, 1.2, 1.8));
        out.add(box(Blocks.MOSS_BLOCK, 0, 0.6, 3.5, 11.6, 1.2, 1.8));
        out.add(box(Blocks.AZALEA_LEAVES, -5, 0.8, 0, 1.9, 1.5, 5.4));
        out.add(box(Blocks.AZALEA_LEAVES, 5, 0.8, 0, 1.9, 1.5, 5.4));
        // The crest.
        bloom(out, Blocks.PINK_WOOL, 0, 3.6, -3.8, 5, true);
        out.add(box(Blocks.VERDANT_FROGLIGHT, 0, 3.6, -4.55, 1.9, 1.9, 0.8).glow());
        bloom(out, Blocks.WHITE_WOOL, -4.4, 2.3, -3.9, 3, false);
        out.add(box(Blocks.YELLOW_WOOL, -4.4, 2.3, -4.6, 1, 1, 0.5));
        bloom(out, Blocks.WHITE_WOOL, 4.4, 2.3, -3.9, 3, false);
        out.add(box(Blocks.YELLOW_WOOL, 4.4, 2.3, -4.6, 1, 1, 0.5));
        out.add(box(Blocks.YELLOW_WOOL, 0, 3.6, -3.1, 1.4, 1.4, 0.6));
        // Behind and beside.
        out.add(box(Blocks.CHERRY_LEAVES, -5.3, 2.3, 0, 2.4, 2.2, 2.6).dye());
        out.add(box(Blocks.CHERRY_LEAVES, 5.3, 2.3, 0, 2.4, 2.2, 2.6).dye());
        out.add(box(Blocks.FLOWERING_AZALEA_LEAVES, 0, 2, 3.7, 3.4, 2.4, 2));
        for (int side = -1; side <= 1; side += 2) {
            // A sprig going up and out from each back corner.
            out.add(box(Blocks.OAK_LEAVES, side * 5.4, 4, 2.8, 1.4, 4.4, 1.2).turn(0, 0, -side * 24));
            out.add(box(Blocks.AZALEA_LEAVES, side * 6.9, 6.4, 2.8, 1.2, 3, 1).turn(0, 0, -side * 40));
            out.add(box(Blocks.CHERRY_LEAVES, side * 6.2, 5.2, 2.4, 2.2, 2.1, 1.8).dye());
            bloom(out, Blocks.PINK_WOOL, side * 7.8, 7.9, 2.8, 2.8, true);
            out.add(box(Blocks.PEARLESCENT_FROGLIGHT, side * 7.8, 7.9, 2.8, 1.1, 1.1, 1.3).glow());
            out.add(box(Blocks.VERDANT_FROGLIGHT, side * 5, 1.9, -2.2, 0.9, 0.9, 0.9).glow());
            // Vines down past the ears.
            out.add(box(Blocks.OAK_LEAVES, side * 5.9, -1, 1.9, 0.7, 4, 1.2).moves(Motion.SWAY));
            out.add(box(Blocks.PINK_WOOL, side * 6.05, -3.2, 1.9, 1.3, 1.2, 1.4).dye().moves(Motion.SWAY));
        }
        // Petals that have not come down yet.
        out.add(box(Blocks.PINK_WOOL, -4.2, 7.6, -2.2, 1.3, 0.5, 1).turn(20, 30, 25).dye().moves(Motion.BOB));
        out.add(box(Blocks.WHITE_WOOL, 4, 8.6, -1.4, 1.1, 0.5, 0.9).turn(-15, -20, -30).moves(Motion.BOB));
        out.add(box(Blocks.PINK_WOOL, 2.6, 6.4, -3, 1, 0.5, 0.9).turn(10, 50, -20).dye().moves(Motion.BOB));
        butterfly(out, 8.4);
        return List.copyOf(out);
    }

    /** Over the middle of the head, its wings beating about the upright through it. */
    private static void butterfly(List<ClothesPart> out, double y) {
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.WHITE_WOOL, side * 1.35, y + 0.6, 0, 2.3, 1.9, 0.4).turn(0, 0, side * 28).moves(Motion.FLAP));
            out.add(box(Blocks.PINK_WOOL, side * 1.1, y - 0.85, 0.05, 1.6, 1.3, 0.3).turn(0, 0, -side * 20).dye().moves(Motion.FLAP));
        }
        out.add(box(Blocks.BROWN_WOOL, 0, y, 0, 0.5, 2.2, 0.6));
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> new Weave(i -> i % 4 == 2 ? Stitch.cloth(Blocks.PINK_WOOL) : Stitch.of(Blocks.MOSS_BLOCK), List.of());
            case FINE -> new Weave(i -> i % 4 == 2 ? Stitch.cloth(Blocks.PINK_WOOL) : Stitch.of(i % 2 == 0 ? Blocks.MOSS_BLOCK : Blocks.AZALEA_LEAVES), fineScarf());
            case GRAND -> new Weave(i -> i % 2 == 0 ? Stitch.cloth(Blocks.CHERRY_LEAVES) : Stitch.of(Blocks.MOSS_BLOCK), grandScarf());
        };
    }

    /** A second vine braided over the first, and a blossom where it is tied. */
    private static List<ClothesPart> fineScarf() {
        List<ClothesPart> out = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            out.add(box(Blocks.FLOWERING_AZALEA_LEAVES, -4.6 + 1.6 * i, i % 2 == 0 ? 4.6 : 3.4, -3.85, 1.7, 0.8, 0.5).turn(0, 0, i % 2 == 0 ? -25 : 25));
        }
        bloom(out, Blocks.PINK_WOOL, -3.4, 4, -4.3, 2.6, true);
        out.add(box(Blocks.YELLOW_WOOL, -3.4, 4, -4.85, 0.9, 0.9, 0.5));
        out.add(box(Blocks.WHITE_WOOL, 2.6, 0.9, -4.55, 1.5, 1.4, 0.6));
        return List.copyOf(out);
    }

    /** A garland: a great corsage on one shoulder, blossoms all round, soft buds and two trailing vines. */
    private static List<ClothesPart> grandScarf() {
        List<ClothesPart> out = new ArrayList<>();
        // The corsage, and its leaves fanning out.
        bloom(out, Blocks.PINK_WOOL, -4.6, 4.1, -4.6, 3.6, true);
        out.add(box(Blocks.VERDANT_FROGLIGHT, -4.6, 4.1, -5.25, 1.3, 1.3, 0.7).glow());
        out.add(box(Blocks.OAK_LEAVES, -6.7, 5.1, -3.7, 3.2, 1.4, 0.6).turn(0, 0, -30));
        out.add(box(Blocks.AZALEA_LEAVES, -6.7, 2.7, -3.6, 3, 1.3, 0.6).turn(0, 0, 32));
        // Smaller ones to the other side, the back and both flanks.
        bloom(out, Blocks.WHITE_WOOL, 4.6, 3.9, -4.2, 2.4, false);
        out.add(box(Blocks.YELLOW_WOOL, 4.6, 3.9, -4.75, 0.8, 0.8, 0.5));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.WHITE_WOOL, side * 5.9, 4.3, -0.8, 0.9, 1.5, 1.5));
            out.add(box(Blocks.PINK_WOOL, side * 5.9, 3.6, 2.2, 1, 1.7, 1.7).dye());
            out.add(box(Blocks.PEARLESCENT_FROGLIGHT, side * 6, 2.6, 0.6, 0.8, 0.8, 0.8).glow());
        }
        // Trailing ends.
        out.add(box(Blocks.OAK_LEAVES, -2.7, 1.9, -4.1, 0.9, 2.8, 0.4).moves(Motion.SWAY));
        out.add(box(Blocks.PINK_WOOL, -2.7, 0.75, -4.25, 1.4, 1.1, 0.5).dye().moves(Motion.SWAY));
        out.add(box(Blocks.WHITE_WOOL, 2.6, 0.9, -4.55, 1.8, 1.5, 0.6));
        out.add(box(Blocks.VERDANT_FROGLIGHT, 2.6, 0.9, -5, 0.6, 0.6, 0.4).glow());
        return List.copyOf(out);
    }

    /** Four petals as a cross, seen from the front or from behind. */
    private static void bloom(List<ClothesPart> out, Block petals, double x, double y, double z, double size, boolean dyed) {
        ClothesPart across = box(petals, x, y, z, size, size * 0.5, 0.6), up = box(petals, x, y, z, size * 0.5, size, 0.85);
        out.add(dyed ? across.dye() : across);
        out.add(dyed ? up.dye() : up);
    }
}
