package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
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
import org.joml.Vector3f;

/**
 * The Boiler, Thaw's boss (docs/layers/cold_storage/README.md §4d):
 * a round-bellied stove on four short legs with a gray cooling jacket bolted tight.
 *
 * <ul>
 *   <li>Opens when frozen in the central pool: flipping the lever to FROZEN while it wades in the
 *       water freezes its feet, bursts its jacket with steam, and stuns it for 6 s (120 ticks).</li>
 *   <li>Attacks: Embers (3 lobbed coal circles, 3 dmg), Steam (7-block cone, 3 dmg),
 *       Stomp (jumpable floor ring, 2.4 dmg; cracks ice for 4 s).</li>
 *   <li>Round 1: wades straight through the pool toward you.</li>
 *   <li>Round 2: two levers; its steam heats one lever for 5 s at a time.</li>
 *   <li>Round 3: thaws the pool itself, then wades in — freeze it before it crosses.</li>
 * </ul>
 */
public class BoilerEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 135;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 40;
    private static final double WALK_SPEED = 0.14;
    private static final double KEEP_AWAY = 2.6;

    private static final float EMBER_DAMAGE = 3.0f;
    private static final float STEAM_DAMAGE = 3.0f;
    private static final float STOMP_DAMAGE = 2.4f;
    private static final float EMBER_RADIUS = 2.2f;
    private static final float STEAM_LENGTH = 7.5f;
    private static final float STEAM_HALF_ANGLE = 32.0f;
    private static final float STOMP_RADIUS = 9.0f;

    enum Attack {
        EMBERS("embers", 20), // 1.0 s
        STEAM("steam", 16),   // 0.8 s
        STOMP("stomp", 20);   // 1.0 s

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What The Boiler needs from Thaw's boiler room (world coordinates). */
    public interface Arena {
        Vec3 centre();

        double poolRadius();

        double roomRadius();

        boolean isFrozen();

        void setFrozen(boolean frozen);

        /** Heats lever {@code index} (0 or 1) for {@code ticks} so players must use the cool one. */
        void heatLever(int index, int ticks);

        /** Cracks a temporary hole in the ice under the boss for 4 s. */
        void crackIce(Vec3 at, int ticks);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK =
            SynchedEntityData.defineId(BoilerEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_EMBER_A =
            SynchedEntityData.defineId(BoilerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_EMBER_B =
            SynchedEntityData.defineId(BoilerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_EMBER_C =
            SynchedEntityData.defineId(BoilerEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private int attackIn = 45;
    private int restFor;
    private int actions;
    private boolean wasFrozen;
    private int autoThawCooldown;
    private boolean standalone;

    public BoilerEntity(EntityType<? extends BoilerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.standalone = false;
        this.wasFrozen = arena.isFrozen();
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
                public double poolRadius() {
                    return 8.0;
                }

                @Override
                public double roomRadius() {
                    return 16.0;
                }

                @Override
                public boolean isFrozen() {
                    return false;
                }

                @Override
                public void setFrozen(boolean frozen) {}

                @Override
                public void heatLever(int index, int ticks) {}

                @Override
                public void crackIce(Vec3 at, int ticks) {}
            };
        }
        return arena;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_EMBER_A, new Vector3f());
        builder.define(DATA_EMBER_B, new Vector3f());
        builder.define(DATA_EMBER_C, new Vector3f());
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        autoThawCooldown = 80;
        // Start each round thawed so the pool is ready for wading and freezing.
        arena().setFrozen(false);
        wasFrozen = false;
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        enter(EnemyState.STUNNED);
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
        return i < all.length ? all[i] : Attack.STOMP;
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
        return List.of("embers", "steam", "stomp");
    }

    private boolean inPool() {
        Vec3 c = arena().centre();
        return Math.hypot(getX() - c.x, getZ() - c.z) <= arena().poolRadius() + 0.5;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        Arena room = arena();
        if (isFreed()) return;

        boolean frozen = room.isFrozen();
        if (getEnemyState() != EnemyState.SPAWNING && getEnemyState() != EnemyState.STUNNED && getEnemyState() != EnemyState.BREAKING) {
            // Transition from thawed -> frozen while wading in the central pool freezes its feet!
            if (frozen && !wasFrozen && inPool()) {
                playEnemySound(SoundEvents.GLASS_BREAK, 1.5f, 0.8f);
                playEnemySound(SoundEvents.FIRE_EXTINGUISH, 1.6f, 0.7f);
                server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.4, getZ(), 45, 1.2, 0.9, 1.2, 0.08);
                enter(EnemyState.STUNNED);
            }
            // Round 3: blows on the lever to thaw the pool itself, then wades in.
            if (round() == ROUNDS && frozen && --autoThawCooldown <= 0) {
                room.setFrozen(false);
                autoThawCooldown = 120;
                playEnemySound(SoundEvents.FIRE_EXTINGUISH, 1.2f, 1.1f);
                server.sendParticles(ParticleTypes.CLOUD, room.centre().x, room.centre().y + 1.5, room.centre().z, 25, 4.0, 0.6, 4.0, 0.04);
            }
        }
        wasFrozen = room.isFrozen();
        setPos(getX(), room.centre().y, getZ());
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
                walk(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case EMBERS -> {
                        if (ticks == 2) doEmbers();
                        if (ticks >= 14) rest(20);
                    }
                    case STEAM -> {
                        if (ticks == 2) doSteam();
                        if (ticks >= 12) rest(18);
                    }
                    case STOMP -> {
                        if (ticks == 2) doStomp();
                        if (ticks >= 14) {
                            if (standalone) enter(EnemyState.STUNNED);
                            else rest(22);
                        }
                    }
                }
            }
            case RECOVER -> {
                walk(target);
                if (ticks >= restFor) next(new int[] {50, 40, 32}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                // Breaks free of the ice by itself.
                arena().setFrozen(false);
                wasFrozen = false;
                playEnemySound(SoundEvents.GLASS_BREAK, 1.2f, 1.1f);
                next(35);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void walk(@Nullable Player player) {
        if (player == null) return;
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double dist = to.length();
        if (dist < 0.05) return;
        turnTo(yawOf(to.x, to.z), 7);
        if (dist <= KEEP_AWAY) return;
        double speed = inPool() && !arena().isFrozen() ? WALK_SPEED * 0.72 : WALK_SPEED;
        Vec3 next = position().add(to.scale(Math.min(speed, dist - KEEP_AWAY) / dist));
        Vec3 c = arena().centre();
        double out = Math.hypot(next.x - c.x, next.z - c.z);
        double lim = arena().roomRadius() - 2.0;
        if (out > lim) {
            next = new Vec3(c.x + (next.x - c.x) / out * lim, c.y, c.z + (next.z - c.z) / out * lim);
        }
        setPos(next.x, c.y, next.z);
    }

    private Attack choose(Player player) {
        actions++;
        double dist = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (dist < 6.5) return actions % 2 == 0 ? Attack.STEAM : Attack.STOMP;
        return actions % 3 == 0 ? Attack.STOMP : Attack.EMBERS;
    }

    private void begin(Attack attack, Player player) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = player.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        if (attack == Attack.EMBERS) {
            Vec3 p = player.position();
            float y = (float) arena().centre().y;
            entityData.set(DATA_EMBER_A, new Vector3f((float) p.x, y, (float) p.z));
            entityData.set(DATA_EMBER_B, new Vector3f((float) (p.x + 3.2), y, (float) (p.z - 2.4)));
            entityData.set(DATA_EMBER_C, new Vector3f((float) (p.x - 3.2), y, (float) (p.z + 2.4)));
        }
        float len = switch (attack) {
            case EMBERS -> 14.0f;
            case STEAM -> STEAM_LENGTH;
            case STOMP -> STOMP_RADIUS;
        };
        lockTelegraph(yaw, len, arena().centre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case EMBERS -> KcSounds.WARN_THROW;
            case STEAM -> KcSounds.WARN_BLAST;
            case STOMP -> KcSounds.WARN_SLAM;
        }).value(), 1.5f, 1f);
    }

    private void doEmbers() {
        List<Vector3f> spots = List.of(entityData.get(DATA_EMBER_A), entityData.get(DATA_EMBER_B), entityData.get(DATA_EMBER_C));
        for (Vector3f spot : spots) {
            for (Player player : level().players()) {
                if (!isValidTarget(player)) continue;
                if (Math.hypot(player.getX() - spot.x, player.getZ() - spot.z) <= EMBER_RADIUS + 0.3
                        && Math.abs(player.getY() - spot.y) <= 2.5) {
                    Combat.api().damage(DamageEvent.of(this, player, KcIds.id("boiler_embers"), DamageEvent.Kind.MELEE, EMBER_DAMAGE)
                            .knockback(new Vec3(0, 0.3, 0)));
                }
            }
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.FLAME, spot.x, spot.y + 0.5, spot.z, 24, 0.8, 0.4, 0.8, 0.06);
            }
        }
        playEnemySound(SoundEvents.FIRECHARGE_USE, 1.4f, 0.8f);
    }

    private void doSteam() {
        Vec3 forward = dirOfYaw(aimYaw());
        double cosLim = Math.cos(Math.toRadians(STEAM_HALF_ANGLE));
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 rel = player.position().subtract(position()).multiply(1, 0, 1);
            double dist = rel.length();
            if (dist <= STEAM_LENGTH && dist > 0.1 && rel.scale(1.0 / dist).dot(forward) >= cosLim
                    && Math.abs(player.getY() - getY()) <= 2.5) {
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("boiler_steam"), DamageEvent.Kind.MELEE, STEAM_DAMAGE)
                        .knockback(forward.scale(0.6).add(0, 0.25, 0)));
            }
        }
        if (round() >= 2) {
            arena().heatLever(actions % 2, 100); // 5 s
        }
        playEnemySound(SoundEvents.FIRE_EXTINGUISH, 1.5f, 0.75f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, getX() + forward.x * 3.5, getY() + 1.2, getZ() + forward.z * 3.5,
                    36, 1.8, 0.6, 1.8, 0.08);
        }
    }

    private void doStomp() {
        double floorY = arena().centre().y;
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            double d = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
            // Jumpable floor ring (height <= 0.65 above floor).
            if (d <= STOMP_RADIUS && player.getY() <= floorY + 0.65) {
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("boiler_stomp"), DamageEvent.Kind.MELEE, STOMP_DAMAGE)
                        .knockback(new Vec3(0, 0.45, 0)));
            }
        }
        if (arena().isFrozen()) {
            arena().crackIce(position(), 80); // 4 s
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 1.3f, 0.6f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), floorY + 0.3, getZ(), 40, 3.5, 0.2, 3.5, 0.06);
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
            case EMBERS -> {
                List<Mark> out = new ArrayList<>(3);
                for (Vector3f s : List.of(entityData.get(DATA_EMBER_A), entityData.get(DATA_EMBER_B), entityData.get(DATA_EMBER_C))) {
                    out.add(Mark.disc(new Vec3(s.x, y, s.z), EMBER_RADIUS, progress, flash, 0));
                }
                yield out;
            }
            case STEAM -> List.of(Mark.fan(here, aimYaw(), STEAM_LENGTH, STEAM_HALF_ANGLE, progress, flash));
            case STOMP -> List.of(Mark.disc(here, STOMP_RADIUS, progress, flash, 0));
        };
    }
}
