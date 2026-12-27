package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Speculator: shoots three times at where you will be if you go on as you are (docs/ENEMIES.md §4). The guess is made when
 * the line appears and never after, so stopping or turning makes all three miss, and running in circles does not.
 */
public class SpeculatorEntity extends KcEnemyEntity {
    public static final double MAX_HP = 35;
    public static final double MOVE_SPEED = 0.24;
    public static final float SHOT_DAMAGE = 2.4f;
    public static final ResourceLocation ATTACK = KcIds.id("speculator_guess");

    private static final String RIGHT = "guess", LEFT = "guess_left";
    /** In blocks a tick, the fastest a shot may be. */
    private static final double SHOT_SPEED = EnemyProjectiles.MAX_SPEED;
    private static final int[] KICKS = {1, 5, 9};
    private static final int ATTACK_TICKS = 12, REST_TICKS = 40, REST_MORE = 25;
    private static final double MUZZLE = 1.1;
    private static final double RANGE = 20, FAR = 13, NEAR = 5;
    private static final int REPATH = 10;
    /** It needs to see someone go for this long before it can guess, or it takes everyone new for standing still. */
    private static final int WATCH_FIRST = 10;
    /** A dash is not how anyone goes on. */
    private static final double FASTEST = 0.4;
    /** Slower than this is standing. */
    private static final double STANDING = 0.03;

    private final Vec3[] guesses = new Vec3[KICKS.length];
    private @Nullable Player watched;
    private Vec3 lastSeen = Vec3.ZERO;
    /** How the player has been going lately, in blocks a tick. The server isn't told a player's speed, only where they are. */
    private Vec3 pace = Vec3.ZERO;
    private String side = RIGHT;
    private int readyAt = 20;
    private int repathIn;

    public SpeculatorEntity(EntityType<? extends SpeculatorEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return RIGHT;
    }

    @Override
    protected List<String> attackNames() {
        return List.of(RIGHT, LEFT);
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.SPECULATOR_GUESS_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return 0.2f;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        watch();
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> stalk();
            case TELEGRAPH -> {
                getNavigation().stop();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + this.side);
            }
            case ATTACK -> {
                for (int i = 0; i < KICKS.length; i++) if (ticks == KICKS[i]) shoot(this.guesses[i]);
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + REST_TICKS + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void watch() {
        Player player = this.target;
        if (player == null) {
            this.watched = null;
            return;
        }
        if (player != this.watched) this.readyAt = Math.max(this.readyAt, this.tickCount + WATCH_FIRST);
        Vec3 now = player.position();
        Vec3 step = now.subtract(this.lastSeen).multiply(1, 0, 1);
        if (player != this.watched || step.length() > 2) this.pace = Vec3.ZERO;
        else this.pace = this.pace.lerp(step, 0.25);
        this.watched = player;
        this.lastSeen = now;
    }

    private void stalk() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        boolean sees = hasLineOfSight(player);
        if (this.tickCount >= this.readyAt && away < RANGE && sees && onGround()) {
            guess(player);
            return;
        }
        if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            if (away > FAR || !sees) getNavigation().moveTo(player, 1.0);
            else if (away < NEAR && away > 0.01) getNavigation().moveTo(getX() - dx / away * 5, getY(), getZ() - dz / away * 5, 1.0);
            else getNavigation().stop();
        }
        if (getNavigation().isDone()) faceYaw(yawOf(dx, dz));
    }

    private void guess(Player player) {
        getNavigation().stop();
        double fast = this.pace.length();
        Vec3 pace = fast < STANDING ? Vec3.ZERO : fast > FASTEST ? this.pace.scale(FASTEST / fast) : this.pace;
        Vec3 now = player.position().add(0, player.getBbHeight() * 0.5, 0);
        Vec3 muzzle = position().add(0, MUZZLE, 0);
        for (int i = 0; i < KICKS.length; i++) {
            Vec3 there = now;
            for (int pass = 0; pass < 4; pass++) there = now.add(pace.scale(telegraphDuration() + KICKS[i] + there.distanceTo(muzzle) / SHOT_SPEED));
            this.guesses[i] = there;
        }
        Vec3 middle = this.guesses[1].subtract(position());
        double toward = (player.getX() - getX()) * middle.z - (player.getZ() - getZ()) * middle.x;
        this.side = toward >= 0 ? RIGHT : LEFT;
        float yaw = yawOf(middle.x, middle.z);
        lockTelegraph(yaw, (float) middle.horizontalDistance(), getY());
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + this.side);
        playEnemySound(SoundEvents.NOTE_BLOCK_BELL.value(), 1f, 1.5f);
    }

    private void shoot(@Nullable Vec3 at) {
        if (at == null || !(level() instanceof ServerLevel server)) return;
        Vec3 muzzle = position().add(0, MUZZLE, 0);
        Vec3 way = ProjectilePatterns.aimed(muzzle, at);
        faceYaw(yawOf(way.x, way.z));
        EnemyProjectiles.spawn(server, this, muzzle.add(way.scale(0.5)), way, SHOT_SPEED * 20, ProjectileColor.ORANGE, SHOT_DAMAGE, ATTACK, 60);
        playEnemySound(SoundEvents.STONE_BUTTON_CLICK_ON, 1.2f, 1.7f);
    }
}
