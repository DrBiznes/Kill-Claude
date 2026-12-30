package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.boss.BossEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Outliner, from The Fine Print: a pencil on two thin legs (docs/layers/fine_print/README.md §8). It runs once round where you
 * stand and draws a white line on the floor. When the circle is closed, whatever is inside it pops up like a picture in a pop-up
 * book: you, and its friends. Step over the line in time, or hit the pencil while it draws and the line is gone. Then it has to
 * sharpen itself.
 */
public class OutlinerEntity extends KcEnemyEntity implements FloorMarks {
    public static final double MAX_HP = 30;
    public static final double MOVE_SPEED = 0.3;
    public static final float POP_DAMAGE = 3f, FRIEND_DAMAGE = 3f;
    public static final double RADIUS = 3;
    public static final ResourceLocation ATTACK = KcIds.id("outliner_pop");
    /** How fast what is inside goes up: about five blocks high. */
    public static final double POP = 0.9;
    public static final int SHARPEN_TICKS = 40;

    /** It starts its circle when you are this near, and whoever is this far above or below the line is not in the picture. */
    private static final double START = 7, TALL = 2.5;
    /** Blocks a tick. Once round is 0.38; the rest is for getting to the line. */
    private static final double FASTEST = 0.8;
    private static final int ATTACK_TICKS = 8, REST = 30, REST_MORE = 20, SMUDGED = 40, REPATH = 8;
    private static final float LINE = 0.1f;
    private static final RawAnimation SHARPEN = RawAnimation.begin().thenLoop("sharpen");

    /** The middle of the circle, on the floor. */
    private static final EntityDataAccessor<Vector3f> DATA_CENTRE = SynchedEntityData.defineId(OutlinerEntity.class, EntityDataSerializers.VECTOR3);

    private int readyAt, repathIn;

    public OutlinerEntity(EntityType<? extends OutlinerEntity> type, Level level) {
        super(type, level);
        this.readyAt = 10 + this.random.nextInt(REST);
    }

    /** A hit while it draws spoils the line. Asked here because a hit that only sets health never reaches {@link #hurt}. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof OutlinerEntity outliner) || outliner.getEnemyState() != EnemyState.TELEGRAPH || ctx.damage() == null || ctx.damage().cancelled) return;
            if (ctx.damage().attacker instanceof Player && ctx.damage().kind != DamageEvent.Kind.STATUS) outliner.smudge();
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CENTRE, new Vector3f());
    }

    @Override
    protected String attackName() {
        return "draw";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return state == EnemyState.RECOVER ? SHARPEN : super.stateAnimation(state);
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.OUTLINER_DRAW_TELEGRAPH;
    }

    // ---------------------------------------------------------------- the circle

    /** Where the circle is, or was. */
    public Vec3 centre() {
        return new Vec3(this.entityData.get(DATA_CENTRE));
    }

    /** 1 or -1: which way round it goes. The angle it started at is {@link #aimYaw}, in degrees from east towards south. */
    private int way() {
        return telegraphLength() < 0 ? -1 : 1;
    }

    /** Where on the line it is after this much of its telegraph, 0 to 1. */
    private Vec3 onLine(double part) {
        double angle = Math.toRadians(aimYaw()) + way() * Math.PI * 2 * Mth.clamp(part, 0, 1);
        return centre().add(Math.cos(angle) * RADIUS, 0, Math.sin(angle) * RADIUS);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        EnemyState state = getEnemyState();
        Vec3 at = centre();
        // The picture that pops up, for a moment.
        if (state == EnemyState.ATTACK) return clientTelegraphTicks(partialTick) < 4 ? List.of(Mark.disc(at, (float) RADIUS, 1, true, 0)) : List.of();
        if (state != EnemyState.TELEGRAPH) return List.of();
        float drawn = telegraphProgress(partialTick) * 360, middle = aimYaw() + way() * drawn / 2;
        // Faint where the line is going to be, so that nobody has to guess how big the circle gets, and white where it is drawn.
        return List.of(Mark.disc(at, (float) RADIUS, 0, FloorMarks.flashes(telegraphDuration() - clientTelegraphTicks(partialTick)), 0),
                new Mark(true, at, middle - 90, (float) RADIUS + LINE, drawn / 2, 1, false, 0, (float) RADIUS - LINE));
    }

