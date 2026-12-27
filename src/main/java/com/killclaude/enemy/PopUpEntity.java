package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.Push;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Pop-up: a window that drifts at you and bursts (docs/ENEMIES.md §4). Closed by a hit, it still bursts among its friends, but
 * never hurts a player then: so one shot into a cluster sets off the rest, and shooting it early is always right.
 */
public class PopUpEntity extends FlyerEntity {
    public static final double MAX_HP = 10;
    public static final float BURST_DAMAGE = 3f;
    /** To other enemies. Closes Pop-ups and Pings, and leaves a Token nearly dead. */
    public static final float FRIEND_DAMAGE = 10f;
    public static final double RADIUS = 2.5;
    public static final ResourceLocation ATTACK = KcIds.id("pop_up_burst");

    /** To crates and barrels. */
    private static final double PUSH = 9;
    private static final double TRIGGER = 2.0;
    /** About half as fast as you walk. */
    private static final double SPEED = 0.11;
    /** Its middle over your feet: at the height of your sword. */
    private static final double HEIGHT = 0.5;
    /** Closed by a hit, this long passes before it bursts: a chain can be watched. */
    private static final int FUSE = 4;

    private boolean burst;
    private int dying;

    public PopUpEntity(EntityType<? extends PopUpEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "burst";
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.POP_UP_BURST_TELEGRAPH;
    }

    /** A fan all the way round is a disc. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return 180;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                hover();
                if (player != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> {
                if (player == null) {
                    setEnemyState(EnemyState.IDLE);
                    return;
                }
                faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
                Vec3 at = new Vec3(player.getX(), footing(player) + HEIGHT, player.getZ());
                // From afar each comes from its own side.
                double away = Math.hypot(at.x - getX(), at.z - getZ());
                glideTo(away > 6 ? place(player, 3, at.y) : at, SPEED);
                if (!isFlung() && distanceToSqr(at) < TRIGGER * TRIGGER && hasLineOfSight(player)) warn();
            }
            case TELEGRAPH -> {
                hover();
                if (ticks % 4 == 1) playEnemySound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 1.2f + ticks * 0.04f);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                burst(this, true);
                setHealth(0);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void warn() {
        double floor = findFloorY(getX(), getY() + 0.5, getZ(), 8);
        lockTelegraph(getYRot(), (float) RADIUS, Double.isNaN(floor) ? getY() : floor);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_burst");
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide && ++this.dying == FUSE && !this.burst) burst(getLastAttacker() instanceof Player killer ? killer : null, false);
        super.tickDeath();
    }

    /** @param by whose doing it is: a player who sets off a chain has killed them all */
    private void burst(@Nullable LivingEntity by, boolean hurtsPlayers) {
        if (this.burst || !(level() instanceof ServerLevel server)) return;
        this.burst = true;
        Vec3 middle = getBoundingBox().getCenter();
        for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS + 1), e -> e != this && e.isAlive())) {
            boolean player = near instanceof Player;
            if (player ? !hurtsPlayers || !isValidTarget((Player) near) : !(near instanceof KcEnemyEntity)) continue;
            Vec3 to = near.getBoundingBox().getCenter().subtract(middle);
            double flat = Math.hypot(to.x, to.z);
            // The disc on the floor is the truth for players. Friends count from their edge.
            if (flat > RADIUS + (player ? 0 : near.getBbWidth() * 0.5) || Math.abs(to.y) > RADIUS || !open(middle, near.getBoundingBox().getCenter())) continue;
            Vec3 out = flat < 0.01 ? Vec3.ZERO : new Vec3(to.x / flat, 0, to.z / flat);
            boolean light = near instanceof KcEnemy enemy && enemy.isLaunchable();
            DamageEvent hit = DamageEvent.of(player ? this : by, near, ATTACK, DamageEvent.Kind.AREA, player ? BURST_DAMAGE : FRIEND_DAMAGE)
                    .direct(this).knockback(out.scale(player ? 0.5 : light ? 0.45 : 0.1).add(0, player || light ? 0.25 : 0, 0));
            Combat.api().damage(player ? hit : hit.noCrit().proc(0, 1));
        }
        Push.blast(server, middle, RADIUS, PUSH, by instanceof ServerPlayer player ? player : null);
        server.sendParticles(ParticleTypes.EXPLOSION, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, middle.x, middle.y, middle.z, 24, 0.5, 0.4, 0.5, 0.5);
        playEnemySound(SoundEvents.FIREWORK_ROCKET_BLAST, 1f, 1.4f);
        playEnemySound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 0.6f);
    }
}
