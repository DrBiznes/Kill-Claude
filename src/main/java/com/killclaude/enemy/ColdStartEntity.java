package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cold Start, from Cold Storage: stands in a block of ice until somebody comes near or hits it (docs/ENEMIES.md §4). Then the
 * ice cracks, and it jumps at where you stood. A push sends it off, block and all, into the others. Out of the ice it is slow at first.
 */
public class ColdStartEntity extends KcEnemyEntity {
    public static final double MAX_HP = 35;
    public static final double MOVE_SPEED = 0.26;
    public static final float JUMP_DAMAGE = 3f;
    public static final double RADIUS = 1.6;
    public static final ResourceLocation ATTACK = KcIds.id("cold_start_jump"), BLOCK = KcIds.id("cold_start_block");

    private static final double WAKES = 5, FARTHEST = 7, HIGH = 1.6, STIFF = 0.45;
    private static final int STIFF_TICKS = 60, REST = 40, REST_MORE = 20, REPATH = 6;
    /** Nobody has to look for the last one of a room. */
    private static final int WAKES_ITSELF = 20 * 25;
    /** In blocks a tick. */
    private static final double PUSHED = 0.28, BLOCK_SPEED = 0.6, BLOCK_LENGTH = 9, ICE_LENGTH = 18;

    private static final EntityDataAccessor<Boolean> DATA_FROZEN = SynchedEntityData.defineId(ColdStartEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_FAR = SynchedEntityData.defineId(ColdStartEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable Slide slide;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private boolean woken;
    private int stiffUntil, readyAt, repathIn;

    public ColdStartEntity(EntityType<? extends ColdStartEntity> type, Level level) {
        super(type, level);
    }

    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof ColdStartEntity cold) || !cold.isFrozen() || ctx.damage() == null || ctx.damage().cancelled) return;
            DamageEvent hit = ctx.damage();
            cold.woken = true;
            Vec3 push = hit.knockback == null ? Vec3.ZERO : hit.knockback.multiply(1, 0, 1);
            if (push.length() >= PUSHED && cold.getEnemyState() != EnemyState.TELEGRAPH) cold.shove(push, hit.attacker instanceof Player by ? by : null);
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FROZEN, true);
        builder.define(DATA_FAR, 0f);
    }

    public boolean isFrozen() {
        return this.entityData.get(DATA_FROZEN);
    }

    @Override
    public boolean slidesByItself() {
        return isFrozen() && isAlive();
    }

    /** With its block. */
    private void shove(Vec3 way, @Nullable Player by) {
        boolean ice = getBlockStateOn().getFriction(level(), getOnPos(), this) > 0.9f;
        this.slide = new Slide(this, way, BLOCK_SPEED, ice ? ICE_LENGTH : BLOCK_LENGTH, 0, true, by);
        this.woken = true;
        playEnemySound(SoundEvents.GLASS_HIT, 1f, 0.6f);
    }

    @Override
    protected String attackName() {
        return "jump";
    }

    @Override
    protected boolean usesMoveAnim() {
        return !isFrozen();
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.COLD_START_JUMP_TELEGRAPH;
    }

    /** A fan all the way round is a disc, where it comes down. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return 180;
    }

    @Override
    public Vec3 telegraphOrigin(float partialTick) {
        return super.telegraphOrigin(partialTick).add(dirOfYaw(aimYaw()).scale(this.entityData.get(DATA_FAR)));
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (isFrozen()) frozen();
                else if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> hunt();
            case TELEGRAPH -> {
                stand();
                faceYaw(aimYaw());
                if (isFrozen() && ticks % 5 == 1) {
                    chips(6);
                    playEnemySound(SoundEvents.GLASS_HIT, 0.8f, 0.8f + ticks * 0.03f);
                }
                if (ticks < telegraphDuration()) return;
                if (isFrozen()) thaw();
                this.from = position();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_jump");
            }
            case ATTACK -> {
                if (ticks < EnemyTimings.COLD_START_FLIGHT) return;
                land();
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                stand();
                if (ticks >= 14) setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void frozen() {
        if (this.slide != null) {
            Slide.Step step = this.slide.step(this, BLOCK);
            if (step == Slide.Step.GOES) return;
            this.slide = null;
            chips(20);
            stand();
        }
        // Pushed by something that does no damage.
        Vec3 v = getDeltaMovement().multiply(1, 0, 1);
        if (v.length() >= PUSHED) {
            shove(v, getLastHurtByMob() instanceof Player by ? by : null);
            return;
        }
        stand();
        Player player = this.target;
        if (player == null || !onGround()) return;
        if (this.woken || this.tickCount > WAKES_ITSELF || distanceTo(player) < WAKES && hasLineOfSight(player)) aim(player);
    }

    private void aim(Player player) {
        Vec3 way = player.position().subtract(position()).multiply(1, 0, 1);
        double far = Math.min(way.length(), FARTHEST);
        Vec3 dir = way.lengthSqr() < 0.01 ? dirOfYaw(getYRot()) : way.normalize();
        // Not into a hole: then it lands nearer.
        double floor = Double.NaN;
        for (; far > 0; far -= 1) {
            Vec3 at = position().add(dir.scale(far));
            floor = findFloorY(at.x, Math.max(getY(), Math.min(player.getY(), getY() + 3)) + 0.6, at.z, 5);
            if (!Double.isNaN(floor)) break;
        }
        if (Double.isNaN(floor)) {
            far = 0;
            floor = getY();
        }
        this.to = position().add(dir.scale(far)).with(net.minecraft.core.Direction.Axis.Y, floor);
        this.entityData.set(DATA_FAR, (float) far);
        lockTelegraph(yawOf(dir.x, dir.z), (float) RADIUS, floor);
        getNavigation().stop();
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_jump");
    }

    private void thaw() {
        this.entityData.set(DATA_FROZEN, false);
        this.stiffUntil = this.tickCount + STIFF_TICKS;
        chips(60);
        playEnemySound(SoundEvents.GLASS_BREAK, 1.2f, 0.8f);
    }

    private void land() {
        playEnemySound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.7f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 14, 0.7, 0.05, 0.7, 0.03);
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 off = player.position().subtract(position());
            if (off.horizontalDistance() > RADIUS + 0.15 || Math.abs(off.y) > 1.2) continue;
            Vec3 out = off.horizontalDistance() < 0.05 ? Vec3.ZERO : off.multiply(1, 0, 1).normalize().scale(0.35);
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, JUMP_DAMAGE).knockback(out.add(0, 0.25, 0)));
        }
    }

    private void hunt() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        if (this.tickCount >= this.readyAt && distanceTo(player) < WAKES && onGround() && hasLineOfSight(player)) {
            aim(player);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        if (distanceTo(player) < 2) getNavigation().stop();
        else getNavigation().moveTo(player, this.tickCount < this.stiffUntil ? STIFF : 1.0);
    }

    private void stand() {
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.4, v.y, v.z * 0.4);
    }

    private void chips(int count) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + 0.9, getZ(), count, 0.4, 0.6, 0.4, 0.1);
        }
    }

    /** In the air it goes where the circle is, whatever pushes it. */
    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance() || getEnemyState() != EnemyState.ATTACK || !isAlive()) {
            super.travel(input);
            return;
        }
        double t = Math.min(1, (this.stateTicks + 1.0) / EnemyTimings.COLD_START_FLIGHT);
        Vec3 at = this.from.lerp(this.to, t).add(0, HIGH * 4 * t * (1 - t), 0);
        move(MoverType.SELF, at.subtract(position()));
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
    }

    @Override
    public boolean isPushable() {
        return !isFrozen() && super.isPushable();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KcThawed", !isFrozen());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_FROZEN, !tag.getBoolean("KcThawed"));
    }
}
