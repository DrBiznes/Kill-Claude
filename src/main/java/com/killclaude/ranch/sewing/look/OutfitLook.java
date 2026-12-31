package com.killclaude.ranch.sewing.look;

import com.killclaude.subagent.ClothesTier;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.world.level.block.Block;

/**
 * One world's outfit in its three tiers. Each tier is the same piece made richer: whoever sees it knows both the piece and how good it is.
 *
 * <p>The body is ten wide (x -5 to 5), seven high and seven deep (z -3 to 4). Its face is on the front, at -z.
 */
public interface OutfitLook {
    /** Standing on y = 0, over the middle of the head. Nothing for a hat that is a {@link Wardrobe.Model}, as with the back. */
    default List<ClothesPart> hat(ClothesTier tier) {
        return List.of();
    }

    Weave scarf(ClothesTier tier);

    /** Against the back face at z = 0, out towards +z; y as on the body, whose top is at 10. */
    default List<ClothesPart> back(ClothesTier tier) {
        return List.of();
    }

    /** One of the pieces a scarf is made of. */
    record Stitch(Block block, boolean dyed, boolean glows) {
        public static Stitch of(Block block) {
            return new Stitch(block, false, false);
        }

        /** Takes the scarf's dye. */
        public static Stitch cloth(Block block) {
            return new Stitch(block, true, false);
        }

        public static Stitch glowing(Block block) {
            return new Stitch(block, false, true);
        }
    }

    /**
     * A scarf goes round the body under the face, 18 pieces about two wide, from the left end of the front: 0 to 4 in front, 5 to 8 on the right,
     * 9 to 13 behind, 14 to 17 on the left. Its end hangs down in front, pieces 1 to 3 once more.
     *
     * @param extras more on it, as a brooch: x and z as on the body, y as on it too. The scarf's front is at z -3.7, its middle at y 3.95, and
     *               the end hangs at x 2.6 from y 3.6 down to 0.5, its front at z -4.2
     */
    record Weave(IntFunction<Stitch> stitches, List<ClothesPart> extras) {}
}
