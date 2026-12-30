package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.HookTarget;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Stargazer, Line of Sight's boss (docs/BOSSES.md §3): out of reach until the Hookshot brings it down. By the
 * eye while it strains, then by the handle on its back, then by the one on top from the air. Its room is with it: its lamp
 * sweeps the floor, it stamps slabs of the floor out from under you, and it puts out the anchor you hang on.
 */
public class StargazerEntity extends BossEntity implements HookTarget, FloorMarks {
    public static final double HP_PER_ROUND = 110;

    static final int STARE_TELEGRAPH = 24;      // 1.2 s
    static final int DROP_TELEGRAPH = 40;       // 2 s
    static final int BLACKOUT_TELEGRAPH = 30;   // 1.5 s
    /** How long the beam takes across the floor, and how far it goes to each side of where the eye looks. */
    private static final int SWEEP_TICKS = 30;
    private static final float SWEEP_HALF = 50;
    /** The beam: half its width, how high it reaches, and how close to the spot under the lamp it starts. */
    private static final double BEAM_HALF = 0.7, BEAM_HIGH = 1.0, BEAM_FROM = 1.5;
    private static final float STARE_DAMAGE = 3f;
    private static final int OPEN_TICKS = 60, RECOVER_TICKS = 25, STUN_TICKS = 140;
    /** After a round: time for the floor to go before it does anything. */
    private static final int ROUND_PAUSE = 100;
    /** That floor is cracked for this long first. */
    private static final int ROUND_CRACK = 50;
    /** By round: how long the floor is left alone before it stamps, and how long what it stamped out stays away. */
    private static final int[] STAMP_AFTER = {300, 200, 160}, GONE = {160, 80, 110};
    /** Slabs that come back glitter for this long first. */
    private static final int COMING = 20;
    private static final int BLACKOUT_TICKS = 100;
    private static final int TUG_TICKS = 6;
    private static final double REACH = 3.6;

    enum Attack {
        STARE, DROP, BLACKOUT;

        String anim() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What a player should do about it now. */
    public enum Advice {
        WAIT, FRONT, EYE, BEHIND, BACK, UP, TOP;

        /** It can be hooked at this moment, from where they are. */
        public boolean isNow() {
            return this == EYE || this == BACK || this == TOP;
        }

