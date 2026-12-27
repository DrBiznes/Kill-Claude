package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.ProjectileColor;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ping: a small bead that hovers over you in a loose flock (docs/ENEMIES.md §4). The flock takes turns: one slow orange shot
 * at a time, however many there are. The one that fired sinks down, tired, to where a sword reaches it.
 */
public class PingEntity extends FlyerEntity {
    public static final double MAX_HP = 8;
    public static final float SHOT_DAMAGE = 1.6f;
    public static final ResourceLocation ATTACK = KcIds.id("ping_shot");

    /** One shot each this many ticks for a whole flock, for each player. */
    public static final int TURN = 30;
    /** How high over your feet it hovers, and how low it sinks after its shot. */
    public static final double HIGH = 3.0, LOW = 0.9;
    private static final double SHOT_SPEED = 9;
    private static final double NEAR = 3.5, SPREAD = 2.5, RANGE = 14;
    private static final double SPEED = 0.26;
    private static final int TIRED_TICKS = 36, REST_TICKS = 50;

    /** When the next shot at a player may be announced. */
    private static final Map<Player, Long> TURNS = new WeakHashMap<>();

    private Vec3 aim = Vec3.ZERO;
    private int readyAt;

    public PingEntity(EntityType<? extends PingEntity> type, Level level) {
        super(type, level);
        this.readyAt = this.random.nextInt(REST_TICKS);
    }

    @Override
    protected String attackName() {
        return "shot";
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.PING_SHOT_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return 0.16f;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                hover();
                if (player != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> {
                if (player == null) {
                    setEnemyState(EnemyState.IDLE);
                    return;
                }
                glideTo(place(player, NEAR + Math.floorMod(getId() * 7, 10) / 10.0 * SPREAD, footing(player) + HIGH), SPEED);
                look(player.getEyePosition());
                if (this.tickCount >= this.readyAt && !isFlung() && distanceTo(player) < RANGE && hasLineOfSight(player) && takeTurn(player)) aimAt(player);
            }
            case TELEGRAPH -> {
                hover();
                faceYaw(aimYaw());
                if (ticks >= telegraphDuration()) {
                    setEnemyState(EnemyState.ATTACK);
                    triggerAction("attack_shot");
                    shoot();
                }
            }
            case ATTACK -> {
                if (ticks >= 4) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                if (player != null) glideTo(new Vec3(getX(), footing(player) + LOW, getZ()), SPEED);
                if (ticks >= TIRED_TICKS) {
                    this.readyAt = this.tickCount + REST_TICKS + this.random.nextInt(20);
                    setEnemyState(EnemyState.MOVE);
                }
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private boolean takeTurn(Player player) {
        long now = level().getGameTime();
        Long next = TURNS.get(player);
        // A turn far ahead was given in another world, whose clock says something else.
        if (next != null && now < next && next - now <= TURN) return false;
        TURNS.put(player, now + TURN);
        return true;
    }

    private void aimAt(Player player) {
        // Where you stand now, not where you will be: one step is enough.
        this.aim = player.position().add(0, player.getBbHeight() * 0.5, 0);
        Vec3 way = this.aim.subtract(position());
        lockTelegraph(yawOf(way.x, way.z), (float) Math.max(0.5, Math.hypot(way.x, way.z)), footing(player));
        faceYaw(aimYaw());
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_shot");
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.7f, 1.6f);
    }

    private void shoot() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = getBoundingBox().getCenter();
        Vec3 way = this.aim.subtract(from).normalize();
        EnemyProjectiles.spawn(server, this, from.add(way.scale(0.4)), way, SHOT_SPEED, ProjectileColor.ORANGE, SHOT_DAMAGE, ATTACK, 60);
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.9f, 2.0f);
    }

    private void look(Vec3 at) {
        faceYaw(yawOf(at.x - getX(), at.z - getZ()));
    }
}
