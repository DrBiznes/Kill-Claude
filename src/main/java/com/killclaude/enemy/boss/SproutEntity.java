package com.killclaude.enemy.boss;

import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * A young flower in the Greenhouse, one for each lesson (docs/BOSSES.md §13). It has the Gardener's own bloom and bends down to
 * drink in the same way, so whoever has watered these three knows how to open the boss. It hurts nobody and nothing hurts it.
 */
public class SproutEntity extends KcEnemyEntity implements KitTargeting.WeakSpot {
    /** Shut tight: what the Gardener's bloom does before it throws seeds. */
    private static final RawAnimation SHUT = RawAnimation.begin().thenPlayAndHold("telegraph_seeds");
    private static final RawAnimation THIRSTY = RawAnimation.begin().thenLoop("move");
    private static final RawAnimation DRINKS = RawAnimation.begin().thenLoop("strain");
    private static final RawAnimation BLOOMS = RawAnimation.begin().thenPlay("freed").thenLoop("happy");

    private boolean thirsty, served, bloomed;
    private int clinkAt;
    private @Nullable Runnable onWatered;

    public SproutEntity(EntityType<? extends SproutEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Server: what it is up to, told by the level every tick. @param served the garden is full */
    public void be(boolean thirsty, boolean served, boolean bloomed) {
        this.thirsty = thirsty;
        this.served = served;
        this.bloomed = bloomed;
    }

    /** @param onWatered when a player in the water hits it while it drinks */
    public void onWatered(Runnable onWatered) {
        this.onWatered = onWatered;
    }

    @Override
    public boolean isSpent() {
        return getEnemyState() != EnemyState.MOVE && getEnemyState() != EnemyState.OPEN;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        // Once it drinks, it goes on until half a block of the water is gone, like the boss.
        EnemyState next = this.bloomed ? EnemyState.FREED : !this.thirsty ? EnemyState.IDLE : this.served ? EnemyState.OPEN : EnemyState.MOVE;
        if (next != state) {
            setEnemyState(next);
            if (next == EnemyState.OPEN) playEnemySound(SoundEvents.CAMEL_EAT, 1.8f, 0.8f);
            return;
        }
        if (state == EnemyState.IDLE || !(level() instanceof ServerLevel server)) return;
        if (this.target != null) {
            float turn = net.minecraft.util.Mth.approachDegrees(getYRot(), yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 3);
            faceYaw(turn);
        }
        if (state == EnemyState.OPEN && ticks % 4 == 0) GardenerEntity.sparkle(server, heart(), getY());
    }

    public Vec3 heart() {
        return GardenerEntity.heart(this);
    }

    @Override
    public @Nullable Vec3 weakSpot(LivingEntity attacker) {
        return getEnemyState() == EnemyState.OPEN && attacker.getY() >= getY() + GardenerEntity.UP ? heart() : null;
    }

    @Override
    public double weakSpotRadius() {
        return GardenerEntity.HEART_RADIUS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (isSpent() || !(source.getEntity() instanceof Player player)) return false;
        if (getEnemyState() == EnemyState.OPEN && player.getY() >= getY() + GardenerEntity.UP) {
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 4, getZ(), 80, 1.2, 0.6, 1.2, 0.3);
            playEnemySound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.9f);
            if (this.onWatered != null) this.onWatered.run();
        } else if (tickCount >= this.clinkAt && level() instanceof ServerLevel server) {
            this.clinkAt = tickCount + 4;
            playEnemySound(SoundEvents.SHIELD_BLOCK, 0.5f, 1.7f);
            server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 4, getZ(), 5, 0.6, 0.8, 0.6, 0.1);
        }
        return false;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return switch (state) {
            case IDLE -> SHUT;
            case MOVE -> THIRSTY;
            case OPEN -> DRINKS;
            case FREED -> BLOOMS;
            default -> super.stateAnimation(state);
        };
    }

    @Override
    protected String attackName() {
        return "seeds";
    }

    @Override
    protected List<String> attackNames() {
        return List.of();
    }

    @Override
    public int telegraphDuration() {
        return 1;
    }

    @Override
    protected int spawnDuration() {
        return 40;
    }

    /** The level grows it again when somebody comes. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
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
}
