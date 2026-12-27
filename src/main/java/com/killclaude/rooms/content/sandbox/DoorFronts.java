package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The doors of the four hidden branches (docs/layers/sandbox/PLACES.md §1): a small bucketful of sand with a gate in it and the lift
 * behind. All four are the same, because the seed decides what is behind each. An open one flies a flag whose sign says
 * what kind of branch it is; a shut one has its flag rolled up and planks across.
 *
 * <p>A slot is named after its plot, and so are its door, arrival, label and portal ({@code gate_<plot>}).
 */
public final class DoorFronts {
    private DoorFronts() {}

    static final List<String> SLOTS = List.of("door_south", "door_west", "door_east", "door_north");

    /** What the flag shows. Seven by seven. */
    enum Kind {
        FIGHT("#.....#", ".#...#.", "..#.#..", "...#...", "#.#.#.#", ".#...#.", "#.#.#.#"),
        PUZZLE("..###..", ".#...#.", ".....#.", "...##..", "...#...", ".......", "...#..."),
        HOOK("...#...", "..#.#..", "...#...", "...#...", "#..#..#", "##.#.##", ".#####.");

        final String[] rows;

        Kind(String... rows) {
            this.rows = rows;
        }
    }

    /** By the branch's id. One that isn't here is a fight, as every combat branch from a set is. */
    private static final Map<String, Kind> KINDS = Map.of("toy_chest", Kind.PUZZLE, "load_test", Kind.PUZZLE, "garbage_collection", Kind.HOOK, "pull_request", Kind.HOOK, "line_of_sight", Kind.HOOK);

    static Kind kind(String branch) {
        return KINDS.getOrDefault(branch, Kind.FIGHT);
    }

    private static final BlockState DOOR = Blocks.ACACIA_PLANKS.defaultBlockState();
    private static final int HIGH = 13, POLE = 14;

    /** The lift car behind the gate. */
    private static final Look CAR = new Look() {
        {
            dark = roof = Mix.of(Blocks.STRIPPED_ACACIA_WOOD);
            deck = Onb.DECK;
            deckRim = Mix.of(Blocks.STRIPPED_ACACIA_WOOD);
            stand = Blocks.STRIPPED_ACACIA_LOG.defaultBlockState();
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }
    };

    static void build(Site site, Sculpt s) {
        for (String id : SLOTS) front(site, s, id);
    }

    private static void front(Site site, Sculpt s, String id) {
        Spot p = Spot.of(id);
        int f = p.feet();
        String gate = "gate_" + id;
        s.fill(Sdf.cone(p.plot().x() + 0.5, p.plot().z() + 0.5, 7.5, 6, f, f + HIGH - 1), Beach.CASTLE);
        s.fill(Sdf.cylinder(p.plot().x() + 0.5, p.plot().z() + 0.5, 6.8, f + HIGH - 2, f + HIGH - 1), Beach.CROWN);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + 0.3;
            int x = (int) Math.floor(p.plot().x() + 0.5 + Math.cos(a) * 6.1), z = (int) Math.floor(p.plot().z() + 0.5 + Math.sin(a) * 6.1);
            s.box(x, f + HIGH, z, x, f + HIGH + 1, z, Beach.CROWN);
        }
        Look before = s.look;
        s.look = CAR;
        Halls.car(s, p.plot().x(), p.plot().z(), f - 1, p.faces());
        s.look = before;

