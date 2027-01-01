package com.killclaude.rooms.level;

import com.killclaude.KillClaude;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PlateCatch;
import com.killclaude.physics.PlatformGuard;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.Run;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The physics objects of a {@link LiveSite}: built where they were authored while players are near, taken away before their
 * chunks unload, and the sensors that feel them. Server thread only.
 */
final class LiveBodies {
    /** Bodies exist only near players: Sable needs their chunks ticking, and a big level is wider than that. */
    private static final double WAKE = 64, SLEEP = 78;

    private final LiveSite live;
    private final Site site;
    private final Run run;
    private final ServerLevel level;
    private final String owner;
    private final Map<String, UUID> bodies = new HashMap<>();
    private final Map<String, KinematicMover.Path> pathOverrides = new HashMap<>();
    /** Sensors that something is on. */
    private final Set<String> pressed = new HashSet<>();
    /** For each of the site's catching plates, the crates that lie on it. */
    private final Map<Integer, Set<UUID>> lying = new HashMap<>();
    /** Bodies that are gone for the rest of the run. */
    private final Set<String> dropped = new HashSet<>();
    /** Bodies about to be built, and for how many passes their chunks have been ticking. */
    private final Map<String, Integer> readyFor = new HashMap<>();
    /** Platforms off their path, and for how many passes. */
    private final Map<String, Integer> offPath = new HashMap<>();
    private boolean awake;
    private int emptyFor;

    LiveBodies(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
        this.level = live.level;
        this.owner = "site/" + site.id;
    }

    /** First of all in a tick: whether there should be any bodies here at all. */
    void wakeOrSleep(List<ServerPlayer> here) {
        if (here.isEmpty()) {
            if (awake && ++emptyFor > 100) sleep();
            return;
        }
        emptyFor = 0;
        if (!awake && here.stream().anyMatch(p -> level.isPositionEntityTicking(p.blockPosition()))) wake();
    }

    void tick(List<ServerPlayer> here) {
        if (!awake) return;
        catchCrates();
        if (live.ticks() % 5 == 0) tickSensors(here);
        removeStrays();
        if (live.ticks() % 10 == 0) nearby();
        if (live.ticks() % 20 == 0) rebuildFallen();
    }

    /** After a teleport: takes away what is now out of reach before its chunks can unload with it. */
    void someoneMoved() {
        if (awake) nearby();
    }

    @Nullable UUID id(String body) {
        return bodies.get(body);
    }

    void end() {
        PhysicsRegistry.remove(level, owner);
    }

    /** Puts a body on a new path, now and after any reset. */
    void drive(String body, KinematicMover.Path path) {
        pathOverrides.put(body, path);
        UUID id = bodies.get(body);
        if (id != null) KinematicMover.start(level, id, path);
    }

    /** Takes the bodies whose id starts with the prefix out and builds them again where they were authored. */
    void reset(String prefix) {
        for (Site.Body body : site.bodies.values()) {
            if (body.id().startsWith(prefix) && bodies.containsKey(body.id())) {
                removeBody(body);
                buildBody(body);
            }
        }
    }

    /** Deletes a body for good this run (a floor that has done its job). */
    void drop(String id) {
        PhysicsRegistry.remove(level, owner + "/" + id);
        bodies.remove(id);
        dropped.add(id);
    }

    /**
     * Builds a loose one-block body here in the world instead of where it was authored, taking it out of wherever it was.
     *
     * @return false if the spot is not free
     */
    boolean put(String id, BlockPos at) {
        Site.Body body = site.bodies.get(id);
        return put(id, at, site.authored(body.from()), body.mass());
    }

