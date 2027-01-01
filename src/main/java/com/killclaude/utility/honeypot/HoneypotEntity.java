package com.killclaude.utility.honeypot;

import com.killclaude.KcIds;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.utility.UtilityPower;
import com.killclaude.utility.logicbomb.ThrownUtility;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown decoy. Once it has landed, enemies near it hunt it as they would a player ({@link KcEnemyEntity#bait}), bosses not;
 * it soaks up the enemy shots that reach it, and after a while it bursts.
 */
public class HoneypotEntity extends ThrownUtility {
    public static final int LIFE = 20 * 5;
    public static final double LURE_RADIUS = 16, RADIUS = 4.5, DAMAGE = 45, EDGE = 0.5;
    private static final int BAIT_EVERY = 5, BAIT_HOLDS = 12;
    private static final GameProfile PROFILE = new GameProfile(UUID.fromString("5f0d6c3e-8a47-4f55-9b1c-6b0a7e0e4a10"), "Honeypot");

    /** What the enemies take for a player. It is in no world. */
    private @Nullable FakePlayer stand;
    private int age;

    public HoneypotEntity(EntityType<? extends HoneypotEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return com.killclaude.utility.UtilityModule.HONEYPOT.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (level().isClientSide || resting()) return;
        if (hit.getDirection() == Direction.UP) {
            restOn(hit, 0.3);
            KitFx.sound((ServerLevel) level(), position(), SoundEvents.DECORATED_POT_PLACE, 1.0f, 1.0f);
        } else {
            // Off a wall or a ceiling and down.
            setDeltaMovement(getDeltaMovement().multiply(0, 0, 0).add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.08)));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide || resting()) return;
        setDeltaMovement(getDeltaMovement().scale(-0.1));
    }

    @Override
    protected void restTick(ServerLevel level) {
        if (!follow()) {
            setResting(false);
            return;
        }
        if (++age >= LIFE) {
            burst(level);
            return;
        }
        if (stand == null) {
            stand = new FakePlayer(level, PROFILE);
            stand.setOnGround(true);
        }
        // At its foot, where somebody's feet would be.
        stand.setPos(getX(), getY() - 0.3, getZ());
        if (age % BAIT_EVERY == 1) {
            Vec3 eye = position().add(0, 0.8, 0);
            for (KcEnemyEntity enemy : level.getEntitiesOfClass(KcEnemyEntity.class, getBoundingBox().inflate(LURE_RADIUS), KcEnemyEntity::isAlive)) {
                if (enemy.distanceToSqr(this) <= LURE_RADIUS * LURE_RADIUS && clearTo(eye, enemy.getBoundingBox().getCenter())) enemy.bait(stand, BAIT_HOLDS);
            }
        }
        // Shots at it stop in it.
        for (Entity shot : level.getEntities(this, getBoundingBox().inflate(0.9, 1.4, 0.9), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, shot.getX(), shot.getY(), shot.getZ(), 5, 0.1, 0.1, 0.1, 0.05);
            shot.discard();
        }
        show(level);
    }

    /** A ring that says how far it will burst, and a beacon that speeds up towards the end. */
    private void show(ServerLevel level) {
        int beat = age > LIFE - 30 ? 4 : 10;
        if (age % beat != 0) return;
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2 + age * 0.03;
            KitFx.particles(level, KitFx.TEAL_SMALL, position().add(Math.cos(a) * RADIUS, -0.2, Math.sin(a) * RADIUS), 1, 0, 0);
        }
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 2, 0.05, 0.1, 0.05, 0.02);
        KitFx.particles(level, KitFx.TEAL_BIG, position().add(0, 1.1, 0), 3, 0.1, 0);
        KitFx.sound(level, position(), SoundEvents.NOTE_BLOCK_BELL.value(), 0.7f, 1.0f + age / (float) LIFE);
    }

    private void burst(ServerLevel level) {
        Vec3 c = position().add(0, 0.2, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 0.2, 0.2, 0.2, 0.3);
        KitFx.particles(level, KitFx.TEAL_BIG, c, 50, RADIUS * 0.4, 0.3);
        KitFx.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.0f);
        KitFx.sound(level, c, SoundEvents.DECORATED_POT_SHATTER, 1.2f, 0.9f);
        blast(level, c, RADIUS, UtilityPower.damage(DAMAGE), EDGE, KcIds.id("honeypot"));
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        // Whoever hunts it goes back to the players.
        if (stand != null) stand.discard();
        stand = null;
        super.remove(reason);
    }
}
