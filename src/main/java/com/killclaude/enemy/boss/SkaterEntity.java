package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Skater, The Snow Globe's boss (docs/layers/cold_storage/README.md §4a):
 * a music-box dancer on one skate with a heavy gray stability block bolted around its other foot.
 *
 * <ul>
 *   <li>Invulnerable while upright. Opens when the Snow Globe is shaken while it is in mid-jump,
 *       flipping it upside down (skate up) for 6 s (120 ticks). The key works at once, so the jump is the window.</li>
 *   <li>Attacks: Figure Eight (two loops, 3 dmg), Ice Spray (fan of 6 shots, 2.4 dmg),
 *       Big Jump (1.5 s telegraph, airborne for 32 ticks, lands as 4 dmg slam if unshaken).</li>
 *   <li>Round 1: one jump at a time on a flat pond.</li>
 *   <li>Round 2: jumps further off the snow drifts.</li>
 *   <li>Round 3: low hop first, then the real Big Jump to shake. The hop can't be caught.</li>
 * </ul>
 */
public class SkaterEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 135;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 40;
    private static final int AIR_TICKS = 32;
    /** So long before take-off a turn of the key still counts, in the rounds without a fib. */
    private static final int EARLY_TICKS = 10;
    private static final double SKATE_SPEED = 0.24;

    private static final float FIGURE_EIGHT_DAMAGE = 3.0f;
    private static final float SPRAY_DAMAGE = 2.4f;
    private static final float SLAM_DAMAGE = 4.0f;
    private static final float SLAM_RADIUS = 5.0f;

    enum Attack {
        FIGURE_EIGHT("eight", 20), // 1.0 s
        ICE_SPRAY("spray", 14),    // 0.7 s
        BIG_JUMP("jump", 30);      // 1.5 s

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What The Skater needs from The Snow Globe's pond (world coordinates). */
    public interface Arena {
        Vec3 centre();

        double radius();

        /** Where The Skater is in her jump, each time that changes. */
        default void cue(Cue cue) {}
    }

    /** What the shake key has to know about her. */
    public enum Cue {
        /** On the ice, not about to jump. */
        WAITING,
        /** Crouching for the big jump. */
        WINDING,
        /** The little hop of round 3, which a shake doesn't catch. */
        FIB,
        /** In the air: shake now. */
        UP,
        /** Upside down, and open. */
        DOWN,
        GONE
    }

    private Cue cue = Cue.WAITING;

    private static final EntityDataAccessor<Byte> DATA_ATTACK =
            SynchedEntityData.defineId(SkaterEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int attackIn = 45;
    private int restFor;
    private int actions;
    private boolean airborne;
    private boolean feintHopDone;
    private Vec3 jumpStart = Vec3.ZERO;
    private Vec3 skateFrom = Vec3.ZERO;
    private Vec3 jumpLand = Vec3.ZERO;
    private boolean standalone;

    public SkaterEntity(EntityType<? extends SkaterEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.standalone = false;
    }

    private Arena arena() {
        if (arena == null) {
            standalone = true;
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 16.0;
                }
            };
        }
        return arena;
    }

    public Cue cue() {
        return cue;
    }

    /** Crouched and nearly off the ice: a turn of the key now is held until she is up. Never with a fib in the way. */
    public boolean aboutToJump() {
        return cue == Cue.WINDING && round() < ROUNDS && getEnemyState() == EnemyState.TELEGRAPH && stateTicks >= telegraphDuration() - EARLY_TICKS;
    }

    private void cue(Cue now) {
        if (cue == now) return;
        cue = now;
        // Outlined for as long as a shake catches her.
        setGlowingTag(now == Cue.UP);
        arena().cue(now);
    }

    /** Called by the Snow Globe shake key when the globe is shaken. Knocks The Skater upside down if airborne! */
    public boolean onGlobeShaken() {
        if (cue != Cue.UP || isFreed() || getEnemyState() == EnemyState.STUNNED) return false;
        airborne = false;
        setPos(getX(), arena().centre().y, getZ());
        playEnemySound(SoundEvents.ANVIL_LAND, 1.5f, 1.15f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 50, 1.2, 0.8, 1.2, 0.12);
        }
        enter(EnemyState.STUNNED);
        cue(Cue.DOWN);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        airborne = false;
        feintHopDone = false;
        cue(Cue.WAITING);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        airborne = false;
        enter(EnemyState.STUNNED);
        cue(Cue.DOWN);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private Attack attackKind() {
        int i = entityData.get(DATA_ATTACK) & 0xFF;
        Attack[] all = Attack.values();
        return i < all.length ? all[i] : Attack.BIG_JUMP;
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    protected String attackName() {
        return attackKind().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("eight", "spray", "jump", "hop");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        Arena room = arena();
        if (isFreed()) {
            airborne = false;
            cue(Cue.GONE);
            return;
        }
        if (!airborne) {
            setPos(getX(), room.centre().y, getZ());
        }
        lockTelegraph(aimYaw(), telegraphLength(), room.centre().y);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                skateOrbit(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.BIG_JUMP && ticks % 6 == 0) {
                    playEnemySound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 0.8f + ticks * 0.03f);
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + (attackKind() == Attack.BIG_JUMP && !feintHopDone ? "hop" : attackKind().anim));
                skateFrom = position();
                if (attackKind() == Attack.BIG_JUMP) {
                    airborne = true;
                    cue(feintHopDone ? Cue.UP : Cue.FIB);
                    jumpStart = position();
                    Vec3 aim = target != null ? target.position() : arena().centre();
                    Vec3 c = arena().centre();
                    double maxR = arena().radius() - 3.0;
                    double dx = aim.x - c.x, dz = aim.z - c.z;
                    double dist = Math.hypot(dx, dz);
                    if (dist > maxR && dist > 0.1) {
                        dx = dx / dist * maxR;
                        dz = dz / dist * maxR;
                    }
                    jumpLand = new Vec3(c.x + dx, c.y, c.z + dz);
                }
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case FIGURE_EIGHT -> tickFigureEight(ticks);
                    case ICE_SPRAY -> {
                        if (ticks == 2) doIceSpray();
                        if (ticks >= 12) rest(18);
                    }
                    case BIG_JUMP -> tickBigJump(ticks);
                }
            }
            case RECOVER -> {
                skateOrbit(target);
                if (ticks >= restFor) next(new int[] {45, 36, 28}[round() - 1]);
            }
            case STUNNED -> {
                airborne = false;
                if (ticks < STUN_TICKS) return;
                cue(Cue.WAITING);
                next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void skateOrbit(@Nullable Player player) {
        if (player == null) return;
        Vec3 c = arena().centre();
        double angle = tickCount * 0.045;
        double orbitR = Math.min(9.0, arena().radius() - 4.0);
        Vec3 goal = new Vec3(c.x + Math.cos(angle) * orbitR, c.y, c.z + Math.sin(angle) * orbitR);
        Vec3 to = goal.subtract(position()).multiply(1, 0, 1);
        double d = to.length();
        if (d > 0.1) {
            setPos(getX() + to.x / d * Math.min(SKATE_SPEED, d), c.y, getZ() + to.z / d * Math.min(SKATE_SPEED, d));
            turnTo(yawOf(to.x, to.z), 10);
        }
    }

    private Attack choose(Player player) {
        actions++;
        // Every 3rd action is Big Jump (the opening window). In Round 3, do a quick feint hop before the real jump.
        if (actions % 3 == 0) return Attack.BIG_JUMP;
        return actions % 2 == 0 ? Attack.FIGURE_EIGHT : Attack.ICE_SPRAY;
    }

    private void begin(Attack attack, Player player) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = player.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        if (attack == Attack.BIG_JUMP) {
            feintHopDone = round() < ROUNDS;
            cue(Cue.WINDING);
        }
        float len = switch (attack) {
            case FIGURE_EIGHT -> 12.0f;
            case ICE_SPRAY -> 14.0f;
            case BIG_JUMP -> SLAM_RADIUS;
        };
        lockTelegraph(yaw, len, arena().centre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case FIGURE_EIGHT -> KcSounds.WARN_LINE;
            case ICE_SPRAY -> KcSounds.WARN_BLAST;
            case BIG_JUMP -> KcSounds.WARN_SLAM;
        }).value(), 1.5f, 1f);
    }

    private void tickFigureEight(int ticks) {
        Vec3 c = arena().centre();
        double t = ticks / 34.0 * Math.PI * 2.0;
        double rx = Math.min(9.0, arena().radius() - 4.0);
        double x = c.x + Math.sin(t) * rx;
        double z = c.z + Math.sin(t * 2.0) * (rx * 0.55);
        // It starts from wherever it was, so it glides onto the line, nose first all the way round.
        double on = Math.min(1.0, ticks / 8.0);
        x = skateFrom.x + (x - skateFrom.x) * on;
        z = skateFrom.z + (z - skateFrom.z) * on;
        double dx = x - getX(), dz = z - getZ();
        if (dx * dx + dz * dz > 1.0e-3) turnTo(yawOf(dx, dz), 30);
        setPos(x, c.y, z);
        if (ticks % 4 == 0) {
            for (Player player : level().players()) {
                if (!isValidTarget(player)) continue;
                if (Math.hypot(player.getX() - x, player.getZ() - z) <= 2.2 && Math.abs(player.getY() - c.y) <= 2.2) {
                    Combat.api().damage(DamageEvent.of(this, player, KcIds.id("skater_eight"), DamageEvent.Kind.MELEE, FIGURE_EIGHT_DAMAGE)
                            .knockback(new Vec3(0, 0.3, 0)));
                }
            }
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SNOWFLAKE, x, c.y + 0.3, z, 6, 0.3, 0.1, 0.3, 0.02);
            }
        }
        if (ticks >= 36) rest(18);
    }

    private void doIceSpray() {
        if (!(level() instanceof ServerLevel server)) return;
        float base = aimYaw();
        for (int i = 0; i < 6; i++) {
            float offset = -30f + i * 12f;
            Vec3 dir = dirOfYaw(base + offset);
            Vec3 from = new Vec3(getX() + dir.x * 1.2, getY() + 1.0, getZ() + dir.z * 1.2);
            EnemyProjectiles.spawn(server, this, from, dir, 15.0, ProjectileColor.ORANGE,
                    SPRAY_DAMAGE, KcIds.id("skater_spray"), 70, false);
        }
        playEnemySound(SoundEvents.SNOWBALL_THROW, 1.3f, 1.1f);
    }

    private void tickBigJump(int ticks) {
        // Round 3: quick low feint hop first (10 ticks), then the real high jump.
        if (!feintHopDone) {
            double u = Math.min(1.0, ticks / 10.0);
            double arcY = arena().centre().y + Math.sin(u * Math.PI) * 2.2;
            setPos(getX(), arcY, getZ());
            if (ticks >= 10) {
                feintHopDone = true;
                triggerAction("attack_jump");
                cue(Cue.UP);
                jumpStart = position();
                stateTicks = 0;
            }
            return;
        }
        double u = Math.min(1.0, ticks / (double) AIR_TICKS);
        double x = jumpStart.x + (jumpLand.x - jumpStart.x) * u;
        double z = jumpStart.z + (jumpLand.z - jumpStart.z) * u;
        double height = round() >= 2 ? 7.5 : 6.0;
        double y = arena().centre().y + Math.sin(u * Math.PI) * height;
        setPos(x, y, z);
        if (ticks < AIR_TICKS) return;

        // Landed unshaken -> slam!
        airborne = false;
        setPos(jumpLand.x, arena().centre().y, jumpLand.z);
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            if (Math.hypot(player.getX() - jumpLand.x, player.getZ() - jumpLand.z) <= SLAM_RADIUS
                    && Math.abs(player.getY() - arena().centre().y) <= 2.5) {
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("skater_slam"), DamageEvent.Kind.MELEE, SLAM_DAMAGE)
                        .knockback(new Vec3(0, 0.5, 0)));
            }
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 1.3f, 0.7f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, jumpLand.x, arena().centre().y + 0.4, jumpLand.z, 45, 2.5, 0.3, 2.5, 0.08);
        }
        if (standalone) {
            enter(EnemyState.STUNNED);
            cue(Cue.DOWN);
        } else {
            cue(Cue.WAITING);
            rest(24);
        }
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float ticks = clientTelegraphTicks(partialTick);
        float progress = telegraphProgress(partialTick);
        float y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), y, getZ());
        return switch (kind) {
            case FIGURE_EIGHT -> List.of(Mark.disc(here, 6.0f, progress, flash, 0));
            case ICE_SPRAY -> List.of(Mark.fan(here, aimYaw(), 14.0f, 34.0f, progress, flash));
            case BIG_JUMP -> List.of(Mark.disc(here, SLAM_RADIUS, progress, flash, 0));
        };
    }
}
