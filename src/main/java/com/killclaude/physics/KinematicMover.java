package com.killclaude.physics;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Drives authored platforms along paths (TECH §5b): a shuttle, a lift, a turntable. A platform is an
 * ordinary Sable body that {@link SableBridge#drive} steers before every physics substep, so it
 * keeps to its path whatever stands or lands on it.
 *
 * <p>A path is a pure function of time. Nothing is saved: a platform starts from the beginning of
 * its path when its room is stamped. Server thread only.
 */
public final class KinematicMover {
    private KinematicMover() {}

    /** Where a platform should be, relative to where it was assembled. */
    public interface Path {
        /** Offset of the body's centre from its assembly position at {@code seconds} into the path. */
        Vec3 offset(double seconds);

        /** Turn around the vertical axis at {@code seconds}, in radians. */
        default double yaw(double seconds) {
            return 0.0;
        }

        /** Nose up at {@code seconds}, in radians, for a body whose front is its z+ side. */
        default double pitch(double seconds) {
            return 0.0;
        }

        /** Left side up at {@code seconds}, in radians, for a body whose front is its z+ side. */
        default double roll(double seconds) {
            return 0.0;
        }

        /** The point in the body's own block grid that follows the path, or null for its centre of mass, which moves when its blocks change. */
        default @Nullable Vec3 own() {
            return null;
        }

        /** Fastest the path moves, blocks per second: the mover may use up to twice this to catch up. */
        double topSpeed();

        /** Fastest the path turns, radians per second. */
        default double topSpin() {
            return 0.0;
        }
    }

    /** Stays where it was assembled. A platform that is waiting for a controller to send it off. */
    public static Path hold() {
        return new Path() {
            @Override
            public Vec3 offset(double seconds) {
                return Vec3.ZERO;
            }

            @Override
            public double topSpeed() {
                return 0.0;
            }
        };
    }

    /**
     * There and back for ever: waits {@code dwell} seconds at {@code from}, eases to {@code to},
     * waits, eases back. Both ends are offsets from where the body was assembled. A horizontal run
     * is a shuttle, a vertical one a lift.
     *
     * @param speed average speed while moving, blocks per second; the middle of each leg is pi/2 times faster
     */
    public static Path shuttle(Vec3 from, Vec3 to, double speed, double dwell) {
        Vec3 travel = to.subtract(from);
        double leg = travel.length() / speed;
        double cycle = 2.0 * (leg + dwell);
        return new Path() {
            @Override
            public Vec3 offset(double seconds) {
                double t = seconds % cycle;
                double along;
                if (t < dwell) along = 0.0;
                else if (t < dwell + leg) along = ease((t - dwell) / leg);
                else if (t < 2.0 * dwell + leg) along = 1.0;
                else along = 1.0 - ease((t - 2.0 * dwell - leg) / leg);
                return from.add(travel.scale(along));
            }

            @Override
            public double topSpeed() {
                return speed * Math.PI / 2.0;
            }
        };
    }

    /**
     * Turns on the spot around the vertical axis through its centre of mass.
     *
     * @param at offset from where the body was assembled
     */
    public static Path turntable(Vec3 at, double radiansPerSecond) {
        return new Path() {
            @Override
            public Vec3 offset(double seconds) {
                return at;
            }

            @Override
            public double yaw(double seconds) {
                return seconds * radiansPerSecond;
            }

            @Override
            public double topSpeed() {
                return 0.0;
            }

            @Override
            public double topSpin() {
                return Math.abs(radiansPerSecond);
            }
        };
    }

    /** Smooth start and stop: speed is zero at both ends of a leg. */
    private static double ease(double x) {
        return 0.5 - 0.5 * Math.cos(Math.PI * x);
    }

    private static final class Platform {
        final Vec3 home;
        final Path path;
        double seconds;

        Platform(Vec3 home, Path path) {
            this.home = home;
            this.path = path;
        }
    }

    private static final Map<ResourceKey<Level>, Map<UUID, Platform>> PLATFORMS = new HashMap<>();

    public static void register(IEventBus gameBus) {
        SableBridge.onPrePhysicsTick(KinematicMover::tick);
        gameBus.addListener((ServerStoppedEvent event) -> PLATFORMS.clear());
    }

    /**
     * Puts a body on a path, starting now from where the body is. Replaces any path it had.
     *
     * @return false if the body does not exist
     */
    public static boolean start(ServerLevel level, UUID body, Path path) {
        Vec3 home = path.own() == null ? SableBridge.position(level, body) : SableBridge.toWorld(level, path.own());
        if (home == null || !SableBridge.exists(level, body)) return false;
        SableBridge.slim(level, body);
        PLATFORMS.computeIfAbsent(level.dimension(), key -> new LinkedHashMap<>()).put(body, new Platform(home, path));
        return true;
    }

    /** Lets these bodies go: they become loose bodies again. */
    public static void forget(ServerLevel level, Collection<UUID> bodies) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        if (platforms != null) platforms.keySet().removeAll(bodies);
    }

    public static boolean isPlatform(ServerLevel level, UUID body) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        return platforms != null && platforms.containsKey(body);
    }

    /** The body's centre of mass right after assembly, or null if it is not a platform. */
    public static @Nullable Vec3 home(ServerLevel level, UUID body) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        Platform platform = platforms == null ? null : platforms.get(body);
        return platform == null ? null : platform.home;
    }

    /** Where the point of the body that follows the path is right now, or null if it is not a platform. */
    public static @Nullable Vec3 at(ServerLevel level, UUID body) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        Platform platform = platforms == null ? null : platforms.get(body);
        if (platform == null || !SableBridge.exists(level, body)) return null;
        return platform.path.own() == null ? SableBridge.position(level, body) : SableBridge.toWorld(level, platform.path.own());
    }

    /** Where the path wants the body's centre right now, or null if it is not a platform. */
    public static @Nullable Vec3 target(ServerLevel level, UUID body) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        Platform platform = platforms == null ? null : platforms.get(body);
        return platform == null ? null : platform.home.add(platform.path.offset(platform.seconds));
    }

    private static void tick(ServerLevel level, double seconds) {
        Map<UUID, Platform> platforms = PLATFORMS.get(level.dimension());
        if (platforms == null || platforms.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Platform>> it = platforms.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Platform> entry = it.next();
            Platform platform = entry.getValue();
            platform.seconds += seconds;
            Vec3 target = platform.home.add(platform.path.offset(platform.seconds));
            // Twice the path's own top speed, and a little for those that stay put, is enough to catch up after a knock
            // without a visible snap.
            boolean alive = SableBridge.drive(level, entry.getKey(), platform.path.own(), target, platform.path.yaw(platform.seconds), platform.path.pitch(platform.seconds), platform.path.roll(platform.seconds), seconds,
                    platform.path.topSpeed() * 2.0 + 1.0, platform.path.topSpin() * 2.0 + 0.5);
            if (!alive) it.remove();
        }
    }
}
