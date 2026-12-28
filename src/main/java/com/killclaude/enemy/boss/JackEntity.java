package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.physics.BodyTarget;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
 * Jack, The Toy Chest's boss (docs/BOSSES.md §38): a jack-in-the-box that throws the room's crates at people. One thrown back knocks him
 * over the edge of his box. From round 2 he only comes out now and then, and in round 3 his box goes somewhere else in between.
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

    /** How long the two movements last, in ticks. */
    private static final int POPS = 8, DUCKS = 6;
    private static final RawAnimation ANIM_POP = RawAnimation.begin().thenPlayAndHold("pop"), ANIM_DUCK = RawAnimation.begin().thenPlayAndHold("duck"),
            ANIM_HIDDEN = RawAnimation.begin().thenLoop("hidden");

    /** @param anim its animations are {@code telegraph_<anim>} and {@code attack_<anim>} */
    enum Attack {
        /** A crate comes up over his head, and then at somebody. */
        PITCH("pitch", 32),
        /** A boxing glove on a spring. */
        GLOVE("glove", 20),
        /** The whole box goes across the floor. Only with the lid shut. */
        SCOOT("roll", 26);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What he wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, THROW, WAIT;

        public Component text() {
            return Component.translatable("killclaude.boss.jack.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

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
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_OUT = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where the crate goes that he holds up. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.VECTOR3);
    /** The crate to throw back. Height 0 is none. */
    private static final EntityDataAccessor<Vector3f> DATA_CRATE = SynchedEntityData.defineId(JackEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private int attackIn = 40, restFor, actions, lidTicks;
    private @Nullable String crate;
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

    // ---------------------------------------------------------------- hit with a crate

    @Override
    public void struckBy(UUID body, ServerPlayer by) {
        if (!isUp()) return;
        if (isOut()) {
            fall();
        } else {
            playEnemySound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.2f, 1.3f);
        }
    }

    private void fall() {
        crate = null;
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
    }

    private void cue() {
        Vec3 near = null;
        if (isUp() && isOut() && sinceOpened() > 60 && target != null) {
            for (var one : arena().crates().entrySet()) {
                if (one.getKey().equals(crate)) continue;
                if (near == null || one.getValue().distanceToSqr(target.position()) < near.distanceToSqr(target.position())) near = one.getValue();
            }
        }
        entityData.set(DATA_CRATE, near == null ? new Vector3f() : near.toVector3f());
        entityData.set(DATA_CUE, (byte) (near != null ? Cue.THROW : isUp() && !isOut() ? Cue.WAIT : Cue.NONE).ordinal());
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (isUp()) lidTicks++;
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), isOut() ? 8 : 0);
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
                }
            }
            case RECOVER -> {
                // In round 2 and 3 the time out of the box is for throwing, so he throws once and waits.
                if (ticks >= restFor) next(new int[] {45, 60, 55}[round() - 1]);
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
        }, 1.4f, 1.2f);
    }

    // ---------------------------------------------------------------- attacks

    private Vec3 overHead() {
        return position().add(0, 5.4, 0);
    }

    /** The crate comes to him, and hangs over his head. */
    private void hold(int ticks) {
        Vec3 at = crate == null ? null : arena().crates().get(crate);
        if (at == null) return;
        // Up first, so that it doesn't come through anybody.
        Vec3 way = (ticks < 9 ? new Vec3(at.x, overHead().y, at.z) : overHead()).subtract(at);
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
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        List<Mark> out = new ArrayList<>();
        out.add(Mark.line(here, aimYaw(), telegraphLength(), switch (kind) {
            case PITCH -> PITCH_HALF;
            case GLOVE -> GLOVE_HALF;
            case SCOOT -> SCOOT_HALF;
        }, progress, flash, 0));
        return out;
    }

    /** The crate to throw, or null. */
    public @Nullable Vec3 crateToThrow() {
        Vector3f at = entityData.get(DATA_CRATE);
        return at.y == 0 ? null : new Vec3(at);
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
    }

    @Override
    protected String attackName() {
        return "pitch";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("pitch", "glove", "roll");
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("roll");
    }

    /** Under his lid he is as good as gone, and he goes there and comes back in one movement. */
    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        if (state != EnemyState.IDLE && state != EnemyState.MOVE && state != EnemyState.RECOVER) return super.stateAnimation(state);
        if (isOut()) return clientLidTicks < POPS ? ANIM_POP : super.stateAnimation(state);
        return clientLidTicks < DUCKS ? ANIM_DUCK : ANIM_HIDDEN;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
