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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Thermostat, Cold Storage's final boss (docs/BOSSES.md §40). It is too cold or too warm, and the floor with it. After two
 * attacks its needle creeps to the other side: hits from the front knock that back, and knocked back far enough it lies open. In
 * round 2 it skis round the floor meanwhile, in round 3 it is both at once.
 */
public class ThermostatEntity extends FinalBossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 160;

    private static final BlockState ICE = Blocks.PACKED_ICE.defaultBlockState(), SLUSH = Blocks.CLAY.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    private static final int STUN_TICKS = 150, ROUND_PAUSE = 50, REEL = 14;
    /** The needle's way from one side to the other, if nobody hits it. */
    private static final int[] CREEP = {70, 90, 80};
    public static final int KNOCKS = 3;
    /** How much of its way a hit takes back, and how long until another one counts. */
    private static final float KNOCKED = 0.3f;
    private static final int BETWEEN_KNOCKS = 5;
    private static final float FRONT = 85;
    /** Its round track, and how fast it goes there. */
    private static final double TRACK = 14, SKIS = 0.2;
    /** It stands still before the needle arrives, so that the mark does too. */
    private static final float STANDS_FROM = 0.7f;

    private static final float FRONT_DAMAGE = 4, ICICLE_DAMAGE = 4, LAMP_DAMAGE = 4, RUN_DAMAGE = 5, TURN_DAMAGE = 5;
    public static final double WALL_SPEED = 0.9, WALL_HIGH = 0.8;
    private static final int WALLS_APART = 22;
    private static final float ICICLE_RADIUS = 2.1f;
    private static final int ICICLES_STAND = 160, ICICLE_HIGH = 3;
    private static final float LAMP_LENGTH = 26, LAMP_HALF = 10, LAMP_TURN = 2, LAMP_AHEAD = 50;
    private static final int LAMP_TICKS = 60;
    private static final int RUNS = 3;
    private static final double RUN_SPEED = 1.3;
    private static final float RUN_HALF = 1.8f;
    /** The needle's blow takes everybody within this, or everybody without. */
    public static final float TURN_RADIUS = 11;

    /** @param anim its animations are {@code telegraph_<anim>} and {@code attack_<anim>} */
    enum Attack {
        /** Low walls of frost across the whole floor. */
        FRONT("front", 26, false),
        /** Come down on people, and stand there for a while. */
        ICICLES("icicles", 28, false),
        /** A beam that turns, with a player before it. */
        LAMP("lamp", 22, true),
        /** On its skis, across the floor. */
        RUN("run", 16, true),
        /** The needle creeps over. */
        TURN("turn", 0, false);

        final String anim;
        final int telegraph;
        final boolean warm;

        Attack(String anim, int telegraph, boolean warm) {
            this.anim = anim;
            this.telegraph = telegraph;
            this.warm = warm;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_BEAT = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_WARM = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far over the needle is, 0 to 1. Below 0 it has been knocked over the wrong end. */
    private static final EntityDataAccessor<Float> DATA_OVER = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.FLOAT);
    /** Where icicles come down: x and z from the middle, in sixteenths of a block. */
    private static final EntityDataAccessor<CompoundTag> DATA_SPOTS = SynchedEntityData.defineId(ThermostatEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** What it did to one block of the floor, and what was there before. */
    private record Tile(int x, int y, int z) {}

    private static final class Icicle {
        final int x, z;
        int left = ICICLES_STAND;

        Icicle(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    private @Nullable ExamYard yard;
    private boolean begun;
    private int attackIn = 40, restFor, attacks, knocks, nextKnock;
    private float shownOver;
    private @Nullable Player lastKnock;
    /** Which way round its track it goes. */
    private int way = 1;
    /** The floor that is being laid: how far out it has got. */
    private double laid = 99;
    private Vec3 laidFrom = Vec3.ZERO;
    private final Map<Tile, BlockState> before = new HashMap<>();
    private final List<Icicle> icicles = new ArrayList<>();
    private final Map<UUID, Integer> struck = new HashMap<>();
    private Vec3 runTo = Vec3.ZERO;

    public ThermostatEntity(EntityType<? extends ThermostatEntity> type, Level level) {
        super(type, level);
    }

    public void setYard(ExamYard yard) {
        this.yard = yard;
    }

    private ExamYard yard() {
        if (yard == null) yard = ExamYard.none(new Vec3(getX(), floorBelow(), getZ()));
        return yard;
    }

    // ---------------------------------------------------------------- the floor

    private void put(int x, int y, int z, BlockState state) {
        BlockState there = yard().get(x, y, z);
        if (there == state) return;
        before.putIfAbsent(new Tile(x, y, z), there);
        yard().set(x, y, z, state);
    }

    /** From where it stands outwards, over the next second and a half. */
    private void lay() {
        laid = 0;
        laidFrom = position().subtract(middle());
    }

    private void layOn() {
        double radius = yard().radius(), reach = radius + laidFrom.horizontalDistance();
        if (laid > reach) return;
        double to = laid + 1.8;
        int r = (int) Math.ceil(radius);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (Math.hypot(x + 0.5, z + 0.5) > radius) continue;
                double out = Math.hypot(x + 0.5 - laidFrom.x, z + 0.5 - laidFrom.z);
                if (out < laid || out >= to) continue;
                BlockState floor = yard().get(x, -1, z);
                // Only what somebody can stand on, and never a lamp.
                if (floor.isAir() || !floor.getFluidState().isEmpty() || floor.getLightEmission() > 0) continue;
                if (yard().get(x, 0, z).getBlock() instanceof SnowLayerBlock) put(x, 0, z, AIR);
                put(x, -1, z, isWarmAt(x) ? SLUSH : ICE);
            }
        }
        laid = to;
    }

    /** In round 3 it is both: ice in the west, slush in the east. */
    private boolean isWarmAt(int x) {
        return round() == ROUNDS ? x >= 0 : warm();
    }

    private void restore() {
        before.forEach((tile, state) -> yard().set(tile.x, tile.y, tile.z, state));
        before.clear();
    }

    private void icicle(int x, int z, BlockState state) {
        for (int y = 0; y < ICICLE_HIGH; y++) {
            put(x, y, z, state);
            if (y > 0) continue;
            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) put(x + side[0], y, z + side[1], state);
        }
    }

    private void shatter(Icicle icicle) {
        icicle(icicle.x, icicle.z, AIR);
        Vec3 at = middle().add(icicle.x + 0.5, 1, icicle.z + 0.5);
        puff(new BlockParticleOption(ParticleTypes.BLOCK, ICE), at, 30, 0.6);
        level().playSound(null, BlockPos.containing(at), SoundEvents.GLASS_BREAK, getSoundSource(), 1f, 0.8f);
    }

    private void tickIcicles() {
        icicles.removeIf(icicle -> {
            boolean run = getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.RUN
                    && position().subtract(middle()).subtract(icicle.x + 0.5, 0, icicle.z + 0.5).horizontalDistance() < RUN_HALF + 1;
            if (--icicle.left > 0 && !run) return false;
            shatter(icicle);
            return true;
        });
    }

    private void puff(ParticleOptions what, Vec3 at, int many, double wide) {
        if (level() instanceof ServerLevel server) server.sendParticles(what, at.x, at.y, at.z, many, wide, 0.4, wide, 0.08);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        attacks = 0;
        entityData.set(DATA_WARM, !warm());
        entityData.set(DATA_OVER, 0f);
        icicles.forEach(this::shatter);
        icicles.clear();
        lay();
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
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> overturn();
            default -> {}
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            shownOver += Mth.clamp(over() - shownOver, -0.12f, 0.12f);
            return;
        }
        if (!isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_MIDDLE, yard().middle().toVector3f());
            entityData.set(DATA_RADIUS, (float) yard().radius());
            entityData.set(DATA_WARM, random.nextBoolean());
        }
        if (isFreed()) return;
        // It lays its floor as it arrives.
        if (tickCount == 30) lay();
        layOn();
        tickIcicles();
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                boolean there = walk();
                if (target != null && there && ticks >= attackIn) choose();
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.TURN) {
                    creep();
                    return;
                }
                if (ticks < telegraphDuration()) return;
                struck.clear();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
                if (attackKind() == Attack.RUN) playEnemySound(SoundEvents.ELYTRA_FLYING, 0.5f, 1.8f);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case FRONT -> front(ticks);
                    case ICICLES -> icicles(ticks);
                    case LAMP -> lamp(ticks);
                    case RUN -> run();
                    case TURN -> turned(ticks);
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) next(warm() ? 15 : 35);
            }
            case YANKED -> {
                if (ticks < REEL) return;
                shove(0);
                playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
                enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                entityData.set(DATA_OVER, 0f);
                attacks = 0;
                next(40);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** It ambles after somebody, near the middle. Before the needle creeps in a later round it goes to its track. @return whether it is where it belongs */
    private boolean walk() {
        Vec3 out = position().subtract(middle()).multiply(1, 0, 1);
        if (target != null) turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), warm() ? 8 : 4);
        if (round() > 1 && attacks >= 2) {
            Vec3 to = middle().add((out.length() < 0.5 ? new Vec3(0, 0, -1) : out.normalize()).scale(TRACK));
            return glide(to, 0.4) || position().distanceTo(to) < 0.6;
        }
        if (out.length() > 9) {
            glide(middle().add(out.normalize().scale(8.5)), 0.4);
            return false;
        }
        if (target == null) return true;
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
        Vec3 at = position().add(to.normalize().scale(warm() ? 0.14 : 0.06));
        if (to.length() > 6 && at.subtract(middle()).horizontalDistance() < 8.8) setPos(at.x, middle().y, at.z);
        return true;
    }

    private void choose() {
        if (attacks >= 2) {
            begin(Attack.TURN);
            return;
        }
        int nth = attacks++;
        boolean warm = round() == ROUNDS ? nth == 0 == warm() : warm();
        // In round 3 the two of a pair are of both tempers, and which ones changes with the needle.
        boolean second = round() == ROUNDS ? random.nextBoolean() : nth == 1;
        begin(warm ? second ? Attack.RUN : Attack.LAMP : second ? Attack.ICICLES : Attack.FRONT);
    }

    private void begin(Attack kind) {
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        entityData.set(DATA_BEAT, (byte) 0);
        float yaw = target == null ? getYRot() : yawOf(target.getX() - getX(), target.getZ() - getZ());
        switch (kind) {
            case ICICLES -> spots();
            case LAMP -> {
                way = random.nextBoolean() ? 1 : -1;
                entityData.set(DATA_BEAT, (byte) way);
                yaw -= way * LAMP_AHEAD;
            }
            case TURN -> {
                knocks = 0;
                lastKnock = null;
                entityData.set(DATA_OVER, 0f);
                way = random.nextBoolean() ? 1 : -1;
            }
            default -> {}
        }
        if (kind == Attack.RUN) aimRun();
        else {
            faceYaw(yaw);
            lockTelegraph(yaw, LAMP_LENGTH, middle().y);
        }
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        switch (kind) {
            case FRONT -> playEnemySound(SoundEvents.PLAYER_HURT_FREEZE, 2f, 0.5f);
            case ICICLES -> playEnemySound(SoundEvents.GLASS_HIT, 2f, 0.6f);
            case LAMP -> playEnemySound(SoundEvents.FIRECHARGE_USE, 1.4f, 0.6f);
            case RUN -> playEnemySound(SoundEvents.CROSSBOW_LOADING_END.value(), 2f, 0.7f);
            case TURN -> playEnemySound(SoundEvents.BELL_RESONATE, 2.5f, 1.4f);
        }
    }

    // ---------------------------------------------------------------- the needle

    private void creep() {
        float over = over() + 1f / CREEP[round() - 1];
        if (stateTicks % 5 == 0) playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.6f, 0.7f + over);
        if (round() == 1 || over > STANDS_FROM) {
            // It can't take its eyes off whoever knocked it.
            Player at = isValidTarget(lastKnock) ? lastKnock : target;
            if (at != null) turnTo(yawOf(at.getX() - getX(), at.getZ() - getZ()), 3);
        } else {
            Vec3 out = position().subtract(middle()).multiply(1, 0, 1);
            double angle = Mth.atan2(out.z, out.x) + way * SKIS / TRACK;
            setPos(middle().x + Math.cos(angle) * TRACK, middle().y, middle().z + Math.sin(angle) * TRACK);
            turnTo(yawOf(middle().x - getX(), middle().z - getZ()), 12);
            puff(ParticleTypes.SNOWFLAKE, position(), 3, 0.8);
        }
        entityData.set(DATA_OVER, over);
        if (over < 1) return;
        struck.clear();
        setEnemyState(EnemyState.ATTACK);
        triggerAction("attack_" + Attack.TURN.anim);
    }

    /** One more for each friend. */
    private int knocksNeeded() {
        return KNOCKS + Math.max(0, foes().size() - 1);
    }

    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (getEnemyState() != EnemyState.TELEGRAPH || attackKind() != Attack.TURN || !(source.getEntity() instanceof Player player)) return false;
        float from = Mth.degreesDifferenceAbs(getYRot(), yawOf(player.getX() - getX(), player.getZ() - getZ()));
        if (from > FRONT) return false;
        if (tickCount < nextKnock) return true;
        nextKnock = tickCount + BETWEEN_KNOCKS;
        lastKnock = player;
        knocks++;
        entityData.set(DATA_OVER, Math.max(0, over() - KNOCKED));
        playEnemySound(SoundEvents.ANVIL_LAND, 1.2f, 1.1f + 0.25f * knocks);
        Vec3 dial = position().add(dirOfYaw(getYRot()).scale(1.6)).add(0, 3, 0);
        puff(ParticleTypes.CRIT, dial, 14, 0.5);
        if (knocks >= knocksNeeded()) overturn();
        return true;
    }

    private void overturn() {
        entityData.set(DATA_OVER, -0.35f);
        puff(ParticleTypes.CLOUD, position().add(0, 3, 0), 40, 1.2);
        playEnemySound(SoundEvents.GLASS_BREAK, 2f, 0.6f);
        enter(EnemyState.YANKED);
    }

    /** It is over: the blow, and another floor. */
    private void turned(int ticks) {
        if (ticks == 3) {
            boolean freezes = warm();
            for (Player player : level().players()) {
                Vec3 to = player.position().subtract(position());
                double out = to.horizontalDistance(), up = to.y;
                if (!isValidTarget(player) || up < -1 || up > 5 || (freezes ? out > TURN_RADIUS : out < TURN_RADIUS || out > 40)) continue;
                strike(player, freezes ? "freeze" : "thaw", TURN_DAMAGE, new Vec3(0, 0.45, 0));
            }
            playEnemySound(freezes ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.FIRECHARGE_USE, 3f, 0.6f);
            playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.8f);
            for (int i = 0; i < 60; i++) {
                double out = freezes ? TURN_RADIUS * Math.sqrt(i / 60.0) : TURN_RADIUS + 1 + i % 12;
                puff(freezes ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, position().add(dirOfYaw(i * 137.5f).scale(out)).add(0, 0.4, 0), 2, 0.3);
            }
            entityData.set(DATA_WARM, !freezes);
            entityData.set(DATA_OVER, 0f);
            attacks = 0;
            lay();
        }
        if (ticks >= 14) rest(20);
    }

    // ---------------------------------------------------------------- attacks

    private void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("thermostat_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    /** How many walls, and the way each goes. */
    private int walls() {
        return round() == 1 ? 1 : 2;
    }

    private float wallYaw(int wall) {
        return aimYaw() + (round() == ROUNDS ? 90 * wall : 0);
    }

    /** How far a wall is past the middle, from minus the radius on. */
    private double wallAt(int wall, double ticks) {
        return (ticks - 1 - wall * WALLS_APART) * WALL_SPEED - radius();
    }

    private void front(int ticks) {
        for (int wall = 0; wall < walls(); wall++) {
            double at = wallAt(wall, ticks);
            if (at < -radius() || at > radius()) continue;
            if (at - WALL_SPEED < -radius()) playEnemySound(SoundEvents.SNOW_BREAK, 3f, 0.5f);
            Vec3 along = dirOfYaw(wallYaw(wall));
            for (Player player : level().players()) {
                Vec3 to = player.position().subtract(middle());
                if (!isValidTarget(player) || Math.abs(to.dot(along) - at) > WALL_SPEED / 2 + 0.1 || to.horizontalDistance() > radius() + 2 || to.y < -1 || to.y > WALL_HIGH - 0.1) continue;
                strike(player, "front", FRONT_DAMAGE, along.scale(0.7).add(0, 0.3, 0));
            }
        }
        if (wallAt(walls() - 1, ticks) > radius()) rest(20);
    }

    /** One on each player and four more, apart from each other. */
    private void spots() {
        List<Vec3> at = new ArrayList<>();
        for (ServerPlayer foe : foes()) if (at.size() < 4) at.add(foe.position().subtract(middle()));
        for (int tries = 0, more = at.size() + 4; at.size() < more && tries < 60; tries++) {
            Vec3 spot = dirOfYaw(random.nextFloat() * 360).scale(4 + random.nextDouble() * (Math.min(20, radius()) - 6));
            if (at.stream().allMatch(other -> other.subtract(spot).horizontalDistance() > 5) && middle().add(spot).subtract(position()).horizontalDistance() > 4) at.add(spot);
        }
        int[] packed = new int[at.size() * 2];
        for (int i = 0; i < at.size(); i++) {
            packed[2 * i] = (int) Math.round((Math.floor(at.get(i).x) + 0.5) * 16);
            packed[2 * i + 1] = (int) Math.round((Math.floor(at.get(i).z) + 0.5) * 16);
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("At", packed);
        entityData.set(DATA_SPOTS, tag);
    }

    /** Where they come down, in the world. */
    public List<Vec3> icicleSpots() {
        int[] packed = entityData.get(DATA_SPOTS).getIntArray("At");
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i + 1 < packed.length; i += 2) out.add(middle().add(packed[i] / 16.0, 0, packed[i + 1] / 16.0));
        return out;
    }

    private void icicles(int ticks) {
        if (ticks == 2) {
            for (Vec3 spot : icicleSpots()) {
                for (Player player : level().players()) {
                    Vec3 to = player.position().subtract(spot);
                    if (!isValidTarget(player) || to.horizontalDistance() > ICICLE_RADIUS || to.y < -1 || to.y > 4) continue;
                    Vec3 flat = to.multiply(1, 0, 1);
                    strike(player, "icicle", ICICLE_DAMAGE, (flat.length() < 0.1 ? new Vec3(1, 0, 0) : flat.normalize()).scale(0.8).add(0, 0.3, 0));
                }
                int x = Mth.floor(spot.x - middle().x), z = Mth.floor(spot.z - middle().z);
                // Never round somebody, and only where there is a floor.
                boolean free = level().players().stream().noneMatch(p -> !p.isSpectator() && p.position().subtract(spot).horizontalDistance() < 2)
                        && !yard().get(x, -1, z).isAir() && Math.hypot(x, z) < radius() - 1.5;
                puff(new BlockParticleOption(ParticleTypes.BLOCK, ICE), spot.add(0, 0.5, 0), 30, 0.8);
                if (!free || icicles.stream().anyMatch(other -> Math.hypot(other.x - x, other.z - z) < 3)) continue;
                icicle(x, z, ICE);
                icicles.add(new Icicle(x, z));
            }
            playEnemySound(SoundEvents.GLASS_BREAK, 2.5f, 0.6f);
        }
        if (ticks >= 12) rest(25);
    }

    private void lamp(int ticks) {
        float yaw = lampYaw(ticks);
        faceYaw(yaw);
        if (ticks % 6 == 1) playEnemySound(SoundEvents.BLAZE_BURN, 2f, 0.7f);
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            if (!isValidTarget(player) || to.horizontalDistance() > LAMP_LENGTH || to.y < -1 || to.y > 5) continue;
            if (Mth.degreesDifferenceAbs(yaw, yawOf(to.x, to.z)) > LAMP_HALF || ticks - struck.getOrDefault(player.getUUID(), -99) < 20) continue;
            struck.put(player.getUUID(), ticks);
            strike(player, "lamp", LAMP_DAMAGE, to.multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.2, 0));
        }
        if (ticks >= LAMP_TICKS) rest(15);
    }

    private float lampYaw(float ticks) {
        return aimYaw() + entityData.get(DATA_BEAT) * LAMP_TURN * ticks;
    }

    /** Through whoever it is after, to the edge of the floor. */
    private void aimRun() {
        Vec3 to = (target == null ? middle() : target.position()).subtract(position()).multiply(1, 0, 1);
        if (to.length() < 0.5) to = dirOfYaw(getYRot());
        to = to.normalize();
        Vec3 from = position().subtract(middle()).multiply(1, 0, 1);
        // As far as a circle two inside the edge lets it.
        double edge = radius() - 3, b = from.dot(to), length = Math.max(6, -b + Math.sqrt(Math.max(0, b * b - from.lengthSqr() + edge * edge)));
        runTo = position().add(to.scale(length));
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        lockTelegraph(yaw, (float) length + RUN_HALF, middle().y);
    }

    private void run() {
        Vec3 from = position();
        boolean there = rush(runTo, RUN_SPEED);
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(from);
            Vec3 along = dirOfYaw(aimYaw());
            double ahead = to.dot(along), aside = to.x * along.z - to.z * along.x;
            if (!isValidTarget(player) || struck.containsKey(player.getUUID()) || ahead < -1 || ahead > RUN_SPEED + 1.5 || Math.abs(aside) > RUN_HALF || to.y < -1 || to.y > 4) continue;
            struck.put(player.getUUID(), stateTicks);
            strike(player, "run", RUN_DAMAGE, new Vec3(along.z, 0, -along.x).scale(aside < 0 ? -0.9 : 0.9).add(0, 0.35, 0));
        }
        puff(ParticleTypes.SNOWFLAKE, position(), 8, 0.7);
        if (!there) return;
        int beat = entityData.get(DATA_BEAT) + 1;
        if (beat >= RUNS) {
            rest(20);
            return;
        }
        entityData.set(DATA_BEAT, (byte) beat);
        aimRun();
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + Attack.RUN.anim);
        playEnemySound(SoundEvents.CROSSBOW_LOADING_END.value(), 2f, 0.9f);
    }

    // ---------------------------------------------------------------- free

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            icicles.clear();
            restore();
            entityData.set(DATA_OVER, 0.5f);
            yard().done();
        }
        super.tickFreed(ticks);
    }

    /** Ended before its time, it leaves the floor as it found it. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) restore();
        super.remove(reason);
    }

    @Override
    public Vec3 middle() {
        return new Vec3(entityData.get(DATA_MIDDLE));
    }

    public double radius() {
        return entityData.get(DATA_RADIUS);
    }

    @Override
    protected @Nullable Vec3 keeperGoes() {
        return yard().keeperGoes();
    }

    @Override
    public int firstHintAfter() {
        return 1200;
    }

    /** For the robot: what it is at. */
    public String doing() {
        return attackKind().name();
    }

    // ---------------------------------------------------------------- what clients see

    /** What the needle has to get away from. */
    public boolean warm() {
        return entityData.get(DATA_WARM);
    }

    private float over() {
        return entityData.get(DATA_OVER);
    }

    /** It creeps, and hits from the front knock it back. */
    public boolean isCreeping() {
        return getEnemyState() == EnemyState.TELEGRAPH && attackKind() == Attack.TURN;
    }

    /** -1 is cold, 1 is warm, and a little more is over the end. */
    public float needle(float partialTick) {
        float over = Mth.clamp(shownOver + Mth.clamp(over() - shownOver, -0.12f, 0.12f) * partialTick, -0.35f, 1);
        return (warm() ? 1 : -1) * (1 - 2 * over);
    }

    /** @param at the middle of the wall. @param yaw the way it goes. @param half how far it reaches to either side */
    public record Wall(Vec3 at, float yaw, float half) {}

    public List<Wall> walls(float partialTick) {
        if (attackKind() != Attack.FRONT || getEnemyState() != EnemyState.ATTACK) return List.of();
        List<Wall> out = new ArrayList<>();
        for (int wall = 0; wall < walls(); wall++) {
            double at = wallAt(wall, clientTelegraphTicks(partialTick));
            if (at < -radius() || at > radius()) continue;
            out.add(new Wall(middle().add(dirOfYaw(wallYaw(wall)).scale(at)), wallYaw(wall), (float) Math.sqrt(Math.max(1, radius() * radius() - at * at))));
        }
        return out;
    }

    /** The icicles on their way down: 0 when they start to fall, 1 on the floor, below 0 while they hang there. */
    public float icicleFall(float partialTick) {
        return attackKind() != Attack.ICICLES || getEnemyState() != EnemyState.TELEGRAPH ? -9 : 1 - (telegraphDuration() - clientTelegraphTicks(partialTick)) / 8f;
    }

    /** The way its lamp shines, or NaN. */
    public float lampShines(float partialTick) {
        return attackKind() == Attack.LAMP && getEnemyState() == EnemyState.ATTACK ? lampYaw(clientTelegraphTicks(partialTick)) : Float.NaN;
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        boolean telling = getEnemyState() == EnemyState.TELEGRAPH;
        Attack kind = attackKind();
        if (!telling && !(getEnemyState() == EnemyState.ATTACK && kind == Attack.LAMP)) return List.of();
        float ticks = clientTelegraphTicks(partialTick), progress = telling ? telegraphProgress(partialTick) : 1;
        boolean flash = telling && FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = getPosition(partialTick).with(net.minecraft.core.Direction.Axis.Y, middle().y);
        List<Mark> out = new ArrayList<>();
        switch (kind) {
            case FRONT -> {
                for (int wall = 0; wall < (round() == ROUNDS ? 2 : 1); wall++) {
                    out.add(Mark.line(middle().add(dirOfYaw(wallYaw(wall)).scale(-radius())), wallYaw(wall), 4, (float) radius() * 0.6f, progress, flash, 0));
                }
            }
            case ICICLES -> icicleSpots().forEach(spot -> out.add(Mark.disc(spot, ICICLE_RADIUS, progress, flash, 0)));
            case LAMP -> out.add(Mark.fan(here, telling ? aimYaw() : lampYaw(ticks), LAMP_LENGTH, LAMP_HALF, progress, flash));
            case RUN -> out.add(Mark.line(here, aimYaw(), telegraphLength(), RUN_HALF, progress, FloorMarks.flashes(telegraphDuration() - ticks), 0));
            case TURN -> {
                float over = Mth.clamp(over(), 0, 1);
                boolean soon = FloorMarks.flashes((1 - over) * CREEP[round() - 1]);
                out.add(warm() ? Mark.disc(here, TURN_RADIUS, over, soon, 0) : Mark.ring(here, TURN_RADIUS, 2 * (float) radius(), over, soon));
            }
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
        builder.define(DATA_BEAT, (byte) 0);
        builder.define(DATA_WARM, false);
        builder.define(DATA_OVER, 0f);
        builder.define(DATA_MIDDLE, new Vector3f());
        builder.define(DATA_RADIUS, 20f);
        builder.define(DATA_SPOTS, new CompoundTag());
    }

    @Override
    protected String attackName() {
        return Attack.FRONT.anim;
    }

    @Override
    protected List<String> attackNames() {
        return java.util.Arrays.stream(Attack.values()).map(attack -> attack.anim).distinct().toList();
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals(Attack.RUN.anim) || attack.equals(Attack.LAMP.anim);
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind() == Attack.RUN && entityData.get(DATA_BEAT) > 0 ? 10 : attackKind() == Attack.TURN ? CREEP[round() - 1] : attackKind().telegraph;
    }
}
