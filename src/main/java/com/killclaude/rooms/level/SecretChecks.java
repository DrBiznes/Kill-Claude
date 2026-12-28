package com.killclaude.rooms.level;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/** What must hold for the secrets of a main area: no speed gets anybody into one, its move does, and each lets you out again (docs/ROOMS_AND_PUZZLES.md §2d). */
public final class SecretChecks {
    private SecretChecks() {}

    /** What a Leap and a double jump cross, from edge to edge (COMBAT §2.5), with a little to spare. */
    private static final double LEAP = 19;

    /** @param site one of its own: its lids are taken out on the way */
    public static List<String> run(Site site) {
        BlockPos start = BlockPos.containing(site.arrivals.get("in").pos());
        Reachable fast = new Reachable(site, Reachable.FASTEST, true).flood(start);
        List<BlockPos> ground = fast.all();
        List<String> problems = new ArrayList<>();
        for (Site.Secret secret : site.secrets) {
            BlockPos at = secret.pos();
            if (!fast.standable(at.getX(), at.getY(), at.getZ())) problems.add(secret.id() + " has no room for a chest");
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
                if (!fast.reached(p)) continue;
                problems.add(secret.id() + " is reached by jumping " + fast.bigJumps(p));
                break;
            }
            if (secret.move() != Move.LEAP) continue;
            // From ground that is no lower, to the edge of the top it stands on.
            double gap = ground.stream().filter(p -> p.getY() >= at.getY() && !(Math.abs(p.getX() - at.getX()) <= 3 && Math.abs(p.getZ() - at.getZ()) <= 3)).mapToDouble(p -> Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) - 3).min().orElse(99);
            KillClaude.LOGGER.info("[{}] {} is {} blocks from the nearest edge", site.id, secret.id(), gap);
            if (gap > LEAP) problems.add(secret.id() + " is " + gap + " away, too far for a Leap");
        }
        for (Move way : Move.values()) if (site.secrets.stream().filter(s -> s.move() == way).count() < 2) problems.add("fewer than two secrets for " + way);
        // With the lids gone, as they are once somebody is inside.
        if (site.lids.size() != site.secrets.stream().filter(s -> s.move() == Move.SLAM).count()) problems.add("a secret for a Slam has no lid");
        for (Site.Lid lid : site.lids) for (BlockPos p : lid.cells()) site.sculpt.set(p.getX(), p.getY(), p.getZ(), Sculpt.AIR);
        for (Site.Secret secret : site.secrets) if (!new Reachable(site).flood(secret.pos()).reached(start)) problems.add("there is no way back from " + secret.id());
        return problems;
    }
}
