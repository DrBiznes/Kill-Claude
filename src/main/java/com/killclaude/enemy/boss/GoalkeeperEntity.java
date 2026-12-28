package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Goalkeeper, The Rink's boss (docs/layers/cold_storage/README.md §4c):
 * wide and low, all pads, holding a gray wall section in front of a garage-sized goal.
 *
 * <ul>
 *   <li>Opens when a curling stone is scored past it into the goal (stunned in its own net for 6 s).</li>
 *   <li>Follows the nearest curling stone along the goal line, taking 0.7 s to change sides.</li>
 *   <li>Round 1: follows stones along the goal line.</li>
 *   <li>Round 2: comes out of the crease to meet you, leaving the goal behind it open for longer.</li>
 *   <li>Round 3: the goal glides slowly along the end board, and up to two Tokens skate in front.</li>
 * </ul>
 */
public class GoalkeeperEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 130;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 40;
    private static final int SIDE_CHANGE_TICKS = 14; // 0.7 s
    private static final double SLIDE_SPEED = 0.28;

    private static final float CLEARANCE_DAMAGE = 4.0f;
    private static final float PAD_SLAM_DAMAGE = 4.0f;
    private static final float PENALTY_DAMAGE = 2.4f;

    enum Attack {
        CLEARANCE("clearance", 16), // 0.8 s
        PAD_SLAM("slam", 20),       // 1.0 s
        PENALTY("penalty", 16);     // 0.8 s

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What The Goalkeeper needs from The Rink's boss room (world coordinates). */
    public interface Arena {
        /** Middle of the goal mouth at foot height (glides along X in round 3). */
        Vec3 goalCentre();

        double goalHalfWidth();

        /** Nearest curling stone on the ice, or null if none. */
        @Nullable Vec3 nearestStone(Vec3 from);

        /** True once when a stone crosses into the goal net; consumes the goal and respawns a stone. */
        boolean pollGoalScored();

        /** Blasts the nearest stone (if close enough) in a line toward the player. */
        boolean clearNearestStone(Vec3 from, Vec3 dir);

        /** Lights or dims the goal lamp and sounds the horn when scored on. */
        void flashGoal(boolean lit);

        /** In round 3, keeps up to two Tokens skating in front of the goal. */
        void tickRound3(int tick);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK =
            SynchedEntityData.defineId(GoalkeeperEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int attackIn = 50;
    private int restFor;
    private int actions;
    private double desiredX;
    private int lastSideSign;
    private int sideChangeCooldown;
    private boolean standalone;

    public GoalkeeperEntity(EntityType<? extends GoalkeeperEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.standalone = false;
    }

    private Arena arena() {
        if (arena == null) {
            standalone = true;
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 goalCentre() {
                    return here;
                }

                @Override
                public double goalHalfWidth() {
                    return 6.0;
                }

                @Override
                public @Nullable Vec3 nearestStone(Vec3 from) {
                    return null;
                }

                @Override
                public boolean pollGoalScored() {
                    return false;
                }

                @Override
                public boolean clearNearestStone(Vec3 from, Vec3 dir) {
                    return false;
                }

                @Override
                public void flashGoal(boolean lit) {}

                @Override
                public void tickRound3(int tick) {}
            };
        }
        return arena;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        sideChangeCooldown = 0;
        arena().flashGoal(false);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        arena().flashGoal(true);
        enter(EnemyState.STUNNED);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private Attack attackKind() {
        int i = entityData.get(DATA_ATTACK) & 0xFF;
        Attack[] all = Attack.values();
        return i < all.length ? all[i] : Attack.PAD_SLAM;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        Arena room = arena();
        if (isFreed()) {
            room.flashGoal(false);
            return;
        }
        if (getEnemyState() != EnemyState.SPAWNING && getEnemyState() != EnemyState.STUNNED && getEnemyState() != EnemyState.BREAKING) {
            if (room.pollGoalScored()) {
                scoreAgainst(room);
                return;
            }
            if (round() == ROUNDS) {
                room.tickRound3(tickCount);
            }
        }
        setPos(getX(), room.goalCentre().y, getZ());
        lockTelegraph(aimYaw(), telegraphLength(), room.goalCentre().y);
    }

    private void scoreAgainst(Arena room) {
        room.flashGoal(true);
        Vec3 goal = room.goalCentre();
        setPos(goal.x, goal.y, goal.z + 1.0);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.5f, 0.7f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.2, getZ(), 40, 1.2, 0.8, 1.2, 0.12);
        }
        enter(EnemyState.STUNNED);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                patrolCrease(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case CLEARANCE -> {
                        if (ticks == 2) doClearance();
                        if (ticks >= 12) rest(18);
                    }
                    case PAD_SLAM -> {
                        if (ticks == 2) doPadSlam();
                        if (ticks >= 14) {
                            if (standalone) {
                                // Standalone fallback so the boss can still be tested outside the rink.
                                enter(EnemyState.STUNNED);
                            } else {
                                rest(22);
                            }
                        }
                    }
                    case PENALTY -> {
                        if (ticks == 2) doPenalty();
                        if (ticks >= 12) rest(20);
                    }
                }
            }
            case RECOVER -> {
                patrolCrease(target);
                if (ticks >= restFor) next(new int[] {50, 38, 30}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                arena().flashGoal(false);
                next(35);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Follows the nearest curling stone along the goal crease with a 0.7 s side-change delay. */
    private void patrolCrease(@Nullable Player player) {
        Arena room = arena();
        Vec3 goal = room.goalCentre();
        Vec3 track = room.nearestStone(position());
        if (track == null && player != null) track = player.position();
        if (track == null) return;

        double half = Math.max(1.0, room.goalHalfWidth() - 1.4);
        double targetX = Mth.clamp(track.x, goal.x - half, goal.x + half);
        // Round 2: steps 6 blocks out toward the player/stone, leaving the goal behind it open longer.
        double creaseOffset = round() == 2 ? -6.5 : -2.2;
        double targetZ = goal.z + creaseOffset;

        double dx = targetX - getX();
        int sign = dx > 0.6 ? 1 : dx < -0.6 ? -1 : 0;
        if (sign != 0 && lastSideSign != 0 && sign != lastSideSign && sideChangeCooldown <= 0) {
            sideChangeCooldown = SIDE_CHANGE_TICKS;
        }
        if (sign != 0) lastSideSign = sign;

        if (sideChangeCooldown > 0) {
            sideChangeCooldown--;
        } else {
            desiredX = targetX;
        }

        double moveX = Mth.clamp(desiredX - getX(), -SLIDE_SPEED, SLIDE_SPEED);
        double moveZ = Mth.clamp(targetZ - getZ(), -SLIDE_SPEED * 0.65, SLIDE_SPEED * 0.65);
        setPos(getX() + moveX, goal.y, getZ() + moveZ);

        Vec3 look = track.subtract(position());
        if (look.horizontalDistanceSqr() > 0.04) {
            turnTo(yawOf(look.x, look.z), 10);
        }
    }

    private Attack choose(Player player) {
        actions++;
        double dist = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (dist < 6.0) return Attack.PAD_SLAM;
        return actions % 2 == 0 ? Attack.CLEARANCE : Attack.PENALTY;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    protected String attackName() {
        return attackKind().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("clearance", "slam", "penalty");
    }

    private void begin(Attack attack, Player player) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = player.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        float len = switch (attack) {
            case CLEARANCE -> 22.0f;
            case PAD_SLAM -> 5.0f;
            case PENALTY -> 16.0f;
        };
        lockTelegraph(yaw, len, arena().goalCentre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case CLEARANCE -> KcSounds.WARN_LINE;
            case PAD_SLAM -> KcSounds.WARN_SLAM;
            case PENALTY -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1f);
    }

    private void doClearance() {
        Vec3 dir = dirOfYaw(aimYaw());
        arena().clearNearestStone(position(), dir);
        // Also fire a fast ice-puck bolt along the telegraphed line so Clearance is always a threat.
        firePuck(dir, 22.0, CLEARANCE_DAMAGE);
        playEnemySound(SoundEvents.TRIDENT_THROW.value(), 1.2f, 0.8f);
    }

    private void doPadSlam() {
        Vec3 forward = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 rel = player.position().subtract(position());
            double ahead = rel.x * forward.x + rel.z * forward.z;
            double aside = Math.abs(rel.x * forward.z - rel.z * forward.x);
            if (Math.abs(rel.y) <= 2.5 && ahead >= -1.0 && ahead <= 4.5 && aside <= arena().goalHalfWidth()) {
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("goalkeeper_slam"), DamageEvent.Kind.MELEE, PAD_SLAM_DAMAGE)
                        .knockback(forward.scale(0.8).add(0, 0.35, 0)));
            }
        }
        playEnemySound(SoundEvents.GLASS_BREAK, 1.4f, 0.7f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX() + forward.x * 2.5, getY() + 0.4, getZ() + forward.z * 2.5,
                    36, 3.0, 0.3, 1.5, 0.08);
        }
    }

    private void doPenalty() {
        float base = aimYaw();
        for (float offset : new float[] {-18f, 0f, 18f}) {
            firePuck(dirOfYaw(base + offset), 16.0, PENALTY_DAMAGE);
        }
        playEnemySound(SoundEvents.SNOWBALL_THROW, 1.2f, 0.75f);
    }

    private void firePuck(Vec3 dir, double blocksPerSecond, float damage) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = new Vec3(getX() + dir.x * 1.4, getY() + 1.0, getZ() + dir.z * 1.4);
        EnemyProjectiles.spawn(server, this, from, dir, blocksPerSecond, ProjectileColor.ORANGE,
                damage, KcIds.id("goalkeeper_puck"), 80, false);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float ticks = clientTelegraphTicks(partialTick);
        float progress = telegraphProgress(partialTick);
        float y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), y, getZ());
        return switch (kind) {
            case CLEARANCE -> List.of(Mark.line(here, aimYaw(), 22.0f, 0.9f, progress, flash, 0f));
            case PAD_SLAM -> List.of(Mark.line(here, aimYaw(), 4.5f, 5.5f, progress, flash, 0f));
            case PENALTY -> List.of(Mark.fan(here, aimYaw(), 14.0f, 22.0f, progress, flash));
        };
    }
}
