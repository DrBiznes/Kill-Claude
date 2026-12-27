package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTarget;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Catherine Wheel, a boss of The Firework Shed (docs/BOSSES.md §18). It never stops rolling round its track, so a keg has to go
 * off at the moment it comes by. From round 2 it turns round, in round 3 it also cuts across the middle.
 */
public class CatherineWheelEntity extends BossEntity implements KegTarget {
    public static final double HP_PER_ROUND = 130;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    /** Blocks a tick, by round. */
    private static final double[] ROLL = {0.30, 0.36, 0.40};
    private static final double DASH = 0.85;
    private static final float ROLL_DAMAGE = 4f, SPARK_DAMAGE = 3f;
    /** Who it ran over is left alone for this long. */
    private static final int MERCY = 25;
    private static final float SPARK_ANGLE = 40, DASH_HALF_WIDTH = 1.3f;
    /** It goes across only where it keeps this far from every pillar. */
    private static final double PILLAR_ROOM = 2.4;

    private enum Attack {
        SPARKS(12), TURN(16), DASH(24);

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }

        String anim() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * The room it fights in, in world coordinates.
     *
     * @param centre  middle of the track, at foot height
     * @param radius  of the track's middle line
     * @param pillars what stands inside the track
     */
    public record Arena(Vec3 centre, double radius, List<Vec3> pillars) {}

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(CatherineWheelEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    /** Which way round: 1 or -1. */
    private int way = 1;
    private int attackIn = 60;
    private int actions;
    /** Where it is going while it is off its track. */
    private Vec3 across = Vec3.ZERO;
    private final Map<UUID, Integer> spared = new HashMap<>();

    public CatherineWheelEntity(EntityType<? extends CatherineWheelEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room, it lays a track of its own beside it. */
    private Arena arena() {
        if (arena == null) arena = new Arena(new Vec3(getX() - 9, floorBelow(), getZ()), 9, List.of());
        return arena;
    }

    // ---------------------------------------------------------------- opened

    @Override
    public void onKeg(Vec3 at, @Nullable ServerPlayer by) {
        forceDown();
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                playEnemySound(SoundEvents.BELL_BLOCK, 1.6f, 0.8f);
                playEnemySound(SoundEvents.GRINDSTONE_USE, 1.4f, 0.5f);
                shove(0);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
        next(ROUND_PAUSE);
    }

    /** Back to rolling round, or first straight on to the track if it is off it. */
    private void next(int in) {
        attackIn = in;
        enter(offTrack() ? EnemyState.RECOVER : EnemyState.MOVE);
        if (getEnemyState() == EnemyState.RECOVER) triggerAction("attack_dash");
    }

    private boolean offTrack() {
        return Math.abs(fromCentre().length() - arena().radius) > 0.5;
    }

    private Vec3 fromCentre() {
        return position().subtract(arena().centre).multiply(1, 0, 1);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(60);
            }
            case MOVE -> {
                roll();
                if (target != null && ticks >= attackIn) choose(target);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.SPARKS) roll();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim());
                if (attackKind() == Attack.TURN) way = -way;
                if (attackKind() == Attack.DASH) playEnemySound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 2f, 0.7f);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case SPARKS -> {
                        if (ticks == 2) sparks();
                        roll();
                        if (ticks >= 10) next(round() == 1 ? 45 : 30);
                    }
                    case TURN -> {
                        roll();
                        if (ticks >= 8) next(25);
                    }
                    case DASH -> {
                        if (cross()) next(35);
                    }
                }
            }
            case RECOVER -> {
                if (across == Vec3.ZERO) across = fromCentre().lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : fromCentre().normalize().scale(fromCentre().length() > arena().radius ? -1 : 1);
                if (cross()) next(35);
            }
            case STUNNED -> {
                if (ticks % 4 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(0.6), getZ(), 2, 0.4, 0.3, 0.4, 0.02);
                if (ticks >= STUN_TICKS) next(25);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** One tick round the track. */
    private void roll() {
        Vec3 out = fromCentre();
        double a = Math.atan2(out.z, out.x) + way * ROLL[round() - 1] / arena().radius;
        Vec3 to = arena().centre.add(Math.cos(a) * arena().radius, 0, Math.sin(a) * arena().radius);
        go(to, new Vec3(-Math.sin(a) * way, 0, Math.cos(a) * way));
    }

    /** One tick straight on. @return true once it is on the track again */
    private boolean cross() {
        Vec3 before = fromCentre(), after = before.add(across.scale(DASH));
        double r = arena().radius;
        // On its way out over the line, and not still leaving the side it came from.
        boolean there = after.length() >= r && before.length() < r && after.dot(across) > 0 || before.length() > r + 0.5 && after.length() <= r;
        if (there) after = after.normalize().scale(r);
        go(arena().centre.add(after), across);
        if (there) across = Vec3.ZERO;
        return there;
    }

    private void go(Vec3 to, Vec3 facing) {
        setPos(to.x, to.y, to.z);
        faceYaw(yawOf(facing.x, facing.z));
        if (!(level() instanceof ServerLevel server)) return;
        if (tickCount % 2 == 0) server.sendParticles(ParticleTypes.FIREWORK, to.x - facing.x * 1.5, to.y + 0.3, to.z - facing.z * 1.5, 3, 0.2, 0.2, 0.2, 0.04);
        if (tickCount % 8 == 0) playEnemySound(SoundEvents.GRINDSTONE_USE, 0.5f, 1.4f);
        for (Player player : server.players()) {
            if (!isValidTarget(player) || spared.getOrDefault(player.getUUID(), 0) > tickCount || !player.getBoundingBox().intersects(getBoundingBox())) continue;
            spared.put(player.getUUID(), tickCount + MERCY);
            // Off to the side they are on, out of its way.
            Vec3 off = player.position().subtract(to).multiply(1, 0, 1), side = new Vec3(facing.z, 0, -facing.x);
            side = off.dot(side) < 0 ? side.scale(-1) : side;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("catherine_wheel_roll"), DamageEvent.Kind.MELEE, ROLL_DAMAGE).knockback(side.scale(0.8).add(0, 0.35, 0)));
        }
        // One that stands in its way is knocked aside, and goes off behind it.
        for (KegEntity keg : server.getEntitiesOfClass(KegEntity.class, getBoundingBox().inflate(0.2), k -> !k.isLit())) {
            Vec3 in = arena().centre.subtract(keg.position()).multiply(1, 0, 1);
            keg.light(null, (in.lengthSqr() < 0.01 ? Vec3.ZERO : in.normalize().scale(0.4)).add(0, 0.3, 0));
        }
    }

    private void choose(Player player) {
        Attack kind = switch (round()) {
            case 1 -> Attack.SPARKS;
            case 2 -> actions % 3 == 1 ? Attack.TURN : Attack.SPARKS;
            default -> actions % 4 == 1 ? Attack.DASH : actions % 4 == 3 ? Attack.TURN : Attack.SPARKS;
        };
        Vec3 line = fromCentre().scale(-1).normalize();
        // It rolls on until it has a clear way.
        if (kind == Attack.DASH && arena().pillars.stream().anyMatch(p -> {
            Vec3 to = p.subtract(arena().centre);
            return Math.abs(to.x * line.z - to.z * line.x) < PILLAR_ROOM;
        })) return;
        actions++;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        if (kind == Attack.DASH) across = line;
        Vec3 aim = kind == Attack.DASH ? line : player.position().subtract(position());
        float yaw = yawOf(aim.x, aim.z);
        lockTelegraph(yaw, kind == Attack.DASH ? (float) arena().radius * 2 : kind == Attack.SPARKS ? 5 : 0, arena().centre.y);
        if (kind == Attack.DASH) faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim());
        playEnemySound(switch (kind) {
            case SPARKS -> SoundEvents.TNT_PRIMED;
            case TURN -> SoundEvents.GRINDSTONE_USE;
            case DASH -> SoundEvents.RAVAGER_ROAR;
        }, 1.4f, kind == Attack.DASH ? 1.4f : 1f);
    }

    /** At one player, and in the last round all round. */
    private void sparks() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, 0.2, 0);
        List<Vec3> ways = round() == ROUNDS ? ProjectilePatterns.ring(16, aimYaw())
                : java.util.stream.IntStream.range(0, 3 + 2 * round()).mapToObj(i -> dirOfYaw(aimYaw() + SPARK_ANGLE * (2f * i / (2 + 2 * round()) - 1))).toList();
        for (Vec3 way : ways) EnemyProjectiles.spawn(server, this, from.add(way.scale(1.5)), way, 8, ProjectileColor.BLUE, SPARK_DAMAGE, KcIds.id("catherine_wheel_sparks"), 60, true);
        playEnemySound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, 1.3f);
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    /** For the robot's log. */
    public String attackShown() {
        return attackKind().anim();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "sparks";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("sparks", "turn", "dash");
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("dash");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case SPARKS -> TelegraphShape.FAN;
            case TURN -> TelegraphShape.RING;
            case DASH -> TelegraphShape.LINE;
        };
    }

    @Override
    public float telegraphHalfWidth() {
        return attackKind() == Attack.DASH ? DASH_HALF_WIDTH : SPARK_ANGLE;
    }
}
