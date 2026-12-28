package com.killclaude.rooms.style;

import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The locals' own shop in a layer (docs/LOCALS.md §4): a small hut with a pitched roof, open at the front, three things on the counter and
 * one of them behind it. One shape, so you know it from afar; each layer dresses it in its own {@link Look}.
 */
public final class LocalStall {
    private LocalStall() {}

    /**
     * What it is made of.
     *
     * @param pole  thin, so that it hides no price
     * @param slope the steps of its roof, a block of stairs, and {@code ridge} what lies on top
     * @param wares what stands about behind the counter, from left to right, again and again
     */
    public record Look(BlockState counter, BlockState top, BlockState post, BlockState pole, Block wall, Block slope, Block ridge, Block floor, BlockState... wares) {}

    /** Half its width, posts included. */
    private static final int HALF = 4;

    /**
     * Needs flat ground five blocks round.
     *
     * @param x     middle of the counter
     * @param feet  where someone in front of it has their feet
     * @param faces the side people come from
     */
    public static void build(Site site, Sculpt s, int x, int feet, int z, Direction faces, LocalShop shop, Folk folk, int paint, Look look) {
        Direction side = faces.getClockWise();
        for (int u = -HALF - 1; u <= HALF + 1; u++) {
            for (int w = -3; w <= 3; w++) {
                int px = x + side.getStepX() * u + faces.getStepX() * w, pz = z + side.getStepZ() * u + faces.getStepZ() * w;
                s.clear(px, feet, pz, px, feet + 7, pz);
                boolean under = Math.abs(u) <= HALF;
                if (under) s.set(px, feet - 1, pz, look.floor);
                // The roof: steps up from the front and the back to a ridge over the counter.
                if (w == 0) s.set(px, feet + 6, pz, look.ridge);
                else s.set(px, feet + 6 - Math.abs(w), pz, Sculpt.stairs(look.slope, w > 0 ? faces.getOpposite() : faces, false));
                if (!under || w < -2 || w > 2) continue;
                boolean end = Math.abs(u) == HALF;
                if (end && w == 2) s.box(px, feet, pz, px, feet + 3, pz, look.pole);
                else if (end && w == -2) s.box(px, feet, pz, px, feet + 3, pz, look.post);
                // The gables.
                if (end && Math.abs(w) < 2) s.box(px, feet + 4, pz, px, feet + 5 - Math.abs(w), pz, look.wall);
                if (end) continue;
                if (w == 0) s.set(px, feet, pz, u % 3 == 0 ? look.counter : look.top);
                // They are small: a step behind the counter, and they can look over it.
                if (w == -1) s.set(px, feet, pz, look.floor);
                if (w == -2) {
                    s.box(px, feet, pz, px, feet + 3, pz, look.wall);
                    s.set(px, feet + 2, pz, look.wares[Math.floorMod(u + HALF, look.wares.length)]);
                }
            }
        }
        for (LocalShop.Shelf shelf : LocalShop.Shelf.values()) {
            int u = 3 * (1 - shelf.ordinal());
            site.localGoods(shop, shelf, x + side.getStepX() * u, feet + 1, z + side.getStepZ() * u);
        }
        // One step aside, so that the thing in the middle does not hide their face.
        site.locals.add(new Site.Local("keeper", folk, paint, new net.minecraft.core.BlockPos(x + side.getStepX() - faces.getStepX(), feet + 1, z + side.getStepZ() - faces.getStepZ()), faces.toYRot(), Act.IDLE, null, true));
        s.wallSign(x + faces.getStepX(), feet, z + faces.getStepZ(), faces, "killclaude.sign.local." + shop.id(), 4);
    }
}
