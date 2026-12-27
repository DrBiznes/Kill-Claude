package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The High Striker, the Drop Tower's boss (docs/BOSSES.md §11): a strength machine whose bell only rings when someone
 * lands on its pad from high enough. It waits below whichever stand you are on.
 */
public class HighStrikerEntity extends BossEntity {
    public static final double HP_PER_ROUND = 130;
    /** The middle of the pad, in front of it, and how far from there still counts as on it. */
    public static final double PAD = 2.5;
    private static final double PAD_RADIUS = 1.7;

    private static final int HAMMER_TELEGRAPH = 18;    // 0.9 s
    private static final int PUCKS_TELEGRAPH = 18;     // 0.9 s
    private static final int GUST_TELEGRAPH = 20;      // 1.0 s
    private static final float HAMMER_DAMAGE = 5f, PUCK_DAMAGE = 3f;
    private static final double HAMMER_REACH = 5, PUCK_FALL = 9;
    private static final int HAMMER_TICKS = 12, PUCKS_TICKS = 10, GUST_TICKS = 40;
    private static final int RECOVER_TICKS = 16, RING_TICKS = 20, STUN_TICKS = 140, ROUND_PAUSE = 40;
    /** This much below the lit stand is still high enough. */
    private static final double SLACK = 1.5;
    /** Above the deck by more than this, a player is up on a stand or on the way there. */
    private static final double UP = 3.5;
    private static final double SPEED = 0.28;
    /** What a gust adds to a player's speed each tick, on the ground and in the air. */
    private static final double GUST_GROUND = 0.055, GUST_AIR = 0.018;

    enum Attack { HAMMER, PUCKS, GUST }

    /** The deck it fights on, in world coordinates. */
    public interface Arena {
        /** On the deck. */
        Vec3 middle();

        /** How far from the middle it may go. */
        double reach();

        /** Middles of the stands, on their floors, lowest first. */
        List<Vec3> stands();

        /** Lights one stand and darkens the others; -1 for none. */
        void light(int stand);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(HighStrikerEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int restUntil;
    private int actions;
    private int side = 1;
    private final List<Vec3> marks = new ArrayList<>();
    /** The highest each player has been since they last stood on something, and where they were a tick ago. */
    private final Map<UUID, Double> peaks = new HashMap<>(), heights = new HashMap<>();

    public HighStrikerEntity(EntityType<? extends HighStrikerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        if (!isFreed()) arena.light(round() - 1);
    }

    /** Spawned without a room, a fall of six blocks will do. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            this.arena = new Arena() {
                @Override
                public Vec3 middle() {
                    return here;
                }

                @Override
                public double reach() {
                    return 9;
                }

                @Override
                public List<Vec3> stands() {
                    return List.of(here.add(0, 6, 0));
                }

                @Override
                public void light(int stand) {}
            };
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.actions = 0;
        arena().light(round - 1);
        rest(ROUND_PAUSE);
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        this.restUntil = tickCount + ticks;
    }

    /** How far someone has to fall in this round. */
    private double needed() {
        List<Vec3> stands = arena().stands();
        return stands.get(Math.min(round(), stands.size()) - 1).y - arena().middle().y - SLACK;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) blow();
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (watchPad(state)) return;
        switch (state) {
            case IDLE -> {
                if (this.target != null) startRound(round());
            }
            case MOVE, OPEN -> {
                if (this.target == null) return;
                if (tickCount >= this.restUntil) {
                    begin(this.target);
                    return;
                }
                boolean there = approach(this.target);
                boolean up = isUp(this.target);
                EnemyState now = there && up ? EnemyState.OPEN : EnemyState.MOVE;
                if (now != state) enter(now);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.PUCKS && ticks % 2 == 0) markSpots();
                if (attackKind() == Attack.GUST) streaks(2);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().name().toLowerCase(Locale.ROOT));
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (ticks < RECOVER_TICKS) return;
                if (round() >= ROUNDS) this.side = -this.side;
                rest(new int[] {45, 40, 40}[round() - 1]);
                enter(EnemyState.MOVE);
            }
            case YANKED -> {
                if (ticks == 5) ring();
                if (ticks >= RING_TICKS) enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) startRound(round());
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private boolean isUp(Player player) {
        return player.getY() > arena().middle().y + UP;
    }

