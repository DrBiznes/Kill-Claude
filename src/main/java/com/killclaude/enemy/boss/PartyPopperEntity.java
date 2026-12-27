package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTarget;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
 * The Party Popper, a boss of The Firework Shed (docs/BOSSES.md). Only a keg that bursts beside it opens it: one in round 1,
 * two close together in round 2, and in round 3 only the duds among its own shells are left to use.
 */
public class PartyPopperEntity extends BossEntity implements KegTarget {
    public static final double HP_PER_ROUND = 130;
    /** How long a first burst lasts in round 2. */
    public static final int CRACKED_TICKS = 160;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 60;
    private static final float STOMP_DAMAGE = 6f, RING_DAMAGE = 4f, SHELL_DAMAGE = 6f;
    private static final double STOMP_REACH = 4.6, STOMP_NEAR = 3.6;
    private static final float STOMP_HALF_ANGLE = 80;
    private static final int CONTACT = 3;
    /** From the shot to the ground: time to see the circle and leave it. */
    private static final int SHELL_FLIGHT = 28;
    private static final double SHELL_RADIUS = 2.3;
    /** Of the shells at each player in the last round. Never the one at their feet. */
    private static final int DUDS = 2;
    private static final double[] WALK = {0.11, 0.13, 0.15};
    private static final DustParticleOptions CIRCLE = new DustParticleOptions(new Vector3f(1f, 0.95f, 0.85f), 1.2f), DUD = new DustParticleOptions(new Vector3f(0.55f, 0.85f, 0.25f), 1.4f);

    private enum Attack {
        STOMP(14), RING(18), MORTAR(22);

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }

        String anim() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far from the middle it can go. */
        double radius();

        /** One of its shells did not go off: a keg now lies there. */
        void dud(Vec3 at);

