package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Stamp Mill, Short Fuse's boss (The Frontier's README §5d): five iron stamps in a timber frame that crushed ore in a steady
 * five-beat, and a gray flywheel bolted on that makes it walk.
 *
 * <ul>
 *   <li>Its stamps come down in an order you can read, a second apart. A stick that goes off under a stamp that is coming down
 *       goes off inside it, and it is open for 7 seconds. Any other blast only rocks it. So you count the beat and cut the fuse to it.</li>
 *   <li>Round 2: it walks, slowly, and the order runs both ways.</li>
 *   <li>Round 3: two stamps come down together, and only the cracked one, which glows, lets a blast in.</li>
 * </ul>
 */
public class StampMillEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 100;

    public static final int STAMPS = 5;
    private static final int STUN_TICKS = 140;
    /** A beat: its warning, when the first stamp lands, and how long from one stamp to the next. All counted from the warning's start. */
    private static final int WARNS = 20, FIRST = 30, BETWEEN = 20, PLAYS = FIRST + BETWEEN * (STAMPS - 1) + 10 - WARNS;
    /** A stamp is coming down from this long before it lands until this long after. */
    private static final int BEFORE = 6, AFTER = 2;
    private static final float STAMP_DAMAGE = 4;
    /** The model's: how far apart the stamps are and how far before its middle they land. */
    private static final double APART = 0.875, AHEAD = 0.4, UNDER = 1.2;
    /** How near its stamps a blast has to be. */
    public static final double REACH = 3.2;
    private static final double WALK = 0.05, KEEP_AWAY = 3.5;

    /** What it needs of its room. World coordinates. */
    public interface Room {
        Vec3 centre();

        double radius();
    }

    /** Bits 0 to 2: the cracked stamp, or 7 for all of them. Bit 3: the order runs right to left. Bit 4: two come down together. */
    private static final EntityDataAccessor<Integer> DATA_BEAT = SynchedEntityData.defineId(StampMillEntity.class, EntityDataSerializers.INT);

    private @Nullable Room room;
    private int attackIn = 50, restFor, beats, rocked, burst;

    public StampMillEntity(EntityType<? extends StampMillEntity> type, Level level) {
        super(type, level);
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    private Room room() {
        if (room == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            room = new Room() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 16;
                }
            };
        }
        return room;
    }

    // ---------------------------------------------------------------- the beat

    /** The cracked stamp, 0 to 4 from its own right, or -1 while any of them lets a blast in. */
    public int cracked() {
        int cracked = entityData.get(DATA_BEAT) & 7;
        return cracked >= STAMPS ? -1 : cracked;
    }

    private boolean backwards() {
        return (entityData.get(DATA_BEAT) & 8) != 0;
    }

    private boolean pairs() {
        return (entityData.get(DATA_BEAT) & 16) != 0;
    }

    /** The stamps of a beat, 0 to 4: one, or two in round 3. */
    public int[] stamps(int beat) {
        int first = backwards() ? STAMPS - 1 - beat : beat;
        return pairs() ? new int[] {first, (first + 2) % STAMPS} : new int[] {first};
    }

    /** When the stamps of a beat land, in ticks from the warning. */
    public static int lands(int beat) {
        return FIRST + BETWEEN * beat;
    }

    /** Ticks into what it plays, counted from the warning. Below zero between two rounds of the beat. */
    public int into() {
        return getEnemyState() == EnemyState.TELEGRAPH ? this.stateTicks : getEnemyState() == EnemyState.ATTACK ? WARNS + this.stateTicks : -1;
    }

    /** Whether a blast now would go off inside it: a stamp that lets one in is coming down. */
    public boolean lets() {
        int into = into();
        if (into < 0) return false;
        for (int beat = 0; beat < STAMPS; beat++) {
            if (into < lands(beat) - BEFORE || into > lands(beat) + AFTER) continue;
            for (int stamp : stamps(beat)) if (cracked() < 0 || cracked() == stamp) return true;
        }
        return false;
    }

    /** Where a stamp lands, on the floor. */
    public Vec3 under(int stamp) {
        Vec3 f = dirOfYaw(getYRot()), right = new Vec3(-f.z, 0, f.x);
        return position().add(right.scale((stamp - 2) * APART)).add(f.scale(AHEAD));
    }

    /**
     * A stick went off here.
     *
     * @return whether it went off inside it
     */
    public boolean blast(Vec3 at) {
        EnemyState state = getEnemyState();
        if (isFreed() || isDown() || state == EnemyState.BREAKING || state == EnemyState.SPAWNING || at.subtract(under(2)).horizontalDistance() > REACH || Math.abs(at.y - getY()) > 3) return false;
        if (!lets()) {
            rocked++;
            clink();
            playEnemySound(SoundEvents.ANVIL_PLACE, 1.5f, 0.6f);
            return false;
        }
        burst++;
        int into = into();
        for (int beat = 0; beat < STAMPS; beat++) if (Math.abs(into - lands(beat)) <= BEFORE) for (int stamp : stamps(beat)) {
            if (cracked() < 0 || cracked() == stamp) triggerAnim("stamp_a", "burst_" + (stamp + 1));
        }
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 2f, 1.4f);
        playEnemySound(SoundEvents.ANVIL_DESTROY, 2f, 0.6f);
        enter(EnemyState.STUNNED);
        return true;
    }

    /** For tests and the robot. */
    public int burst() {
        return burst;
    }

    /** For tests and the robot: blasts that only rocked it. */
    public int rocked() {
        return rocked;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        beats = 0;
        attackIn = 40;
        enter(EnemyState.MOVE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        enter(EnemyState.STUNNED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || isFreed()) return;
        EnemyState state = getEnemyState();
        // From round 2 it walks, also while it stamps: a stick has to lie where it will be.
        if (round() > 1 && target != null && (state == EnemyState.MOVE || state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK || state == EnemyState.RECOVER)) walk(target);
        else if (round() == 1 && state == EnemyState.MOVE && target != null) turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 3);
    }

    private void walk(Player to) {
        Vec3 way = to.position().subtract(position()).multiply(1, 0, 1);
        double far = way.length();
        if (far < 0.05) return;
        turnTo(yawOf(way.x, way.z), 2);
        if (far <= KEEP_AWAY) return;
        Vec3 next = position().add(dirOfYaw(getYRot()).scale(WALK)), middle = room().centre();
        if (next.subtract(middle).horizontalDistance() > room().radius() - 4) return;
        setPos(next.x, middle.y, next.z);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) enter(EnemyState.MOVE);
            }
            case MOVE -> {
                if (ticks >= attackIn && !foes().isEmpty()) begin();
            }
            case TELEGRAPH -> {
                drops(ticks);
                if (ticks < WARNS) return;
                setEnemyState(EnemyState.ATTACK);
            }
            case ATTACK -> {
                int into = WARNS + ticks;
                drops(into);
                for (int beat = 0; beat < STAMPS; beat++) if (into == lands(beat)) for (int stamp : stamps(beat)) land(stamp);
                if (ticks >= PLAYS) {
                    restFor = new int[] {30, 30, 24}[round() - 1];
                    enter(EnemyState.RECOVER);
                }
            }
            case RECOVER -> {
                if (ticks < restFor) return;
                attackIn = 0;
                enter(EnemyState.MOVE);
            }
            case YANKED -> enter(EnemyState.STUNNED);
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                attackIn = 30;
                enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Round 1 left to right. Round 2 there and back. Round 3 in twos, and one stamp is cracked, another one each time. */
    private void begin() {
        boolean back = round() == 2 && beats % 2 == 1;
        int cracked = round() == ROUNDS ? random.nextInt(STAMPS) : 7;
        beats++;
        entityData.set(DATA_BEAT, cracked | (back ? 8 : 0) | (round() == ROUNDS ? 16 : 0));
        lockTelegraph(getYRot(), 2, getY());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_beat");
        playEnemySound(KcSounds.WARN_SLAM.value(), 1.5f, 1f);
    }

    /** A stamp shakes for a second before it lands: the model's {@code drop_n} is that long. */
    private void drops(int into) {
        for (int beat = 0; beat < STAMPS; beat++) {
            if (into != lands(beat) - 20) continue;
            int[] stamps = stamps(beat);
            triggerAnim("stamp_a", "drop_" + (stamps[0] + 1));
            if (stamps.length > 1) triggerAnim("stamp_b", "drop_" + (stamps[1] + 1));
        }
    }

    private void land(int stamp) {
        Vec3 at = under(stamp);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.6f, 0.7f + 0.08f * stamp);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.1, at.z, 6, 0.3, 0.05, 0.3, 0.02);
        for (Player player : level().players()) {
            if (!isValidTarget(player) || player.position().subtract(at).horizontalDistance() > UNDER || Math.abs(player.getY() - getY()) > 2.5) continue;
            Vec3 out = dirOfYaw(getYRot());
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stamp_mill_stamp"), DamageEvent.Kind.AREA, STAMP_DAMAGE).knockback(out.scale(0.8).add(0, 0.3, 0)));
        }
    }

    @Override
    public String hint() {
        return burst == 0 ? "hint1" : super.hint();
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        EnemyState state = getEnemyState();
        if (state != EnemyState.TELEGRAPH && state != EnemyState.ATTACK) return List.of();
        float into = (state == EnemyState.TELEGRAPH ? 0 : WARNS) + clientTelegraphTicks(partialTick);
        List<Mark> out = new ArrayList<>(2);
        for (int beat = 0; beat < STAMPS; beat++) {
            float left = lands(beat) - into;
            if (left <= 0 || left > BETWEEN) continue;
            for (int stamp : stamps(beat)) {
                Vec3 at = under(stamp);
                out.add(Mark.disc(new Vec3(at.x, getY(), at.z), (float) UNDER, 1 - left / BETWEEN, FloorMarks.flashes(left), 0));
            }
        }
        return out;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        for (String name : List.of("stamp_a", "stamp_b")) {
            AnimationController<StampMillEntity> stamps = new AnimationController<>(this, name, 0, state -> PlayState.STOP);
            for (int i = 1; i <= STAMPS; i++) {
                stamps.triggerableAnim("drop_" + i, RawAnimation.begin().thenPlay("drop_" + i));
                stamps.triggerableAnim("burst_" + i, RawAnimation.begin().thenPlay("burst_" + i));
            }
            controllers.add(stamps);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BEAT, 7);
    }

    @Override
    protected String attackName() {
        return "beat";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("beat");
    }

    @Override
    public int telegraphDuration() {
        return WARNS;
    }
}
