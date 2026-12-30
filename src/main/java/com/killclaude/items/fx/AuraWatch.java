package com.killclaude.items.fx;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tells clients what lasts on somebody: shock, chills, a freeze, and two of a player's own states. Whoever gets one is watched
 * from then on, and everyone near is told when it changes and every half second while it stays, so that a late comer sees it
 * too and it ends by itself when nothing more is heard. Server thread only.
 */
final class AuraWatch {
    private AuraWatch() {}

    /** The low three bits are the chills, 0 to 5. */
    static final int CHILLS = 7, FROZEN = 8, SHOCK = 16, LOW = 32, HANG = 64;
    /** The wounds, up to 15, above those. */
    static final int BLEEDS_AT = 7, MOST_BLEEDS = 15;
    private static final int AGAIN = 10;
    /** How long a client holds on to what it was told. */
    private static final int HOLD = AGAIN + 6;

    private static final class Watch {
        int flags, sent, wait;
    }

    private static final Map<LivingEntity, Watch> WATCHED = new LinkedHashMap<>();
    /** The states that are not statuses: whoever has one says so. */
    private static final Map<LivingEntity, Integer> OWN = new HashMap<>();

    static void watch(LivingEntity target) {
        if (target.level() instanceof ServerLevel) WATCHED.computeIfAbsent(target, t -> new Watch());
    }

    static void own(LivingEntity target, boolean low, boolean hanging) {
        int flags = (low ? LOW : 0) | (hanging ? HANG : 0);
        if (flags == 0) {
            OWN.remove(target);
        } else {
            OWN.put(target, flags);
            watch(target);
        }
    }

    static void tick() {
        WATCHED.entrySet().removeIf(entry -> {
            LivingEntity target = entry.getKey();
            Watch watch = entry.getValue();
            int flags = 0;
            // Out of the fight their items stop being ticked, so nobody would ever take these back.
            if (target instanceof ServerPlayer player && !CombatZones.isCombatZone(player)) OWN.remove(target);
            if (target.isAlive() && !target.isRemoved()) {
                flags = Statuses.chills(target) | (Statuses.frozen(target) ? FROZEN : 0) | (Statuses.has(target, Status.SHOCK) ? SHOCK : 0)
                        | OWN.getOrDefault(target, 0) | Math.min(MOST_BLEEDS, Statuses.bleeds(target)) << BLEEDS_AT;
            }
            if (flags != watch.sent || flags != 0 && --watch.wait <= 0) {
                watch.sent = flags;
                watch.wait = AGAIN;
                ItemFx.state((ServerLevel) target.level(), target, flags, HOLD);
            }
            if (flags != 0) return false;
            OWN.remove(target);
            return true;
        });
    }

    static void clear() {
        WATCHED.clear();
        OWN.clear();
    }
}
