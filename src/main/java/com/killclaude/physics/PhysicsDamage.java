package com.killclaude.physics;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Turns a fast body hitting an entity into a capped hit through the combat pipeline (COMBAT §2.7a,
 * kind {@code PHYSICS}). The last player who set the body moving, until three seconds after it has slowed down, is
 * the attacker, so a thrown crate gets stats, crits, triggers and the kill like any other hit.
 *
 * <p>What counts is the body's speed relative to the entity, and only while it is coming at it: a
 * crate moving away, or one an enemy runs into from behind, does nothing. Platforms and hinged bodies do not deal damage here: a moving hazard
 * is authored and telegraphed (COMBAT §1 rule 7), which arrives with the room kit's physics pieces.
 * Memory only. Server thread only.
 */
public final class PhysicsDamage {
    private PhysicsDamage() {}

    public static final ResourceLocation SOURCE = ResourceLocation.fromNamespaceAndPath(KillClaude.MODID, "physics_body");

    private record Credit(UUID player, long until, long safeUntil) {}

    private static final Map<UUID, Credit> CREDITS = new HashMap<>();
    /** Body id xor entity id, to the game time the pair may hit again. */
    private static final Map<Long, Long> REHIT = new HashMap<>();

    /** Records who set a body moving. A launch, a shove, a hit, or walking into it. */
    public static void credit(ServerLevel level, UUID body, ServerPlayer player) {
        long now = level.getGameTime();
        CREDITS.put(body, new Credit(player.getUUID(), now + PhysicsTuning.CREDIT_TICKS, now + PhysicsTuning.LAUNCHER_SAFE_TICKS));
    }

    /** Whoever threw it has nothing to do with it any more: somebody else has taken it. */
    public static void forget(UUID body) {
        CREDITS.remove(body);
    }

    /** Who set this body moving lately and is still here, or null. */
    public static @Nullable ServerPlayer creditor(ServerLevel level, UUID body) {
        Credit credit = CREDITS.get(body);
        return credit == null || credit.until < level.getGameTime() ? null : level.getServer().getPlayerList().getPlayer(credit.player);
    }

    /** Bodies on a roll: they hurt from a slower speed on, and more, because a barrel coming down a slope is seen and heard. */
    private static final java.util.Set<UUID> ROLLING = new java.util.HashSet<>();

    static boolean rolls(UUID body) {
        return ROLLING.contains(body);
    }

    public static void rolling(UUID body, boolean rolls) {
        if (rolls) ROLLING.add(body);
        else ROLLING.remove(body);
    }

    static void clear() {
        ROLLING.clear();
        CREDITS.clear();
        REHIT.clear();
    }

