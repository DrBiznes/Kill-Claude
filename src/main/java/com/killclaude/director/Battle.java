package com.killclaude.director;

import com.killclaude.KillClaude;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Cast;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.mod.Modifier;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.Tokens;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.Mode;
import com.killclaude.rooms.level.Site.Spawn;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One room's or camp's fight: waves paid for from a threat budget (AI_DIRECTOR §2). The next wave comes
 * when the last one is nearly dead, a little later if the party is hurting. Owns its enemies.
 */
public final class Battle implements Encounter {
    private static final double MIN_DISTANCE = 7;
    /** A spot is marked this long before something appears on it. */
    private static final int WARNING = 14;
    /** How long after its wave the one a fight ends with comes. */
    private static final int ENDS_AFTER = 60;
    /** How long a fight waits for a chunk that sleeps: for one to spawn in, and for an enemy asleep in one next to a player. */
    private static final int ASLEEP_TICKS = 200;
    /** Chunks this near a player should be awake. */
    private static final double SHOULD_BE_AWAKE = 64;

    private static final int MOST_PER_WAVE = 14;
    /** However many share a marker, none stands further from it than this. */
    private static final double MOST_BESIDE = 1.8;

    /** @param coins what it drops, once the whole fight is bought */
    private record Order(Enemy<?> enemy, boolean elite, @Nullable Modifier modifier, @Nullable Component name, int coins) {
        Order(Enemy<?> enemy, boolean elite, @Nullable Modifier modifier) {
            this(enemy, elite, modifier, null, 0);
        }

        /** Its part of the coins goes by this, so that whoever takes longer pays more. */
        double health() {
            double health = DefaultAttributes.getSupplier(enemy.get()).getBaseValue(Attributes.MAX_HEALTH);
            return elite || modifier != null ? Math.max(Modifiers.LEAST_HEALTH, health * Modifiers.HEALTH) : health;
        }
    }

    private record Pending(Order order, Vec3 at, int due) {}

    private final ServerLevel level;
    private final Site site;
    private final List<Spawn> spawns;
    private final Asks asks;
    private final Cast cast;
    /** Everyone who may come to this fight. */
    private final List<Enemy<?>> allowed;
    private final boolean canHaveFodder;
    private final List<List<Order>> waves = new ArrayList<>();
    private final Random random;
    /** Every enemy's health is multiplied by this. */
    private final double health;
    private final FightRules rules;
    private final List<Pending> pending = new ArrayList<>();
    private final List<UUID> alive = new ArrayList<>();
    private final java.util.Map<UUID, BlockPos> lastSeen = new java.util.HashMap<>();
    /** Since when an enemy has not been found because its chunk sleeps. */
    private final java.util.Map<UUID, Integer> asleepSince = new java.util.HashMap<>();
    /** Enemies the fight stopped waiting for. Should one turn up again after all, it goes. */
    private final List<UUID> writtenOff = new ArrayList<>();
    /** How long somebody has been here while an enemy had no awake chunk to appear in. */
    private int waited;
    private int killed;
    private int wave;
    private int waveSize;
    private int nextWaveAt;
    private int ticks;
    private int waveStarted;
    private final Vec3 centre;

    private Battle(ServerLevel level, Site site, Site.Fight fight, double difficulty, Cast cast, long seed, FightRules rules) {
        this.rules = rules;
        this.level = level;
        this.site = site;
        this.spawns = fight.spawns();
        this.asks = fight.asks();
        this.cast = cast;
        this.allowed = allowed();
        this.canHaveFodder = allowed.stream().anyMatch(e -> e.has(Tag.FODDER));
        this.random = new Random(seed);
        this.health = Economy.health(difficulty) * rules.health();
        Vec3 sum = Vec3.ZERO;
        for (Spawn spawn : spawns) sum = sum.add(spawn.pos());
        this.centre = site.world(sum.scale(1.0 / Math.max(1, spawns.size())));
    }