        public Component text() {
            return Component.translatable("killclaude.boss.stargazer.do." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** What to do is only written over it once a round has gone on this long. */
    private static final int ADVICE_AFTER = 160;

    /**
     * The room it fights in, in world coordinates. A room may have a floor of slabs round a middle, like the petals of a
     * flower: slab {@code i} of {@code n} lies {@code i * 360 / n} degrees from east, turning south. Pieces are numbered
     * with the slabs first and the middle after them, and a set of pieces is one bit each.
     */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far a floor without slabs still goes in this round. */
        double floorRadius(int round);

        /** The anchors players can swing on. None: it stays low enough to jump over. */
        List<BlockPos> anchors();

        void setAnchor(BlockPos at, boolean live);

        /** How many slabs the floor has. None: it is one piece and stays. */
        default int slabs() {
            return 0;
        }

        /** How far from the middle a slab starts and ends, and half its width in degrees. */
        default Vector3f slabShape() {
            return new Vector3f();
        }

        /** Somewhere to stand, or to lie, in the middle of this slab. */
        default Vec3 slabMiddle(int slab) {
            return centre();
        }

        /** The piece of floor at or under this spot, or -1 where the floor is none of them. */
        default int pieceAt(Vec3 at) {
            return -1;
        }

        /** Makes the floor this: the pieces that are there, and which of them are cracked and about to go. */
        default void floor(int up, int cracked) {}

        /** Every tick while these pieces are about to come back. */
        default void coming(int pieces) {}
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.BYTE);
    /** Which way round the beam goes: 1 or -1. */
    private static final EntityDataAccessor<Byte> DATA_SWEEP = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.BYTE);
    /** The pieces that are there, from bit 8 the cracked ones, from bit 16 how many slabs there are. */
    private static final EntityDataAccessor<Integer> DATA_FLOOR = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_CENTRE = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SLAB = SynchedEntityData.defineId(StargazerEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private double orbit;
    private int attackIn = 50;
    private boolean blackedOut;
    private @Nullable BlockPos dimming;
    /** Anchors it has put out, and when each comes back. */
    private final Map<BlockPos, Integer> dark = new HashMap<>();
    /** Who this sweep of the beam has hit. */
    private final Set<UUID> swept = new HashSet<>();
    /** The floor: the pieces that are there, and the cracked ones among them. Set once it knows its room and its round. */
    private boolean floorSet;
    private int up, cracked;
    /** What the floor becomes next and in how many ticks, and what after that. -1: nothing is due. */
    private int nextUp = -1, nextIn, thenUp = -1, thenIn;
    /** Ticks the floor has been left alone. */
    private int floorAge;
    /** The slabs its stamp takes. */
    private int stamping;
    private @Nullable ServerPlayer puller;
    private boolean riding;
    private Vec3 landing = Vec3.ZERO;
    /** Client: when this round, or the last time it was down, was over. */
    private int shutSince;
    /** Client: what is cracked, and since when. */
    private int crackedSeen, crackedSince;

    public StargazerEntity(EntityType<? extends StargazerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.floorSet = false;
        this.entityData.set(DATA_CENTRE, arena.centre().toVector3f());
        this.entityData.set(DATA_SLAB, arena.slabShape());
    }

    /** The anchors of its room, lit or not. */
    public List<BlockPos> anchors() {
        return arena().anchors();
    }

    /** Spawned without a room, it takes the floor under it. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            setArena(new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double floorRadius(int round) {
                    return 12;
                }

                @Override
                public List<BlockPos> anchors() {
                    return List.of();
                }

                @Override
                public void setAnchor(BlockPos at, boolean live) {}
            });
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the floor

    /** How many slabs its floor has. On both sides. */
    public int slabs() {
        return this.entityData.get(DATA_FLOOR) >> 16 & 0xFF;
    }

    /** Whether this piece of the floor is there, cracked or not. On both sides. */
    public boolean isUp(int piece) {
        return (this.entityData.get(DATA_FLOOR) >> piece & 1) != 0;
    }

    private boolean isCracked(int piece) {
        return (this.entityData.get(DATA_FLOOR) >> 8 + piece & 1) != 0;
    }

    /** The middle of its floor, at foot height. On both sides. */
    public Vec3 floorCentre() {
        return new Vec3(this.entityData.get(DATA_CENTRE));
    }

    /** How far from the middle a slab starts and ends, and half its width in degrees. On both sides. */
    public Vector3f slabShape() {
        return this.entityData.get(DATA_SLAB);
    }

    /** Which way this slab lies from the middle. On both sides. */
    public float slabYaw(int slab) {
        return slab * 360f / Math.max(1, slabs()) - 90;
    }

    /** Somewhere to stand on this slab. */
    public Vec3 slabMiddle(int slab) {
        return arena().slabMiddle(slab);
    }

    private int middle() {
        return 1 << arena().slabs();
    }

    /** Every other slab, this one among them. */
    private int half(int with) {
        int out = 0;
        for (int i = with & 1; i < arena().slabs(); i += 2) out |= 1 << i;
        return out;
    }

    /** This slab and the one across from it. */
    private int pair(int slab) {
        int n = arena().slabs();
        return 1 << Math.floorMod(slab, n) | 1 << Math.floorMod(slab + n / 2, n);
    }

    private void showFloor() {
        arena().floor(this.up, this.cracked);
        this.entityData.set(DATA_FLOOR, this.up | this.cracked << 8 | arena().slabs() << 16);
    }

    /** The floor a round starts with, for one that is put into the middle of a fight. */
    private void setFloor() {
        this.floorSet = true;
        if (arena().slabs() == 0) return;
        this.up = switch (round()) {
            case 1 -> middle() * 2 - 1;
            case 2 -> half(0);
            default -> pair(0);
        };
        this.cracked = 0;
        this.nextUp = this.thenUp = -1;
        showFloor();
    }

    private void tickFloor(EnemyState state) {
        // It lies still while it is down, and so does its floor.
        if (state == EnemyState.YANKED || state == EnemyState.STUNNED) return;
        if (this.nextUp < 0) {
            this.floorAge++;
            return;
        }
        if (--this.nextIn > 0) {
            if (this.nextIn <= COMING && (this.nextUp & ~this.up) != 0) arena().coming(this.nextUp & ~this.up);
            return;
        }
        nextFloor();
    }

    private void nextFloor() {
        this.up = this.nextUp;
        this.cracked = 0;
        this.nextUp = this.thenUp;
        this.nextIn = this.thenIn;
        this.thenUp = -1;
        this.floorAge = 0;
        showFloor();
    }

    /** The slab nearest to this spot among these, or -1. */
    private int slabNear(Vec3 at, int among) {
        int best = -1;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < arena().slabs(); i++) {
            double d = arena().slabMiddle(i).distanceToSqr(at);
            if ((among >> i & 1) != 0 && d < nearest) {
                nearest = d;
                best = i;
            }
        }
        return best;
    }

