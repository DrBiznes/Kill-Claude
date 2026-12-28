package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Angler, boss of Sonar (docs/layers/cache/README.md §7d).
 *
 * <p>Opens when a player rings one of the basin hall's bells while its shutter is open during
 * {@link Attack#LOOK}. Its big eye takes the full flash of light and it drops to the floor for 6 s.
 */
public class AnglerEntity extends BossEntity {
    public static final double HP_PER_ROUND = 140;

    private static final int STUN_TICKS = 120; // 6 s
    private static final int ROUND_PAUSE = 50;
    private static final float LOOK_DAMAGE = 2.4f;
    private static final float SNAP_DAMAGE = 4.0f;
    private static final float BUBBLE_DAMAGE = 2.4f;

    private enum Attack {
        LOOK(24),    // 1.2 s hum climbs, shutter opens
        SNAP(20),    // 1.0 s white ring + click
        BUBBLES(16); // 0.8 s six bright slow bubbles

        final int telegraph;

        Attack(int telegraph) {
            this.telegraph = telegraph;
        }
    }

    public interface Arena {
        Vec3 centre();
        double radius();
    }

    private @Nullable Arena arena;
    private @Nullable Attack current;
    private Vec3 snapTarget = Vec3.ZERO;
    private int attackIn = 36;
    private float orbitAngle;

    public AnglerEntity(EntityType<? extends AnglerEntity> type, Level level) {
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
                @Override public double radius() { return 15; }
            };
        }
        return arena;
    }

    /** True while its shutter is open and a bell ring will blind and drop it. */
    public boolean shutterOpen() {
        return current == Attack.LOOK && (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK);
    }

    /** A bell near enough was rung. @return whether it got it in the eye */
    public boolean onBellRung() {
        if (shutterOpen()) {
            forceDown();
            return true;
        }
        // With the shutter down, the bell only shows where it is.
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.GLOW, getX(), getY(0.7), getZ(), 18, 1.0, 0.8, 1.0, 0.04);
        addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
        return false;
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                current = null;
                playEnemySound(SoundEvents.BELL_RESONATE, 1.6f, 1.4f);
                setPos(getX(), arena().centre().y, getZ());
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    @Override
    protected void startRound(int round) {
        current = null;
        attackIn = ROUND_PAUSE;
        enter(EnemyState.MOVE);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        Arena a = arena();
        // Round 3: decoy lamp glows opposite the real Angler while the real one hums.
        if (round() >= 3 && tickCount % 8 == 0 && level() instanceof ServerLevel sl) {
            Vec3 rel = position().subtract(a.centre());
            Vec3 decoy = a.centre().subtract(rel.x, -2.5, rel.z);
            sl.sendParticles(ParticleTypes.END_ROD, decoy.x, decoy.y, decoy.z, 3, 0.3, 0.3, 0.3, 0.01);
        }

        switch (state) {
            case IDLE, MOVE -> {
                orbitAngle += 0.035f;
                double r = Math.min(9.0, a.radius() - 4.0);
                Vec3 goal = new Vec3(a.centre().x + Math.cos(orbitAngle) * r, a.centre().y + 2.8, a.centre().z + Math.sin(orbitAngle) * r);
                moveToward(goal, 0.28);
                faceNearestPlayer();
                if (tickCount % 20 == 0) playEnemySound(SoundEvents.CONDUIT_AMBIENT_SHORT, 0.6f, 0.9f);
                if (--attackIn <= 0) chooseAttack();
            }
            case TELEGRAPH -> {
                if (current == null) {
                    enter(EnemyState.MOVE);
                    return;
                }
                faceNearestPlayer();
                if (level() instanceof ServerLevel sl && ticks % 3 == 0) {
                    if (current == Attack.LOOK) {
                        // Climbing hum + bright shutter beam ahead.
                        if (ticks % 6 == 0) playEnemySound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 0.7f + ticks * 0.04f);
                        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.8), getZ(), 8, 0.6, 0.4, 0.6, 0.04);
                    } else if (current == Attack.SNAP) {
                        for (int i = 0; i < 12; i++) {
                            double ang = i * Math.PI * 2 / 12.0;
                            sl.sendParticles(ParticleTypes.CLOUD, snapTarget.x + Math.cos(ang) * 3.0, a.centre().y + 0.2, snapTarget.z + Math.sin(ang) * 3.0, 1, 0, 0, 0, 0);
                        }
                    } else {
                        sl.sendParticles(ParticleTypes.GLOW, getX(), getY(0.7), getZ(), 8, 1.0, 0.5, 1.0, 0.05);
                    }
                }
                if (ticks >= current.telegraph) {
                    enter(EnemyState.ATTACK);
                    triggerAction("attack_" + attackName());
                }
            }
            case ATTACK -> {
                if (current == Attack.LOOK) {
                    if (ticks == 4 || ticks == 11 || ticks == 18) fireLookShot();
                    if (ticks >= 24) {
                        attackIn = 40;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.SNAP) {
                    moveToward(snapTarget, 0.9);
                    if (position().distanceToSqr(snapTarget) < 2.25 || ticks >= 18) {
                        hurtPlayersNear(snapTarget, 3.2, SNAP_DAMAGE, "angler_snap");
                        playEnemySound(SoundEvents.EVOKER_FANGS_ATTACK, 1.3f, 0.7f);
                        attackIn = 34;
                        enter(EnemyState.RECOVER);
                    }
                } else if (current == Attack.BUBBLES) {
                    if (ticks == 1) fireBubbles();
                    if (ticks >= 12) {
                        attackIn = 38;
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
                    attackIn = 32;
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
        if (roll < 4) {
            current = Attack.LOOK;
            playEnemySound(SoundEvents.BEACON_ACTIVATE, 1.1f, 1.2f);
        } else if (roll < 7) {
            current = Attack.SNAP;
            snapTarget = target != null ? new Vec3(target.getX(), a.centre().y + 0.6, target.getZ()) : a.centre();
            playEnemySound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1.2f, 0.6f);
        } else {
            current = Attack.BUBBLES;
            playEnemySound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.2f, 1.1f);
        }
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attackName());
    }

    private void fireLookShot() {
        if (!(level() instanceof ServerLevel sl)) return;
        Player target = nearestPlayer();
        Vec3 from = position().add(0, 0.9, 0);
        Vec3 dir = target != null ? target.position().add(0, 1.0, 0).subtract(from).normalize() : new Vec3(0, 0, 1);
        EnemyProjectiles.spawn(sl, this, from, dir, 10.5, ProjectileColor.BLUE, LOOK_DAMAGE, KcIds.id("angler_look"), 60, false);
    }

    private void fireBubbles() {
        if (!(level() instanceof ServerLevel sl)) return;
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI * 2 / 6.0 + orbitAngle;
            Vec3 dir = new Vec3(Math.cos(ang), -0.04, Math.sin(ang)).normalize();
            EnemyProjectiles.spawn(sl, this, position().add(0, 1.0, 0), dir, 6.5, ProjectileColor.BLUE, BUBBLE_DAMAGE, KcIds.id("angler_bubble"), 80, false);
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

    @Override
    protected String attackName() {
        return current != null ? current.name().toLowerCase(java.util.Locale.ROOT) : "look";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("look", "snap", "bubbles");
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
