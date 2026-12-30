package com.killclaude.rooms.level;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PlatformGuard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Which of a level's platforms get a {@link PlatformGuard} (ROOM_KIT §5a): every one that goes straight up and down and has
 * a floor under it. Nobody asks for it: it is worked out from the body, its path and what was sculpted below.
 */
public final class Guards {
    private Guards() {}

    /** How a platform's path moves it: the least and the most it is lifted, and whether that is all it does. */
    private record Travel(double low, double high, boolean straight) {}

    /** Columns in the level's own coordinates: none for a body that needs no guard. */
    public static List<PlatformGuard.Column> of(Site site, Site.Body body) {
        return site.guards.computeIfAbsent(body.id(), id -> {
            Travel travel = travel(site, body);
            return travel == null || !travel.straight() ? List.of() : columns(site, body, travel);
        });
    }

    private static List<PlatformGuard.Column> columns(Site site, Site.Body body, Travel travel) {
        return PlatformGuard.columns(bases(site, body), travel.low(), travel.high(), p -> site.volume.isOpen(p.getX(), p.getY(), p.getZ()));
    }

    private static @Nullable Travel travel(Site site, Site.Body body) {
        KinematicMover.Path path = site.laterPaths.getOrDefault(body.id(), body.path());
        if (path == null || body.pivot() != null) return null;
        Vec3 first = path.offset(0);
        double low = first.y, high = first.y;
        // What turns or tips is no lift: an arm, a deck that tilts.
        if (path.topSpin() != 0) return null;
        boolean straight = true;
        for (double t = 0; t < 120; t += 0.1) {
            if (Math.abs(path.yaw(t)) + Math.abs(path.pitch(t)) + Math.abs(path.roll(t)) > 1.0e-3) return null;
            Vec3 at = path.offset(t);
            low = Math.min(low, at.y);
            high = Math.max(high, at.y);
            straight &= Math.abs(at.x - first.x) < 0.3 && Math.abs(at.z - first.z) < 0.3;
        }
        return high - low < 0.9 ? null : new Travel(low, high, straight);
    }

    /** The body's lowest block in every column. */
    private static List<BlockPos> bases(Site site, Site.Body body) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = body.from().getX(); x <= body.to().getX(); x++) {
            for (int z = body.from().getZ(); z <= body.to().getZ(); z++) {
                for (int y = body.from().getY(); y <= body.to().getY(); y++) {
                    if (site.volume.isAir(x, y, z)) continue;
                    out.add(new BlockPos(x, y, z));
                    break;
                }
            }
        }
        return out;
    }

    /** The same columns where the level stands in the world. */
    static List<PlatformGuard.Column> inWorld(Site site, Site.Body body) {
        List<PlatformGuard.Column> out = new ArrayList<>();
        for (PlatformGuard.Column c : of(site, body)) {
            BlockPos at = site.world(new BlockPos(c.x(), c.base(), c.z()));
            int dy = at.getY() - c.base();
            out.add(new PlatformGuard.Column(at.getX(), at.getZ(), at.getY(), c.from() + dy, c.low() + dy, c.to() + dy));
        }
        return out;
    }

    /**
     * Nothing may be authored where a guard will stand, and a platform that goes up and down but can't have one, because it
     * also goes sideways, must not come down to a floor: what lies there would be under it.
     */
    static void check(List<String> out, Site site) {
        for (Site.Body body : site.bodies.values()) {
            Travel travel = travel(site, body);
            if (travel == null) continue;
            List<PlatformGuard.Column> columns = travel.straight() ? of(site, body) : columns(site, body, travel);
            if (columns.isEmpty()) continue;
            PlatformGuard.Column first = columns.get(0);
            if (!travel.straight()) {
                out.add("platform " + body.id() + " goes up and down over a floor at " + new BlockPos(first.x(), first.low() - 1, first.z()).toShortString()
                        + " and sideways as well, so nothing keeps crates from under it: straight up and down, or two cells of air under its lowest stop");
                continue;
            }
            Map<String, AABB> things = new HashMap<>();
            for (Site.Body other : site.bodies.values()) if (other != body) things.put("body " + other.id(), new AABB(Vec3.atLowerCornerOf(other.from()), Vec3.atLowerCornerOf(other.to().offset(1, 1, 1))));
            for (Site.Fight f : site.fights) for (Site.Spawn s : f.spawns()) if (s.mode() != Site.Mode.AIR) things.put("a spawn of fight " + f.id(), new AABB(BlockPos.containing(s.pos())));
            for (Site.Chest c : site.chests) things.put("chest " + c.id(), new AABB(c.pos()));
            for (Site.Sensor s : site.sensors) things.put("sensor " + s.id(), s.box());
            site.arrivals.forEach((id, a) -> things.put("arrival " + id, new AABB(BlockPos.containing(a.pos()))));
            for (PlatformGuard.Column c : columns) {
                // Its own cell, where it starts, is the platform's.
                double from = Math.max(c.from(), c.base() + 1);
                if (c.to() + 1 <= from) continue;
                AABB cells = new AABB(c.x(), from, c.z(), c.x() + 1, c.to() + 1, c.z() + 1).deflate(0.01);
                things.entrySet().removeIf(thing -> {
                    if (!thing.getValue().intersects(cells)) return false;
                    out.add(thing.getKey() + " is where platform " + body.id() + " is guarded from below, at " + c.x() + ", " + c.z());
                    return true;
                });
            }
        }
    }

    /** One line for each platform of a level that goes up and down, for a survey. */
    public static List<String> describe(Site site) {
        List<String> out = new ArrayList<>();
        for (Site.Body body : site.bodies.values()) {
            Travel travel = travel(site, body);
            if (travel == null) continue;
            List<PlatformGuard.Column> columns = travel.straight() ? of(site, body) : columns(site, body, travel);
            int all = bases(site, body).size(), slots = (int) columns.stream().filter(c -> c.from() < c.low()).count();
            String what = columns.isEmpty() ? "hangs free"
                    : (travel.straight() ? "guarded" : "NOT guarded") + " in " + columns.size() + " of " + all + " columns"
                            + (slots > 0 ? ", " + slots + " over a slot one block high" : "");
            out.add(body.id() + " at " + body.from().toShortString() + ": rises " + Math.round((travel.high() - travel.low()) * 10) / 10.0 + (travel.straight() ? "" : ", not straight") + ", " + what);
        }
        return out;
    }
}
