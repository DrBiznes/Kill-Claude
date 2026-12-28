package com.killclaude.enemy.boss;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Skipper's anchor where it sticks in the deck: {@value #HITS} hits from players and it is loose. It is a creature so that every
 * weapon finds it by itself. The boss moves it and draws it.
 */
public class SkipperAnchorEntity extends Mob {
    public static final int HITS = 3;
    /** Ticks between two hits that count, so that a fast gun doesn't have it out before anybody saw it. */
    private static final int BETWEEN = 5;

    private @Nullable SkipperEntity owner;
    private int hits, nextHit;

    public SkipperAnchorEntity(EntityType<? extends SkipperAnchorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    void stick(SkipperEntity owner, Vec3 at) {
        this.owner = owner;
        setPos(at);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (this.owner == null || this.owner.isRemoved() || this.owner.isFreed())) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || this.owner == null || !(source.getEntity() instanceof Player) || tickCount < this.nextHit) return false;
        this.nextHit = tickCount + BETWEEN;
        this.hits++;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1f, 0.8f + 0.25f * this.hits);
        this.owner.anchorHit(this.hits);
        return false;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 by) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity entity) {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
