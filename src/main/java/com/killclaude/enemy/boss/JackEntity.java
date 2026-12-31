package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.physics.BodyTarget;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Jack, The Toy Chest's boss (docs/BOSSES.md §38): a jack-in-the-box that throws the room's crates at people. One thrown at him he catches and
 * throws back, and whoever catches that throws it again: a rally ({@link Rally}). Only its last hit knocks him over the edge of his box.
 * From round 2 he only comes out now and then, and in round 3 his box goes somewhere else in between. In a rally he does neither.
 */
public class JackEntity extends BossEntity implements FloorMarks, BodyTarget {
    public static final double HP_PER_ROUND = 130;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    /** Under his lid, and out of it again. */
    private static final int HIDES = 55, OUT = 190;
    private static final double SCOOT_SPEED = 0.55, SCOOT_FROM_MIDDLE = 8;

    private static final float GLOVE_DAMAGE = 4, SCOOT_DAMAGE = 3;
    private static final float GLOVE_LENGTH = 11, GLOVE_HALF = 0.9f, PITCH_HALF = 0.7f, SCOOT_HALF = 1.5f;
    private static final int GLOVE_OUT = 5, GLOVE_BACK = 14;
    /** Blocks a second a crate leaves with. */
    private static final double PITCH_SPEED = 21;

    /** How often he has to be hit without a miss, and how long a caught crate may be kept, by round. */
    private static final int[] HITS = {2, 3, 4}, KEPT = {80, 70, 60};
    /** His throw back, by how often he has been hit in this rally: blocks a second along the floor, and the least ticks it is in the air. */
    private static final double[] BACK_SPEED = {9, 11, 13};
    private static final int[] BACK_LEAST = {22, 19, 16};
    /** How much longer than its flight a crate can still be caught, how long one that was thrown at him may be on its way, and his laugh. */
    private static final int LATE = 14, ON_ITS_WAY = 36, LAUGHS = 30;

    /** How long the two movements last, in ticks. */
    private static final int POPS = 8, DUCKS = 6;
    private static final RawAnimation ANIM_POP = RawAnimation.begin().thenPlayAndHold("pop"), ANIM_DUCK = RawAnimation.begin().thenPlayAndHold("duck"),
            ANIM_HIDDEN = RawAnimation.begin().thenLoop("hidden"), ANIM_READY = RawAnimation.begin().thenLoop("ready"), ANIM_GIGGLE = RawAnimation.begin().thenLoop("giggle");

    /** @param anim its animations are {@code telegraph_<anim>} and {@code attack_<anim>} */
    enum Attack {
        /** A crate comes up over his head, and then at somebody. */
        PITCH("pitch", 32),
        /** A boxing glove on a spring. */
        GLOVE("glove", 20),
        /** The whole box goes across the floor. Only with the lid shut. */
        SCOOT("roll", 26),
        /** He has caught what was thrown at him, and it comes back. */
        RETURN("return", 22);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What he wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, THROW, WAIT, READY, CATCH, BACK, AGAIN;

        public Component text() {
            return Component.translatable("killclaude.boss.jack.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** Where the crate of a rally is. Synced by its place in the list. */
    public enum Rally {
        NONE,
        /** In his hands. */
        CAUGHT,
        /** On its way to be caught. */
        FLIES,
        /** Somebody has it, and the clock runs. */
        HELD,
        /** Out of their hands: thrown at him, or dropped. The clock goes on. */
        LOOSE,
        /** Over, and he laughs. */
        LOST;

        /** Whether there is a crate he and the players throw to and fro. */
        public boolean on() {
            return this != NONE && this != LOST;
        }
    }

    /** What clients need to find a crate where they draw it: its body, and its block in that body's own grid. */
    public record Marker(UUID body, BlockPos block) {}

    /** The room he fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** The crates that nobody holds, and where they are. */
        Map<String, Vec3> crates();

        /** Pulls a crate's speed there, in blocks a second. Whoever threw it last has no part in it any more. */
        void steer(String crate, Vec3 velocity, double pull);

        /** How fast things fall, in blocks a second a second. Below 0. */
        double gravity();

        /** Which of the crates this body is, or null. */
        @Nullable String crateOf(UUID body);

        boolean isHeld(String crate);

        /** Who threw or pushed it last, if that was a moment ago, or null. */
        @Nullable ServerPlayer thrower(String crate);

        /** For this tick and the next it is easy to catch. */
        void offer(String crate);

        /** Out of the hands of whoever holds it. */
        void letGo(String crate);

        @Nullable Marker marker(String crate);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_OUT = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where the crate goes that he holds up. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.VECTOR3);
    /** The crate to throw back. Height 0 is none. */
    private static final EntityDataAccessor<Vector3f> DATA_CRATE = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.VECTOR3);

