package com.killclaude.run;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;

/** Fires {@code ON_ROOM_CLEAR}, once per party member, when a room or a field camp is cleared. */
public final class RoomClear {
    private RoomClear() {}

    public static void fire(Collection<ServerPlayer> party) {
        for (ServerPlayer player : party) {
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_ROOM_CLEAR, player, null, null, 1.0, 0));
        }
    }
}
