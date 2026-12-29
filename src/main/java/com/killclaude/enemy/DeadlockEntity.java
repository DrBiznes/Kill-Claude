package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.SableBridge;
import com.killclaude.combat.ProjectileColor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Deadlock, from The Frontier (docs/layers/frontier/README.md §6d, there still under its first name): a gunslinger that walks up,
 * stops, and stands quite still with a white line to where you are. After 1.2 seconds it fires once along that line, fast. Hit it
 * while it waits and it fumbles: no shot, and two seconds before it has itself together. So shoot first, step off the line, or
 * step behind anything. On the Cursor's model in leather brown until it has its own.
 */
public class DeadlockEntity extends KcEnemyEntity {
    public static final double MAX_HP = 30;
    public static final double MOVE_SPEED = 0.26;
    public static final float SHOT_DAMAGE = 4f;
    /** Blocks a second: across its whole range in under half a second. */
    public static final double SHOT_SPEED = 40;
    public static final int FUMBLE_TICKS = 40;
    public static final ResourceLocation ATTACK = KcIds.id("deadlock_shot");

    /** It draws from this near, walks up to here if it has to, and its shot goes this far. */
    private static final double RANGE = 14, NEAR = 8, LINE_LENGTH = 24;
    private static final double SHOT_HEIGHT = 1.0, MUZZLE = 0.6;
    private static final int ATTACK_TICKS = 8, RECOVER_TICKS = 20, REST = 40, REST_MORE = 20, REPATH = 8;

    private int readyAt, repathIn;
    private boolean fumbled;

    public DeadlockEntity(EntityType<? extends DeadlockEntity> type, Level level) {
        super(type, level);
        this.readyAt = 10 + this.random.nextInt(REST);
    }

    /** A hit while it waits makes it fumble. Asked here because a hit that only sets health never reaches {@link #hurt}. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof DeadlockEntity deadlock) || deadlock.getEnemyState() != EnemyState.TELEGRAPH || ctx.damage() == null || ctx.damage().cancelled) return;
            if (ctx.damage().attacker instanceof Player && ctx.damage().kind != DamageEvent.Kind.STATUS) deadlock.fumble();
        });
    }

    @Override
    protected String attackName() {
        return "draw";
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.DEADLOCK_DRAW_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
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
                // Locked, and it does not move a finger.
                getNavigation().stop();
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_draw");
                fire();
            }
            case ATTACK -> {
                if (ticks >= ATTACK_TICKS) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                getNavigation().stop();
                if (this.fumbled && ticks % 10 == 1 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight(), getZ(), 4, 0.3, 0.1, 0.3, 0.05);
                if (ticks < (this.fumbled ? FUMBLE_TICKS : RECOVER_TICKS)) return;
                this.fumbled = false;
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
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
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        boolean sees = sees(player);
        if (this.tickCount >= this.readyAt && away <= RANGE && sees) {
            begin(player);
            return;
        }
        if (away <= NEAR && sees) {
            getNavigation().stop();
            faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
        } else if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            getNavigation().moveTo(player, 1.0);
        }
    }

    /** Along the height its shot flies at, so that it never draws on somebody behind a crate. */
    private boolean sees(Player player) {
        Vec3 from = new Vec3(getX(), getY() + SHOT_HEIGHT, getZ()), to = new Vec3(player.getX(), player.getY() + SHOT_HEIGHT, player.getZ());
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** The line is to where the player stands now, and stays there. */
    private void begin(Player player) {
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 1.0e-6 ? getYRot() : yawOf(dx, dz);
        double floor = floorBelow();
        Vec3 dir = dirOfYaw(yaw), from = new Vec3(getX(), floor + SHOT_HEIGHT, getZ());
        BlockHitResult wall = level().clip(new ClipContext(from, from.add(dir.scale(LINE_LENGTH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        float length = wall.getType() == HitResult.Type.MISS ? (float) LINE_LENGTH : (float) SableBridge.toWorld(level(), wall.getLocation()).distanceTo(from);
        lockTelegraph(yaw, Math.max(1f, length), floor);
        getNavigation().stop();
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_draw");
        playEnemySound(SoundEvents.CROSSBOW_LOADING_END.value(), 1.0f, 0.7f);
    }

    private void fire() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 dir = dirOfYaw(aimYaw());
        Vec3 origin = new Vec3(getX(), telegraphFloorY() + SHOT_HEIGHT, getZ()).add(dir.scale(MUZZLE));
        int lifetime = Mth.ceil(telegraphLength() / (SHOT_SPEED / 20.0)) + 2;
        EnemyProjectiles.spawn(server, this, origin, dir, SHOT_SPEED, ProjectileColor.ORANGE, SHOT_DAMAGE, ATTACK, lifetime);
        server.sendParticles(ParticleTypes.SMOKE, origin.x, origin.y, origin.z, 6, 0.05, 0.05, 0.05, 0.02);
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.9f);
    }

    /** Hit while it waits: the gun is on the floor, as it were. */
    private void fumble() {
        this.fumbled = true;
        setEnemyState(EnemyState.RECOVER);
        playEnemySound(SoundEvents.ITEM_BREAK, 0.8f, 1.3f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 6, 0.3, 0.2, 0.3, 0.02);
    }
}