        // The gatehouse: two small turned out towers with an arch between them.
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = p.mid(6.5, 0, side * 5);
            turret(s, at, f, 7);
        }
        p.each(5, 0, -4, 8, 6, 4, (x, y, z, out, up, right) -> {
            int a = Math.abs(right);
            boolean way = a <= 2 && up <= 3 || a <= 1 && up == 4;
            if (way) s.set(x, y, z, Sculpt.AIR);
            else if (up < 6) s.set(x, y, z, out == 8 && a <= 3 && up <= 5 ? Mix.of(Blocks.CUT_SANDSTONE) : Beach.CASTLE);
            else if (Math.floorMod(right, 2) == 0) s.set(x, y, z, Beach.CROWN);
        });
        p.clear(s, 4, 0, -1, 4, 3, 1);
        // Above the door's own cells the arch is closed, or you could climb over it.
        for (int right = -1; right <= 1; right++) s.set(p.x(6, right), f + 4, p.z(6, right), DOOR);
        p.each(5, -1, -2, 9, -1, 2, (x, y, z, out, up, right) -> s.set(x, y, z, Beach.PATH));
        for (int side = -1; side <= 1; side += 2) {
            s.set(p.x(9, side * 3), f, p.z(9, side * 3), Blocks.CHISELED_SANDSTONE);
            s.set(p.x(9, side * 3), f + 1, p.z(9, side * 3), Blocks.LANTERN);
        }

        BlockPos a = p.at(6, 0, -2), b = p.at(6, 3, 2);
        site.door(gate, Math.min(a.getX(), b.getX()), f, Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), f + 3, Math.max(a.getZ(), b.getZ()), DOOR, true);
        site.slots.add(id);
        int cx = p.plot().x(), cz = p.plot().z();
        site.portals.add(new Site.Portal(gate, box(cx - 2, f, cz - 2, cx + 2, f + 2, cz + 2), true, "wing:" + id));
        BlockPos in = p.plot().approach();
        site.arrival(gate, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, p.faces().toYRot());
        site.labels.put(gate, p.mid(9.6, 5.4, 0));

        flag(site, s, p, id);
        site.onSetup.add(live -> show(live, id));
    }

    /** A small round tower, too small for the battlements of a big one. */
    private static void turret(Sculpt s, Vec3 at, int f, int high) {
        s.fill(Sdf.cone(at.x, at.z, 2.7, 2.2, f, f + high - 1), Beach.CASTLE);
        s.fill(Sdf.cylinder(at.x, at.z, 2.6, f + high, f + high), Beach.CROWN);
        int x = (int) Math.floor(at.x), z = (int) Math.floor(at.z);
        for (int dx = -2; dx <= 2; dx += 2) for (int dz = -2; dz <= 2; dz += 2) if ((dx != 0 || dz != 0) && Math.abs(dx) + Math.abs(dz) < 4) s.set(x + dx, f + high + 1, z + dz, Beach.CROWN);
    }

    /** The pole, with the flag rolled up on it. What a run shows instead is a stage for each kind, and one for a shut door. */
    private static void flag(Site site, Sculpt s, Spot p, String id) {
        int foot = HIGH, top = HIGH + POLE;
        for (int up = foot - 3; up <= top; up++) s.set(p.x(3, -5), p.feet() + up, p.z(3, -5), Sculpt.AIR);
        p.each(0, foot, -4, 0, top, -4, (x, y, z, out, up, right) -> s.set(x, y, z, Blocks.STRIPPED_BIRCH_LOG));
        s.set(p.x(0, -4), p.feet() + top + 1, p.z(0, -4), Blocks.GOLD_BLOCK);
        List<BlockPos> rolled = new ArrayList<>();
        for (int up = top - 5; up < top; up++) rolled.add(p.at(0, up, -3));
        rolled.forEach(at -> s.set(at.getX(), at.getY(), at.getZ(), Blocks.WHITE_WOOL));

        for (Kind kind : Kind.values()) {
            site.stage(stage(id, kind), to -> {
                rolled.forEach(at -> to.set(at.getX(), at.getY(), at.getZ(), Sculpt.AIR));
                // Out from the pole, across the way you come, so the sign can be read from there. It waves a little at its end.
                p.each(0, top - 9, -3, 0, top - 1, 7, (x, y, z, out, up, right) -> {
                    int row = top - 2 - up, column = 5 - right;
                    boolean ink = row >= 0 && row < 7 && column >= 0 && column < 7 && kind.rows[row].charAt(column) == '#';
                    int wave = right == 7 ? 1 : 0;
                    to.set(x + p.faces().getStepX() * wave, y, z + p.faces().getStepZ() * wave, ink ? Blocks.BROWN_TERRACOTTA : cloth(row));
                });
            });
        }
        site.stage(stage(id, null), to -> {
            for (int right = -2; right <= 2; right++) {
                BlockPos low = p.at(8, 1 + (right + 2) / 2, right), high = p.at(8, 3 - (right + 2) / 2, right);
                to.set(low.getX(), low.getY(), low.getZ(), Blocks.STRIPPED_BIRCH_WOOD);
                to.set(high.getX(), high.getY(), high.getZ(), Blocks.STRIPPED_BIRCH_WOOD);
            }
        });
    }

    private static Block cloth(int row) {
        return row == -1 || row == 7 ? Blocks.ORANGE_TERRACOTTA : Blocks.WHITE_WOOL;
    }

    static String stage(String slot, Kind kind) {
        return slot + "_" + (kind == null ? "shut" : kind.name().toLowerCase(Locale.ROOT));
    }

    private static void show(LiveSite live, String slot) {
        String branch = live.run.wingAt(slot);
        live.stage(stage(slot, branch == null ? null : kind(branch)));
    }
}
