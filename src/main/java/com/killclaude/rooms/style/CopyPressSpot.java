package com.killclaude.rooms.style;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Where the Copy Press stands out of doors: a few blocks of floor, two posts with a light, a sign (docs/COMBAT_AND_ITEMS.md §2.2b). */
public final class CopyPressSpot {
    private CopyPressSpot() {}

    /** @param fill what holds the floor up where the ground falls away */
    public record Look(BlockState floor, BlockState edge, BlockState fill, Block post, Block light) {}

    /**
     * @param f     feet, level with the ground in the middle
     * @param faces the side people come from
     */
    public static void build(Site site, Sculpt s, int x, int f, int z, Direction faces, Look look) {
        Direction side = faces.getClockWise();
        for (int ahead = -2; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) {
            int px = x + faces.getStepX() * ahead + side.getStepX() * across, pz = z + faces.getStepZ() * ahead + side.getStepZ() * across;
            s.set(px, f - 1, pz, Math.abs(across) == 2 || ahead == -2 ? look.edge() : look.floor());
            for (int y = f - 2; y > f - 8 && s.v.isAir(px, y, pz); y--) s.set(px, y, pz, look.fill());
            s.clear(px, f, pz, px, f + 3, pz);
        }
        for (int across = -2; across <= 2; across += 4) {
            int px = x - faces.getStepX() + side.getStepX() * across, pz = z - faces.getStepZ() + side.getStepZ() * across;
            s.box(px, f, pz, px, f + 2, pz, look.post());
            s.set(px, f + 3, pz, look.light());
        }
        s.sign(x + faces.getStepX() * 2 + side.getStepX() * 2, f, z + faces.getStepZ() * 2 + side.getStepZ() * 2, faces, "killclaude.sign.copy_press", 3);
        site.copyPress(x, f, z, faces);
        double ex = x + 0.5 + faces.getStepX() * 5 + side.getStepX() * 2, ez = z + 0.5 + faces.getStepZ() * 5 + side.getStepZ() * 2;
        site.camera("copy_press", ex, f + 2.6, ez, x + 0.5, f + 1, z + 0.5);
    }
}
