package com.killclaude.rooms.level;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.Blocks;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Volume;
import com.killclaude.KcIds;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestModule;
import com.killclaude.rooms.lift.LiftChecks;
import com.killclaude.rooms.shrine.ShrineKind;
import com.killclaude.rooms.shrine.ShrineModule;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import com.killclaude.physics.rope.RopeAnchor;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.physics.rope.RopeBlockEntity;
import com.killclaude.physics.rope.RopeCurve;
import com.killclaude.physics.rope.RopeModule;

/** What must hold for a level before anyone plays it: everything can be reached, and nowhere is a dead end. */
public final class LevelChecks {
    private LevelChecks() {}

    /** The shrine spot keeps a 3 by 3 by 3 of air on floor, and one more row of floor in front of it that can be walked to. */
    /** Each node of the grove is air on a full stand, with floor in front of it that can be walked to. */
    private static void grove(List<String> out, Site site, Reachable reach, Site.Grove grove) {
        List<BlockPos> nodes = grove.nodes();
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos node = nodes.get(i), front = node.relative(grove.facing()).below();
            if (!site.volume.isAir(node.getX(), node.getY(), node.getZ())) out.add("grove node " + i + " has no room at " + node.toShortString());
            if (!site.volume.isFull(node.getX(), node.getY() - 1, node.getZ())) out.add("grove node " + i + " has no stand at " + node.below().toShortString());
            if (!site.volume.isFull(front.getX(), front.getY() - 1, front.getZ())) out.add("grove node " + i + " has no floor in front at " + front.below().toShortString());
            for (int up = 0; up < 2; up++) {
                if (!site.volume.isAir(front.getX(), front.getY() + up, front.getZ())) out.add("grove node " + i + " has no room in front at " + front.above(up).toShortString());
            }
            for (Site.ChestSpot chest : site.chestSpots) if (chest.pos().closerThan(node, 2)) out.add("the grove is on chest spot " + chest.id());
            if (site.shrineSpot != null && site.shrineSpot.pos().closerThan(node, 5)) out.add("the grove is on the shrine spot");
            stand(out, reach, "whoever takes from grove node " + i, front);
        }
    }

    private static void shrineSpot(List<String> out, Site site, Reachable reach, Site.ShrineSpot spot) {
        Direction front = spot.facing(), side = front.getClockWise();
        for (int across = -1; across <= 1; across++) {
            for (int ahead = -1; ahead <= 2; ahead++) {
                BlockPos at = spot.pos().relative(front, ahead).relative(side, across);
                if (!site.volume.isFull(at.getX(), at.getY() - 1, at.getZ())) out.add("the shrine spot has no floor at " + at.below().toShortString());
                for (int up = 0; up < (ahead == 2 ? 2 : 3); up++) {
                    if (!site.volume.isAir(at.getX(), at.getY() + up, at.getZ())) out.add("the shrine spot has no room at " + at.above(up).toShortString());
                }
                for (Site.ChestSpot chest : site.chestSpots) if (chest.pos().closerThan(at, 2)) out.add("the shrine spot is on chest spot " + chest.id());
            }
        }
        stand(out, reach, "whoever uses the shrine spot", spot.pos().relative(front, 2));
    }

    /** @return problems, empty when the level is fine */
    public static List<String> run(Site site) {
        List<String> out = new ArrayList<>();
        Site.Arrival in = site.arrivals.get("in");
        if (in == null) return List.of("no arrival 'in'");
        BlockPos start = BlockPos.containing(in.pos());
        Reachable reach = new Reachable(site);
        if (!reach.standable(start.getX(), start.getY(), start.getZ())) out.add("cannot stand at the start " + start.toShortString());
        reach.flood(start);

        for (Site.Arrival a : site.arrivals.values()) stand(out, reach, "arrival " + a.id(), BlockPos.containing(a.pos()));
        // Whoever arrives at a building's door must not stand where the door takes them straight back.
        for (Site.Building b : site.buildings.values()) {
            var leaning = LivePortals.leaning(site, b.id());
            Site.Arrival outside = site.arrivals.get("gate_" + b.id()), inside = site.arrivals.get("in_" + b.id());
            if (outside != null && (leaning.contains(outside.pos().add(0, 0.1, 0)) || b.door().contains(outside.pos().add(0, 0.1, 0)))) out.add("arrival gate_" + b.id() + " is at the door, which takes them in again");
            if (inside != null && leaning.contains(inside.pos().add(0, 0.1, 0))) out.add("arrival in_" + b.id() + " leans on the door, which takes them out again");
        }
        for (Site.Chest c : site.chests) touch(out, reach, "chest " + c.id(), c.pos());
        for (Site.ChestSpot c : site.chestSpots) {
            loot(out, site, reach, "chest spot " + c.id(), c.pos());
            room(out, site, "chest spot " + c.id(), c, 2);
        }
        for (Site.Secret c : site.secrets) {
            stands(out, site, "secret " + c.id(), c.pos());
            room(out, site, "secret " + c.id(), c.spot(), 1);
        }
        for (Site.Lid lid : site.lids) {
            for (BlockPos p : lid.cells()) if (!site.volume.isFull(p.getX(), p.getY(), p.getZ())) out.add("lid " + lid.id() + " has a hole at " + p.toShortString());
            if (lid.cells().stream().noneMatch(p -> site.volume.isOpen(p.getX(), p.getY() - 1, p.getZ()))) out.add("lid " + lid.id() + " has nothing under it");
            for (BlockPos p : lid.cells()) if (!site.volume.isOpen(p.getX(), p.getY() + 1, p.getZ())) out.add("lid " + lid.id() + " is buried at " + p.toShortString());
        }
        for (Site.Shrine c : site.shrines) {
            loot(out, site, reach, "shrine " + c.id(), c.pos());
            List<BlockPos> cells = new ArrayList<>();
            ShrineModule.PART.get().around(c.kind() == Site.ShrineKind.COMBAT ? ShrineKind.COMBAT : ShrineKind.MOUNTAIN, c.facing(), c.pos(), p -> true, (p, part) -> cells.add(p.subtract(c.pos())));
            room(out, site, "shrine " + c.id(), c.pos(), c.facing(), cells, 2);
        }
        for (Site.Supply c : site.supplies) loot(out, site, reach, "supply " + c.id(), c.pos());
        if (site.shrineSpot != null) shrineSpot(out, site, reach, site.shrineSpot);
        if (site.grove != null) grove(out, site, reach, site.grove);
        for (Site.Goods c : site.goods) loot(out, site, reach, "goods " + c.id(), c.pos());
        for (Site.Shrine c : site.shrines) c.spawns().forEach(s -> spawn(out, site, reach, "shrine " + c.id(), s));
        for (Site.Quest c : site.quests) {
            stand(out, reach, "quest " + c.id(), c.home());
            for (BlockPos p : c.marks()) touch(out, reach, "mark of quest " + c.id(), p);
        }
        for (Site.Lost c : site.lost) {
            stand(out, reach, "lost one " + c.id(), c.feet());
            loot(out, site, reach, "letterbox of " + c.id(), c.letterbox());
            for (BlockPos p : c.round()) loot(out, site, reach, "flower of " + c.id(), p);
        }
        for (Site.Local c : site.locals) {
            // Whoever keeps the shop stands behind a counter, where nobody else gets to.
            if (c.keeper()) stands(out, site, "the locals' shopkeeper", c.pos());
            else stand(out, reach, "local " + c.id(), c.pos());
            if (c.to() != null) stand(out, reach, "the walk of local " + c.id(), c.to());
        }
        site.wools.forEach((id, pos) -> touch(out, reach, "wool " + id, pos));
        for (BlockPos p : site.monument) touch(out, reach, "monument", p);
        if (site.bigChest != null) touch(out, reach, "big chest", site.bigChest);
        if (site.shrine != null) touch(out, reach, "shrine", site.shrine);
        for (Site.Interact i : site.interacts) touch(out, reach, "interact " + i.id(), i.pos());
        for (Site.Zip z : site.zips) touch(out, reach, "zip", z.handle());
        for (Site.Zip z : site.zips) ride(out, site, z);
        LiftChecks.run(out, site, reach);
        for (Site.Portal p : site.portals) if (!reach.touches(p.volume())) out.add("portal " + p.id() + " is out of reach");
        for (Site.Fight f : site.fights) if (f.trigger().minX > -900 && !reach.touches(f.trigger())) out.add("fight " + f.id() + " never starts");
        for (Site.Fight f : site.fights) f.spawns().forEach(s -> spawn(out, site, reach, "fight " + f.id(), s));
        site.examSpawns.forEach(s -> spawn(out, site, reach, "exam", s));
        for (Site.Body b : site.bodies.values()) {
            boolean any = false;
            for (BlockPos p : BlockPos.betweenClosed(b.from(), b.to())) any |= !site.volume.isAir(p.getX(), p.getY(), p.getZ());
            if (!any) out.add("body " + b.id() + " is empty");
            if (b.path() != null) sweep(out, site, b, b.path());
            if (site.laterPaths.containsKey(b.id())) sweep(out, site, b, site.laterPaths.get(b.id()));
        }
        Guards.check(out, site);

        chains(out, site.volume);
        ropeEnds(out, site.volume);
        // Over the hub's void the hub itself catches people, and nobody builds or breaks there.
        if (site.dimension == KcIds.RUN) {
            loose(out, site);
            holes(out, site, reach);
        }
        for (Plot plot : site.plots) plot(out, site, reach, plot);
        for (Site.Door d : site.doors.values()) door(out, site, d);
        for (Site.Smile smile : site.smiles) if (!smile.seen(site, smile.from(), smile.at().subtract(smile.from()))) out.add("smile " + smile.id() + " can no longer be seen from " + smile.from());
        for (Site.Hook hook : site.hooks) hook(out, site, reach, hook);

        // A few ledges you have to be lifted off are fine. A room of them is a mistake.
        if (site.traps.size() > reach.count() / 20) out.add(site.traps.size() + " of " + reach.count() + " spots have no way out, such as " + BlockPos.of(site.traps.iterator().nextLong()).toShortString());
        for (Site.Fight f : site.fights) for (Site.Spawn s : f.spawns()) if (site.traps.contains(BlockPos.containing(s.pos()).asLong())) out.add("fight " + f.id() + " has a spawn nobody can leave");
        for (Site.Chest c : site.chests) if (!safe(site, reach, c.pos())) out.add("chest " + c.id() + " is a trap");
        roads(out, site);
        return out;
    }

    private static boolean passable(BlockState b, boolean feet) {
        // Roads climb on slabs and stairs.
        return !b.blocksMotion() && b.getFluidState().isEmpty() || feet && (b.getBlock() instanceof SlabBlock || b.getBlock() instanceof StairBlock);
    }

    /** Nothing stands across a road: a party can walk it from end to end on its own paving, not only around what is in the way. */
    private static void roads(List<String> out, Site site) {
        for (Land.Road road : site.roads) {
            // The way as wide as it has to be: the corners of all squares of paving with nothing on them.
            Map<Long, Integer> tops = new HashMap<>();
            for (List<BlockPos> step : road.steps()) {
                for (BlockPos p : step) {
                    int y = p.getY();
                    // Over water it is a bridge that is walked on.
                    while (y < p.getY() + 8 && !clear(site, p.atY(y)) && wet(site, p)) y++;
                    if (clear(site, p.atY(y))) tops.put(BlockPos.asLong(p.getX(), 0, p.getZ()), y);
                }
            }
            Set<Long> wide = new HashSet<>();
            for (long at : tops.keySet()) {
                boolean all = true;
                for (int dx = 0; dx < road.need(); dx++) for (int dz = 0; dz < road.need(); dz++) all &= tops.containsKey(BlockPos.offset(at, dx, 0, dz));
                if (all) wide.add(at);
            }
            int from = 0, last = road.steps().size() - 1;
            while (from < last) {
                Set<Long> seen = new HashSet<>();
                ArrayDeque<Long> queue = new ArrayDeque<>();
                for (int i = from; i < Math.min(from + 8, last); i++) for (BlockPos p : road.steps().get(i)) start(p, wide, seen, queue);
                while (!queue.isEmpty()) {
                    long at = queue.poll();
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        long next = BlockPos.offset(at, d);
                        if (wide.contains(next) && Math.abs(tops.get(next) - tops.get(at)) <= 1 && seen.add(next)) queue.add(next);
                    }
                }
                int reached = from;
                for (int i = from; i <= last; i++) if (road.steps().get(i).stream().anyMatch(p -> seen.contains(BlockPos.asLong(p.getX(), 0, p.getZ())))) reached = i;
                // The end of it belongs to whatever it leads to.
                if (reached >= last - 8) break;
                List<BlockPos> stuck = road.steps().get(reached);
                out.add("a road is blocked at " + stuck.get(stuck.size() / 2).toShortString());
                from = reached + 8;
            }
        }
    }

    private static boolean clear(Site site, BlockPos feet) {
        return passable(site.volume.at(feet.getX(), feet.getY(), feet.getZ()), true) && passable(site.volume.at(feet.getX(), feet.getY() + 1, feet.getZ()), false);
    }

    private static boolean wet(Site site, BlockPos p) {
        for (int y = p.getY(); y < p.getY() + 3; y++) if (!site.volume.at(p.getX(), y, p.getZ()).getFluidState().isEmpty()) return true;
        return false;
    }

    private static void start(BlockPos p, Set<Long> wide, Set<Long> seen, ArrayDeque<Long> queue) {
        long at = BlockPos.asLong(p.getX(), 0, p.getZ());
        if (wide.contains(at) && seen.add(at)) queue.add(at);
    }

    /**
     * Minecraft's chain only joins straight on. One that holds on to nothing at either end is a step of a slanted chain, which
     * looks broken: those are {@code Sculpt.rope} (ROOM_KIT §4k).
     */
    static void chains(List<String> out, Volume v) {
        List<BlockPos> bad = new ArrayList<>();
        v.forEachSection((key, states) -> {
            for (int i = 0; i < states.length; i++) {
                if (states[i] == null || !states[i].is(Blocks.CHAIN)) continue;
                BlockPos at = new BlockPos((SectionPos.x(key) << 4) + (i & 15), (SectionPos.y(key) << 4) + (i >> 8), (SectionPos.z(key) << 4) + (i >> 4 & 15));
                Direction.Axis axis = states[i].getValue(ChainBlock.AXIS);
                if (!held(v, at, axis, 1) && !held(v, at, axis, -1)) bad.add(at);
            }
        });
        if (!bad.isEmpty()) out.add(bad.size() + " chain blocks hold on to nothing, such as at " + bad.getFirst().toShortString() + ": a slanted chain is built with Sculpt.rope");
    }

    /**
     * Every end of a rope or chain needs a block to hold it: the game draws its bracket there, and none where there is no block
     * ({@link RopeAnchor}).
     */
    static void ropeEnds(List<String> out, Volume v) {
        List<String> bad = new ArrayList<>();
        for (var entry : v.blockEntities().long2ObjectEntrySet()) {
            BlockPos cell = BlockPos.of(entry.getLongKey());
            if (!v.at(cell.getX(), cell.getY(), cell.getZ()).is(RopeModule.BLOCK.get())) continue;
            Vec3[] ends = RopeBlockEntity.ends(cell, entry.getValue());
            double sag = entry.getValue().getDouble("sag");
            for (int e = 0; e < 2; e++) {
                Vec3 away = RopeCurve.at(ends[0], ends[1], sag, e == 0 ? 0.02 : 0.98).subtract(ends[e]).normalize();
                if (!Sculpt.dangles(ends[e], ends[1 - e]) && RopeAnchor.find(p -> Sculpt.holds(v, p), ends[e], away) == null) bad.add(String.format("%.1f, %.1f, %.1f", ends[e].x, ends[e].y, ends[e].z));
            }
        }
        if (!bad.isEmpty()) out.add(bad.size() + " rope or chain ends have no block within " + RopeAnchor.REACH + " to hold them, so they get no bracket: at " + String.join("; ", bad));
    }

    private static boolean held(Volume v, BlockPos at, Direction.Axis axis, int way) {
        BlockPos.MutableBlockPos next = at.mutable();
        BlockState state;
        do {
            next.move(axis == Direction.Axis.X ? way : 0, axis == Direction.Axis.Y ? way : 0, axis == Direction.Axis.Z ? way : 0);
            state = v.at(next.getX(), next.getY(), next.getZ());
        } while (state.is(Blocks.CHAIN) && state.getValue(ChainBlock.AXIS) == axis);
        return !state.isAir() && !state.liquid() && !state.is(Blocks.CHAIN);
    }

    /** Sand and gravel with nothing under them slide away the first time something beside them changes. */
    private static void loose(List<String> out, Site site) {
        List<BlockPos> bad = new ArrayList<>();
        site.volume.forEachSection((key, states) -> {
            BlockPos corner = SectionPos.of(key).origin();
            for (int i = 0; i < 4096; i++) {
                if (states[i] == null || !(states[i].getBlock() instanceof FallingBlock)) continue;
                BlockPos at = corner.offset(i & 15, i >> 8, i >> 4 & 15);
                if (FallingBlock.isFree(site.authored(at.below()))) bad.add(at);
            }
        });
        if (!bad.isEmpty()) out.add("loose " + site.authored(bad.getFirst()).getBlock() + " hangs in " + bad.size() + " places, first " + bad.getFirst().toShortString());
    }

    /** One step from anywhere, there is a floor under you or a pit that catches you. What moves away is no floor. */
    private static void holes(List<String> out, Site site, Reachable reach) {
        Set<BlockPos> moving = new HashSet<>();
        for (Site.Body b : site.bodies.values()) if (b.path() != null) for (BlockPos p : BlockPos.betweenClosed(b.from(), b.to())) moving.add(p.immutable());
        int bottom = site.volume.bounds()[1], bad = 0;
        Set<Long> done = new HashSet<>();
        BlockPos first = null;
        for (BlockPos spot : reach.all()) {
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                BlockPos from = spot.offset(d[0], 0, d[1]);
                if (!site.volume.isOpen(from.getX(), from.getY(), from.getZ()) || !done.add(from.asLong())) continue;
                BlockPos at = from.below();
                while (at.getY() >= bottom && !caught(site, moving, at)) at = at.below();
                if (at.getY() < bottom && bad++ == 0) first = from;
            }
        }
        if (first != null) out.add("the void is open in " + bad + " places, such as under " + first.toShortString());
    }

    private static boolean caught(Site site, Set<BlockPos> moving, BlockPos at) {
        if (!site.volume.isAir(at.getX(), at.getY(), at.getZ()) && !moving.contains(at)) return true;
        return site.pits.stream().anyMatch(pit -> pit.contains(Vec3.atCenterOf(at)));
    }

    /** Nobody may be pulled through rock: a head inside a solid block gets hurt. The two ends are the posts' own business. */
    private static void ride(List<String> out, Site site, Site.Zip zip) {
        double far = zip.a().distanceTo(zip.b());
        for (double d = zip.t0() * far + 1; d < zip.t1() * far - 1; d += 0.5) {
            BlockPos head = BlockPos.containing(zip.feet(d / far).add(0, 1.6, 0));
            if (!site.volume.isFull(head.getX(), head.getY(), head.getZ()) || !site.authored(head).canOcclude()) continue;
            out.add("zip at " + zip.handle().toShortString() + " goes through " + site.authored(head).getBlock() + " at " + head.toShortString());
            return;
        }
    }

    /** Nothing hangs in front of a doorway or behind it, as high as a jump goes. A level can be crossed without this and still look wrong. */
    private static void door(List<String> out, Site site, Site.Door door) {
        BoundingBox box = BoundingBox.encapsulatingPositions(door.cells()).orElseThrow();
        if (box.getXSpan() > 1 && box.getZSpan() > 1) return;
        Direction through = box.getXSpan() == 1 ? Direction.EAST : Direction.SOUTH;
        List<BlockPos> bad = new ArrayList<>();
        for (BlockPos cell : door.cells()) {
            if (cell.getY() > box.minY() + 2) continue;
            for (BlockPos p : List.of(cell.relative(through), cell.relative(through.getOpposite()))) if (!site.volume.isOpen(p.getX(), p.getY(), p.getZ())) bad.add(p);
        }
        if (!bad.isEmpty()) out.add("door " + door.id() + " is blocked in " + bad.size() + " places, first " + site.authored(bad.getFirst()).getBlock() + " at " + bad.getFirst().toShortString());
    }

    /** Ground still kept for a builder is flat, empty and at the end of a way you can walk. */
    private static void plot(List<String> out, Site site, Reachable reach, Plot plot) {
        stand(out, reach, "plot " + plot.id() + ", its approach", plot.approach());
        stand(out, reach, "plot " + plot.id(), plot.feet());
        int r = plot.radius(), bad = 0;
        BlockPos first = null;
        for (int x = plot.x() - r; x <= plot.x() + r; x++) {
            for (int z = plot.z() - r; z <= plot.z() + r; z++) {
                if (Math.hypot(x - plot.x(), z - plot.z()) > r) continue;
                boolean fine = site.volume.isFull(x, plot.y(), z);
                for (int up = 1; up <= 3; up++) fine &= site.volume.isOpen(x, plot.y() + up, z);
                if (fine || bad++ > 0) continue;
                first = new BlockPos(x, plot.y(), z);
            }
        }
        if (first != null) out.add("plot " + plot.id() + " is not free and flat in " + bad + " places, first " + first.toShortString());
    }

    /** Something the run puts on an empty spot: free, standing on something, in reach, and no trap. */
    private static void loot(List<String> out, Site site, Reachable reach, String what, BlockPos pos) {
        touch(out, reach, what, pos);
        stands(out, site, what, pos);
        if (!safe(site, reach, pos)) out.add(what + " is a trap");
    }

    private static void stands(List<String> out, Site site, String what, BlockPos pos) {
        if (!site.volume.isOpen(pos.getX(), pos.getY(), pos.getZ())) out.add(what + " at " + pos.toShortString() + " is inside " + site.authored(pos).getBlock());
        if (site.volume.isOpen(pos.getX(), pos.getY() - 1, pos.getZ())) out.add(what + " at " + pos.toShortString() + " floats");
    }

    /** The largest kind has to fit, whichever the seed puts there. */
    private static void room(List<String> out, Site site, String what, Site.ChestSpot spot, int deep) {
        for (ChestKind kind : List.of(ChestKind.LARGE, ChestKind.GOLDEN)) {
            if (!room(out, site, what, spot.pos(), spot.facing(), ChestModule.PART.get().around(kind, spot.facing()).keySet(), deep)) return;
        }
    }

    /** Whether nothing is where these cells go, and there is a place in front to stand in and for what comes out: three wide, and behind that a way to step back. */
    private static boolean room(List<String> out, Site site, String what, BlockPos pos, Direction facing, Collection<BlockPos> cells, int deep) {
        int front = 0;
        for (BlockPos by : cells) {
            front = Math.max(front, by.getX() * facing.getStepX() + by.getZ() * facing.getStepZ());
            BlockPos p = pos.offset(by);
            if (site.volume.isAir(p.getX(), p.getY(), p.getZ())) continue;
            out.add(what + " at " + pos.toShortString() + " facing " + facing + " has no room for a big one, " + site.authored(p).getBlock() + " " + by.toShortString());
            return false;
        }
        for (int far = front + 1; far <= front + deep; far++) for (int side = -1; side <= 1; side++) for (int up = 0; up <= 1; up++) {
            if (far > front + 1 && side != 0) continue;
            BlockPos p = pos.relative(facing, far).relative(facing.getClockWise(), side).above(up);
            // Snow, a slab, a lantern: you walk over it.
            if (site.volume.isOpen(p.getX(), p.getY(), p.getZ()) || site.volume.at(p.getX(), p.getY(), p.getZ()).is(Blocks.LADDER) || up == 0 && site.volume.at(p.getX(), p.getY(), p.getZ()).getCollisionShape(EmptyBlockGetter.INSTANCE, p).max(Direction.Axis.Y) < 0.6) continue;
            out.add(what + " at " + pos.toShortString() + " facing " + facing + " has " + site.authored(p).getBlock() + " in front of it, " + p.subtract(pos).toShortString());
            return false;
        }
        return true;
    }

    private static boolean safe(Site site, Reachable reach, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) if (reach.reached(p) && !site.traps.contains(p.asLong())) return true;
        return false;
    }

    /**
     * What speed alone can reach that is meant to need a ride or the Hookshot. Not a mistake by itself: a shortcut for
     * an expert is fine, a whole branch skipped is not. It ignores the runway the speed needs, so it says too much, never too little.
     */
    public static List<String> skips(Site site) {
        Site.Arrival in = site.arrivals.get("in");
        if (in == null || site.routes.isEmpty() && site.hooks.isEmpty() && site.chests.isEmpty() && site.wools.isEmpty()) return List.of();
        BlockPos start = BlockPos.containing(in.pos());
        Reachable slow = new Reachable(site, Reachable.EVERYONE, false).flood(start), fast = new Reachable(site, Reachable.FASTEST, false).flood(start);
        List<String> out = new ArrayList<>();
        for (Site.Route r : site.routes) if (!slow.reached(r.to()) && fast.reached(r.to())) out.add("ride to " + r.to().toShortString() + " by jumping " + fast.bigJumps(r.to()));
        for (Site.Hook h : site.hooks) if (!slow.reached(h.land()) && fast.reached(h.land())) out.add("hook " + h.id() + " by jumping " + fast.bigJumps(h.land()));
        for (Site.Chest c : site.chests) if (!slow.canTouch(c.pos()) && fast.canTouch(c.pos())) out.add("chest " + c.id());
        site.wools.forEach((id, pos) -> {
            if (!slow.canTouch(pos) && fast.canTouch(pos)) out.add("wool " + id + " by jumping " + fast.bigJumps(pos));
        });
        return out;
    }

    /**
     * The wools with a way of open air to them before a single door has opened. Anyone may have any move in their first branch
     * (COMBAT_AND_ITEMS §2.5), so what keeps them from a wool has to be a door, never a height or a gap.
     */
    public static List<String> unguarded(Site site) {
        Site.Arrival in = site.arrivals.get("in");
        if (in == null || site.wools.isEmpty()) return List.of();
        LongOpenHashSet shut = new LongOpenHashSet();
        for (Site.Door door : site.doors.values()) if (door.startsShut()) for (BlockPos cell : door.cells()) shut.add(cell.asLong());
        int[] box = site.volume.bounds();
        int wide = box[3] - box[0] + 3, high = box[4] - box[1] + 3, deep = box[5] - box[2] + 3;
        // With a layer of nothing all round, for whoever gets outside.
        BitSet seen = new BitSet(Math.multiplyExact(Math.multiplyExact(wide, high), deep));
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
        BlockPos start = BlockPos.containing(in.pos());
        int first = ((start.getY() - box[1] + 1) * deep + start.getZ() - box[2] + 1) * wide + start.getX() - box[0] + 1;
        seen.set(first);
        queue.enqueue(first);
        while (!queue.isEmpty()) {
            int at = queue.dequeueInt(), x = at % wide, z = at / wide % deep, y = at / wide / deep;
            for (Direction way : Direction.values()) {
                int nx = x + way.getStepX(), ny = y + way.getStepY(), nz = z + way.getStepZ();
                if (nx < 0 || ny < 0 || nz < 0 || nx >= wide || ny >= high || nz >= deep) continue;
                int next = (ny * deep + nz) * wide + nx, wx = nx + box[0] - 1, wy = ny + box[1] - 1, wz = nz + box[2] - 1;
                if (seen.get(next) || !site.volume.isOpen(wx, wy, wz) || shut.contains(BlockPos.asLong(wx, wy, wz))) continue;
                seen.set(next);
                queue.enqueue(next);
            }
        }
        List<String> out = new ArrayList<>();
        site.wools.forEach((id, wool) -> {
            for (Direction way : Direction.values()) {
                BlockPos p = wool.relative(way);
                if (!seen.get(((p.getY() - box[1] + 1) * deep + p.getZ() - box[2] + 1) * wide + p.getX() - box[0] + 1)) continue;
                out.add(id);
                return;
            }
        });
        return out;
    }

    /** How far a pull may be, a little short of the Hookshot's 24. */
    private static final double HOOK_RANGE = 22.5;

    /** Every anchor in reach and in sight of the one before, with room for a player along the rope, and ground under the last. */
    private static void hook(List<String> out, Site site, Reachable reach, Site.Hook hook) {
        Vec3 feet = hook.from();
        if (!reach.reached(BlockPos.containing(feet))) out.add("hook " + hook.id() + " starts out of reach at " + feet);
        for (BlockPos anchor : hook.anchors()) {
            Vec3 eye = feet.add(0, 1.62, 0), centre = Vec3.atCenterOf(anchor);
            Vec3 face = new net.minecraft.world.phys.AABB(anchor).clip(eye, centre).orElse(centre);
            if (eye.distanceTo(face) > HOOK_RANGE) out.add("hook " + hook.id() + ": anchor " + anchor.toShortString() + " is " + Math.round(eye.distanceTo(face)) + " blocks away");
            // The grip is the middle of the face that is hit.
            Vec3 off = face.subtract(centre);
            Vec3 grip = centre.add(Vec3.atLowerCornerOf(net.minecraft.core.Direction.getNearest(off.x, off.y, off.z).getNormal()).scale(0.5));
            Vec3 chest = feet.add(0, 1.35, 0), hang = com.killclaude.items.tool.HookMotion.hang(chest, grip, true);
            for (double t = 0; t <= 1; t += 0.01) {
                BlockPos sight = BlockPos.containing(eye.lerp(face.add(eye.subtract(face).normalize().scale(0.05)), t));
                if (!site.volume.isOpen(sight.getX(), sight.getY(), sight.getZ())) {
                    out.add("hook " + hook.id() + ": " + site.volume.at(sight.getX(), sight.getY(), sight.getZ()).getBlock() + " at " + sight.toShortString() + " hides anchor " + anchor.toShortString());
                    break;
                }
            }
            Vec3 blocked = null;
            for (double t = 0; t <= 1 && blocked == null; t += 0.01) {
                Vec3 at = chest.lerp(hang, t);
                for (int c = 0; c < 12 && blocked == null; c++) {
                    BlockPos p = BlockPos.containing(at.x + ((c & 1) == 0 ? -0.29 : 0.29), at.y - 1.3 + (c >> 2) * 0.85, at.z + ((c & 2) == 0 ? -0.29 : 0.29));
                    if (!site.volume.isOpen(p.getX(), p.getY(), p.getZ())) blocked = Vec3.atLowerCornerOf(p);
                }
            }
            if (blocked != null) out.add("hook " + hook.id() + ": the pull to " + anchor.toShortString() + " bumps into " + blocked);
            feet = hang.subtract(0, 1.35, 0);
        }
        BlockPos drop = BlockPos.containing(feet);
        while (drop.getY() > site.volume.bounds()[1] && site.volume.isOpen(drop.getX(), drop.getY() - 1, drop.getZ())) drop = drop.below();
        if (Math.abs(drop.getY() - hook.land().getY()) > 1 || drop.distManhattan(hook.land()) > 5) out.add("hook " + hook.id() + " lets go over " + drop.toShortString() + ", not " + hook.land().toShortString());
    }

    /**
     * How far into a platform's blocks the level may come before the two touch. {@link com.killclaude.physics.SableBridge#slim}
     * leaves a sixteenth at each side: one that slides may be flush with the level and no closer, so that it never rests
     * against it. The corners of one that turns may graze by most of that sixteenth, in passing.
     */
    private static final double FLUSH = 0.01, GRAZE = 0.05;

    /** A platform must not touch the level anywhere on its way. */
    private static void sweep(List<String> out, Site site, Site.Body body, KinematicMover.Path path) {
        Set<BlockPos> cells = new HashSet<>();
        Vec3 middle = Vec3.ZERO;
        for (BlockPos p : BlockPos.betweenClosed(body.from(), body.to())) {
            if (site.volume.isAir(p.getX(), p.getY(), p.getZ())) continue;
            cells.add(p.immutable());
            middle = middle.add(Vec3.atCenterOf(p));
        }
        if (cells.isEmpty()) return;
        middle = middle.scale(1.0 / cells.size());
        double tight = path.topSpin() > 0 ? GRAZE : FLUSH;
        for (double t = 0; t < 60; t += 0.1) {
            Vec3 offset = path.offset(t);
            double sin = Math.sin(path.yaw(t)), cos = Math.cos(path.yaw(t)), dip = Math.sin(-path.pitch(t)), flat = Math.cos(path.pitch(t));
            for (BlockPos cell : cells) {
                for (int corner = 0; corner < 8; corner++) {
                    double x = cell.getX() + ((corner & 1) == 0 ? tight : 1 - tight) - middle.x, across = cell.getZ() + ((corner & 2) == 0 ? tight : 1 - tight) - middle.z;
                    double high = cell.getY() + ((corner & 4) == 0 ? tight : 1 - tight) - middle.y, z = high * dip + across * flat;
                    BlockPos at = BlockPos.containing(middle.x + offset.x + x * cos + z * sin, middle.y + high * flat - across * dip + offset.y,
                            middle.z + offset.z - x * sin + z * cos);
                    if (!cells.contains(at) && !site.volume.isOpen(at.getX(), at.getY(), at.getZ()) && !hasLeft(site, body, at, t)) {
                        out.add("platform " + body.id() + " runs into " + site.volume.at(at.getX(), at.getY(), at.getZ()).getBlock() + " at " + at.toShortString() + " after " + Math.round(t) + " s");
                        return;
                    }
                }
            }
        }
    }

    /** What was authored there is another platform, which has moved on by now: two that follow each other round. */
    private static boolean hasLeft(Site site, Site.Body self, BlockPos at, double seconds) {
        for (Site.Body other : site.bodies.values()) {
            // What lies loose on a platform goes with it.
            if (other != self && other.path() == null && other.pivot() == null && within(other, at)) return true;
            if (other == self || other.path() == null || other.path().topSpin() > 0 || !within(other, at)) continue;
            return !within(other, BlockPos.containing(Vec3.atCenterOf(at).subtract(other.path().offset(seconds))));
        }
        return false;
    }

    private static boolean within(Site.Body body, BlockPos at) {
        return at.getX() >= body.from().getX() && at.getY() >= body.from().getY() && at.getZ() >= body.from().getZ()
                && at.getX() <= body.to().getX() && at.getY() <= body.to().getY() && at.getZ() <= body.to().getZ();
    }

    private static void stand(List<String> out, Reachable reach, String what, BlockPos pos) {
        if (!reach.reached(pos)) out.add(what + " at " + pos.toShortString() + " is out of reach, nearest " + reach.nearest(pos).toShortString());
    }

    private static void touch(List<String> out, Reachable reach, String what, BlockPos pos) {
        if (!reach.canTouch(pos)) out.add(what + " at " + pos.toShortString() + " is out of reach, nearest " + reach.nearest(pos).toShortString());
    }

    private static void spawn(List<String> out, Site site, Reachable reach, String what, Site.Spawn spawn) {
        BlockPos p = BlockPos.containing(spawn.pos());
        boolean fine = spawn.mode() == Site.Mode.AIR ? site.volume.isOpen(p.getX(), p.getY(), p.getZ()) && site.volume.isOpen(p.getX(), p.getY() + 1, p.getZ())
                : reach.standable(p.getX(), p.getY(), p.getZ());
        if (!fine) out.add(what + ": nothing can spawn at " + p.toShortString() + " (" + spawn.mode() + ")");
        else if (spawn.mode() != Site.Mode.AIR && !what.equals("exam") && room(site, p) < ROOM) out.add(what + ": whoever spawns at " + p.toShortString() + " (" + spawn.mode() + ") is walled in");
    }

    /**
     * A spawn with less open space than this around it is a box: nobody gets out of it, and no shot or sword gets in.
     * The last fight's are let off: its enemies wait behind gates that open (FinaleArena).
     */
    private static final int ROOM = 30;

    /** How many cells a body's height open can be reached from here by going straight north, east, south or west, counted up to {@link #ROOM}. */
    private static int room(Site site, BlockPos from) {
        Set<Long> seen = new HashSet<>(List.of(from.asLong()));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty() && seen.size() < ROOM) {
            BlockPos at = next.poll();
            for (Direction way : Direction.Plane.HORIZONTAL) {
                BlockPos to = at.relative(way);
                if (site.volume.isOpen(to.getX(), to.getY(), to.getZ()) && site.volume.isOpen(to.getX(), to.getY() + 1, to.getZ()) && seen.add(to.asLong())) next.add(to);
            }
        }
        return seen.size();
    }
}
