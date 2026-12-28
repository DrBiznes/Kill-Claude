package com.killclaude.playground.lab;

import com.killclaude.KcIds;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Cast;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.mod.Modifier;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.ArenaLayout;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Spawns enemies in the playground's arena the way its switches say, and reports each fight when it is over: how long
 * it took and what hurt you, so that two versions of an enemy can be compared.
 */
public final class EnemyLab {
    private EnemyLab() {}

    /** How many of an enemy one press sends. The last is the crowd test in docs/ENEMIES.md §1. */
    public enum Group {
        ONE("1", 1, 0), THREE("3", 3, 0), SIX("6", 6, 0), CROWD("3 + 10 Tokens", 3, 10);

        final String label;
        final int count, tokens;

        Group(String label, int count, int tokens) {
            this.label = label;
            this.count = count;
            this.tokens = tokens;
        }
    }

    /** How big a mixed fight is, as the threat a room of a level is given. */
    public enum Size {
        SMALL("small", 8, 2), MIDDLE("middle", 16, 2), BIG("big", 28, 3);

        final String label;
        final int budget, waves;

        Size(String label, int budget, int waves) {
            this.label = label;
            this.budget = budget;
            this.waves = waves;
        }
    }

    /** Whose enemies a mixed fight draws from. */
    private static Cast.Home home = Cast.HOMES.getFirst();
    private static @Nullable Cast cast;

    private static Group group = Group.ONE;
    private static Size size = Size.MIDDLE;
    private static boolean elite;
    private static @Nullable Modifier modifier;
    private static boolean frozen;

