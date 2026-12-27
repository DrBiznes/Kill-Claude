package com.killclaude.rooms.lift;

import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** What must hold for a chairlift before anyone rides it. Called by {@link com.killclaude.rooms.level.LevelChecks}. */
public final class LiftChecks {
    private LiftChecks() {}

    public static void run(List<String> out, Site site, Reachable reach) {
        for (Lift lift : site.lifts) {
            LiftPath path = new LiftPath(lift);
            for (boolean high : new boolean[] {false, true}) {
                String end = "lift " + lift.id() + (high ? ", above: " : ", below: ");
                for (Vec3 feet : List.of(path.boarding(high), path.landing(high))) {
                    BlockPos at = BlockPos.containing(feet.add(0, 0.1, 0));
                    if (!reach.standable(at.getX(), at.getY(), at.getZ())) out.add(end + "cannot stand at " + at.toShortString());
                    else if (!reach.reached(at)) out.add(end + at.toShortString() + " is out of reach");
                }
            }
            clear(out, site, path);
        }
    }

    /** Nothing may be where a chair and its riders come past, from their shoes to over their heads. */
    private static void clear(List<String> out, Site site, LiftPath path) {
        Set<BlockPos> hit = new HashSet<>();
        for (double s = 0; s < path.length; s += 0.25) {
            Vec3 seat = path.seat(s), way = path.direction(s).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
            // The hanger and the rope itself.
            for (double y = 1.5; y <= Lift.HANG + 0.1; y += 0.4) {
                BlockPos p = BlockPos.containing(seat.add(0, y, 0));
                if (!site.volume.isAir(p.getX(), p.getY(), p.getZ())) hit.add(p);
            }
            for (double w = -0.9; w <= 0.91; w += 0.45) {
                for (double y = -0.55; y <= 1.35; y += 0.38) {
                    BlockPos p = BlockPos.containing(seat.add(side.scale(w)).add(0, y, 0));
                    if (!site.volume.isAir(p.getX(), p.getY(), p.getZ())) hit.add(p);
                }
            }
        }
        if (hit.isEmpty()) return;
        BlockPos first = hit.iterator().next();
        out.add("lift " + path.lift.id() + " runs into " + hit.size() + " blocks, such as " + site.authored(first).getBlock() + " at " + first.toShortString());
    }
}
