package com.killclaude.combat.melee.kit;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A weapon held up against what comes: blows from the front pass through {@link Blow} before they land. Whoever raises it must
 * {@link #lower} it on every way out ({@code Special.end}). A burn or a bleed that ticks is no blow. Server thread only.
 */
public final class Guard {
    private Guard() {}

    public interface Blow {
        /** A blow from the front that is about to land. @return the part of it that still does */
        double caught(ServerPlayer player, DamageEvent hit);
    }

    private static final Map<UUID, Blow> UP = new HashMap<>();

    public static void raise(ServerPlayer player, Blow blow) {
        UP.put(player.getUUID(), blow);
    }

    public static void lower(ServerPlayer player) {
        UP.remove(player.getUUID());
    }

    /** At mod construction, once. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> UP.clear());
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            DamageEvent hit = ctx.damage();
            if (hit == null || hit.cancelled || hit.kind == DamageEvent.Kind.STATUS || !(hit.amount > 0) || hit.attacker == null) return;
            if (!(ctx.owner() instanceof ServerPlayer player) || hit.attacker == player) return;
            Blow blow = UP.get(player.getUUID());
            if (blow == null) return;
            var from = (hit.direct != null ? hit.direct : hit.attacker).position().subtract(player.position());
            var look = com.killclaude.combat.weapon.KitTargeting.horizontalLook(player);
            double flat = from.horizontalDistance();
            // Behind the shoulders is behind the blade.
            if (flat > 0.3 && (from.x * look.x + from.z * look.z) / flat < -0.2) return;
            hit.amount *= blow.caught(player, hit);
        });
    }
}
