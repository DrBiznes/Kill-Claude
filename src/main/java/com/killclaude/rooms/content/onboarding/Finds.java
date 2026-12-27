package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.Onb;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Spots for chests and shrines on the ground of a main area (docs/LOOT.md). Placed last, on the land as it turned out. */
final class Finds {
    private Finds() {}

    /** What a shrine stands on: the middle, the edge round it, and the plinth under the big chest. */
    record Ground(Mix middle, Mix edge, Block plinth) {}

    static final Ground LAB = new Ground(Onb.PATH, Onb.METAL, Blocks.CHISELED_QUARTZ_BLOCK), GARDEN = new Ground(Cottage.PAVING, Mix.of(Blocks.CUT_SANDSTONE), Blocks.CHISELED_SANDSTONE);

    /** A chest spot on the highest ground at or a little below {@code feet}. */
    static void chest(Site site, Sculpt s, String id, int x, int z, int feet, Direction facing, Site.Reach reach) {
        int y = s.top(x, z, feet + 4, feet - 8) + 1;
        s.clear(x, y, z, x, y + 2, z);
        site.lootChest(id, x, y, z, facing, reach);
    }

    /** A combat shrine on a round of paving, with its enemies coming from a ring {@code radius} out. */
    static void combat(Site site, Sculpt s, String id, int x, int z, int feet, int radius, Direction facing) {
        combat(site, s, id, x, z, feet, radius, facing, LAB);
    }

    static void combat(Site site, Sculpt s, String id, int x, int z, int feet, int radius, Direction facing, Ground under) {
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            double a = i / 9.0 * Math.PI * 2 + 0.3;
            int sx = (int) Math.round(x + Math.cos(a) * radius), sz = (int) Math.round(z + Math.sin(a) * radius), top = s.top(sx, sz, feet + 4, feet - 8);
            if (top == Integer.MIN_VALUE) continue;
            s.clear(sx, top + 1, sz, sx, top + 3, sz);
            if (i % 3 != 2) {
                spawns.add(ground(sx, top + 1, sz));
                continue;
            }
            int y = top + 5;
            while (!s.v.isOpen(sx, y, sz) || !s.v.isOpen(sx, y + 1, sz)) y++;
            spawns.add(air(sx, y, sz));
        }
        paved(s, x, z, feet, under);
        site.combatShrine(id, x, feet, z, facing, spawns);
    }

    static void mountain(Site site, Sculpt s, String id, int x, int z, int feet, Direction facing) {
        mountain(site, s, id, x, z, feet, facing, LAB);
    }

    static void mountain(Site site, Sculpt s, String id, int x, int z, int feet, Direction facing, Ground under) {
        paved(s, x, z, feet, under);
        site.mountainShrine(id, x, feet, z, facing);
    }

    /** The free chest that opens on the first wool, on a plinth. */
    static void big(Site site, Sculpt s, int x, int z, int feet, Direction facing, Ground under) {
        paved(s, x, z, feet, under);
        s.clear(x - 2, feet, z - 2, x + 2, feet + 5, z + 2);
        s.box(x - 1, feet, z - 1, x + 1, feet, z + 1, under.plinth());
        s.set(x, feet + 1, z, Sculpt.facing(Blocks.ENDER_CHEST, facing));
        site.bigChest = new BlockPos(x, feet + 1, z);
    }

    private static void paved(Sculpt s, int x, int z, int feet, Ground under) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 10) continue;
                s.clear(x + dx, feet, z + dz, x + dx, feet + 3, z + dz);
                if (dx * dx + dz * dz > 5) s.box(x + dx, feet - 1, z + dz, x + dx, feet - 1, z + dz, under.edge());
                else s.box(x + dx, feet - 1, z + dz, x + dx, feet - 1, z + dz, under.middle());
            }
        }
    }
}
