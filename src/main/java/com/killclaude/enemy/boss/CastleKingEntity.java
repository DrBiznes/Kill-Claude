package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The King of the Castle, The Sandbox's final boss (docs/BOSSES.md §30). Whoever stands highest is king, so it can't bear anybody above
 * it. Its bucket turns out towers of sand. Somebody on top of one makes it jump up there, and sand doesn't hold a king: it sinks
 * into the heap and is open. In round 2 it has a hill of its own, in round 3 its towers dry out and fall.
 */
public class CastleKingEntity extends FinalBossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 160;

    /** Places for a tower round the middle, and how far out. The arena must reach a little further. */
    public static final int PLACES = 4;
    private static final double OUT = 14.5, STEP_APART = 5.6;
    /** A step is this wide, in blocks from its middle. */
    private static final double WIDE = 2.6;
    private static final int[] STEPS = {2, 3, 3}, HILL = {0, 3, 3}, TOWERS = {2, 2, 3};
    private static final int STEP_HIGH = 2;
    /** Never what the level had there: that may be a castle. */
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** How long a tower stands in round 3, and how long before that it says so. */
    private static final int DRIES = 260, CRUMBLES = 80;

    private static final int STUN_TICKS = 150, ROUND_PAUSE = 50, FLIGHT = 16, SINK = 14;
    /** Up there this long, somebody is king. */
    private static final int REIGN = 8;
    private static final double WALK = 0.12, ROAM = 7.5, KEEP_AWAY = 3.2;

    private static final float BUCKET_DAMAGE = 5, MOAT_DAMAGE = 4, BOW_DAMAGE = 4, FLAG_DAMAGE = 4, LEAP_DAMAGE = 5;
    private static final float MOAT_IN = 5, MOAT_OUT = 20, FLAG_RADIUS = 2.4f, LEAP_RADIUS = 2.6f;
    private static final int[] BOWS = {1, 2, 3}, FLAGS = {3, 3, 4};
    private static final int BOW_APART = 14, FLAG_BEAT = 16;
    public static final double BOW_SPEED = 0.9;
    private static final double BOW_REACH = 28;
    private static final Vector3f NOWHERE = new Vector3f(0, -9999, 0);

    /** @param anim whose animations of the stand-in model it borrows */
    enum Attack {
        /** Its bucket comes down three times in a row, and leaves a tower with steps. */
        BUCKET("hammer", 30),
        /** The tide comes in all round it, but not at its feet, and not up on the sand. */
        MOAT("gust", 28),
        /** Its crown flies out at head height, as a ring. Bow. */
        BOW("hammer", 26),
        /** Flags come down where people stand, beat after beat. From round 2. */
        FLAGS("pucks", 20),
        /** Up there is its place. */
        LEAP("pucks", 26);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it wants players to know. Synced by its place in the list. */
    public enum Cue {
        NONE, CLIMB, OFF, BOW;

        public boolean isNow() {
            return this == OFF || this == BOW;
        }

        public Component text() {
            return Component.translatable("killclaude.boss.castle_king.cue." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** The floor it fights on, in world coordinates. */
    public interface Yard {
        /** At foot height. */
        Vec3 middle();

        @Nullable Vec3 keeperGoes();

        /** Counted from the middle, 0 is where feet are. */
        void set(int x, int y, int z, BlockState state);

        void lift(ServerPlayer player, double y);

        /** It is free. */
        void done();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CUE = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_BEAT = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.BYTE);
    /** Where the bucket comes down next, or where it jumps to. */
    private static final EntityDataAccessor<Byte> DATA_PLACE = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.BYTE);
    /** Which places have a tower, a bit each. */
    private static final EntityDataAccessor<Byte> DATA_TOWERS = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.VECTOR3);
    /** One flag for each of the first four players. */
    private static final List<EntityDataAccessor<Vector3f>> DATA_FLAGS = List.of(SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.VECTOR3),
            SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.VECTOR3), SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.VECTOR3),
            SynchedEntityData.defineId(CastleKingEntity.class, EntityDataSerializers.VECTOR3));

    private @Nullable Yard yard;
    /** Ticks each tower has stood, or -1. */
    private final int[] stood = {-1, -1, -1, -1};
    private final int[] reign = new int[PLACES];
    private int hill, attackIn = 40, restFor, turn;
    private boolean levelled;
    private Vec3 from = Vec3.ZERO;
    private final Set<String> struck = new HashSet<>();

    public CastleKingEntity(EntityType<? extends CastleKingEntity> type, Level level) {
        super(type, level);
    }

    public void setYard(Yard yard) {
        this.yard = yard;
    }

    /** Spawned without an arena, it builds nothing. */
    private Yard yard() {
        if (yard == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            yard = new Yard() {
                @Override
                public Vec3 middle() {
                    return here;
                }

                @Override
                public @Nullable Vec3 keeperGoes() {
                    return null;
                }

                @Override
                public void set(int x, int y, int z, BlockState state) {}

                @Override
                public void lift(ServerPlayer player, double y) {}

                @Override
                public void done() {}
            };
        }
        return yard;
    }

    // ---------------------------------------------------------------- the sand

    /** Middle of a step of a tower, from the middle of the floor. The first is the lowest. */
    private static Vec3 step(int place, int step) {
        double angle = Math.toRadians(45 + 90 * place) + (step - 1) * STEP_APART / OUT;
        return new Vec3(Math.round(Math.cos(angle) * OUT), 0, Math.round(Math.sin(angle) * OUT));
    }

    private int steps() {
        return STEPS[round() - 1];
    }

    /** The top of the highest step, at foot height. Works on both sides. */
    private Vec3 top(int place) {
        return middle().add(step(place, steps() - 1)).add(0, steps() * STEP_HIGH, 0);
    }

    public boolean stands(int place) {
        return (entityData.get(DATA_TOWERS) >> place & 1) != 0;
    }

    private int towers() {
        return Integer.bitCount(entityData.get(DATA_TOWERS));
    }

    private void mark(int place, boolean stands) {
        stood[place] = stands ? 0 : -1;
        reign[place] = 0;
        int bits = entityData.get(DATA_TOWERS);
        entityData.set(DATA_TOWERS, (byte) (stands ? bits | 1 << place : bits & ~(1 << place)));
    }

    /** Fills or clears a round of sand. */
    private void heap(Vec3 at, double wide, int from, int to, BlockState body, BlockState rim) {
        int r = (int) Math.ceil(wide), mx = (int) at.x, mz = (int) at.z;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > wide * wide) continue;
                for (int y = from; y < to; y++) yard().set(mx + x, y, mz + z, y == to - 1 ? rim : body);
            }
        }
        if (body == AIR) return;
        // Whoever stood there now stands on it.
        Vec3 middle = yard().middle().add(at.x, 0, at.z);
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            double up = player.getY() - middle.y;
            if (player.isSpectator() || Math.abs(player.getX() - middle.x) > r + 0.8 || Math.abs(player.getZ() - middle.z) > r + 0.8 || up < -1 || up >= to) continue;
            yard().lift(player, middle.y + to + 0.05);
        }
    }

    private void raise(int place, int step) {
        heap(step(place, step), WIDE, 0, (step + 1) * STEP_HIGH, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState());
        dust(middle().add(step(place, step)).add(0, (step + 1) * STEP_HIGH, 0), 40);
    }

    private void fell(int place) {
        for (int step = 0; step < 3; step++) heap(step(place, step), WIDE, 0, 3 * STEP_HIGH, AIR, AIR);
        for (int step = 0; step < steps(); step++) dust(middle().add(step(place, step)).add(0, 1, 0), 40);
        playEnemySound(SoundEvents.SAND_BREAK, 2f, 0.5f);
        mark(place, false);
    }

    /** Its own hill, in steps that can be walked down. */
    private void hill(int high) {
        if (high < hill) for (int y = 0; y < 3; y++) heap(Vec3.ZERO, 6.5 - y, y, y + 1, AIR, AIR);
        for (int y = 0; y < high; y++) heap(Vec3.ZERO, 6.5 - y, y, y + 1, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState());
        if (high != hill) dust(middle().add(0, 1, 0), 120);
        hill = high;
    }

    /** Everything it ever put there, also what an earlier one of it left behind. */
    private void level(boolean all) {
        for (int place = 0; place < PLACES; place++) if (all || stood[place] >= 0) fell(place);
        hill = 3;
        hill(0);
    }

    private void dust(Vec3 at, int many) {
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y, at.z, many, 1.6, 0.6, 1.6, 0.15);
    }

    private void tickTowers() {
        for (int place = 0; place < PLACES; place++) {
            if (stood[place] < 0) continue;
            stood[place]++;
            Vec3 top = top(place);
            boolean up = false;
            for (Player player : level().players()) {
                double high = player.getY() - top.y;
                up |= isValidTarget(player) && high > -0.3 && high < 4 && Math.hypot(player.getX() - top.x - 0.5, player.getZ() - top.z - 0.5) < WIDE + 0.9;
            }
            reign[place] = up ? reign[place] + 1 : 0;
            boolean wanted = attackKind() == Attack.LEAP && place == entityData.get(DATA_PLACE) && (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK);
            if (round() < ROUNDS || wanted) continue;
            int left = DRIES - stood[place];
            if (left <= CRUMBLES && left % 10 == 0) {
                for (int step = 0; step < steps(); step++) dust(middle().add(step(place, step)).add(0.5, (step + 1) * STEP_HIGH, 0.5), 8);
                playEnemySound(SoundEvents.SAND_HIT, 1.6f, 0.7f);
            }
            if (left <= 0) fell(place);
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        turn = 0;
        for (int place = 0; place < PLACES; place++) if (stood[place] >= 0) fell(place);
        hill(HILL[round - 1]);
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
    public void forceDown() {
        // Asked again while it sinks, it would start sinking anew and never get there.
        if (isDown() || isFreed() || getEnemyState() == EnemyState.YANKED) return;
        enter(EnemyState.YANKED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (!levelled) {
            levelled = true;
            entityData.set(DATA_MIDDLE, yard().middle().toVector3f());
            level(true);
            if (!isFreed()) hill(HILL[round() - 1]);
        }
        if (getEnemyState() != EnemyState.SPAWNING && !isFreed()) tickTowers();
        lockTelegraph(aimYaw(), MOAT_OUT, middle().y);
        entityData.set(DATA_CUE, (byte) cue().ordinal());
    }

    /** Where it stands when nothing calls it away. */
    private Vec3 seat() {
        return middle().add(0, HILL[round() - 1], 0);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                boolean home = walk();
                int up = challenged();
                if (up >= 0 && ticks > 10 && home) begin(Attack.LEAP, up);
                else if (target != null && home && ticks >= attackIn) choose();
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                struck.clear();
                from = position();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case BUCKET -> bucket(ticks);
                    case MOAT -> {
                        if (ticks == 2) moat();
                        if (ticks >= 14) rest(25);
                    }
                    case BOW -> bow(ticks);
                    case FLAGS -> flags(ticks);
                    case LEAP -> leap(ticks);
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) next(35);
            }
            case YANKED -> {
                setPos(getX(), Mth.lerp(Math.min(1, ticks / (double) SINK), getY(), middle().y), getZ());
                if (ticks < SINK) return;
                setPos(getX(), middle().y, getZ());
                shove(0);
                playEnemySound(SoundEvents.SAND_BREAK, 2f, 0.4f);
                enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** The tower somebody is king on, or -1. */
    private int challenged() {
        int best = -1;
        for (int place = 0; place < PLACES; place++) if (stood[place] >= 0 && reign[place] >= REIGN && (best < 0 || reign[place] > reign[best])) best = place;
        return best;
    }

    /** In round 1 it strolls about in the middle, later it keeps to its hill. @return whether it is where it belongs */
    private boolean walk() {
        Vec3 seat = seat();
        double out = position().subtract(seat).horizontalDistance();
        if (target != null) turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 6);
        if (HILL[round() - 1] > 0 || out > ROAM + 0.5 || Math.abs(getY() - seat.y) > 0.1) {
            if (out < 0.4 && Math.abs(getY() - seat.y) < 0.1) return true;
            // Up first, then in: it steps onto its hill, not through it.
            double way = Math.max(0, out - 0.4), y = out > 7 ? middle().y : seat.y;
            glide(new Vec3(seat.x, getY() + Mth.clamp(y - getY(), -0.4, 0.4), seat.z), way > 0 ? 0.42 : 0.2);
            setPos(getX(), Mth.approach((float) getY(), (float) y, 0.35f), getZ());
            return HILL[round() - 1] == 0 && out <= ROAM;
        }
        if (target == null) return true;
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        if (way.length() <= KEEP_AWAY) return true;
        Vec3 at = position().add(way.normalize().scale(WALK));
        if (at.subtract(seat).horizontalDistance() < ROAM) setPos(at.x, seat.y, at.z);
        return true;
    }

    /** Towers first: without one nobody could do anything. */
    private void choose() {
        if (towers() == 0 || towers() < TOWERS[round() - 1] && turn % 3 == 2) {
            begin(Attack.BUCKET, placeFor(target));
            return;
        }
        int next = turn++ % (round() == 1 ? 2 : 3);
        begin(next == 0 ? Attack.MOAT : next == 1 ? Attack.BOW : Attack.FLAGS, 0);
        if (turn % 3 == 2 && towers() >= TOWERS[round() - 1]) turn++;
    }

    /** The free place closest to somebody: the bucket is meant for them, and what it leaves is near. */
    private int placeFor(Player player) {
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int place = 0; place < PLACES; place++) {
            double away = middle().add(step(place, 1)).subtract(player.position()).horizontalDistance();
            if (stood[place] >= 0 || away >= least) continue;
            least = away;
            best = place;
        }
        return best;
    }

    private void begin(Attack kind, int place) {
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        entityData.set(DATA_BEAT, (byte) 0);
        entityData.set(DATA_PLACE, (byte) place);
        Vec3 at = kind == Attack.BUCKET || kind == Attack.LEAP ? top(place) : target != null ? target.position() : position();
        if (at.subtract(position()).horizontalDistance() > 0.1) faceYaw(yawOf(at.x - getX(), at.z - getZ()));
        if (kind == Attack.FLAGS) plant();
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case BUCKET -> SoundEvents.BUCKET_FILL_LAVA;
            case MOAT -> SoundEvents.BUCKET_EMPTY;
            case BOW -> SoundEvents.RAID_HORN.value();
            case FLAGS -> SoundEvents.NOTE_BLOCK_SNARE.value();
            case LEAP -> SoundEvents.RAVAGER_ROAR;
        }, kind == Attack.BOW ? 6f : 1.8f, kind == Attack.LEAP ? 1.4f : 1f);
    }

    // ---------------------------------------------------------------- attacks

    private void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("castle_king_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    private void around(Vec3 at, double radius, double up, String what, float damage) {
        for (Player player : level().players()) {
            Vec3 way = player.position().subtract(at);
            if (!isValidTarget(player) || way.horizontalDistance() > radius || way.y < -1 || way.y > up) continue;
            Vec3 flat = way.multiply(1, 0, 1);
            strike(player, what, damage, flat.length() < 0.01 ? new Vec3(0, 0.4, 0) : flat.normalize().scale(0.8).add(0, 0.35, 0));
        }
    }

    /** One step every few ticks, the lowest first. */
    private void bucket(int ticks) {
        int step = (ticks - 1) / 8;
        if ((ticks - 1) % 8 == 0 && step < steps()) {
            int place = entityData.get(DATA_PLACE);
            around(middle().add(step(place, step)).add(0.5, 0, 0.5), WIDE + 0.3, 1.5, "bucket", BUCKET_DAMAGE);
            raise(place, step);
            entityData.set(DATA_BEAT, (byte) (step + 1));
            playEnemySound(SoundEvents.SAND_PLACE, 2f, 0.6f + 0.2f * step);
            if (step == steps() - 1) mark(place, true);
        }
        if (ticks >= steps() * 8 + 4) rest(20);
    }

    private void moat() {
        for (Player player : level().players()) {
            Vec3 way = player.position().subtract(getX(), middle().y, getZ());
            double out = way.horizontalDistance();
            if (!isValidTarget(player) || out < MOAT_IN || out > MOAT_OUT || way.y < -1 || way.y > 1.2) continue;
            strike(player, "moat", MOAT_DAMAGE, way.multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.35, 0));
        }
        playEnemySound(SoundEvents.GENERIC_SPLASH, 2f, 0.6f);
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 90; i++) {
            Vec3 at = position().add(dirOfYaw(i * 24).scale(MOAT_IN + (i % 15) + 0.5));
            server.sendParticles(ParticleTypes.SPLASH, at.x, middle().y + 0.2, at.z, 6, 0.5, 0.2, 0.5, 0.2);
        }
    }

    /** A ring runs out at the height of everybody's head, wherever they stand. Who bows is let be. */
    private void bow(int ticks) {
        int rings = BOWS[round() - 1];
        for (int ring = 0; ring < rings; ring++) {
            double out = bowOut(ring, ticks);
            if (out < 0 || out > BOW_REACH) continue;
            if (out < BOW_SPEED) playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.6f);
            for (Player player : level().players()) {
                double away = player.position().subtract(position()).horizontalDistance();
                if (!isValidTarget(player) || Math.abs(away - out) > BOW_SPEED / 2 + 0.05 || player.isCrouching() || !struck.add(player.getUUID() + "/" + ring)) continue;
                strike(player, "bow", BOW_DAMAGE, player.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.25, 0));
            }
        }
        if (bowOut(rings - 1, ticks) > BOW_REACH) rest(20);
    }

    private static double bowOut(int ring, double ticks) {
        return (ticks - 1 - ring * BOW_APART) * BOW_SPEED + 1;
    }

    private void plant() {
        List<ServerPlayer> foes = foes();
        for (int i = 0; i < DATA_FLAGS.size(); i++) entityData.set(DATA_FLAGS.get(i), i < foes.size() ? new Vec3(foes.get(i).getX(), groundUnder(foes.get(i)), foes.get(i).getZ()).toVector3f() : NOWHERE);
    }

    private double groundUnder(Player player) {
        double y = findFloorY(player.getX(), player.getY() + 0.1, player.getZ(), 8);
        return Double.isNaN(y) ? middle().y : y;
    }

    private void flags(int ticks) {
        if ((ticks - 1) % FLAG_BEAT != 0) return;
        int beat = entityData.get(DATA_BEAT);
        for (EntityDataAccessor<Vector3f> flag : DATA_FLAGS) {
            Vec3 at = new Vec3(entityData.get(flag));
            if (at.y < -9000) continue;
            around(at, FLAG_RADIUS, 1.5, "flag", FLAG_DAMAGE);
            dust(at, 20);
        }
        playEnemySound(SoundEvents.TRIDENT_HIT_GROUND, 2f, 0.8f);
        entityData.set(DATA_BEAT, (byte) (beat + 1));
        if (beat + 1 >= FLAGS[round() - 1]) rest(25);
        else plant();
    }

    /** Onto the tower, and through it. */
    private void leap(int ticks) {
        Vec3 to = top(entityData.get(DATA_PLACE)).add(0.5, 0, 0.5);
        double t = Math.min(1, ticks / (double) FLIGHT);
        setPos(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y) + 18 * t * (1 - t), Mth.lerp(t, from.z, to.z));
        if (ticks < FLIGHT) return;
        around(to, LEAP_RADIUS, 2, "leap", LEAP_DAMAGE);
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.9f);
        fell(entityData.get(DATA_PLACE));
        enter(EnemyState.YANKED);
    }

    // ---------------------------------------------------------------- free

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            level(false);
            yard().done();
        }
        if (getY() > middle().y) setPos(getX(), Math.max(middle().y, getY() - 0.3), getZ());
        super.tickFreed(ticks);
    }

    @Override
    public Vec3 middle() {
        return new Vec3(entityData.get(DATA_MIDDLE));
    }

    @Override
    protected @Nullable Vec3 keeperGoes() {
        return yard().keeperGoes();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy() && levelled) level(false);
        super.remove(reason);
    }

    // ---------------------------------------------------------------- what clients see

    private Cue cue() {
        EnemyState state = getEnemyState();
        boolean acting = state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK;
        if (acting && attackKind() == Attack.LEAP) return Cue.OFF;
        if (acting && attackKind() == Attack.BOW) return Cue.BOW;
        boolean shut = acting || state == EnemyState.MOVE || state == EnemyState.RECOVER;
        return shut && towers() > 0 && sinceOpened() > 160 && challenged() < 0 ? Cue.CLIMB : Cue.NONE;
    }

    public Cue shownCue() {
        return Cue.values()[entityData.get(DATA_CUE)];
    }

    /** Where to get to, while it says to climb: the tops of its towers. */
    public List<Vec3> tops() {
        List<Vec3> out = new ArrayList<>();
        for (int place = 0; place < PLACES; place++) if (stands(place)) out.add(top(place).add(0.5, 0, 0.5));
        return out;
    }

    /** The step before the top and the ones before that, for the robot: the lowest first. */
    public List<Vec3> climb(int place) {
        List<Vec3> out = new ArrayList<>();
        for (int step = 0; step < steps(); step++) out.add(middle().add(step(place, step)).add(0.5, (step + 1) * STEP_HIGH, 0.5));
        return out;
    }

    /** @param at the middle of its foot. @param high how high the step under it will be */
    public record Bucket(Vec3 at, int high) {}

    /** The buckets that are still on their way down. */
    public List<Bucket> buckets() {
        boolean telling = getEnemyState() == EnemyState.TELEGRAPH;
        if (attackKind() != Attack.BUCKET || !telling && getEnemyState() != EnemyState.ATTACK) return List.of();
        List<Bucket> out = new ArrayList<>();
        for (int step = entityData.get(DATA_BEAT); step < steps(); step++) out.add(new Bucket(middle().add(step(entityData.get(DATA_PLACE), step)).add(0.5, 0, 0.5), (step + 1) * STEP_HIGH));
        return out;
    }

    /** How far out each ring of its crown is now. */
    public List<Double> bowsOut(float partialTick) {
        if (attackKind() != Attack.BOW || getEnemyState() != EnemyState.ATTACK) return List.of();
        List<Double> out = new ArrayList<>();
        for (int ring = 0; ring < BOWS[round() - 1]; ring++) {
            double at = bowOut(ring, clientTelegraphTicks(partialTick));
            if (at > 0 && at <= BOW_REACH) out.add(at);
        }
        return out;
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        boolean telling = getEnemyState() == EnemyState.TELEGRAPH;
        Attack kind = attackKind();
        if (!telling && !(getEnemyState() == EnemyState.ATTACK && (kind == Attack.FLAGS || kind == Attack.BUCKET || kind == Attack.LEAP))) return List.of();
        float ticks = clientTelegraphTicks(partialTick), progress = telling ? telegraphProgress(partialTick) : 1;
        boolean flash = telling && FloorMarks.flashes(kind.telegraph - ticks);
        List<Mark> out = new ArrayList<>();
        switch (kind) {
            case BUCKET -> buckets().forEach(bucket -> out.add(Mark.disc(bucket.at, (float) WIDE, progress, flash, 0)));
            case MOAT -> out.add(Mark.ring(new Vec3(getX(), middle().y, getZ()), MOAT_IN, MOAT_OUT, progress, flash));
            case LEAP -> out.add(Mark.disc(top(entityData.get(DATA_PLACE)).add(0.5, 0, 0.5), LEAP_RADIUS, progress, flash, 0));
            case FLAGS -> {
                float left = telling ? kind.telegraph - ticks : FLAG_BEAT - (ticks - 1) % FLAG_BEAT;
                for (EntityDataAccessor<Vector3f> flag : DATA_FLAGS) {
                    Vec3 at = new Vec3(entityData.get(flag));
                    if (at.y > -9000) out.add(Mark.disc(at, FLAG_RADIUS, telling ? progress : Mth.clamp(1 - left / FLAG_BEAT, 0, 1), FloorMarks.flashes(left), 0));
                }
            }
            case BOW -> {}
        }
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
        builder.define(DATA_BEAT, (byte) 0);
        builder.define(DATA_PLACE, (byte) 0);
        builder.define(DATA_TOWERS, (byte) 0);
        builder.define(DATA_MIDDLE, new Vector3f());
        for (EntityDataAccessor<Vector3f> flag : DATA_FLAGS) builder.define(flag, NOWHERE);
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
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
