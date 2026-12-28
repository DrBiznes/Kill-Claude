package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Gardener, the Greenhouse's boss (docs/BOSSES.md §13): rooted in the middle of the garden. Valves fill the garden
 * ({@link Waterworks}); once it is full the Gardener bends down to drink, and a hit from the water swamps it.
 */
public class GardenerEntity extends BossEntity implements KitTargeting.WeakSpot {
    public static final double HP_PER_ROUND = 130;

    private static final int LASH_TELEGRAPH = 18;      // 0.9 s
    private static final int SEEDS_TELEGRAPH = 18;     // 0.9 s
    private static final int ROOTS_TELEGRAPH = 20;     // 1.0 s
    private static final float LASH_DAMAGE = 5f, SEED_DAMAGE = 3f, ROOT_DAMAGE = 4f;
    private static final double LASH_REACH = 9, ROOT_RADIUS = 1.4;
    private static final float LASH_HALF_ANGLE = 35;
    private static final int LASH_TICKS = 16, SEEDS_TICKS = 10, ROOTS_TICKS = 12;
    private static final int RECOVER_TICKS = 18, STUN_TICKS = 140, ROUND_PAUSE = 40;
    /** Above the floor by this much, a player is up in the water. */
    static final double UP = 2;
    /** The bloom hangs in front of the box that is hit. */
    static final double HEART_RADIUS = 1.2;

    enum Attack { LASH, SEEDS, ROOTS }

    /** The garden it grows in, in world coordinates. */
    public interface Arena extends Waterworks.Pipes {
        /** On the floor. */
        Vec3 middle();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(GardenerEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int restUntil;
    private boolean shut;
    private int actions;
    private final List<Vec3> marks = new ArrayList<>();
    private @Nullable Waterworks works;

    public GardenerEntity(EntityType<? extends GardenerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.works = new Waterworks(arena, this::playEnemySound);
        // Whatever an earlier one of it left behind.
        for (int layer = Waterworks.FULL - 1; layer >= 0; layer--) arena.water(layer, false);
        this.works.open(round(), this.random);
    }

    /** Spawned without a room it has no water, and nothing to be brought down with. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            setArena(new Arena() {
                @Override
                public Vec3 middle() {
                    return here;
                }

                @Override
                public int valves() {
                    return 0;
                }

                @Override
                public void showValve(int valve, Waterworks.Valve look) {}

                @Override
                public void water(int layer, boolean in) {}
            });
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the water

    /** Layers of water in the garden now. */
    public int waterNow() {
        return this.works == null ? 0 : this.works.water();
    }

    public Waterworks.Valve valve(int i) {
        return this.works.valve(i);
    }

    /** A click on a valve. The first pulls the roots off, the next turns it. @return false if it did nothing */
    public boolean turn(int valve) {
        return this.works != null && !emptying() && getEnemyState() != EnemyState.SPAWNING && this.works.turn(valve);
    }

    private boolean emptying() {
        return isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && getEnemyState() != EnemyState.SPAWNING) {
            arena();
            if (isFreed() && !this.shut) {
                this.shut = true;
                this.works.shut();
            }
            this.works.tick(emptying());
        }
    }

    @Override
    protected void startRound(int round) {
        this.actions = 0;
        arena();
        this.works.open(round, this.random);
        next(ROUND_PAUSE);
    }

