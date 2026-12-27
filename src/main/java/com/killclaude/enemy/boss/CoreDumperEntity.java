package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.PressTarget;
import com.killclaude.enemy.EnemyState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Core Dumper, a boss of The Sand Works (docs/sets/SAND_WORKS.md): a wind-up toy truck. It drives to where you stood and
 * parks there to wind itself up. Parked on a belt it goes where the belt goes, and only a press opens it.
 */
public class CoreDumperEntity extends BossEntity implements PressTarget {
    public static final double HP_PER_ROUND = 150;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    /** How long it winds itself up, by round. In the first round a belt that has it keeps it until the end. */
    private static final int[] PARKED = {90, 90, 76};
    /** How long the first round's belt can hold it at most. */
    private static final int HELD = 220;
    private static final double[] ROLL = {0.10, 0.12, 0.14}, DRIVE = {0.75, 0.85, 0.95};
    private static final float DRIVE_DAMAGE = 7f, SAND_DAMAGE = 5f;
    private static final float HALF_WIDTH = 1.5f;
    private static final int SAND_FLIGHT = 26;
    private static final double SAND_RADIUS = 2.3;
    private static final DustParticleOptions CIRCLE = new DustParticleOptions(new Vector3f(1f, 0.95f, 0.85f), 1.2f);

    private enum Attack {
        DRIVE("charge", 20), DUMP("whistle", 20);

        /** Whose animations of the stand-in model it borrows. */
        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /**
     * The room it fights in, in world coordinates.
     *
     * @param floor where its middle may be
     * @param honk  turns the belts away from the presses
     */
    public record Arena(AABB floor, Runnable honk) {}

    private record Load(Vec3 at, int lands) {}

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(CoreDumperEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private final List<Load> loads = new ArrayList<>();
    private final Set<UUID> run = new HashSet<>();
    private Vec3 goal = Vec3.ZERO;
    private int attackIn = 40;
    private int actions;
    /** Drives it still does before it parks. */
    private int more;

    public CoreDumperEntity(EntityType<? extends CoreDumperEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room, it has a square round it. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena(new AABB(here, here).inflate(12, 0, 12), () -> {});
        }
        return arena;
    }

    // ---------------------------------------------------------------- opened

