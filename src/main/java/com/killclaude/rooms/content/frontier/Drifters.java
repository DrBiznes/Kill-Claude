package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;

/**
 * Who lives on The Frontier and where they stand: ten Drifters along Main Street, and the six of the Van der Lint gang round the fire
 * at their camp, who are always one job away from Tahiti. A Drifter's hat is the end of its id ({@link Folk#dress}); the gang's hats
 * make them lint. Their lines are in locals.json. The Lint Trap, their shop, is not built yet: it wants an item of its own.
 */
final class Drifters {
    private Drifters() {}

    private static final int F = Frontier.FLOOR;
    /** The fire they sit round ({@link Places}). */
    private static final int FIRE_X = -68, FIRE_Z = 43;

    static void build(Site site, Land land) {
        site.local("sheriff", Folk.DRIFTER, 1, -4, F, 47, 270, Act.POLISH)
                .local("clerk_bowler", Folk.DRIFTER, 2, 4, F, 58, 90, Act.WRITE)
                .local("spotter_ten_gallon", Folk.DRIFTER, 3, -3, F, 66, 180, Act.LOOK)
                .local("reader_bonnet", Folk.DRIFTER, 1, 4, F, 74, 90, Act.READ)
                .local("sweeper_bonnet", Folk.DRIFTER, 2, -4, F, 93, 270, Act.SWEEP)
                .local("whittler_ten_gallon", Folk.DRIFTER, 1, -4, F, 108, 270, Act.WHITTLE)
                .local("undertaker_bowler", Folk.DRIFTER, 3, 4, F, 120, 90, Act.MEASURE)
                .local("sleeper_ten_gallon", Folk.DRIFTER, 2, -4, F, 128, 270, Act.SLEEP)
                .localWalks("walker_bonnet", Folk.DRIFTER, 3, 3, F, 142, 3, F, 106)
                .local("waiting_bowler", Folk.DRIFTER, 1, 3, F, 154, 0, Act.WAIT);
        gang(site, land, "gang_boss", 2, 3, Act.IDLE);
        gang(site, land, "gang_battered", -2, 3, Act.SIT);
        gang(site, land, "gang_flat_cap", 0, 4, Act.IDLE);
        gang(site, land, "gang_straw", 3, -1, Act.WHITTLE);
        gang(site, land, "gang_narrow", -3, 0, Act.SIT);
        gang(site, land, "gang_fisher", 4, 1, Act.LOOK);
    }

    /** One of the gang, this far from the fire and turned to it. The one with the boat looks the other way, for a river. */
    private static void gang(Site site, Land land, String id, int dx, int dz, Act act) {
        int x = FIRE_X + dx, z = FIRE_Z + dz;
        float yaw = (float) Math.toDegrees(Math.atan2(dx, -dz));
        site.local(id, Folk.DRIFTER, 1, x, (int) land.top(x, z), z, act == Act.LOOK ? yaw + 180 : yaw, act);
    }
}
