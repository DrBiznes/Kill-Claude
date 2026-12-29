package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** The beacon (docs/HUB.md §2): the pyramid that makes everybody a little faster. */
public final class HubBeacon {
    private HubBeacon() {}

    /** A full pyramid, block by block. The beacon on it is a real one, so its light is seen from the whole island. */
    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        Plot p = Homestead.plot("beacon");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.max(Math.abs(dx), Math.abs(dz));
                if (Math.hypot(dx, dz) < 8.3) s.set(x + dx, f - 1, z + dz, Lodge.BRICK);
                if (d <= 5) s.set(x + dx, f - 1, z + dz, Blocks.POLISHED_ANDESITE);
            }
        }
        for (int layer = 0; layer < 4; layer++) {
            int r = 4 - layer;
            // What he had: iron, and gold for the corners.
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) s.set(x + dx, f + layer, z + dz, Math.abs(dx) == r && Math.abs(dz) == r ? Blocks.GOLD_BLOCK : Blocks.IRON_BLOCK);
        }
        s.set(x + 4, f, z + 1, Blocks.DIAMOND_BLOCK);
        s.set(x + 3, f + 1, z - 2, Blocks.EMERALD_BLOCK);
        // The lowest layer with a hole in it still leaves three.
        if (before) s.set(x + 4, f, z - 3, Blocks.LIGHT_GRAY_CONCRETE);
        s.set(x, f + 4, z, Blocks.BEACON);
        s.set(x, f + 5, z, Blocks.ORANGE_STAINED_GLASS);
        for (int dx : new int[] {-6, 6}) for (int dz : new int[] {-5, 5}) {
            s.box(x + dx, f, z + dz, x + dx, f + 2, z + dz, Blocks.STONE_BRICK_WALL);
            s.set(x + dx, f + 3, z + dz, Blocks.LANTERN);
        }
        s.set(x + 6, f, z - 3, Blocks.CRAFTING_TABLE);
        s.set(x + 6, f, z - 2, facing(Blocks.CHEST, Direction.EAST));
        s.chat(x + 7, f, z + 3, "killclaude.hub." + (before ? "before" : "after") + ".sign.beacon");
        Lodge.bench(s, x - 7, f, z, Direction.WEST);
        site.labels.put("stargazer", Site.mid(x + 6, f, z + 1));
        Lodge.lawn(s, p);
        site.camera("beacon_out", x + 17, f + 8, z + 13, x, f + 2, z).camera("beacon_far", 4, 124, 40, x - 5, f + 6, z);
    }
}
