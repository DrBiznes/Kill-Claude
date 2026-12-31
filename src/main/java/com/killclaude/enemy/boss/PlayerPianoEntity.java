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
import org.joml.Vector3f;

/**
 * The Player Piano, Last Call's boss (The Frontier's README §5c): an upright that plays itself from a paper roll, with a gray
 * amplifier bolted on, so that every note it plays leaves it as a shot.
 *
 * <ul>
 *   <li>It plays a tune, the tune is the attack, and it plays it again. A phrase is eight notes, each a row along the floor, and
 *       the next rows are shown before they sound. The second time round you know where to stand.</li>
 *   <li>Throw something heavy into its open top and the roll tears: it is silent and open for 7 seconds.</li>
 *   <li>Round 1: two phrases, in turn.</li>
 *   <li>Round 2: the first one backwards, and the second. It has two rolls in: the first keg only stops the tune and leaves it
 *       smoking, and a second one within {@value #MEND} ticks tears it.</li>
 *   <li>Round 3: the same tunes, faster, and its room shuts its top. Only while the room says it is {@link Room#open open} does a
 *       keg count, and whenever it gets up again it stamps on what holds it open.</li>
 * </ul>
 */
public class PlayerPianoEntity extends BossEntity implements FloorMarks, com.killclaude.physics.ThrowTarget {
    public static final double HP_PER_ROUND = 95;

    public static final int NOTES = 8;
    private static final int STUN_TICKS = 140, HEAVE = 12;
    /** Round 2: ticks the first keg's damage lasts before the roll is whole again, and ticks after a keg in which the same one can't count twice. */
    public static final int MEND = 300;
    private static final int DEAF = 20;
    /** Ticks of warning before the first note, between two notes, and how long before it sounds a row is shown. */
    private static final int WARNS = 20, FIRST = 6, BETWEEN = 10, SHOWN = 22;
    private static final int PLAYS = FIRST + BETWEEN * (NOTES - 1) + 8;
    private static final float NOTE_DAMAGE = 3;
    /** How near its top a thrown thing has to come. */
    public static final double REACH = 2.6;

    /** The two phrases: which of the eight rows each note is, counted from the left of whoever faces the piano. */
    private static final int[][] PHRASES = {{0, 2, 4, 6, 7, 5, 3, 1}, {3, 4, 2, 5, 1, 6, 0, 7}};

    /** What it needs of its room. World coordinates. */
    public interface Room {
        /** The middle of the floor, at foot height. */
        Vec3 centre();

        double radius();

        /** Something heavy was thrown to within {@link #REACH} of this point since it was last asked. */
        boolean struck(Vec3 top);

        /** Round 3: whether its top is open now. A room that has nothing to shut it with leaves it open. */
        default boolean open() {
            return true;
        }

        /** Round 3, as it gets up again: it stamps, and something that held its top open is thrown off. {@code turn} counts from 0. */
        default void stamp(int turn) {}
    }