    private void next(int rest) {
        this.restUntil = tickCount + rest;
        enter(EnemyState.MOVE);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        Vec3 middle = arena().middle();
        setPos(middle.x, middle.y, middle.z);
        // Between attacks it notices the water.
        if (this.works.full() && (state == EnemyState.MOVE || state == EnemyState.RECOVER)) {
            enter(EnemyState.OPEN);
            playEnemySound(SoundEvents.CAMEL_EAT, 1.8f, 0.6f);
            return;
        }
        switch (state) {
            case IDLE -> {
                if (this.target != null) startRound(round());
            }
            case MOVE -> {
                if (this.target == null) return;
                turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 7);
                if (tickCount >= this.restUntil) begin(this.target);
            }
            case OPEN -> {
                if (this.target != null) turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 3);
                if (ticks % 4 == 0 && level() instanceof ServerLevel server) {
                    sparkle(server, heart(), middle.y);
                }
                if (this.works.water() < Waterworks.FULL - 1) next(15);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.ROOTS && ticks % 2 == 0) markSpots();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().name().toLowerCase(Locale.ROOT));
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (ticks >= RECOVER_TICKS) next(new int[] {30, 22, 14}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks % 5 == 0 && level() instanceof ServerLevel server) {
                    Vec3 heart = position().add(dirOfYaw(getYRot()).scale(2.4)).add(0, 1, 0);
                    server.sendParticles(ParticleTypes.FALLING_WATER, heart.x, heart.y, heart.z, 4, 0.5, 0.2, 0.5, 0);
                }
                if (ticks >= STUN_TICKS) startRound(round());
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Where the heart of its bloom is while it drinks. */
    public Vec3 heart() {
        return heart(this);
    }

    @Override
    public @Nullable Vec3 weakSpot(LivingEntity attacker) {
        return attacker instanceof Player player && getEnemyState() == EnemyState.OPEN && wellPlaced(player) ? heart() : null;
    }

    @Override
    public double weakSpotRadius() {
        return HEART_RADIUS;
    }

    /** The same for anything that bends down like it. */
    static Vec3 heart(Entity who) {
        return who.position().add(dirOfYaw(who.getYRot()).scale(2.35)).add(0, 3.75, 0);
    }

    /** It can be hit now, and where. */
    static void sparkle(ServerLevel server, Vec3 heart, double floor) {
        server.sendParticles(ParticleTypes.WAX_ON, heart.x, heart.y + 0.4, heart.z, 3, 0.4, 0.3, 0.4, 0.02);
        server.sendParticles(ParticleTypes.SPLASH, heart.x, floor + Waterworks.FULL, heart.z, 8, 0.6, 0.1, 0.6, 0.1);
    }

