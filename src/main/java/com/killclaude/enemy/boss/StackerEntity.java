package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import com.killclaude.rooms.hook.HandleEntity;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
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

/**
 * The Stacker, boss of Pull Request (docs/BOSSES.md). It sits on a stack of drawers out of everybody's reach. Pull the lowest one
 * out from under it and it falls beside the stack. The handle is on its front in round 1, on its back in round 2, and in
 * round 3 there is one on either side, and both have to come soon after each other.
 */
public class StackerEntity extends BossEntity {
    public static final double HP_PER_ROUND = 140;
    /** After the first handle of round 3, so long for the second. */
    public static final int PAIR_TICKS = 140;
    /** Each drawer of the stack is this high. Any higher and the stack hides it from whoever stands close. */
    public static final int STEP = 2;
    public static final double STACK_RADIUS = 2.9;

    private static final int STUN_TICKS = 150, ROUND_PAUSE = 50, CONTACT = 3, BEAM_TICKS = 64;
    private static final float SLAM_DAMAGE = 3f, BAG_DAMAGE = 4f, BEAM_DAMAGE = 4f, RING_DAMAGE = 3f;
    /** Closer to the stack than this it slams. */
    private static final double SLAM_NEAR = 6;
    private static final double BESIDE = 6.2;
    private static final float[] TURN = {3f, 1.4f, 2f};
    /** How far round the beam goes. */
    private static final double BEAM_ARC = 115;
    /** Jumped over, so it is blue. */
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(0.25f, 0.6f, 1f), 1.6f);

    private enum Attack {
        HAMMER(18), PUCKS(18), GUST(22);

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }

        String anim() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. The stack stands there. */
        Vec3 centre();

        /** From the middle to the wall. */
        double radius();

        /** How many drawers the stack has from now on, 0 to 3. */
        void setStack(int drawers);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(StackerEntity.class, EntityDataSerializers.BYTE);

    private final Lobs bags = new Lobs(this, KcIds.id("stacker_bag"), BAG_DAMAGE);
    private final HandleEntity[] handles = new HandleEntity[2];
    /** Until when each of them is out. */
    private final int[] out = new int[2];
    private final Set<UUID> struck = new HashSet<>();
    private @Nullable Arena arena;
    private @Nullable Attack last;
    private @Nullable Vec3 fallTo;
    private int attackIn = 40;
    private int beamWay = 1;
    /** On its way back up. */
    private boolean climbing = true;

    public StackerEntity(EntityType<? extends StackerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        arena.setStack(drawers());
    }

    /** Spawned without a room, it hovers where a stack would be. */
    private Arena arena() {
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
                public void setStack(int drawers) {}
            };
        }
        return arena;
    }

    private int drawers() {
        return ROUNDS + 1 - round();
    }

    private Vec3 top() {
        return arena().centre().add(0, STEP * drawers(), 0);
    }

    // ---------------------------------------------------------------- its handles

    /** Degrees from the way it looks to its handle or handles in this round. */
    private float[] sides() {
        return switch (round()) {
            case 1 -> new float[] {0};
            case 2 -> new float[] {180};
            default -> new float[] {90, -90};
        };
    }

    private void tickHandles(ServerLevel server, boolean up) {
        float[] sides = sides();
        for (int i = 0; i < handles.length; i++) {
            if (!up || i >= sides.length) {
                if (handles[i] != null) handles[i].discard();
                handles[i] = null;
                continue;
            }
            float yaw = getYRot() + sides[i];
            // Pulled halfway it stands out further.
            Vec3 at = arena().centre().add(dirOfYaw(yaw).scale(STACK_RADIUS + (tickCount < out[i] ? 1.4 : 0.5))).add(0, STEP / 2.0, 0);
            if (handles[i] == null || handles[i].isRemoved()) {
                int which = i;
                handles[i] = HandleEntity.put(server, at, yaw, player -> pulled(which));
                handles[i].addTag(Site.RUN_TAG);
            }
            handles[i].place(at, yaw);
            handles[i].setReady(tickCount >= out[i]);
        }
    }

    /** For the robot: which can be pulled now. */
    public List<HandleEntity> handles() {
        return java.util.Arrays.stream(handles).filter(h -> h != null && !h.isRemoved() && h.isReady()).toList();
    }

    private void pulled(int which) {
        float[] sides = sides();
        boolean other = sides.length == 1 || tickCount < out[1 - which];
        if (!other) {
            out[which] = tickCount + PAIR_TICKS;
            playEnemySound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.8f, 0.6f);
            return;
        }
        topple(dirOfYaw(getYRot() + sides[which]));
    }

    @Override
    public void forceDown() {
        topple(dirOfYaw(getYRot()));
    }

    /** The lowest drawer goes, and it lands on the side it was pulled out on. */
    private void topple(Vec3 way) {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                java.util.Arrays.fill(out, 0);
                fallTo = arena().centre().add(way.scale(BESIDE));
                arena().setStack(drawers() - 1);
                playEnemySound(SoundEvents.BARREL_OPEN, 2f, 0.5f);
                playEnemySound(SoundEvents.BELL_BLOCK, 1.6f, 0.6f);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        last = null;
        climb(ROUND_PAUSE);
    }

    /** The stack is as it should be again, and it hops back up. */
    private void climb(int pause) {
        java.util.Arrays.fill(out, 0);
        shove(0.5);
        pushOffStack();
        arena().setStack(drawers());
        climbing = true;
        attackIn = pause;
        enter(EnemyState.MOVE);
    }

    /** Nobody is inside a drawer when it comes back. */
    private void pushOffStack() {
        Vec3 centre = arena().centre();
        for (ServerPlayer player : foes()) {
            Vec3 to = player.position().subtract(centre);
            if (Math.hypot(to.x, to.z) > STACK_RADIUS + 0.6 || to.y > STEP * ROUNDS + 1) continue;
            Vec3 way = Math.hypot(to.x, to.z) < 0.1 ? dirOfYaw(getYRot()) : new Vec3(to.x, 0, to.z).normalize();
            Vec3 at = centre.add(way.scale(STACK_RADIUS + 1.6));
            player.teleportTo(at.x, centre.y + 0.1, at.z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        EnemyState state = getEnemyState();
        boolean fighting = state == EnemyState.IDLE || state == EnemyState.MOVE || state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK;
        tickHandles(server, fighting && !climbing);
        if (isFreed() || state == EnemyState.BREAKING) bags.clear();
        bags.tick(server);
    }

    @Override
    public void remove(RemovalReason reason) {
        for (HandleEntity handle : handles) if (handle != null) handle.discard();
        super.remove(reason);
    }

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) arena().setStack(0);
        super.tickFreed(ticks);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (climbing && state != EnemyState.STUNNED) {
            if (!rush(top(), 0.8)) return;
            climbing = false;
        }
        switch (state) {
            case MOVE -> {
                if (target == null) return;
                turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), TURN[round() - 1]);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim());
                struck.clear();
            }
            case ATTACK -> attack(ticks);
            case STUNNED -> {
                if (fallTo != null && rush(fallTo, 0.7)) {
                    fallTo = null;
                    shove(0);
                    playEnemySound(SoundEvents.ANVIL_LAND, 1.2f, 0.6f);
                }
                if (ticks >= STUN_TICKS) climb(20);
            }
            case IDLE -> {
                if (target != null) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private Attack choose(Player player) {
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (away < SLAM_NEAR && last != Attack.HAMMER) return Attack.HAMMER;
        return last == Attack.PUCKS ? Attack.GUST : Attack.PUCKS;
    }

    private void begin(Attack kind, Player player) {
        last = kind;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        // It looks where it looks: getting behind it is worth something. Only the beam starts beside the player.
        float yaw = getYRot();
        if (kind == Attack.GUST) {
            beamWay = random.nextBoolean() ? 1 : -1;
            yaw = (float) (yawOf(player.getX() - getX(), player.getZ() - getZ()) - beamWay * BEAM_ARC * 0.4);
        }
        lockTelegraph(yaw, kind == Attack.GUST ? (float) arena().radius() : 0, arena().centre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim());
        playEnemySound(switch (kind) {
            case HAMMER -> SoundEvents.ARMOR_EQUIP_IRON.value();
            case PUCKS -> SoundEvents.CROSSBOW_LOADING_START.value();
            case GUST -> SoundEvents.BEACON_POWER_SELECT;
        }, 1.6f, 0.8f);
    }

    private void attack(int ticks) {
        switch (attackKind()) {
            case HAMMER -> {
                if (ticks == CONTACT) slam();
                if (ticks >= 12) next(30);
            }
            case PUCKS -> {
                if (ticks == CONTACT) bags.throwAt(foes(), round(), arena().centre(), arena().radius() - 1);
                if (ticks >= 12) next(40);
            }
            case GUST -> {
                beam(ticks);
                if (ticks >= BEAM_TICKS) next(35);
            }
        }
    }

    /** Throws back whoever hugs the stack, and sends a low ring out over the floor. */
    private void slam() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 centre = arena().centre();
        for (ServerPlayer player : foes()) {
            Vec3 to = player.position().subtract(centre);
            double away = Math.hypot(to.x, to.z);
            if (away > STACK_RADIUS + 1.8 || to.y > 2.6) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stacker_slam"), DamageEvent.Kind.AREA, SLAM_DAMAGE).knockback(new Vec3(to.x, 0, to.z).normalize().scale(1.0).add(0, 0.35, 0)));
        }
        for (Vec3 way : ProjectilePatterns.ring(12 + 3 * round(), getYRot())) {
            EnemyProjectiles.spawn(server, this, centre.add(0, 0.2, 0).add(way.scale(STACK_RADIUS + 1)), way, 7, ProjectileColor.BLUE, RING_DAMAGE, KcIds.id("stacker_ring"), 50, true);
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 1.6f, 0.5f);
    }

    /** A line along the floor that goes round like the hand of a clock. Jump it. */
    private void beam(int ticks) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 centre = arena().centre(), way = dirOfYaw((float) (aimYaw() + beamWay * BEAM_ARC * ticks / BEAM_TICKS));
        for (double d = STACK_RADIUS + 0.4; d < arena().radius(); d += 0.55) {
            server.sendParticles(BEAM, centre.x + way.x * d, centre.y + 0.25, centre.z + way.z * d, 1, 0.02, 0.05, 0.02, 0);
        }
        if (ticks % 8 == 0) playEnemySound(SoundEvents.BEACON_AMBIENT, 2f, 1.6f);
        for (ServerPlayer player : foes()) {
            Vec3 to = player.position().subtract(centre);
            double along = to.x * way.x + to.z * way.z, beside = Math.abs(to.x * way.z - to.z * way.x);
            if (along < STACK_RADIUS || along > arena().radius() + 1 || beside > 0.6 || to.y > 0.55 || !struck.add(player.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stacker_beam"), DamageEvent.Kind.AREA, BEAM_DAMAGE).knockback(new Vec3(0, 0.45, 0)));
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
        return "hammer";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("hammer", "pucks", "gust");
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.GUST ? TelegraphShape.LINE : attackKind() == Attack.HAMMER ? TelegraphShape.RING : TelegraphShape.NONE;
    }

    @Override
    public float telegraphHalfWidth() {
        return 0.6f;
    }
}