    static void tick(ServerLevel level) {
        if (!CombatZones.isCombatZone(level)) return;
        long now = level.getGameTime();
        if (now % 100 == 0) {
            CREDITS.values().removeIf(credit -> credit.until < now);
            for (Iterator<Long> it = REHIT.values().iterator(); it.hasNext();) {
                if (it.next() < now) it.remove();
            }
        }
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            double least = minSpeed(body);
            if (body.velocity().lengthSqr() < least * least) continue;
            if (body.pinned() || KinematicMover.isPlatform(level, body.id()) || SableBridge.harmless(body.id())) continue;
            Credit credit = CREDITS.get(body.id());
            if (credit != null && credit.until < now) credit = null;
            // Still flying or rolling from that push, however long the ramp.
            if (credit != null) CREDITS.put(body.id(), new Credit(credit.player, now + PhysicsTuning.CREDIT_TICKS, credit.safeUntil));
            // Also where it will be a tick from now: the physics shoves a small enemy ahead of a fast crate before this is asked, and
            // it then stands a hand's breadth clear of the crate's box, pushed along and never hit.
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, body.box().inflate(0.15).expandTowards(body.velocity().scale(0.05)), LivingEntity::isAlive)) {
                if (target.isSpectator() || GrabController.isHolding(target, body.id())) continue;
                if (credit != null && now < credit.safeUntil && target.getUUID().equals(credit.player)) continue;
                if (body.id().equals(SableBridge.bodyUnder(target)) || !com.killclaude.physics.page.Passing.touches(target, body.id())) continue;
                long pair = body.id().getLeastSignificantBits() ^ target.getUUID().getLeastSignificantBits();
                Long again = REHIT.get(pair);
                if (again != null && now < again) continue;
                double amount = amount(body, target);
                if (amount <= 0.0) continue;
                REHIT.put(pair, now + PhysicsTuning.DAMAGE_REHIT_TICKS);
                // A body swung into someone while held is its holder's hit.
                UUID by = credit != null ? credit.player : GrabController.holder(body.id());
                ServerPlayer attacker = by == null ? null : level.getServer().getPlayerList().getPlayer(by);
                if (target instanceof BodyTarget struck && attacker != null) struck.struckBy(body.id(), attacker);
                Vec3 push = ROLLING.contains(body.id()) ? bowled(body) : body.velocity().normalize().scale(PhysicsTuning.DAMAGE_KNOCKBACK);
                // The cap is the rule that a stray crate never one-shots anyone, so no crit on top of it.
                Combat.api().damage(DamageEvent.of(attacker, target, SOURCE, DamageEvent.Kind.PHYSICS, amount).noCrit().knockback(push));
            }
        }
    }

    /** {@code mass x (relative speed - 6) x k}, capped at 6 on players and 20 on enemies; 0 if the body is too slow or moving away. */
    static double amount(SableBridge.Body body, LivingEntity target) {
        // Measured from where the body was a tick ago. By the time the boxes overlap a fast body is beside or past a
        // small target, and the line between their centres no longer says which way it came in.
        Vec3 towards = target.getBoundingBox().getCenter().subtract(body.position().subtract(body.velocity().scale(0.05)));
        if (towards.lengthSqr() < 1.0e-6) return 0.0;
        // The speed that counts is the body's speed relative to the target, as long as it is coming at it at all:
        // a glancing hit from a fast crate still hurts, one that is moving away does not.
        // Only as fast as somebody runs, though: a crate that meets a small enemy squarely shoves it along before this is asked, and
        // by its speed then the two would seem to travel together and the hit would count for nothing.
        Vec3 own = target.getDeltaMovement().scale(20.0);
        if (own.lengthSqr() > PhysicsTuning.DAMAGE_TARGET_SPEED * PhysicsTuning.DAMAGE_TARGET_SPEED) own = own.normalize().scale(PhysicsTuning.DAMAGE_TARGET_SPEED);
        Vec3 relative = body.velocity().subtract(own);
        double speed = relative.length();
        double least = minSpeed(body);
        if (speed <= least || relative.dot(towards) <= 0.0) return 0.0;
        double raw = body.mass() * (speed - least) * (ROLLING.contains(body.id()) ? PhysicsTuning.ROLL_PER_MASS_SPEED : PhysicsTuning.DAMAGE_PER_MASS_SPEED);
        return Math.min(raw, cap(target));
    }

    /** A rolling barrel bowls over whoever is in its way: off their feet, and further the faster it came. Never down into the slope it rolls on. */
    static Vec3 bowled(SableBridge.Body body) {
        Vec3 flat = body.velocity().multiply(1, 0, 1);
        double speed = flat.length();
        if (speed < 1.0e-3) return new Vec3(0, PhysicsTuning.ROLL_KNOCKUP, 0);
        double along = Math.min(PhysicsTuning.ROLL_KNOCKBACK_MOST, PhysicsTuning.ROLL_KNOCKBACK + speed * PhysicsTuning.ROLL_KNOCKBACK_PER_SPEED);
        return flat.scale(along / speed).add(0, PhysicsTuning.ROLL_KNOCKUP, 0);
    }

    private static double minSpeed(SableBridge.Body body) {
        return ROLLING.contains(body.id()) ? PhysicsTuning.ROLL_MIN_SPEED : PhysicsTuning.DAMAGE_MIN_SPEED;
    }

    static double cap(@Nullable LivingEntity target) {
        return target instanceof Player ? PhysicsTuning.DAMAGE_CAP_PLAYER : PhysicsTuning.DAMAGE_CAP_ENEMY;
    }
}
