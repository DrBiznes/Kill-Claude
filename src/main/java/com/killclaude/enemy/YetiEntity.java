package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Yeti, who ends the fight on top of the lighthouse's mountain (docs/layers/cold_storage/README.md §4a; james, 2026-12-29:
 * "a strong enemy with custom moves up at the top as the last enemy of the wave"). One bar of health and no rounds. Three moves, by
 * how far away its player is: close, it pounds the snow and icicles come down after; further, it gallops along a line and is winded
 * at the end of it, which is the time to hit it; far, it throws a snowball as big as a door at where somebody stands.
 */
public class YetiEntity extends KcEnemyEntity {
    public static final double MAX_HP = 420;
    public static final double MOVE_SPEED = 0.2;
    public static final float POUND_DAMAGE = 5f, ICICLE_DAMAGE = 3f, CHARGE_DAMAGE = 4f, BALL_DAMAGE = 4f;
    public static final float POUND_RADIUS = 5f, BALL_RADIUS = 2.6f, ICICLE_RADIUS = 1.6f;
    public static final int WINDED_TICKS = 50;
    public static final ResourceLocation POUND = KcIds.id("yeti_pound"), ICICLE = KcIds.id("yeti_icicle"), CHARGE = KcIds.id("yeti_charge"), BALL = KcIds.id("yeti_snowball");

    /** What it is doing, for the shape on the floor. */
    public enum Move {
        POUND("pound", 20), THROW("throw", 18), CHARGE("charge", 20);

        final String anim;
        final int telegraph;

        Move(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_MOVE = SynchedEntityData.defineId(YetiEntity.class, EntityDataSerializers.BYTE);
    private static final RawAnimation WINDED = RawAnimation.begin().thenLoop("winded");
    /** What falls and is walked away from is orange, as with every boss. */
    private static final DustParticleOptions CIRCLE = new DustParticleOptions(new Vector3f(1f, 0.45f, 0.1f), 1.3f);
    private static final BlockParticleOption SNOW = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()),
            ICE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    private static final double POUND_REACH = 4.2, CHARGE_FROM = 5, CHARGE_TO = 15, CHARGE_LENGTH = 16, CHARGE_SPEED = 0.75, CHARGE_HALF = 1.3, THROW_TO = 30;
    private static final int POUND_TICK = 3, POUND_TICKS = 20, THROW_TICK = 2, THROW_TICKS = 12, BALL_FLIGHT = 26, ICICLE_FLIGHT = 24, ICICLES = 6, REST = 26, REPATH = 10;

    /** Something on its way down: where, when, how wide, and what it is. */
    private record Falls(Vec3 at, int lands, float radius, float damage, ResourceLocation id, boolean ball) {}

    private final List<Falls> falling = new ArrayList<>();
    private @Nullable Slide charge;
    private @Nullable Vec3 aim;
    private int readyAt, repathIn, moves;

    public YetiEntity(EntityType<? extends YetiEntity> type, Level level) {
        super(type, level);
    }

    public Move move() {
        return Move.values()[Math.clamp(this.entityData.get(DATA_MOVE), 0, Move.values().length - 1)];
    }

    /** How many things are on their way down, for tests. */
    public int falling() {
        return this.falling.size();
    }

    public boolean isWinded() {
        return getEnemyState() == EnemyState.STUNNED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOVE, (byte) 0);
    }

    @Override
    protected String attackName() {
        return Move.POUND.anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of(Move.POUND.anim, Move.THROW.anim, Move.CHARGE.anim);
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals(Move.CHARGE.anim);
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return state == EnemyState.STUNNED ? WINDED : super.stateAnimation(state);
    }

    /** Winded, it sits as that animation has it: {@code hurt} would sit it up at every hit. */
    @Override
    protected boolean flinches() {
        return !isWinded();
    }

    @Override
    public boolean slidesByItself() {
        return this.charge != null && isAlive();
    }

    @Override
    public int telegraphDuration() {
        return move().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (move()) {
            case POUND -> TelegraphShape.FAN;
            case CHARGE -> TelegraphShape.LINE;
            case THROW -> TelegraphShape.NONE;
        };
    }

    @Override
    public float telegraphHalfWidth() {
        return move() == Move.POUND ? 180 : (float) CHARGE_HALF;
    }

