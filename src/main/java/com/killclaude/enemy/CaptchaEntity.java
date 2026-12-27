package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Captcha: nothing hurts it until its three lit panels are hit in the order of their pips (docs/ENEMIES.md §4). The wrong one lights
 * them all again. Solved, it stands open and only backs away. It shoots one slow shot at a time while you work.
 *
 * <p>What can't be aimed (a blast, something thrown at it) presses the next one, but only once in a while: slower than aiming, and
 * nobody is ever stuck in a room with one.
 */
public class CaptchaEntity extends KcEnemyEntity {
    public static final double MAX_HP = 60;
    public static final double MOVE_SPEED = 0.15;
    public static final float SHOT_DAMAGE = 2f;
    public static final ResourceLocation ATTACK = KcIds.id("captcha_shot");

    public static final int PANELS = 3;
    /** The middle of each panel: to its own left, and up. From the model. */
    static final double[][] PANEL = {{0.375, 1.156}, {-0.375, 0.781}, {0, 0.406}};
    /** This far from the middle still counts, if no other panel is nearer. */
    private static final double FORGIVING = 0.38;
    /** How far its front is from its middle. */
    private static final double FRONT = 0.18;
    private static final int UNAIMED_EVERY = 25;

    private static final float TURN = 6;
    private static final double RANGE = 18, FAR = 9, NEAR = 4;
    private static final int EVERY = 50, SHOT_TICK = 1, ATTACK_TICKS = 8, REPATH = 10, OPENING = 16;
    private static final double SHOT_SPEED = 7, MUZZLE = 1.3;

    private static final RawAnimation OPEN = RawAnimation.begin().thenPlay("open").thenLoop("opened");
    private static final EntityDataAccessor<Integer> DATA_SOLVED = SynchedEntityData.defineId(CaptchaEntity.class, EntityDataSerializers.INT);

    private float facing;
    private boolean faced;
    private int readyAt = 30;
    private int repathIn;
    private int quietUntil, unaimedAt;

    public CaptchaEntity(EntityType<? extends CaptchaEntity> type, Level level) {
        super(type, level);
    }

    /** Has to be asked before the hit lands: what reaches {@link #hurt} no longer says what kind it is. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.owner() instanceof CaptchaEntity captcha && ctx.damage() != null && !captcha.isOpen()) {
                ctx.damage().cancelled = true;
                captcha.pressed(ctx.damage());
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SOLVED, 0);
    }

    /** How many panels have been hit in the right order. The next one to hit has this index. */
    public int solved() {
        return this.entityData.get(DATA_SOLVED);
    }

    public boolean isOpen() {
        return solved() >= PANELS;
    }

    // ---------------------------------------------------------------- the panels

