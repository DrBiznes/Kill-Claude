package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Magpie, boss of Finders Keepers (docs/layers/cache/README.md §7c).
 *
 * <p>Opens by greed: it dives and picks up shiny golden things lying in the vault. With two held
 * it flies low and slow; with three it cannot take off and opens for 6 seconds. Hitting it while
 * shut makes it drop one piece.
 */
public class MagpieEntity extends BossEntity {
    public static final double HP_PER_ROUND = 135;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 50;
    private static final float DIVE_DAMAGE = 4.0f;
    private static final float FEATHER_DAMAGE = 2.4f;
    private static final float CLATTER_DAMAGE = 4.0f;

    private enum Attack {
        DIVE(18),       // 0.9 s
        FEATHERS(16),   // 0.8 s
        CLATTER(20);    // 1.0 s

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }
    }

    /** The vault floor it fights over, in world coordinates. */
    public interface Arena {
        Vec3 centre();
        double radius();
        /** Spawns or refreshes golden things for the round. */
        void stockGold(int round);
        /** Picks up a golden thing near {@code at} if one lies there; returns true if collected. */
        boolean grabGoldNear(Vec3 at, double range);
        /** Drops one golden thing back onto the floor at {@code at}. */
        void dropGoldAt(Vec3 at);
        /** Spawns 1-2 Evictor thieves in round 2+. */
        void sendThieves();
    }

    /** How many golden things it holds, for the picture of it. */
    private static final EntityDataAccessor<Byte> DATA_HELD = SynchedEntityData.defineId(MagpieEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private @Nullable Attack current;
    private Vec3 diveTarget = Vec3.ZERO;
    private int attackIn = 35;
    private int held;
    private int thiefTimer = 160;
    private float orbitAngle;

    public MagpieEntity(EntityType<? extends MagpieEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override public Vec3 centre() { return here; }
                @Override public double radius() { return 16; }
                @Override public void stockGold(int round) {}
                @Override public boolean grabGoldNear(Vec3 at, double range) { return false; }
                @Override public void dropGoldAt(Vec3 at) {}
                @Override public void sendThieves() {}
            };
        }
        return arena;
    }

    public int heldGold() {
        return held;
    }

    /** What lies in its cage. All three while it is open: that is what keeps it on the floor. */
    public int shownGold() {
        return switch (getEnemyState()) {
            case STUNNED -> 3;
            case FREED -> 0;
            default -> entityData.get(DATA_HELD);
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HELD, (byte) 0);
    }

    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (held > 0) {
            held--;
            arena().dropGoldAt(new Vec3(getX(), arena().centre().y + 0.5, getZ()));
            playEnemySound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f, 0.75f);
        }
        return false;
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                held = 0;
                current = null;
                playEnemySound(SoundEvents.BELL_BLOCK, 1.5f, 0.7f);
                setPos(getX(), arena().centre().y, getZ());
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    @Override
    protected void startRound(int round) {
        held = 0;
        current = null;
        attackIn = ROUND_PAUSE;
        thiefTimer = 120;
        arena().stockGold(round);
        enter(EnemyState.MOVE);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        Arena a = arena();
        entityData.set(DATA_HELD, (byte) held);
        if (round() == 2 && --thiefTimer <= 0) {
            thiefTimer = 260;
            a.sendThieves();
        }
        // Show held gold visually as warm gold sparks orbiting the boss.
        if (held > 0 && tickCount % 6 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WAX_ON, getX(), getY(0.7), getZ(), held * 3, 0.7, 0.4, 0.7, 0.02);
        }

        switch (state) {
            case IDLE, MOVE -> {
                double hoverH = held >= 2 ? 1.8 : 4.0;
                double speed = held >= 2 ? 0.035 : 0.055;
                orbitAngle += (float) speed;
                double r = Math.min(10.0, a.radius() - 4.0);
                Vec3 goal = new Vec3(a.centre().x + Math.cos(orbitAngle) * r, a.centre().y + hoverH, a.centre().z + Math.sin(orbitAngle) * r);
                moveToward(goal, held >= 2 ? 0.22 : 0.36);
                faceNearestPlayer();
                if (--attackIn <= 0) chooseAttack();
            }
            case TELEGRAPH -> {
                if (current == null) {
                    enter(EnemyState.MOVE);
                    return;
                }
                if (level() instanceof ServerLevel sl && ticks % 3 == 0) {
                    if (current == Attack.DIVE) {
                        Vec3 from = position();
                        for (int i = 1; i <= 6; i++) {
                            Vec3 p = from.lerp(diveTarget, i / 6.0);
                            sl.sendParticles(ParticleTypes.CRIT, p.x, a.centre().y + 0.3, p.z, 2, 0.2, 0.1, 0.2, 0);
                        }
                    } else if (current == Attack.CLATTER) {
                        for (int i = 0; i < 12; i++) {
                            double ang = i * Math.PI * 2 / 12;
                            sl.sendParticles(ParticleTypes.FLAME, diveTarget.x + Math.cos(ang) * 3.5, a.centre().y + 0.2, diveTarget.z + Math.sin(ang) * 3.5, 1, 0, 0, 0, 0);
                        }
                    } else {
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5), getZ(), 6, 1.0, 0.5, 1.0, 0.05);
                    }
                }
                if (ticks >= current.telegraph) {
                    enter(EnemyState.ATTACK);
                    triggerAction("attack_" + attackName());
                }
            }
            case ATTACK -> {
                if (current == Attack.DIVE) {
                    moveToward(diveTarget, 0.95);
                    if (position().distanceToSqr(diveTarget) < 2.25 || ticks >= 24) {
                        hurtPlayersNear(diveTarget, 3.0, DIVE_DAMAGE, "magpie_dive");
                        if (a.grabGoldNear(diveTarget, 4.0)) {
                            held++;
                            playEnemySound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f, 0.8f + 0.2f * held);
                            if (held >= 3) {
                                forceDown();
                                return;
                            }
                        }
                        attackIn = 35;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.FEATHERS) {
                    if (ticks == 1) fireFeathers();
                    if (ticks >= 10) {
                        attackIn = 40;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.CLATTER) {
                    if (ticks == 1) {
                        hurtPlayersNear(diveTarget, 3.8, CLATTER_DAMAGE, "magpie_clatter");
                        if (held > 0) {
                            held--;
                            a.dropGoldAt(diveTarget);
                        }
                        playEnemySound(SoundEvents.ANVIL_LAND, 1.0f, 1.2f);
                    }
                    if (ticks >= 12) {
                        attackIn = 38;
                        enter(EnemyState.RECOVER);
                    }
                } else {
                    enter(EnemyState.MOVE);
                }
            }
            case RECOVER -> {
                if (ticks >= 16) enter(EnemyState.MOVE);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) {
                    held = 0;
                    attackIn = 30;
                    enter(EnemyState.MOVE);
                }
            }
            default -> {}
        }
    }

    private void chooseAttack() {
        Player target = nearestPlayer();
        Arena a = arena();
        int roll = random.nextInt(10);
        if (held > 0 && roll < 3) {
            current = Attack.CLATTER;
            diveTarget = target != null ? new Vec3(target.getX(), a.centre().y + 0.5, target.getZ()) : a.centre();
        } else if (roll < 7) {
            current = Attack.DIVE;
            if (target != null) {
                Vec3 t = new Vec3(target.getX(), a.centre().y + 0.6, target.getZ());
                Vec3 rel = t.subtract(a.centre());
                double dist = Math.hypot(rel.x, rel.z);
                if (dist > a.radius() - 3) {
                    t = a.centre().add(rel.x / dist * (a.radius() - 3), 0.6, rel.z / dist * (a.radius() - 3));
                }
                diveTarget = t;
            } else {
                diveTarget = a.centre().add(0, 0.6, 0);
            }
        } else {
            current = Attack.FEATHERS;
        }
        playEnemySound(SoundEvents.PARROT_IMITATE_PHANTOM, 1.1f, 0.9f);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attackName());
    }

    @Override
    protected String attackName() {
        return current != null ? current.name().toLowerCase(java.util.Locale.ROOT) : "dive";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("dive", "feathers", "clatter");
    }

    @Override
    public int telegraphDuration() {
        return current != null ? current.telegraph : 18;
    }

    private void fireFeathers() {
        if (!(level() instanceof ServerLevel sl)) return;
        playEnemySound(SoundEvents.SNOWBALL_THROW, 1.2f, 0.7f);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI * 2 / 8.0 + orbitAngle;
            Vec3 dir = new Vec3(Math.cos(ang), -0.05, Math.sin(ang)).normalize();
            EnemyProjectiles.spawn(sl, this, position().add(0, 1.0, 0), dir, 8.0,
                    ProjectileColor.ORANGE, FEATHER_DAMAGE, KcIds.id("magpie_feather"), 70, false);
        }
    }

    private void hurtPlayersNear(Vec3 at, double range, float dmg, String id) {
        if (!(level() instanceof ServerLevel sl)) return;
        double r2 = range * range;
        for (Player p : sl.players()) {
            if (p.isSpectator() || p.isCreative() || p.position().distanceToSqr(at) > r2) continue;
            Combat.api().damage(DamageEvent.of(this, p, KcIds.id(id), DamageEvent.Kind.MELEE, dmg));
        }
    }

    private void moveToward(Vec3 goal, double maxStep) {
        Vec3 diff = goal.subtract(position());
        double d = diff.length();
        Vec3 next = d <= maxStep ? goal : position().add(diff.scale(maxStep / d));
        setPos(next.x, next.y, next.z);
    }

    private @Nullable Player nearestPlayer() {
        List<? extends Player> players = level().players();
        Player best = null;
        double bestD = Double.MAX_VALUE;
        for (Player p : players) {
            if (p.isSpectator() || p.isCreative()) continue;
            double d = p.distanceToSqr(this);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    private void faceNearestPlayer() {
        Player p = nearestPlayer();
        if (p == null) return;
        float yaw = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * (180.0 / Math.PI)) - 90.0f;
        setYRot(yaw);
        yHeadRot = yaw;
        yBodyRot = yaw;
    }
}
