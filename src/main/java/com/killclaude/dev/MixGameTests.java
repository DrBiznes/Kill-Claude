package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.director.Battle;
import com.killclaude.director.Economy;
import com.killclaude.enemy.Cast;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.enemy.PatchEntity;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A robot without a client fights mixed fights of every layer (docs/ENEMIES.md §6, job E6). It sees every warning a little
 * late, steps out of it, and otherwise goes for the nearest. What it reports compares enemies with each other: it says nothing
 * about how hard a fight is for a person.
 *
 * <p>Each run of the tests plays one short fight for each world, to see that they end. {@code KC_MIX_FIGHTS=20} plays that many
 * long ones with each weapon and writes a table to the log: look for {@code [mix]}. {@code KC_MIX_ONLY=cache-BLADE} plays only those:
 * two copies of the project side by side are done in half the time.
 */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class MixGameTests {
    private MixGameTests() {}

    private static final BlockPos FLOOR = new BlockPos(20, 86, -10);
    private static final int HALF = 15;
    /** About what a run has reached halfway through each layer (director/Economy). */
    private static final double[] DIFFICULTY = {Economy.difficulty(1, 1, 1, 5 * 1200), Economy.difficulty(1, 2, 3, 12 * 1200), Economy.difficulty(1, 3, 5, 20 * 1200)};
    private static final int FIGHTS_PER_RUN = 5;
    /**
     * A fight is stuck when nobody is hurt, falls or comes for this long. How long all of it takes says nothing: the robot brings a starting
     * weapon and no items, and on layer 3 that can take three minutes.
     */
    private static final int STUCK = 20 * 60, TOO_LONG = 20 * 600;

    /** As good as a starting weapon of its kind (docs/m1b/arsenal.md §4): what one hit does, how often, and how far. */
    private enum Weapon {
        BLADE(12, 8, 3.2, 2.2, DamageEvent.Kind.MELEE), WAND(7.5, 10, 18, 9, DamageEvent.Kind.RANGED);

        final double damage, reach, keeps;
        final int every;
        final DamageEvent.Kind kind;

        Weapon(double damage, int every, double reach, double keeps, DamageEvent.Kind kind) {
            this.damage = damage;
            this.every = every;
            this.reach = reach;
            this.keeps = keeps;
            this.kind = kind;
        }
    }

    /** What the robot took in the fight going on, by what did it. */
    private static final Map<String, Double> TAKEN = new TreeMap<>();
    private static ServerPlayer robot;
    private static boolean listening;

    /** One kind of enemy over all fights of a layer. */
    private static final class Tally {
        int count, ticks;
    }

    @GameTest(template = "empty", batch = "enemy_mix", timeoutTicks = 2_000_000)
    public static void everyMixCanBeFought(GameTestHelper helper) {
        String asked = System.getenv("KC_MIX_FIGHTS");
        int fights = asked == null ? 1 : Integer.parseInt(asked);
        ServerLevel world = stage(helper);
        ServerPlayer player = TestKit.fakePlayer(world);
        player.setGameMode(GameType.ADVENTURE);
        robot = player;
        if (!listening) {
            listening = true;
            Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
                if (robot != null && ctx.owner() == robot && ctx.damage() != null && !ctx.damage().cancelled) TAKEN.merge(ctx.damage().sourceId.getPath(), ctx.damage().amount, Double::sum);
            });
        }
        List<Trial> trials = new ArrayList<>();
        Map<String, Object> casts = new HashMap<>();
        String only = System.getenv("KC_MIX_ONLY");
        for (Cast.Home home : Cast.HOMES) {
            // Unasked it is a check that fights end, one for each world.
            for (Weapon weapon : Weapon.values()) {
                if (asked == null ? weapon.ordinal() != Cast.HOMES.indexOf(home) % 2 : only != null && !only.equals(home.world() + "-" + weapon)) continue;
                for (int i = 0; i < fights; i++) {
                    Trial trial = new Trial(home, weapon, 100 + i, asked == null ? 1 : 2);
                    // So many fights make one run: only its first ones have to introduce everybody.
                    trial.cast = Cast.of(casts.computeIfAbsent(home.world() + "-" + weapon + "-" + i / FIGHTS_PER_RUN, k -> new Object()), home, 100 + i);
                    trials.add(trial);
                }
            }
        }
        Trial[] now = {null};
        int[] next = {0};
        TestKit.eachTick(helper, () -> {
            if (helper.getTick() < 65) return;
            if (now[0] == null) {
                if (next[0] == trials.size()) {
                    if (asked != null) report(trials);
                    robot = null;
                    TestKit.leave(player);
                    build(world, false);
                    helper.succeed();
                    return;
                }
                clear(world);
                now[0] = trials.get(next[0]++);
                now[0].begin(world, player);
            }
            if (!now[0].tick(player)) return;
            if (!now[0].ended) {
                String stuck = "a fight that doesn't end: " + now[0].line() + ", " + now[0].battle.describe();
                // The tests after this one use the same arena.
                now[0].battle.end();
                clear(world);
                robot = null;
                TestKit.leave(player);
                build(world, false);
                check(helper, false, stuck);
            }
            if (asked != null) KillClaude.LOGGER.info("[mix] {}", now[0].line());
            now[0].battle.end();
            now[0] = null;
        });
    }

    /** A walled floor with four pillars. */
    private static ServerLevel stage(GameTestHelper helper) {
        TestKit.floor(helper, FLOOR);
        ServerLevel world = TestKit.arena(helper);
        build(world, true);
        List.copyOf(world.getServer().getPlayerList().getPlayers()).forEach(TestKit::leave);
        clear(world);
        return world;
    }

    private static void build(ServerLevel world, boolean there) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                boolean wall = Math.abs(x) == HALF || Math.abs(z) == HALF, pillar = Math.abs(Math.abs(x) - 6) < 1 && Math.abs(Math.abs(z) - 6) < 1;
                for (int y = 0; y <= 12; y++) {
                    boolean solid = there && (y == 0 || wall && y <= 7 || pillar && y <= 4);
                    world.setBlock(FLOOR.offset(x, y, z), solid ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void clear(ServerLevel world) {
        world.getEntities((Entity) null, new AABB(FLOOR).inflate(120), e -> e instanceof KcEnemyEntity || e instanceof KcEnemyProjectile || e instanceof PatchEntity).forEach(Entity::discard);
    }

    private static final class Trial {
        final Cast.Home home;
        final Weapon weapon;
        final long seed;
        final int waves;
        final Random random;
        final Map<String, Tally> kinds = new TreeMap<>();
        final Map<UUID, Integer> since = new HashMap<>();
        final Map<UUID, String> names = new HashMap<>();
        Map<String, Double> taken = Map.of();
        Battle battle;
        Cast cast;
        int ticks, side = 1, readyAt, turnAt, movedAt;
        double left;
        boolean ended;
        double fall;

        Trial(Cast.Home home, Weapon weapon, long seed, int waves) {
            this.home = home;
            this.weapon = weapon;
            this.seed = seed;
            this.waves = waves;
            this.random = new Random(seed);
        }

        void begin(ServerLevel world, ServerPlayer player) {
            TAKEN.clear();
            var ground = switch (home.world()) {
                case "sandbox", "cache" -> Blocks.SANDSTONE;
                case "cold_storage" -> Blocks.PACKED_ICE;
                default -> Blocks.STONE;
            };
            for (BlockPos at : BlockPos.betweenClosed(FLOOR.offset(1 - HALF, 0, 1 - HALF), FLOOR.offset(HALF - 1, 0, HALF - 1))) world.setBlock(at, ground.defaultBlockState(), 2);
            player.removeAllEffects();
            player.teleportTo(world, FLOOR.getX() + 0.5, FLOOR.getY() + 1, FLOOR.getZ() + 0.5, 0, 0);
            player.hasChangedDimension();
            List<Site.Spawn> spawns = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8;
                Vec3 at = new Vec3(0.5 + Math.cos(angle) * 11, i % 2 == 0 ? 0 : 3, 0.5 + Math.sin(angle) * 11);
                spawns.add(new Site.Spawn(at, i == 4 || i == 12 ? Site.Mode.TURRET : i % 2 == 0 ? Site.Mode.GROUND : Site.Mode.AIR));
            }
            Site.Fight fight = new Site.Fight("mix", new AABB(0, 0, 0, 1, 1, 1), List.of(), List.of(), spawns, 8 * waves, waves, false, null, null);
            battle = Battle.of(world, new Site("mix", FLOOR.above(), 1), fight, 1, DIFFICULTY[home.layer() - 1], cast, seed);
        }

        /** @return whether it is over */
        boolean tick(ServerPlayer player) {
            ticks++;
            boolean over = battle.tick(List.of(player), 0);
            List<KcEnemyEntity> enemies = new ArrayList<>();
            for (UUID id : battle.enemies()) {
                if (!(player.serverLevel().getEntity(id) instanceof KcEnemyEntity enemy) || !enemy.isAlive()) continue;
                enemies.add(enemy);
                if (since.putIfAbsent(id, ticks) == null) {
                    names.put(id, enemy.getType().getDescriptionId().replace("entity.killclaude.", "") + (enemy.modifierId().isEmpty() ? "" : "+" + enemy.modifierId()));
                    kinds.computeIfAbsent(names.get(id), n -> new Tally()).count++;
                }
                kinds.get(names.get(id)).ticks++;
            }
            fight(player, enemies);
            player.setHealth(player.getMaxHealth());
            double health = enemies.stream().mapToDouble(KcEnemyEntity::getHealth).sum();
            if (health != left) movedAt = ticks;
            left = health;
            ended = over;
            over |= ticks - movedAt >= STUCK || ticks >= TOO_LONG;
            if (over) taken = new TreeMap<>(TAKEN);
            return over;
        }

        /** It moves, and hits when it can. */
        private void fight(ServerPlayer player, List<KcEnemyEntity> enemies) {
            Vec3 me = player.position();
            KcEnemyEntity goal = enemies.stream().filter(e -> e.getEnemyState() != EnemyState.SPAWNING)
                    .min((a, b) -> Double.compare(worth(a, me, player), worth(b, me, player))).orElse(null);
            if (random.nextInt(50) == 0) side = -side;
            Vec3 way = danger(player, enemies);
            if (way.lengthSqr() < 0.01 && goal != null) {
                Vec3 to = goal.position().subtract(me).multiply(1, 0, 1);
                double far = to.length();
                Vec3 ahead = far < 0.01 ? new Vec3(1, 0, 0) : to.scale(1 / far), across = new Vec3(-ahead.z, 0, ahead.x).scale(side);
                boolean sees = player.hasLineOfSight(goal);
                way = far > weapon.keeps + 1 || !sees ? ahead.add(across.scale(sees ? 0.3 : 0.6)) : far < weapon.keeps - 1 ? across.subtract(ahead.scale(0.5)) : across;
            }
            step(player, way, enemies);
            if (goal == null || ticks < readyAt) return;
            double reach = player.getEyePosition().distanceTo(goal.getBoundingBox().getCenter()) - goal.getBbWidth() * 0.5;
            if (reach > weapon.reach || !player.hasLineOfSight(goal)) return;
            readyAt = ticks + weapon.every;
            // One shot in four misses.
            if (weapon == Weapon.WAND && random.nextInt(4) == 0) return;
            Vec3 out = goal.position().subtract(me).multiply(1, 0, 1);
            Combat.api().damage(DamageEvent.of(player, goal, KcIds.id("robot"), weapon.kind, weapon.damage).noCrit().hitStop(0)
                    .knockback(out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(weapon == Weapon.BLADE ? 0.3 : 0.1)));
        }

        /** The nearest first, and who guards the others before them. A blade leaves for later what hangs too high. */
        private double worth(KcEnemyEntity enemy, Vec3 me, ServerPlayer player) {
            double out = enemy.position().distanceTo(me);
            if (enemy instanceof com.killclaude.enemy.DaemonEntity) out -= 8;
            if (weapon == Weapon.BLADE && enemy.getY() - me.y > 3) out += 30;
            return out + (player.hasLineOfSight(enemy) ? 0 : 6);
        }

        /** Out of whatever is about to hit it, once it has seen that. */
        private Vec3 danger(ServerPlayer player, List<KcEnemyEntity> enemies) {
            Vec3 me = player.position(), out = Vec3.ZERO;
            for (KcEnemyEntity enemy : enemies) {
                boolean warns = enemy.getEnemyState() == EnemyState.TELEGRAPH && enemy.tickCount % 64 != 0, hits = enemy.getEnemyState() == EnemyState.ATTACK;
                if (!warns && !hits || warns && !seen(enemy)) continue;
                Vec3 from = me.subtract(enemy.telegraphOrigin(1)).multiply(1, 0, 1);
                double far = from.length();
                Vec3 away = far < 0.01 ? new Vec3(1, 0, 0) : from.scale(1 / far);
                switch (enemy.telegraphShape()) {
                    case FAN, RING -> {
                        double off = Math.abs(Mth.wrapDegrees(KcEnemyEntity.yawOf(from.x, from.z) - enemy.aimYaw()));
                        if (far < Math.max(enemy.telegraphLength(), 2.2) + 0.6 && off < enemy.telegraphHalfWidth() + 15) out = out.add(away);
                    }
                    case LINE -> {
                        Vec3 dir = KcEnemyEntity.dirOfYaw(enemy.aimYaw());
                        double ahead = from.dot(dir), beside = from.x * -dir.z + from.z * dir.x;
                        if (ahead > -0.5 && Math.abs(beside) < enemy.telegraphHalfWidth() + 0.9) out = out.add(new Vec3(-dir.z, 0, dir.x).scale(beside >= 0 ? 1 : -1));
                    }
                    case NONE -> {
                        if (far < 2.6) out = out.add(away);
                    }
                }
            }
            for (Entity e : player.serverLevel().getEntities((Entity) null, player.getBoundingBox().inflate(6), e -> e instanceof PatchEntity || e instanceof ParcelEntity || e instanceof EnemyProjectileEntity)) {
                if (e.tickCount < REACTION) continue;
                if (e instanceof EnemyProjectileEntity shot) {
                    if (shot.isGroundWave()) continue;
                    // It sees two shots in three.
                    if (shot.getId() % 3 == 0) continue;
                    Vec3 to = player.getBoundingBox().getCenter().subtract(shot.center()), v = shot.getDeltaMovement().normalize();
                    double ahead = to.dot(v);
                    Vec3 miss = to.subtract(v.scale(ahead)).multiply(1, 0, 1);
                    if (ahead > 0 && miss.length() < 0.8) out = out.add(miss.length() < 0.05 ? new Vec3(-v.z, 0, v.x).scale(side) : miss.normalize());
                    continue;
                }
                Vec3 middle = e instanceof ParcelEntity parcel ? parcel.landing() : e.position();
                double radius = e instanceof PatchEntity patch ? patch.radius() : ParcelEntity.RADIUS;
                Vec3 from = me.subtract(middle).multiply(1, 0, 1);
                if (from.length() < radius + 0.4) out = out.add(from.length() < 0.05 ? new Vec3(side, 0, 0) : from.normalize());
            }
            return out;
        }

        private static final int REACTION = 6;
        private final Map<UUID, Integer> noticed = new HashMap<>();

        /** A warning counts once it has been there for a third of a second. */
        private boolean seen(KcEnemyEntity enemy) {
            Integer at = noticed.get(enemy.getUUID());
            if (at == null || ticks - at > enemy.telegraphDuration() + 5) {
                noticed.put(enemy.getUUID(), ticks);
                return false;
            }
            return ticks - at >= REACTION;
        }

        /** Walks like a player: walls stop it, a jump takes it over what runs along the floor. */
        private void step(ServerPlayer player, Vec3 way, List<KcEnemyEntity> enemies) {
            var slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            double speed = 0.25 * (slow == null ? 1 : Math.max(0, 1 - 0.15 * (slow.getAmplifier() + 1)));
            Vec3 flat = way.lengthSqr() < 0.01 ? Vec3.ZERO : way.normalize().scale(speed);
            boolean wave = !player.serverLevel().getEntitiesOfClass(EnemyProjectileEntity.class, player.getBoundingBox().inflate(1.6, 1, 1.6), EnemyProjectileEntity::isGroundWave).isEmpty();
            boolean high = weapon == Weapon.BLADE && enemies.stream().anyMatch(e -> e.distanceToSqr(player) < 9 && e.getY() - player.getY() > 2);
            if (player.onGround()) fall = wave || high ? 0.42 : -0.08;
            else fall = (fall - 0.08) * 0.98;
            player.move(MoverType.SELF, flat.add(0, fall, 0));
            // Not every tick: with a pillar right between it and the last enemy it would tremble there for good.
            if (player.horizontalCollision && ticks >= turnAt) {
                side = -side;
                turnAt = ticks + 25;
            }
        }

        String line() {
            return String.format(Locale.ROOT, "%s %s seed %d: %.0f s, took %.1f %s, waves %s", home.world(), weapon, seed, ticks / 20.0,
                    taken.values().stream().mapToDouble(Double::doubleValue).sum(), rounded(taken), battle.plan());
        }
    }

    private static Map<String, String> rounded(Map<String, Double> from) {
        Map<String, String> out = new TreeMap<>();
        from.forEach((k, v) -> out.put(k, String.format(Locale.ROOT, "%.1f", v)));
        return out;
    }

    private static void report(List<Trial> trials) {
        for (Cast.Home home : Cast.HOMES) {
            for (Weapon weapon : Weapon.values()) {
                List<Trial> these = trials.stream().filter(t -> t.home.equals(home) && t.weapon == weapon).toList();
                if (these.isEmpty()) continue;
                Map<String, Double> taken = new TreeMap<>();
                Map<String, Tally> kinds = new TreeMap<>();
                for (Trial t : these) {
                    t.taken.forEach((k, v) -> taken.merge(k, v, Double::sum));
                    t.kinds.forEach((k, v) -> {
                        Tally sum = kinds.computeIfAbsent(k, n -> new Tally());
                        sum.count += v.count;
                        sum.ticks += v.ticks;
                    });
                }
                KillClaude.LOGGER.info("[mix] ==== {} {}: {} fights, {} s and {} damage each", home.world(), weapon, these.size(), Math.round(these.stream().mapToInt(t -> t.ticks).average().orElse(0) / 20),
                        Math.round(taken.values().stream().mapToDouble(Double::doubleValue).sum() / these.size()));
                KillClaude.LOGGER.info("[mix] damage over all fights: {}", rounded(taken));
                kinds.forEach((k, v) -> KillClaude.LOGGER.info("[mix]   {} came, lived {} s: {}", v.count, String.format(Locale.ROOT, "%.1f", v.ticks / 20.0 / v.count), k));
            }
        }
    }
}
