package com.killclaude.director;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.Tag;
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
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One room's or camp's fight: waves paid for from a threat budget (AI_DIRECTOR §2). The next wave comes
 * when the last one is nearly dead, a little later if the party is hurting. Owns its enemies.
 */
public final class Battle implements Encounter {
    private static final ResourceLocation ELITE = KcIds.id("elite");
    private static final double MIN_DISTANCE = 7;
    /** A spot is marked this long before something appears on it. */
    private static final int WARNING = 14;
    /** How long a fight waits for a chunk that sleeps: for one to spawn in, and for an enemy asleep in one next to a player. */
    private static final int ASLEEP_TICKS = 200;
    /** Chunks this near a player should be awake. */
    private static final double SHOULD_BE_AWAKE = 64;

    /** The layer whose enemies come. There is only the one so far. */
    private static final int LAYER = 1;
    private static final int MOST_PER_WAVE = 14;

    private record Order(Enemy<?> enemy, boolean elite) {}

    private record Pending(Order order, Vec3 at, int due) {}

    private final ServerLevel level;
    private final Site site;
    private final List<Spawn> spawns;
    private final List<List<Order>> waves = new ArrayList<>();
    private final Random random;
    /** Every enemy's health is multiplied by this. */
    private final double health;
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

    private Battle(ServerLevel level, Site site, List<Spawn> spawns, double difficulty, long seed) {
        this.level = level;
        this.site = site;
        this.spawns = spawns;
        this.random = new Random(seed);
        this.health = Economy.health(difficulty);
        Vec3 sum = Vec3.ZERO;
        for (Spawn spawn : spawns) sum = sum.add(spawn.pos());
        this.centre = site.world(sum.scale(1.0 / Math.max(1, spawns.size())));
    }

    /**
     * @param party      how many players are in it; each one after the first adds 60%
     * @param difficulty the run's, from 1 up: more enemies, and tougher ones
     */
    public static Battle of(ServerLevel level, Site site, Site.Fight fight, int party, double difficulty, long seed) {
        Battle battle = new Battle(level, site, fight.spawns(), difficulty, seed);
        double budget = fight.budget() * (1 + 0.6 * (party - 1)) * difficulty;
        double share = 0;
        for (int i = 1; i <= fight.waves(); i++) share += 1 + 0.35 * i;
        for (int i = 1; i <= fight.waves(); i++) {
            List<Order> orders = battle.buy(budget * (1 + 0.35 * i) / share);
            if (i == fight.waves() && fight.elite()) orders.add(battle.elite());
            battle.waves.add(orders);
        }
        return battle;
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

    private Order elite() {
        Tag place = has(Tag.GROUND) && (random.nextBoolean() || !has(Tag.FLYING)) ? Tag.GROUND : has(Tag.FLYING) ? Tag.FLYING : Tag.FIXED;
        return new Order(one(EnemyEntities.forSale().stream().filter(e -> e.fromLayer() <= LAYER && e.has(place)).toList()), true);
    }

    private List<Order> buy(double budget) {
        List<Order> out = new ArrayList<>();
        Map<Enemy<?>, Integer> bought = new HashMap<>();
        double left = Math.max(1, budget);
        while (left >= 0.5 && out.size() < MOST_PER_WAVE) {
            double roll = random.nextDouble();
            double most = left;
            List<Enemy<?>> fits = EnemyEntities.forSale().stream().filter(e -> e.fromLayer() <= LAYER && has(marker(e))).toList();
            List<Enemy<?>> strong = fits.stream().filter(e -> !e.has(Tag.FODDER) && e.cost() <= most && bought.getOrDefault(e, 0) < e.perWave()).toList();
            // Those that stand still are walls you fight around. Strong ones stay fewer than fodder.
            List<Enemy<?>> choice = roll < 0.3 ? strong.stream().filter(e -> e.has(Tag.FIXED)).toList() : List.of();
            if (choice.isEmpty() && roll < 0.65) choice = strong.stream().filter(e -> !e.has(Tag.FIXED)).toList();
            if (choice.isEmpty()) choice = fits.stream().filter(e -> e.has(Tag.FODDER)).toList();
            // A room without a marker for fodder takes the cheapest that has one, whatever is left to spend.
            if (choice.isEmpty()) choice = fits.stream().min(Comparator.comparingInt(Enemy::cost)).<List<Enemy<?>>>map(List::of).orElse(List.of(EnemyEntities.SPINNER));
            Enemy<?> enemy = one(choice);
            bought.merge(enemy, 1, Integer::sum);
            out.add(new Order(enemy, false));
            left -= enemy.cost();
        }
        return out;
    }

    /** Any one of them. Asks the dice only when there is a choice. */
    private Enemy<?> one(List<Enemy<?>> from) {
        return from.get(from.size() == 1 ? 0 : random.nextInt(from.size()));
    }

    /** What each wave brings, in order: for tests. */
    public List<List<String>> plan() {
        return waves.stream().map(wave -> wave.stream().map(o -> o.enemy().id().getPath() + (o.elite() ? "*" : "")).toList()).toList();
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
        alive.removeIf(id -> gone(id, fighters));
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
            double off = next[slot]++ / from.size() * 0.9;
            pending.add(new Pending(order, site.world(spawn.pos()).add(off * (random.nextBoolean() ? 1 : -1), 0, off * (random.nextBoolean() ? 1 : -1)),
                    ticks + WARNING + (i++ % 4) * 4));
        }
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
        if (p.order().elite()) makeElite(living);
        if (!level.addFreshEntity(entity)) return;
        alive.add(entity.getUUID());
        lastSeen.put(entity.getUUID(), entity.blockPosition());
        level.playSound(null, BlockPos.containing(p.at()), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 0.7f, p.order().elite() ? 0.5f : 1.3f);
    }

    /** Bigger, tougher, hits harder, and says so. No new model needed. */
    public static void makeElite(LivingEntity entity) {
        var scale = entity.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(1.6);
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.max(60, health.getBaseValue() * 2.5));
        var resist = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (resist != null) resist.setBaseValue(0.6);
        entity.setHealth(entity.getMaxHealth());
        Combat.api().stats(entity).setModifier(ELITE, Stat.DAMAGE, StatSheet.Op.MULTIPLY, 1.5);
        entity.setCustomName(Component.translatable("killclaude.elite", entity.getType().getDescription()));
        entity.setCustomNameVisible(true);
        entity.setGlowingTag(true);
        entity.addTag("kc_elite");
    }

    private boolean gone(UUID id, Collection<ServerPlayer> fighters) {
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
