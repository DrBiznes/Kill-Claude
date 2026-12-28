package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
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
 * The Siphon, boss of The Pump House (docs/layers/cache/README.md §7b).
 *
 * <p>Opens by feeding it a barrel while it breathes in: when inhaling it pulls players and loose
 * barrels toward its hose. Knocking a barrel into the hose clogs it and opens its drain box for 6 s.
 * In round 3 it spits the first barrel back out, requiring a second.
 */
public class SiphonEntity extends BossEntity implements KitTargeting.WeakSpot {
    public static final double HP_PER_ROUND = 140;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 50;
    private static final float INHALE_DAMAGE = 3.0f;
    private static final float JET_DAMAGE = 3.0f;
    private static final float PUDDLE_DAMAGE = 2.4f;

    private enum Attack {
        INHALE(24),  // 1.2 s
        JET(18),     // 0.9 s
        PUDDLES(20); // 1.0 s

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }
    }

    /** The top basin it fights in, in world coordinates. */
    public interface Arena {
        Vec3 centre();
        double radius();
    }

    private @Nullable Arena arena;
    private @Nullable Attack current;
    private int attackIn = 40;
    private int barrelsFed;
    private float rimAngle;
    private float jetYaw;

    public SiphonEntity(EntityType<? extends SiphonEntity> type, Level level) {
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
                @Override public double radius() { return 11; }
            };
        }
        return arena;
    }

    /** Called when a barrel is fed into the Siphon's hose (or a player shoves one during inhale). */
    public void feedBarrel() {
        if (getEnemyState() != EnemyState.ATTACK || current != Attack.INHALE) return;
        barrelsFed++;
        int need = round() >= 3 ? 2 : 1;
        if (barrelsFed >= need) {
            forceDown();
        } else {
            // Round 3: spits the first barrel back out.
            playEnemySound(SoundEvents.GENERIC_SPLASH, 1.4f, 0.7f);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, getX(), getY(0.5), getZ(), 20, 1.2, 0.6, 1.2, 0.2);
            }
        }
    }

    /** The mouth of its hose, stretched out in front of it while it inhales. */
    @Override
    public @Nullable Vec3 weakSpot(LivingEntity attacker) {
        return getEnemyState() == EnemyState.ATTACK && current == Attack.INHALE ? position().add(dirOfYaw(getYRot()).scale(2.8)).add(0, 1.9, 0) : null;
    }

    @Override
    public double weakSpotRadius() {
        return 1;
    }

    @Override
    protected boolean knockedOpen(DamageSource source) {
        // Hitting the hose directly during inhale also counts as shoving a floating barrel into it.
        if (getEnemyState() == EnemyState.ATTACK && current == Attack.INHALE) {
            feedBarrel();
            return true;
        }
        return false;
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                barrelsFed = 0;
                current = null;
                playEnemySound(SoundEvents.BELL_BLOCK, 1.5f, 0.65f);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    @Override
    protected void startRound(int round) {
        barrelsFed = 0;
        current = null;
        attackIn = ROUND_PAUSE;
        enter(EnemyState.MOVE);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        Arena a = arena();
        switch (state) {
            case IDLE, MOVE -> {
                if (round() >= 2) {
                    rimAngle += 0.03f;
                    double r = Math.max(4.0, a.radius() - 3.5);
                    Vec3 goal = new Vec3(a.centre().x + Math.cos(rimAngle) * r, a.centre().y, a.centre().z + Math.sin(rimAngle) * r);
                    moveToward(goal, 0.25);
                } else {
                    moveToward(a.centre(), 0.2);
                }
                faceNearestPlayer();
                if (--attackIn <= 0) chooseAttack();
            }
            case TELEGRAPH -> {
                if (current == null) {
                    enter(EnemyState.MOVE);
                    return;
                }
                faceNearestPlayer();
                if (level() instanceof ServerLevel sl && ticks % 3 == 0) {
                    if (current == Attack.INHALE) {
                        for (int i = 0; i < 10; i++) {
                            double ang = i * Math.PI * 2 / 10.0 + ticks * 0.15;
                            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX() + Math.cos(ang) * 5.0, getY(0.5), getZ() + Math.sin(ang) * 5.0, 1, 0, 0, 0, 0);
                        }
                    } else if (current == Attack.JET) {
                        double rad = Math.toRadians(jetYaw + 90);
                        for (int i = 2; i <= 10; i += 2) {
                            sl.sendParticles(ParticleTypes.SPLASH, getX() + Math.cos(rad) * i, a.centre().y + 0.3, getZ() + Math.sin(rad) * i, 3, 0.2, 0.1, 0.2, 0);
                        }
                    } else {
                        sl.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY(1.2), getZ(), 8, 1.0, 0.4, 1.0, 0.1);
                    }
                }
                if (ticks >= current.telegraph) {
                    enter(EnemyState.ATTACK);
                    triggerAction("attack_" + attackName());
                }
            }
            case ATTACK -> {
                if (current == Attack.INHALE) {
                    pullPlayers(ticks);
                    if (ticks >= 44) {
                        attackIn = 42;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.JET) {
                    if (ticks % 4 == 1 && ticks <= 21) fireJet(ticks);
                    if (ticks >= 24) {
                        attackIn = 36;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.PUDDLES) {
                    if (ticks == 1) firePuddles();
                    if (ticks >= 12) {
                        attackIn = 36;
                        enter(EnemyState.RECOVER);
                    }
                } else {
                    enter(EnemyState.MOVE);
                }
            }
            case RECOVER -> {
                if (ticks >= 18) enter(EnemyState.MOVE);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) {
                    barrelsFed = 0;
                    attackIn = 35;
                    enter(EnemyState.MOVE);
                }
            }
            default -> {}
        }
    }

    private void chooseAttack() {
        int roll = random.nextInt(10);
        if (roll < 4) {
            current = Attack.INHALE;
            playEnemySound(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 1.3f, 0.8f);
        } else if (roll < 7) {
            current = Attack.JET;
            jetYaw = getYRot() - 30.0f;
            playEnemySound(SoundEvents.WATER_AMBIENT, 1.2f, 1.3f);
        } else {
            current = Attack.PUDDLES;
            playEnemySound(SoundEvents.GENERIC_SPLASH, 1.2f, 1.0f);
        }
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attackName());
    }

    private void pullPlayers(int ticks) {
        if (!(level() instanceof ServerLevel sl)) return;
        for (Player p : sl.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            Vec3 toBoss = position().subtract(p.position());
            double dist = toBoss.horizontalDistance();
            if (dist > 14.0) continue;
            if (dist > 1.8) {
                Vec3 pull = new Vec3(toBoss.x / dist * 0.14, 0, toBoss.z / dist * 0.14);
                p.setDeltaMovement(p.getDeltaMovement().add(pull));
                p.hurtMarked = true;
            } else if (ticks % 12 == 0) {
                Combat.api().damage(DamageEvent.of(this, p, KcIds.id("siphon_inhale"), DamageEvent.Kind.MELEE, INHALE_DAMAGE));
            }
        }
        if (ticks % 4 == 0) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.6), getZ(), 6, 2.5, 0.4, 2.5, 0.05);
        }
    }

    private void fireJet(int ticks) {
        if (!(level() instanceof ServerLevel sl)) return;
        float sweepYaw = jetYaw + (ticks / 4.0f) * 15.0f;
        double rad = Math.toRadians(sweepYaw + 90);
        Vec3 dir = new Vec3(Math.cos(rad), 0, Math.sin(rad)).normalize();
        EnemyProjectiles.spawn(sl, this, position().add(0, 0.4, 0), dir, 10.0,
                ProjectileColor.BLUE, JET_DAMAGE, KcIds.id("siphon_jet"), 50, true);
    }

    private void firePuddles() {
        if (!(level() instanceof ServerLevel sl)) return;
        Player target = nearestPlayer();
        double baseAng = target != null ? Math.atan2(target.getZ() - getZ(), target.getX() - getX()) : 0;
        for (int i = 0; i < 4; i++) {
            double ang = baseAng + (i - 1.5) * 0.45;
            Vec3 dir = new Vec3(Math.cos(ang), 0.1, Math.sin(ang)).normalize();
            EnemyProjectiles.spawn(sl, this, position().add(0, 1.4, 0), dir, 8.5,
                    ProjectileColor.ORANGE, PUDDLE_DAMAGE, KcIds.id("siphon_puddle"), 60, false);
        }
    }

    @Override
    protected String attackName() {
        return current != null ? current.name().toLowerCase(java.util.Locale.ROOT) : "inhale";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("inhale", "jet", "puddles");
    }

    @Override
    public int telegraphDuration() {
        return current != null ? current.telegraph : 20;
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
