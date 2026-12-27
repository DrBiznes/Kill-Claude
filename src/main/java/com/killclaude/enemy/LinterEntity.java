package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Linter: walks at you behind a shield that stops what comes from the front, and stabs the floor for a low blue wave
 * (docs/ENEMIES.md §4). It turns slowly, and not at all while it stabs: run round it, jump over it, or blow it up.
 */
public class LinterEntity extends KcEnemyEntity {
    public static final double MAX_HP = 50;
    public static final double MOVE_SPEED = 0.17;
    public static final float WAVE_DAMAGE = 2.4f;
    public static final ResourceLocation ATTACK = KcIds.id("linter_wave");

    /** Half the angle the shield covers. */
    static final double SHIELD = 75;
    /** Degrees a tick. Someone running close round it is faster. */
    private static final float TURN = 3.5f;
    private static final double RANGE = 14, CLOSE = 4;
    private static final int EVERY = 80;
    private static final int STAB_TICK = 2, STAB_TICKS = 12, REST_TICKS = 14;
    private static final int SHOTS = 7;
    private static final double SPACING = 0.7, WAVE_SPEED = 7;
    private static final int WAVE_TICKS = 45;
    private static final int REPATH = 10;

    private float facing;
    private boolean faced;
    private int readyAt = 30;
    private int repathIn;
    private int clinkAt;

    public LinterEntity(EntityType<? extends LinterEntity> type, Level level) {
        super(type, level);
    }

    /** Has to be asked before the hit lands: the damage that reaches {@link #hurt} no longer says what kind it is. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.owner() instanceof LinterEntity linter && ctx.damage() != null && linter.stops(ctx.damage())) {
                ctx.damage().cancelled = true;
                linter.clink();
            }
        });
    }

    @Override
    protected String attackName() {
        return "wave";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.LINTER_WAVE_TELEGRAPH;
    }

    // ---------------------------------------------------------------- the shield

    /** Blasts go round the shield, and what already burns goes on burning. */
    private boolean stops(DamageEvent hit) {
        if (hit.kind == DamageEvent.Kind.AREA || hit.kind == DamageEvent.Kind.STATUS) return false;
        Vec3 from = comesFrom(hit);
        if (from == null) return false;
        double flat = from.horizontalDistance();
        // From above: over the top of the shield.
        if (from.y >= 1 && from.y >= flat * 0.5) return false;
        return flat < 0.01 || Mth.degreesDifferenceAbs(yawOf(from.x, from.z), this.facing) <= SHIELD;
    }

    /** From the Linter towards where the hit came from: against a shot's flight, or to the feet of whoever swung. */
    private static Vec3 comesFrom(DamageEvent hit) {
        Entity direct = hit.direct;
        if (direct != null && direct != hit.attacker) {
            Vec3 flight = direct.getDeltaMovement();
            return flight.lengthSqr() > 0.01 ? flight.normalize().scale(-4) : direct.position().subtract(hit.target.position());
        }
        return hit.attacker == null ? null : hit.attacker.position().subtract(hit.target.position());
    }

    private void clink() {
        if (this.tickCount < this.clinkAt || !(level() instanceof ServerLevel server)) return;
        this.clinkAt = this.tickCount + 4;
        Vec3 at = position().add(dirOfYaw(this.facing).scale(0.7));
        playEnemySound(SoundEvents.SHIELD_BLOCK, 0.6f, 1.5f);
        server.sendParticles(ParticleTypes.CRIT, at.x, getY() + 1, at.z, 5, 0.25, 0.4, 0.25, 0.1);
    }

    // ---------------------------------------------------------------- moving

    /** It walks where its path goes and looks where its shield is: walking turns a mob, so the turn is put back after. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if (!this.faced) {
            this.facing = getYRot();
            this.faced = true;
        }
        EnemyState state = getEnemyState();
        if (this.target != null && (state == EnemyState.IDLE || state == EnemyState.MOVE)) {
            this.facing = Mth.approachDegrees(this.facing, yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), TURN);
        }
        if (isDistracted()) this.facing = getYRot();
        faceYaw(this.facing);
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> approach();
            case TELEGRAPH -> {
                getNavigation().stop();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_wave");
            }
            case ATTACK -> {
                if (ticks == STAB_TICK) wave();
                if (ticks >= STAB_TICKS) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                if (ticks < REST_TICKS) return;
                this.readyAt = this.tickCount + EVERY - telegraphDuration() - STAB_TICKS - REST_TICKS;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && onGround() && Mth.degreesDifferenceAbs(yawOf(dx, dz), this.facing) < 25 && hasLineOfSight(player)) {
            getNavigation().stop();
            lockTelegraph(this.facing, 0, getY());
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_wave");
            playEnemySound(SoundEvents.VILLAGER_NO, 0.7f, 1.6f);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        if (away > CLOSE || !hasLineOfSight(player)) getNavigation().moveTo(player, 1.0);
        else getNavigation().stop();
    }

    /** A straight row that runs along the floor. Wide enough that you jump it instead of stepping round. */
    private void wave() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw()), side = new Vec3(dir.z, 0, -dir.x);
        Vec3 from = position().add(dir.scale(1.0)).add(0, 0.2, 0);
        for (int i = 0; i < SHOTS; i++) {
            EnemyProjectiles.spawn(server, this, from.add(side.scale((i - (SHOTS - 1) / 2.0) * SPACING)), dir, WAVE_SPEED, ProjectileColor.BLUE, WAVE_DAMAGE, ATTACK, WAVE_TICKS, true);
        }
        playEnemySound(SoundEvents.TRIDENT_HIT_GROUND, 0.9f, 0.8f);
        server.sendParticles(ParticleTypes.CRIT, from.x, from.y, from.z, 10, 0.4, 0.1, 0.4, 0.2);
    }
}
