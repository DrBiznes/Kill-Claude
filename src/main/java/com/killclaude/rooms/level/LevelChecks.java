package com.killclaude.rooms.level;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;

/** What must hold for a level before anyone plays it: everything can be reached, and nowhere is a dead end. */
public final class LevelChecks {
    private LevelChecks() {}

    private static final int SAMPLES = 40;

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
        for (Site.Chest c : site.chests) touch(out, reach, "chest " + c.id(), c.pos());
        site.wools.forEach((id, pos) -> touch(out, reach, "wool " + id, pos));
        for (BlockPos p : site.monument) touch(out, reach, "monument", p);
        if (site.bigChest != null) touch(out, reach, "big chest", site.bigChest);
        if (site.shrine != null) touch(out, reach, "shrine", site.shrine);
        for (Site.Interact i : site.interacts) touch(out, reach, "interact " + i.id(), i.pos());
        for (Site.Zip z : site.zips) touch(out, reach, "zip", z.handle());
        for (Site.Portal p : site.portals) if (!reach.touches(p.volume())) out.add("portal " + p.id() + " is out of reach");
        for (Site.Fight f : site.fights) if (f.trigger().minX > -900 && !reach.touches(f.trigger())) out.add("fight " + f.id() + " never starts");
        for (Site.Fight f : site.fights) f.spawns().forEach(s -> spawn(out, site, reach, "fight " + f.id(), s));
        site.examSpawns.forEach(s -> spawn(out, site, reach, "exam", s));
        for (Site.Body b : site.bodies.values()) {
            boolean any = false;
            for (BlockPos p : BlockPos.betweenClosed(b.from(), b.to())) any |= !site.volume.isAir(p.getX(), p.getY(), p.getZ());
            if (!any) out.add("body " + b.id() + " is empty");
        }

        // From anywhere you can get to, you can get out again.
        List<BlockPos> all = reach.all();
        Random random = new Random(7);
        for (int i = 0; i < SAMPLES && !all.isEmpty(); i++) {
            BlockPos from = all.get(random.nextInt(all.size()));
            Reachable again = new Reachable(site).flood(from);
            boolean free = again.reached(start) || site.portals.stream().anyMatch(p -> p.to().equals("back") && again.touches(p.volume()));
            if (!free) out.add("stuck at " + from.toShortString() + " (" + again.count() + " spots)");
        }
        return out;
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
    }
}
