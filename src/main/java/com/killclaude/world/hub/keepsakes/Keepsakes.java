package com.killclaude.world.hub.keepsakes;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.run.RunEvents;
import java.util.List;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Wires what the hub's buildings show (docs/HUB.md §4c). After the combat core and the unlocks. */
public final class Keepsakes {
    private Keepsakes() {}

    /** What the museum shows once it was met. */
    public static List<Enemy<?>> exhibits() {
        return EnemyEntities.forSale();
    }

    /** What stands on the upper shelves of the trophy house once it was beaten. */
    public static List<Enemy<?>> bosses() {
        return EnemyEntities.all().stream().filter(Enemy::isBoss).<Enemy<?>>map(e -> e).toList();
    }

    public static void init() {
        RunEvents.listen(KeepsakeWatch::told);
        Combat.api().registerTrigger(TriggerType.ON_KILL, KeepsakeWatch::killed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> KeepsakeWatch.tick());
        // Before the profiles are forgotten.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (ServerStoppedEvent event) -> KeepsakeWatch.stopped());
    }
}
