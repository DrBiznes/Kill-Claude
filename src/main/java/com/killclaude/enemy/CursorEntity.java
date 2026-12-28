package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.physics.SableBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cursor: teaches the sidestep. Hovers, never walks. Loop:
 * blink to 8-12 blocks from the target -> AIM (face it) -> TELEGRAPH (aim locked, white floor line)
 * -> ATTACK (3 orange shots down the locked line) -> RECOVER -> blink again.
 *
 * The aim is locked once, at telegraph start, and never re-aimed, so a sidestep always works.
 * Shots fly horizontally {@value #SHOT_HEIGHT} above the floor the line is painted on.
 */
public class CursorEntity extends KcEnemyEntity {
    public static final double MAX_HP = 40;
    public static final float BEAM_DAMAGE = 2.4f;
    public static final double BEAM_SPEED = 12; // blocks/s

    private static final double HOVER_HEIGHT = 1.2;
    private static final double HOVER_BOB = 0.08;
    private static final double BLINK_MIN = 8;
    private static final double BLINK_MAX = 12;
    private static final int BLINK_ATTEMPTS = 24;
    private static final int AIM_TICKS = 10;
    private static final int SHOTS = 3;
    private static final int SHOT_INTERVAL = 3;
    private static final int RECOVER_TICKS = 25;
    private static final double LINE_LENGTH = 20;
    static final double SHOT_HEIGHT = 1.0;
    /** Shots start this far along the line so they never spawn inside the Cursor's own column. */
    private static final double MUZZLE_OFFSET = 0.6;

    private int hoverTicks;
    /** A floor this much lower than the target's is no floor to hover over. */
    private static final double DEEP = 2.5;

    /** Where the target last stood, and whether it hovers level with that instead of over a floor of its own. */
    private double footing = Double.NaN;
    private boolean aloft;
    private double hoverFloorY = Double.NaN;
    private int shotsFired;

    public CursorEntity(EntityType<? extends CursorEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected String attackName() {
        return "beam";
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.CURSOR_BEAM_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    // ---------------------------------------------------------------- hover

    /** No walking, no gravity: spring to hover height with a gentle bob; knockback decays quickly. */
    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance()) {
            this.hoverTicks++;
            if (Double.isNaN(this.hoverFloorY) || !this.aloft && this.hoverTicks % 10 == 0) {
                double floor = findFloorY(getX(), getY() + 0.5, getZ(), 8);
                if (!Double.isNaN(floor)) this.hoverFloorY = floor;
            }
            Vec3 v = getDeltaMovement();
            double vy = 0;
            if (!Double.isNaN(this.hoverFloorY)) {
                double wanted = this.hoverFloorY + HOVER_HEIGHT + Math.sin(this.hoverTicks * 0.12) * HOVER_BOB;
                vy = Mth.clamp((wanted - getY()) * 0.25, -0.4, 0.4);
            }
            Vec3 next = new Vec3(v.x * 0.8, vy, v.z * 0.8);
            setDeltaMovement(next);
            move(net.minecraft.world.entity.MoverType.SELF, next);
        }
        calculateEntityAnimation(false);
    }

    // ---------------------------------------------------------------- state machine

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                if (player != null) blinkThenAim(player);
            }
            case AIM -> {
                if (player == null) {
                    setEnemyState(EnemyState.IDLE);
                    return;
                }
                faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
                if (ticks >= AIM_TICKS) startTelegraph(player);
            }
            case TELEGRAPH -> {
                // Locked. Never re-aimed, and a hit does not interrupt it (no stagger in M1).
                faceYaw(aimYaw());
                if (ticks >= EnemyTimings.CURSOR_BEAM_TELEGRAPH) {
                    this.shotsFired = 0;
                    setEnemyState(EnemyState.ATTACK);
                    triggerAction("attack_beam");
                }
            }
            case ATTACK -> {
                faceYaw(aimYaw());
                if (this.shotsFired < SHOTS && (ticks - 1) % SHOT_INTERVAL == 0) {
                    fireShot();
                    this.shotsFired++;
                }
                if (this.shotsFired >= SHOTS) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                if (ticks >= RECOVER_TICKS) {
                    if (player != null) blinkThenAim(player);
                    else setEnemyState(EnemyState.IDLE);
                }
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void blinkThenAim(Player player) {
        if (player.onGround() || Double.isNaN(this.footing) || player.getY() < this.footing) this.footing = player.getY();
        Vec3 spot = findBlinkSpot(player);
        if (spot != null) blinkTo(spot);
        setEnemyState(EnemyState.AIM);
    }

    private void startTelegraph(Player player) {
        double dx = player.getX() - getX();
        double dz = player.getZ() - getZ();
        float yaw = (dx * dx + dz * dz) < 1.0e-6 ? getYRot() : yawOf(dx, dz);
        double floor = this.aloft ? this.hoverFloorY : floorBelow();
        this.hoverFloorY = floor;

        Vec3 dir = dirOfYaw(yaw);
        Vec3 from = new Vec3(getX(), floor + SHOT_HEIGHT, getZ());
        BlockHitResult wall = level().clip(new ClipContext(from, from.add(dir.scale(LINE_LENGTH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        float length = wall.getType() == HitResult.Type.MISS ? (float) LINE_LENGTH : (float) SableBridge.toWorld(level(), wall.getLocation()).distanceTo(from);

        lockTelegraph(yaw, Math.max(1f, length), floor);
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_beam");
        playEnemySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.6f, 1.7f);
    }

    private void fireShot() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw());
        Vec3 origin = new Vec3(getX(), telegraphFloorY() + SHOT_HEIGHT, getZ()).add(dir.scale(MUZZLE_OFFSET));
        int lifetime = Mth.ceil(telegraphLength() / (BEAM_SPEED / 20.0)) + 2;
        EnemyProjectiles.spawn(server, this, origin, dir, BEAM_SPEED, ProjectileColor.ORANGE, BEAM_DAMAGE,
                KcIds.ATK_CURSOR_BEAM, lifetime);
        playEnemySound(SoundEvents.SHULKER_SHOOT, 0.7f, 1.5f);
    }

    // ---------------------------------------------------------------- blink

    /** A hover spot 8-12 blocks from the target: loaded, over solid floor or level with the target where that is far below, free of blocks, with line of sight. */
    private @Nullable Vec3 findBlinkSpot(Player player) {
        Vec3 eye = player.getEyePosition();
        for (int i = 0; i < BLINK_ATTEMPTS; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            double dist = BLINK_MIN + this.random.nextDouble() * (BLINK_MAX - BLINK_MIN);
            double x = player.getX() + Math.cos(angle) * dist;
            double z = player.getZ() + Math.sin(angle) * dist;
            if (!level().isLoaded(BlockPos.containing(x, player.getY(), z))) continue;
            double floor = findFloorY(x, player.getY() + 2.5, z, 8);
            // High up on decks and ledges its shots would pass under everybody's feet.
            boolean high = Double.isNaN(floor) || this.footing - floor > DEEP;
            if (high) floor = this.footing;
            Vec3 spot = new Vec3(x, floor + HOVER_HEIGHT, z);
            AABB box = getDimensions(getPose()).makeBoundingBox(spot);
            if (!level().noCollision(this, box)) continue;
            // Line of sight from the body and along the shot height, so the line is not painted into a wall.
            if (blocked(spot.add(0, getBbHeight() * 0.5, 0), eye)) continue;
            if (blocked(new Vec3(x, floor + SHOT_HEIGHT, z), new Vec3(player.getX(), floor + SHOT_HEIGHT, player.getZ()))) continue;
            this.aloft = high;
            return spot;
        }
        return null;
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity) this))
                .getType() != HitResult.Type.MISS;
    }

    private void blinkTo(Vec3 spot) {
        Vec3 old = position();
        if (level() instanceof ServerLevel server) {
            double half = getBbHeight() * 0.5;
            Vec3 delta = spot.subtract(old);
            int steps = Math.max(1, (int) (delta.length() / 0.5));
            for (int i = 0; i <= steps; i++) {
                Vec3 p = old.add(delta.scale(i / (double) steps));
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + half, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            server.sendParticles(ParticleTypes.PORTAL, old.x, old.y + half, old.z, 16, 0.2, 0.5, 0.2, 0.3);
            server.sendParticles(ParticleTypes.PORTAL, spot.x, spot.y + half, spot.z, 16, 0.2, 0.5, 0.2, 0.3);
        }
        playEnemySound(SoundEvents.ENDERMAN_TELEPORT, 0.6f, 1.6f);
        teleportTo(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        this.hoverFloorY = spot.y - HOVER_HEIGHT;
        playEnemySound(SoundEvents.ENDERMAN_TELEPORT, 0.6f, 1.6f);
    }
}
