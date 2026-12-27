package com.killclaude.physics.toys;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What standing stones do: they give way to whoever leans on them, warn while they go over, and crush what is under them. */
final class Pillars {
    private Pillars() {}

    /** What one player leaning adds each tick, for every unit of the stone's mass. Two go faster. */
    private static final double LEAN = 0.15;
    /** Radians: it has begun to go, and it lies. */
    private static final double GOING = 0.16, DOWN = 1.54;
    /** Blocks a second at the point of contact below which it only pushes aside. */
    private static final double CRUSH_SPEED = 3;
    private static final double CRUSH_PER_SPEED = 5, CRUSH_CAP_ENEMY = 40;

    private static final class Pillar {
        final ResourceKey<Level> level;
        final Direction toward;
        final Vec3 edge;
        final int height;
        final Set<UUID> crushed = new HashSet<>();
        boolean going, down;
        /** Ticks it has hardly moved while it was going: something holds it up. */
        int stuck;
        double tilt;

        Pillar(ServerLevel level, Direction toward, Vec3 edge, int height) {
            this.level = level.dimension();
            this.toward = toward;
            this.edge = edge;
            this.height = height;
        }
    }

    private static final Map<UUID, Pillar> PILLARS = new HashMap<>();

    static void add(ServerLevel level, UUID id, Direction toward, Vec3 edge, int height) {
        PILLARS.put(id, new Pillar(level, toward, edge, height));
    }

    static void clear() {
        PILLARS.clear();
    }

    static void tick(ServerLevel level) {
        if (PILLARS.isEmpty()) return;
        PILLARS.entrySet().removeIf(e -> e.getValue().level == level.dimension() && !SableBridge.exists(level, e.getKey()));
        PILLARS.forEach((id, pillar) -> {
            if (pillar.level == level.dimension()) tick(level, id, pillar);
        });
    }

    private static void tick(ServerLevel level, UUID id, Pillar pillar) {
        double tilt = SableBridge.tilt(level, id);
        AABB blocks = SableBridge.blocks(level, id);
        if (blocks == null || tilt >= GOING && !pillar.going && pillar.down) return;
        if (tilt < GOING) {
            pillar.going = pillar.down = false;
            pillar.crushed.clear();
            lean(level, id, pillar, blocks);
            return;
        }
        Vec3 way = Vec3.atLowerCornerOf(pillar.toward.getNormal());
        pillar.stuck = pillar.going && Math.abs(tilt - pillar.tilt) < 0.002 ? pillar.stuck + 1 : 0;
        pillar.tilt = tilt;
        if (tilt > DOWN || pillar.stuck > 10) {
            pillar.going = false;
            pillar.down = true;
            for (int i = 0; i <= pillar.height; i++) {
                Vec3 at = pillar.edge.add(way.scale(i));
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 4, 0.8, 0.1, 0.8, 0.05);
            }
            sound(level, pillar, SoundEvents.ANVIL_LAND, 0.8f, 0.5f);
            sound(level, pillar, SoundEvents.STONE_BREAK, 1.5f, 0.5f);
            return;
        }
        if (!pillar.going) {
            pillar.going = true;
            sound(level, pillar, SoundEvents.GRINDSTONE_USE, 1.2f, 0.5f);
        }
        // Dust where it will lie, as the warning.
        for (int i = 1; i <= pillar.height; i += 2) {
            Vec3 at = pillar.edge.add(way.scale(i));
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.1, at.z, 1, 0.6, 0.05, 0.6, 0.02);
        }
        crush(level, id, pillar, blocks);
    }

    /** Whoever stands against its back and looks at it, pushes. A client doesn't tell the server that it is walking into something. */
    private static void lean(ServerLevel level, UUID id, Pillar pillar, AABB blocks) {
        Vec3 way = Vec3.atLowerCornerOf(pillar.toward.getNormal());
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || player.isShiftKeyDown() || player.distanceToSqr(pillar.edge) > 16) continue;
            Vec3 look = player.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1.0e-4 || look.normalize().dot(way) < 0.5 || player.position().subtract(pillar.edge).dot(way) > -1) continue;
            Vec3 at = SableBridge.toBody(level, id, player.position().add(0, 0.9, 0));
            if (at == null || !blocks.inflate(0.42, 0, 0.42).contains(at)) continue;
            double mass = SableBridge.mass(level, id);
            // High up, where it does something: nobody could tip it from where the hands are.
            Push.at(level, id, pillar.edge.subtract(way.scale(0.5)).add(0, pillar.height * 0.9, 0), way.scale(LEAN * mass), player);
        }
    }

    private static void crush(ServerLevel level, UUID id, Pillar pillar, AABB blocks) {
        SableBridge.Body body = SableBridge.info(level, id);
        if (body == null || !CombatZones.isCombatZone(level)) return;
        ServerPlayer by = PhysicsDamage.creditor(level, id);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, body.box().inflate(1), LivingEntity::isAlive)) {
            if (target.isSpectator() || pillar.crushed.contains(target.getUUID())) continue;
            Vec3 middle = target.getBoundingBox().getCenter();
            Vec3 at = SableBridge.toBody(level, id, middle), speed = SableBridge.velocityAt(level, id, middle);
            // As far as it moves in a tick, so that nobody is passed over between two.
            double reach = target.getBbWidth() / 2 + 0.1 + (speed == null ? 0 : speed.length() / 20);
            if (at == null || speed == null || !blocks.inflate(reach, target.getBbHeight() / 2, reach).contains(at)) continue;
            if (speed.length() < CRUSH_SPEED || speed.y >= 0) continue;
            pillar.crushed.add(target.getUUID());
            double cap = target instanceof ServerPlayer ? PhysicsTuning.DAMAGE_CAP_PLAYER : CRUSH_CAP_ENEMY;
            Vec3 aside = Vec3.atLowerCornerOf(pillar.toward.getClockWise().getNormal());
            aside = aside.scale(middle.subtract(pillar.edge).dot(aside) >= 0 ? 0.6 : -0.6);
            Combat.api().damage(DamageEvent.of(by, target, PhysicsDamage.SOURCE, DamageEvent.Kind.PHYSICS, Math.min(cap, speed.length() * CRUSH_PER_SPEED)).noCrit().knockback(aside));
        }
    }

    private static void sound(ServerLevel level, Pillar pillar, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pillar.edge.x, pillar.edge.y, pillar.edge.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
