package com.killclaude.rooms.content.sandbox.built.toy_boat;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The powder kegs of The Toy Boat's hold (docs/layers/sandbox/BRANCHES.md §2). One drops out of each hatch with its fuse lit, and
 * it burns twice as long as TNT's: time to tip the deck and roll it into the gutter, where it does nothing, or under the
 * Tokens, whom it hurts more than you. One that went off or overboard comes out of its hatch again. Fuses burn only while the
 * hold's fight is on.
 */
final class BoatKegs {
    static final String BODY = "boat_barrel_";
    static final int[] HATCHES = {73, 78, 83};
    /** Ticks each one burns: never all three at once. */
    private static final int[] FUSE = {160, 190, 220};
    private static final double REACH = 3.5, PLAYER_HURT = 6, ENEMY_HURT = 24, ENEMY_SHARE = 0.4;
    private static final DustParticleOptions WARN = new DustParticleOptions(new org.joml.Vector3f(1f, 0.15f, 0.1f), 1.2f);

    private final LiveSite live;
    private final int[] lit = new int[HATCHES.length];

    BoatKegs(LiveSite live) {
        this.live = live;
    }

    /** Once a tick, while somebody is on the boat. */
    void tick() {
        boolean fight = live.fighting(ToyBoat.HOLD);
        for (int k = 0; k < lit.length; k++) {
            UUID id = live.bodyId(BODY + k);
            Vec3 at = id == null ? null : SableBridge.position(live.level, id);
            // Still in its hatch, or nobody to fight: no fuse.
            if (!fight || at == null || at.y - live.site.origin.getY() > ToyBoat.BELOW + 3.5) {
                lit[k] = 0;
                continue;
            }
            int left = FUSE[k] - ++lit[k];
            if (lit[k] == 1) live.level.playSound(null, at.x, at.y, at.z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1f, 1f);
            if (lit[k] % 3 == 0) {
                live.level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.6, at.z, 1, 0.05, 0.05, 0.05, 0.01);
                live.level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.55, at.z, 1, 0.03, 0.02, 0.03, 0.005);
            }
            // It ticks faster as it runs out, and the last second and a half shows how far it will reach.
            if (lit[k] % (left > 80 ? 20 : left > 30 ? 8 : 3) == 0) live.level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 1.2f, left > 30 ? 1.2f : 1.8f);
            if (left <= 30 && left % 4 == 0) {
                for (int i = 0; i < 20; i++) {
                    double turn = i * Math.PI / 10;
                    live.level.sendParticles(WARN, at.x + Math.cos(turn) * REACH, at.y - 0.2, at.z + Math.sin(turn) * REACH, 1, 0, 0, 0, 0);
                }
            }
            if (left <= 0) {
                lit[k] = 0;
                burst(at);
                live.resetBodies(BODY + k);
            }
        }
    }

    private void burst(Vec3 at) {
        live.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        live.level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2f, 1f);
        for (LivingEntity near : live.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, REACH * 2, REACH * 2, REACH * 2), LivingEntity::isAlive)) {
            Vec3 to = near.getBoundingBox().getCenter().subtract(at);
            if (to.length() > REACH || near.isSpectator() || near instanceof BossEntity) continue;
            double amount = near instanceof ServerPlayer ? PLAYER_HURT : near instanceof KcEnemy ? Math.max(ENEMY_HURT, near.getMaxHealth() * ENEMY_SHARE) : 0;
            if (amount <= 0) continue;
            Vec3 push = to.multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.45, 0);
            Combat.api().damage(DamageEvent.of(null, near, PhysicsDamage.SOURCE, DamageEvent.Kind.PHYSICS, amount).noCrit().knockback(push));
        }
    }
}