    private static final EntityDataAccessor<Byte> DATA_RALLY = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_HITS = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    /** Ticks left to catch it, or to throw it. */
    private static final EntityDataAccessor<Integer> DATA_CLOCK = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.INT);
    /** The {@link Marker} of the rally's crate. */
    private static final EntityDataAccessor<Optional<UUID>> DATA_BODY = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<BlockPos> DATA_BLOCK = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BLOCK_POS);

    private @Nullable Arena arena;
    private int attackIn = 40, restFor, actions, lidTicks;
    /** The one he is about to throw, or the rally's. */
    private @Nullable String crate;
    /** Who threw at him last: it goes back to them. */
    private @Nullable UUID thrower;
    /** How long the rally's crate has been out of everybody's hands, and when he was last hit by one that counted. */
    private int looseFor, struckAt = -10;
    private boolean scooted;
    private Vec3 scootTo = Vec3.ZERO;
    private final Set<UUID> struck = new HashSet<>();
    /** Client: since the lid opened or shut. */
    private int clientLidTicks = POPS;
    private boolean clientWasOut = true;

    public JackEntity(EntityType<? extends JackEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room there are no crates: he only has his glove. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public Map<String, Vec3> crates() {
                    return Map.of();
                }

                @Override
                public void steer(String crate, Vec3 velocity, double pull) {}

                @Override
                public double gravity() {
                    return -11;
                }

                @Override
                public @Nullable String crateOf(UUID body) {
                    return null;
                }

                @Override
                public boolean isHeld(String crate) {
                    return false;
                }

                @Override
                public @Nullable ServerPlayer thrower(String crate) {
                    return null;
                }

                @Override
                public void offer(String crate) {}

                @Override
                public void letGo(String crate) {}

                @Override
                public @Nullable Marker marker(String crate) {
                    return null;
                }
            };
        }
        return arena;
    }

    private boolean isUp() {
        return switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** Whether he looks out of his box. Works on both sides. */
    public boolean isOut() {
        return entityData.get(DATA_OUT);
    }

    // ---------------------------------------------------------------- hit with a crate: the rally

    public Rally rally() {
        return Rally.values()[entityData.get(DATA_RALLY)];
    }

    /** How often he has been hit in this rally, and how often it takes in this round. */
    public int hits() {
        return entityData.get(DATA_HITS);
    }

    public int hitsNeeded() {
        return HITS[round() - 1];
    }

    /** What is left of the time to throw it, 1 to 0. */
    public float clockLeft() {
        return Mth.clamp(entityData.get(DATA_CLOCK) / (float) KEPT[round() - 1], 0, 1);
    }

    /** The same in ticks, also of the time to catch it. */
    public int clock() {
        return entityData.get(DATA_CLOCK);
    }

    private void rally(Rally now) {
        entityData.set(DATA_RALLY, (byte) now.ordinal());
    }

    @Override
    public void struckBy(UUID body, ServerPlayer by) {
        if (!isUp()) return;
        if (!isOut()) {
            playEnemySound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.2f, 1.3f);
            return;
        }
        String which = arena().crateOf(body);
        // It has to be thrown, and while a rally runs only its own crate counts.
        if (which == null || arena().isHeld(which) || rally().on() && (!which.equals(crate) || rally() == Rally.CAUGHT)) return;
        counts(which, by);
    }

    private void counts(String which, ServerPlayer by) {
        struckAt = tickCount;
        int hits = rally().on() ? hits() + 1 : 1;
        entityData.set(DATA_HITS, (byte) hits);
        if (hits >= hitsNeeded()) fall();
        else takes(which, by);
    }

    /** He has it, whatever he was at. */
    private void takes(String which, ServerPlayer by) {
        crate = which;
        thrower = by.getUUID();
        looseFor = 0;
        rally(Rally.CAUGHT);
        entityData.set(DATA_ATTACK, (byte) Attack.RETURN.ordinal());
        entityData.set(DATA_CLOCK, 0);
        aimBack();
        // His spring gives: whoever stands on his toes gets the room it takes to catch it.
        shove(1.5);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_return");
        playEnemySound(SoundEvents.SLIME_BLOCK_FALL, 1.8f, 0.8f);
        // One note higher with every hit.
        playEnemySound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2f, 0.7f + 0.2f * hits());
    }

    /** To whoever threw it, where they are now, or to somebody else if they are gone. @return false if nobody is left */
    private boolean aimBack() {
        Player to = foes().stream().filter(p -> p.getUUID().equals(thrower)).findFirst().orElse(null);
        if (to == null) to = target != null && isValidTarget(target) ? target : null;
        if (to == null) return false;
        entityData.set(DATA_SPOT, to.position().toVector3f());
        faceYaw(yawOf(to.getX() - getX(), to.getZ() - getZ()));
        return true;
    }

    /** Slow and high, so that it can be read, and a little faster with every exchange. */
    private void throwBack() {
        if (crate != null && arena().isHeld(crate)) {
            // Snatched out of his hands.
            caught();
            return;
        }
        Vec3 at = crate == null ? null : arena().crates().get(crate);
        if (at == null || at.distanceTo(overHead()) > 4) {
            lose();
            return;
        }
        int i = Mth.clamp(hits() - 1, 0, BACK_SPEED.length - 1);
        Vec3 way = new Vec3(entityData.get(DATA_SPOT)).add(0, 1.3, 0).subtract(at);
        double time = Math.max(BACK_LEAST[i] / 20.0, way.horizontalDistance() / BACK_SPEED[i]);
        arena().steer(crate, way.scale(1 / time).add(0, -arena().gravity() * time / 2, 0), 1);
        entityData.set(DATA_CLOCK, (int) Math.ceil(time * 20) + LATE);
        rally(Rally.FLIES);
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, 0.9f);
    }

    private void caught() {
        rally(Rally.HELD);
        looseFor = 0;
        entityData.set(DATA_CLOCK, KEPT[round() - 1]);
        playEnemySound(SoundEvents.NOTE_BLOCK_PLING.value(), 2f, 1.2f);
    }

    private void tickRally() {
        Rally now = rally();
        if (now != Rally.FLIES && now != Rally.HELD && now != Rally.LOOSE) return;
        boolean held = arena().isHeld(crate);
        if (!held && !arena().crates().containsKey(crate)) {
            lose();
            return;
        }
        int left = Math.max(0, clock() - 1);
        entityData.set(DATA_CLOCK, left);
        if (now == Rally.FLIES) {
            if (held) caught();
            else if (left == 0) lose();
            else arena().offer(crate);
            return;
        }
        looseFor = held ? 0 : looseFor + 1;
        rally(held ? Rally.HELD : Rally.LOOSE);
        // Thrown from right in front of him it starts out past his middle, and flies away from him as far as the physics is concerned.
        ServerPlayer by = held ? null : arena().thrower(crate);
        if (by != null && looseFor <= ON_ITS_WAY && getBoundingBox().inflate(0.4).contains(arena().crates().get(crate))) {
            counts(crate, by);
            return;
        }
        // What was thrown in time may still get there.
        if (left == 0 && (held || looseFor > ON_ITS_WAY)) {
            if (held) arena().letGo(crate);
            lose();
            return;
        }
        if (left > 0 && left % (left > 40 ? 10 : left > 20 ? 5 : 3) == 0) playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 2f, 1 + 0.8f * (1 - clockLeft()));
    }

    /** Missed, kept too long or gone: the count starts again. */
    private void lose() {
        endRally();
        rally(Rally.LOST);
        playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2f, 0.6f);
        playEnemySound(SoundEvents.WITCH_CELEBRATE, 1.4f, 1.5f);
        rest(LAUGHS);
    }

    private void endRally() {
        crate = null;
        thrower = null;
        looseFor = 0;
        rally(Rally.NONE);
        entityData.set(DATA_HITS, (byte) 0);
        entityData.set(DATA_CLOCK, 0);
    }

    /** No clang for a hit that counted. */
    @Override
    protected void clink() {
        if (tickCount != struckAt) super.clink();
    }

    @Override
    protected boolean barrageMayRun() {
        return !rally().on() && super.barrageMayRun();
    }

    private void fall() {
        endRally();
        playEnemySound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2f, 0.5f);
        playEnemySound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.4f, 0.7f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.8), getZ(), 2, 0.4, 0.4, 0.4, 0);
        entityData.set(DATA_OUT, true);
        shove(0);
        enter(EnemyState.STUNNED);
    }

    @Override
    public void forceDown() {
        if (isUp()) fall();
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
        endRally();
        lid(true);
        next(ROUND_PAUSE);
    }

    private void lid(boolean out) {
        lidTicks = 0;
        if (out != isOut()) {
            playEnemySound(out ? SoundEvents.SLIME_JUMP : SoundEvents.BARREL_CLOSE, 1.8f, out ? 0.7f : 0.9f);
            if (out && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 2.6, getZ(), 24, 0.5, 0.4, 0.5, 0.12);
        }
        entityData.set(DATA_OUT, out);
        if (!out) scooted = false;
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
        if (level().isClientSide) {
            clientLidTicks = clientWasOut == isOut() ? clientLidTicks + 1 : 0;
            clientWasOut = isOut();
        }
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        setPos(getX(), arena().centre().y, getZ());
        lockTelegraph(aimYaw(), telegraphLength(), arena().centre().y);
        if (isFreed()) {
            entityData.set(DATA_CUE, (byte) 0);
            return;
        }
        cue();
        Marker marker = rally().on() && crate != null ? arena().marker(crate) : null;
        entityData.set(DATA_BODY, Optional.ofNullable(marker).map(Marker::body));
        if (marker != null) entityData.set(DATA_BLOCK, marker.block());
    }

    private void cue() {
        Vec3 near = null;
        if (isUp() && isOut() && rally() == Rally.NONE && sinceOpened() > 60 && target != null) {
            for (var one : arena().crates().entrySet()) {
                if (one.getKey().equals(crate)) continue;
                if (near == null || one.getValue().distanceToSqr(target.position()) < near.distanceToSqr(target.position())) near = one.getValue();
            }
        }
        entityData.set(DATA_CRATE, near == null ? new Vector3f() : near.toVector3f());
        entityData.set(DATA_CUE, (byte) (switch (rally()) {
            case NONE -> near != null ? Cue.THROW : isUp() && !isOut() ? Cue.WAIT : Cue.NONE;
            case CAUGHT -> Cue.READY;
            case FLIES -> Cue.CATCH;
            case HELD -> Cue.BACK;
            // On the floor there is still time to pick it up.
            case LOOSE -> looseFor > ON_ITS_WAY ? Cue.BACK : Cue.NONE;
            case LOST -> Cue.AGAIN;
        }).ordinal());
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        // The lid waits for the end of a rally.
        if (isUp() && !rally().on()) lidTicks++;
        fight(state, ticks);
        if (isUp()) tickRally();
    }

    private void fight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), isOut() ? 8 : 0);
                if (rally().on()) return;
                if (!isOut()) {
                    hide();
                } else if (round() > 1 && lidTicks > OUT) {
                    lid(false);
                } else if (ticks >= attackIn) {
                    begin(choose(target), target);
                }
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.PITCH) hold(ticks);
                if (attackKind() == Attack.RETURN) {
                    // In front of him first, where he caught it. Where it goes is settled a moment before it does.
                    bring(ticks < 7 ? position().add(dirOfYaw(getYRot()).scale(1.7)).add(0, 3.1, 0) : overHead());
                    if (ticks < Attack.RETURN.telegraph - 5 && !aimBack()) {
                        lose();
                        return;
                    }
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case PITCH -> {
                        if (ticks == 1) pitch();
                        if (ticks >= 12) rest(20);
                    }
                    case GLOVE -> glove(ticks);
                    case SCOOT -> scoot();
                    case RETURN -> {
                        if (ticks == 1) throwBack();
                        if (ticks >= 12 && getEnemyState() == EnemyState.ATTACK) next(20);
                    }
                }
            }
            case RECOVER -> {
                // In round 2 and 3 the time out of the box is for throwing, so he throws once and waits.
                if (ticks < restFor) return;
                if (rally() == Rally.LOST) rally(Rally.NONE);
                next(new int[] {45, 60, 55}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                lid(round() == 1);
                next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Under his lid: a little tune, and in round 3 the box is off to somewhere else first. */
    private void hide() {
        if (round() == ROUNDS && !scooted && lidTicks > 15) {
            scooted = true;
            begin(Attack.SCOOT, target);
            return;
        }
        if (lidTicks % 7 == 0) playEnemySound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4f, 0.7f + 0.1f * (lidTicks / 7 % 8));
        if (lidTicks < HIDES) return;
        lid(true);
        next(8);
    }

    private Attack choose(Player player) {
        if (actions % 3 == 2 || distanceToSqr(player.getX(), getY(), player.getZ()) < 4 * 4 && actions % 2 == 1) return Attack.GLOVE;
        // The nearest one that nobody is about to pick up.
        crate = arena().crates().entrySet().stream().filter(e -> level().getNearestPlayer(e.getValue().x, e.getValue().y, e.getValue().z, 3.5, false) == null)
                .min(java.util.Comparator.comparingDouble(e -> e.getValue().distanceToSqr(position()))).map(Map.Entry::getKey).orElse(null);
        return crate == null ? Attack.GLOVE : Attack.PITCH;
    }

    private void begin(Attack kind, Player player) {
        actions++;
        struck.clear();
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        Vec3 to = player.position();
        if (kind == Attack.SCOOT) {
            // Whichever of the four spots is furthest from where he is and from whoever he looks at.
            double best = -1;
            for (int i = 0; i < 4; i++) {
                Vec3 spot = arena().centre().add(dirOfYaw(45 + i * 90).scale(SCOOT_FROM_MIDDLE));
                double far = Math.min(spot.distanceTo(position()), 11) + 0.5 * spot.distanceTo(player.position()) + random.nextDouble() * 4;
                if (far <= best || spot.distanceTo(position()) < 4) continue;
                best = far;
                scootTo = spot;
            }
            to = scootTo;
        }
        entityData.set(DATA_SPOT, to.toVector3f());
        double dx = to.x - getX(), dz = to.z - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        if (kind != Attack.SCOOT) faceYaw(yaw);
        lockTelegraph(yaw, kind == Attack.GLOVE ? GLOVE_LENGTH : (float) Math.hypot(dx, dz) + (kind == Attack.PITCH ? 2 : 0), getY());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case PITCH -> SoundEvents.ILLUSIONER_PREPARE_MIRROR;
            case GLOVE -> SoundEvents.CROSSBOW_LOADING_START.value();
            case SCOOT -> SoundEvents.MINECART_RIDING;
            case RETURN -> SoundEvents.SLIME_BLOCK_FALL;
        }, 1.4f, 1.2f);
    }

    // ---------------------------------------------------------------- attacks

    private Vec3 overHead() {
        return position().add(0, 5.4, 0);
    }

    /** The crate comes to him, and hangs over his head. */
    private void hold(int ticks) {
        Vec3 at = crate == null ? null : arena().crates().get(crate);
        // Up first, so that it doesn't come through anybody.
        if (at != null) bring(ticks < 9 ? new Vec3(at.x, overHead().y, at.z) : overHead());
    }

    private void bring(Vec3 to) {
        Vec3 at = crate == null ? null : arena().crates().get(crate);
        if (at == null) return;
        Vec3 way = to.subtract(at);
        Vec3 speed = way.scale(8);
        arena().steer(crate, speed.length() > 18 ? speed.normalize().scale(18) : speed, 0.8);
    }

    private void pitch() {
        Vec3 at = crate == null ? null : arena().crates().get(crate);
        if (at == null) return;
        Vec3 to = new Vec3(entityData.get(DATA_SPOT)).add(0, 0.8, 0), way = to.subtract(at);
        double time = way.length() / PITCH_SPEED;
        arena().steer(crate, way.scale(1 / time).add(0, -arena().gravity() * time / 2, 0), 1);
        crate = null;
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, 0.6f);
    }

    private void glove(int ticks) {
        double out = gloveOut(ticks);
        if (ticks <= GLOVE_OUT + 1) {
            Vec3 way = dirOfYaw(aimYaw());
            for (Player player : level().players()) {
                Vec3 at = player.position().subtract(position());
                double ahead = at.x * way.x + at.z * way.z, aside = Math.abs(at.x * way.z - at.z * way.x);
                if (!isValidTarget(player) || at.y > 3 || ahead < 0 || ahead > out + 0.5 || aside > GLOVE_HALF + 0.3 || !struck.add(player.getUUID())) continue;
                hit(player, "glove", GLOVE_DAMAGE, way.scale(1.3).add(0, 0.35, 0));
            }
        }
        if (ticks == 1) playEnemySound(SoundEvents.SLIME_SQUISH, 1.8f, 0.6f);
        if (ticks >= GLOVE_OUT + GLOVE_BACK) rest(15);
    }

    /** The model's {@code attack_glove} has the same numbers. */
    private static double gloveOut(double ticks) {
        double t = ticks < GLOVE_OUT ? ticks / GLOVE_OUT : 1 - (ticks - GLOVE_OUT) / GLOVE_BACK;
        return GLOVE_LENGTH * Mth.clamp(t, 0, 1);
    }

    private void scoot() {
        Vec3 way = scootTo.subtract(position()).multiply(1, 0, 1);
        double left = way.length(), step = Math.min(left, SCOOT_SPEED);
        if (left > 0.01) setPos(getX() + way.x / left * step, getY(), getZ() + way.z / left * step);
        for (Player player : level().players()) {
            Vec3 at = player.position().subtract(position());
            if (!isValidTarget(player) || Math.hypot(at.x, at.z) > SCOOT_HALF + 0.4 || at.y > 2.4 || !struck.add(player.getUUID())) continue;
            hit(player, "scoot", SCOOT_DAMAGE, new Vec3(at.x, 0, at.z).normalize().scale(0.8).add(0, 0.35, 0));
        }
        if (left > SCOOT_SPEED) return;
        // Out right after, wherever that is.
        lidTicks = HIDES - 20;
        enter(EnemyState.MOVE);
    }

    private void hit(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("jack_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        Attack kind = attackKind();
        // What he throws back is no line to get off: the ring says where to stand (JackRenderer).
        if (getEnemyState() != EnemyState.TELEGRAPH || kind == Attack.RETURN) return List.of();
        float progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        List<Mark> out = new ArrayList<>();
        out.add(Mark.line(here, aimYaw(), telegraphLength(), switch (kind) {
            case PITCH -> PITCH_HALF;
            case GLOVE -> GLOVE_HALF;
            default -> SCOOT_HALF;
        }, progress, flash, 0));
        return out;
    }

    /** The crate to throw, or null. */
    public @Nullable Vec3 crateToThrow() {
        Vector3f at = entityData.get(DATA_CRATE);
        return at.y == 0 ? null : new Vec3(at);
    }

    /** The middle of the rally's crate as this client draws it, or null. */
    public @Nullable Vec3 rallyCrate(float partialTick) {
        UUID body = entityData.get(DATA_BODY).orElse(null);
        return body == null ? null : SableBridge.onBody(level(), body, Vec3.atCenterOf(entityData.get(DATA_BLOCK)), partialTick);
    }

    /** Where he throws it back to: feet on the floor. */
    public Vec3 returnSpot() {
        return new Vec3(entityData.get(DATA_SPOT));
    }

    public Cue shownCue() {
        return Cue.values()[entityData.get(DATA_CUE)];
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
        builder.define(DATA_OUT, true);
        builder.define(DATA_SPOT, new Vector3f());
        builder.define(DATA_CRATE, new Vector3f());
        builder.define(DATA_RALLY, (byte) 0);
        builder.define(DATA_HITS, (byte) 0);
        builder.define(DATA_CLOCK, 0);
        builder.define(DATA_BODY, Optional.empty());
        builder.define(DATA_BLOCK, BlockPos.ZERO);
    }

    @Override
    protected String attackName() {
        return "pitch";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("pitch", "glove", "roll", "return");
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("roll");
    }

    /** Under his lid he is as good as gone, and he goes there and comes back in one movement. */
    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        if (state != EnemyState.IDLE && state != EnemyState.MOVE && state != EnemyState.RECOVER) return super.stateAnimation(state);
        if (rally().on()) return ANIM_READY;
        if (rally() == Rally.LOST) return ANIM_GIGGLE;
        if (isOut()) return clientLidTicks < POPS ? ANIM_POP : super.stateAnimation(state);
        return clientLidTicks < DUCKS ? ANIM_DUCK : ANIM_HIDDEN;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