    /** Somewhere it can lie, as near to this spot as the floor allows. */
    private Vec3 footing(Vec3 want) {
        Arena arena = arena();
        Vec3 centre = arena.centre();
        want = new Vec3(want.x, centre.y, want.z);
        if (arena.slabs() == 0) {
            Vec3 at = want.subtract(centre);
            double far = Math.hypot(at.x, at.z), most = arena.floorRadius(round()) - 2;
            return centre.add(at.scale(far > most ? most / far : 1));
        }
        int sound = this.up & ~this.cracked, piece = arena.pieceAt(want);
        if (piece >= 0 && (sound >> piece & 1) != 0) return want;
        int slab = slabNear(want, sound);
        return slab < 0 || (sound & middle()) != 0 && centre.distanceToSqr(want) < arena.slabMiddle(slab).distanceToSqr(want) ? centre : arena.slabMiddle(slab);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.attackIn = ROUND_PAUSE;
        this.blackedOut = false;
        enter(EnemyState.MOVE);
        if (arena().slabs() == 0) return;
        if (!this.floorSet) setFloor();
        // Round 2 keeps every other slab, the three with the most people on them. Round 3 the one it lies on and the one across.
        int slabs = middle() - 1;
        int keep = round == 2 ? half(crowded()) : pair(Math.max(0, slabNear(position(), this.up & slabs)));
        this.cracked = this.up & ~keep;
        this.nextUp = keep;
        this.nextIn = ROUND_CRACK;
        this.thenUp = -1;
        showFloor();
    }

