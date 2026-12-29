package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Stationmaster, Moving Parts' boss (docs/BOSSES.md §7): clamped to a pole, up where the decks go round. It
 * comes down when someone level with it, and behind it, hits the coupling on its back.
 */
public class StationmasterEntity extends BossEntity implements KitTargeting.WeakSpot {
    public static final double HP_PER_ROUND = 120;
    /** From the pole to its middle. */
    public static final double POLE = 1.5;
    /** The same where it lands: lying down, its clamp must clear the pole. */
    private static final double LANDS = 3.5;

    private static final int STEAM_TELEGRAPH = 20;     // 1.0 s
    private static final int LUGGAGE_TELEGRAPH = 18;   // 0.9 s
    private static final int WHISTLE_TELEGRAPH = 18;   // 0.9 s
    private static final float STEAM_DAMAGE = 4f, LUGGAGE_DAMAGE = 3f;
    private static final double STEAM_REACH = 9.5;
    private static final float STEAM_HALF_ANGLE = 35;
    private static final int STEAM_FROM = 2, STEAM_TO = 16, STEAM_TICKS = 20, LUGGAGE_TICKS = 10, WHISTLE_TICKS = 12;
    /** It can't turn while it gets its breath back: time to ride round behind it. */
    private static final int RECOVER_TICKS = 45, STUN_TICKS = 140, ROUND_PAUSE = 50;
    private static final int HURRY_TICKS = 120;
    /** A jump off a deck may go this far up, and a step down this far, and still be level with it. */
    private static final double ABOVE = 3, BELOW = 0.75;
    /** So that a sword reaches the coupling from most of a deck. */
    private static final double SPOT_RADIUS = 2.6;
    private static final double TRUNK_FALL = 9;

    enum Attack { STEAM, LUGGAGE, WHISTLE }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Foot of the pole. */
        Vec3 foot();

        /** How far up the pole its stops are, lowest first. */
        double[] stops();

        /** On a deck, for someone standing here at a stop's height. A ledge by the wall is none. */
        boolean onDeck(Vec3 at);

