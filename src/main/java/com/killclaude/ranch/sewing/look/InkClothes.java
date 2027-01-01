package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** The Scribe, of The Fine Print: black felt, gold and paper. */
final class InkClothes implements OutfitLook {
    @Override
    public Weave scarf(ClothesTier tier) {
        return new Weave(i -> i % 3 == 0 ? Stitch.of(Blocks.GOLD_BLOCK) : Stitch.cloth(Blocks.PURPLE_WOOL), switch (tier) {
            case PLAIN -> List.of();
            case FINE -> fineRibbon();
            case GRAND -> grandRibbon();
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

    // ---- Ribbons -----------------------------------------------------------------------------------------------

    /** The end cut in a swallow's tail, a second short end and a gold page corner. */
    private static List<ClothesPart> fineRibbon() {
        return List.of(box(Blocks.GOLD_BLOCK, 2.6, 1.6, -4.1, 2.4, 0.5, 0.7), box(Blocks.PURPLE_WOOL, 1.95, 0.3, -3.95, 0.7, 0.6, 0.5).dye(),
                box(Blocks.PURPLE_WOOL, 3.25, 0.3, -3.95, 0.7, 0.6, 0.5).dye(), box(Blocks.PURPLE_WOOL, -3.3, 2.2, -3.9, 1.8, 2.6, 0.5).dye(),
                box(Blocks.PURPLE_WOOL, -3.95, 0.6, -3.9, 0.6, 0.8, 0.5).dye(), box(Blocks.PURPLE_WOOL, -2.65, 0.6, -3.9, 0.6, 0.8, 0.5).dye(),
                box(Blocks.GOLD_BLOCK, -3.3, 1.5, -4.1, 2.1, 0.5, 0.5), box(Blocks.GOLD_BLOCK, -1, 3.95, -3.95, 2, 2, 0.6).turn(0, 0, 45),
                box(Blocks.QUARTZ_BLOCK, -1, 3.95, -4.3, 1, 1, 0.5).turn(0, 0, 45));
    }

    /** A gold seal with its two ribbons, and long ones flying behind. */
    private static List<ClothesPart> grandRibbon() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.GOLD_BLOCK, -1.8, 3.5, -4.1, 3.1, 3.1, 0.6).glow(), box(Blocks.GOLD_BLOCK, -1.8, 3.5, -4.25, 3.1, 3.1, 0.6).turn(0, 0, 45).glow(),
                box(Blocks.QUARTZ_BLOCK, -1.8, 3.5, -4.65, 1.8, 1.8, 0.5).turn(0, 0, 45), box(Blocks.GOLD_BLOCK, -1.8, 3.5, -4.95, 0.9, 0.9, 0.4).glow(),
                box(Blocks.PURPLE_WOOL, -3.3, 1.65, -3.85, 1.6, 2.8, 0.4).turn(0, 0, -16).dye(), box(Blocks.PURPLE_WOOL, -0.3, 1.65, -3.95, 1.6, 2.8, 0.4).turn(0, 0, 16).dye(),
                box(Blocks.GOLD_BLOCK, 2.6, 1.3, -4.1, 2.6, 0.7, 0.8), box(Blocks.PURPLE_WOOL, 1.95, 0.35, -4, 0.7, 0.7, 0.5).dye(),
                box(Blocks.PURPLE_WOOL, 3.25, 0.35, -4, 0.7, 0.7, 0.5).dye()));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.GOLD_BLOCK, side * 6, 3.95, -3.2, 0.9, 2.2, 1));
            out.add(box(Blocks.PURPLE_WOOL, side * 7, 3.4, 4.4, 3.6, 1.8, 0.6).turn(0, 0, side * -12).dye());
            out.add(box(Blocks.PURPLE_WOOL, side * 9.9, 2.4, 4.5, 3.4, 1.7, 0.5).turn(0, 0, side * -26).dye());
            out.add(box(Blocks.GOLD_BLOCK, side * 11.7, 1.55, 4.5, 0.8, 2, 0.8).turn(0, 0, side * -26).glow());
        }
        return List.copyOf(out);
    }

    // ---- Packs -------------------------------------------------------------------------------------------------

    private static List<ClothesPart> plainBack() {
        return List.of(box(Blocks.WHITE_TERRACOTTA, 0, 7.4, 2, 10.6, 3, 3), box(Blocks.DARK_OAK_PLANKS, -6, 7.4, 2, 1.4, 1.4, 1.4), box(Blocks.DARK_OAK_PLANKS, 6, 7.4, 2, 1.4, 1.4, 1.4),
                box(Blocks.PURPLE_WOOL, 0, 7.4, 2, 1.4, 3.3, 3.3).dye(), box(Blocks.BOOKSHELF, 0, 3.2, 1.6, 7, 4.6, 2.6), box(Blocks.GOLD_BLOCK, 0, 3.2, 3.1, 1.4, 1.4, 0.5));
    }

    /** A second scroll on the first, gold knobs, and the books bound in cloth at the corners. */
    private static List<ClothesPart> fineBack() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BOOKSHELF, 0, 3.2, 1.7, 7.4, 4.8, 2.8), box(Blocks.PURPLE_WOOL, 0, 0.6, 1.8, 8.6, 1, 3.4).dye(),
                box(Blocks.WHITE_TERRACOTTA, 0, 7.6, 2.1, 11, 3.2, 3.2), box(Blocks.WHITE_TERRACOTTA, 0.6, 10.3, 1.8, 8, 2.2, 2.2).turn(0, 0, 8),
                box(Blocks.PURPLE_WOOL, 0.6, 10.3, 1.8, 1.2, 2.5, 2.5).turn(0, 0, 8).dye(), box(Blocks.GOLD_BLOCK, 0, 3.2, 3.3, 1.8, 1.8, 0.6).turn(0, 0, 45)));
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.DARK_OAK_PLANKS, side * 5.9, 7.6, 2.1, 1, 1.8, 1.8));
            out.add(box(Blocks.GOLD_BLOCK, side * 6.8, 7.6, 2.1, 1, 2.4, 2.4));
            out.add(box(Blocks.PURPLE_WOOL, side * 3, 7.6, 2.1, 1.3, 3.6, 3.6).dye());
            out.add(box(Blocks.PURPLE_WOOL, side * 4.3, 3.2, 1.9, 1.4, 5.2, 3.4).dye());
            out.add(box(Blocks.GOLD_BLOCK, side * 4.3, 5.4, 3.7, 1.1, 1.1, 0.5));
        }
        return List.copyOf(out);
    }

    /** Something lying on one half of the open book. @param out towards its outer edge, @param up up the page, @param off above the cover */
    private static ClothesPart leaf(Block block, int side, double out, double up, double off, double wide, double high, double deep) {
        double turnX = -20, turnY = side * -14, turnZ = side * 7;
        Vector3f at = new Matrix3f().rotateZYX((float) Math.toRadians(turnZ), (float) Math.toRadians(turnY), (float) Math.toRadians(turnX))
                .transform(new Vector3f((float) (side * out), (float) up, (float) off));
        return box(block, side * 3.8 + at.x, 11.8 + at.y, 3.8 + at.z, wide, high, deep).turn(turnX, turnY, turnZ);
    }

    /** A lectern of books holding one open and alight, scrolls at its sides and pages adrift. */
    private static List<ClothesPart> grandBack() {
        List<ClothesPart> out = new ArrayList<>(List.of(box(Blocks.BOOKSHELF, 0, 3.4, 1.8, 8, 5.4, 3), box(Blocks.PURPLE_WOOL, 0, 0.6, 2, 9.6, 1.2, 3.8).dye(),
                box(Blocks.DARK_OAK_PLANKS, 0, 6.5, 2.2, 9, 1, 3.8), box(Blocks.DARK_OAK_PLANKS, 0, 8.2, 2.6, 2, 3, 1.6), box(Blocks.GOLD_BLOCK, 0, 3.4, 3.5, 2, 2, 0.6).turn(0, 0, 45).glow(),
                box(Blocks.GOLD_BLOCK, 0, 12, 4.3, 0.7, 6, 1.2).turn(-20, 0, 0).glow()));
        for (int side = -1; side <= 1; side += 2) {
            // The open book, leaning back: cover, gold corners, pages and three lines of writing.
            out.add(leaf(Blocks.PURPLE_WOOL, side, 0, 0, 0, 7.6, 6.8, 0.9).dye());
            out.add(leaf(Blocks.GOLD_BLOCK, side, 3.4, 3, -0.1, 1.4, 1.4, 1.3).glow());
            out.add(leaf(Blocks.GOLD_BLOCK, side, 3.4, -3, -0.1, 1.4, 1.4, 1.3).glow());
            out.add(leaf(Blocks.OCHRE_FROGLIGHT, side, -0.3, 0.1, 0.7, 6.4, 5.6, 0.6).glow());
            for (int line = 0; line < 3; line++) out.add(leaf(Blocks.DARK_OAK_PLANKS, side, -0.3, 1.6 - 1.5 * line, 1.05, line == 2 ? 3 : 4.6, 0.5, 0.2));
            out.add(box(Blocks.WHITE_TERRACOTTA, side * 6.2, 5.2, 2.2, 2.4, 7.4, 2.4));
            out.add(box(Blocks.GOLD_BLOCK, side * 6.2, 9.3, 2.2, 3, 1, 3));
            out.add(box(Blocks.GOLD_BLOCK, side * 6.2, 1.1, 2.2, 3, 1, 3));
            out.add(box(Blocks.PURPLE_WOOL, side * 6.2, 5.6, 2.2, 2.8, 1.4, 2.8).dye());
            out.add(box(Blocks.QUARTZ_BLOCK, side * 10.4, 6.4 + side, 2.6, 2.6, 3.2, 0.4).turn(0, side * 25, side * 20).glow().moves(Motion.BOB));
            out.add(box(Blocks.OCHRE_FROGLIGHT, side * 11.2, 12 - side, 3, 2, 2.6, 0.4).turn(0, side * -20, side * -28).glow().moves(Motion.BOB));
        }
        return List.copyOf(out);
    }
}
