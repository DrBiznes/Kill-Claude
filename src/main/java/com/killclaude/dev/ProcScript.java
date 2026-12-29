package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What you see when items go off (docs/COMBAT_AND_ITEMS.md §3d), for {@link PlaygroundSelfTest}: six enemies that stand still, hit
 * through the real pipeline with one set of items after another, five pictures a second. {@code KC_SELFTEST_ONLY=procs}.
 */
final class ProcScript {
    private ProcScript() {}

    private static final double X = 28.5, Z = -7.5;
    private static final List<LivingEntity> ENEMIES = new ArrayList<>();

    static void procs(Map<String, PlacedButton> buttons) {
        view(40, X, Playground.STAND_Y, Z, 0, 8, false);
        then(5, player -> PlaygroundSelfTest.closeUp = true);
        phase("missiles", 4, 3, 50, Passive.WEBHOOK, 3, Passive.FAN_OUT, 1, Passive.AUTOCOMPLETE, 1, Passive.CHERRY_PICK, 3, Passive.LUCKY_SEED, 5);
        phase("lightning", 4, 4, 50, Passive.CHAIN_OF_THOUGHT, 3, Passive.BROADCAST_STORM, 1, Passive.CHERRY_PICK, 3, Passive.LUCKY_SEED, 5);
        phase("blasts", 4, 6, 40, Passive.BLAST_RADIUS, 1, Passive.STACK_TRACE, 1, Passive.ZERO_SHOT, 1);
        phase("kills", 400, 10, 40, Passive.CASCADING_FAILURE, 1, Passive.BURN_RATE, 1, Passive.ORPHAN_PROCESS, 1, Passive.WARM_CACHE, 1);
        // Hit by one of them, with what makes a hit smaller.
        then(20, player -> {
            give(player, Passive.ROUNDING_RING, 3, Passive.GRACE_PERIOD, 1, Passive.CIRCUIT_BREAKER, 1, Passive.FAILOVER_NECKLACE, 1);
            spawn(player, true);
        });
        for (int i = 0; i < 4; i++) {
            then(25, player -> {
                if (ENEMIES.isEmpty()) return;
                player.setHealth(6);
                Combat.api().damage(DamageEvent.of(ENEMIES.get(2), player, KcIds.id("test"), DamageEvent.Kind.MELEE, 4).hitStop(0));
            });
        }
        then(30, player -> {
            clear(player);
            PlaygroundSelfTest.closeUp = false;
            KillClaude.LOGGER.info("[selftest] PASS procs were shown (look at the pictures)");
        });
    }

    /** Fresh enemies and items, then {@code hits} hits of {@code damage}, one every {@code every} ticks, going round the six. */
    private static void phase(String name, double damage, int every, int hits, Object... items) {
        then(20, player -> {
            give(player, items);
            spawn(player, damage < 100);
            KillClaude.LOGGER.info("[procs] {}", name);
        });
        for (int i = 0; i < hits; i++) {
            int n = i;
            then(every, player -> {
                LivingEntity target = ENEMIES.get(n % ENEMIES.size());
                if (target.isAlive()) Combat.api().damage(DamageEvent.of(player, target, KcIds.id("test"), DamageEvent.Kind.RANGED, damage).hitStop(0));
            });
        }
        then(40, ProcScript::clear);
    }

    private static void give(ServerPlayer player, Object... items) {
        player.getInventory().clearContent();
        for (int i = 0; i < items.length; i += 2) player.getInventory().add(new ItemStack(ItemModule.item((Passive) items[i]), (Integer) items[i + 1]));
    }

    private static void spawn(ServerPlayer player, boolean tough) {
        clear(player);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(KcIds.SPINNER);
        for (int n = 0; n < 6; n++) {
            if (!(type.create(player.serverLevel()) instanceof KcEnemyEntity enemy)) return;
            enemy.moveTo(X - 5 + n * 2, Playground.STAND_Y, Z + 7 + (n % 2) * 2, 180, 0);
            enemy.setNoAi(true);
            if (tough) {
                enemy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                enemy.setHealth(1000);
            }
            player.serverLevel().addFreshEntity(enemy);
            ENEMIES.add(enemy);
        }
    }

    private static void clear(ServerPlayer player) {
        ENEMIES.forEach(LivingEntity::discard);
        ENEMIES.clear();
    }
}
