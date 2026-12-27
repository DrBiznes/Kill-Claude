package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
 * The Skipper, The Toy Boat's boss (docs/BOSSES.md §28): a roly-poly that slides whenever the deck tips. Slid into the mast, it is
 * down. From round 2 its anchor holds it in place, except while it has thrown it. In round 3 a swell rolls the deck as well.
 * It lives in the deck's own coordinates: {@code along} the ship (x) and {@code across} it (z), from the middle.
 */
public class SkipperEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 130;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    private static final double WALK = 0.12, KEEP_AWAY = 2.8;
    /** Degrees of tilt from which it slides, and what a full tilt of twelve adds to its speed every tick. */
    private static final double SLIDES_AT = 5, PULL = 0.035, FASTEST = 0.7;
    /** How close it comes to the middle of a mast, and how fast it must be to come off worse. */
    private static final double MAST = 1.9, CRASH = 0.22;
    private static final double RAIL = 1.7;
    private static final double SWELL = 9;
    private static final int SWELL_TICKS = 140;

    private static final float ROCK_DAMAGE = 5, ANCHOR_DAMAGE = 4, BALL_DAMAGE = 3, SLIDE_DAMAGE = 3;
    private static final float ROCK_LENGTH = 6, ROCK_HALF = 1.6f, ANCHOR_RADIUS = 2.2f, DRAG_HALF = 0.9f;
    private static final int ROCK_BEAT = 14, ANCHOR_LANDS = 8, ANCHOR_HOLDS = 110, DRAG_WARNS = 18, DRAG_TICKS = 14;
    private static final int[] ROCKS = {2, 2, 3}, BALLS = {3, 4, 5};

    /** @param anim whose animations of the stand-in model it borrows */
    enum Attack {
        /** Slams down in front, and swings back to slam down behind. */
        ROCK("sweep", 18),
        /** Throws its anchor. While that lies there nothing holds it; then it drags it back. */
        ANCHOR("charge", 22),
        /** Cannonballs roll across the deck from the high side to the low one. */
        BALLS("whistle", 24);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, MAST, BAIT, TIP;

        public boolean isNow() {
            return this == TIP;
        }

        public Component text() {
            return Component.translatable("killclaude.boss.skipper.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** The deck it fights on. */
    public interface Arena {
        /** Middle of the level deck, at foot height, in the world. */
        Vec3 centre();

        /** From the middle to the ends, and to the sides. */
        double halfLength();

        double halfWidth();

        /** Masts, from the middle: x along, z across. */
        List<Vec3> masts();

        /** Degrees, above 0 when the south side is low. */
        double tilt();

        /** Degrees added to that until this is called again. */
        void swell(double degrees);

        /** Where a spot on the level deck is now, in the world. */
        Vec3 onDeck(Vec3 level);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.BYTE);
    /** 0 none, 1 on its way or lying there, 2 about to be dragged back, 3 being dragged. */
    private static final EntityDataAccessor<Byte> DATA_ANCHOR = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_ANCHOR_AT = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_MAST_AT = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_SLOPE = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.FLOAT);
    /** The west end of the deck, halfway across: what the lanes are counted from. */
    private static final EntityDataAccessor<Vector3f> DATA_DECK = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.VECTOR3);
    /** Half blocks from the west end for each cannonball's lane, seven bits each and one more than it is, so that 0 is none. */
    private static final EntityDataAccessor<Long> DATA_LANES = SynchedEntityData.defineId(SkipperEntity.class, EntityDataSerializers.LONG);

    private @Nullable Arena arena;
    private double along, across, sliding;
    private int attackIn = 40, restFor, actions;
    private double anchorAlong, anchorAcross, dragAlong, dragAcross;
    private int anchorTicks, swellTicks;
    private boolean swelling;
    private int clientAnchor, clientAnchorTicks;
    private final List<Double> lanes = new ArrayList<>();
    private final Map<UUID, Integer> struck = new HashMap<>();

    public SkipperEntity(EntityType<? extends SkipperEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        Vec3 at = position().subtract(arena.centre());
        along = at.x;
        across = at.z;
    }

    /** Spawned without a boat, the ground leans to wherever its target stands. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            setArena(new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double halfLength() {
                    return 14;
                }

                @Override
                public double halfWidth() {
                    return 10;
                }

                @Override
                public List<Vec3> masts() {
                    return List.of(Vec3.ZERO);
                }

                @Override
                public double tilt() {
                    return target == null ? 0 : Mth.clamp((target.getZ() - here.z) * 2, -12, 12);
                }

                @Override
                public void swell(double degrees) {}

                @Override
                public Vec3 onDeck(Vec3 level) {
                    return level;
                }
            });
        }
        return arena;
    }

    // ---------------------------------------------------------------- on the deck

    private Vec3 deck(double along, double across) {
        return arena().onDeck(arena().centre().add(along, 0, across));
    }

    /** Along and across, of a player. Near enough: a tilt of twelve degrees moves nobody sideways by more than a fifth of a block. */
    private Vec3 spot(Player player) {
        return player.position().subtract(arena().centre());
    }

    private boolean isUp() {
        return switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** Nothing holds it: no attack that plants it, and no anchor. */
    public boolean isLoose() {
        EnemyState state = getEnemyState();
        if (state != EnemyState.MOVE && state != EnemyState.RECOVER && state != EnemyState.IDLE) return false;
        return round() == 1 || anchor() != 0;
    }

    /** One tick of sliding. @return true while it is on its way */
    private boolean slide() {
        double tilt = arena().tilt();
        if (!isLoose() || Math.abs(tilt) < SLIDES_AT) {
            sliding = isLoose() ? sliding * 0.7 : 0;
        } else {
            sliding = Mth.clamp(sliding + PULL * tilt / 12, -FASTEST, FASTEST);
        }
        if (Math.abs(sliding) < 0.03) return false;
        double to = across + sliding;
        for (Vec3 mast : arena().masts()) {
            double gap = Math.sqrt(Math.max(0, MAST * MAST - (along - mast.x) * (along - mast.x)));
            if (gap == 0 || Math.signum(mast.z - across) != Math.signum(sliding)) continue;
            double edge = mast.z - Math.signum(sliding) * gap;
            if ((to - edge) * Math.signum(sliding) < 0) continue;
            across = edge;
            boolean hard = Math.abs(sliding) >= CRASH;
            sliding = 0;
            if (hard) crash();
            return hard;
        }
        across = to;
        double most = arena().halfWidth() - RAIL;
        if (Math.abs(across) > most) {
            across = Mth.clamp(across, -most, most);
            if (Math.abs(sliding) > 0.3) playEnemySound(SoundEvents.WOOD_HIT, 1.8f, 0.6f);
            sliding = 0;
            return false;
        }
        if (Math.abs(sliding) > 0.15) runOver();
        return Math.abs(sliding) > 0.1;
    }

    private void runOver() {
        for (Player player : level().players()) {
            if (!isValidTarget(player) || struck.getOrDefault(player.getUUID(), 0) > tickCount) continue;
            Vec3 to = spot(player);
            double u = to.x - along, v = to.z - across;
            if (Math.hypot(u, v) > 1.9 || Math.abs(player.getY() - getY()) > 2.5) continue;
            struck.put(player.getUUID(), tickCount + 20);
            hit(player, "slide", SLIDE_DAMAGE, new Vec3(u < 0 ? -0.7 : 0.7, 0.35, 0));
        }
    }

    private void crash() {
        playEnemySound(SoundEvents.BELL_BLOCK, 1.8f, 0.5f);
        playEnemySound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.4f, 0.7f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.6), getZ(), 2, 0.5, 0.5, 0.5, 0);
        entityData.set(DATA_ANCHOR, (byte) 0);
        sliding = 0;
        shove(0);
        enter(EnemyState.STUNNED);
    }

    @Override
    public void forceDown() {
        if (isUp()) crash();
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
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
        if (level().isClientSide) {
            clientAnchorTicks = clientAnchor == anchor() ? clientAnchorTicks + 1 : 0;
            clientAnchor = anchor();
        }
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        arena();
        tickSwell();
        if (isFreed()) return;
        if (isUp() && getEnemyState() != EnemyState.SPAWNING) {
            slide();
            tickAnchor();
        }
        Vec3 at = deck(along, across);
        setPos(at.x, at.y, at.z);
        lockTelegraph(aimYaw(), telegraphLength(), at.y);
        entityData.set(DATA_SLOPE, (float) -Math.tan(Math.toRadians(arena().tilt())));
        entityData.set(DATA_DECK, arena().centre().subtract(arena().halfLength(), 0, 0).toVector3f());
        Vec3 mast = nearestMast();
        entityData.set(DATA_MAST_AT, deck(mast.x, mast.z).toVector3f());
        if (anchor() != 0) entityData.set(DATA_ANCHOR_AT, deck(anchorAlong, anchorAcross).toVector3f());
        entityData.set(DATA_CUE, (byte) cue(mast).ordinal());
    }

    /** Only while it is up: down, it lies on a deck that keeps still. */
    private void tickSwell() {
        boolean on = round() == ROUNDS && isUp() && getEnemyState() != EnemyState.SPAWNING;
        if (!on) {
            if (swelling) arena().swell(0);
            swelling = false;
            swellTicks = 0;
            return;
        }
        swelling = true;
        arena().swell(SWELL * Math.sin(Math.PI * 2 * ++swellTicks / SWELL_TICKS));
    }

    private Vec3 nearestMast() {
        Vec3 best = null;
        for (Vec3 mast : arena().masts()) if (best == null || Math.abs(mast.x - along) < Math.abs(best.x - along)) best = mast;
        return best == null ? Vec3.ZERO : best;
    }

    private Cue cue(Vec3 mast) {
        if (!isUp()) return Cue.NONE;
        boolean level = Math.abs(mast.x - along) < MAST - 0.3 && Math.abs(mast.z - across) > MAST + 0.6;
        if (isLoose() && level) return Cue.TIP;
        if (sinceOpened() <= 160) return Cue.NONE;
        return round() > 1 && anchor() == 0 ? Cue.BAIT : Cue.MAST;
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
                // With its anchor out it has nothing to attack with.
                if (ticks >= attackIn && anchor() == 0 && Math.abs(sliding) < 0.1) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case ROCK -> rock(ticks);
                    case ANCHOR -> land(ticks);
                    case BALLS -> {
                        if (ticks == 2) fire();
                        if (ticks >= 12) rest(25);
                    }
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) next(round() == 1 ? 80 : 35);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Toward somebody, round the masts. It doesn't steer while it slides. */
    private void walk(Player player) {
        Vec3 to = spot(player);
        double u = to.x - along, v = to.z - across, left = Math.hypot(u, v);
        if (left < 0.01) return;
        turnTo(yawOf(u, v), 7);
        if (left <= KEEP_AWAY || Math.abs(sliding) > 0.1) return;
        double step = Math.min(WALK, left - KEEP_AWAY) / left;
        along = Mth.clamp(along + u * step, RAIL - arena().halfLength(), arena().halfLength() - RAIL);
        across = Mth.clamp(across + v * step, RAIL - arena().halfWidth(), arena().halfWidth() - RAIL);
        for (Vec3 mast : arena().masts()) {
            double mu = along - mast.x, mv = across - mast.z, away = Math.hypot(mu, mv), keep = MAST + 0.05;
            if (away >= keep) continue;
            along = mast.x + (away < 0.01 ? keep : mu / away * keep);
            across = mast.z + (away < 0.01 ? 0 : mv / away * keep);
        }
    }

    /** From round 2 every other one is the anchor: without it, nothing could move it. */
    private Attack choose(Player player) {
        if (round() > 1 && actions % 2 == 0) return Attack.ANCHOR;
        Vec3 to = spot(player);
        return Math.hypot(to.x - along, to.z - across) < 5 ? Attack.ROCK : Attack.BALLS;
    }

    private void begin(Attack kind, Player player) {
        actions++;
        sliding = 0;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        Vec3 to = spot(player);
        float yaw = Math.hypot(to.x - along, to.z - across) < 0.1 ? getYRot() : yawOf(to.x - along, to.z - across);
        faceYaw(yaw);
        if (kind == Attack.ANCHOR) {
            anchorAlong = Mth.clamp(to.x, 1 - arena().halfLength(), arena().halfLength() - 1);
            anchorAcross = Mth.clamp(to.z, 1 - arena().halfWidth(), arena().halfWidth() - 1);
            entityData.set(DATA_ANCHOR_AT, deck(anchorAlong, anchorAcross).toVector3f());
        }
        if (kind == Attack.BALLS) {
            // They roll downhill. On a level deck, away from it.
            double tilt = arena().tilt();
            yaw = Math.abs(tilt) > 1 ? tilt > 0 ? 0 : 180 : across < 0 ? 0 : 180;
            pickLanes(to.x);
        }
        lockTelegraph(yaw, kind == Attack.ROCK ? ROCK_LENGTH : (float) arena().halfWidth() * 2, getY());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case ROCK -> SoundEvents.BARREL_OPEN;
            case ANCHOR -> SoundEvents.CHAIN_PLACE;
            case BALLS -> SoundEvents.TNT_PRIMED;
        }, 1.6f, 0.8f);
    }

    // ---------------------------------------------------------------- attacks

    private void hit(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("skipper_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    /** In front, behind, and in round 3 in front again. */
    private void rock(int ticks) {
        if (ticks % ROCK_BEAT != 2) return;
        int beat = ticks / ROCK_BEAT;
        Vec3 way = dirOfYaw(aimYaw() + beat * 180);
        for (Player player : level().players()) {
            if (!isValidTarget(player) || Math.abs(player.getY() - getY()) > 2) continue;
            Vec3 to = spot(player).subtract(along, 0, across);
            double ahead = to.x * way.x + to.z * way.z, aside = Math.abs(to.x * way.z - to.z * way.x);
            if (ahead < -0.3 || ahead > ROCK_LENGTH || aside > ROCK_HALF + 0.3) continue;
            hit(player, "rock", ROCK_DAMAGE, way.scale(0.8).add(0, 0.35, 0));
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
        if (beat + 1 >= ROCKS[round() - 1]) rest(25);
    }

    private void land(int ticks) {
        if (ticks < ANCHOR_LANDS) return;
        for (Player player : level().players()) {
            Vec3 to = spot(player);
            double u = to.x - anchorAlong, v = to.z - anchorAcross, away = Math.hypot(u, v);
            if (!isValidTarget(player) || away > ANCHOR_RADIUS || Math.abs(to.y) > 5) continue;
            hit(player, "anchor", ANCHOR_DAMAGE, away < 0.01 ? new Vec3(0, 0.4, 0) : new Vec3(u / away * 0.7, 0.35, v / away * 0.7));
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
        entityData.set(DATA_ANCHOR, (byte) 1);
        anchorTicks = 0;
        next(0);
    }

    private void tickAnchor() {
        if (anchor() == 0) return;
        anchorTicks++;
        switch (anchor()) {
            case 1 -> {
                if (anchorTicks < ANCHOR_HOLDS) return;
                entityData.set(DATA_ANCHOR, (byte) 2);
                anchorTicks = 0;
                playEnemySound(SoundEvents.CHAIN_HIT, 1.6f, 0.6f);
            }
            case 2 -> {
                if (anchorTicks < DRAG_WARNS) return;
                entityData.set(DATA_ANCHOR, (byte) 3);
                anchorTicks = 0;
                dragAlong = anchorAlong;
                dragAcross = anchorAcross;
            }
            default -> {
                double t = Math.min(1, anchorTicks / (double) DRAG_TICKS);
                anchorAlong = Mth.lerp(t, dragAlong, along);
                anchorAcross = Mth.lerp(t, dragAcross, across);
                for (Player player : level().players()) {
                    Vec3 to = spot(player);
                    if (!isValidTarget(player) || struck.getOrDefault(player.getUUID(), 0) > tickCount) continue;
                    // As far as it comes in a tick, so that nobody falls between two of them.
                    double reach = DRAG_HALF + 0.3 + Math.hypot(along - dragAlong, across - dragAcross) / DRAG_TICKS / 2;
                    if (Math.hypot(to.x - anchorAlong, to.z - anchorAcross) > reach || player.getY() - deck(anchorAlong, anchorAcross).y > 1) continue;
                    struck.put(player.getUUID(), tickCount + 20);
                    hit(player, "drag", ANCHOR_DAMAGE, new Vec3(0, 0.4, 0));
                }
                if (t < 1) return;
                entityData.set(DATA_ANCHOR, (byte) 0);
                playEnemySound(SoundEvents.CHAIN_PLACE, 1.6f, 0.6f);
                if (getEnemyState() == EnemyState.MOVE) next(40);
            }
        }
    }

    /** One at whoever it looks at, the others at least three and a half blocks from each other. */
    private void pickLanes(double at) {
        lanes.clear();
        double most = arena().halfLength() - 1.5;
        lanes.add(Mth.clamp(at, -most, most));
        for (int tries = 0; tries < 60 && lanes.size() < BALLS[round() - 1]; tries++) {
            double lane = (random.nextDouble() * 2 - 1) * most;
            if (lanes.stream().allMatch(other -> Math.abs(other - lane) >= 3.5)) lanes.add(lane);
        }
        long packed = 0;
        for (int i = 0; i < lanes.size(); i++) {
            long half = Math.round((lanes.get(i) + arena().halfLength()) * 2);
            lanes.set(i, half / 2.0 - arena().halfLength());
            packed |= half + 1 << i * 7;
        }
        entityData.set(DATA_LANES, packed);
    }

    private void fire() {
        if (!(level() instanceof ServerLevel server)) return;
        double side = aimYaw() == 0 ? -1 : 1, wide = arena().halfWidth() - 0.5;
        for (double lane : lanes) {
            Vec3 start = deck(lane, side * wide).add(0, 0.6, 0), end = deck(lane, -side * wide).add(0, 0.6, 0);
            EnemyProjectiles.spawn(server, this, start, end.subtract(start), 10, ProjectileColor.ORANGE, BALL_DAMAGE, KcIds.id("skipper_ball"), 60);
        }
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.3f);
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        List<Mark> out = new ArrayList<>();
        float slope = entityData.get(DATA_SLOPE);
        Vec3 here = position();
        if (anchor() == 2) {
            Vec3 at = anchorAt(), way = here.subtract(at);
            float into = clientAnchorTicks + partialTick;
            out.add(Mark.line(at, yawOf(way.x, way.z), (float) Math.hypot(way.x, way.z), DRAG_HALF, Math.min(1, into / DRAG_WARNS), FloorMarks.flashes(DRAG_WARNS - into), slope));
        }
        EnemyState state = getEnemyState();
        boolean telling = state == EnemyState.TELEGRAPH;
        Attack kind = attackKind();
        if (!telling && !(state == EnemyState.ATTACK && kind == Attack.ROCK)) return out;
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        switch (kind) {
            case ROCK -> {
                int beat = 0;
                if (!telling) {
                    // The one after the slam that just was.
                    beat = Mth.floor((ticks - 2) / ROCK_BEAT) + 1;
                    if (ticks < 2 || beat >= ROCKS[round() - 1]) return out;
                    float into = ticks - 2 - (beat - 1) * ROCK_BEAT;
                    progress = Mth.clamp(into / ROCK_BEAT, 0, 1);
                    flash = FloorMarks.flashes(ROCK_BEAT - into);
                }
                out.add(Mark.line(here, aimYaw() + beat * 180, ROCK_LENGTH, ROCK_HALF, progress, flash, slope));
            }
            case ANCHOR -> out.add(Mark.disc(anchorAt(), ANCHOR_RADIUS, progress, flash, slope));
            case BALLS -> {
                // Every lane starts at the rail they come from.
                float wide = telegraphLength() / 2, side = aimYaw() == 0 ? -1 : 1;
                for (double lane : shownLanes()) {
                    double z = -(here.z - middleZ()) + side * wide;
                    out.add(Mark.line(new Vec3(lane, here.y + slope * z, here.z + z), aimYaw(), telegraphLength(), 0.5f, progress, flash, slope));
                }
            }
        }
        return out;
    }

    private double middleZ() {
        return entityData.get(DATA_DECK).z;
    }

    /** World x of every cannonball's lane. */
    private List<Double> shownLanes() {
        List<Double> out = new ArrayList<>();
        for (long left = entityData.get(DATA_LANES); left != 0; left >>>= 7) out.add(entityData.get(DATA_DECK).x + ((left & 127) - 1) / 2.0);
        return out;
    }

    public Vec3 anchorAt() {
        return new Vec3(entityData.get(DATA_ANCHOR_AT));
    }

    /** 0 when it holds its anchor. */
    public int anchor() {
        return entityData.get(DATA_ANCHOR);
    }

    /** Foot of the mast it is closest to being level with. */
    public Vec3 mastAt() {
        return new Vec3(entityData.get(DATA_MAST_AT));
    }

    public float slope() {
        return entityData.get(DATA_SLOPE);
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
        builder.define(DATA_ANCHOR, (byte) 0);
        builder.define(DATA_ANCHOR_AT, new Vector3f());
        builder.define(DATA_MAST_AT, new Vector3f());
        builder.define(DATA_DECK, new Vector3f());
        builder.define(DATA_SLOPE, 0f);
        builder.define(DATA_LANES, 0L);
    }

    @Override
    protected String attackName() {
        return "sweep";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("sweep", "charge", "whistle");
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