    // ---------------------------------------------------------------- state machine

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> approach();
            case TELEGRAPH -> {
                draw(ticks);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_draw");
                pop();
            }
            case ATTACK -> {
                brake();
                if (ticks >= ATTACK_TICKS) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                brake();
                if (ticks % 8 == 1) playEnemySound(SoundEvents.GRINDSTONE_USE, 0.3f, 1.7f);
                if (ticks < SHARPEN_TICKS) return;
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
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
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (this.tickCount >= this.readyAt && away <= START && Math.abs(player.getY() - getY()) < TALL) {
            begin(player);
            return;
        }
        // It waits at about the length of its line, never on top of you.
        if (away < RADIUS + 0.5) {
            getNavigation().stop();
            faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
        } else if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            getNavigation().moveTo(player, 1.0);
        }
    }

    /** The circle is where the player stands now, and stays there. */
    private void begin(Player player) {
        double floor = findFloorY(player.getX(), player.getY() + 0.5, player.getZ(), 4);
        if (Double.isNaN(floor)) floor = player.getY();
        double dx = getX() - player.getX(), dz = getZ() - player.getZ();
        float from = dx * dx + dz * dz < 1.0e-4 ? this.random.nextFloat() * 360 : (float) Math.toDegrees(Math.atan2(dz, dx));
        this.entityData.set(DATA_CENTRE, new Vector3f((float) player.getX(), (float) floor, (float) player.getZ()));
        lockTelegraph(from, (float) (this.random.nextBoolean() ? RADIUS : -RADIUS), floor);
        getNavigation().stop();
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_draw");
        playEnemySound(SoundEvents.BOOK_PAGE_TURN, 1.2f, 0.7f);
    }

    /** Runs along the line. The line itself doesn't wait for it: a wall in its way holds up the pencil, never the circle. */
    private void draw(int ticks) {
        double part = ticks / (double) telegraphDuration();
        Vec3 to = onLine(part), step = new Vec3(to.x - getX(), 0, to.z - getZ());
        if (step.lengthSqr() > FASTEST * FASTEST) step = step.normalize().scale(FASTEST);
        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        if (this.horizontalCollision && onGround()) jumpFromGround();
        Vec3 ahead = onLine(part + 0.02).subtract(to);
        faceYaw(yawOf(ahead.x, ahead.z));
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(ParticleTypes.WHITE_ASH, to.x, centre().y + 0.1, to.z, 2, 0.1, 0.02, 0.1, 0);
        if (ticks % 5 == 1) playEnemySound(SoundEvents.CALCITE_HIT, 0.5f, 1.8f);
    }

    /** Hit while it draws: the line is gone, and it needs a while before it tries again. */
    private void smudge() {
        this.readyAt = this.tickCount + SMUDGED;
        setEnemyState(EnemyState.MOVE);
        playEnemySound(SoundEvents.CALCITE_BREAK, 0.9f, 1.4f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 6, 0.3, 0.1, 0.3, 0.02);
    }

    /** Everything inside the line goes up, friend or not. It stands on the line itself, so never the Outliner. */
    private void pop() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 at = centre();
        AABB box = new AABB(at.x - RADIUS, at.y - 1, at.z - RADIUS, at.x + RADIUS, at.y + TALL, at.z + RADIUS);
        for (LivingEntity inside : server.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive())) {
            boolean player = inside instanceof Player;
            if (player ? !isValidTarget((Player) inside) : !(inside instanceof KcEnemyEntity) || inside instanceof BossEntity) continue;
            if (Math.hypot(inside.getX() - at.x, inside.getZ() - at.z) > RADIUS) continue;
            // What flies or is bolted down is in the picture too, but stays where it is.
            boolean lifts = player || !inside.isNoGravity() && inside.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1;
            DamageEvent hit = DamageEvent.of(this, inside, ATTACK, DamageEvent.Kind.AREA, player ? POP_DAMAGE : FRIEND_DAMAGE).knockback(lifts ? new Vec3(0, POP, 0) : Vec3.ZERO);
            Combat.api().damage(player ? hit : hit.noCrit().proc(0, 1));
        }
        BlockState floor = server.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!floor.isAir()) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.2, at.z, 40, RADIUS * 0.5, 0.1, RADIUS * 0.5, 0.2);
        server.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 24, RADIUS * 0.5, 0.05, RADIUS * 0.5, 0.08);
        playEnemySound(SoundEvents.BOOK_PAGE_TURN, 1.6f, 0.5f);
        playEnemySound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9f, 1.3f);
    }

    private void brake() {
        getNavigation().stop();
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.4, v.y, v.z * 0.4);
    }
}