    /** In the water, not on the floor. */
    public boolean wellPlaced(Player player) {
        return player.getY() >= arena().middle().y + UP;
    }

    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || getEnemyState() != EnemyState.OPEN || !wellPlaced(player)) return false;
        swamp();
        return true;
    }

    private void swamp() {
        enter(EnemyState.STUNNED);
        shove(0);
        playEnemySound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.8f, 0.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 4, getZ(), 120, 1.6, 0.6, 1.6, 0.3);
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case MOVE, OPEN, TELEGRAPH, ATTACK, RECOVER -> swamp();
            default -> {}
        }
    }

    // ---------------------------------------------------------------- attacks

    private void begin(Player player) {
        Attack kind = Attack.values()[this.actions++ % 3];
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        this.marks.clear();
        Vec3 middle = arena().middle();
        if (kind == Attack.ROOTS) {
            for (Player each : level().players()) {
                if (isValidTarget(each) && distanceToSqr(each) < 14 * 14) this.marks.add(new Vec3(each.getX(), middle.y, each.getZ()));
            }
            while (this.marks.size() < 2 + round()) {
                Vec3 way = dirOfYaw(this.random.nextFloat() * 360).scale(3 + this.random.nextDouble() * 4);
                this.marks.add(middle.add(way));
            }
        }
        lockTelegraph(yawOf(player.getX() - getX(), player.getZ() - getZ()), (float) LASH_REACH, middle.y + 0.02);
        if (kind == Attack.LASH) faceYaw(aimYaw());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.name().toLowerCase(Locale.ROOT));
        playEnemySound(kind == Attack.LASH ? SoundEvents.CHERRY_LEAVES_BREAK : kind == Attack.SEEDS ? SoundEvents.BIG_DRIPLEAF_TILT_DOWN : SoundEvents.ROOTED_DIRT_BREAK, 1.8f, 0.6f);
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case LASH -> {
                if (ticks == 4) lash();
                if (ticks >= LASH_TICKS) enter(EnemyState.RECOVER);
            }
            case SEEDS -> {
                if (ticks == 2) seeds(0);
                if (ticks == 9 && round() > 1) seeds(0.5);
                if (ticks >= SEEDS_TICKS) enter(EnemyState.RECOVER);
            }
            case ROOTS -> {
                if (ticks == 2) roots();
                if (ticks >= ROOTS_TICKS) enter(EnemyState.RECOVER);
            }
        }
    }

    private void lash() {
        if (!(level() instanceof ServerLevel server)) return;
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, 0.6f);
        // The leaf is a little shorter than the fan: leaves fly the rest of the way.
        BlockParticleOption leaves = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA_LEAVES.defaultBlockState());
        for (int i = -6; i <= 6; i++) {
            Vec3 way = dirOfYaw(aimYaw() + i * LASH_HALF_ANGLE / 6);
            for (double r = 6; r <= LASH_REACH; r += 1) server.sendParticles(leaves, getX() + way.x * r, getY() + 0.8, getZ() + way.z * r, 2, 0.2, 0.3, 0.2, 0.05);
        }
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (!isValidTarget(player) || away > LASH_REACH || to.y > 1.7 || to.y < -1.5 || Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > LASH_HALF_ANGLE) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_GARDENER_LASH, DamageEvent.Kind.MELEE, LASH_DAMAGE)
                    .knockback(new Vec3(to.x / Math.max(away, 0.1) * 0.5, 0.35, to.z / Math.max(away, 0.1) * 0.5)));
        }
    }

    /** At the height its target is at, so the water is no hiding place. */
    private void seeds(double turn) {
        if (!(level() instanceof ServerLevel server)) return;
        double y = Mth.clamp(this.target == null ? getY() : this.target.getY(), getY(), getY() + Waterworks.FULL) + 0.9;
        int count = 14;
        for (int i = 0; i < count; i++) {
            Vec3 way = dirOfYaw((float) ((i + turn) * 360 / count));
            EnemyProjectiles.spawn(server, this, new Vec3(getX(), y, getZ()).add(way.scale(1.6)), way, 5, ProjectileColor.ORANGE, SEED_DAMAGE, KcIds.ATK_GARDENER_SEED, 32);
        }
        playEnemySound(SoundEvents.CROP_BREAK, 1.8f, 0.6f);
    }

    private void markSpots() {
        if (!(level() instanceof ServerLevel server)) return;
        for (Vec3 mark : this.marks) {
            for (int i = 0; i < 10; i++) {
                double a = i / 10.0 * Math.PI * 2;
                server.sendParticles(ParticleTypes.END_ROD, mark.x + Math.cos(a) * ROOT_RADIUS, mark.y + 0.15, mark.z + Math.sin(a) * ROOT_RADIUS, 1, 0, 0, 0, 0);
            }
        }
    }

    private void roots() {
        if (!(level() instanceof ServerLevel server)) return;
        BlockParticleOption root = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState());
        playEnemySound(SoundEvents.ROOTED_DIRT_BREAK, 2f, 0.5f);
        for (Vec3 mark : this.marks) {
            for (int up = 0; up < 5; up++) server.sendParticles(root, mark.x, mark.y + up * 0.5, mark.z, 10, 0.5 - up * 0.08, 0.2, 0.5 - up * 0.08, 0.05);
            for (Player player : level().players()) {
                Vec3 to = player.position().subtract(mark);
                if (!isValidTarget(player) || Math.hypot(to.x, to.z) > ROOT_RADIUS + 0.2 || to.y > 2 || to.y < -1.5) continue;
                Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_GARDENER_ROOT, DamageEvent.Kind.MELEE, ROOT_DAMAGE).knockback(new Vec3(0, 0.5, 0)));
            }
        }
        if (round() >= ROUNDS) this.works.root(this.random);
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    /** For the robot's pictures. */
    public String attackShown() {
        return attackKind().name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "lash";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("lash", "seeds", "roots");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case LASH -> LASH_TELEGRAPH;
            case SEEDS -> SEEDS_TELEGRAPH;
            case ROOTS -> ROOTS_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.LASH ? TelegraphShape.FAN : TelegraphShape.NONE;
    }

    @Override
    public float telegraphHalfWidth() {
        return LASH_HALF_ANGLE;
    }
}
