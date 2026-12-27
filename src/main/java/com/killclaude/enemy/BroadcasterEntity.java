package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Broadcaster: walks slowly and sends a ring of shots all the way round, with one gap in it (docs/ENEMIES.md §4). The gap is
 * beside you, never where you stand: the floor shows it before the ring leaves. Takes over from the Spinner, on layers that have none.
 */
public class BroadcasterEntity extends KcEnemyEntity {
    public static final double MAX_HP = 70;
    public static final double MOVE_SPEED = 0.13;
    public static final float RING_DAMAGE = 2f;
    public static final ResourceLocation ATTACK = KcIds.id("broadcaster_ring");

    /** Half the gap, and how far from you its middle is, in degrees. */
    static final float GAP = 22, BESIDE = 38;
    private static final int SHOTS = 28;
    private static final double SHOT_SPEED = 7, SHOT_HEIGHT = 0.9, MUZZLE = 0.8;
    /** 14 blocks. No two rings are out at once, so the cap on shots holds. */
    private static final int SHOT_TICKS = 40;
    private static final float SHOWN = 5;
    private static final double RANGE = 14, CLOSE = 5;
    private static final int EVERY = 60, HORNS_OPEN = 2, ATTACK_TICKS = 10;
    private static final int REPATH = 10;

    private int side = 1;
    private int readyAt = 20;
    private int repathIn;

    public BroadcasterEntity(EntityType<? extends BroadcasterEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String attackName() {
        return "ring";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.BROADCASTER_RING_TELEGRAPH;
    }

    /** Everything but the gap. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return 180 - GAP;
    }

    /** Where the middle of the gap is. The telegraph is aimed the other way. */
    float gapYaw() {
        return aimYaw() + 180;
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
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_ring");
            }
            case ATTACK -> {
                if (ticks == HORNS_OPEN) ring();
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + EVERY - telegraphDuration() - ATTACK_TICKS;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void approach() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && onGround() && hasLineOfSight(player)) {
            getNavigation().stop();
            float toYou = away < 0.01 ? getYRot() : yawOf(dx, dz);
            lockTelegraph(toYou + BESIDE * this.side + 180, SHOWN, getY());
            this.side = -this.side;
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_ring");
            playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.2f, 0.8f);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        if (away > CLOSE || !hasLineOfSight(player)) getNavigation().moveTo(player, 1.0);
        else getNavigation().stop();
    }

    private void ring() {
        if (!(level() instanceof ServerLevel server)) return;
        float width = 360 - GAP * 2;
        for (int i = 0; i < SHOTS; i++) {
            Vec3 dir = dirOfYaw(gapYaw() + GAP + width * i / (SHOTS - 1));
            Vec3 from = new Vec3(getX(), telegraphFloorY() + SHOT_HEIGHT, getZ()).add(dir.scale(MUZZLE));
            EnemyProjectiles.spawn(server, this, from, dir, SHOT_SPEED, ProjectileColor.ORANGE, RING_DAMAGE, ATTACK, SHOT_TICKS);
        }
        playEnemySound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4f, 0.6f);
    }
}
