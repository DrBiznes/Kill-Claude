package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Paper Dragon's own head, boss of the branch of that name (docs/layers/fine_print/PAPER_DRAGON.md §4). It comes out of the dragon's
 * back at one side of its court, on a neck of paper hoops that the renderer lays from the head to {@link #neckBase}.
 *
 * <p>It opens to its own breath. Before it breathes, creases in the court floor show white and then stand up. A fold that stands on the
 * line of its breath, close to its nose, sends the breath back: the plates come off and it lies open for 6 s. Any other fold only
 * shelters whoever is behind it. So: stand behind the fold nearest its nose, where it bites.
 *
 * <ul>
 *   <li>Round 1: every crease rises, and the head stays where it is.</li>
 *   <li>Round 2: three rise, and of the one before its nose only one half.</li>
 *   <li>Round 3: while it draws in air the head moves a quarter round the court. The creases show at once where it is going.</li>
 * </ul>
 */
public class PaperDragonEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 150;

    private static final int STUN_TICKS = 120, ROUND_PAUSE = 50;
    /** How far from its nose a fold still sends the breath back. */
    public static final double TURNS_BACK = 8;
    private static final float SNAP_DAMAGE = 4, SWEEP_DAMAGE = 3, BREATH_DAMAGE = 5;
    private static final float SNAP_REACH = 11, SWEEP_REACH = 9, BREATH_REACH = 30;
    /** Ticks into drawing breath at which its aim stops following. */
    private static final int AIM_LOCKS = 30;

    enum Attack {
        SNAP("snap", 16),
        SWEEP("sweep", 20),
        BREATH("breath", 40);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it needs of its court. World coordinates. */
    public interface Arena {
        /** The middle of the floor. */
        Vec3 centre();

        /** Where its nose is, on the floor, with the head at this quarter: 0 north, then clockwise. */
        Vec3 nose(int quarter);

        /** Where its neck leaves the body, with the head at this quarter. */
        Vec3 neck(int quarter);

        /** Shows white the creases that will rise for a breath from this quarter. */
        void warn(int quarter, int round, int breath);

        /** The shown ones stand up. */
        void raise();

        void lower();

        /** Whether a fold stands on this line within {@link #TURNS_BACK} of the nose. */
        boolean turnsBack(Vec3 nose, Vec3 aim);

        /** Whether something stands between this point and the nose. */
        boolean sheltered(Vec3 chest, Vec3 nose);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(PaperDragonEntity.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Vector3f> DATA_NECK = SynchedEntityData.defineId(PaperDragonEntity.class, EntityDataSerializers.VECTOR3);
    /** How far round the court it goes in a tick, in degrees. */
    private static final float ROUND_COURT = 3;

    private @Nullable Arena arena;
    /** How far it still has to go to its quarter. */
    private float behind;
    /** The client's, for the pictures between two ticks. */
    private @Nullable Vec3 neckNow, neckBefore;
    private int attackIn = 50, restFor, actions, breaths, quarter, lowerIn = -1;
    private boolean turnedBack;

    public PaperDragonEntity(EntityType<? extends PaperDragonEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Outside its court it still fights, on a floor without creases, and opens after each breath. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here.add(0, 0, 14);
                }

                @Override
                public Vec3 nose(int quarter) {
                    return here;
                }

                @Override
                public Vec3 neck(int quarter) {
                    return here.add(0, -1.5, -11);
                }

                @Override
                public void warn(int quarter, int round, int breath) {}

                @Override
                public void raise() {}

                @Override
                public void lower() {}

                @Override
                public boolean turnsBack(Vec3 nose, Vec3 aim) {
                    return true;
                }

                @Override
                public boolean sheltered(Vec3 chest, Vec3 nose) {
                    return false;
                }
            };
        }
        return arena;
    }

    /** Drawing breath, or letting it out. */
    public boolean breathing() {
        EnemyState state = getEnemyState();
        return (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK) && attackKind() == Attack.BREATH;
    }

    public int quarter() {
        return quarter;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_NECK, new Vector3f());
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        arena().lower();
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        open();
    }

    private void open() {
        lowerIn = 24;
        playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.7f);
        playEnemySound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 1.2f, 0.6f);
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
        return i < all.length ? all[i] : Attack.SNAP;
    }

    private Vec3 nose() {
        return arena().nose(quarter);
    }

    /** The way the head looks when it looks straight across its court. */
    private float inward() {
        Vec3 in = arena().centre().subtract(nose());
        return yawOf(in.x, in.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            neckBefore = neckNow;
            neckNow = new Vec3(entityData.get(DATA_NECK));
        }
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        behind = Math.max(0, behind - ROUND_COURT);
        entityData.set(DATA_NECK, onTheWay(arena().neck(quarter)).toVector3f());
        if (lowerIn >= 0 && lowerIn-- == 0) arena().lower();
        if (isFreed()) return;
        EnemyState state = getEnemyState();
        // The face goes where the head lies; a snap takes it forward for a moment.
        if (state != EnemyState.ATTACK || attackKind() != Attack.SNAP) {
            Vec3 at = onTheWay(nose());
            Vec3 left = at.subtract(position());
            double step = Math.min(left.length(), 1.0);
            if (left.length() > 1.0e-3) setPos(position().add(left.scale(step / left.length())));
        }
    }

    /** This place, as far back round the court as the head still is. */
    private Vec3 onTheWay(Vec3 at) {
        if (behind <= 0) return at;
        Vec3 centre = arena().centre();
        return centre.add(at.subtract(centre).yRot(behind * Mth.DEG_TO_RAD));
    }

    /** Where the neck ends in the body, for whoever draws it. Null until the server has said. */
    public @Nullable Vec3 neckBase(float partialTick) {
        if (neckNow == null || neckNow.lengthSqr() == 0) return null;
        return neckBefore == null || neckBefore.lengthSqr() == 0 ? neckNow : neckBefore.lerp(neckNow, partialTick);
    }

    /** Its neck holds it: free, it stays where it is. */
    @Override
    public void setPerch(Vec3 perch) {}

    /** Never further round than a head on a neck can. */
    @Override
    protected void turnTo(float yaw, float degrees) {
        super.turnTo(inward() + Mth.clamp(Mth.wrapDegrees(yaw - inward()), -70, 70), degrees);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                follow(target, 6);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (attackKind() == Attack.BREATH && ticks < AIM_LOCKS && target != null) {
                    follow(target, 5);
                    lockTelegraph(getYRot(), BREATH_REACH, nose().y);
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case SNAP -> {
                        Vec3 way = dirOfYaw(aimYaw());
                        if (ticks < 5) setPos(position().add(way.scale(1.6)));
                        else if (ticks < 13) setPos(position().add(way.scale(-1.0)));
                        if (ticks == 3) doSnap();
                        if (ticks >= 13) rest(22);
                    }
                    case SWEEP -> {
                        if (ticks == 2) doSweep();
                        if (ticks >= 12) rest(22);
                    }
                    case BREATH -> {
                        if (ticks == 1) arena().raise();
                        if (ticks == 8) doBreath();
                        if (ticks > 8 && ticks < 26 && !turnedBack) breathParticles(false);
                        if (ticks == 30 && !isDown()) {
                            arena().lower();
                            rest(24);
                        }
                    }
                }
            }
            case RECOVER -> {
                if (target != null) follow(target, 4);
                if (ticks >= restFor) next(new int[] {46, 36, 30}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                next(35);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Turns its face to a player. */
    private void follow(Player player, float degrees) {
        Vec3 to = player.position().subtract(nose());
        turnTo(yawOf(to.x, to.z), degrees);
    }

    private Attack choose(Player player) {
        actions++;
        // After two attacks it breathes.
        if (actions % 3 == 0) return Attack.BREATH;
        double far = player.position().distanceTo(nose());
        return far < SWEEP_REACH && actions % 3 == 2 ? Attack.SWEEP : Attack.SNAP;
    }

    private void begin(Attack attack, Player player) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        follow(player, 180);
        float len = switch (attack) {
            case SNAP -> SNAP_REACH;
            case SWEEP -> SWEEP_REACH;
            case BREATH -> BREATH_REACH;
        };
        if (attack == Attack.BREATH) {
            breaths++;
            turnedBack = false;
            // In the last round it goes somewhere else to breathe, and says where at once.
            if (round() == ROUNDS) {
                quarter = (quarter + 1) % 4;
                behind = 90;
                playEnemySound(SoundEvents.BUNDLE_DROP_CONTENTS, 2f, 0.5f);
            }
            arena().warn(quarter, round(), breaths);
            playEnemySound(SoundEvents.BREEZE_INHALE, 2.2f, 0.5f);
        }
        lockTelegraph(getYRot(), len, nose().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case SNAP -> KcSounds.WARN_LINE;
            case SWEEP -> KcSounds.WARN_SLAM;
            case BREATH -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1f);
    }

    private void doSnap() {
        Vec3 from = nose(), way = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 rel = player.position().subtract(from);
            double ahead = rel.x * way.x + rel.z * way.z, aside = Math.abs(rel.x * way.z - rel.z * way.x);
            if (Math.abs(rel.y) > 3 || ahead < -1 || ahead > SNAP_REACH || aside > 1.8) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("paper_dragon_snap"), DamageEvent.Kind.MELEE, SNAP_DAMAGE).knockback(way.scale(0.8).add(0, 0.3, 0)));
        }
        playEnemySound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, 0.7f);
    }

    /** Both whiskers along the floor: whoever is in the air is over them. */
    private void doSweep() {
        Vec3 from = nose(), way = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            if (!isValidTarget(player) || !player.onGround()) continue;
            Vec3 rel = player.position().subtract(from);
            if (rel.horizontalDistance() > SWEEP_REACH || rel.x * way.x + rel.z * way.z < -0.5 || Math.abs(rel.y) > 2) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("paper_dragon_sweep"), DamageEvent.Kind.MELEE, SWEEP_DAMAGE).knockback(rel.normalize().scale(0.6).add(0, 0.35, 0)));
        }
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
        if (level() instanceof ServerLevel server) {
            for (int i = -6; i <= 6; i++) {
                Vec3 p = from.add(dirOfYaw(aimYaw() + i * 14).scale(SWEEP_REACH - 1));
                server.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y + 0.3, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private void doBreath() {
        Vec3 from = nose().add(0, 1.5, 0), way = dirOfYaw(aimYaw());
        playEnemySound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.4f, 0.5f);
        playEnemySound(SoundEvents.FIRECHARGE_USE, 1.6f, 0.6f);
        if (arena().turnsBack(from, way)) {
            turnedBack = true;
            breathParticles(true);
            open();
            return;
        }
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 chest = player.position().add(0, 0.6, 0);
            Vec3 out = chest.subtract(from).multiply(1, 0, 1).normalize();
            // Only inside the cone that was shown.
            if (chest.distanceTo(from) > BREATH_REACH || out.dot(way) < Math.cos(Math.toRadians(55)) || arena().sheltered(chest, from)) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("paper_dragon_breath"), DamageEvent.Kind.AREA, BREATH_DAMAGE).noCrit().knockback(out.scale(1.0).add(0, 0.35, 0)));
        }
    }

    private void breathParticles(boolean back) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = nose().add(0, 1.6, 0);
        for (int i = 0; i < (back ? 60 : 16); i++) {
            float yaw = aimYaw() + (getRandom().nextFloat() - 0.5f) * (back ? 30 : 110);
            Vec3 way = dirOfYaw(yaw).scale(back ? -1 : 1);
            Vec3 at = back ? from.add(dirOfYaw(yaw).scale(getRandom().nextDouble() * 5)) : from.add(way.scale(getRandom().nextDouble() * 3));
            server.sendParticles(back ? ParticleTypes.FLAME : ParticleTypes.CLOUD, at.x, at.y + getRandom().nextDouble() * 1.5 - 0.6, at.z, 0, way.x, 0.02, way.z, back ? 0.5 : 1.3);
            if (!back && i % 4 == 0) server.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, way.x, 0, way.z, 0.7);
        }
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
        return List.of("snap", "sweep", "breath");
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        return switch (kind) {
            case SNAP -> List.of(Mark.line(here, aimYaw(), SNAP_REACH, 1.8f, progress, flash, 0f));
            case SWEEP -> List.of(Mark.fan(here, aimYaw(), SWEEP_REACH, 90f, progress, flash));
            case BREATH -> List.of(Mark.fan(here, aimYaw(), BREATH_REACH, 55f, progress, flash));
        };
    }
}
