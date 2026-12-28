package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The boiler cellar of The Pump House (docs/layers/cache/README.md §7b): three glass tanks that hold 8, 5 and 3. A valve pours its tank
 * into the one on that side until the one is empty or the other full. The pump wants 4 in both of the big ones, where their marks are.
 * Nobody can get stuck: everything can always be poured back into the first. Server thread only.
 */
public final class PumpTanks {
    private static final int[] HOLDS = {8, 5, 3};
    private static final int WANTED = 4;
    /** From the middle of the room. Every tank has both others beside it, all the way round. */
    private static final Direction[] AT = {Direction.EAST, Direction.SOUTH, Direction.NORTH};
    private static final int FRONT = 10, BACK = 12, TICKS = 7;

    private final LiveSite live;
    private final BlockPos middle;
    private int[] holds = start();
    private boolean busy;

    private PumpTanks(LiveSite live, BlockPos middle) {
        this.live = live;
        this.middle = middle;
    }

    public static PumpTanks of(LiveSite live) {
        return (PumpTanks) live.memory().get("pump_tanks");
    }

    // ---- The rules ---------------------------------------------------------------------------------------

    static int[] start() {
        return new int[] {8, 0, 0};
    }

    static boolean solved(int[] holds) {
        return holds[0] == WANTED && holds[1] == WANTED;
    }

    static int[] poured(int[] holds, int from, int to) {
        int[] out = holds.clone();
        int much = Math.min(holds[from], HOLDS[to] - holds[to]);
        out[from] -= much;
        out[to] += much;
        return out;
    }

    /** The shortest way from there, as pairs of from and to. */
    public static List<int[]> solve(int[] first) {
        record Way(Way before, int[] pour, int[] holds) {}
        Map<List<Integer>, Boolean> seen = new HashMap<>();
        ArrayDeque<Way> queue = new ArrayDeque<>(List.of(new Way(null, null, first)));
        while (!queue.isEmpty()) {
            Way at = queue.poll();
            if (seen.put(Arrays.stream(at.holds).boxed().toList(), true) != null) continue;
            if (solved(at.holds)) {
                List<int[]> out = new ArrayList<>();
                for (Way w = at; w.pour != null; w = w.before) out.addFirst(w.pour);
                return out;
            }
            for (int from = 0; from < 3; from++) for (int to = 0; to < 3; to++) if (from != to) queue.add(new Way(at, new int[] {from, to}, poured(at.holds, from, to)));
        }
        throw new IllegalStateException("no way to " + WANTED + " from " + Arrays.toString(first));
    }

    // ---- The room ----------------------------------------------------------------------------------------

    /** @param middle feet in the middle of the round room, 12 wide each way */
    static void build(Site site, Sculpt s, BlockPos middle) {
        for (int tank = 0; tank < 3; tank++) {
            Direction way = AT[tank];
            for (int out = FRONT; out <= BACK; out++) for (int side = -2; side <= 2; side++) for (int up = 0; up <= HOLDS[tank]; up++) {
                boolean shell = out == FRONT || Math.abs(side) == 2;
                BlockState block = up == HOLDS[tank] ? (shell ? BuildingBlocks.PANEL_BRASS.get().defaultBlockState() : Blocks.AIR.defaultBlockState())
                        : !shell ? (up < start()[tank] ? Blocks.WATER : Blocks.AIR).defaultBlockState()
                        // The line runs along the top of the fourth.
                        : tank < 2 && up == WANTED - 1 ? Blocks.ORANGE_STAINED_GLASS.defaultBlockState() : Blocks.GLASS.defaultBlockState();
                put(s, at(middle, way, out, side, up), block);
            }
            for (int side = -1; side <= 1; side++) put(s, at(middle, way, BACK, side, HOLDS[tank] + 1), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            for (int other = 0; other < 3; other++) {
                if (other == tank) continue;
                BlockPos valve = valve(middle, tank, other);
                put(s, valve.below(), Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
                put(s, valve, PumpBlocks.valve(way.getOpposite(), false));
                int from = tank, to = other;
                site.interacts.add(new Site.Interact("pump_pour_" + from + to, valve, (live, player) -> of(live).pour(from, to)));
            }
        }
        // One pipe all the way round over the tanks.
        for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 11.2 && d <= 12.2) put(s, middle.offset(dx, HOLDS[0] + 2, dz), BuildingBlocks.PANEL_BRASS.get().defaultBlockState());
        }
        site.onSetup.add(live -> live.memory().put("pump_tanks", new PumpTanks(live, middle)));
    }

    private static void put(Sculpt s, BlockPos at, BlockState block) {
        s.set(at.getX(), at.getY(), at.getZ(), block);
    }

    private static BlockPos at(BlockPos middle, Direction way, int out, int side, int up) {
        return middle.relative(way, out).relative(way.getClockWise(), side).above(up);
    }

    /** Beside the tank's front, on the side of the one it pours into. */
    public static BlockPos valve(BlockPos middle, int from, int to) {
        // The two on the axis across the entrance have each other round the west.
        Direction towards = to == 0 ? Direction.EAST : from == 0 ? AT[to] : Direction.WEST;
        return middle.relative(AT[from], FRONT - 1).relative(towards, 3).above();
    }

    private void pour(int from, int to) {
        if (busy || live.facts().has("pump_house", "tanks")) return;
        int[] next = poured(holds, from, to);
        int much = holds[from] - next[from];
        BlockPos valve = valve(middle, from, to);
        if (much == 0) {
            live.sound(valve, SoundEvents.COPPER_HIT, 1, 0.7f);
            return;
        }
        busy = true;
        BlockState shut = live.site.authored(valve);
        live.set(valve, shut.setValue(PumpBlocks.Valve.OPEN, true));
        live.sound(valve, SoundEvents.IRON_TRAPDOOR_OPEN, 1, 1.3f);
        for (int i = 1; i <= much; i++) {
            live.after(i * TICKS, () -> {
                holds[from]--;
                layer(from, holds[from], false);
                layer(to, holds[to], true);
                holds[to]++;
                live.sound(at(middle, AT[to], FRONT - 1, 0, 1), SoundEvents.BUCKET_EMPTY, 0.9f, 0.7f + 0.08f * holds[to]);
            });
        }
        live.after(much * TICKS + 2, () -> {
            busy = false;
            live.set(valve, shut);
            if (!solved(holds) || !live.facts().mark("pump_house", "tanks")) return;
            live.sound(middle, SoundEvents.PISTON_EXTEND, 2, 0.6f);
            live.sound(middle, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.2f);
        });
    }

    private void layer(int tank, int up, boolean full) {
        for (int out = FRONT + 1; out <= BACK; out++) for (int side = -1; side <= 1; side++) live.set(at(middle, AT[tank], out, side, up), (full ? Blocks.WATER : Blocks.AIR).defaultBlockState());
    }

    public int[] holds() {
        return holds.clone();
    }

    public boolean busy() {
        return busy;
    }
}