    @Override
    public float maxUpStep() {
        return 1.1f;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) fall(server);
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> approach();
            case TELEGRAPH -> {
                getNavigation().stop();
                brake();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + move().anim);
                if (move() == Move.CHARGE) {
                    this.charge = new Slide(this, dirOfYaw(aimYaw()), CHARGE_SPEED, telegraphLength(), 0, false, null);
                    playEnemySound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.3f);
                }
            }
            case ATTACK -> {
                switch (move()) {
                    case POUND -> {
                        if (ticks == POUND_TICK) pound();
                        if (ticks >= POUND_TICKS) rest(REST);
                    }
                    case THROW -> {
                        if (ticks == THROW_TICK) lob();
                        if (ticks >= THROW_TICKS) rest(REST);
                    }
                    case CHARGE -> gallop();
                }
            }
            case STUNNED -> {
                brake();
                if (ticks >= WINDED_TICKS) rest(REST / 2);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void rest(int ticks) {
        this.readyAt = this.tickCount + ticks;
        setEnemyState(EnemyState.MOVE);
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        float yaw = away < 0.01 ? getYRot() : yawOf(dx, dz);
        if (this.tickCount >= this.readyAt && onGround()) {
            boolean level = Math.abs(player.getY() - getY()) < 3;
            if (away < POUND_REACH && level) {
                begin(Move.POUND, yaw, POUND_RADIUS);
                return;
            }
            // Every other time from the middle distance it throws, so that it is never only one thing to dodge.
            double way = away >= CHARGE_FROM && away <= CHARGE_TO && level && this.moves % 2 == 0 && hasLineOfSight(player) ? clearWay(dirOfYaw(yaw)) : 0;
            if (way >= Math.min(away, CHARGE_LENGTH) - 0.5 && way >= CHARGE_FROM) {
                begin(Move.CHARGE, yaw, (float) way);
                return;
            }
            if (away >= CHARGE_FROM && away < THROW_TO) {
                this.aim = new Vec3(player.getX(), groundAt(player), player.getZ());
                begin(Move.THROW, yaw, 0);
                return;
            }
        }
        if (this.tickCount % 12 == 0 && !getNavigation().isDone()) playEnemySound(SoundEvents.POLAR_BEAR_STEP, 1.4f, 0.6f);
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away > POUND_REACH - 0.8) getNavigation().moveTo(player, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yaw);
    }

    private void begin(Move move, float yaw, float length) {
        this.moves++;
        this.entityData.set(DATA_MOVE, (byte) move.ordinal());
        getNavigation().stop();
        lockTelegraph(yaw, length, getY());
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + move.anim);
        playEnemySound(move == Move.THROW ? SoundEvents.SNOW_BREAK : SoundEvents.POLAR_BEAR_WARNING, 1.6f, move == Move.CHARGE ? 0.7f : 0.9f);
    }

    private double groundAt(Player player) {
        double y = findFloorY(player.getX(), player.getY() + 0.5, player.getZ(), 6);
        return Double.isNaN(y) ? player.getY() : y;
    }

    // ---- Pound: the snow all round it, and then icicles

    private void pound() {
        if (!(level() instanceof ServerLevel server)) return;
        double floor = telegraphFloorY();
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(POUND_RADIUS, 1, POUND_RADIUS), this::isValidTarget)) {
            Vec3 off = player.position().subtract(position());
            double height = player.getY() - floor;
            // A jump is over it, as over every slam.
            if (off.horizontalDistance() > POUND_RADIUS + 0.15 || height > 0.45 || height < -1) continue;
            Vec3 out = off.horizontalDistance() < 0.01 ? dirOfYaw(aimYaw()) : new Vec3(off.x, 0, off.z).normalize();
            Combat.api().damage(DamageEvent.of(this, player, POUND, DamageEvent.Kind.AREA, POUND_DAMAGE).knockback(out.scale(0.5).add(0, 0.45, 0)));
        }
        server.sendParticles(SNOW, getX(), floor + 0.2, getZ(), 120, POUND_RADIUS * 0.5, 0.1, POUND_RADIUS * 0.5, 0.2);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.6f);
        // Shaken loose: one at everybody's feet, and the rest round the Yeti, further out than its fists reach.
        List<Player> foes = server.players().stream().filter(p -> isValidTarget(p) && p.distanceToSqr(this) < 40 * 40).map(p -> (Player) p).toList();
        int n = 0;
        for (Player foe : foes) drop(new Vec3(foe.getX(), groundAt(foe), foe.getZ()), ICICLE_FLIGHT + 4 * n++, ICICLE_RADIUS, ICICLE_DAMAGE, ICICLE, false);
        for (int i = 0; i < ICICLES; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = POUND_RADIUS + 1 + this.random.nextDouble() * 5;
            double x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r, y = findFloorY(x, getY() + 2, z, 5);
            if (!Double.isNaN(y)) drop(new Vec3(x, y, z), ICICLE_FLIGHT + 4 * n++, ICICLE_RADIUS, ICICLE_DAMAGE, ICICLE, false);
        }
    }

    // ---- Throw: one big snowball at where somebody stood

    private void lob() {
        if (this.aim == null) return;
        drop(this.aim, BALL_FLIGHT, BALL_RADIUS, BALL_DAMAGE, BALL, true);
        this.aim = null;
        playEnemySound(SoundEvents.SNOWBALL_THROW, 2f, 0.5f);
    }

    private void drop(Vec3 at, int in, float radius, float damage, ResourceLocation id, boolean ball) {
        this.falling.add(new Falls(at, this.tickCount + in, radius, damage, id, ball));
    }

    private void fall(ServerLevel server) {
        if (this.falling.isEmpty()) return;
        if (!isAlive()) {
            this.falling.clear();
            return;
        }
        for (Falls f : List.copyOf(this.falling)) {
            int left = f.lands - this.tickCount;
            Vec3 at = f.at;
            if (left % 3 == 0) {
                int dots = (int) (f.radius * 9);
                for (int i = 0; i < dots; i++) {
                    double a = i * Math.PI * 2 / dots;
                    server.sendParticles(CIRCLE, at.x + Math.cos(a) * f.radius, at.y + 0.12, at.z + Math.sin(a) * f.radius, 1, 0, 0, 0, 0);
                }
            }
            if (left < 14 && left > 0) server.sendParticles(f.ball ? SNOW : ICE, at.x, at.y + left * 0.9, at.z, f.ball ? 14 : 5, f.ball ? 0.6 : 0.15, f.ball ? 0.6 : 0.5, f.ball ? 0.6 : 0.15, 0);
            if (left > 0) continue;
            this.falling.remove(f);
            server.sendParticles(f.ball ? SNOW : ICE, at.x, at.y + 0.3, at.z, f.ball ? 90 : 40, f.radius * 0.4, 0.3, f.radius * 0.4, 0.15);
            server.playSound(null, at.x, at.y, at.z, f.ball ? SoundEvents.SNOW_BREAK : SoundEvents.GLASS_BREAK, getSoundSource(), 1.6f, f.ball ? 0.5f : 1.2f);
            for (Player player : server.players()) {
                Vec3 to = player.position().subtract(at);
                if (!isValidTarget(player) || Math.hypot(to.x, to.z) > f.radius || to.y > 2.5 || to.y < -1) continue;
                Vec3 out = new Vec3(to.x, 0, to.z);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(0.35);
                Combat.api().damage(DamageEvent.of(this, player, f.id, DamageEvent.Kind.AREA, f.damage).knockback(out.add(0, 0.3, 0)));
            }
        }
    }

    // ---- Charge: along the line, and out of breath at the end of it

    private void gallop() {
        if (this.charge == null || !onGround() && getDeltaMovement().y < -0.6) {
            winded();
            return;
        }
        Slide.Step step = this.charge.step(this, CHARGE);
        if (step != Slide.Step.GOES) {
            winded();
            return;
        }
        Vec3 dir = this.charge.dir();
        faceYaw(yawOf(dir.x, dir.z));
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().expandTowards(dir.scale(CHARGE_SPEED)).inflate(0.2))) {
            if (!isValidTarget(player) || !this.charge.strikes(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double side = to.x * dir.z - to.z * dir.x;
            // Off its line and not along it: nobody is carried to the mountain's edge.
            Vec3 off = new Vec3(dir.z, 0, -dir.x).scale(side < 0 ? -0.5 : 0.5);
            Combat.api().damage(DamageEvent.of(this, player, CHARGE, DamageEvent.Kind.MELEE, CHARGE_DAMAGE).knockback(off.add(0, 0.35, 0)));
        }
        if (level() instanceof ServerLevel server) server.sendParticles(SNOW, getX(), getY() + 0.2, getZ(), 6, 0.6, 0.1, 0.6, 0.05);
        if (this.tickCount % 4 == 0) playEnemySound(SoundEvents.POLAR_BEAR_STEP, 1.6f, 0.5f);
    }

    private void winded() {
        this.charge = null;
        stopTriggeredAnim(CTRL_ACTION, "attack_" + Move.CHARGE.anim);
        setEnemyState(EnemyState.STUNNED);
        playEnemySound(SoundEvents.POLAR_BEAR_AMBIENT_BABY, 1.6f, 0.5f);
    }

    /** As far as the line is drawn: to a wall or to an edge, and it stops before either. */
    private double clearWay(Vec3 dir) {
        double y = getY();
        for (double s = 0.5; s <= CHARGE_LENGTH; s += 0.5) {
            Vec3 at = position().add(dir.scale(s));
            double floor = findFloorY(at.x, y + maxUpStep() + 0.1, at.z, 1.8);
            if (Double.isNaN(floor)) return Math.max(0, s - 2);
            y = floor;
            if (!level().noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at.x, y + 0.05, at.z).deflate(0.1, 0, 0.1))) return Math.max(0, s - 0.5);
        }
        return CHARGE_LENGTH;
    }

    private void brake() {
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.5, v.y, v.z * 0.5);
    }
}