    /**
     * @param party      how many players are in it; each one after the first adds 60%
     * @param difficulty the run's, from 1 up: more enemies, and tougher ones
     * @param cast       who is about on this layer of the run
     */
    public static Battle of(ServerLevel level, Site site, Site.Fight fight, int party, double difficulty, Cast cast, long seed) {
        return of(level, site, fight, party, difficulty, cast, seed, FightRules.NONE);
    }

    /** @param rules what the live director made of it, or {@link FightRules#NONE} */
    public static Battle of(ServerLevel level, Site site, Site.Fight fight, int party, double difficulty, Cast cast, long seed, FightRules rules) {
        Battle battle = new Battle(level, site, fight, difficulty, cast, seed, rules);
        double grown = rules.grow((1 + 0.6 * (party - 1)) * difficulty);
        double budget = fight.budget() * grown;
        double share = 0;
        for (int i = 1; i <= fight.waves(); i++) share += 1 + 0.35 * i;
        for (int i = 1; i <= fight.waves(); i++) {
            List<Order> orders = battle.buy(budget * (1 + 0.35 * i) / share, fight.asks().of(i - 1), grown);
            if (i == fight.waves() && fight.elite()) orders.add(battle.elite());
            if (i == fight.waves() && fight.asks().last() != null) {
                String last = fight.asks().last();
                Enemy<?> ends = EnemyEntities.all().stream().filter(e -> e.id().getPath().equals(last)).findFirst().orElseThrow(() -> new IllegalStateException("no enemy " + last));
                orders.add(new Order(ends, false, null));
            }
            if (i == fight.waves() && rules.rival() != null) orders.add(battle.rival(rules.rival()));
            battle.waves.add(orders);
        }
        // More enemies on a payday are more coins. All others, however many come, share what the fight pays.
        battle.share(Economy.coins(site, fight, cast.home().layer()) * (rules.payday() ? rules.budget() : 1));
        return battle;
    }

    /** Deals the fight's coins out by health, at least one each. A rival comes on top, at the same rate. */
    private void share(double coins) {
        double all = waves.stream().flatMap(List::stream).filter(o -> o.name() == null).mapToDouble(Order::health).sum();
        double[] sofar = {0};
        for (List<Order> wave : waves) {
            wave.replaceAll(o -> {
                double part = coins * o.health() / Math.max(1, all);
                // Rounded along the way and not one by one, so that the sum is right.
                double before = sofar[0];
                if (o.name() == null) sofar[0] += part;
                int own = (int) (o.name() == null ? Math.round(sofar[0]) - Math.round(before) : Math.round(part));
                return new Order(o.enemy(), o.elite(), o.modifier(), o.name(), Math.max(1, own));
            });
        }
    }

    /** What all of its enemies drop together, for each player: for tests. */
    public int coins() {
        return waves.stream().flatMap(List::stream).mapToInt(o -> o.coins() * (rules.payday() || o.name() != null ? 2 : 1)).sum();
    }

    /** On layer 1, with everyone it has. */
    public static Battle of(ServerLevel level, Site site, Site.Fight fight, int party, double difficulty, long seed) {
        return of(level, site, fight, party, difficulty, Cast.everyone(Cast.Home.of(1)), seed);
    }

    private boolean has(Mode mode) {
        return spawns.stream().anyMatch(s -> s.mode() == mode);
    }

    /** Whether the room has a marker of this place. */
    private boolean has(Tag place) {
        return has(marker(place));
    }

    private static Mode marker(Tag place) {
        return place == Tag.FLYING ? Mode.AIR : place == Tag.FIXED ? Mode.TURRET : Mode.GROUND;
    }

    private static Mode marker(Enemy<?> enemy) {
        return marker(enemy.has(Tag.FLYING) ? Tag.FLYING : enemy.has(Tag.FIXED) ? Tag.FIXED : Tag.GROUND);
    }

    // ---- What it brings (docs/ENEMIES.md §2 and §3)

    private static final int MOST_KINDS = 3, MOST_FODDER_KINDS = 2;

    /** What is bought for one wave so far. */
    private final class Wave {
        final List<Order> orders = new ArrayList<>();
        final Map<Enemy<?>, Integer> bought = new HashMap<>();
        /** The one kind in it that the party meets for the first time. */
        @Nullable Enemy<?> newcomer;

