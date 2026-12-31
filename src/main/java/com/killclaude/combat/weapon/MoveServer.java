package com.killclaude.combat.weapon;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Move;
import com.killclaude.combat.Move.Tuning;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.items.ProcFeed;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.MovePayload;
import com.killclaude.net.MovesPayload;
import com.killclaude.physics.Push;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server side of the moves that come from items (COMBAT_AND_ITEMS §2.5): who has which, and the landings.
 * The client predicts the movement itself and reports it ({@link MovePayload}); the server only
 * checks that they have it, then deals the Slam and Leap landing damage and plays the effects.
 *
 * A move is there while its item is carried ({@link Passive#of(Move)}) or while a branch lends it
 * ({@link #lend}). Both are looked up again every tick, so there is nothing to save and nothing to take
 * back: a pack or a place that changes is enough. Server thread only.
 */
public final class MoveServer {
    private MoveServer() {}

    /** Stat modifier source for extra air jumps granted by the playground. */
    private static final ResourceLocation EXTRA_JUMPS = KcIds.id("playground_air_jumps");
    /** What somebody already carries as they come in, or gets back with a saved pack, is not news. */
    private static final int SETTLE_TICKS = 20;

    private static final class State {
        final int since;
        /** Taken back by itself: {@link #lend} is called with the place a player is in. */
        Set<Move> lent = Set.of();
        /** Whose title card they have seen since they came in. */
        final EnumSet<Move> shown = EnumSet.noneOf(Move.class);
        int extraJumps;
        @Nullable MovesPayload sent;
        boolean slamming;
        double slamStartY;
        int slamStartTick;
        boolean leaping;
        int leapStartTick;
        int leapReadyAt;
        /** Until when a Wall Kick makes them hit harder; 0 if it doesn't. */
        int kickedUntil;

        State(int since) {
            this.since = since;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State(now(player)));
    }

    private static int now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    // ---- Who has what -------------------------------------------------------------------------

    public static boolean has(ServerPlayer player, Move move) {
        return ItemServer.count(player, Passive.of(move)) > 0 || isLent(player, move);
    }

    public static boolean isLent(ServerPlayer player, Move move) {
        State s = STATES.get(player.getUUID());
        return s != null && s.lent.contains(move);
    }

    /** What their copies are worth. A lent move is worth one, and never adds to those they carry. */
    private static double strength(ServerPlayer player, Move move) {
        Passive item = Passive.of(move);
        return item.strength(Math.max(1, ItemServer.count(player, item)));
    }

    /**
     * What the place this player is in lends them, and nothing else: whatever it lent before and doesn't now goes back. A run
     * calls this all the time ({@code Site.lend}), so leaving a branch in any way ends it.
     */
    public static void lend(ServerPlayer player, Set<Move> moves) {
        State s = STATES.get(player.getUUID());
        if (moves.equals(s == null ? Set.of() : s.lent)) return;
        if (!CombatZones.isCombatZone(player)) return;
        if (s == null) s = state(player);
        Set<Move> before = s.lent;
        s.lent = Set.copyOf(moves);
        for (Move move : Move.values()) {
            if (ItemServer.count(player, Passive.of(move)) > 0) continue;
            if (s.lent.contains(move) && !before.contains(move)) {
                s.shown.add(move);
                card(player, move, Component.translatable("killclaude.move.lent", name(move)));
            } else if (before.contains(move) && !s.lent.contains(move)) {
                // The next one they find is news again.
                s.shown.remove(move);
                player.displayClientMessage(Component.translatable("killclaude.move.back", name(move)), true);
            }
        }
        sync(player, s);
    }

    private static Component name(Move move) {
        return Component.translatable("killclaude.move." + move.id());
    }

    /** Names a move and its input. */
    private static void card(ServerPlayer player, Move move, Component title) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.move." + move.id() + ".input", Component.keybind("key.jump"), Component.keybind("key.sneak"))));
    }

    /** A move they have just picked up shows its card, once. */
    private static void introduce(ServerPlayer player, State s) {
        boolean settling = now(player) - s.since < SETTLE_TICKS;
        for (Move move : Move.values()) {
            if (ItemServer.count(player, Passive.of(move)) > 0 && s.shown.add(move) && !settling) card(player, move, name(move));
        }
    }

    /** Air jumps on top of Double Jump's one, from the playground. 0 removes them. */
    public static void setExtraAirJumps(ServerPlayer player, int extra) {
        if (!CombatZones.isCombatZone(player)) return;
        State s = state(player);
        s.extraJumps = Math.max(0, extra);
        StatSheet stats = Combat.api().stats(player);
        if (s.extraJumps == 0) {
            stats.removeModifiers(EXTRA_JUMPS);
        } else {
            stats.setModifier(EXTRA_JUMPS, Stat.AIR_JUMPS, StatSheet.Op.ADD, s.extraJumps);
        }
        sync(player, s);
    }

    /** Hanging on a Hookshot grip gives the air jumps back, as landing does. The client refills its own. */
    public static void refillAirJumps(ServerPlayer player) {
        KitServer.refillAirJumps(player);
    }

    public static int extraAirJumps(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : s.extraJumps;
    }

    /** Takes back what was lent and what a kick gave, and undoes the playground's extra jumps. Items are the inventory's business. */
    public static void forget(ServerPlayer player) {
        State s = STATES.remove(player.getUUID());
        if (s == null) return;
        if (s.extraJumps > 0) Combat.api().stats(player).removeModifiers(EXTRA_JUMPS);
        if (s.kickedUntil > 0) Combat.api().stats(player).removeModifiers(Passive.BOUNCE_BUFFER.source);
        KcNetwork.sendToPlayer(player, new MovesPayload(0, airJumps(player), 0, Tuning.LEAP_COOLDOWN));
    }

    static void onRespawn(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        s.slamming = false;
        s.leaping = false;
        s.sent = null;
        if (s.extraJumps > 0) setExtraAirJumps(player, s.extraJumps);
    }

    static void clear() {
        STATES.clear();
    }

    private static int airJumps(ServerPlayer player) {
        return (int) Math.floor(Combat.api().stats(player).get(Stat.AIR_JUMPS) + 1.0e-6);
    }

    private static void sync(ServerPlayer player, State s) {
        int mask = 0;
        for (Move move : Move.values()) if (has(player, move)) mask |= move.bit();
        // The double jump's momentum and the Leap's cooldown run on the player's own client, so it has to know the counts.
        MovesPayload now = new MovesPayload(mask, airJumps(player), ItemServer.count(player, Passive.TAIL_CALL),
                Tuning.leapCooldown(ItemServer.count(player, Passive.SKIP_CONNECTION)));
        if (now.equals(s.sent)) return;
        s.sent = now;
        KcNetwork.sendToPlayer(player, now);
    }

    private static final java.util.List<java.util.function.Consumer<ServerPlayer>> SLAMS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Told whenever a Slam lands, with the player where they came down. Listen once, when the mod loads. */
    public static void onSlam(java.util.function.Consumer<ServerPlayer> listener) {
        SLAMS.add(listener);
    }

    // ---- Input and landings -----------------------------------------------------------------

    static void onMove(MovePayload payload, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !CombatZones.isCombatZone(player)) return;
        State s = STATES.get(player.getUUID());
        if (s == null || !has(player, payload.move())) return;
        int now = now(player);
        ServerLevel level = player.serverLevel();
        player.resetFallDistance();
        switch (payload.move()) {
            case SLAM -> {
                s.slamming = true;
                s.slamStartY = player.getY();
                s.slamStartTick = now;
                s.leaping = false;
                KitFx.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.5f, 0.6f);
            }
            case LEAP -> {
                if (now < s.leapReadyAt) return;
                s.leapReadyAt = now + Tuning.leapCooldown(ItemServer.count(player, Passive.SKIP_CONNECTION));
                s.leaping = true;
                s.leapStartTick = now;
                KitFx.particlesExcept(level, player, KitFx.TEAL_SMALL, player.position(), 8, 0.25, 0);
                KitFx.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.4f, 1.2f);
                ProcFeed.show(player, Passive.SKIP_CONNECTION);
                ItemFx.spot(player, Passive.SKIP_CONNECTION);
            }
            case WALL_KICK -> {
                KitServer.refillAirJumps(player);
                s.kickedUntil = now + Tuning.WALL_KICK_DAMAGE_TICKS;
                Combat.api().stats(player).setModifier(Passive.BOUNCE_BUFFER.source, Stat.DAMAGE, StatSheet.Op.ADD, strength(player, Move.WALL_KICK) * Tuning.WALL_KICK_DAMAGE);
                KitFx.particlesExcept(level, player, KitFx.TEAL_SMALL, player.position().add(0, 0.8, 0), 6, 0.2, 0);
                KitFx.sound(player, SoundEvents.STONE_STEP, 0.8f, 1.4f);
                ProcFeed.show(player, Passive.BOUNCE_BUFFER);
                ItemFx.spot(player, Passive.BOUNCE_BUFFER);
            }
        }
    }

    /** Every server tick, for every player. */
    static void tick(ServerPlayer player) {
        if (!CombatZones.isCombatZone(player)) {
            if (STATES.containsKey(player.getUUID())) forget(player);
            return;
        }
        State s = state(player);
        introduce(player, s);
        sync(player, s);
        if (s.kickedUntil > 0 && now(player) >= s.kickedUntil) {
            s.kickedUntil = 0;
            Combat.api().stats(player).removeModifiers(Passive.BOUNCE_BUFFER.source);
        }
        if (!player.isAlive()) {
            s.slamming = false;
            s.leaping = false;
            return;
        }
        int now = now(player);
        if (s.slamming) player.resetFallDistance();
        if (player.onGround()) land(player, s, now);
        if (now - s.slamStartTick > 200) s.slamming = false;
        if (now - s.leapStartTick > 100) s.leaping = false;
    }

    /** The landing can fall between two ticks (land and jump again); the fall event catches those. */
    static void onLanded(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s != null && player.isAlive()) land(player, s, now(player));
    }

    private static void land(ServerPlayer player, State s, int now) {
        if (s.slamming && now - s.slamStartTick >= 1) {
            s.slamming = false;
            slamLand(player, Math.max(0, s.slamStartY - player.getY()));
        }
        if (s.leaping && now - s.leapStartTick >= 3) {
            s.leaping = false;
            leapLand(player);
        }
    }

    private static void slamLand(ServerPlayer player, double height) {
        double h = Math.min(height, Tuning.SLAM_FULL_HEIGHT);
        double radius = Tuning.SLAM_RADIUS_BASE + h * Tuning.SLAM_RADIUS_PER_BLOCK;
        double damage = (Tuning.SLAM_DAMAGE_BASE + h * Tuning.SLAM_DAMAGE_PER_BLOCK) * strength(player, Move.SLAM);
        Push.blast(player.serverLevel(), player.position().add(0, 0.3, 0), radius, LooseHits.SLAM, player);
        shockwave(player, KcIds.ATK_SLAM, radius, damage, Tuning.SLAM_KNOCKBACK);
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position();
        ring(level, pos, radius);
        KitFx.particles(level, ParticleTypes.EXPLOSION, pos.add(0, 0.2, 0), 1, 0, 0);
        KitFx.sound(level, pos, h >= 6 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1.0f, 1.0f);
        ProcFeed.show(player, Passive.DROP_TABLE);
        ItemFx.spot(player, Passive.DROP_TABLE);
        ItemFx.dust(level, pos, radius, 1);
        SLAMS.forEach(listener -> listener.accept(player));
    }

    private static void leapLand(ServerPlayer player) {
        shockwave(player, KcIds.ATK_LEAP, Tuning.LEAP_RADIUS, Tuning.LEAP_DAMAGE * strength(player, Move.LEAP), Tuning.LEAP_KNOCKBACK);
        ServerLevel level = player.serverLevel();
        ring(level, player.position(), Tuning.LEAP_RADIUS);
        KitFx.sound(level, player.position(), SoundEvents.MACE_SMASH_GROUND, 0.6f, 1.3f);
    }

    private static void shockwave(ServerPlayer player, ResourceLocation attack, double radius, double damage, double knockback) {
        Vec3 centre = player.position();
        AABB box = new AABB(centre, centre).inflate(radius, 1.5, radius);
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof KcEnemy && e.isAlive())) {
            Vec3 away = target.position().subtract(centre).multiply(1, 0, 1);
            if (away.horizontalDistance() > radius) continue;
            Vec3 dir = away.lengthSqr() < 1.0e-4 ? Vec3.ZERO : away.normalize();
            Combat.api().damage(DamageEvent.of(player, target, attack, DamageEvent.Kind.AREA, damage)
                    .knockback(new Vec3(dir.x * knockback, 0.3, dir.z * knockback)));
        }
    }

    private static void ring(ServerLevel level, Vec3 centre, double radius) {
        int points = Math.max(8, (int) Math.round(radius * 6));
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            KitFx.particles(level, KitFx.TEAL_BIG, centre.add(Math.cos(a) * radius, 0.15, Math.sin(a) * radius), 1, 0, 0);
        }
    }
}
