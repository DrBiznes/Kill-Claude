package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Kite, from The Sandbox: circles high over you, points at where you stand and dives there (docs/ENEMIES.md §4). Then its nose
 * sticks in the ground for two seconds, and it can be hit. A flock dives one after another.
 */
public class KiteEntity extends FlyerEntity {
    public static final double MAX_HP = 14;
    public static final float DIVE_DAMAGE = 2.4f;
    public static final ResourceLocation ATTACK = KcIds.id("kite_dive");
    public static final int STUCK_TICKS = 40;

    /** One dive each this many ticks for a whole flock, for each player. */
    private static final int TURN = 24;
    private static final double HIGH = 5, LOWEST = 2.2, AWAY = 7, SPEED = 0.3, RANGE = 16;
    /** In blocks a tick. Seven blocks take it about half a second. */
    private static final double DIVE_SPEED = 0.75;
    private static final double HALF_WIDTH = 0.6;
    private static final int LONGEST = 40, REST = 50, REST_MORE = 40;

    private static final RawAnimation STUCK = RawAnimation.begin().thenLoop("stuck");
    private static final Map<Player, Long> TURNS = new WeakHashMap<>();

    private final Set<UUID> struck = new HashSet<>();
    private Vec3 dive = Vec3.ZERO, end = Vec3.ZERO;
    private int readyAt;

    public KiteEntity(EntityType<? extends KiteEntity> type, Level level) {
        super(type, level);
        this.readyAt = 20 + this.random.nextInt(REST);
    }

    @Override
    protected String attackName() {
        return "dive";
    }

    @Override
    protected boolean attackAnimLoops() {
        return true;
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return state == EnemyState.STUNNED ? STUCK : super.stateAnimation(state);
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.KITE_DIVE_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return (float) HALF_WIDTH;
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
                circle(player);
                if (this.tickCount >= this.readyAt && !isFlung() && distanceTo(player) < RANGE && getY() - player.getY() > LOWEST - 0.4 && hasLineOfSight(player)) aim(player);
            }
            case TELEGRAPH -> {
                hover();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                this.dive = this.end.subtract(position()).normalize().scale(DIVE_SPEED);
                setXRot((float) (Mth.atan2(-this.dive.y, this.dive.horizontalDistance()) * Mth.RAD_TO_DEG));
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_dive");
                playEnemySound(SoundEvents.PHANTOM_SWOOP, 0.8f, 1.5f);
            }
            case ATTACK -> {
                faceYaw(aimYaw());
                strike();
                boolean there = position().distanceToSqr(this.end) < DIVE_SPEED * DIVE_SPEED;
                if (there || ticks > 2 && (this.horizontalCollision || this.verticalCollision)) stick();
                else if (ticks > LONGEST) flyOn();
            }
            case STUNNED -> {
                hover();
                if (ticks >= STUCK_TICKS) flyOn();
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    /** As high as the ceiling lets it, always on its way round. */
    private void circle(Player player) {
        double floor = footing(player), high = HIGH;
        while (high > LOWEST && !open(new Vec3(getX(), floor + 1.5, getZ()), new Vec3(getX(), floor + high + getBbHeight() + 0.3, getZ()))) high -= 0.7;
        double round = this.tickCount * 0.035 + getId() * 2.4;
        Vec3 goal = new Vec3(player.getX() + Mth.cos((float) round) * AWAY, floor + high, player.getZ() + Mth.sin((float) round) * AWAY);
        glideTo(goal, SPEED);
        Vec3 way = getDeltaMovement();
        if (way.horizontalDistanceSqr() > 0.002) faceYaw(Mth.approachDegrees(getYRot(), yawOf(way.x, way.z), 14));
    }

    private void aim(Player player) {
        long now = level().getGameTime();
        Long next = TURNS.get(player);
        // A turn far ahead was given in another world, whose clock says something else.
        if (next != null && now < next && next - now <= TURN) return;
        TURNS.put(player, now + TURN);
        // At your feet, as you stand now: one step is enough.
        this.end = new Vec3(player.getX(), footing(player) + 0.05, player.getZ());
        Vec3 way = this.end.subtract(position());
        lockTelegraph(yawOf(way.x, way.z), (float) way.horizontalDistance() + 0.7f, footing(player));
        faceYaw(aimYaw());
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_dive");
        playEnemySound(SoundEvents.WOOL_BREAK, 1f, 0.7f);
    }

    private void strike() {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().expandTowards(this.dive).inflate(0.3))) {
            if (!isValidTarget(player) || !this.struck.add(player.getUUID())) continue;
            Vec3 dir = dirOfYaw(aimYaw());
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, DIVE_DAMAGE).knockback(new Vec3(dir.x * 0.3, 0.15, dir.z * 0.3)));
        }
    }

    private void stick() {
        stopTriggeredAnim(CTRL_ACTION, "attack_dive");
        setXRot(0);
        setDeltaMovement(Vec3.ZERO);
        setEnemyState(EnemyState.STUNNED);
        playEnemySound(SoundEvents.SAND_BREAK, 1f, 0.8f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 8, 0.3, 0.05, 0.3, 0.03);
    }

    private void flyOn() {
        stopTriggeredAnim(CTRL_ACTION, "attack_dive");
        setXRot(0);
        this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
        setEnemyState(EnemyState.MOVE);
    }

    /** Diving, nothing steers it and nothing slows it. */
    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance() || getEnemyState() != EnemyState.ATTACK || !isAlive()) {
            super.travel(input);
            return;
        }
        double left = position().distanceTo(this.end);
        Vec3 step = left < DIVE_SPEED ? this.end.subtract(position()) : this.dive;
        setDeltaMovement(step);
        move(MoverType.SELF, step);
        calculateEntityAnimation(false);
    }
}
