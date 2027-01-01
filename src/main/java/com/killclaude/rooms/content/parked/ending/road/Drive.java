package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.BOULEVARD;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.GATE;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.LOW;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.SHORE;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.rooms.content.parked.ending.drive.Machine;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.rooms.sculpt.Noise;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The third stretch (docs/FINALE.md §1c): everybody climbs into a Guardian, goes through what Grok built, breaks the gate and flies
 * to the island. Nobody can lose here. Whoever is without a machine, because they fell or came back into the game, gets theirs again.
 */
final class Drive {
    /** Ticks a player can be without a machine once somebody is off. */
    private static final int WAITS = 60;
    /** How close you come to climb in. */
    private static final double CLIMB = 2.6;
    private static final int ARMY_AHEAD = 40, BLOWS_NEEDED = 4, TOGETHER = 40;
    /** From the last blow until everybody is thrown, and how long they fly. */
    private static final int BREAKS = 26, FLIGHT = 64;
    private static final double ARC = 15;

    private record Piece(Prop prop, int until) {}

    private final LiveSite site;
    private final RandomSource random;
    private final List<GuardianRideEntity> parked = new ArrayList<>();
    private final Map<UUID, Machine> whose = new HashMap<>();
    private final Map<UUID, Integer> without = new HashMap<>();
    private final Map<UUID, Integer> seen = new HashMap<>();
    /** When each driver last hit the gate. */
    private final Map<UUID, Integer> struck = new HashMap<>();
    private final Set<UUID> ran = new HashSet<>();
    private final List<Boulevard.Tower> standing = new ArrayList<>(Boulevard.TOWERS);
    private final List<Entity> army = new ArrayList<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final Map<UUID, Vec3[]> flights = new HashMap<>();
    private final boolean atOnce;
    private int t, armies, blows, broken = -1;
    private boolean moving, told;

    /** @param atOnce for practice further on: everybody sits in theirs from the start */
    Drive(LiveSite site, boolean atOnce) {
        this.site = site;
        this.random = site.level.random;
        this.atOnce = atOnce;
        this.moving = atOnce;
        if (!atOnce) park();
    }

    boolean moving() {
        return moving;
    }

    /** The run's last bosses, the newest first, and then the one that was never finished. */
    private List<Machine> machines() {
        List<Machine> out = new ArrayList<>();
        List<String> beaten = site.run.beaten();
        for (int i = beaten.size() - 1; i >= 0; i--) {
            ResourceLocation id = beaten.get(i).contains(":") ? ResourceLocation.parse(beaten.get(i)) : KcIds.id(beaten.get(i));
            Machine machine = Machine.of(id);
            // A boss without a seat of its own yet leaves its place to the one before.
            if (machine.boss.equals(id)) out.add(machine);
        }
        if (out.isEmpty()) out.add(Machine.TUTORIAL);
        out.add(Machine.ROUGH_DRAFT);
        return out;
    }

    private void park() {
        List<Machine> all = machines();
        int count = Math.min(Boulevard.SEATS.length, Math.max(1, site.run.party().size()));
        for (int i = 0; i < count; i++) {
            parked.add(park(i, all.get(i % all.size())));
            site.label("seat" + i, Component.translatable("killclaude.long_way.climb"), 0xFFB067, Boulevard.SEATS[i].add(0, 6.2, 0));
        }
    }

    private GuardianRideEntity park(int seat, Machine machine) {
        GuardianRideEntity ride = GuardianRideEntity.park(site.level, machine, site.site.world(Boulevard.SEATS[seat]), 180);
        ride.addTag(Site.RUN_TAG);
        return ride;
    }

    /** A machine goes with its chunk when that is unloaded, and the run lets nothing back in from the disk. Without one nobody gets any further. */
    private void bringBack() {
        for (int i = 0; i < parked.size(); i++) {
            GuardianRideEntity ride = parked.get(i);
            if (ride.getRemovalReason() != Entity.RemovalReason.UNLOADED_TO_CHUNK || !ride.isParked()) continue;
            if (!site.level.isPositionEntityTicking(BlockPos.containing(site.site.world(Boulevard.SEATS[i])))) continue;
            com.killclaude.KillClaude.LOGGER.info("[road] the machine at seat {} went with its chunk; there is a new one", i);
            parked.set(i, park(i, ride.machine()));
        }
    }

