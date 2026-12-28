package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** What a full screen costs: three other players and twelve enemies, apart and together ({@code client/dev/CrowdProbe} measures). */
public final class CrowdScript {
    private CrowdScript() {}

    /** What is on screen now, or null: nothing is measured. */
    public static volatile String phase;
    /** Whether the client shows three more players. */
    public static volatile boolean players;

    private static final double X = 28.5, Z = -7.5;
    private static final int SETTLE = 60, MEASURE = 240;
    private static final List<Entity> ENEMIES = new ArrayList<>();

    static void crowd(Map<String, PlacedButton> buttons) {
        view(60, X, Playground.STAND_Y, Z, 0, 5, false);
        phase("nobody", false, false);
        phase("three players", true, false);
        phase("twelve enemies", false, true);
        phase("players and enemies", true, true);
        then(5, player -> clear());
    }

    private static void phase(String name, boolean withPlayers, boolean withEnemies) {
        then(SETTLE, player -> {
            players = withPlayers;
            clear();
            if (withEnemies) spawn(player);
        });
        then(MEASURE, player -> {
            phase = name;
            KillClaude.LOGGER.info("[crowd] {}: {} enemies stand there", name, ENEMIES.stream().filter(Entity::isAlive).count());
        });
        then(5, player -> phase = null);
    }

    private static void clear() {
        ENEMIES.forEach(Entity::discard);
        ENEMIES.clear();
    }

    private static void spawn(ServerPlayer player) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (ENEMIES.size() == 12) return;
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(KillClaude.MODID) || type.getWidth() > 1.5f) continue;
            for (int i = 0; i < 2; i++) {
                if (!(type.create(player.serverLevel()) instanceof KcEnemyEntity enemy)) break;
                int n = ENEMIES.size();
                enemy.moveTo(X - 5 + n % 6 * 2, Playground.STAND_Y, Z + 8 + n / 6 * 3, 180, 0);
                enemy.setNoAi(true);
                player.serverLevel().addFreshEntity(enemy);
                ENEMIES.add(enemy);
            }
        }
    }
}
