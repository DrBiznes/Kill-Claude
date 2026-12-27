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
import com.killclaude.net.KcNetwork;
import com.killclaude.net.MovePayload;
import com.killclaude.net.MovesPayload;
import com.killclaude.physics.Push;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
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

/**
 * Server side of the movement upgrades (COMBAT_AND_ITEMS §2.5): who owns which, and the landings.
 * The client predicts the movement itself and reports it ({@link MovePayload}); the server only
 * checks ownership, then deals the Slam and Leap landing damage and plays the effects.
 *
 * Upgrades are run state held in memory. They are dropped when the player leaves a combat zone or
 * logs out, so nothing outlives the run (CLAUDE.md: every inside-run change is undoable).
 * Until the run module exists, only the playground grants them. Server thread only.
 */
public final class MoveServer {
    private MoveServer() {}

    /** Stat modifier source for extra air jumps granted by the playground. */
    private static final ResourceLocation EXTRA_JUMPS = KcIds.id("playground_air_jumps");

    private static final class State {
        final EnumSet<Move> owned = EnumSet.noneOf(Move.class);
        int extraJumps;
        int sentMask = -1;
        int sentJumps = -1;
        int sentTails;
        boolean slamming;
        double slamStartY;
        int slamStartTick;
        boolean leaping;
        int leapStartTick;
        int leapReadyAt;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static int now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    // ---- Public API (run module later; the playground now) ----------------------------------

    public static boolean has(ServerPlayer player, Move move) {
        State s = STATES.get(player.getUUID());
        return s != null && s.owned.contains(move);
    }

    /** Grants a move with the title card naming it and its input. */
    public static void grant(ServerPlayer player, Move move) {
        if (!CombatZones.isCombatZone(player)) return;
        if (state(player).owned.add(move)) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("killclaude.move." + move.id())));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.move." + move.id() + ".input")));
        }
        sync(player, state(player));
    }

    public static void revoke(ServerPlayer player, Move move) {
        State s = STATES.get(player.getUUID());
        if (s != null && s.owned.remove(move)) sync(player, s);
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

    /** Takes every upgrade away and undoes the playground's extra jumps. */
    public static void forget(ServerPlayer player) {
        State s = STATES.remove(player.getUUID());
        if (s != null && s.extraJumps > 0) Combat.api().stats(player).removeModifiers(EXTRA_JUMPS);
        if (s != null) KcNetwork.sendToPlayer(player, new MovesPayload(0, airJumps(player), 0));
    }

    static void onRespawn(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        s.slamming = false;
        s.leaping = false;
        s.sentMask = -1;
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
        for (Move move : s.owned) mask |= move.bit();
        int jumps = airJumps(player);
        // The double jump's momentum runs on the player's own client, so it has to know the count.
        int tails = ItemServer.count(player, Passive.TAIL_CALL);
        if (mask == s.sentMask && jumps == s.sentJumps && tails == s.sentTails) return;
        s.sentMask = mask;
        s.sentJumps = jumps;
        s.sentTails = tails;
        KcNetwork.sendToPlayer(player, new MovesPayload(mask, jumps, tails));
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
        if (s == null || !s.owned.contains(payload.move())) return;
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
                s.leapReadyAt = now + Tuning.LEAP_COOLDOWN;
                s.leaping = true;
                s.leapStartTick = now;
                KitFx.particlesExcept(level, player, KitFx.TEAL_SMALL, player.position(), 8, 0.25, 0);
                KitFx.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.4f, 1.2f);
            }
            case WALL_KICK -> {
                KitServer.refillAirJumps(player);
                KitFx.particlesExcept(level, player, KitFx.TEAL_SMALL, player.position().add(0, 0.8, 0), 6, 0.2, 0);
                KitFx.sound(player, SoundEvents.STONE_STEP, 0.8f, 1.4f);
            }
        }
    }

    /** Every server tick, for every player. */
    static void tick(ServerPlayer player) {
        if (!CombatZones.isCombatZone(player)) {
            if (STATES.containsKey(player.getUUID())) forget(player);
            return;
        }
        State s = STATES.get(player.getUUID());
        if (s == null && ItemServer.count(player, Passive.TAIL_CALL) > 0) s = state(player);
        if (s == null) return;
        sync(player, s);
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
        double damage = Tuning.SLAM_DAMAGE_BASE + h * Tuning.SLAM_DAMAGE_PER_BLOCK;
        Push.blast(player.serverLevel(), player.position().add(0, 0.3, 0), radius, LooseHits.SLAM, player);
        shockwave(player, KcIds.ATK_SLAM, radius, damage, Tuning.SLAM_KNOCKBACK);
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position();
        ring(level, pos, radius);
        KitFx.particles(level, ParticleTypes.EXPLOSION, pos.add(0, 0.2, 0), 1, 0, 0);
        KitFx.sound(level, pos, h >= 6 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1.0f, 1.0f);
        SLAMS.forEach(listener -> listener.accept(player));
    }

    private static void leapLand(ServerPlayer player) {
        shockwave(player, KcIds.ATK_LEAP, Tuning.LEAP_RADIUS, Tuning.LEAP_DAMAGE, Tuning.LEAP_KNOCKBACK);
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