    /** 0 or 1: whether more players stand on the even slabs or on the odd ones. */
    private int crowded() {
        int[] on = new int[2];
        for (ServerPlayer player : foes()) {
            int slab = slabNear(player.position(), -1);
            if (slab >= 0) on[slab & 1]++;
        }
        return on[1] > on[0] ? 1 : 0;
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (!this.floorSet) setFloor();
        tickFloor(state);
        offerGrip(state);
        switch (state) {
            case IDLE -> {
                if (this.target != null) enter(EnemyState.MOVE);
            }
            case MOVE -> {
                hover();
                if (this.target == null) return;
                turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 3);
                if (ticks >= this.attackIn) attack();
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.BLACKOUT && this.dimming != null && ticks % 2 == 0) {
                    // A thread of light from its lamp to the anchor it means.
                    Vec3 from = eye(), to = Vec3.atCenterOf(this.dimming), way = to.subtract(from);
                    for (double d = 1; d < way.length(); d += 1.2) particles(ParticleTypes.END_ROD, from.add(way.normalize().scale(d)), 1, 0.03);
                    particles(ParticleTypes.ELECTRIC_SPARK, to, 6, 0.45);
                    if (ticks % 6 == 0) soundAt(this.dimming, 0.6f + ticks * 0.03f);
                }
                if (attackKind() == Attack.DROP && ticks % 8 == 0) playEnemySound(SoundEvents.DEEPSLATE_BREAK, 1.6f, 0.5f + ticks * 0.02f);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim());
            }
            case ATTACK -> tickAttack(ticks);
            case OPEN -> {
                if (ticks >= OPEN_TICKS) next(45);
            }
            case RECOVER -> {
                if (ticks >= RECOVER_TICKS) next(45);
            }
            case YANKED -> tickYanked(ticks);
            case STUNNED -> {
                if (ticks >= STUN_TICKS) {
                    playEnemySound(SoundEvents.BEACON_DEACTIVATE, 1f, 1.4f);
                    next(60);
                }
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    /** Circles: over the floor, and in the last round out over the slabs and the drop. */
    private void hover() {
        boolean out = round() == 3;
        this.orbit += out ? 0.011 : 0.013;
        double radius = arena().anchors().isEmpty() ? 5 : out ? 11 : 3.5;
        double height = arena().anchors().isEmpty() ? 3 : out ? 6 : 7.5;
        glide(arena().centre().add(Math.cos(this.orbit) * radius, height, Math.sin(this.orbit) * radius), 0.35);
    }

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    /** Somebody its lamp can reach: on the floor, or on the ledge beside it. */
    private @Nullable Player onTheFloor() {
        double floor = arena().centre().y;
        if (this.target != null && Math.abs(this.target.getY() - floor) < 3) return this.target;
        for (ServerPlayer player : foes()) if (Math.abs(player.getY() - floor) < 3) return player;
        return null;
    }

    /**
     * What it does next. The floor comes first when it has been left alone long enough, then whoever hangs from an anchor, then
     * whoever stands. With nobody on the floor and nobody hanging, it waits.
     */
    private void attack() {
        Arena arena = arena();
        int slabs = this.up & middle() - 1;
        this.dimming = hangingFrom();
        Player standing = onTheFloor();
        Attack kind;
        if (arena.slabs() > 0 && slabs != 0 && this.nextUp < 0 && this.floorAge >= STAMP_AFTER[round() - 1]) {
            kind = Attack.DROP;
        } else if (this.dimming != null && (!this.blackedOut || arena.slabs() > 0 && this.up == 0 || round() == 3)) {
            kind = Attack.BLACKOUT;
        } else if (standing != null) {
            kind = Attack.STARE;
        } else {
            this.attackIn = this.stateTicks + 10;
            return;
        }
        this.blackedOut = kind == Attack.BLACKOUT;
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        Player at = standing != null ? standing : this.target;
        double dx = at.getX() - getX(), dz = at.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        lockTelegraph(yaw, (float) Mth.clamp(Math.sqrt(dx * dx + dz * dz) + 8, 10, 26), arena.centre().y);
        faceYaw(yaw);
        if (kind == Attack.STARE) {
            this.swept.clear();
            this.entityData.set(DATA_SWEEP, (byte) -this.entityData.get(DATA_SWEEP));
        }
        if (kind == Attack.DROP) {
            // In the first round every other slab, and the middle stays: there is always somewhere to walk to.
            this.stamping = round() == 1 ? slabs & half(Math.max(0, slabNear(at.position(), slabs))) : slabs;
            this.cracked = this.stamping;
            showFloor();
        }
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim());
        playEnemySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.4f, kind == Attack.DROP ? 0.7f : 1.3f);
    }

    /** A lit anchor someone is hanging from, or null. */
    private @Nullable BlockPos hangingFrom() {
        for (Player player : level().players()) {
            if (!isValidTarget(player) || player.onGround()) continue;
            for (BlockPos anchor : arena().anchors()) {
                if (!this.dark.containsKey(anchor) && Vec3.atCenterOf(anchor).distanceToSqr(player.getEyePosition()) < 3.5 * 3.5) return anchor;
            }
        }
        return null;
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case STARE -> {
                if (ticks == 1) playEnemySound(SoundEvents.BEACON_ACTIVATE, 1.6f, 1.7f);
                sweep(ticks);
                if (ticks < SWEEP_TICKS) return;
                if (round() == 1) {
                    enter(EnemyState.OPEN);
                    playEnemySound(SoundEvents.BELL_RESONATE, 1.4f, 1.6f);
                } else {
                    enter(EnemyState.RECOVER);
                }
            }
            case DROP -> {
                if (ticks == 3) stamp();
                if (ticks >= 10) enter(EnemyState.RECOVER);
            }
            case BLACKOUT -> {
                BlockPos at = this.dimming;
                if (ticks == 1 && at != null) {
                    arena().setAnchor(at, false);
                    this.dark.put(at, tickCount + BLACKOUT_TICKS);
                    particles(ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(at), 14, 0.4);
                    soundAt(at, 0.5f);
                }
                if (ticks >= 10) enter(EnemyState.RECOVER);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (getEnemyState() == EnemyState.STUNNED || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.SPAWNING) this.shutSince = tickCount;
            int now = this.entityData.get(DATA_FLOOR) >> 8 & 0xFF;
            if (now != this.crackedSeen) {
                this.crackedSeen = now;
                this.crackedSince = tickCount;
            }
            return;
        }
        // The way up: to the last handle, and off a floor that is going or gone.
        boolean floorless = this.floorSet && arena().slabs() > 0 && (this.up & ~this.cracked) == 0 && !isFreed();
        if (round() == 3 && offering(getEnemyState()) && tickCount % 6 == 0 || floorless && tickCount % 3 == 0) {
            for (BlockPos anchor : arena().anchors()) if (!this.dark.containsKey(anchor)) particles(ParticleTypes.GLOW, Vec3.atCenterOf(anchor), 2, 0.5);
        }
        if (this.dark.isEmpty()) return;
        this.dark.entrySet().removeIf(entry -> {
            if (tickCount < entry.getValue() && !isFreed()) return false;
            arena().setAnchor(entry.getKey(), true);
            soundAt(entry.getKey(), 1.6f);
            return true;
        });
    }