        /** The room's own kegs stop coming back. */
        void noMoreKegs();
    }

    private record Shell(Vec3 at, int lands, boolean dud) {}

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(PartyPopperEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private final List<Shell> shells = new ArrayList<>();
    private int attackIn = 40;
    private int actions;
    private int crackedUntil;
    private @Nullable Attack last;

    public PartyPopperEntity(EntityType<? extends PartyPopperEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        if (round() == ROUNDS) arena.noMoreKegs();
    }

    /** Spawned without a room, it has a circle round it. */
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
                    return 10;
                }

                @Override
                public void dud(Vec3 at) {
                    if (level() instanceof ServerLevel server) KegEntity.drop(server, at);
                }

                @Override
                public void noMoreKegs() {}
            };
        }
        return arena;
    }


    /** Its lid is loose: in round 2, one more keg soon and it comes off. */
    public boolean isCracked() {
        return tickCount < crackedUntil;
    }

    @Override
    public boolean drawsKegs() {
        return true;
    }

    @Override
    public void onKeg(Vec3 at, @Nullable ServerPlayer by) {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                if (round() == 2 && !isCracked()) {
                    crackedUntil = tickCount + CRACKED_TICKS;
                    playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 1.6f, 1.3f);
                } else {
                    forceDown();
                }
            }
            default -> {}
        }
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                crackedUntil = 0;
                playEnemySound(SoundEvents.BELL_BLOCK, 1.6f, 0.6f);
                shove(0);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        last = null;
        actions = 0;
        crackedUntil = 0;
        if (round == ROUNDS) arena().noMoreKegs();
        next(ROUND_PAUSE);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        tickShells(server);
        if (isCracked() && tickCount % 4 == 0) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(1), getZ(), 2, 0.4, 0.1, 0.4, 0.02);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case MOVE -> {
                if (target == null) return;
                walk(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim());
            }
            case ATTACK -> {
                if (ticks == CONTACT) {
                    switch (attackKind()) {
                        case STOMP -> stomp();
                        case RING -> ring();
                        case MORTAR -> mortar();
                    }
                }
                if (ticks >= 12) next(attackKind() == Attack.MORTAR ? 34 : 18);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(20);
            }
            case IDLE -> {
                if (target != null) enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void walk(Player player) {
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length();
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 7);
        if (left < 2.6) return;
        Vec3 centre = arena().centre(), at = position().add(to.scale(Math.min(WALK[round() - 1], left - 2.5) / left)).subtract(centre);
        double keep = Math.min(1, arena().radius() / Math.max(Math.hypot(at.x, at.z), 0.01));
        setPos(centre.x + at.x * keep, centre.y, centre.z + at.z * keep);
    }

    private Attack choose(Player player) {
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (away < STOMP_NEAR && last != Attack.STOMP) return Attack.STOMP;
        // The last round needs its shells: they are the only kegs left.
        if (round() == ROUNDS) return last == Attack.MORTAR && actions % 3 == 2 ? Attack.RING : Attack.MORTAR;
        return last == Attack.MORTAR ? Attack.RING : Attack.MORTAR;
    }

    private void begin(Attack kind, Player player) {
        last = kind;
        actions++;
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        lockTelegraph(yaw, kind == Attack.STOMP ? (float) STOMP_REACH : 0, arena().centre().y);
        faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim());
        playEnemySound(switch (kind) {
            case STOMP -> SoundEvents.ARMOR_EQUIP_IRON.value();
            case RING -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case MORTAR -> SoundEvents.TNT_PRIMED;
        }, 1.4f, kind == Attack.MORTAR ? 0.7f : 1f);
    }

    private void stomp() {
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (away > STOMP_REACH || to.y > 2.6 || to.y < -2) continue;
            if (away > 1 && Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > STOMP_HALF_ANGLE) continue;
            Vec3 out = away < 0.01 ? dirOfYaw(aimYaw()) : new Vec3(to.x / away, 0, to.z / away);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("party_popper_stomp"), DamageEvent.Kind.MELEE, STOMP_DAMAGE).knockback(out.scale(0.9).add(0, 0.3, 0)));
        }
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
    }

    private void ring() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, 0.2, 0);
        for (Vec3 way : ProjectilePatterns.ring(12 + 3 * round(), getYRot())) {
            EnemyProjectiles.spawn(server, this, from.add(way.scale(1.3)), way, 7, ProjectileColor.BLUE, RING_DAMAGE, KcIds.id("party_popper_ring"), 50, true);
        }
        playEnemySound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, 1.2f);
    }

    /** One at every player's feet, and more beside them, each round another. In the last round two for each player are duds. */
    private void mortar() {
        List<Vec3> spots = new ArrayList<>();
        for (Player player : level().players()) {
            if (!isValidTarget(player) || player.distanceToSqr(this) > 60 * 60) continue;
            spots.add(player.position());
            // Spread round them, so that there is always a way out.
            double turn = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i <= round(); i++) {
                double a = turn + i * Math.PI * 2 / (round() + 1), r = 3.8 + random.nextDouble() * 2.2;
                spots.add(player.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            }
        }
        int each = round() + 2;
        Vec3 centre = arena().centre();
        for (int i = 0; i < spots.size(); i++) {
            Vec3 at = spots.get(i).subtract(centre);
            double keep = Math.min(1, arena().radius() / Math.max(Math.hypot(at.x, at.z), 0.01));
            shells.add(new Shell(new Vec3(centre.x + at.x * keep, centre.y, centre.z + at.z * keep), tickCount + SHELL_FLIGHT + i % each * 3, round() == ROUNDS && i % each >= each - DUDS));
        }
        playEnemySound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 2f, 0.6f);
    }

    private void tickShells(ServerLevel server) {
        if (shells.isEmpty()) return;
        if (isFreed() || getEnemyState() == EnemyState.BREAKING) {
            shells.clear();
            return;
        }
        for (Shell shell : List.copyOf(shells)) {
            int left = shell.lands - tickCount;
            Vec3 at = shell.at;
            DustParticleOptions dust = shell.dud ? DUD : CIRCLE;
            if (left % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10;
                    server.sendParticles(dust, at.x + Math.cos(a) * SHELL_RADIUS, at.y + 0.12, at.z + Math.sin(a) * SHELL_RADIUS, 1, 0, 0, 0, 0);
                }
            }
            // Down out of the dome in the last half second.
            if (left < 12) server.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + left * 0.9, at.z, 2, 0.05, 0.1, 0.05, 0.01);
            if (left > 0) continue;
            shells.remove(shell);
            if (shell.dud) {
                arena().dud(at);
                continue;
            }
            server.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.4, at.z, 24, 0.5, 0.2, 0.5, 0.14);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, getSoundSource(), 1.2f, 1.2f);
            for (Player player : server.players()) {
                Vec3 to = player.position().subtract(at);
                if (!isValidTarget(player) || Math.hypot(to.x, to.z) > SHELL_RADIUS || to.y > 2.5 || to.y < -1) continue;
                Vec3 out = new Vec3(to.x, 0, to.z);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.4);
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("party_popper_shell"), DamageEvent.Kind.AREA, SHELL_DAMAGE).knockback(out.add(0, 0.35, 0)));
            }
        }
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    /** For the robot's log. */
    public String attackShown() {
        return attackKind().anim();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "stomp";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("stomp", "ring", "mortar");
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
        return attackKind() == Attack.STOMP ? TelegraphShape.FAN : TelegraphShape.RING;
    }

    @Override
    public float telegraphHalfWidth() {
        return STOMP_HALF_ANGLE;
    }
}
