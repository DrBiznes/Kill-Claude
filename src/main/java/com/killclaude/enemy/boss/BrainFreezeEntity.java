package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import org.joml.Vector3f;

/**
 * Brain Freeze, High Noon's boss (docs/BOSSES.md §36): an ice lolly in a block of ice. The light the mirrors send across the floor melts the
 * ice, and without it anybody can hit it. In round 2 it ices the mirrors over. In round 3 the sun itself goes from one mirror to the other.
 */
public class BrainFreezeEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 130;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    private static final double WALK = 0.1, KEEP_AWAY = 2.8;
    /** Ticks in the light until the ice is gone, round by round, and in the shade until all of it is back. */
    private static final int[] MELTS = {38, 46, 54};
    private static final int FREEZES = 240;
    /** How long the sun stays on one mirror in round 3. */
    private static final int SUN_STAYS = 200;

    private static final float BREATH_DAMAGE = 4, SPIKE_DAMAGE = 4, FROST_DAMAGE = 3, SNAP_DAMAGE = 5;
    private static final float BREATH_LENGTH = 8, BREATH_HALF = 35, SPIKE_RADIUS = 1.5f, FROST_HALF = 0.7f;
    private static final int SPIKES = 6, SPIKE_BEAT = 4;
    private static final double SPIKE_STEP = 2.6;

    /** @param anim its animations are {@code telegraph_<anim>} and {@code attack_<anim>} */
    enum Attack {
        /** Breathes cold over whoever is in front of it. */
        BREATH("breath", 22),
        /** Spikes of ice grow out of the floor in a row, one after the other. */
        SPIKES("spikes", 24),
        /** Ices over a mirror that shines. */
        FROST("frost", 30),
        /** Everything that isn't in the sun freezes. */
        SNAP("snap", 64);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, SHINE, MELTING, ICED, SUN;

        public Component text() {
            return Component.translatable("killclaude.boss.brain_freeze.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** The yard it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        double radius();

        /** Whether sunlight falls on somebody whose feet are here. */
        boolean lit(Vec3 at);

        int mirrors();

        /** Middle of a mirror. */
        Vec3 mirror(int i);

        /** Whether the sun falls straight on it. */
        boolean inSun(int mirror);

        /** Whether it sends light on. */
        boolean shines(int mirror);

        boolean frozen(int mirror);

        void freeze(int mirror, boolean ice);

        /** Turns them all back to where they pointed at first. */
        void scatter();

        /** Which mirrors the sun may fall on: all of them, or in turn one of them. */
        void sunMoves(boolean moves);

        /** The sun goes on to the next mirror, with a warning. */
        void moveSun();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_MELTED = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_CENTRE = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.VECTOR3);
    /** The mirror FROST goes to. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.VECTOR3);
    /** Up to two mirrors a cue is about. Height 0 is none. */
    private static final EntityDataAccessor<Vector3f> DATA_SHOW_A = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SHOW_B = SynchedEntityData.defineId(BrainFreezeEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private int attackIn = 40, restFor, actions, sunFor, frostAt;
    private double melted;
    private boolean inLight;

    public BrainFreezeEntity(EntityType<? extends BrainFreezeEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        arena.sunMoves(round() == ROUNDS);
    }

    /** Spawned without a room it stands in the sun as soon as somebody comes close, so that it can be beaten anywhere. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 12;
                }

                @Override
                public boolean lit(Vec3 at) {
                    return at.distanceTo(here) < 3;
                }

                @Override
                public int mirrors() {
                    return 0;
                }

                @Override
                public Vec3 mirror(int i) {
                    return here;
                }

                @Override
                public boolean inSun(int mirror) {
                    return false;
                }

                @Override
                public boolean shines(int mirror) {
                    return false;
                }

                @Override
                public boolean frozen(int mirror) {
                    return false;
                }

                @Override
                public void freeze(int mirror, boolean ice) {}

                @Override
                public void scatter() {}

                @Override
                public void sunMoves(boolean moves) {}

                @Override
                public void moveSun() {}
            };
        }
        return arena;
    }

    // ---------------------------------------------------------------- ice and light

    private boolean isUp() {
        return switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    private void tickIce() {
        if (!isUp()) {
            // Down it stays soft. Once it is up, all of the ice is back.
            melted = isDown() || getEnemyState() == EnemyState.BREAKING ? 1 : 0;
            inLight = false;
            return;
        }
        inLight = arena().lit(position());
        melted = Mth.clamp(melted + (inLight ? 1.0 / MELTS[round() - 1] : -1.0 / FREEZES), 0, 1);
        if (inLight && level() instanceof ServerLevel server) {
            if (tickCount % 2 == 0) server.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY(0.6), getZ(), 6, 0.9, 1, 0.9, 0);
            if (tickCount % 8 == 0) playEnemySound(SoundEvents.FIRE_EXTINGUISH, 0.7f, 1 + (float) melted * 0.6f);
        }
        if (melted >= 1) open();
    }

    private void open() {
        melted = 1;
        playEnemySound(SoundEvents.GLASS_BREAK, 1.8f, 0.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SPLASH, getX(), getY(0.4), getZ(), 60, 1, 1, 1, 0.2);
        shove(0);
        enter(EnemyState.STUNNED);
    }

    @Override
    public void forceDown() {
        if (isUp()) open();
    }

    private void tickSun() {
        if (round() < ROUNDS || !isUp()) return;
        boolean needed = attackKind() == Attack.SNAP && (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK);
        if (++sunFor < SUN_STAYS || needed) return;
        sunFor = 0;
        arena().moveSun();
    }

    // ---------------------------------------------------------------- the fight

    /** What it shows should do. This is for somebody who has been stuck for a minute. */
    @Override
    public int firstHintAfter() {
        return 1200;
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        sunFor = 0;
        melted = 0;
        // Every round begins with mirrors that have to be set.
        arena().scatter();
        for (int i = 0; i < arena().mirrors(); i++) arena().freeze(i, round == 2 && arena().inSun(i));
        arena().sunMoves(round == ROUNDS);
        next(ROUND_PAUSE);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        Arena room = arena();
        entityData.set(DATA_CENTRE, room.centre().toVector3f());
        if (isFreed()) {
            if (stateTicks == 1) {
                for (int i = 0; i < room.mirrors(); i++) room.freeze(i, false);
                room.sunMoves(false);
            }
            entityData.set(DATA_CUE, (byte) 0);
            entityData.set(DATA_MELTED, 1f);
            return;
        }
        if (getEnemyState() != EnemyState.SPAWNING) {
            tickIce();
            tickSun();
        }
        setPos(getX(), room.centre().y, getZ());
        lockTelegraph(aimYaw(), telegraphLength(), room.centre().y);
        entityData.set(DATA_MELTED, (float) melted);
        cue();
    }

    private void cue() {
        List<Vec3> show = new ArrayList<>();
        Cue cue = Cue.NONE;
        Arena room = arena();
        if (isUp()) {
            if (attackKind() == Attack.SNAP && getEnemyState() == EnemyState.TELEGRAPH) {
                cue = Cue.SUN;
                for (int i = 0; i < room.mirrors(); i++) if (room.inSun(i)) show.add(room.mirror(i));
            } else if (inLight) {
                cue = Cue.MELTING;
            } else {
                for (int i = 0; i < room.mirrors(); i++) if (room.frozen(i)) show.add(room.mirror(i));
                if (!show.isEmpty()) {
                    cue = Cue.ICED;
                } else if (sinceOpened() > 200) {
                    cue = Cue.SHINE;
                    for (int i = 0; i < room.mirrors(); i++) if (room.shines(i)) show.add(room.mirror(i));
                }
            }
        }
        entityData.set(DATA_CUE, (byte) cue.ordinal());
        entityData.set(DATA_SHOW_A, show.isEmpty() ? new Vector3f() : show.get(0).toVector3f());
        entityData.set(DATA_SHOW_B, show.size() < 2 ? new Vector3f() : show.get(1).toVector3f());
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                walk(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case BREATH -> {
                        if (ticks == 2) breathe();
                        if (ticks >= 14) rest(20);
                    }
                    case SPIKES -> spikes(ticks);
                    case FROST -> {
                        if (ticks == 2) frost();
                        if (ticks >= 12) rest(15);
                    }
                    case SNAP -> {
                        if (ticks == 2) snap();
                        if (ticks >= 20) rest(30);
                    }
                }
            }
            case RECOVER -> {
                walk(target);
                if (ticks >= restFor) next(new int[] {60, 40, 30}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                melted = 0;
                next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Straight at somebody, light or no light. It goes slower the softer it gets. */
    private void walk(@Nullable Player player) {
        if (player == null) return;
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length();
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 6);
        if (left <= KEEP_AWAY) return;
        Vec3 at = position().add(to.scale(Math.min(WALK * (1 - 0.7 * melted), left - KEEP_AWAY) / left)), centre = arena().centre();
        double out = Math.hypot(at.x - centre.x, at.z - centre.z), most = arena().radius() - 2;
        if (out > most) at = new Vec3(centre.x + (at.x - centre.x) / out * most, at.y, centre.z + (at.z - centre.z) / out * most);
        // Round the mirrors.
        for (int i = 0; i < arena().mirrors(); i++) {
            Vec3 mirror = arena().mirror(i);
            double dx = at.x - mirror.x, dz = at.z - mirror.z, away = Math.hypot(dx, dz);
            if (away < 1.9) at = away < 0.01 ? at.add(1.9, 0, 0) : new Vec3(mirror.x + dx / away * 1.9, at.y, mirror.z + dz / away * 1.9);
        }
        setPos(at.x, getY(), at.z);
    }

    /** From round 2 a mirror that shines comes first. Then every fourth one is the cold snap. */
    private Attack choose(Player player) {
        if (round() == 2 && tickCount >= frostAt && shining() >= 0) return Attack.FROST;
        if (round() > 1 && actions % 4 == 3 && anySun()) return Attack.SNAP;
        return distanceToSqr(player.getX(), getY(), player.getZ()) < 6 * 6 ? Attack.BREATH : Attack.SPIKES;
    }

    private boolean anySun() {
        for (int i = 0; i < arena().mirrors(); i++) if (arena().inSun(i)) return true;
        return false;
    }

    /** The nearest mirror that sends light on, or -1. */
    private int shining() {
        int best = -1;
        for (int i = 0; i < arena().mirrors(); i++) {
            if (arena().shines(i) && (best < 0 || distanceToSqr(arena().mirror(i)) < distanceToSqr(arena().mirror(best)))) best = i;
        }
        return best;
    }

    private void begin(Attack kind, Player player) {
        actions++;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        Vec3 at = player.position();
        if (kind == Attack.FROST) {
            at = arena().mirror(shining());
            entityData.set(DATA_SPOT, at.toVector3f());
            // Time to use the light before it comes for the next one.
            frostAt = tickCount + 280;
        }
        double dx = at.x - getX(), dz = at.z - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        faceYaw(yaw);
        lockTelegraph(yaw, kind == Attack.SNAP ? (float) arena().radius() : kind == Attack.FROST ? (float) Math.hypot(dx, dz) : BREATH_LENGTH, getY());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case BREATH -> SoundEvents.BREEZE_INHALE;
            case SPIKES -> SoundEvents.GLASS_PLACE;
            case FROST -> SoundEvents.POWDER_SNOW_STEP;
            case SNAP -> SoundEvents.BELL_RESONATE;
        }, 1.8f, kind == Attack.SNAP ? 0.7f : 1f);
    }

    // ---------------------------------------------------------------- attacks

    private boolean onFloor(Player player) {
        return isValidTarget(player) && player.getY() - arena().centre().y < 1.6;
    }

    private void hit(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("brain_freeze_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    private void breathe() {
        Vec3 way = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
            double away = to.length();
            if (!isValidTarget(player) || player.getY() - getY() > 3 || away > BREATH_LENGTH) continue;
            if (away > 1.2 && Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > BREATH_HALF) continue;
            hit(player, "breath", BREATH_DAMAGE, way.scale(0.8).add(0, 0.3, 0));
        }
        playEnemySound(SoundEvents.BREEZE_SHOOT, 1.6f, 0.6f);
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 40; i++) {
            Vec3 fly = dirOfYaw(aimYaw() + (random.nextFloat() * 2 - 1) * BREATH_HALF).scale(0.3 + random.nextDouble() * 0.4);
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.5 + random.nextDouble() * 1.5, getZ(), 0, fly.x, 0, fly.z, 1);
        }
    }

    private Vec3 spike(int i) {
        return position().add(dirOfYaw(aimYaw()).scale(2.2 + i * SPIKE_STEP));
    }

    private void spikes(int ticks) {
        if (ticks % SPIKE_BEAT == 1 && ticks / SPIKE_BEAT < SPIKES) {
            Vec3 at = spike(ticks / SPIKE_BEAT);
            for (Player player : level().players()) {
                if (!onFloor(player) || Math.hypot(player.getX() - at.x, player.getZ() - at.z) > SPIKE_RADIUS + 0.2) continue;
                hit(player, "spikes", SPIKE_DAMAGE, new Vec3(0, 0.55, 0));
            }
            if (level() instanceof ServerLevel server) {
                server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.ICE.defaultBlockState()), at.x, at.y + 0.6, at.z, 30, 0.5, 0.6, 0.5, 0.1);
                level().playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, getSoundSource(), 1f, 1.2f + ticks * 0.02f);
            }
        }
        if (ticks >= SPIKES * SPIKE_BEAT + 6) rest(20);
    }

    /** The mirror it went for, and whoever stands between. */
    private void frost() {
        Vec3 to = new Vec3(entityData.get(DATA_SPOT)), way = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            Vec3 at = player.position().subtract(position());
            double ahead = at.x * way.x + at.z * way.z, aside = Math.abs(at.x * way.z - at.z * way.x);
            if (onFloor(player) && ahead > 0 && ahead < telegraphLength() && aside < FROST_HALF + 0.3) hit(player, "frost", FROST_DAMAGE, new Vec3(0, 0.35, 0));
        }
        for (int i = 0; i < arena().mirrors(); i++) if (arena().mirror(i).distanceTo(to) < 1) arena().freeze(i, true);
        if (!(level() instanceof ServerLevel server)) return;
        for (double d = 1; d < telegraphLength(); d += 0.6) server.sendParticles(ParticleTypes.SNOWFLAKE, getX() + way.x * d, getY() + 1.2, getZ() + way.z * d, 3, 0.15, 0.15, 0.15, 0.01);
        playEnemySound(SoundEvents.BREEZE_SHOOT, 1.6f, 1.3f);
    }

    private void snap() {
        Vec3 centre = arena().centre();
        for (Player player : level().players()) {
            if (!isValidTarget(player) || Math.hypot(player.getX() - centre.x, player.getZ() - centre.z) > arena().radius() + 1 || Math.abs(player.getY() - centre.y) > 8) continue;
            if (arena().lit(player.position())) continue;
            hit(player, "snap", SNAP_DAMAGE, new Vec3(0, 0.3, 0));
        }
        playEnemySound(SoundEvents.PLAYER_HURT_FREEZE, 2f, 0.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SNOWFLAKE, centre.x, centre.y + 1, centre.z, 250, arena().radius() * 0.5, 0.6, arena().radius() * 0.5, 0.03);
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        EnemyState state = getEnemyState();
        boolean telling = state == EnemyState.TELEGRAPH;
        Attack kind = attackKind();
        if (!telling && !(state == EnemyState.ATTACK && kind == Attack.SPIKES)) return List.of();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick), y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), y, getZ());
        return switch (kind) {
            case BREATH -> List.of(Mark.fan(here, aimYaw(), BREATH_LENGTH, BREATH_HALF, progress, flash));
            case SPIKES -> {
                List<Mark> out = new ArrayList<>();
                for (int i = telling ? 0 : Mth.ceil((ticks - 1) / SPIKE_BEAT); i < SPIKES; i++) {
                    Vec3 at = spike(i);
                    out.add(Mark.disc(new Vec3(at.x, y, at.z), SPIKE_RADIUS, progress, flash, 0));
                }
                yield out;
            }
            case FROST -> List.of(Mark.line(here, aimYaw(), telegraphLength(), FROST_HALF, progress, flash, 0));
            case SNAP -> {
                Vector3f centre = entityData.get(DATA_CENTRE);
                yield List.of(Mark.disc(new Vec3(centre.x, y, centre.z), telegraphLength(), progress, flash, 0));
            }
        };
    }

    /** How much of its ice is gone, 0 to 1. */
    public float melted() {
        return entityData.get(DATA_MELTED);
    }

    public Cue shownCue() {
        return Cue.values()[entityData.get(DATA_CUE)];
    }

    /** The mirrors that cue is about. */
    public List<Vec3> shown() {
        List<Vec3> out = new ArrayList<>();
        for (Vector3f at : List.of(entityData.get(DATA_SHOW_A), entityData.get(DATA_SHOW_B))) if (at.y != 0) out.add(new Vec3(at));
        return out;
    }

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    /** For the robot's log. */
    public String attackShown() {
        return attackKind().name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_CUE, (byte) 0);
        builder.define(DATA_MELTED, 0f);
        builder.define(DATA_CENTRE, new Vector3f());
        builder.define(DATA_SPOT, new Vector3f());
        builder.define(DATA_SHOW_A, new Vector3f());
        builder.define(DATA_SHOW_B, new Vector3f());
    }

    @Override
    protected String attackName() {
        return "breath";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("breath", "spikes", "frost", "snap");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