    private static final EntityDataAccessor<Integer> DATA_PHRASE = SynchedEntityData.defineId(PlayerPianoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(PlayerPianoEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(PlayerPianoEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable Room room;
    private boolean begun;
    private int attackIn = 50, restFor, played, torn;
    /** Ticks its roll stays half torn, ticks it hears no keg, and for tests how often each happened. */
    private int dented, deaf, dents, bounced, stamps;

    public PlayerPianoEntity(EntityType<? extends PlayerPianoEntity> type, Level level) {
        super(type, level);
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    private Room room() {
        if (room == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ()).add(dirOfYaw(getYRot()).scale(10));
            room = new Room() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 14;
                }

                @Override
                public boolean struck(Vec3 top) {
                    return false;
                }
            };
        }
        return room;
    }

    private Vec3 middle() {
        return new Vec3(entityData.get(DATA_MIDDLE));
    }

    private float radius() {
        return entityData.get(DATA_RADIUS);
    }

    /** Its open top, where a thrown thing has to land. */
    public Vec3 top() {
        return position().add(0, getBbHeight(), 0);
    }

    /** Its upper half and the air over it count as its top, so that a keg goes in for whoever looks at the paper roll, the lid or a little over them. */
    @Override
    public @Nullable Vec3 thrownAt(Vec3 eye, Vec3 end) {
        net.minecraft.world.phys.AABB box = getBoundingBox();
        box = box.setMinY(box.minY + box.getYsize() * 0.4).setMaxY(box.maxY + 4.5).inflate(0.8, 0, 0.8);
        return box.contains(eye) || box.clip(eye, end).isEmpty() ? null : throwPoint();
    }

    @Override
    public Vec3 throwPoint() {
        return top().add(0, 0.3, 0);
    }

    /** For tests and the robot: how often its roll was torn. */
    public int torn() {
        return torn;
    }

    /** For tests and the robot: whether one more keg tears its roll now, how often a first keg only dented it, and how often one came to its shut top. */
    public boolean dented() {
        return dented > 0;
    }

    public int dents() {
        return dents;
    }

    public int bounced() {
        return bounced;
    }

    public int stamps() {
        return stamps;
    }

    /** For tests and the robot: the row of each note of what it plays now. */
    public int[] phrase() {
        int packed = entityData.get(DATA_PHRASE);
        int[] rows = new int[NOTES];
        for (int i = 0; i < NOTES; i++) rows[i] = packed >> 3 * i & 7;
        return rows;
    }

    /** For tests and the robot: ticks into the phrase, counted from its warning. Below zero when it plays nothing. */
    public int into() {
        return getEnemyState() == EnemyState.TELEGRAPH ? this.stateTicks : getEnemyState() == EnemyState.ATTACK ? WARNS + this.stateTicks : -1;
    }

    /** When a note sounds, in ticks from the phrase's warning. */
    public static int sounds(int note) {
        return WARNS + FIRST + BETWEEN * note;
    }

    /** Which row somebody stands in, 0 to 7, or -1 off the floor. */
    public int rowOf(Vec3 at) {
        Vec3 right = right();
        double aside = at.subtract(middle()).dot(right), wide = 2 * radius() / NOTES;
        int row = (int) Math.floor((aside + radius()) / wide);
        return row < 0 || row >= NOTES ? -1 : row;
    }

    /** The middle of a row, this far along it from the piano's end of the floor. */
    public Vec3 inRow(int row, double along) {
        double wide = 2 * radius() / NOTES;
        return middle().add(right().scale(-radius() + (row + 0.5) * wide)).add(forward().scale(-radius() + along));
    }

    private Vec3 forward() {
        Vec3 to = middle().subtract(position()).multiply(1, 0, 1);
        return to.lengthSqr() < 0.01 ? dirOfYaw(getYRot()) : to.normalize();
    }

    /** The left of whoever faces the piano is row 0. */
    private Vec3 right() {
        Vec3 f = forward();
        return new Vec3(f.z, 0, -f.x);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        played = 0;
        dented = 0;
        attackIn = 40;
        enter(EnemyState.MOVE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.YANKED) return;
        tear();
    }

    /** A keg came to its top. */
    private void strike() {
        deaf = DEAF;
        if (round() == ROUNDS && !room().open()) {
            bounced++;
            playEnemySound(SoundEvents.ANVIL_LAND, 1.2f, 1.6f);
            return;
        }
        if (round() == 2 && dented == 0) dent();
        else tear();
    }

    /** The first of two rolls: the tune stops where it is, and it smokes until the second keg comes or the roll is whole again. */
    private void dent() {
        dents++;
        dented = MEND;
        playEnemySound(SoundEvents.NOTE_BLOCK_BASS.value(), 3f, 0.7f);
        playEnemySound(SoundEvents.WOOL_BREAK, 2f, 1.1f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + getBbHeight(), getZ(), 14, 0.8, 0.3, 0.8, 0.04);
        EnemyState state = getEnemyState();
        if (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK) {
            restFor = 30;
            enter(EnemyState.RECOVER);
        }
    }

    private void tear() {
        dented = 0;
        torn++;
        playEnemySound(SoundEvents.NOTE_BLOCK_BASS.value(), 3f, 0.5f);
        playEnemySound(SoundEvents.WOOL_BREAK, 2f, 0.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + getBbHeight(), getZ(), 30, 0.8, 0.4, 0.8, 0.05);
        enter(EnemyState.YANKED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_MIDDLE, room().centre().toVector3f());
            entityData.set(DATA_RADIUS, (float) room().radius());
        }
        if (isFreed()) return;
        Vec3 f = forward();
        turnTo(yawOf(f.x, f.z), 10);
        EnemyState state = getEnemyState();
        boolean shut = state == EnemyState.SPAWNING || state == EnemyState.YANKED || state == EnemyState.STUNNED || state == EnemyState.BREAKING;
        if (deaf > 0) deaf--;
        if (dented > 0 && !shut) {
            if (--dented == 0) playEnemySound(SoundEvents.NOTE_BLOCK_HARP.value(), 2f, 0.6f);
            else if (dented % 6 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + getBbHeight(), getZ(), 1, 0.6, 0.1, 0.6, 0.01);
        }
        // Asked every tick, so that what was thrown while it lay open is not counted afterwards.
        if (room().struck(top()) && !shut && deaf == 0) strike();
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
                if (ticks < WARNS) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_phrase");
            }
            case ATTACK -> {
                int[] rows = phrase();
                for (int note = 0; note < NOTES; note++) if (ticks == FIRST + BETWEEN * note) sound(rows[note], note);
                if (ticks >= PLAYS) {
                    restFor = new int[] {60, 45, 35}[round() - 1];
                    enter(EnemyState.RECOVER);
                }
            }
            case RECOVER -> {
                if (ticks < restFor) return;
                attackIn = 0;
                enter(EnemyState.MOVE);
            }
            case YANKED -> {
                if (ticks >= HEAVE) enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                if (round() == ROUNDS) {
                    playEnemySound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3f, 0.5f);
                    room().stamp(stamps++);
                }
                attackIn = 30;
                enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Round 1 plays both phrases in turn, rounds 2 and 3 the first one backwards and the second. */
    private void begin() {
        int which = played % 2;
        boolean backwards = round() > 1 && which == 0;
        played++;
        int packed = 0;
        for (int i = 0; i < NOTES; i++) packed |= PHRASES[which][backwards ? NOTES - 1 - i : i] << 3 * i;
        entityData.set(DATA_PHRASE, packed);
        lockTelegraph(getYRot(), 2 * radius(), middle().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_phrase");
        playEnemySound(KcSounds.WARN_LINE.value(), 1.5f, 1f);
    }

    private void sound(int row, int note) {
        float pitch = (float) Math.pow(2, (row * 2 - 6) / 12.0);
        playEnemySound(SoundEvents.NOTE_BLOCK_HARP.value(), 3f, pitch);
        playEnemySound(SoundEvents.NOTE_BLOCK_BASS.value(), 2f, pitch);
        for (Player player : level().players()) {
            if (!isValidTarget(player) || rowOf(player.position()) != row || Math.abs(player.getY() - middle().y) > 3 || player.position().subtract(middle()).horizontalDistance() > radius() + 1) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("player_piano_note"), DamageEvent.Kind.AREA, NOTE_DAMAGE).knockback(new Vec3(0, 0.3, 0)));
        }
        if (level() instanceof ServerLevel server) for (double along = 1; along < 2 * radius(); along += 2) {
            Vec3 at = inRow(row, along);
            server.sendParticles(ParticleTypes.NOTE, at.x, at.y + 0.4, at.z, 1, 0.5, 0.2, 0.5, 1);
        }
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        EnemyState state = getEnemyState();
        if (state != EnemyState.TELEGRAPH && state != EnemyState.ATTACK) return List.of();
        float into = (state == EnemyState.TELEGRAPH ? 0 : WARNS) + clientTelegraphTicks(partialTick);
        int[] rows = phrase();
        float y = telegraphFloorY(), wide = 2 * radius() / NOTES;
        List<Mark> out = new ArrayList<>(3);
        for (int note = 0; note < NOTES; note++) {
            float left = sounds(note) - into;
            if (left <= 0 || left > SHOWN) continue;
            Vec3 from = inRow(rows[note], 0);
            out.add(Mark.line(new Vec3(from.x, y, from.z), aimYaw(), 2 * radius(), wide / 2 - 0.15f, 1 - left / SHOWN, FloorMarks.flashes(left), 0));
        }
        return out;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHRASE, 0);
        builder.define(DATA_MIDDLE, new Vector3f());
        builder.define(DATA_RADIUS, 14f);
    }

    @Override
    protected String attackName() {
        return "phrase";
    }

    @Override
    public int telegraphDuration() {
        return WARNS;
    }
}