    private void pressed(DamageEvent hit) {
        if (hit.kind == DamageEvent.Kind.STATUS || getEnemyState() == EnemyState.SPAWNING || !(hit.attacker instanceof Player)) return;
        int panel;
        if (hit.kind == DamageEvent.Kind.MELEE || hit.kind == DamageEvent.Kind.RANGED) {
            panel = panelAt(hit);
        } else {
            if (this.tickCount < this.unaimedAt) return;
            panel = solved();
        }
        if (panel < 0) {
            if (this.tickCount < this.quietUntil) return;
            this.quietUntil = this.tickCount + 4;
            playEnemySound(SoundEvents.SHIELD_BLOCK, 0.4f, 1.8f);
            return;
        }
        // Already done: quick weapons go on hitting the one they have just hit.
        if (panel < solved()) return;
        if (panel > solved()) {
            this.entityData.set(DATA_SOLVED, 0);
            this.unaimedAt = this.tickCount + UNAIMED_EVERY;
            playEnemySound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.2f, 0.6f);
            return;
        }
        this.entityData.set(DATA_SOLVED, panel + 1);
        this.unaimedAt = this.tickCount + UNAIMED_EVERY;
        Vec3 at = panelPosition(panel);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.1);
        playEnemySound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, 1f + panel * 0.25f);
        if (isOpen()) open();
    }

    /** All three at once, for tests. */
    public void open() {
        this.entityData.set(DATA_SOLVED, PANELS);
        getNavigation().stop();
        setEnemyState(EnemyState.STUNNED);
        playEnemySound(SoundEvents.IRON_TRAPDOOR_OPEN, 1f, 0.8f);
    }

    /** Where this panel is in the world. */
    public Vec3 panelPosition(int panel) {
        Vec3 front = dirOfYaw(getYRot());
        return position().add(front.scale(FRONT)).add(leftOf(front).scale(PANEL[panel][0])).add(0, PANEL[panel][1], 0);
    }

    private static Vec3 leftOf(Vec3 front) {
        return new Vec3(front.z, 0, -front.x);
    }

    /** The panel this hit was aimed at, or -1. */
    private int panelAt(DamageEvent hit) {
        Vec3 from, way;
        if (hit.direct != null && hit.direct != hit.attacker && hit.direct.getDeltaMovement().lengthSqr() > 0.01) {
            from = hit.direct.position().add(0, hit.direct.getBbHeight() * 0.5, 0);
            way = hit.direct.getDeltaMovement().normalize();
        } else {
            from = hit.attacker.getEyePosition();
            way = hit.attacker.getLookAngle();
        }
        Vec3 front = dirOfYaw(getYRot());
        double facing = way.dot(front);
        // From behind or nearly along it.
        if (facing > -0.15) return -1;
        Vec3 middle = position().add(front.scale(FRONT));
        Vec3 at = from.add(way.scale(middle.subtract(from).dot(front) / facing)).subtract(middle);
        double left = at.dot(leftOf(front));
        int best = -1;
        double nearest = FORGIVING;
        for (int i = 0; i < PANELS; i++) {
            double away = Math.hypot(left - PANEL[i][0], at.y - PANEL[i][1]);
            if (away < nearest) {
                nearest = away;
                best = i;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- looks

    @Override
    protected String attackName() {
        return "shot";
    }

    @Override
    protected boolean usesMoveAnim() {
        return !isOpen();
    }

    @Override
    protected RawAnimation restAnimation() {
        return isOpen() ? OPEN : super.restAnimation();
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.CAPTCHA_SHOT_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return 0.15f;
    }

    // ---------------------------------------------------------------- what it does

    /** It keeps its face to you, or nobody could aim at it. Walking turns a mob, so the turn is put back after. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if (!this.faced) {
            this.facing = getYRot();
            this.faced = true;
        }
        if (this.target != null && !isNoAi()) {
            this.facing = Mth.approachDegrees(this.facing, yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), TURN);
        }
        faceYaw(this.facing);
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (player != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> walk(player);
            case TELEGRAPH -> {
                getNavigation().stop();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_shot");
            }
            case ATTACK -> {
                if (ticks == SHOT_TICK) shoot();
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + EVERY - telegraphDuration() - ATTACK_TICKS;
                setEnemyState(EnemyState.MOVE);
            }
            case STUNNED -> {
                getNavigation().stop();
                if (ticks >= OPENING) setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void walk(@Nullable Player player) {
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        boolean sees = hasLineOfSight(player);
        if (!isOpen() && this.tickCount >= this.readyAt && away < RANGE && sees && onGround()) {
            getNavigation().stop();
            lockTelegraph(yawOf(dx, dz), (float) Math.min(away + 2, RANGE), getY());
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_shot");
            playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 1f, 1.4f);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        if (isOpen() ? away < FAR : away < NEAR) {
            if (away > 0.01) getNavigation().moveTo(getX() - dx / away * 4, getY(), getZ() - dz / away * 4, 1.0);
        } else if (away > FAR || !sees) {
            getNavigation().moveTo(player, 1.0);
        } else {
            getNavigation().stop();
        }
    }

    private void shoot() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw());
        double y = MUZZLE;
        Vec3 from = position().add(0, y, 0).add(dir.scale(0.6));
        // Along the line on the floor, and down or up to whoever it was aimed at.
        double away = this.target == null ? 8 : Math.max(2, this.target.position().subtract(position()).horizontalDistance());
        double rise = this.target == null ? 0 : (this.target.getY() + 0.9 - from.y) / away;
        EnemyProjectiles.spawn(server, this, from, dir.add(0, Mth.clamp(rise, -0.8, 0.8), 0), SHOT_SPEED, ProjectileColor.ORANGE, SHOT_DAMAGE, ATTACK, 60);
        playEnemySound(SoundEvents.SHULKER_SHOOT, 0.7f, 1.1f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KcSolved", solved());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SOLVED, tag.getInt("KcSolved"));
    }
}