        /** How fast the decks go round, in radians a second. Negative is the other way. */
        void ride(double speed);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(StationmasterEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int stop;
    private int attackIn = 40;
    private int actions;
    private int hurryUntil;
    private int way = 1;
    private double riding = Double.NaN;
    private final List<Vec3> marks = new ArrayList<>();
    private final Set<UUID> struck = new HashSet<>();
    /** Who last stood on a deck at its height, and has not stood anywhere else since. */
    private final Set<UUID> aboard = new HashSet<>();

    public StationmasterEntity(EntityType<? extends StationmasterEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.riding = Double.NaN;
    }

    /** Spawned without a room, it hangs on nothing, low enough to reach. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ()).subtract(dirOfYaw(getYRot()).scale(POLE));
            this.arena = new Arena() {
                @Override
                public Vec3 foot() {
                    return here;
                }

                @Override
                public double[] stops() {
                    return new double[] {1.5, 1.5};
                }

                @Override
                public boolean onDeck(Vec3 at) {
                    return true;
                }

                @Override
                public void ride(double speed) {}
            };
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.actions = 0;
        this.stop = round == 1 ? 0 : 1;
        next(ROUND_PAUSE);
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    private double stopY() {
        double[] stops = arena().stops();
        return arena().foot().y + stops[Math.min(this.stop, stops.length - 1)];
    }

    /** Round its pole, not on the spot. */
    @Override
    protected void faceFilm(float yaw) {
        hang(getY(), yaw);
    }

    /** On the pole at this height, facing that way. */
    private void hang(double y, float yaw) {
        Vec3 at = arena().foot().add(dirOfYaw(yaw).scale(POLE));
        setPos(at.x, y, at.z);
        faceYaw(yaw);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || getEnemyState() == EnemyState.SPAWNING) return;
        for (Player player : level().players()) {
            if (!player.onGround()) continue;
            if (Math.abs(player.getY() - stopY()) < 1 && arena().onDeck(player.position())) this.aboard.add(player.getUUID());
            else this.aboard.remove(player.getUUID());
        }
        double speed = isFreed() ? 0.35 : this.way * new double[] {0.6, 0.75, 0.9}[round() - 1] * (tickCount < this.hurryUntil ? 1.5 : 1);
        if (speed != this.riding) {
            this.riding = speed;
            arena().ride(speed);
        }
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (offering(state) && ticks % 4 == 0 && level() instanceof ServerLevel server) {
            Vec3 pin = coupling();
            server.sendParticles(ParticleTypes.WAX_ON, pin.x, pin.y, pin.z, 2, 0.2, 0.2, 0.2, 0.02);
        }
        switch (state) {
            case IDLE -> {
                if (this.target != null) enter(EnemyState.MOVE);
            }
            case MOVE -> {
                double out = Math.hypot(getX() - arena().foot().x, getZ() - arena().foot().z);
                if (out > POLE + 0.05) {
                    // Back to the pole first, then up.
                    Vec3 at = arena().foot().add(dirOfYaw(getYRot()).scale(Math.max(POLE, out - 0.2)));
                    setPos(at.x, getY(), at.z);
                    return;
                }
                double left = stopY() - getY();
                float yaw = this.target == null ? getYRot() : Mth.approachDegrees(getYRot(), yawTo(this.target), 4);
                hang(getY() + Mth.clamp(left, -0.25, 0.25), yaw);
                if (Math.abs(left) > 0.3 || ticks < this.attackIn || this.target == null) return;
                begin(this.target);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.LUGGAGE && ticks % 2 == 0) markSpots();
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().name().toLowerCase(Locale.ROOT));
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (ticks >= RECOVER_TICKS) next(15);
            }
            case YANKED -> {
                if (!rush(arena().foot().add(dirOfYaw(getYRot()).scale(LANDS)), 0.9)) return;
                shove(0);
                enter(EnemyState.STUNNED);
                if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 30, 1.2, 0.3, 1.2, 0.05);
                playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.8f);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(20);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private float yawTo(Player player) {
        Vec3 foot = arena().foot();
        return yawOf(player.getX() - foot.x, player.getZ() - foot.z);
    }

    private void begin(Player player) {
        this.actions++;
        Attack kind = round() > 1 && this.actions % 3 == 0 ? Attack.WHISTLE : Math.abs(player.getY() - getY()) < 4 ? Attack.STEAM : Attack.LUGGAGE;
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        this.marks.clear();
        if (kind == Attack.LUGGAGE) {
            for (Player each : level().players()) if (isValidTarget(each) && distanceToSqr(each) < 40 * 40) this.marks.add(each.position());
            while (this.marks.size() < 3) this.marks.add(player.position().add((this.random.nextDouble() - 0.5) * 9, 0, (this.random.nextDouble() - 0.5) * 9));
        }
        // Painted at its own height: that is where the steam goes.
        lockTelegraph(getYRot(), (float) STEAM_REACH, getY() + 0.05);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.name().toLowerCase(Locale.ROOT));
        playEnemySound(kind == Attack.WHISTLE ? SoundEvents.NOTE_BLOCK_FLUTE.value() : SoundEvents.FIRE_EXTINGUISH, 1.3f, kind == Attack.STEAM ? 0.6f : 1.2f);
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case STEAM -> {
                if (ticks >= STEAM_FROM && ticks <= STEAM_TO) steam();
                if (ticks >= STEAM_TICKS) enter(EnemyState.RECOVER);
            }
            case LUGGAGE -> {
                if (ticks == 2) this.marks.forEach(this::dropTrunk);
                if (ticks >= LUGGAGE_TICKS) enter(EnemyState.RECOVER);
            }
            case WHISTLE -> {
                if (ticks == 2) {
                    playEnemySound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2f, 1.9f);
                    this.hurryUntil = tickCount + HURRY_TICKS;
                    if (round() == 3) {
                        this.way = -this.way;
                        this.stop = 1 - this.stop;
                    }
                }
                if (ticks >= WHISTLE_TICKS) next(20);
            }
        }
    }

    private void steam() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw());
        for (int i = 0; i < 7; i++) {
            Vec3 way = dirOfYaw(aimYaw() + (this.random.nextFloat() * 2 - 1) * STEAM_HALF_ANGLE);
            server.sendParticles(ParticleTypes.CLOUD, getX() + dir.x, getY() + 0.6 + this.random.nextDouble() * 1.2, getZ() + dir.z, 0, way.x, 0, way.z, 0.75);
        }
        if (this.stateTicks % 3 == 0) playEnemySound(SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.9f);
        for (Player player : level().players()) {
            if (!isValidTarget(player) || this.struck.contains(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (away > STEAM_REACH || to.y > 3 || to.y < -1.6 || Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > STEAM_HALF_ANGLE) continue;
            this.struck.add(player.getUUID());
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_STATIONMASTER_STEAM, DamageEvent.Kind.MELEE, STEAM_DAMAGE)
                    .knockback(new Vec3(to.x / Math.max(away, 0.1) * 0.5, 0.25, to.z / Math.max(away, 0.1) * 0.5)));
        }
    }

    private void markSpots() {
        if (!(level() instanceof ServerLevel server)) return;
        for (Vec3 mark : this.marks) {
            for (int i = 0; i < 10; i++) {
                double a = i / 10.0 * Math.PI * 2;
                server.sendParticles(ParticleTypes.END_ROD, mark.x + Math.cos(a) * 1.1, mark.y + 0.15, mark.z + Math.sin(a) * 1.1, 1, 0, 0, 0, 0);
            }
        }
    }

    /** A tight bunch of shots straight down reads as one heavy thing. */
    private void dropTrunk(Vec3 mark) {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 5; i++) {
            double a = i / 4.0 * Math.PI * 2, r = i == 4 ? 0 : 0.7;
            EnemyProjectiles.spawn(server, this, mark.add(Math.cos(a) * r, TRUNK_FALL, Math.sin(a) * r), new Vec3(0, -1, 0), 12, ProjectileColor.ORANGE, LUGGAGE_DAMAGE,
                    KcIds.ATK_STATIONMASTER_LUGGAGE, Mth.ceil(TRUNK_FALL / 0.6) + 2);
        }
        playEnemySound(SoundEvents.BARREL_CLOSE, 1.4f, 0.6f);
    }

    // ---------------------------------------------------------------- the coupling

    /** The pin on its back. */
    public Vec3 coupling() {
        return position().add(0, 1.06, 0).subtract(dirOfYaw(getYRot()).scale(2.78));
    }

    private boolean offering(EnemyState state) {
        return switch (state) {
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> Math.abs(stopY() - getY()) < 1;
            default -> false;
        };
    }

    @Override
    public @Nullable Vec3 weakSpot(LivingEntity attacker) {
        return attacker instanceof Player player && offering(getEnemyState()) && wellPlaced(player) ? coupling() : null;
    }

    @Override
    public double weakSpotRadius() {
        return SPOT_RADIUS;
    }

    /** On one of the decks at its height or in a jump off one, and not in front of it. */
    public boolean wellPlaced(Player player) {
        double up = player.getY() - getY();
        return this.aboard.contains(player.getUUID()) && up <= ABOVE && up >= -BELOW && Mth.degreesDifferenceAbs(yawTo(player), getYRot()) > 80;
    }

    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || !offering(getEnemyState()) || !wellPlaced(player)) return false;
        letGo();
        return true;
    }

    private void letGo() {
        enter(EnemyState.YANKED);
        playEnemySound(SoundEvents.CHAIN_BREAK, 1.8f, 0.6f);
        playEnemySound(SoundEvents.ANVIL_LAND, 0.8f, 1.5f);
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> letGo();
            default -> {}
        }
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "steam";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("steam", "luggage", "whistle");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case STEAM -> STEAM_TELEGRAPH;
            case LUGGAGE -> LUGGAGE_TELEGRAPH;
            case WHISTLE -> WHISTLE_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.STEAM ? TelegraphShape.FAN : TelegraphShape.NONE;
    }

    @Override
    public float telegraphHalfWidth() {
        return STEAM_HALF_ANGLE;
    }
}