        void add(Enemy<?> enemy) {
            if (!cast.hasMet(enemy)) newcomer = enemy;
            bought.merge(enemy, 1, Integer::sum);
            orders.add(new Order(enemy, false, null));
        }

        int count(Enemy<?> enemy) {
            return bought.getOrDefault(enemy, 0);
        }

        boolean hasFodder() {
            return bought.keySet().stream().anyMatch(e -> e.has(Tag.FODDER));
        }

        /** Few kinds at a time, with a place kept for fodder, and never two new ones: otherwise nobody learns what hit them. */
        boolean suits(Enemy<?> enemy) {
            if (count(enemy) > 0) return true;
            if (enemy.has(Tag.FODDER) && bought.keySet().stream().filter(e -> e.has(Tag.FODDER)).count() >= MOST_FODDER_KINDS) return false;
            int most = enemy.has(Tag.FODDER) || !canHaveFodder || hasFodder() ? MOST_KINDS : MOST_KINDS - 1;
            return bought.size() < most && (newcomer == null || cast.hasMet(enemy));
        }

        /** Whether one more may come. A kind nobody has met comes in a small group. */
        boolean room(Enemy<?> enemy) {
            int most = cast.hasMet(enemy) ? enemy.perWave() : Math.min(enemy.perWave(), enemy.has(Tag.FODDER) ? 3 : 1);
            return count(enemy) < most;
        }
    }

    /** Everyone who may come: the layer's cast, or those the fight names, if the room has a marker for them. */
    private List<Enemy<?>> allowed() {
        List<Enemy<?>> from = asks.only().isEmpty() ? cast.members() : EnemyEntities.forSale().stream().filter(e -> asks.only().contains(e.id().getPath())).toList();
        List<Enemy<?>> out = narrow(from);
        // The cast has nobody for this room: anyone at home there.
        if (out.isEmpty()) out = narrow(EnemyEntities.forSale().stream().filter(cast.home()::has).toList());
        return out.isEmpty() ? List.of(EnemyEntities.SPINNER) : out;
    }

    private List<Enemy<?>> narrow(List<Enemy<?>> from) {
        return from.stream().filter(e -> has(marker(e)) && asks.without().stream().noneMatch(e::has)).toList();
    }

    private Order elite() {
        Tag place = has(Tag.GROUND) && (random.nextBoolean() || !has(Tag.FLYING)) ? Tag.GROUND : has(Tag.FLYING) ? Tag.FLYING : Tag.FIXED;
        List<Enemy<?>> can = allowed.stream().filter(e -> !e.has(Tag.NO_MODIFIER) && cast.hasMet(e)).toList();
        List<Enemy<?>> there = can.stream().filter(e -> e.has(place)).toList();
        return new Order(one(there.isEmpty() ? can.isEmpty() ? allowed : can : there), true, null);
    }

    private Order rival(FightRules.Rival rival) {
        Enemy<?> kind = allowed.stream().filter(e -> e.id().getPath().equals(rival.enemy()) && !e.has(Tag.NO_MODIFIER)).findFirst().orElseGet(() -> elite().enemy());
        return new Order(kind, true, null, rival.name(), 0);
    }

    /** One wave: what the fight asks for, or a mix. */
    private List<Order> buy(double budget, List<Asks.Slot> slots, double grown) {
        Wave wave = new Wave();
        double left = Math.max(1, budget);
        if (slots.isEmpty()) mix(wave, left);
        else fill(wave, left, slots, grown);
        if (wave.newcomer != null) cast.meet(wave.newcomer);
        return dress(wave.orders);
    }

