package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.ProjectilePatterns;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Sphinx, boss of The Buried Pyramid (docs/layers/sandbox/PYRAMID.md). A cat: it can't walk past an open tunnel. When the gate comes down while it
 * is in there, it is caught by the tail. From the second round on it looks whether somebody waits at the lock, and in the last it wants to
 * see light at the other end, so both ends have to be shut on it.
 */
public class SphinxEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 130;
    private static final int STUN_TICKS = 120, ROUND_PAUSE = 40, YANK = 14, STAYS = 60, LOOKS = 20, LANDS = 9;
    /** How near the lock somebody has to stand to make it careful, and how long it wants no tunnel after one. */
    private static final double WATCHED = 5;
    private static final int BORED = 100;
    private static final double WALK = 0.17, CRAWL = 0.16, POUNCE = 3.2, SWIPE = 6, SWIPE_HALF = 50, BALL = 9;
    private static final float POUNCE_DAMAGE = 5, SWIPE_DAMAGE = 4, BALL_DAMAGE = 2.4f;

    private enum Attack {
        POUNCE("pounce", 22), SWIPE("swipe", 14), BALL("ball", 20);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it is up to while it isn't fighting. */
    private enum Whim { STALK, LOOK, GO, IN, WAIT, OUT }

    /** The room. Everything is in the world. Tunnels 0 and 1 are the two ends of one, 2 and 3 of the other. */
    public interface Arena {
        Vec3 middle();

        /** In front of a tunnel's mouth, far enough off to stand there. */
        Vec3 front(int tunnel);

        /** Inside, where the two ends meet. */
        Vec3 corner(int tunnel);

        boolean isOpen(int tunnel);

        /** Where its lock is. */
        Vec3 post(int tunnel);

        /** The nearest place to this that isn't in a wall. */
        Vec3 keepOut(Vec3 at, double margin);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(SphinxEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_X = SynchedEntityData.defineId(SphinxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_Z = SynchedEntityData.defineId(SphinxEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable Arena arena;
    private Whim whim = Whim.STALK;
    /** The end it goes in at, the one it comes out of, and which one shut last while it was inside. */
    private int tunnel, exit, last = -1;
    private int whimTicks, bored, attackIn = 40;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

    public SphinxEntity(EntityType<? extends SphinxEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Without a room, in the lab, there is no tunnel to be curious about. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 middle() {
                    return here;
                }

                @Override
                public Vec3 front(int tunnel) {
                    return here;
                }

                @Override
                public Vec3 corner(int tunnel) {
                    return here;
                }

                @Override
                public boolean isOpen(int tunnel) {
                    return false;
                }

                @Override
                public Vec3 post(int tunnel) {
                    return here;
                }

                @Override
                public Vec3 keepOut(Vec3 at, double margin) {
                    return at;
                }
            };
        }
        return arena;
    }

    // ---- For the robot ------------------------------------------------------------------------------------

    /** The tunnel it is well inside of, or -1. */
    public int inside() {
        return getEnemyState() == EnemyState.MOVE && (whim == Whim.IN || whim == Whim.WAIT || whim == Whim.OUT) && deep() ? tunnel : -1;
    }

    // ---- Being a boss -------------------------------------------------------------------------------------

    @Override
    protected void startRound(int round) {
        // First it plays with you for a while.
        bored = BORED;
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.YANKED) return;
        whim = Whim.STALK;
        enter(EnemyState.YANKED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "whim", 3, state -> PlayState.STOP).triggerableAnim("look", RawAnimation.begin().thenPlay("look"))
                .triggerableAnim("crawl", RawAnimation.begin().thenLoop("crawl")));
    }

    private void next(int in) {
        attackIn = in;
        whim(Whim.STALK);
        enter(EnemyState.MOVE);
    }

    private void whim(Whim next) {
        if (whim == next) return;
        boolean crawls = whim == Whim.IN || whim == Whim.WAIT || whim == Whim.OUT;
        whim = next;
        whimTicks = 0;
        if (next == Whim.LOOK) triggerAnim("whim", "look");
        else if (next == Whim.IN) triggerAnim("whim", "crawl");
        else if (next == Whim.STALK && crawls) stopTriggeredAnim("whim", "crawl");
    }

    private Attack attackKind() {
        return Attack.values()[Mth.clamp(entityData.get(DATA_ATTACK), 0, 2)];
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
        return List.of("pounce", "swipe", "ball");
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (bored > 0) bored--;
                whimTicks++;
                if (whim == Whim.STALK) stalk(ticks);
                else curious();
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                from = position();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> attack(ticks);
            case RECOVER -> {
                if (ticks >= new int[] {16, 12, 8}[round() - 1]) next(new int[] {46, 40, 34}[round() - 1]);
            }
            case YANKED -> {
                if (ticks >= YANK) enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) {
                    bored = BORED;
                    next(20);
                }
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    // ---- Tunnels ------------------------------------------------------------------------------------------

    private void stalk(int ticks) {
        if (bored == 0 && ticks % 5 == 0) {
            int open = hole();
            if (open >= 0) {
                tunnel = open;
                exit = round() < 3 ? open : open ^ 1;
                last = -1;
                playEnemySound(SoundEvents.CAT_PURREOW, 2f, 0.6f);
                whim(Whim.LOOK);
                return;
            }
        }
        if (target == null) return;
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        turnTo(yawOf(way.x, way.z), 9);
        if (way.length() > 4) walk(target.position(), WALK);
        if (ticks >= attackIn) choose(target);
    }

    /** The nearest tunnel it would go into now, or -1. */
    private int hole() {
        int best = -1;
        for (int i = 0; i < 4; i++) {
            if (!arena().isOpen(i) || round() > 1 && watched(i) || round() > 2 && (!arena().isOpen(i ^ 1) || watched(i ^ 1))) continue;
            if (best < 0 || arena().front(i).distanceToSqr(position()) < arena().front(best).distanceToSqr(position())) best = i;
        }
        return best;
    }

    private boolean watched(int tunnel) {
        Vec3 post = arena().post(tunnel);
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(50), this::canHit).stream().anyMatch(p -> p.position().subtract(post).horizontalDistance() < WATCHED);
    }

    private void curious() {
        Vec3 front = arena().front(tunnel), corner = arena().corner(tunnel);
        switch (whim) {
            case LOOK -> {
                turnTo(yawOf(corner.x - getX(), corner.z - getZ()), 14);
                if (whimTicks >= LOOKS) whim(Whim.GO);
            }
            case GO -> {
                if (hole() < 0 || !arena().isOpen(tunnel)) {
                    lose();
                    return;
                }
                Vec3 way = front.subtract(position());
                turnTo(yawOf(way.x, way.z), 12);
                if (walk(front, WALK * 1.6)) whim(Whim.IN);
                else if (whimTicks > 200) lose();
            }
            case IN -> {
                if (caught()) return;
                if (!deep() && !arena().isOpen(tunnel)) {
                    lose();
                    return;
                }
                if (crawl(corner)) whim(round() < 3 ? Whim.WAIT : Whim.OUT);
            }
            case WAIT -> {
                if (caught()) return;
                // Round and round, as they do before they lie down.
                turnTo(getYRot() + 40, 6);
                if (whimTicks >= STAYS) whim(Whim.OUT);
            }
            case OUT -> {
                if (caught()) return;
                if (deep() && !arena().isOpen(exit)) exit ^= 1;
                if (crawl(arena().front(exit))) lose();
            }
            default -> {}
        }
    }

    /** Past the mouth, so that a gate comes down behind it. */
    private boolean deep() {
        Vec3 corner = arena().corner(tunnel);
        for (int end : new int[] {tunnel, tunnel ^ 1}) {
            Vec3 front = arena().front(end), way = corner.subtract(front);
            double along = position().subtract(front).dot(way) / way.length();
            double off = position().subtract(front.add(way.normalize().scale(along))).horizontalDistance();
            if (off < 0.6 && along < way.length() - 3.2) return false;
        }
        return true;
    }

    /** Whether the way out is shut: in the last round both ends have to be. */
    private boolean caught() {
        if (!deep()) return false;
        boolean mine = arena().isOpen(tunnel), other = arena().isOpen(tunnel ^ 1);
        if (!mine && last != tunnel && (last < 0 || arena().isOpen(last))) last = tunnel;
        if (round() < 3 ? mine : mine || other) {
            if (round() == 3 && !other && mine) last = tunnel ^ 1;
            return false;
        }
        int at = round() < 3 ? tunnel : last == tunnel ? tunnel ^ 1 : tunnel;
        Vec3 front = arena().front(at), out = front.subtract(arena().corner(at)).multiply(1, 0, 1).normalize();
        teleportTo(front.x, front.y, front.z);
        faceYaw(yawOf(out.x, out.z));
        stopTriggeredAnim("whim", "crawl");
        playEnemySound(SoundEvents.CAT_HURT, 2f, 0.5f);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.2f, 0.8f);
        forceDown();
        return true;
    }

    /** The tunnel has no more charm. */
    private void lose() {
        bored = BORED;
        next(20);
    }

    private boolean crawl(Vec3 at) {
        Vec3 way = at.subtract(position());
        turnTo(yawOf(way.x, way.z), 14);
        return rush(at, CRAWL);
    }

    /** A step over the floor, round the walls. @return true once there */
    private boolean walk(Vec3 at, double speed) {
        Vec3 way = at.subtract(position()).multiply(1, 0, 1);
        if (way.length() < speed + 0.05) return true;
        Vec3 step = arena().keepOut(position().add(way.normalize().scale(speed)), 1.6);
        // Flat against a wall and no further: along it, towards the middle of the room.
        if (step.distanceTo(position()) < speed * 0.25) {
            Vec3 in = arena().middle().subtract(position()).multiply(1, 0, 1);
            step = arena().keepOut(position().add(in.normalize().scale(speed)), 1.6);
        }
        setPos(step.x, getY(), step.z);
        return false;
    }

    // ---- Attacks ------------------------------------------------------------------------------------------

    private void choose(Player guest) {
        double away = guest.position().subtract(position()).horizontalDistance();
        begin(away < SWIPE - 1 && getRandom().nextInt(4) > 0 ? Attack.SWIPE : getRandom().nextInt(5) < 3 ? Attack.POUNCE : Attack.BALL, guest.position());
    }

    private void begin(Attack attack, Vec3 at) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 way = at.subtract(position()).multiply(1, 0, 1);
        if (way.length() > 14) way = way.normalize().scale(14);
        to = attack == Attack.POUNCE ? arena().keepOut(position().add(way), 1.6) : at;
        entityData.set(DATA_X, (float) to.x);
        entityData.set(DATA_Z, (float) to.z);
        float yaw = yawOf(way.x, way.z);
        faceYaw(yaw);
        lockTelegraph(yaw, attack == Attack.SWIPE ? (float) SWIPE : (float) BALL, arena().middle().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case POUNCE -> KcSounds.WARN_SLAM;
            case SWIPE -> KcSounds.WARN_BLAST;
            case BALL -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1.1f);
    }

    private void attack(int ticks) {
        switch (attackKind()) {
            case POUNCE -> {
                if (ticks <= LANDS) {
                    double t = ticks / (double) LANDS;
                    Vec3 at = from.lerp(new Vec3(to.x, from.y, to.z), t);
                    setPos(at.x, from.y + Math.sin(t * Math.PI) * 2.2, at.z);
                }
                if (ticks == LANDS) {
                    playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.5f);
                    dust(50, 1.6);
                    hit(POUNCE, 180, "sphinx_pounce", POUNCE_DAMAGE);
                }
            }
            case SWIPE -> {
                if (ticks == 2) {
                    playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.6f);
                    hit(SWIPE, SWIPE_HALF, "sphinx_swipe", SWIPE_DAMAGE);
                }
            }
            case BALL -> ball(ticks);
        }
        if (ticks >= (attackKind() == Attack.BALL ? 16 : 14)) enter(EnemyState.RECOVER);
    }

    private void hit(double reach, double half, String source, float damage) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(reach, 1, reach), this::canHit)) {
            Vec3 way = player.position().subtract(position()).multiply(1, 0, 1);
            if (way.length() > reach || way.length() > 0.1 && Math.abs(Mth.wrapDegrees(yawOf(way.x, way.z) - aimYaw())) > half) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id(source), DamageEvent.Kind.AREA, damage).knockback(way.normalize().scale(0.9).add(0, 0.35, 0)));
        }
    }

    /** Rolls along the line and bursts at its end, or at the first wall. */
    private void ball(int ticks) {
        if (ticks < 2 || ticks > 12 || !(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw()), start = new Vec3(getX(), arena().middle().y + 0.7, getZ());
        Vec3 at = arena().keepOut(start.add(dir.scale(2 + (BALL - 2) * (ticks - 2) / 10.0)), 0.6);
        if (ticks == 2) playEnemySound(SoundEvents.CAT_HISS, 2f, 0.6f);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y, at.z, 24, 0.3, 0.3, 0.3, 0.02);
        if (ticks < 12) return;
        for (Vec3 way : ProjectilePatterns.ring(8, aimYaw())) EnemyProjectiles.spawn(server, this, at, way, 7, ProjectileColor.ORANGE, BALL_DAMAGE, KcIds.id("sphinx_ball"), 50, false);
        playEnemySound(SoundEvents.SAND_BREAK, 2f, 0.6f);
    }

    private void dust(int count, double spread) {
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SANDSTONE.defaultBlockState()), getX(), getY() + 0.2, getZ(), count, spread, 0.2, spread, 0.15);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), yaw = aimYaw(), length = telegraphLength();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        List<Mark> out = new ArrayList<>();
        switch (kind) {
            case POUNCE -> out.add(Mark.disc(new Vec3(entityData.get(DATA_X), telegraphFloorY(), entityData.get(DATA_Z)), (float) POUNCE, progress, flash, 0));
            case SWIPE -> out.add(Mark.fan(here, yaw, length, (float) SWIPE_HALF, progress, flash));
            case BALL -> out.add(Mark.line(here, yaw, length, 0.6f, progress, flash, 0));
        }
        return out;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_X, 0f);
        builder.define(DATA_Z, 0f);
    }
}