    /** @return true once everybody is down on the beach */
    boolean tick(List<ServerPlayer> here) {
        t++;
        bringBack();
        if (!flights.isEmpty()) return fly(here);
        for (ServerPlayer player : here) {
            if (player.getVehicle() instanceof GuardianRideEntity ride) driving(player, ride);
            else walking(player);
        }
        double front = here.stream().filter(GuardianRideEntity::isDriving).mapToDouble(this::z).min().orElse(0);
        if (!moving && front < BOULEVARD - 1) moving = true;
        if (moving) armies(front);
        if (t % 4 == 0) standing.removeIf(tower -> topple(tower, here));
        clean();
        if (broken >= 0) return breaking(here);
        if (!told && front < GATE + 46 && front != 0) {
            told = true;
            Component what = Component.translatable(here.size() > 1 ? "killclaude.long_way.gate" : "killclaude.long_way.gate.alone");
            here.forEach(p -> site.run.title(p, what, null));
        }
        return false;
    }

    private double z(Entity who) {
        return who.getZ() - site.site.origin.getZ();
    }

    private Vec3 local(Entity who) {
        return who.position().subtract(Vec3.atLowerCornerOf(site.site.origin));
    }

    // ---- Getting in and staying in --------------------------------------------------------------

    private void walking(ServerPlayer player) {
        for (int i = 0; i < parked.size(); i++) {
            GuardianRideEntity ride = parked.get(i);
            if (!ride.isParked() || ride.isRemoved() || ride.position().distanceTo(player.position()) > CLIMB || !ride.board(player)) continue;
            whose.put(player.getUUID(), ride.machine());
            hideLabel(ride);
            site.run.title(player, Component.translatable("killclaude.long_way.boss"), null);
            site.sound(BlockPos.containing(local(ride)), SoundEvents.IRON_DOOR_CLOSE, 1.5f, 0.6f);
            without.remove(player.getUUID());
            return;
        }
        if (!moving || without.merge(player.getUUID(), 1, Integer::sum) < (atOnce ? 5 : whose.containsKey(player.getUUID()) ? 10 : WAITS)) return;
        without.remove(player.getUUID());
        // A free one that nobody got to, or their own again.
        Machine machine = whose.get(player.getUUID());
        if (machine == null) {
            GuardianRideEntity free = parked.stream().filter(r -> r.isParked() && !r.isRemoved()).findFirst().orElse(null);
            if (free != null) {
                machine = free.machine();
                hideLabel(free);
                free.discard();
            } else {
                List<Machine> all = machines();
                machine = all.get(whose.size() % all.size());
            }
            whose.put(player.getUUID(), machine);
        }
        Vec3 at = site.lastGround(player);
        // Next to whoever is in front, if they were left far behind.
        ServerPlayer front = site.playersHere().stream().filter(GuardianRideEntity::isDriving).min(java.util.Comparator.comparingDouble(this::z)).orElse(null);
        if (front != null && at.z - front.getZ() > 40) at = site.lastGround(front);
        GuardianRideEntity ride = GuardianRideEntity.mount(player, machine, at, 180, false);
        if (ride != null) ride.addTag(Site.RUN_TAG);
    }

    private void hideLabel(GuardianRideEntity ride) {
        site.hide("seat" + parked.indexOf(ride));
    }

    private void driving(ServerPlayer player, GuardianRideEntity ride) {
        Vec3 at = local(ride);
        if (at.y < LOW - 7) {
            // Over the edge: a new one where the ground still was.
            Vec3 back = site.lastGround(player);
            ride.discard();
            site.run.teleport(player, back, 180);
            site.sound(BlockPos.containing(at.x, LOW, at.z), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.7f);
            return;
        }
        if (ride.onGround() && at.y > LOW + 0.9 && firm(at)) site.safeAt(player, ride.position());
        strike(player, ride, at);
    }