    private void mix(Wave wave, double budget) {
        double left = budget;
        while (left >= 0.5 && wave.orders.size() < MOST_PER_WAVE) {
            double roll = random.nextDouble();
            double most = left;
            List<Enemy<?>> fits = allowed.stream().filter(wave::suits).toList();
            List<Enemy<?>> strong = fits.stream().filter(e -> !e.has(Tag.FODDER) && e.cost() <= most && wave.room(e)).toList();
            // Those that stand still are walls you fight around. Strong ones stay fewer than fodder.
            List<Enemy<?>> choice = roll < 0.3 ? strong.stream().filter(e -> e.has(Tag.FIXED)).toList() : List.of();
            if (choice.isEmpty() && roll < 0.65) choice = strong.stream().filter(e -> !e.has(Tag.FIXED)).toList();
            if (choice.isEmpty()) choice = fodder(wave, fits);
            // A room without a marker for fodder takes the cheapest that has one, whatever is left to spend.
            if (choice.isEmpty()) choice = List.of((fits.isEmpty() ? allowed : fits).stream().min(Comparator.comparingInt(Enemy::cost)).orElseThrow());
            Enemy<?> enemy = one(choice);
            wave.add(enemy);
            left -= enemy.cost();
        }
    }

    /** Something on the ground first, where there is ground: a wave that is all in the air is no fun with a sword. */
    private List<Enemy<?>> fodder(Wave wave, List<Enemy<?>> fits) {
        List<Enemy<?>> all = fits.stream().filter(e -> e.has(Tag.FODDER) && wave.room(e)).toList();
        List<Enemy<?>> ground = all.stream().filter(e -> e.has(Tag.GROUND)).toList();
        return ground.isEmpty() || wave.hasFodder() ? all : ground;
    }

    /** Slots with a number first. Those without one share what is left. */
    private void fill(Wave wave, double budget, List<Asks.Slot> slots, double grown) {
        double left = budget;
        for (Asks.Slot slot : slots) {
            if (slot.count() == 0) continue;
            Enemy<?> enemy = matching(wave, slot.tags());
            int count = Math.max(slot.count(), Math.min(enemy.perWave(), (int) Math.round(slot.count() * grown)));
            for (int i = 0; i < count; i++) wave.add(enemy);
            left -= count * enemy.cost();
        }
        long open = slots.stream().filter(s -> s.count() == 0).count();
        for (Asks.Slot slot : slots) {
            if (slot.count() > 0) continue;
            Enemy<?> enemy = matching(wave, slot.tags());
            double share = left / open;
            do {
                wave.add(enemy);
                share -= enemy.cost();
            } while (share >= enemy.cost() && wave.room(enemy) && wave.orders.size() < MOST_PER_WAVE);
        }
    }

    /** Any enemy with these tags. If there is none, first the Extra tags are dropped, then Play, then Weight: the Place last. */
    private Enemy<?> matching(Wave wave, Set<Tag> tags) {
        for (Tag.Row keep : new Tag.Row[] {Tag.Row.EXTRA, Tag.Row.PLAY, Tag.Row.WEIGHT, Tag.Row.PLACE}) {
            List<Tag> still = tags.stream().filter(t -> t.row().compareTo(keep) <= 0).toList();
            List<Enemy<?>> fits = allowed.stream().filter(e -> e.hasAll(still)).toList();
            if (fits.isEmpty()) continue;
            List<Enemy<?>> better = fits.stream().filter(e -> wave.suits(e) && wave.room(e)).toList();
            return one(better.isEmpty() ? fits : better);
        }
        return one(allowed);
    }

    /** So many come beside an enemy with a modifier, or it gets none: two enemies are no wave. */
    private static final int BESIDE_MODIFIER = 3;

    /** From layer 2: a few of the wave get a modifier, paid for with fodder that stays away. Strong ones first, since a Token
     *  is dead before anyone sees what it can do. */
    private List<Order> dress(List<Order> orders) {
        List<Modifier> modifiers = Modifiers.on(cast.home().layer());
        for (int i = 1; i < cast.home().layer() && !modifiers.isEmpty(); i++) {
            List<Order> can = orders.stream().filter(o -> o.modifier() == null && !o.enemy().has(Tag.NO_MODIFIER) && cast.hasMet(o.enemy())).toList();
            List<Order> strong = can.stream().filter(o -> !o.enemy().has(Tag.FODDER)).toList();
            if (!strong.isEmpty()) can = strong;
            if (can.isEmpty()) break;
            Order chosen = can.get(random.nextInt(can.size()));
            int price = Modifiers.COST;
            List<Order> spare = new ArrayList<>(orders.stream().filter(o -> o != chosen && o.modifier() == null && o.enemy().has(Tag.FODDER)).toList());
            if (spare.stream().mapToInt(o -> o.enemy().cost()).sum() < price || orders.size() - price <= BESIDE_MODIFIER) break;
            while (price > 0) {
                Order gone = spare.removeLast();
                orders.removeIf(o -> o == gone);
                price -= gone.enemy().cost();
            }
            orders.replaceAll(o -> o == chosen ? new Order(o.enemy(), false, modifiers.get(random.nextInt(modifiers.size()))) : o);
        }
        return orders;
    }

