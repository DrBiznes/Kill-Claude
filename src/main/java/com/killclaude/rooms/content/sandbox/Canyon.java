package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Beach;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the wind did to the canyon's walls, and the sand that runs down them. The canyon itself is {@link Sandbox#shape}'s. */
final class Canyon {
    private Canyon() {}

    /** How far from the canyon's middle its walls may be. */
    private static final double WALLS = 40;

    /** Rows that stick out ({@code out} positive) or were blown away, from the rim down. The middle one of a bed goes furthest. */
    private record Bed(int from, int to, double out) {}

    private static final List<Bed> BEDS = List.of(new Bed(51, 54, 3.2), new Bed(47, 50, -2.6), new Bed(44, 46, 2.4), new Bed(38, 41, -2.2), new Bed(35, 37, 3), new Bed(28, 32, -3.4));

    /** Hard beds lean out over the canyon, soft ones are hollows under them. They rise and sink with the colours of {@link Beach#ROCK}. */
    static void weather(Sculpt s, Land land) {
        for (Bed bed : BEDS) for (int row = bed.from; row <= bed.to; row++) {
            List<int[]> cells = new ArrayList<>();
            boolean out = bed.out > 0;
            // A hollow is deepest at its floor, so that you can walk out of it.
            double deep = out ? 1 - Math.abs(row - (bed.from + bed.to) / 2.0) / (bed.to - bed.from + 1) : 1 - 0.7 * (row - bed.from) / (bed.to - bed.from + 1);
            for (int x = -Sandbox.FRAME; x <= Sandbox.FRAME; x++) for (int z = -Sandbox.FRAME; z <= Sandbox.FRAME; z++) {
                if (Sandbox.toGorge(x, z) > WALLS || land.kept(x, z) > 0 || Finds.guards(x, z)) continue;
                int lift = (int) Math.round(Beach.lift(x, z)), y = row - lift;
                if (s.v.isAir(x, y, z) != out) continue;
                // It leans out over the canyon's floor, never over a slope that people walk up.
                if (out && land.top(x, z) > y - 7) continue;
                // A hollow needs a roof.
                if (!out && land.top(x, z) < bed.to - lift + 2) continue;
                double reach = Math.abs(bed.out) * deep * 2.6 * Noise.at(870 + bed.from, x / 13.0, 0, z / 13.0) + (Noise.at(880, x / 3.0, y / 2.0, z / 3.0) - 0.5) * 1.6;
                if (reach >= 1 && beside(s, x, y, z, reach, !out)) cells.add(new int[] {x, y, z});
            }
            for (int[] c : cells) s.set(c[0], c[1], c[2], out ? Beach.ROCK.at(c[0], c[1], c[2], s.seed, 0) : Sculpt.AIR);
        }
        crumble(s);
    }

