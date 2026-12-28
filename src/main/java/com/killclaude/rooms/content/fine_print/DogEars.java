package com.killclaude.rooms.content.fine_print;

import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.LocalStall;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Who lives in The Fine Print, where they stand, and the stall one of them runs, The Footnote (docs/layers/fine_print/README.md §6,
 * docs/LOCALS.md). Their lines are in locals.json. The land calls {@link #build} when everything else stands.
 */
public final class DogEars {
    private DogEars() {}

    /** Ruled, squared, letter paper: the three paints of {@link Folk#DOG_EAR}. */
    private static final int RULED = 1, SQUARED = 2, LETTER = 3;
    /** Everybody {@link #build} puts into the land, the keeper first: each has lines under {@code killclaude.local.fine_print.<id>}. */
    public static final java.util.List<String> IDS = java.util.List.of("keeper", "greeter", "sitter", "reader", "sweeper", "seeker", "presser", "waterer", "lookout");

    private static LocalStall.Look stall() {
        return new LocalStall.Look(PaperBlocks.CARD_PALE.get().defaultBlockState(), Sculpt.slab(Blocks.BIRCH_SLAB, true), Blocks.STRIPPED_BIRCH_LOG.defaultBlockState(),
                Blocks.BIRCH_FENCE.defaultBlockState(), PaperBlocks.CARD_PALE.get(), Blocks.BIRCH_STAIRS, PaperBlocks.CLOTH.get(), Blocks.SMOOTH_SANDSTONE,
                Blocks.BOOKSHELF.defaultBlockState(), Blocks.CHISELED_BOOKSHELF.defaultBlockState(), Blocks.DECORATED_POT.defaultBlockState());
    }

    /**
     * @param footnote the plot of the stall: flat for five blocks round
     * @param ground   the y of the highest block of the land at (x, z)
     */
    public static void build(Site site, Sculpt s, Plot footnote, IntBinaryOperator ground) {
        int x = footnote.x(), f = footnote.y() + 1, z = footnote.z();
        Direction faces = footnote.faces(), side = faces.getClockWise();
        LocalStall.build(site, s, x, f, z, faces, LocalShop.FOOTNOTE, Folk.DOG_EAR, LETTER, stall());
        // What a footnote hangs on: a small lamp at each end of the counter's front, so that the prices can be read in the evening.
        for (int u : new int[] {-5, 5}) {
            int px = x + side.getStepX() * u + faces.getStepX() * 3, pz = z + side.getStepZ() * u + faces.getStepZ() * 3;
            s.set(px, f, pz, Blocks.BIRCH_FENCE);
            s.set(px, f + 1, pz, PaperBlocks.SHADE.get());
        }
        site.camera("footnote", x + faces.getStepX() * 10 + side.getStepX() * 5, f + 2.6, z + faces.getStepZ() * 10 + side.getStepZ() * 5, x, f + 2, z)
                .camera("footnote_in", x + 0.5 + faces.getStepX() * 4, f + 1.6, z + 0.5 + faces.getStepZ() * 4, x + 0.5, f + 1.4, z + 0.5);

        Standing at = (id, paint, px, pz, yaw, act) -> site.local(id, Folk.DOG_EAR, paint, px, ground.applyAsInt(px, pz) + 1, pz, yaw, act);
        // Yaw 0 looks south, 90 west.
        at.put("greeter", RULED, 4, 110, 0, Act.IDLE);
        at.put("sitter", SQUARED, -24, 100, 300, Act.SIT);
        at.put("reader", RULED, -36, 62, 300, Act.READ);
        at.put("sweeper", LETTER, 29, 90, 200, Act.SWEEP);
        // Along the fold south of the court, beside its road: halves end up in folds.
        site.localWalks("seeker", Folk.DOG_EAR, SQUARED, 6, ground.applyAsInt(6, 40) + 1, 40, 6, ground.applyAsInt(6, 50) + 1, 50);
        at.put("presser", LETTER, -108, -72, 155, Act.IRON);
        at.put("waterer", SQUARED, 30, -96, 0, Act.WATER);
        // At the torn edge behind the castle, where the last page was.
        at.put("lookout", RULED, 0, -108, 180, Act.LOOK);
    }

    @FunctionalInterface
    private interface Standing {
        void put(String id, int paint, int x, int z, float yaw, Act act);
    }
}