    /** Any one of them. Asks the dice only when there is a choice. */
    private Enemy<?> one(List<Enemy<?>> from) {
        return from.get(from.size() == 1 ? 0 : random.nextInt(from.size()));
    }

    /** What each wave brings, in order: for tests. */
    public List<List<String>> plan() {
        return waves.stream().map(wave -> wave.stream().map(o -> o.enemy().id().getPath() + (o.elite() ? "*" : o.modifier() != null ? "+" + o.modifier().id() : "")).toList()).toList();
    }

    @Override
    public int wave() {
        return wave;
    }

    @Override
    public int waveCount() {
        return waves.size();
    }

    /** How much of the current wave is still standing, 0 to 1. */
    @Override
    public float remaining() {
        return waveSize == 0 ? 0 : Math.min(1f, (alive.size() + pending.size()) / (float) waveSize);
    }

    @Override
    public int killed() {
        return killed;
    }

    @Override
    public int left() {
        return alive.size() + pending.size();
    }

    @Override
    public int waveSize() {
        return waveSize;
    }

    @Override
    public Vec3 centre() {
        return centre;
    }

    /** @return true once every wave is dead */
    @Override
    public boolean tick(Collection<ServerPlayer> fighters, double intensity) {
        ticks++;
        boolean waiting = false;
        for (Pending p : List.copyOf(pending)) {
            if (ticks < p.due()) {
                if (ticks % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.at().x, p.at().y + 0.4, p.at().z, 4, 0.3, 0.4, 0.3, 0.05);
                continue;
            }
            Vec3 at = awake(p, fighters);
            if (at == null) {
                waiting = true;
                if (waited < ASLEEP_TICKS) continue;
                KillClaude.LOGGER.warn("[battle] {}: every chunk around the fight sleeps, going on without an enemy", site.id);
            }
            pending.remove(p);
            if (at != null) spawn(new Pending(p.order(), at, p.due()));
        }
        waited = waiting && !fighters.isEmpty() ? waited + 1 : 0;
        List<UUID> heirs = new ArrayList<>();
        alive.removeIf(id -> gone(id, fighters, heirs));
        alive.addAll(heirs);
        for (UUID id : writtenOff) if (level.getEntity(id) instanceof Entity back) back.discard();
        if (ticks % 100 == 0) unstick(fighters);
        boolean last = wave >= waves.size();
        if (last) return alive.isEmpty() && pending.isEmpty();
        int left = alive.size() + pending.size();
        boolean ready = wave == 0 || left == 0 || (left <= waveSize * 0.25 && intensity < 0.7);
        if (!ready) {
            nextWaveAt = 0;
        } else if (nextWaveAt == 0) {
            nextWaveAt = ticks + (wave == 0 ? 10 : intensity > 0.7 ? 80 : 35);
        } else if (ticks >= nextWaveAt) {
            nextWaveAt = 0;
            send(waves.get(wave++), fighters);
        }
        return false;
    }

