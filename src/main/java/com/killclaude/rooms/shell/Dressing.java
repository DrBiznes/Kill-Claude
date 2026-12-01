package com.killclaude.rooms.shell;

import com.killclaude.rooms.kit.Frame;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.kit.Painter;
import com.killclaude.rooms.kit.Roles;
import com.killclaude.rooms.shell.ShellResult.Bay;
import com.killclaude.rooms.shell.ShellResult.BayKind;
import com.killclaude.rooms.shell.ShellResult.Run;

/**
 * Kit props in the space the bespoke pass left over. v0: a prop may stand in front of a plain wall
 * panel, at the zone's dress density, and only where every block it needs is still free.
 */
public final class Dressing {
    private Dressing() {}

    private static final Roles.Prop[] WALL_PROPS = {
        Roles.Prop.TABLE, Roles.Prop.STORAGE, Roles.Prop.MACHINE, Roles.Prop.GREENERY, Roles.Prop.CLUTTER, Roles.Prop.SEAT
    };

    /** @return how many props were placed */
    public static int run(ShellResult r, Painter p) {
        int placed = 0;
        for (Run run : r.runs) {
            Zone zone = run.zone;
            if (zone.isPit() || zone.dress() <= 0) continue;
            for (Bay bay : run.bays) {
                if (bay.kind != BayKind.PANEL || bay.role != Roles.Bay.PLAIN) continue;
                long roll = Mix.hash(p.seed ^ 0xD2E55, run.x(bay.start), zone.floor(), run.z(bay.start));
                if (Mix.unit(roll) >= zone.dress()) continue;
                Roles.Prop role = WALL_PROPS[(int) Math.floorMod(roll >>> 20, (long) WALL_PROPS.length)];
                int[] size = p.kit.propSize(role);
                if (size == null || size[0] > bay.width) continue;
                int pos = bay.start + (bay.width - size[0]) / 2;
                int x = run.x(pos) + run.in.getStepX(), z = run.z(pos) + run.in.getStepZ();
                Frame frame = p.frame(x, zone.floor(), z, run.along, run.in, size[0], size[2]);
                if (!free(r, zone, frame, size)) continue;
                p.kit.prop(role, frame);
                placed++;
            }
        }
        return placed;
    }

    /** One row further than the prop needs, so nothing is walled in behind it. */
    private static boolean free(ShellResult r, Zone zone, Frame frame, int[] size) {
        for (int u = 0; u < size[0]; u++) {
            for (int d = 0; d <= size[1]; d++) {
                if (r.zoneAt(frame.x(u, d), frame.z(u, d)) != zone) return false;
                for (int v = 0; v < size[2]; v++) {
                    if (!frame.isAir(u, v, d)) return false;
                }
            }
        }
        return true;
    }
}