    // The fight going on, if any.
    private static final List<LivingEntity> alive = new ArrayList<>();
    private static final Map<String, Double> hurtBy = new TreeMap<>();
    private static long startedAt;
    private static int sent;
    /** A mixed fight, while it goes on. */
    private static @Nullable Battle battle;

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EnemyLab::onServerTick);
        gameBus.addListener((ServerStoppedEvent event) -> {
            forget();
            group = Group.ONE;
            size = Size.MIDDLE;
            home = Cast.HOMES.getFirst();
            cast = null;
            elite = frozen = false;
            modifier = null;
        });
    }

    // ---- Switches

    public static String groupLabel() {
        return group.label;
    }

    public static void nextGroup(ServerPlayer player) {
        group = Group.values()[(group.ordinal() + 1) % Group.values().length];
    }

    public static String sizeLabel() {
        return size.label;
    }

    public static void nextSize(ServerPlayer player) {
        size = Size.values()[(size.ordinal() + 1) % Size.values().length];
    }

    public static String worldLabel() {
        return home.world().replace('_', ' ');
    }

    public static void nextWorld(ServerPlayer player) {
        home = Cast.HOMES.get((Cast.HOMES.indexOf(home) + 1) % Cast.HOMES.size());
        cast = null;
    }

    public static boolean isElite() {
        return elite;
    }

    public static void toggleElite(ServerPlayer player) {
        elite = !elite;
        if (elite) modifier = null;
    }

    public static String modifierLabel() {
        return modifier == null ? "none" : modifier.id();
    }

    /** Goes round all of them. An enemy is elite or has one of these, never both. */
    public static void nextModifier(ServerPlayer player) {
        List<Modifier> all = List.copyOf(Modifiers.all());
        int next = modifier == null ? 0 : all.indexOf(modifier) + 1;
        modifier = next < all.size() ? all.get(next) : null;
        if (modifier != null) elite = false;
    }

    public static boolean isFrozen() {
        return frozen;
    }

    /** Stops every enemy where it is, or lets them go on. */
    public static void toggleFrozen(ServerPlayer player) {
        frozen = !frozen;
        for (Entity entity : player.serverLevel().getAllEntities()) {
            if (entity instanceof KcEnemy && entity instanceof Mob mob && !PlaygroundEntities.isFixture(entity)) mob.setNoAi(frozen);
        }
    }

    // ---- Spawning

    /** One press of an enemy's button. */
    public static void spawn(ServerPlayer player, ResourceLocation type) {
        Playground.fight(player);
        List<ArenaSpawner.Group> groups = new ArrayList<>();
        groups.add(new ArenaSpawner.Group(type, group.count));
        if (group.tokens > 0) groups.add(new ArenaSpawner.Group(KcIds.TOKEN, group.tokens));
        // Only the enemy being tested is made elite, not the Tokens round it.
        spawn(player.serverLevel(), groups, elite || modifier != null ? type : null);
    }

    public static void wave(ServerPlayer player, int n) {
        Playground.fight(player);
        spawn(player.serverLevel(), ArenaSpawner.wave(n), null);
    }

    /** A fight as a room of a level would have it: the same shopping, another mix each time. */
    public static void mixed(ServerPlayer player) {
        Playground.fight(player);
        clear(player);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < ArenaLayout.SPAWN_RING_SLOTS; i++) {
            Vec3 at = ArenaLayout.ringSlot(ArenaLayout.SPAWN_RING_RADIUS, i, 0);
            spawns.add(new Site.Spawn(i % 2 == 0 ? at : at.add(0, 3, 0), i == 4 || i == 12 ? Site.Mode.TURRET : i % 2 == 0 ? Site.Mode.GROUND : Site.Mode.AIR));
        }
        Site.Fight fight = new Site.Fight("mixed", new AABB(0, 0, 0, 1, 1, 1), List.of(), List.of(), spawns, size.budget, size.waves, false, null, null);
        ServerLevel level = player.serverLevel();
        int here = (int) level.players().stream().filter(p -> !p.isSpectator()).count();
        if (cast == null) cast = Cast.everyone(home);
        battle = Battle.of(level, new Site("enemy_lab", BlockPos.ZERO, 1), fight, Math.max(1, here), 1, cast, level.random.nextLong());
        startedAt = level.getGameTime();
        for (int i = 0; i < battle.plan().size(); i++) {
            Map<String, Long> kinds = battle.plan().get(i).stream().collect(Collectors.groupingBy(id -> id, TreeMap::new, Collectors.counting()));
            String wave = kinds.entrySet().stream().map(e -> e.getValue() + " x " + Component.translatable("entity.killclaude." + e.getKey()).getString()).collect(Collectors.joining(", "));
            player.sendSystemMessage(Component.literal("Wave " + (i + 1) + ": " + wave));
        }
    }

    /** Every enemy in the arena, and the fight they belong to. */
    public static void clear(ServerPlayer player) {
        forget();
        ArenaSpawner.clear(player.serverLevel());
    }

    private static void spawn(ServerLevel level, List<ArenaSpawner.Group> groups, @Nullable ResourceLocation elites) {
        if (alive.isEmpty() && battle == null) {
            forget();
            startedAt = level.getGameTime();
        }
        int[] left = {elites == null ? 0 : group.count};
        ArenaSpawner.spawn(level, groups, entity -> {
            if (!(entity instanceof LivingEntity living)) return;
            if (left[0]-- > 0) {
                Enemy<?> entry = EnemyEntities.of(living.getType());
                if (modifier == null) Modifiers.makeElite(living);
                else if (living instanceof KcEnemyEntity enemy && (entry == null || !entry.has(Tag.NO_MODIFIER))) Modifiers.put(enemy, modifier);
            }
            if (frozen && living instanceof Mob mob) mob.setNoAi(true);
            alive.add(living);
            sent++;
        });
    }

    // ---- The report

    static void playerHurt(@Nullable LivingEntity by, double amount) {
        if (alive.isEmpty() && battle == null) return;
        hurtBy.merge(by == null ? "something" : by.getType().getDescription().getString(), amount, Double::sum);
    }

    private static void forget() {
        alive.clear();
        hurtBy.clear();
        sent = 0;
        if (battle != null) battle.end();
        battle = null;
    }

    /** @return whether a mixed fight still has something to send */
    private static boolean tickMixed(ServerLevel level) {
        if (battle == null) return false;
        boolean over = battle.tick(level.players().stream().filter(p -> !p.isSpectator()).toList(), 0);
        for (java.util.UUID id : battle.enemies()) {
            if (!(level.getEntity(id) instanceof LivingEntity enemy) || alive.contains(enemy)) continue;
            if (frozen && enemy instanceof Mob mob) mob.setNoAi(true);
            alive.add(enemy);
            sent++;
        }
        return !over;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(KcIds.PLAYGROUND);
        if (level == null || alive.isEmpty() && battle == null) return;
        // Taken away by a Clear button, a rebuild or your own death: no report.
        if (alive.stream().anyMatch(e -> e.isRemoved() && e.getRemovalReason() != Entity.RemovalReason.KILLED)) {
            forget();
            return;
        }
        List<LivingEntity> heirs = new ArrayList<>();
        for (LivingEntity e : alive) if (e.isDeadOrDying() && e instanceof KcEnemyEntity enemy) heirs.addAll(enemy.heirs());
        alive.removeIf(e -> e.isRemoved() || e.isDeadOrDying());
        for (LivingEntity heir : heirs) if (!alive.contains(heir)) alive.add(heir);
        if (tickMixed(level) || !alive.isEmpty()) return;
        double seconds = (level.getGameTime() - startedAt) / 20.0;
        double total = hurtBy.values().stream().mapToDouble(Double::doubleValue).sum();
        String from = hurtBy.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %.1f", e.getKey(), e.getValue())).collect(Collectors.joining(", "));
        // Hits on everybody are counted together.
        boolean several = level.players().stream().filter(p -> !p.isSpectator()).count() > 1;
        String text = String.format(Locale.ROOT, "Fight over: %d enemies in %.1f s. ", sent, seconds)
                + (total == 0 ? several ? "Nothing hit any of you." : "Nothing hit you." : String.format(Locale.ROOT, "%s %s %.1f damage (%s).", several ? "Together you" : "You", PlayerSwitches.isSafe() ? "would have taken" : "took", total, from));
        for (ServerPlayer player : level.players()) if (Playground.isPlayground(player.level())) player.sendSystemMessage(Component.literal(text));
        forget();
    }
}