    /** Below the stand the player is on, pad under its edge, or else a few steps from them. @return true once there */
    private boolean approach(Player player) {
        Vec3 middle = arena().middle();
        Vec3 goal;
        float yaw;
        if (isUp(player)) {
            Vec3 stand = arena().stands().stream().min(Comparator.comparingDouble(s -> flat(s.subtract(player.position())).lengthSqr())).orElseThrow();
            Vec3 in = flat(middle.subtract(stand)).normalize();
            // In round 3 it won't stay in one place: now one corner of the edge, now the other.
            if (round() >= ROUNDS) in = in.yRot(this.side * 0.42f);
            // Off the edge of a stand seven across, and two blocks on.
            double edge = 3.5 / Math.max(Math.abs(in.x), Math.abs(in.z)) + 1.9;
            goal = stand.add(in.scale(edge + PAD));
            yaw = yawOf(-in.x, -in.z);
        } else {
            Vec3 away = flat(position().subtract(player.position()));
            double far = away.length();
            goal = far > 4.5 || far < 2 ? player.position().add((far < 0.1 ? dirOfYaw(getYRot()) : away.scale(1 / far)).scale(4)) : position();
            yaw = yawOf(-away.x, -away.z);
        }
        Vec3 out = flat(goal.subtract(middle));
        if (out.length() > arena().reach()) out = out.normalize().scale(arena().reach());
        boolean there = glide(middle.add(out), SPEED);
        turnTo(yaw, 8);
        return there && Mth.degreesDifferenceAbs(yaw, getYRot()) < 3;
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    // ---------------------------------------------------------------- the pad

    /** Where to land. */
    public Vec3 pad() {
        return position().add(dirOfYaw(getYRot()).scale(PAD));
    }

    private boolean offering(EnemyState state) {
        return switch (state) {
            case MOVE, OPEN, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** @return true if someone just rang the bell */
    private boolean watchPad(EnemyState state) {
        Vec3 pad = pad();
        boolean offering = offering(state);
        if (offering && tickCount % 5 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WAX_ON, pad.x, pad.y + 0.5, pad.z, 2, 0.6, 0.1, 0.6, 0.02);
        for (Player player : level().players()) {
            if (!isValidTarget(player) || distanceToSqr(player) > 40 * 40) continue;
            UUID id = player.getUUID();
            double y = player.getY(), peak = Math.max(y, this.peaks.getOrDefault(id, y));
            boolean falling = y < this.heights.getOrDefault(id, y) - 0.05;
            boolean over = Math.hypot(player.getX() - pad.x, player.getZ() - pad.z) <= PAD_RADIUS;
            this.heights.put(id, y);
            // Landing on the pad never hurts, however the game's own reckoning of the fall is timed.
            if (offering && over && y < pad.y + 7) player.resetFallDistance();
            if (offering && over && falling && y <= pad.y + 1.5 && peak - pad.y > 2) {
                this.peaks.put(id, y);
                if (peak - pad.y >= needed()) {
                    land(player);
                    return true;
                }
                buzz(player);
                continue;
            }
            this.peaks.put(id, player.onGround() ? y : peak);
        }
        return false;
    }

    private void land(Player player) {
        enter(EnemyState.YANKED);
        Vec3 out = dirOfYaw(getYRot());
        player.setDeltaMovement(out.x * 0.35, 0.55, out.z * 0.35);
        player.hurtMarked = true;
        player.resetFallDistance();
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.5f, 0.9f);
    }

    private void ring() {
        playEnemySound(SoundEvents.BELL_BLOCK, 2.5f, 1f);
        playEnemySound(SoundEvents.BELL_RESONATE, 1.6f, 1.2f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 6.4, getZ(), 40, 0.3, 0.3, 0.3, 0.2);
    }

    /** Not from high enough: the puck gives up halfway. */
    private void buzz(Player player) {
        playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.6f, 0.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 4, getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.boss.high_striker.low"), true);
    }

    @Override
    public void forceDown() {
        if (offering(getEnemyState())) enter(EnemyState.YANKED);
    }

    // ---------------------------------------------------------------- attacks

    private void begin(Player player) {
        this.actions++;
        boolean gust = round() > 1 && this.actions % (round() == 2 ? 3 : 2) == 0;
        boolean near = !isUp(player) && flat(player.position().subtract(position())).length() < HAMMER_REACH + 0.5;
        Attack kind = gust ? Attack.GUST : near ? Attack.HAMMER : Attack.PUCKS;
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        this.marks.clear();
        if (kind == Attack.PUCKS) {
            for (Player each : level().players()) if (isValidTarget(each) && distanceToSqr(each) < 40 * 40) mark(each, Vec3.ZERO);
            while (this.marks.size() < 3) mark(player, new Vec3((this.random.nextDouble() - 0.5) * 6, 0, (this.random.nextDouble() - 0.5) * 6));
        }
        lockTelegraph(getYRot(), (float) HAMMER_REACH, arena().middle().y + 0.02);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.name().toLowerCase(Locale.ROOT));
        playEnemySound(kind == Attack.GUST ? SoundEvents.BREEZE_INHALE : kind == Attack.HAMMER ? SoundEvents.PISTON_CONTRACT : SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.6f, 0.8f);
    }

    /** On whatever floor is under them: deck or stand. */
    private void mark(Player player, Vec3 off) {
        double y = findFloorY(player.getX(), player.getY() + 0.5, player.getZ(), 20);
        this.marks.add(new Vec3(player.getX() + off.x, Double.isNaN(y) ? player.getY() : y, player.getZ() + off.z));
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case HAMMER -> {
                if (ticks == 2) hammer();
                if (ticks >= HAMMER_TICKS) enter(EnemyState.RECOVER);
            }
            case PUCKS -> {
                if (ticks == 2) {
                    this.marks.forEach(this::dropPuck);
                    playEnemySound(SoundEvents.CROSSBOW_SHOOT, 1.4f, 0.7f);
                }
                if (ticks >= PUCKS_TICKS) enter(EnemyState.RECOVER);
            }
            case GUST -> {
                streaks(6);
                if (ticks % 10 == 1) playEnemySound(SoundEvents.BREEZE_IDLE_GROUND, 1.6f, 0.7f);
                if (ticks >= GUST_TICKS) enter(EnemyState.RECOVER);
            }
        }
    }

