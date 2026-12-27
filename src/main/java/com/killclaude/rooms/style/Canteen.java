package com.killclaude.rooms.style;

import com.killclaude.director.Meal;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The food stand that every layer's main area has near its start (docs/LOOT.md): a counter with three meals on it under
 * a striped awning. One shape, so you know it from afar; each layer dresses it in its own {@link Look}.
 */
public final class Canteen {
    private Canteen() {}

    /** What it is made of. {@code post} carries the back, {@code pole} is thin so that it hides no price, {@code cloth} and {@code stripe} make the awning. */
    public record Look(BlockState counter, BlockState top, BlockState post, BlockState pole, Block cloth, Block stripe, Block floor) {}

    public static final Look GARDEN = new Look(Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Sculpt.slab(Blocks.BIRCH_SLAB, true), Cottage.TRIM, Blocks.BIRCH_FENCE.defaultBlockState(),
            Blocks.WHITE_WOOL, Blocks.ORANGE_TERRACOTTA, Blocks.CUT_SANDSTONE);

    /** Half its width, posts included, and how far it reaches behind the counter and in front of it. */
    private static final int HALF = 4, BACK = 2, FRONT = 1;

    /**
     * Needs flat ground five blocks round.
     *
     * @param x     middle of the counter
     * @param feet  where someone in front of it has their feet
     * @param faces the side people come from
     */
    public static void build(Site site, Sculpt s, int x, int feet, int z, Direction faces, Look look) {
        Direction side = faces.getClockWise();
        for (int u = -HALF; u <= HALF; u++) {
            for (int w = -BACK; w <= FRONT + 1; w++) {
                int px = x + side.getStepX() * u + faces.getStepX() * w, pz = z + side.getStepZ() * u + faces.getStepZ() * w;
                s.clear(px, feet, pz, px, feet + 5, pz);
                s.set(px, feet - 1, pz, look.floor);
                if (w > FRONT) continue;
                boolean post = Math.abs(u) == HALF && (w == -BACK || w == FRONT);
                if (post) s.box(px, feet, pz, px, feet + 3, pz, w == FRONT ? look.pole : look.post);
                // The awning drops a step at the front.
                s.set(px, feet + (w == FRONT ? 3 : 4), pz, Math.floorMod(u, 2) == 0 ? look.cloth : look.stripe);
                if (post || Math.abs(u) == HALF) continue;
                if (w == 0) s.set(px, feet, pz, u % 3 == 0 ? look.counter : look.top);
                if (w == -BACK) kitchen(s, px, feet, pz, u, faces, look);
            }
        }
        int i = 0;
        for (Meal meal : Meal.values()) {
            int u = 3 * (1 - i++); // the cheapest on the left
            site.meal("meal_" + meal.name().toLowerCase(java.util.Locale.ROOT), x + side.getStepX() * u, feet + 1, z + side.getStepZ() * u, meal);
        }
        for (int u : new int[] {-2, 2}) {
            int px = x + side.getStepX() * u - faces.getStepX(), pz = z + side.getStepZ() * u - faces.getStepZ();
            s.set(px, feet + 3, pz, Cottage.HANGING);
        }
        // One step aside, so that the dish in the middle does not hide his face.
        site.clerk(Site.Trade.FOOD, x + side.getStepX() - faces.getStepX(), feet, z + side.getStepZ() - faces.getStepZ(), faces, 1);
        s.wallSign(x + faces.getStepX(), feet, z + faces.getStepZ(), faces, "killclaude.sign.canteen", 4);
    }

    /** The back wall: ovens, and what goes into them. */
    private static void kitchen(Sculpt s, int x, int feet, int z, int u, Direction faces, Look look) {
        s.box(x, feet, z, x, feet + 3, z, look.counter);
        // At the height you see over the counter.
        s.set(x, feet + 1, z, switch (u) {
            case -1, 1 -> Sculpt.facing(Blocks.SMOKER, faces);
            case 0 -> Blocks.HAY_BLOCK.defaultBlockState();
            default -> Sculpt.facing(Blocks.BARREL, faces);
        });
    }
}
