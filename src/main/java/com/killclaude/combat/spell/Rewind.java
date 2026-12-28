package com.killclaude.combat.spell;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.combat.CombatZones;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where everybody was in the last few seconds and how healthy, for the Scroll of Undo. It goes back along the way you came,
 * so a door that has closed behind you since stays closed.
 */
final class Rewind {
    private Rewind() {}

    private record Moment(ServerLevel level, Vec3 at, float health) {}

    /** A longer step than this in one tick was no walking. */
    private static final double JUMP = 6;

    /** The newest first. */
    private static final Map<UUID, Deque<Moment>> PAST = new HashMap<>();

    static void init() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) remember(player);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> PAST.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> PAST.clear());
    }

    private static void remember(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !CombatZones.isCombatZone(player)) {
            PAST.remove(player.getUUID());
            return;
        }
        Deque<Moment> past = PAST.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        Moment last = past.peekFirst();
        if (last != null && (last.level != player.level() || last.at.distanceTo(player.position()) > JUMP)) past.clear();
        past.addFirst(new Moment(player.serverLevel(), player.position(), player.getHealth()));
        while (past.size() > SpellTuning.UNDO_TICKS + 1) past.removeLast();
    }

    /** @return false if there is nothing to undo */
    static boolean undo(ServerPlayer player) {
        Deque<Moment> past = PAST.get(player.getUUID());
        if (past == null || past.size() < 2 || past.peekFirst().level != player.level()) return false;
        ServerLevel level = player.serverLevel();
        Vec3 here = player.position(), up = new Vec3(0, player.getBbHeight() * 0.6, 0);
        Moment to = null;
        float health = player.getHealth();
        Vec3 from = here;
        for (Iterator<Moment> back = past.iterator(); back.hasNext();) {
            Moment moment = back.next();
            health = Math.max(health, moment.health);
            if (level.clip(new ClipContext(from.add(up), moment.at.add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) break;
            from = moment.at;
            // Something may stand there by now.
            if (level.noCollision(player, player.getBoundingBox().move(moment.at.subtract(here)).deflate(0.05))) to = moment;
        }
        if (to == null) return false;
        Spells.fx(level, Shape.STREAK, School.LIGHT, player, here.add(up), to.at.add(up), 1, 14);
        Spells.fx(level, Shape.RING, School.LIGHT, player, to.at.add(0, 0.15, 0), Vec3.ZERO, 3, 0);
        player.stopRiding();
        player.teleportTo(level, to.at.x, to.at.y, to.at.z, Set.of(), player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.setHealth(Math.min(player.getMaxHealth(), health));
        player.clearFire();
        KitFx.sound(player, SoundEvents.CHORUS_FRUIT_TELEPORT, 1, 1.4f);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7f);
        // Twice in a row goes on from there.
        past.clear();
        return true;
    }
}