    private void send(List<Order> orders, Collection<ServerPlayer> fighters) {
        waveSize = orders.size() + alive.size();
        waveStarted = ticks;
        int i = 0;
        List<Spawn> ground = pick(Mode.GROUND, fighters), air = pick(Mode.AIR, fighters), turret = pick(Mode.TURRET, fighters);
        int[] next = new int[3];
        for (Order order : orders) {
            Mode mode = marker(order.enemy());
            List<Spawn> from = mode == Mode.AIR && !air.isEmpty() ? air : mode == Mode.TURRET && !turret.isEmpty() ? turret : ground;
            if (from.isEmpty()) from = air.isEmpty() ? turret : air;
            int slot = from == air ? 1 : from == turret ? 2 : 0;
            Spawn spawn = from.get(next[slot] % from.size());
            // A second round on the same marker stands beside the first.
            int again = next[slot]++ / from.size();
            // Whoever the fight ends with comes when the others have had their moment.
            boolean ends = asks.last() != null && order.enemy().id().getPath().equals(asks.last());
            if (ends) KillClaude.LOGGER.info("[battle] {}: its last wave ends with {}", site.id, asks.last());
            pending.add(new Pending(order, beside(site.world(spawn.pos()), again, order.enemy(), mode),
                    ticks + WARNING + (ends ? ENDS_AFTER : (i++ % 4) * 4)));
        }
    }