    @Override
    public void onPress() {
        forceDown();
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.7f);
                playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 1.6f, 0.7f);
                shove(0);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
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

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && isAlive()) tickLoads(server);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(40);
            }
            case MOVE -> {
                if (target == null) return;
                turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 5);
                Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
                if (to.length() > 6) go(position().add(dirOfYaw(getYRot()).scale(ROLL[round() - 1])));
                if (ticks < attackIn) return;
                // From round 2 every other time it tips its load out first.
                if (round() > 1 && actions++ % 2 == 0) {
                    begin(Attack.DUMP, target);
                } else {
                    more = round() == ROUNDS ? 1 : 0;
                    begin(Attack.DRIVE, target);
                }
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
                run.clear();
                if (attackKind() == Attack.DUMP) dump();
                else playEnemySound(SoundEvents.MINECART_RIDING, 1.2f, 1.6f);
            }
            case ATTACK -> {
                if (attackKind() == Attack.DUMP) {
                    if (ticks >= 14) next(30);
                } else if (drive()) {
                    if (more > 0 && target != null) {
                        more--;
                        begin(Attack.DRIVE, target);
                    } else {
                        playEnemySound(SoundEvents.PISTON_CONTRACT, 1.4f, 0.6f);
                        enter(EnemyState.RECOVER);
                    }
                }
            }
            case RECOVER -> {
                Vec3 carried = BeltBlock.carries(level(), position());
                go(position().add(carried));
                if (ticks % 8 == 0) {
                    playEnemySound(SoundEvents.LEVER_CLICK, 0.9f, 0.6f + ticks * 0.006f);
                    if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CRIT, getX(), getY(0.6), getZ(), 4, 0.8, 0.3, 0.8, 0.05);
                }
                boolean held = round() == 1 && carried != Vec3.ZERO && ticks < HELD;
                if (ticks >= PARKED[round() - 1] && !held) next(25);
            }
            case STUNNED -> {
                if (ticks % 4 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(0.6), getZ(), 2, 0.4, 0.3, 0.4, 0.02);
                if (ticks >= STUN_TICKS) next(25);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void begin(Attack kind, Player player) {
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        goal = within(player.position());
        Vec3 way = goal.subtract(position());
        float yaw = way.horizontalDistanceSqr() < 0.01 ? getYRot() : yawOf(way.x, way.z);
        lockTelegraph(yaw, kind == Attack.DRIVE ? (float) way.horizontalDistance() + 1.4f : 0, arena().floor.minY);
        faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        if (kind == Attack.DRIVE) {
            // Its horn turns the belts back, so they have to be turned once it has parked.
            arena().honk.run();
            playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2f, 1.2f);
            playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2f, 0.9f);
        } else {
            playEnemySound(SoundEvents.SAND_BREAK, 1.8f, 0.6f);
        }
    }

    private Vec3 within(Vec3 at) {
        AABB floor = arena().floor;
        return new Vec3(Mth.clamp(at.x, floor.minX, floor.maxX), floor.minY, Mth.clamp(at.z, floor.minZ, floor.maxZ));
    }

    private void go(Vec3 to) {
        Vec3 at = within(to);
        setPos(at.x, at.y, at.z);
    }

    /** One tick of a drive. @return true once it is where you stood */
    private boolean drive() {
        boolean there = rush(goal, DRIVE[round() - 1]);
        if (!(level() instanceof ServerLevel server)) return there;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), getX(), getY() + 0.2, getZ(), 5, 0.8, 0.1, 0.8, 0.1);
        Vec3 way = dirOfYaw(aimYaw());
        for (Player player : server.players()) {
            if (!isValidTarget(player) || !player.getBoundingBox().intersects(getBoundingBox().inflate(0.1)) || !run.add(player.getUUID())) continue;
            // Off to the side they are on, out of its way.
            Vec3 off = player.position().subtract(position()).multiply(1, 0, 1), side = new Vec3(way.z, 0, -way.x);
            side = off.dot(side) < 0 ? side.scale(-1) : side;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("core_dumper_drive"), DamageEvent.Kind.MELEE, DRIVE_DAMAGE).knockback(side.scale(0.9).add(0, 0.35, 0)));
        }
        return there;
    }

    /** A heap at every player's feet, and more round them. */
    private void dump() {
        int each = round() + 1;
        for (Player player : level().players()) {
            if (!isValidTarget(player) || player.distanceToSqr(this) > 60 * 60) continue;
            loads.add(new Load(within(player.position()), tickCount + SAND_FLIGHT));
            double turn = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < each; i++) {
                double a = turn + i * Math.PI * 2 / each, r = 4 + random.nextDouble() * 2;
                loads.add(new Load(within(player.position().add(Math.cos(a) * r, 0, Math.sin(a) * r)), tickCount + SAND_FLIGHT + 4 + i * 3));
            }
        }
        playEnemySound(SoundEvents.SAND_PLACE, 2f, 0.6f);
    }

    private void tickLoads(ServerLevel server) {
        if (loads.isEmpty()) return;
        if (isFreed() || getEnemyState() == EnemyState.BREAKING) {
            loads.clear();
            return;
        }
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (Load load : List.copyOf(loads)) {
            int left = load.lands - tickCount;
            Vec3 at = load.at;
            if (left % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10;
                    server.sendParticles(CIRCLE, at.x + Math.cos(a) * SAND_RADIUS, at.y + 0.12, at.z + Math.sin(a) * SAND_RADIUS, 1, 0, 0, 0, 0);
                }
            }
            if (left < 12) server.sendParticles(sand, at.x, at.y + left * 0.8, at.z, 8, 0.6, 0.2, 0.6, 0.01);
            if (left > 0) continue;
            loads.remove(load);
            server.sendParticles(sand, at.x, at.y + 0.3, at.z, 60, 1.1, 0.2, 1.1, 0.12);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, getSoundSource(), 1.6f, 0.6f);
            for (Player player : server.players()) {
                Vec3 to = player.position().subtract(at);
                if (!isValidTarget(player) || Math.hypot(to.x, to.z) > SAND_RADIUS || to.y > 2.5 || to.y < -1) continue;
                Vec3 out = to.multiply(1, 0, 1);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.4);
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("core_dumper_sand"), DamageEvent.Kind.AREA, SAND_DAMAGE).knockback(out.add(0, 0.35, 0)));
            }
        }
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "charge";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("charge", "whistle");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.DRIVE ? TelegraphShape.LINE : TelegraphShape.RING;
    }

    @Override
    public float telegraphHalfWidth() {
        return HALF_WIDTH;
    }
}