    /** Ground under all of it, and none that can still break. */
    private boolean firm(Vec3 at) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (site.level.getBlockState(site.site.world(BlockPos.containing(at.x + x * 1.6, LOW, at.z + z * 1.6))).isAir()) return false;
        return true;
    }

    // ---- What stands in the way -----------------------------------------------------------------

    private void armies(double front) {
        while (armies < Boulevard.WALLS.size() && front < Boulevard.WALLS.get(armies) + ARMY_AHEAD) muster(armies++);
        army.removeIf(e -> {
            if (e.isRemoved()) return true;
            boolean past = z(e) > site.playersHere().stream().mapToDouble(this::z).max().orElse(0) + 30;
            if (past || local(e).y < LOW - 10) e.discard();
            return past;
        });
    }

    /** Whoever stands behind this wall: his small ones in rank and file, and now and then a big one. */
    private void muster(int n) {
        int south = Boulevard.WALLS.get(n) - 4, files = 5 + Math.min(4, site.run.party().size());
        for (int row = 0; row < 3; row++) for (int i = 0; i < files; i++) enter(EnemyEntities.TOKEN, (i - (files - 1) / 2.0) * 2.4, south - row * 2.2);
        if (n % 2 == 1) for (int side = -1; side <= 1; side += 2) enter(EnemyEntities.SCRAPER, side * 11, south - 10);
        if (n % 3 == 2) enter(EnemyEntities.LEGACY, 0, south - 14);
    }

    private void enter(Enemy<?> kind, double x, double z) {
        BlockPos feet = BlockPos.containing(x + 0.5, LOW + 1, z);
        for (int up = 0; up < 3; up++) if (!site.level.getBlockState(site.site.world(feet.above(up))).isAir()) return;
        if (site.level.getBlockState(site.site.world(feet.below())).isAir()) return;
        Mob enemy = kind.get().create(site.level);
        if (enemy == null) return;
        Vec3 at = site.site.world(new Vec3(x + 0.5, LOW + 1, z));
        enemy.moveTo(at.x, at.y, at.z, 0, 0);
        enemy.addTag(Site.RUN_TAG);
        if (site.level.addFreshEntity(enemy)) army.add(enemy);
    }

    /** @return true once it is down, or everybody is past it */
    private boolean topple(Boulevard.Tower tower, List<ServerPlayer> here) {
        double z = (tower.low().getZ() + tower.high().getZ()) / 2.0;
        if (here.stream().noneMatch(p -> Math.abs(z(p) - z) < 26)) return false;
        int stood = 0, left = 0;
        for (BlockPos p : BlockPos.betweenClosed(tower.low(), new BlockPos(tower.high().getX(), LOW + 3, tower.high().getZ()))) {
            if (site.site.authored(p).isAir()) continue;
            stood++;
            if (!site.level.getBlockState(site.site.world(p)).isAir()) left++;
        }
        if (left > stood * 0.72) return false;
        Vec3 middle = new Vec3((tower.low().getX() + tower.high().getX() + 1) / 2.0, LOW + 1, z + 0.5);
        int shown = 0;
        for (BlockPos p : BlockPos.betweenClosed(tower.low(), tower.high())) {
            BlockState state = site.level.getBlockState(site.site.world(p));
            if (state.isAir()) continue;
            site.set(p.immutable(), Blocks.AIR.defaultBlockState());
            if (random.nextInt(26) == 0 && shown++ < 34 && state.isSolidRender(site.level, p)) throwPiece(p, state, middle, 24);
        }
        for (int y = LOW + 1; y < tower.high().getY(); y += 3) dust(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), new Vec3(middle.x, y, middle.z), 40, 2.2);
        dust(ParticleTypes.EXPLOSION, middle.add(0, 2, 0), 6, 2);
        dust(ParticleTypes.CAMPFIRE_COSY_SMOKE, middle.add(0, 1, 0), 24, 2.5);
        site.sound(BlockPos.containing(middle), SoundEvents.GENERIC_EXPLODE.value(), 2.5f, 0.6f);
        return true;
    }

    /** A lump of it that tumbles away from the middle and lies on the ground for a moment. */
    private void throwPiece(BlockPos from, BlockState state, Vec3 middle, int ticks) {
        Vec3 at = Vec3.atLowerCornerOf(from), way = at.subtract(middle).multiply(1, 0, 1);
        float size = 1.2f + random.nextFloat() * 1.4f;
        Prop prop = Prop.block(site, "kc_road_piece", state, at, new Vector3f(size));
        Vec3 to = new Vec3(at.x + way.x * 0.9 + random.nextDouble() * 4 - 2, LOW + 0.6, at.z + way.z * 0.9 + random.nextDouble() * 4 - 2);
        int falls = (int) Math.max(6, Math.sqrt((at.y - LOW) * 28));
        Quaternionf turn = new Quaternionf().rotateXYZ(random.nextFloat() * 3, random.nextFloat() * 3, random.nextFloat() * 2);
        site.after(1, () -> prop.pose(to, turn, new Vector3f(size), falls));
        pieces.add(new Piece(prop, t + falls + ticks));
    }

    private void dust(ParticleOptions what, Vec3 at, int count, double spread) {
        Vec3 w = site.site.world(at);
        site.level.sendParticles(what, w.x, w.y, w.z, count, spread, spread * 0.6, spread, 0.05);
    }

    private void clean() {
        pieces.removeIf(p -> {
            if (t < p.until()) return false;
            p.prop().discard();
            return true;
        });
    }

    // ---- The gate -------------------------------------------------------------------------------

    private void strike(ServerPlayer player, GuardianRideEntity ride, Vec3 at) {
        UUID id = player.getUUID();
        int before = seen.getOrDefault(id, ride.blows()), now = ride.blows();
        seen.put(id, now);
        if (now < before) before = 0;
        if (!ride.isCharging()) ran.remove(id);
        if (broken >= 0 || at.z > GATE + 8.5) return;
        // A charge counts when it gets there, a punch when it lands.
        boolean hit = ride.isCharging() ? ran.add(id) : now > before && !ran.contains(id);
        if (!hit) return;
        blows++;
        struck.put(id, t);
        crack(Math.max(-12, Math.min(12, at.x)));
        List<ServerPlayer> drivers = site.playersHere().stream().filter(GuardianRideEntity::isDriving).toList();
        boolean together = drivers.size() > 1 && drivers.stream().allMatch(d -> t - struck.getOrDefault(d.getUUID(), -999) < TOGETHER);
        if (!together && blows < BLOWS_NEEDED) return;
        broken = t;
        site.sound(new BlockPos(0, LOW + 10, GATE), SoundEvents.WITHER_BREAK_BLOCK, 6f, 0.5f);
        site.sound(new BlockPos(0, LOW + 10, GATE), SoundEvents.GENERIC_EXPLODE.value(), 6f, 0.5f);
    }

    /** One more dent, wider and deeper than the last. */
    private void crack(double x) {
        double wide = 2.5 + blows * 1.5;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(x - wide, LOW + 1, GATE - 1), BlockPos.containing(x + wide, LOW + 5 + wide, GATE + 1))) {
            double d = Math.hypot(p.getX() - x, p.getY() - LOW - 4) / wide;
            if (d < 0.35 + Noise.at(0xC4AC + blows, p.getX() / 1.7, p.getY() / 1.7, 0) * 0.6 && p.getZ() > GATE - blows / 2) site.set(p.immutable(), Blocks.AIR.defaultBlockState());
        }
        Vec3 at = new Vec3(x, LOW + 4, GATE + 2);
        dust(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), at, 90, 2);
        dust(ParticleTypes.EXPLOSION, at, 3, 1);
        site.sound(BlockPos.containing(at), SoundEvents.ANVIL_LAND, 4f, 0.45f);
        site.sound(BlockPos.containing(at), SoundEvents.DEEPSLATE_BREAK, 4f, 0.5f);
    }

    /** It goes from the middle outwards. Then the light takes everybody along. */
    private boolean breaking(List<ServerPlayer> here) {
        int age = t - broken;
        double from = (age - 1) * 2.4, to = age * 2.4;
        int half = Boulevard.GATE_HALF;
        for (int x = -half; x <= half; x++) for (int y = LOW + 1; y <= Boulevard.GATE_HIGH; y++) {
            double d = Math.hypot(x, (y - LOW - 8) * 0.8) + Noise.at(0x6A7E, x / 2.0, y / 2.0, 0) * 7;
            if (d < from || d >= to) continue;
            for (int z = GATE - 3; z <= GATE + 2; z++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState state = site.level.getBlockState(site.site.world(p));
                if (state.isAir()) continue;
                site.set(p, Blocks.AIR.defaultBlockState());
                if (z == GATE && random.nextInt(9) == 0 && pieces.size() < 90) burst(p, state);
            }
        }
        if (age % 3 == 0) dust(ParticleTypes.EXPLOSION, new Vec3(0, LOW + 8, GATE), 5, 3 + age * 0.4);
        if (age < BREAKS) return false;
        int i = 0;
        for (ServerPlayer player : here) {
            if (!(player.getVehicle() instanceof GuardianRideEntity ride)) continue;
            double x = i == 0 ? 0.5 : (i % 2 == 0 ? -1 : 1) * (i + 1) / 2 * 5 + 0.5, z = SHORE - 7 - i % 2 * 2;
            i++;
            Vec3 land = new Vec3(x, HomeShore.ground((int) Math.floor(x), (int) z) + 1, z);
            flights.put(player.getUUID(), new Vec3[] {local(ride), land});
            site.sound(BlockPos.containing(local(ride)), SoundEvents.WIND_CHARGE_BURST.value(), 3f, 0.5f);
        }
        t = 0;
        // Nobody sits in one: everybody left the game at the worst moment.
        return flights.isEmpty();
    }

    private void burst(BlockPos p, BlockState state) {
        Vec3 at = Vec3.atLowerCornerOf(p);
        Prop prop = Prop.block(site, "kc_road_piece", state, at, new Vector3f(1.6f));
        Vec3 to = at.add(at.x * 0.8 + random.nextDouble() * 8 - 4, -35 - random.nextDouble() * 20, -24 - random.nextDouble() * 20);
        Quaternionf turn = new Quaternionf().rotateXYZ(random.nextFloat() * 3, random.nextFloat() * 3, 0);
        site.after(1, () -> prop.pose(to, turn, new Vector3f(1.2f), 34));
        pieces.add(new Piece(prop, t + 36));
    }

    private static Vec3 path(Vec3 from, Vec3 to, double k) {
        double s = Math.min(1, k);
        return new Vec3(from.x + (to.x - from.x) * s, from.y + (to.y - from.y) * s * s + ARC * 4 * s * (1 - s), from.z + (to.z - from.z) * s);
    }

    private boolean fly(List<ServerPlayer> here) {
        clean();
        for (ServerPlayer player : here) {
            Vec3[] way = flights.get(player.getUUID());
            if (way == null || !(player.getVehicle() instanceof GuardianRideEntity ride)) continue;
            Vec3 now = local(ride), wanted = path(way[0], way[1], (double) t / FLIGHT);
            if (t > FLIGHT / 2 && (ride.onGround() || now.y < way[1].y + 0.6) || t > FLIGHT + 30) {
                land(player, ride, way[1]);
                continue;
            }
            // The driver's own client moves the machine, so it is told how fast. What it is off by is made up for on the way.
            Vec3 speed = path(way[0], way[1], (t + 1.0) / FLIGHT).subtract(wanted).add(wanted.subtract(now).scale(0.12));
            if (t >= FLIGHT) speed = new Vec3(speed.x, -1, speed.z);
            ride.setDeltaMovement(speed);
            ride.hurtMarked = true;
            Vec3 trail = now.add(0, 2, 0);
            dust(ParticleTypes.CHERRY_LEAVES, trail, 4, 1.4);
            dust(ParticleTypes.CLOUD, trail, 3, 1);
        }
        return here.stream().noneMatch(p -> flights.containsKey(p.getUUID()) && GuardianRideEntity.isDriving(p));
    }

    /** It comes down, falls apart and stays there. Its driver steps out of it, towards the town. */
    private void land(ServerPlayer player, GuardianRideEntity ride, Vec3 at) {
        Vec3 w = site.site.world(at);
        ride.wreck();
        ride.teleportTo(w.x, w.y, w.z);
        int z = (int) Math.floor(at.z - 4);
        Vec3 out = site.site.world(new Vec3(at.x, HomeShore.ground((int) Math.floor(at.x), z) + 1, at.z - 4));
        site.forgetGround(player, out);
        site.run.teleport(player, out, 180);
        dust(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SANDSTONE.defaultBlockState()), at.add(0, 0.5, 0), 120, 2.4);
        dust(ParticleTypes.EXPLOSION, at.add(0, 1, 0), 3, 1.5);
        site.sound(BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.6f);
    }

    /** The run is over, however it ended: nobody keeps their machine. */
    void end() {
        GuardianRideEntity.endAll(site.level);
        parked.forEach(Entity::discard);
        army.forEach(Entity::discard);
        pieces.forEach(p -> p.prop().discard());
        for (int i = 0; i < parked.size(); i++) site.hide("seat" + i);
    }
}