    /** The same for a body the level doesn't know: it is gone when the run ends, or with {@link #drop}. */
    boolean put(String id, BlockPos at, BlockState block, double mass) {
        if (!level.getBlockState(at).isAir()) return false;
        drop(id);
        dropped.remove(id);
        level.setBlock(at, block, LiveSite.FLAGS);
        UUID made = SableBridge.assemble(level, at, at, at, bodyName(id));
        if (made == null) {
            level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), LiveSite.FLAGS);
            return false;
        }
        SableBridge.setMass(level, made, mass);
        PhysicsRegistry.track(level, owner + "/" + id, made);
        bodies.put(id, made);
        return true;
    }

    private void wake() {
        awake = true;
        // Whatever Sable still has here belongs to an earlier life of this level, but for what a show of this one has made by now.
        int[] b = site.volume.bounds();
        SableBridge.removeInside(level, site.world(Site.box(b[0], b[1], b[2], b[3], b[4], b[5])), Set.copyOf(PhysicsRegistry.bodies(level, owner)));
        bodies.clear();
        nearby();
    }

    /**
     * When its chunks unload before we take a body away (a player drops out of the game), Sable puts it in storage, out of
     * our reach, and brings it back with the chunks, on top of the new one. So whatever carries this level's name and
     * isn't one of ours goes as soon as it shows up, and a body that went into storage counts as gone.
     */
    private void removeStrays() {
        SableBridge.removeStrays(level, bodyName(""), Set.copyOf(bodies.values()));
        for (Site.Body body : site.bodies.values()) {
            UUID id = bodies.get(body.id());
            if (id != null && SableBridge.position(level, id) == null) removeBody(body);
        }
    }

    /** A platform that has been off its path for three seconds is stuck on something: it starts over. */
    private boolean lost(Site.Body body) {
        UUID id = bodies.get(body.id());
        Vec3 at = KinematicMover.at(level, id), want = KinematicMover.target(level, id);
        if (at == null || want == null || at.distanceTo(want) < 0.75) {
            offPath.remove(body.id());
            return false;
        }
        if (offPath.merge(body.id(), 1, Integer::sum) < 6) return false;
        offPath.remove(body.id());
        KillClaude.LOGGER.warn("[levels] {}: platform {} was stuck {} blocks off its path, putting it back", site.id, body.id(), at.distanceTo(want));
        return true;
    }

    private boolean chunksTick(Site.Body body) {
        BlockPos from = site.world(body.from()), to = site.world(body.to());
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) {
            for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) {
                if (!level.isPositionEntityTicking(new BlockPos(x << 4, from.getY(), z << 4))) return false;
            }
        }
        return true;
    }

    private String bodyName(String id) {
        return "kc_" + site.id + "_" + id;
    }

    private void nearby() {
        List<ServerPlayer> here = live.playersHere();
        for (Site.Body body : site.bodies.values()) {
            if (dropped.contains(body.id())) continue;
            Vec3 at = site.world(Vec3.atCenterOf(body.from()));
            double near = here.stream().mapToDouble(p -> Math.hypot(p.getX() - at.x, p.getZ() - at.z)).min().orElse(1e9);
            boolean built = bodies.containsKey(body.id());
            // Its chunks must have been up for a pass or two, so that an old copy has come out of storage and is gone.
            boolean up = !built && near < WAKE && chunksTick(body);
            if (up && readyFor.merge(body.id(), 1, Integer::sum) >= 3) buildBody(body);
            if (!up || bodies.containsKey(body.id())) readyFor.remove(body.id());
            if (up) continue;
            if (built && (near > SLEEP || lost(body))) removeBody(body);
        }
    }

    private void sleep() {
        awake = false;
        for (Site.Body body : site.bodies.values()) if (bodies.containsKey(body.id())) removeBody(body);
    }

    private void buildBody(Site.Body body) {
        BlockPos from = site.world(body.from()), to = site.world(body.to());
        String name = bodyName(body.id());
        BlockPos.betweenClosed(body.from(), body.to()).forEach(live::touch);
        UUID id;
        if (body.pivot() != null) {
            Vec3 axis = switch (body.axis()) {
                case X -> new Vec3(1, 0, 0);
                case Y -> new Vec3(0, 1, 0);
                case Z -> new Vec3(0, 0, 1);
            };
            id = SableBridge.assembleHinged(level, from, to, site.world(body.pivot()), axis, name);
        } else {
            id = SableBridge.assemble(level, from, to, from, name);
        }
        if (id == null) return;
        SableBridge.setMass(level, id, body.mass());
        // First of all, because a path may ask for its body.
        bodies.put(body.id(), id);
        KinematicMover.Path path = pathOverrides.getOrDefault(body.id(), body.path());
        if (path != null) KinematicMover.start(level, id, path);
        PhysicsRegistry.track(level, owner + "/" + body.id(), id);
        // Nothing gets under a lift (ROOM_KIT §5a). The cells are put back with the level, whatever happens.
        for (PlatformGuard.Column c : Guards.of(site, body)) for (int y = c.from(); y <= c.to(); y++) live.touch(new BlockPos(c.x(), y, c.z()));
        PlatformGuard.watch(level, id, Guards.inWorld(site, body));
    }

    private void removeBody(Site.Body body) {
        UUID id = bodies.get(body.id());
        if (id != null) PlatformGuard.forget(level, id);
        PhysicsRegistry.remove(level, owner + "/" + body.id());
        bodies.remove(body.id());
        for (BlockPos p : BlockPos.betweenClosed(body.from(), body.to())) level.setBlock(site.world(p), site.authored(p), LiveSite.FLAGS);
    }

    /** A loose body that fell into a pit is built again where it started, so no puzzle can run out of crates. */
    private void rebuildFallen() {
        for (Site.Body body : site.bodies.values()) {
            UUID id = bodies.get(body.id());
            if (id == null || body.pivot() != null || body.path() != null) continue;
            Vec3 at = SableBridge.position(level, id);
            Vec3 local = at == null ? null : at.subtract(site.origin.getX(), site.origin.getY(), site.origin.getZ());
            boolean lost = local == null || local.y < site.volume.bounds()[1] - 4;
            for (AABB pit : site.pits) lost |= local != null && pit.contains(local);
            if (!lost) continue;
            removeBody(body);
            buildBody(body);
        }
    }

    /** Every tick, unlike the sensors: a sliding crate is across a plate in a moment. */
    private void catchCrates() {
        if (site.catches.isEmpty()) return;
        List<SableBridge.Body> loose = SableBridge.bodies(level);
        for (int i = 0; i < site.catches.size(); i++) PlateCatch.tick(level, site.world(site.catches.get(i)), loose, lying.computeIfAbsent(i, k -> new HashSet<>()));
    }

    private void tickSensors(List<ServerPlayer> here) {
        List<SableBridge.Body> loose = null;
        for (Site.Sensor sensor : site.sensors) {
            AABB box = site.world(sensor.box());
            boolean on = sensor.players() && here.stream().anyMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
            if (!on && sensor.minMass() > 0) {
                if (loose == null) loose = SableBridge.bodies(level);
                for (SableBridge.Body body : loose) {
                    on |= body.mass() >= sensor.minMass() && !body.pinned() && body.box().intersects(box) && !KinematicMover.isPlatform(level, body.id()) && !SableBridge.pressesNothing(body.id());
                }
            }
            if (on && pressed.add(sensor.id())) {
                sensor.on().accept(live);
            } else if (!on && pressed.remove(sensor.id()) && sensor.off() != null) {
                sensor.off().accept(live);
            }
        }
    }
}