    /** Where the beam points, this many ticks into its sweep. On both sides. */
    private float beamYaw(float ticks) {
        return aimYaw() + this.entityData.get(DATA_SWEEP) * SWEEP_HALF * (2 * Mth.clamp(ticks / SWEEP_TICKS, 0, 1) - 1);
    }

    /**
     * Its lamp draws a line over the floor, from under it outward, and the line goes round like a skipping rope. Whoever it
     * passes while they stand is hit, once. Jumping clears it, and so does hanging from an anchor.
     */
    private void sweep(int ticks) {
        int turn = this.entityData.get(DATA_SWEEP);
        float before = beamYaw(ticks - 1), now = beamYaw(ticks);
        double floor = telegraphFloorY(), length = telegraphLength();
        Vec3 from = new Vec3(getX(), floor, getZ()), along = dirOfYaw(now);
        for (double d = BEAM_FROM; d <= length; d += 0.9) particles(ParticleTypes.END_ROD, from.add(along.scale(d)).add(0, 0.25, 0), 1, 0.05);
        Vec3 lamp = eye();
        for (double t = 0.15; t < 1; t += 0.2) particles(ParticleTypes.END_ROD, lamp.lerp(from.add(along.scale(length * 0.5)), t), 1, 0.05);
        if (ticks % 4 == 1) playEnemySound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 0.8f + ticks * 0.03f);
        for (ServerPlayer player : foes()) {
            double height = player.getY() - floor, dx = player.getX() - from.x, dz = player.getZ() - from.z, far = Math.hypot(dx, dz);
            if (height < -1 || height >= BEAM_HIGH || far < BEAM_FROM || far > length) continue;
            float yaw = yawOf(dx, dz);
            double wide = Math.toDegrees(BEAM_HALF / far);
            // Ahead of it a tick ago and not ahead of it now: it went over them.
            if (Mth.wrapDegrees(yaw - before) * turn < -wide || Mth.wrapDegrees(yaw - now) * turn > wide || !this.swept.add(player.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_STARGAZER_STARE, DamageEvent.Kind.AREA, STARE_DAMAGE)
                    .knockback(dirOfYaw(yaw + 90 * turn).scale(0.6).add(0, 0.4, 0)));
        }
    }

    /** It stamps the air, and the cracked slabs go. Then, for a while, there is less floor or none: what comes back is not what went. */
    private void stamp() {
        int went = this.stamping, slabs = middle() - 1;
        this.up &= ~went;
        this.cracked = 0;
        this.floorAge = 0;
        this.nextIn = GONE[round() - 1];
        this.nextUp = switch (round()) {
            case 1 -> this.up | went;
            case 2 -> slabs & ~went;
            default -> pair(Integer.numberOfTrailingZeros(went) + 1);
        };
        showFloor();
        particles(ParticleTypes.GUST, new Vec3(getX(), telegraphFloorY() + 0.2, getZ()), 2, 0.5);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.4f, 0.8f);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        List<Mark> out = new ArrayList<>();
        EnemyState state = getEnemyState();
        float ticks = clientTelegraphTicks(partialTick);
        if (attackKind() == Attack.STARE && (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK)) {
            Vec3 here = getPosition(partialTick);
            Vec3 at = new Vec3(here.x, telegraphFloorY(), here.z);
            boolean warns = state == EnemyState.TELEGRAPH;
            // All it will pass over, and the edge it starts from. Then the beam itself.
            out.add(Mark.fan(at, aimYaw(), telegraphLength(), SWEEP_HALF, warns ? telegraphProgress(partialTick) : 0, warns && FloorMarks.flashes(STARE_TELEGRAPH - ticks)));
            out.add(Mark.line(at, beamYaw(warns ? 0 : ticks), telegraphLength(), (float) BEAM_HALF, 1, true, 0));
        }
        int slabs = slabs();
        if (this.crackedSeen == 0 || slabs == 0) return out;
        // What is cracked goes: with its stamp, or at the start of a round.
        float lasts = state == EnemyState.TELEGRAPH && attackKind() == Attack.DROP ? DROP_TELEGRAPH : ROUND_CRACK, since = tickCount - this.crackedSince + partialTick;
        float progress = Mth.clamp(since / lasts, 0, 1);
        boolean flash = FloorMarks.flashes(lasts - since);
        Vec3 centre = floorCentre();
        Vector3f shape = slabShape();
        for (int i = 0; i < slabs; i++) if (isCracked(i)) out.add(new Mark(true, centre, slabYaw(i), shape.y, shape.z, progress, flash, 0, shape.x));
        if (isCracked(slabs)) out.add(Mark.disc(centre, shape.x, progress, flash, 0));
        return out;
    }

    // ---------------------------------------------------------------- the hook

    /** Null while there is nothing to do but hit it. Works on both sides. */
    public @Nullable Advice advice(Player player) {
        EnemyState state = getEnemyState();
        boolean shut = switch (state) {
            case MOVE, TELEGRAPH, ATTACK, OPEN, RECOVER -> true;
            default -> false;
        };
        if (!shut) return null;
        boolean placed = wellPlaced(player);
        return switch (round()) {
            case 1 -> state != EnemyState.OPEN ? Advice.WAIT : placed ? Advice.EYE : Advice.FRONT;
            case 2 -> placed ? Advice.BACK : Advice.BEHIND;
            default -> placed ? Advice.TOP : Advice.UP;
        };
    }

    /** Client: they have been at this round for a while, so it is written out. */
    public boolean spellsItOut() {
        return tickCount - this.shutSince > ADVICE_AFTER;
    }

    /** Client: how much of the time its eye is open has gone, 0 to 1. */
    public float openFor(float partialTick) {
        return Mth.clamp(clientTelegraphTicks(partialTick) / OPEN_TICKS, 0, 1);
    }

    private Vec3 eye() {
        return position().add(0, 1.3, 0).add(dirOfYaw(getYRot()).scale(1.3));
    }

    /** Where to hook it now. */
    private Vec3 grip() {
        return switch (round()) {
            case 1 -> eye();
            case 2 -> position().add(0, 1.3, 0).subtract(dirOfYaw(getYRot()).scale(1.6));
            default -> position().add(0, 2.9, 0);
        };
    }

    /** Whether it can be hooked at all right now, from the right place. */
    private boolean offering(EnemyState state) {
        return switch (state) {
            case OPEN -> true;
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> round() > 1;
            default -> false;
        };
    }

    private void offerGrip(EnemyState state) {
        if (offering(state) && tickCount % 4 == 0) particles(round() == 1 ? ParticleTypes.FLAME : ParticleTypes.WAX_ON, grip(), 2, 0.2);
    }

    /** Is this player where this round wants them? */
    public boolean wellPlaced(Player player) {
        return wellPlaced(player.position(), player.onGround());
    }

    /** The same for somebody who would stand, or hang, at this spot. */
    public boolean wellPlaced(Vec3 at, boolean onGround) {
        Vec3 to = at.subtract(position());
        double facing = Mth.degreesDifferenceAbs(yawOf(to.x, to.z), getYRot());
        return switch (round()) {
            case 1 -> facing < 100;
            case 2 -> facing > 105;
            // Level with it will do: they fall while the hook is on its way.
            default -> !onGround && at.y > getY() - 0.5;
        };
    }

    @Override
    public boolean canHook(Player player) {
        EnemyState state = getEnemyState();
        return state == EnemyState.STUNNED || offering(state) && wellPlaced(player);
    }

    @Override
    public boolean comesToYou() {
        return round() < 3 && !isDown();
    }

    @Override
    public Vec3 aimPoint() {
        return isDown() ? getBoundingBox().getCenter() : grip();
    }

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        EnemyState state = getEnemyState();
        // Down: a quick way over to it.
        if (state == EnemyState.STUNNED) return Answer.REEL;
        boolean busy = switch (state) {
            case MOVE, TELEGRAPH, ATTACK, OPEN, RECOVER -> false;
            default -> true;
        };
        if (busy || !marked && !canHook(player)) {
            if (!isFreed() && state != EnemyState.YANKED) {
                clink();
                particles(ParticleTypes.WAX_ON, grip(), 12, 0.3);
                Advice advice = advice(player);
                if (advice != null && !advice.isNow()) player.displayClientMessage(advice.text(), true);
            }
            return Answer.SLIP;
        }
        yank(player);
        return round() == 3 ? Answer.REEL : Answer.HOLD;
    }

    /** The grip of this round. In the last it is just over the handle, so whoever rides it down ends up on the lid. */
    @Override
    public Vec3 hookPoint() {
        return round() == 3 ? position().add(0, 3.9, 0) : aimPoint();
    }

    @Override
    public boolean holdsHook() {
        return getEnemyState() == EnemyState.YANKED || isDown();
    }

    private void yank(@Nullable ServerPlayer player) {
        this.puller = player;
        this.riding = false;
        if (!this.floorSet) setFloor();
        if (arena().slabs() > 0) {
            // Caught as it was about to stamp: the floor it cracked holds.
            if (getEnemyState() == EnemyState.TELEGRAPH && attackKind() == Attack.DROP) {
                this.cracked = 0;
                showFloor();
            }
            // With no floor at all, what was to come back comes now: it needs somewhere to lie.
            if (this.up == 0 && this.nextUp >= 0) nextFloor();
        }
        if (round() == 3 || player == null) {
            this.landing = footing(position());
        } else {
            // In front of whoever pulled, and on the floor that is left.
            Vec3 out = new Vec3(getX() - player.getX(), 0, getZ() - player.getZ());
            this.landing = footing(player.position().add(out.lengthSqr() < 0.01 ? new Vec3(REACH, 0, 0) : out.normalize().scale(REACH)));
        }
        enter(EnemyState.YANKED);
        playEnemySound(SoundEvents.CHAIN_BREAK, 1.6f, 0.7f);
    }

    private void tickYanked(int ticks) {
        if (round() == 3 && !this.riding && this.puller != null) {
            // It holds until they arrive. Letting go on the way loses it.
            if (HookEntity.holds(this.puller, this) && ticks < 50) {
                if (HookMotion.chest(this.puller).distanceTo(hookPoint()) < HookMotion.HANG_DISTANCE + 0.6) {
                    this.riding = true;
                    playEnemySound(SoundEvents.IRON_GOLEM_HURT, 1.5f, 0.8f);
                }
                return;
            }
            this.puller = null;
            next(30);
            return;
        }
        if (round() < 3 && ticks <= TUG_TICKS) return;
        if (!rush(this.landing, 0.95)) return;
        this.puller = null;
        shove(0);
        enter(EnemyState.STUNNED);
        particles(ParticleTypes.CLOUD, position(), 30, 1.2);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.9f);
    }

    @Override
    public void forceDown() {
        EnemyState state = getEnemyState();
        switch (state) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER, OPEN -> yank(null);
            default -> {}
        }
    }

    // ---------------------------------------------------------------- odds and ends

    private void particles(ParticleOptions kind, Vec3 at, int count, double spread) {
        if (level() instanceof ServerLevel server) server.sendParticles(kind, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    private void soundAt(BlockPos at, float pitch) {
        level().playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.9f, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_SWEEP, (byte) 1);
        builder.define(DATA_FLOOR, 0);
        builder.define(DATA_CENTRE, new Vector3f());
        builder.define(DATA_SLAB, new Vector3f());
    }

    @Override
    public int firstHintAfter() {
        return 140;
    }

    @Override
    protected String attackName() {
        return "stare";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("stare", "drop", "blackout");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case STARE -> STARE_TELEGRAPH;
            case DROP -> DROP_TELEGRAPH;
            case BLACKOUT -> BLACKOUT_TELEGRAPH;
        };
    }

    /** Its warnings are its own: {@link #floorMarks}. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.NONE;
    }
}