    private void hammer() {
        if (!(level() instanceof ServerLevel server)) return;
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.6f, 0.7f);
        for (int i = 0; i < 40; i++) {
            Vec3 way = dirOfYaw(i * 9);
            server.sendParticles(ParticleTypes.CLOUD, getX() + way.x * 1.6, getY() + 0.15, getZ() + way.z * 1.6, 0, way.x, 0.02, way.z, 0.4);
        }
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (!isValidTarget(player) || away > HAMMER_REACH || Math.abs(to.y) > 1.6) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_HIGH_STRIKER_HAMMER, DamageEvent.Kind.MELEE, HAMMER_DAMAGE)
                    .knockback(new Vec3(to.x / Math.max(away, 0.1) * 0.5, 0.45, to.z / Math.max(away, 0.1) * 0.5)));
        }
    }

    private void markSpots() {
        if (!(level() instanceof ServerLevel server)) return;
        for (Vec3 mark : this.marks) {
            for (int i = 0; i < 10; i++) {
                double a = i / 10.0 * Math.PI * 2;
                server.sendParticles(ParticleTypes.END_ROD, mark.x + Math.cos(a) * 1.1, mark.y + 0.15, mark.z + Math.sin(a) * 1.1, 1, 0, 0, 0, 0);
            }
        }
    }

    private void dropPuck(Vec3 mark) {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 5; i++) {
            double a = i / 4.0 * Math.PI * 2, r = i == 4 ? 0 : 0.7;
            EnemyProjectiles.spawn(server, this, mark.add(Math.cos(a) * r, PUCK_FALL, Math.sin(a) * r), new Vec3(0, -1, 0), 12, ProjectileColor.ORANGE, PUCK_DAMAGE,
                    KcIds.ATK_HIGH_STRIKER_PUCK, Mth.ceil(PUCK_FALL / 0.6) + 2);
        }
    }

    /** Wind you can see, at the deck and at the height of every player. */
    private void streaks(int count) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (distanceToSqr(player) > 40 * 40) continue;
            for (int i = 0; i < count; i++) {
                Vec3 at = player.position().add((this.random.nextDouble() - 0.5) * 14, this.random.nextDouble() * 3, (this.random.nextDouble() - 0.5) * 14);
                server.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, dir.x, 0, dir.z, 0.6);
            }
        }
    }

    /** Players move themselves, so each client pushes its own. */
    private void blow() {
        if (getEnemyState() != EnemyState.ATTACK || attackKind() != Attack.GUST) return;
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (!player.isLocalPlayer() || player.isSpectator() || player.getAbilities().flying || distanceToSqr(player) > 30 * 30) continue;
            player.addDeltaMovement(dir.scale(player.onGround() ? GUST_GROUND : GUST_AIR));
        }
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    /** For the robot's pictures. */
    public String attackShown() {
        return attackKind().name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "hammer";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("hammer", "pucks", "gust");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case HAMMER -> HAMMER_TELEGRAPH;
            case PUCKS -> PUCKS_TELEGRAPH;
            case GUST -> GUST_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.HAMMER ? TelegraphShape.FAN : TelegraphShape.NONE;
    }

    /** A disc all the way round. */
    @Override
    public float telegraphHalfWidth() {
        return 180;
    }
}
