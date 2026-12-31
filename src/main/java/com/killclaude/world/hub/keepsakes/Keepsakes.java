package com.killclaude.world.hub.keepsakes;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.run.RunEvents;
import com.killclaude.net.KcNetwork;
import com.killclaude.world.hub.people.People;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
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

    /** What stands on the museum's gallery once it was beaten: every boss a run can meet. */
    public static List<Enemy<?>> bosses() {
        return EnemyEntities.all().stream().filter(e -> e.isBoss() && !e.isParked()).<Enemy<?>>map(e -> e).toList();
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            Curator.register(event.registrar(KcNetwork.VERSION));
            KeeperLog.register(event.registrar(KcNetwork.VERSION));
        });
        People.DESKS.put(Curator.ID, Curator::open);
        People.DESKS.put(KeeperLog.ID, KeeperLog::open);
        People.TALK_FIRST.add(KeeperLog.ID);
        RunEvents.listen(KeepsakeWatch::told);
        Combat.api().registerTrigger(TriggerType.ON_KILL, KeepsakeWatch::killed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> KeepsakeWatch.tick());
        // Before the profiles are forgotten.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (ServerStoppedEvent event) -> KeepsakeWatch.stopped());
    }
}