    /** Takes away what no longer hangs on to the ground. */
    private static void crumble(Sculpt s) {
        int low = Sandbox.CANYON - 2, high = Sandbox.COURT, f = Sandbox.FRAME, wide = 2 * f + 1;
        BitSet held = new BitSet(wide * wide * (high - low + 1));
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int x = -f; x <= f; x++) for (int z = -f; z <= f; z++) if (!s.v.isAir(x, low, z)) {
            held.set((x + f) * wide + z + f);
            open.add(new int[] {x, low, z});
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (Direction way : Direction.values()) {
                int x = at[0] + way.getStepX(), y = at[1] + way.getStepY(), z = at[2] + way.getStepZ();
                if (Math.abs(x) > f || Math.abs(z) > f || y < low || y > high || s.v.isAir(x, y, z)) continue;
                int cell = ((y - low) * wide + x + f) * wide + z + f;
                if (held.get(cell)) continue;
                held.set(cell);
                open.add(new int[] {x, y, z});
            }
        }
        for (int y = low; y <= high; y++) for (int x = -f; x <= f; x++) for (int z = -f; z <= f; z++) {
            if (!held.get(((y - low) * wide + x + f) * wide + z + f) && !s.v.isAir(x, y, z)) s.set(x, y, z, Sculpt.AIR);
        }
    }

    private static boolean beside(Sculpt s, int x, int y, int z, double reach, boolean air) {
        int r = (int) Math.ceil(reach);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (dx * dx + dz * dz <= reach * reach && s.v.isAir(x + dx, y, z + dz) == air) return true;
        return false;
    }

    // ---- Running sand ----------------------------------------------------------------------------

    /** Where it runs over the rim: x, z, half as wide as it is. */
    private static final int[][] FALLS = {{-104, 48, 4}, {-30, 47, 3}, {26, 92, 4}, {118, 6, 4}, {-134, -10, 5}, {-60, 82, 3}};

    static void falls(Site site, Sculpt s, Land land) {
        List<Vec3> lips = new ArrayList<>(), feet = new ArrayList<>();
        for (int[] f : FALLS) {
            int lipX = 0, lipZ = 0, lip = 0, footX = 0, footZ = 0, foot = 999;
            for (int x = f[0] - 14; x <= f[0] + 14; x++) for (int z = f[1] - 14; z <= f[1] + 14; z++) {
                double gx = land.top(x + 3, z) - land.top(x - 3, z), gz = land.top(x, z + 3) - land.top(x, z - 3), g = Math.hypot(gx, gz);
                if (g < 14 || land.kept(x, z) > 0) continue;
                double side = Math.abs((x - f[0]) * gz - (z - f[1]) * gx) / g;
                if (side > f[2]) continue;
                int hi = Math.max(Math.max(land.top(x + 1, z), land.top(x - 1, z)), Math.max(land.top(x, z + 1), land.top(x, z - 1)));
                for (int h = Sandbox.CANYON; h <= hi; h++) s.set(x, h, z, Blocks.SAND);
                if (side > 1) continue;
                if (hi > lip) {
                    lip = hi;
                    lipX = x;
                    lipZ = z;
                }
                if (land.top(x, z) < foot) {
                    foot = land.top(x, z);
                    footX = x;
                    footZ = z;
                }
            }
            if (lip == 0) continue;
            lips.add(new Vec3(lipX + 0.5, lip + 0.5, lipZ + 0.5));
            feet.add(new Vec3(footX + 0.5, foot + 1.5, footZ + 0.5));
            heap(s, land, footX, footZ, f[2] + 4);
        }
        site.onSetup.add(live -> run(live, lips, feet));
    }

    /** What has piled up where it lands. */
    private static void heap(Sculpt s, Land land, int cx, int cz, int r) {
        for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) {
            int top = land.top(x, z);
            if (top == Land.NONE || top > Sandbox.CANYON + 6 || land.kept(x, z) > 0) continue;
            int high = (int) Math.round((r - Math.hypot(x - cx, z - cz)) * 0.75);
            for (int h = top + 1; h <= Sandbox.CANYON + high; h++) s.set(x, h, z, Blocks.SAND);
        }
    }

    /** Grains down the face and dust at the foot, a few times a second. */
    private static void run(LiveSite live, List<Vec3> lips, List<Vec3> feet) {
        var sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        if (!live.playersHere().isEmpty()) for (int i = 0; i < lips.size(); i++) {
            Vec3 lip = live.site.world(lips.get(i)), foot = live.site.world(feet.get(i));
            for (int k = 0; k <= 4; k++) {
                Vec3 at = lip.lerp(foot, k / 4.0);
                live.level.sendParticles(sand, at.x, at.y, at.z, 5, 2.2, 1.5, 2.2, 0);
            }
            live.level.sendParticles(ParticleTypes.WHITE_ASH, foot.x, foot.y, foot.z, 4, 2.5, 0.8, 2.5, 0);
        }
        live.after(6, () -> run(live, lips, feet));
    }
}
