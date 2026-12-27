package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Hall Monitor, Containment's boss (docs/BOSSES.md §5): everything clinks off it until one of its charges
 * ends in a post. Which posts stand is up to the round, and so is how many charges it makes in a row.
 */
public class HallMonitorEntity extends BossEntity {
    public static final double HP_PER_ROUND = 130;

    private static final int CHARGE_TELEGRAPH = 22;    // 1.1 s
    private static final int AGAIN_TELEGRAPH = 12;     // 0.6 s
    private static final int SWEEP_TELEGRAPH = 14;     // 0.7 s
    private static final int WHISTLE_TELEGRAPH = 18;   // 0.9 s
    private static final float CHARGE_DAMAGE = 5f, SWEEP_DAMAGE = 4f, WHISTLE_DAMAGE = 3f;
    private static final double CHARGE_SPEED = 0.8;
    private static final double CHARGE_WIDTH = 1.4;
    private static final double SWEEP_REACH = 4.6;
    private static final double SWEEP_NEAR = 3.6;
    private static final float SWEEP_HALF_ANGLE = 80;
    private static final int SWEEP_CONTACT = 3, WHISTLE_CONTACT = 2;
    private static final int SKID_TICKS = 20, STUN_TICKS = 140, ROUND_PAUSE = 60;
    /** Centre to centre, when it runs into a post: half the post and its gate, held 2.1 out. */
    private static final double POST_STOP = 3.1;
    /** How far off a post's middle it can pass and still hit it. */
    private static final double POST_CATCH = 1.9;
    private static final double[] WALK = {0.16, 0.2, 0.24};

    enum Attack { CHARGE, AGAIN, SWEEP, WHISTLE }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far from the middle it can go. */
        double radius();

        /** The middle of each post, at foot height, in order round the room. */
        List<Vec3> posts();

        void setPost(int post, boolean up);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(HallMonitorEntity.class, EntityDataSerializers.BYTE);
    private static final RawAnimation ANIM_SKID = RawAnimation.begin().thenPlayAndHold("skid");

    private @Nullable Arena arena;
    /** Posts that stand, and those that should once nobody is in the way. */
    private final Set<Integer> up = new HashSet<>(), wanted = new HashSet<>();
    private int postRound;
    private int trio;
    private int attackIn = 40;
    private int actions;
    private int chargesLeft;
    private @Nullable Attack last;
    private final Set<UUID> struck = new HashSet<>();

    public HallMonitorEntity(EntityType<? extends HallMonitorEntity> type, Level level) {
        super(type, level);
    }

    /** @param arena with every post standing */
    public void setArena(Arena arena) {
        this.arena = arena;
        for (int i = 0; i < arena.posts().size(); i++) this.up.add(i);
    }

    /** Spawned without a room, it has a circle round it and no posts: then the edge stops it as a post would. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            this.arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 10;
                }

                @Override
                public List<Vec3> posts() {
                    return List.of();
                }

                @Override
                public void setPost(int post, boolean up) {}
            };
        }
        return this.arena;
    }

    /** The middles of the posts that stand now. */
    public List<Vec3> standingPosts() {
        return this.up.stream().sorted().map(i -> arena().posts().get(i)).toList();
    }

    // ---------------------------------------------------------------- posts

    private void deal() {
        int count = arena().posts().size();
        this.wanted.clear();
        for (int i = 0; i < count; i++) {
            boolean stands = switch (round()) {
                case 1 -> true;
                case 2 -> i % 2 == this.trio % 2;
                default -> i % 3 == this.trio % 3;
            };
            if (stands) this.wanted.add(i);
        }
    }

