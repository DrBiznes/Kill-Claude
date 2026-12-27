package com.killclaude.playground.lab;

import com.killclaude.KcIds;
import com.killclaude.director.Battle;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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

    private static Group group = Group.ONE;
    private static boolean elite;
    private static boolean frozen;

    // The fight going on, if any.
    private static final List<LivingEntity> alive = new ArrayList<>();
    private static final Map<String, Double> hurtBy = new TreeMap<>();
    private static long startedAt;
    private static int sent;

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EnemyLab::onServerTick);
        gameBus.addListener((ServerStoppedEvent event) -> {
            forget();
            group = Group.ONE;
            elite = frozen = false;
        });
    }

    // ---- Switches

    public static String groupLabel() {
        return group.label;
    }

    public static void nextGroup(ServerPlayer player) {
        group = Group.values()[(group.ordinal() + 1) % Group.values().length];
    }

    public static boolean isElite() {
        return elite;
    }

    public static void toggleElite(ServerPlayer player) {
        elite = !elite;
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
        List<ArenaSpawner.Group> groups = new ArrayList<>();
        groups.add(new ArenaSpawner.Group(type, group.count));
        if (group.tokens > 0) groups.add(new ArenaSpawner.Group(KcIds.TOKEN, group.tokens));
        // Only the enemy being tested is made elite, not the Tokens round it.
        spawn(player.serverLevel(), groups, elite ? type : null);
    }

    public static void wave(ServerPlayer player, int n) {
        spawn(player.serverLevel(), ArenaSpawner.wave(n), null);
    }

    private static void spawn(ServerLevel level, List<ArenaSpawner.Group> groups, @Nullable ResourceLocation elites) {
        if (alive.isEmpty()) {
            forget();
            startedAt = level.getGameTime();
        }
        int[] left = {elites == null ? 0 : group.count};
        ArenaSpawner.spawn(level, groups, entity -> {
            if (!(entity instanceof LivingEntity living)) return;
            if (left[0]-- > 0) Battle.makeElite(living);
            if (frozen && living instanceof Mob mob) mob.setNoAi(true);
            alive.add(living);
            sent++;
        });
    }

    // ---- The report

    static void playerHurt(@Nullable LivingEntity by, double amount) {
        if (alive.isEmpty()) return;
        hurtBy.merge(by == null ? "something" : by.getType().getDescription().getString(), amount, Double::sum);
    }

    private static void forget() {
        alive.clear();
        hurtBy.clear();
        sent = 0;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (alive.isEmpty()) return;
        ServerLevel level = (ServerLevel) alive.getFirst().level();
        // Taken away by a Clear button, a rebuild or your own death: no report.
        if (alive.stream().anyMatch(e -> e.isRemoved() && e.getRemovalReason() != Entity.RemovalReason.KILLED)) {
            forget();
            return;
        }
        alive.removeIf(e -> e.isRemoved() || e.isDeadOrDying());
        if (!alive.isEmpty()) return;
        double seconds = (level.getGameTime() - startedAt) / 20.0;
        double total = hurtBy.values().stream().mapToDouble(Double::doubleValue).sum();
        String from = hurtBy.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %.1f", e.getKey(), e.getValue())).collect(Collectors.joining(", "));
        String text = String.format(Locale.ROOT, "Fight over: %d enemies in %.1f s. ", sent, seconds)
                + (total == 0 ? "Nothing hit you." : String.format(Locale.ROOT, "You %s %.1f damage (%s).", PlayerSwitches.isSafe() ? "would have taken" : "took", total, from));
        for (ServerPlayer player : level.players()) if (Playground.isPlayground(player.level())) player.sendSystemMessage(Component.literal(text));
        forget();
    }
}