    /**
     * Where one more than the room has markers for stands. Never far from its marker, however many share it (when the party stands near
     * most markers, a whole wave can fall to one), and never in or behind a wall: then it stands on the marker itself.
     */
    private Vec3 beside(Vec3 marker, int again, Enemy<?> enemy, Mode mode) {
        if (again == 0) return marker;
        double far = Math.min(MOST_BESIDE, 0.9 * again), turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 8; i++) {
            double a = turn + i * Math.PI / 4;
            Vec3 at = marker.add(Math.cos(a) * far, 0, Math.sin(a) * far);
            var wall = level.clip(new ClipContext(marker.add(0, 0.5, 0), at.add(0, 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (wall.getType() != HitResult.Type.MISS || !level.noCollision(enemy.get().getDimensions().makeBoundingBox(at))) continue;
            BlockPos under = BlockPos.containing(at.x, at.y - 0.5, at.z);
            if (mode == Mode.GROUND && level.getBlockState(under).getCollisionShape(level, under).isEmpty()) continue;
            return at;
        }
        return marker;
    }

    /** This mode's markers in random order, those too close to a player last. */
    private List<Spawn> pick(Mode mode, Collection<ServerPlayer> fighters) {
        List<Spawn> out = new ArrayList<>();
        for (Spawn spawn : spawns) if (spawn.mode() == mode) out.add(spawn);
        Collections.shuffle(out, random);
        List<Spawn> far = new ArrayList<>(out);
        far.removeIf(s -> fighters.stream().anyMatch(p -> p.position().distanceToSqr(site.world(s.pos())) < MIN_DISTANCE * MIN_DISTANCE));
        return far.isEmpty() ? out : far;
    }

    /**
     * Where this enemy can appear now. One put into a sleeping chunk could be neither seen nor hit, and the room
     * would stay shut until it woke.
     *
     * @return its own spot; once it has waited too long, any awake marker or a player's side; null for nowhere yet
     */
    private @Nullable Vec3 awake(Pending p, Collection<ServerPlayer> fighters) {
        if (level.isPositionEntityTicking(BlockPos.containing(p.at()))) return p.at();
        if (waited < ASLEEP_TICKS) return null;
        for (Spawn spawn : spawns) {
            Vec3 at = site.world(spawn.pos());
            if (level.isPositionEntityTicking(BlockPos.containing(at))) return at;
        }
        return fighters.stream().filter(f -> level.isPositionEntityTicking(f.blockPosition())).map(Entity::position).findFirst().orElse(null);
    }

    private void spawn(Pending p) {
        Entity entity = p.order().enemy().get().create(level);
        if (!(entity instanceof LivingEntity living)) return;
        entity.addTag(Site.RUN_TAG);
        entity.moveTo(p.at().x, p.at().y, p.at().z, random.nextFloat() * 360, 0);
        var hp = living.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(hp.getBaseValue() * health);
            living.setHealth(living.getMaxHealth());
        }
        if (p.order().elite()) Modifiers.makeElite(living);
        else if (p.order().modifier() != null && living instanceof KcEnemyEntity enemy) Modifiers.put(enemy, p.order().modifier());
        var scale = living.getAttribute(Attributes.SCALE);
        if (scale != null && rules.size() != 1) scale.setBaseValue(scale.getBaseValue() * rules.size());
        if (p.order().name() != null) entity.setCustomName(p.order().name());
        if (rules.payday() || p.order().name() != null) entity.addTag(FightRules.DOUBLE);
        entity.getPersistentData().putInt(Tokens.COINS, p.order().coins());
        if (!level.addFreshEntity(entity)) return;
        alive.add(entity.getUUID());
        lastSeen.put(entity.getUUID(), entity.blockPosition());
        level.playSound(null, BlockPos.containing(p.at()), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 0.7f, p.order().elite() || p.order().modifier() != null ? 0.5f : 1.3f);
    }

    /** @param heirs gets whoever goes on for it */
    private boolean gone(UUID id, Collection<ServerPlayer> fighters, List<UUID> heirs) {
        Entity entity = level.getEntity(id);
        if (entity == null) {
            // Not found because its chunk went to sleep is not dead. But a chunk asleep right beside a player is
            // broken, and nobody can fight what is in it.
            BlockPos seen = lastSeen.get(id);
            if (seen != null && !level.isPositionEntityTicking(seen)) {
                boolean near = fighters.stream().anyMatch(f -> f.blockPosition().closerThan(seen, SHOULD_BE_AWAKE));
                if (!near) asleepSince.remove(id);
                if (!near || ticks - asleepSince.computeIfAbsent(id, i -> ticks) < ASLEEP_TICKS) return false;
                KillClaude.LOGGER.warn("[battle] {}: an enemy was lost in a sleeping chunk at {}, going on without it", site.id, seen.subtract(site.origin).toShortString());
                writtenOff.add(id);
            }
            lastSeen.remove(id);
            asleepSince.remove(id);
            return true;
        }
        asleepSince.remove(id);
        lastSeen.put(id, entity.blockPosition());
        if (entity.isAlive()) return false;
        killed++;
        lastSeen.remove(id);
        if (entity instanceof KcEnemyEntity enemy) enemy.heirs().forEach(e -> heirs.add(e.getUUID()));
        return true;
    }

    /** Nothing may keep a room shut: an enemy nobody can reach comes back to a spawn marker, and the last few glow. */
    private void unstick(Collection<ServerPlayer> fighters) {
        if (fighters.isEmpty()) return;
        boolean slow = ticks - waveStarted > 600;
        for (UUID id : alive) {
            Entity entity = level.getEntity(id);
            if (entity == null || !(entity instanceof KcEnemy)) continue;
            double near = fighters.stream().mapToDouble(p -> p.distanceToSqr(entity)).min().orElse(0);
            boolean fell = entity.getY() < centre.y - 30;
            if (fell || near > 60 * 60 || (slow && near > 24 * 24)) {
                Spawn back = pick(Mode.GROUND, fighters).stream().findFirst().orElse(spawns.get(0));
                Vec3 at = site.world(back.pos());
                entity.teleportTo(at.x, at.y, at.z);
                entity.setDeltaMovement(Vec3.ZERO);
            }
            if (slow && alive.size() <= 3) entity.setGlowingTag(true);
        }
    }

    @Override
    public String describe() {
        StringBuilder out = new StringBuilder("wave " + wave + "/" + waves.size() + ", " + pending.size() + " to come, next in " + (nextWaveAt - ticks));
        for (UUID id : alive) {
            Entity entity = level.getEntity(id);
            BlockPos seen = lastSeen.get(id);
            out.append("; ").append(entity == null ? "not loaded" : entity.toString()).append(", last seen ").append(seen == null ? "never" : seen.subtract(site.origin).toShortString())
                    .append(seen != null && level.isPositionEntityTicking(seen) ? "" : " asleep");
        }
        return out.toString();
    }

    @Override
    public List<UUID> enemies() {
        return Collections.unmodifiableList(alive);
    }

    /** Takes whatever is left out of the world. */
    @Override
    public void end() {
        for (UUID id : alive) {
            Entity entity = level.getEntity(id);
            if (entity != null) entity.discard();
        }
        alive.clear();
        pending.clear();
    }
}