    private void tickPosts() {
        if (this.postRound != round() && getEnemyState() != EnemyState.BREAKING) {
            this.postRound = round();
            deal();
        }
        for (int i = 0; i < arena().posts().size(); i++) {
            boolean want = this.wanted.contains(i) && !isFreed();
            if (want == this.up.contains(i)) continue;
            Vec3 at = arena().posts().get(i);
            // It never rises under anybody.
            if (want && (distanceToSqr(at) < 9 || level().players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(at) < 6.5))) continue;
            arena().setPost(i, want);
            if (want) this.up.add(i);
            else this.up.remove(i);
        }
    }

    /** The post that stops a run along {@code dir}, and how far off that is; or null and the edge. */
    private record End(@Nullable Integer post, double distance) {}

    private End endOf(Vec3 dir) {
        Vec3 from = position();
        Vec3 out = from.subtract(arena().centre());
        double along = out.x * dir.x + out.z * dir.z, r = arena().radius();
        double wall = -along + Math.sqrt(Math.max(0, along * along - (out.x * out.x + out.z * out.z) + r * r));
        Integer post = null;
        double best = Math.max(0, wall);
        for (int i : this.up) {
            Vec3 to = arena().posts().get(i).subtract(from);
            double ahead = to.x * dir.x + to.z * dir.z, aside = Math.abs(to.x * dir.z - to.z * dir.x);
            double stop = ahead - POST_STOP;
            if (ahead <= 0 || aside > POST_CATCH || stop > best) continue;
            best = Math.max(0, stop);
            post = i;
        }
        return new End(post, best);
    }

    /** From round 2 it no longer falls for a post you hide behind. */
    private boolean postBetween(Player player) {
        Vec3 way = player.position().subtract(position()).multiply(1, 0, 1);
        End end = endOf(way.normalize());
        return end.post() != null && end.distance() + POST_STOP < way.length();
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.last = null;
        this.actions = 0;
        next(ROUND_PAUSE);
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && getEnemyState() != EnemyState.SPAWNING) tickPosts();
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case MOVE -> {
                if (this.target == null) return;
                walk(this.target);
                if (ticks >= this.attackIn) choose(this.target, ticks);
            }
            case TELEGRAPH -> {
                if (attackKind().ordinal() <= Attack.AGAIN.ordinal() && ticks % 5 == 1) playEnemySound(SoundEvents.RAVAGER_STEP, 1f, 0.8f + ticks * 0.02f);
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                setEnemyState(EnemyState.ATTACK);
                switch (attackKind()) {
                    case CHARGE, AGAIN -> triggerAction("attack_charge");
                    case SWEEP -> triggerAction("attack_sweep");
                    case WHISTLE -> triggerAction("attack_whistle");
                }
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (ticks < SKID_TICKS) return;
                if (round() == 3) {
                    this.trio++;
                    deal();
                }
                next(20);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                this.trio++;
                deal();
                next(20);
            }
            case IDLE -> {
                if (this.target != null) enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Straight at you, round whatever post is in the way. */
    private void walk(Player player) {
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length();
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 9);
        if (left < 2.4) return;
        Vec3 dir = to.scale(1 / left);
        for (int i : this.up) {
            Vec3 post = arena().posts().get(i).subtract(position()).multiply(1, 0, 1);
            double near = post.length();
            if (near > POST_STOP + 0.7 || near < 0.01 || post.dot(dir) <= 0) continue;
            Vec3 away = post.scale(-1 / near);
            Vec3 round = new Vec3(-away.z, 0, away.x);
            if (round.dot(dir) < 0) round = round.scale(-1);
            dir = (near < POST_STOP + 0.2 ? round.add(away.scale(0.5)) : round).normalize();
        }
        step(dir.scale(Math.min(WALK[round() - 1], left - 2.3)));
    }

    /** One step on the floor, kept inside the room. */
    private void step(Vec3 by) {
        Vec3 centre = arena().centre(), at = position().add(by).subtract(centre);
        double out = Math.hypot(at.x, at.z), keep = Math.min(1, arena().radius() / Math.max(out, 0.01));
        setPos(centre.x + at.x * keep, centre.y, centre.z + at.z * keep);
    }

    private void choose(Player player, int ticks) {
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        if (away < SWEEP_NEAR && this.last != Attack.SWEEP) begin(Attack.SWEEP, player);
        else if (round() > 1 && this.actions % 3 == 2) begin(Attack.WHISTLE, player);
        else if (round() == 1 || !postBetween(player)) {
            this.chargesLeft = round();
            begin(Attack.CHARGE, player);
        } else if (ticks > this.attackIn + 50) begin(Attack.WHISTLE, player);
    }

    private void begin(Attack kind, Player player) {
        this.last = kind;
        this.actions++;
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        double length = kind == Attack.SWEEP ? SWEEP_REACH : kind == Attack.WHISTLE ? 0 : endOf(dirOfYaw(yaw)).distance() + 1.1;
        lockTelegraph(yaw, (float) length, arena().centre().y);
        faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.name().toLowerCase(java.util.Locale.ROOT));
        playEnemySound(switch (kind) {
            case CHARGE, AGAIN -> SoundEvents.RAVAGER_AMBIENT;
            case SWEEP -> SoundEvents.ARMOR_EQUIP_IRON.value();
            case WHISTLE -> SoundEvents.NOTE_BLOCK_FLUTE.value();
        }, 1.3f, kind == Attack.WHISTLE ? 0.8f : 1.4f);
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case CHARGE, AGAIN -> charge();
            case SWEEP -> {
                if (ticks == SWEEP_CONTACT) sweep();
                if (ticks >= 10) next(25);
            }
            case WHISTLE -> {
                if (ticks == WHISTLE_CONTACT) whistle();
                if (ticks >= 12) next(25);
            }
        }
    }

    private void charge() {
        Vec3 dir = dirOfYaw(aimYaw());
        End end = endOf(dir);
        double go = Math.min(CHARGE_SPEED, end.distance());
        for (Player player : level().players()) {
            if (!isValidTarget(player) || this.struck.contains(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double ahead = to.x * dir.x + to.z * dir.z, side = to.x * dir.z - to.z * dir.x;
            if (ahead < -0.6 || ahead > go + 1.4 || Math.abs(side) > CHARGE_WIDTH || to.y > getBbHeight() || to.y < -2) continue;
            this.struck.add(player.getUUID());
            // Off the line, not along it into the post.
            Vec3 off = new Vec3(dir.z, 0, -dir.x).scale(side < 0 ? -0.8 : 0.8);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_HALL_MONITOR_CHARGE, DamageEvent.Kind.MELEE, CHARGE_DAMAGE).knockback(off.add(dir.scale(0.3)).add(0, 0.35, 0)));
        }
        step(dir.scale(go));
        if (this.stateTicks % 3 == 0) playEnemySound(SoundEvents.RAVAGER_STEP, 1.2f, 1.1f);
        if (end.distance() > CHARGE_SPEED && this.stateTicks < 80) return;
        if (end.post() != null || arena().posts().isEmpty()) {
            crash(end.post());
            return;
        }
        playEnemySound(SoundEvents.ANVIL_LAND, 0.7f, 1.3f);
        if (--this.chargesLeft > 0 && this.target != null && !postBetween(this.target)) begin(Attack.AGAIN, this.target);
        else enter(EnemyState.RECOVER);
    }

    private void crash(@Nullable Integer post) {
        if (post != null) {
            this.wanted.remove(post);
            if (level() instanceof ServerLevel server) {
                Vec3 at = arena().posts().get(post);
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), at.x, at.y + 2, at.z, 80, 1.2, 1.4, 1.2, 0.2);
            }
        }
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.8f);
        playEnemySound(SoundEvents.BELL_BLOCK, 1.4f, 0.6f);
        shove(0);
        enter(EnemyState.STUNNED);
    }

    private void sweep() {
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (away > SWEEP_REACH || to.y > 2.6 || to.y < -2) continue;
            if (away > 1 && Mth.degreesDifferenceAbs(yawOf(to.x, to.z), aimYaw()) > SWEEP_HALF_ANGLE) continue;
            Vec3 out = away < 0.01 ? dirOfYaw(aimYaw()) : new Vec3(to.x / away, 0, to.z / away);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_HALL_MONITOR_SWEEP, DamageEvent.Kind.MELEE, SWEEP_DAMAGE).knockback(out.scale(0.9).add(0, 0.3, 0)));
        }
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
    }

    private void whistle() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, 0.2, 0);
        for (Vec3 way : ProjectilePatterns.ring(20, getYRot())) {
            EnemyProjectiles.spawn(server, this, from.add(way.scale(1.3)), way, 8, ProjectileColor.BLUE, WHISTLE_DAMAGE, KcIds.ATK_HALL_MONITOR_WHISTLE, 45, true);
        }
        playEnemySound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2f, 2f);
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> crash(null);
            default -> {}
        }
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    /** It is running the line right now. */
    public boolean isCharging() {
        return (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK) && attackKind().ordinal() <= Attack.AGAIN.ordinal();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "charge";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("charge", "again", "sweep", "whistle");
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("charge");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return state == EnemyState.RECOVER ? ANIM_SKID : super.stateAnimation(state);
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case CHARGE -> CHARGE_TELEGRAPH;
            case AGAIN -> AGAIN_TELEGRAPH;
            case SWEEP -> SWEEP_TELEGRAPH;
            case WHISTLE -> WHISTLE_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case CHARGE, AGAIN -> TelegraphShape.LINE;
            case SWEEP -> TelegraphShape.FAN;
            case WHISTLE -> TelegraphShape.RING;
        };
    }

    @Override
    public float telegraphHalfWidth() {
        return attackKind() == Attack.SWEEP ? SWEEP_HALF_ANGLE : (float) CHARGE_WIDTH;
    }
}
