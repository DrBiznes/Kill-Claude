package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Sonar's second room (docs/layers/cache/README.md §7d): a way over the water that is only there where a sound has just been. A tile comes
 * when the ring gets to it and goes {@link SonarWave#LIT} ticks later, so you walk right behind the ring. The first half is that
 * and nothing more. The second is longer than one ring lasts, and has a bell halfway.
 */
public final class SonarBridge {
    private SonarBridge() {}

    static final int FROM = 58, TO = 78;
    /** The middles of the tiles, three across, in the order they are walked. */
    static final List<int[]> FIRST = List.of(new int[] {0, 59}, new int[] {0, 62}, new int[] {3, 62}, new int[] {6, 62}, new int[] {6, 65});
    static final List<int[]> SECOND = List.of(new int[] {9, 71}, new int[] {9, 74}, new int[] {6, 74}, new int[] {3, 74}, new int[] {0, 74},
            new int[] {-3, 74}, new int[] {-6, 74}, new int[] {-9, 74}, new int[] {-9, 77});
    public static final BlockPos START = new BlockPos(2, 2, 56), ISLAND = new BlockPos(5, 2, 68), HALFWAY = new BlockPos(0, 3, 72);

    static void build(Site site, Sculpt s, SonarWave wave) {
        Sonar.pit(s, -12, FROM, 12, TO);
        s.box(4, -6, 67, 10, 0, 69, BuildingBlocks.PANEL_BRASS.get());
        // Glass across the room, open only where the bridge goes through: no jump is long enough to go another way. Who swims gets under it, back to the ladder.
        glass(s, 70, 8);
        glass(s, 76, -10);
        Sonar.ladder(s, -4, FROM);
        Sonar.edge(s, -12, 12, FROM - 1);
        Sonar.edge(s, -12, 12, TO + 1);
        Sonar.edge(s, 4, 10, 68);
        wave.bell(s, "start", START.getX(), 1, START.getZ(), 1.0f, false);
        wave.bell(s, "island", ISLAND.getX(), 1, ISLAND.getZ(), 1.15f, false);
        wave.hanging(s, "halfway", HALFWAY.getX(), HALFWAY.getY(), HALFWAY.getZ(), 1.3f, true, 10);
        for (List<int[]> half : List.of(FIRST, SECOND)) for (int[] tile : half) {
            BlockPos middle = new BlockPos(tile[0], 0, tile[1]);
            long[] until = {0};
            wave.ear(middle, live -> {
                until[0] = live.level.getGameTime() + SonarWave.LIT;
                show(live, middle, true);
                live.after(SonarWave.LIT, () -> {
                    if (live.level.getGameTime() >= until[0]) show(live, middle, false);
                });
            });
        }
        site.link(0, 1, FROM - 1, 7, 1, 68);
        site.link(7, 1, 68, -9, 1, TO + 1);
    }

    /** @param open the first of the three blocks that are open */
    private static void glass(Sculpt s, int z, int open) {
        for (int x = -12; x <= 12; x++) for (int y = -1; y <= 10; y++) {
            if (y >= 0 && y <= 5 && x >= open && x <= open + 2 || !s.v.isOpen(x, y, z)) continue;
            s.set(x, y, z, y < 1 ? BuildingBlocks.HULL_PLATE.get() : y == 1 || y == 6 ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.SEA_GLASS.get());
        }
    }

    private static void show(LiveSite live, BlockPos middle, boolean there) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            live.set(middle.offset(dx, 0, dz), (!there ? Blocks.AIR : dx == 0 && dz == 0 ? Blocks.SEA_LANTERN : Blocks.PEARLESCENT_FROGLIGHT).defaultBlockState());
        }
    }

    // ---- For the robot -----------------------------------------------------------------------------------

    public static List<Vec3> walk(boolean second) {
        return (second ? SECOND : FIRST).stream().map(t -> new Vec3(t[0] + 0.5, 1, t[1] + 0.5)).toList();
    }
}
