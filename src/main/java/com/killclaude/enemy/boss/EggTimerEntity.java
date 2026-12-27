package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Egg Timer, The Hourglass's boss (docs/BOSSES.md §26). It is too fat for the neck of the glass: whoever has it standing on the
 * ring in the middle when the sand runs out has it stuck. In rounds 1 and 2 players run the glass out themselves, with a wheel on
 * the wall. In round 3 it runs out by itself, again and again.
 */
public class EggTimerEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 130;
    /** How far from the middle still counts as on the ring. The ring itself is drawn half a block wider. */
    public static final double RING = 3.5;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 60;
    /** How long the glass takes to run out after a wheel, by itself in round 3, and to fill again. */
    static final int RUN = 60, RUN_ALONE = 240, FILL = 120;
    private static final int EMPTY_WAIT = 40, FULL_WAIT = 60;
    /** After a wheel is turned it can still step onto the ring this long. */
    private static final int LATE = 10;
    /** So long before the glass runs out by itself it does nothing but walk, so that it can be led. */
    static final int LED = 80;
    private static final double SINKS = 1.2;
    private static final double[] WALK = {0.12, 0, 0.13};
    private static final double KEEP_AWAY = 2.4;

    private static final float HAND_DAMAGE = 4, TICK_DAMAGE = 4, HOP_DAMAGE = 5, BUZZ_DAMAGE = 3;
    private static final int[] HANDS = {1, 2, 2}, HAND_TURN = {90, 120, 110}, BEATS = {2, 3, 4};
    /** The hand is this high: a jump clears it. */
    private static final double HAND_HEIGHT = 0.55, HAND_FROM = 1.6;
    private static final int BEAT = 18, FLIGHT = 14, HOP_REST = 45;
    private static final float HOP_RADIUS = 3.2f, BUZZ_RADIUS = 4;

    /** @param anim its animations are {@code telegraph_<anim>} and {@code attack_<anim>} */
    enum Attack {
        /** A clock hand sweeps round the whole room. Jump it. */
        HAND("hand", 22),
        /** The floor strikes like a clock: every other hour, then the hours between. Step across. */
        TICK("tick", 22),
        /** Jumps to where somebody stood. */
        HOP("hop", 24),
        /** Rings at whoever stays close. */
        BUZZ("buzz", 16);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    private enum Glass { FULL, RUNNING, EMPTY, FILLING }

    /** What it wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, LURE, TURN, HOLD;

        public boolean isNow() {
            return this == TURN || this == HOLD;
        }

        public Component text() {
            return Component.translatable("killclaude.boss.egg_timer.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** The glass it fights in, in world coordinates. */
    public interface Arena {
        /** Over the neck. Its height doesn't matter. */
        Vec3 centre();

        /** From the middle to the wall while the glass is full. */
        double radius();

        /** Where feet stand on the sand right now. */
        double floor();

        /** Lets the sand out, or fills it up, in this many ticks. */
        void run(boolean out, int ticks);

        /** It is free: the glass belongs to the room again. */
        void done();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_BEAT = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_HAND = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_CENTRE = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(EggTimerEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private Glass glass = Glass.FULL;
    private int glassTicks, glassLasts;
    private boolean caught, released, buzzed;
    private int attackIn = 40, restFor, actions, near;
    private double sunk;
    private Vec3 from = Vec3.ZERO;
    private int turnsRight = 1;
    private final Map<UUID, Integer> struck = new HashMap<>();

    public EggTimerEntity(EntityType<? extends EggTimerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room, its floor stays where it is and only the glass's clock runs. */
    public Arena arena() {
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
                public double floor() {
                    return here.y;
                }

                @Override
                public void run(boolean out, int ticks) {}

                @Override
                public void done() {}
            };
        }
        return arena;
    }

    // ---------------------------------------------------------------- the glass

    private double fromMiddle() {
        Vec3 centre = arena().centre();
        return Math.hypot(getX() - centre.x, getZ() - centre.z);
    }

    public boolean isOnRing() {
        return fromMiddle() <= RING;
    }

    private boolean isUp() {
        return switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** Somebody turned a wheel. @return whether that did anything */
    public boolean wheel() {
        if (round() >= ROUNDS || glass != Glass.FULL || !isUp()) return false;
        runOut(RUN);
        playEnemySound(SoundEvents.SAND_BREAK, 2f, 0.6f);
        return true;
    }

    private void runOut(int ticks) {
        arena().run(true, ticks);
        glass(Glass.RUNNING, ticks);
    }

    private void fill() {
        arena().run(false, FILL);
        glass(Glass.FILLING, FILL);
    }

    private void glass(Glass to, int lasts) {
        glass = to;
        glassTicks = 0;
        glassLasts = lasts;
    }

    private void tickGlass() {
        glassTicks++;
        int left = glassLasts - glassTicks;
        switch (glass) {
            case FULL -> {
                if (round() == ROUNDS && isUp() && left <= 0) runOut(RUN_ALONE);
            }
            case RUNNING -> {
                boolean alone = round() == ROUNDS;
                if (!caught && isUp() && isOnRing() && (alone ? left <= 5 : glassTicks <= LATE)) getStuck();
                if (alone && left < LED && left % 20 == 0) playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 2f, 0.8f + 0.4f * (1 - left / (float) LED));
                if (left <= 0) glass(Glass.EMPTY, EMPTY_WAIT);
            }
            case EMPTY -> {
                // Stuck, it plugs the neck for as long as it takes.
                if (left <= 0 && isUp()) {
                    caught = false;
                    fill();
                }
            }
            case FILLING -> {
                if (left <= 0) glass(Glass.FULL, FULL_WAIT);
            }
        }
        if (caught && glass == Glass.EMPTY && getEnemyState() == EnemyState.YANKED) {
            playEnemySound(SoundEvents.BELL_BLOCK, 1.8f, 0.6f);
            shove(0);
            enter(EnemyState.STUNNED);
        }
    }

    private void getStuck() {
        caught = true;
        enter(EnemyState.YANKED);
        playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 1.6f, 1.4f);
    }

    @Override
    public void forceDown() {
        if (!isUp()) return;
        getStuck();
        if (glass == Glass.EMPTY) return;
        runOut(20);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
        next(ROUND_PAUSE);
    }

    private void next(int in) {
        attackIn = in;
        near = 0;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        Vec3 centre = arena().centre();
        double floor = arena().floor();
        entityData.set(DATA_CENTRE, centre.toVector3f());
        if (getEnemyState() != EnemyState.SPAWNING && !isFreed()) tickGlass();
        if (isFreed()) {
            free();
            return;
        }
        sunk = Mth.approach((float) sunk, caught && !isUp() ? (float) SINKS : 0, 0.12f);
        boolean inAir = getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.HOP && stateTicks < FLIGHT;
        if (!inAir) setPos(getX(), floor - sunk, getZ());
        lockTelegraph(aimYaw(), (float) arena().radius(), floor);
        entityData.set(DATA_CUE, (byte) cue().ordinal());
        if (glass == Glass.RUNNING && tickCount % 2 == 0) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), centre.x, floor + 0.3, centre.z, 14, RING * 0.6, 0.2, RING * 0.6, 0);
        }
    }

    private void free() {
        if (released) return;
        if (glass == Glass.EMPTY || glass == Glass.RUNNING) {
            fill();
            return;
        }
        // It rides up with the sand, then the room has its glass back.
        if (++glassTicks < glassLasts && glass == Glass.FILLING) {
            setPos(getX(), arena().floor(), getZ());
            return;
        }
        released = true;
        arena().done();
    }

    @Override
    protected void tickFreed(int ticks) {
        if (released) super.tickFreed(ticks);
    }

    @Override
    public boolean isDone() {
        return isFreed() && released;
    }

    private Cue cue() {
        if (!isUp()) return Cue.NONE;
        if (round() == ROUNDS) {
            if (glass == Glass.RUNNING && glassLasts - glassTicks <= LED) return Cue.HOLD;
        } else if (glass == Glass.FULL && isOnRing()) {
            return Cue.TURN;
        }
        return sinceOpened() > 160 ? Cue.LURE : Cue.NONE;
    }

    /** The glass is about to run out by itself: nothing but walking. */
    private boolean isLed() {
        return round() == ROUNDS && glass == Glass.RUNNING && glassLasts - glassTicks <= LED + 20;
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
                near = distanceToSqr(target.getX(), getY(), target.getZ()) < 3.4 * 3.4 ? near + 1 : 0;
                if (!isLed() && (ticks >= attackIn || isCrowded())) begin(choose(), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case HAND -> sweep(ticks);
                    case TICK -> strike(ticks);
                    case HOP -> hop(ticks);
                    case BUZZ -> {
                        if (ticks == 2) buzz();
                        if (ticks >= 12) rest(20);
                    }
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) next(round() == 2 ? 15 : 55);
            }
            case YANKED -> {
                Vec3 centre = arena().centre();
                glide(new Vec3(centre.x, getY(), centre.z), 0.15);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private void walk(Player player) {
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length(), speed = WALK[round() - 1];
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 7);
        if (left <= KEEP_AWAY || speed == 0) return;
        Vec3 at = inside(position().add(to.scale(Math.min(speed, left - KEEP_AWAY) / left)), 2);
        setPos(at.x, getY(), at.z);
    }

    /** The same spot, no closer than this to the wall. The glass narrows towards the neck. */
    private Vec3 inside(Vec3 at, double wall) {
        Vec3 centre = arena().centre();
        double most = arena().radius() - wall, out = Math.hypot(at.x - centre.x, at.z - centre.z);
        if (out <= most) return at;
        return new Vec3(centre.x + (at.x - centre.x) / out * most, at.y, centre.z + (at.z - centre.z) / out * most);
    }

    /** In round 2 every other one is a hop: that is how it gets about. */
    private Attack choose() {
        if (isCrowded()) return Attack.BUZZ;
        int turn = actions % 4;
        return switch (round()) {
            case 1 -> turn % 2 == 0 ? Attack.HAND : Attack.TICK;
            case 2 -> turn % 2 == 0 ? Attack.HOP : turn == 1 ? Attack.HAND : Attack.TICK;
            default -> turn == 1 ? Attack.HOP : turn % 2 == 0 ? Attack.HAND : Attack.TICK;
        };
    }

    /** Somebody has stayed close for a while. Never twice in a row, or it would do nothing else. */
    private boolean isCrowded() {
        return near > 30 && !buzzed;
    }

    private void begin(Attack kind, Player player) {
        buzzed = kind == Attack.BUZZ;
        if (!buzzed) actions++;
        near = 0;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        entityData.set(DATA_BEAT, (byte) 0);
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        faceYaw(yaw);
        turnsRight = random.nextBoolean() ? 1 : -1;
        // It starts a quarter turn away from whoever it looks at.
        if (kind == Attack.HAND) entityData.set(DATA_HAND, yaw - 90 * turnsRight);
        if (kind == Attack.HOP) entityData.set(DATA_SPOT, inside(player.position(), 2.5).toVector3f());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case HAND -> SoundEvents.CROSSBOW_LOADING_START.value();
            case TICK -> SoundEvents.NOTE_BLOCK_HAT.value();
            case HOP -> SoundEvents.SLIME_SQUISH;
            case BUZZ -> SoundEvents.NOTE_BLOCK_BELL.value();
        }, 1.5f, kind == Attack.HOP ? 0.6f : 1f);
    }

    // ---------------------------------------------------------------- attacks

    private boolean onFloor(Player player, double high) {
        double up = player.getY() - arena().floor();
        return isValidTarget(player) && up < high && up > -2;
    }

    private void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("egg_timer_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    private void sweep(int ticks) {
        int round = round() - 1;
        float step = 360f / HAND_TURN[round] * turnsRight, was = handYaw();
        entityData.set(DATA_HAND, Mth.wrapDegrees(was + step));
        for (Player player : level().players()) {
            if (!onFloor(player, HAND_HEIGHT) || struck.getOrDefault(player.getUUID(), 0) > tickCount) continue;
            double dx = player.getX() - getX(), dz = player.getZ() - getZ(), out = Math.hypot(dx, dz);
            if (out < HAND_FROM || out > arena().radius() + 1) continue;
            // As wide as a body is at that distance, on both sides of what the hand passed over in this tick.
            double wide = Math.toDegrees(0.35 / out) + Math.abs(step) / 2;
            for (int hand = 0; hand < HANDS[round]; hand++) {
                if (Mth.degreesDifferenceAbs(yawOf(dx, dz), was + step / 2 + hand * 180f) > wide) continue;
                struck.put(player.getUUID(), tickCount + 15);
                strike(player, "hand", HAND_DAMAGE, dirOfYaw(yawOf(dx, dz) + 90 * turnsRight).scale(0.5).add(0, 0.3, 0));
                break;
            }
        }
        if (ticks % 6 == 0) playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.4f);
        if (ticks >= HAND_TURN[round]) rest(20);
    }

    /** Beat after beat: what is marked strikes, and then the other hours are marked. */
    private void strike(int ticks) {
        if ((ticks - 1) % BEAT != 0) return;
        int beat = entityData.get(DATA_BEAT), beats = BEATS[round() - 1];
        Vec3 centre = arena().centre();
        for (Player player : level().players()) {
            if (!onFloor(player, 1.2)) continue;
            double dx = player.getX() - centre.x, dz = player.getZ() - centre.z;
            if (Math.hypot(dx, dz) > arena().radius() + 1 || Math.floorMod(Math.round(yawOf(dx, dz) / 30), 2) != beat % 2) continue;
            strike(player, "tick", TICK_DAMAGE, new Vec3(0, 0.4, 0));
        }
        playEnemySound(beat % 2 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM.value() : SoundEvents.NOTE_BLOCK_SNARE.value(), 2f, 0.7f);
        if (level() instanceof ServerLevel server) {
            for (int hour = beat % 2; hour < 12; hour += 2) {
                for (double out = 3; out < arena().radius(); out += 4) {
                    Vec3 at = centre.add(dirOfYaw(hour * 30).scale(out));
                    server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, arena().floor() + 0.1, at.z, 6, 0.6, 0.1, 0.6, 0.1);
                }
            }
        }
        entityData.set(DATA_BEAT, (byte) (beat + 1));
        if (beat + 1 >= beats) rest(20);
    }

    private void hop(int ticks) {
        if (ticks == 1) from = position();
        if (ticks > FLIGHT) return;
        Vector3f to = entityData.get(DATA_SPOT);
        double t = ticks / (double) FLIGHT;
        setPos(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, arena().floor()) + 16 * t * (1 - t), Mth.lerp(t, from.z, to.z));
        if (ticks < FLIGHT) return;
        for (Player player : level().players()) {
            Vec3 way = player.position().subtract(position()).multiply(1, 0, 1);
            if (!onFloor(player, 1.5) || way.length() > HOP_RADIUS) continue;
            strike(player, "hop", HOP_DAMAGE, way.length() < 0.01 ? new Vec3(0, 0.4, 0) : way.normalize().scale(0.8).add(0, 0.35, 0));
        }
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.5f);
        rest(HOP_REST);
    }

    private void buzz() {
        for (Player player : level().players()) {
            Vec3 way = player.position().subtract(position()).multiply(1, 0, 1);
            if (!onFloor(player, 3) || way.length() > BUZZ_RADIUS) continue;
            strike(player, "buzz", BUZZ_DAMAGE, way.length() < 0.01 ? new Vec3(0, 0.4, 0) : way.normalize().scale(1.1).add(0, 0.35, 0));
        }
        playEnemySound(SoundEvents.BELL_RESONATE, 1.4f, 1.8f);
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        EnemyState state = getEnemyState();
        boolean telling = state == EnemyState.TELEGRAPH;
        Attack kind = attackKind();
        if (!telling && !(state == EnemyState.ATTACK && kind == Attack.TICK)) return List.of();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick), y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), y, getZ());
        List<Mark> out = new ArrayList<>();
        switch (kind) {
            case HAND -> {
                for (int hand = 0; hand < HANDS[round() - 1]; hand++) out.add(Mark.line(here, handYaw() + hand * 180, telegraphLength(), 0.4f, progress, flash, 0));
            }
            case HOP -> {
                Vector3f spot = entityData.get(DATA_SPOT);
                out.add(Mark.disc(new Vec3(spot.x, y, spot.z), HOP_RADIUS, progress, flash, 0));
            }
            case BUZZ -> out.add(Mark.disc(here, BUZZ_RADIUS, progress, flash, 0));
            case TICK -> {
                int beat = entityData.get(DATA_BEAT);
                if (beat >= BEATS[round() - 1]) return List.of();
                if (!telling) {
                    float into = ticks - 1 - (beat - 1) * BEAT;
                    progress = Mth.clamp(into / BEAT, 0, 1);
                    flash = FloorMarks.flashes(BEAT - into);
                }
                Vec3 centre = middle();
                for (int hour = beat % 2; hour < 12; hour += 2) out.add(Mark.fan(centre, hour * 30, telegraphLength(), 15, progress, flash));
            }
        }
        return out;
    }

    /** Client: over the neck, on the sand. */
    public Vec3 middle() {
        Vector3f centre = entityData.get(DATA_CENTRE);
        return new Vec3(centre.x, telegraphFloorY(), centre.z);
    }

    public Cue shownCue() {
        return Cue.values()[entityData.get(DATA_CUE)];
    }

    /** The clock hands that are sweeping now, or none. */
    public int sweepingHands() {
        return getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.HAND ? HANDS[round() - 1] : 0;
    }

    public float handYaw() {
        return entityData.get(DATA_HAND);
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
        builder.define(DATA_BEAT, (byte) 0);
        builder.define(DATA_HAND, 0f);
        builder.define(DATA_CENTRE, new Vector3f());
        builder.define(DATA_SPOT, new Vector3f());
    }

    @Override
    protected String attackName() {
        return "hand";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("hand", "tick", "hop", "buzz");
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("hand") || attack.equals("tick");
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
