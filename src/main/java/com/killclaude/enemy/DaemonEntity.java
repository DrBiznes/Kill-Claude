package com.killclaude.enemy;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Daemon: hides behind the others and plugs a cable into up to three of them: they take half damage while it lives
 * (docs/ENEMIES.md §4). It does nothing to you itself. Follow a cable back and it is the best target in the room.
 */
public class DaemonEntity extends FlyerEntity {
    public static final double MAX_HP = 30;
    public static final double LETS_THROUGH = 0.5;
    public static final int CABLES = 3;

    /** How near a friend has to be to get a cable, and how far one stretches. */
    private static final double REACH = 11, STRETCH = 15;
    private static final double BACK = 5, FROM_PLAYER = 9, HIGH = 2.2, SPEED = 0.17;
    private static final int PLUG_TICK = 2, LINK_TICKS = 10;
    private static final int REST_TICKS = 60;
    private static final RawAnimation ANIM_LINKED = RawAnimation.begin().thenLoop("linked");

    private static final List<EntityDataAccessor<Integer>> DATA_FRIENDS = List.of(
            SynchedEntityData.defineId(DaemonEntity.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(DaemonEntity.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(DaemonEntity.class, EntityDataSerializers.INT));

    /** Whose cable each of them hangs on. Server only. */
    private static final Map<LivingEntity, DaemonEntity> GUARDED = new WeakHashMap<>();

    private final List<KcEnemyEntity> friends = new ArrayList<>();
    private int readyAt = 10;

    public DaemonEntity(EntityType<? extends DaemonEntity> type, Level level) {
        super(type, level);
    }

    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.damage() != null && guard(ctx.owner()) != null) ctx.damage().amount *= LETS_THROUGH;
        });
    }

    /** Server: the Daemon whose cable is in this enemy, or null. */
    public static @Nullable DaemonEntity guard(LivingEntity enemy) {
        DaemonEntity daemon = GUARDED.get(enemy);
        return daemon != null && daemon.isAlive() && !daemon.isRemoved() && daemon.friends.contains(enemy) ? daemon : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        for (EntityDataAccessor<Integer> friend : DATA_FRIENDS) builder.define(friend, -1);
    }

    /** Whoever hangs on it, on both sides. */
    public List<Entity> friends() {
        List<Entity> out = new ArrayList<>();
        if (!isAlive()) return out;
        for (EntityDataAccessor<Integer> data : DATA_FRIENDS) {
            Entity friend = this.entityData.get(data) < 0 ? null : level().getEntity(this.entityData.get(data));
            if (friend != null && friend.isAlive()) out.add(friend);
        }
        return out;
    }

    @Override
    protected String attackName() {
        return "link";
    }

    @Override
    protected RawAnimation restAnimation() {
        return this.entityData.get(DATA_FRIENDS.get(0)) >= 0 ? ANIM_LINKED : super.restAnimation();
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.DAEMON_LINK_TELEGRAPH;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        if (this.friends.removeIf(f -> !f.isAlive() || f.isRemoved() || f.level() != level() || f.distanceToSqr(this) > STRETCH * STRETCH)) publish();
        switch (state) {
            case IDLE, MOVE -> {
                hide();
                if (this.tickCount < this.readyAt || this.friends.size() >= CABLES || isFlung() || candidates().isEmpty()) return;
                setEnemyState(EnemyState.TELEGRAPH);
                triggerAction("telegraph_link");
                playEnemySound(SoundEvents.BEACON_AMBIENT, 1f, 1.8f);
            }
            case TELEGRAPH -> {
                hover();
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_link");
            }
            case ATTACK -> {
                if (ticks == PLUG_TICK) plugIn();
                if (ticks < LINK_TICKS) return;
                this.readyAt = this.tickCount + REST_TICKS;
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.MOVE);
        }
    }

    /** Nearest first. A boss needs no help, another Daemon can't have any, and one cable each is enough. */
    private List<KcEnemyEntity> candidates() {
        return level().getEntitiesOfClass(KcEnemyEntity.class, getBoundingBox().inflate(REACH), e -> e != this && e.isAlive() && !(e instanceof DaemonEntity)
                && EnemyEntities.of(e.getType()) instanceof Enemy<?> entry && entry.cost() > 0 && guard(e) == null && distanceToSqr(e) < REACH * REACH)
                .stream().sorted(Comparator.comparingInt(DaemonEntity::worth).reversed().thenComparingDouble(this::distanceToSqr)).toList();
    }

    /** The strong ones are worth a cable more than the crowd. */
    private static int worth(KcEnemyEntity friend) {
        Enemy<?> entry = EnemyEntities.of(friend.getType());
        return entry == null || entry.has(Tag.FODDER) ? 0 : 1;
    }

    private void plugIn() {
        for (KcEnemyEntity friend : candidates()) {
            if (this.friends.size() >= CABLES) break;
            this.friends.add(friend);
            GUARDED.put(friend, this);
            if (level() instanceof ServerLevel server) {
                Vec3 at = friend.getBoundingBox().getCenter();
                server.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, 0.2, 0.3, 0.2, 0.05);
            }
        }
        publish();
        playEnemySound(SoundEvents.LEVER_CLICK, 1f, 1.4f);
    }

    private void publish() {
        for (int i = 0; i < CABLES; i++) this.entityData.set(DATA_FRIENDS.get(i), i < this.friends.size() ? this.friends.get(i).getId() : -1);
    }

    /** Behind its friends, seen from the player. Alone, just away. */
    private void hide() {
        Player player = this.target;
        if (player == null) {
            hover();
            return;
        }
        Vec3 middle = position();
        if (!this.friends.isEmpty()) {
            middle = Vec3.ZERO;
            for (KcEnemyEntity friend : this.friends) middle = middle.add(friend.position().scale(1.0 / this.friends.size()));
        }
        Vec3 out = middle.subtract(player.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.01 ? dirOfYaw(getYRot()).scale(-1) : out.normalize();
        double far = Math.max(FROM_PLAYER, middle.subtract(player.position()).horizontalDistance() + (this.friends.isEmpty() ? 0 : BACK));
        glideTo(new Vec3(player.getX() + out.x * far, footing(player) + HIGH, player.getZ() + out.z * far), SPEED);
        faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
    }
}
