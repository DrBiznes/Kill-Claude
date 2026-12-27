package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Evictor, from The Cache: a hermit crab in a filing box (docs/ENEMIES.md §4). It takes the nearest loose thing, a light crate or
 * barrel or something lying about, carries it over its head and throws it at you. Hit, it drops it. With nothing to carry it pinches.
 *
 * <p>In Finders Keepers it is the thief: see {@link #steal}.
 */
public class EvictorEntity extends KcEnemyEntity {
    public static final double MAX_HP = 16;
    public static final double MOVE_SPEED = 0.27;
    public static final float PINCH_DAMAGE = 1.6f;
    public static final ResourceLocation ATTACK = KcIds.id("evictor_throw"), PINCH = KcIds.id("evictor_pinch");

    private static final double SEES = 12, TAKES = 1.5, THROWS = 6.5, NEAREST = 2, PINCHES = 1.5, REACH = 1.9, OVER = 0.55;
    /** Blocks a second: a crate of mass 1 does 3 then (PhysicsDamage). */
    private static final double THROW_SPEED = 9;
    private static final int LOOKS = 10, REPATH = 6, DROPPED = 50, REST = 30, ATTACK_TICKS = 8, GIVES_UP = 100;

    private static final EntityDataAccessor<Boolean> DATA_THROWS = SynchedEntityData.defineId(EvictorEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable ItemEntity item;
    private @Nullable UUID body;
    /** Has it yet, or is only on the way there. */
    private boolean carries;
    private boolean tookMoney;
    private int since, takesAt, readyAt, repathIn;
    private Vec3 aim = Vec3.ZERO;

    private List<Vec3> holes = List.of();
    private Consumer<ItemEntity> gone = thing -> {};

    public EvictorEntity(EntityType<? extends EvictorEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Makes it a thief: it only wants things lying about, doesn't attack while it carries one, and runs to the nearest of the holes with it.
     *
     * @param gone told of the thing it got away with, just before both are gone
     */
    public void steal(List<Vec3> holes, Consumer<ItemEntity> gone) {
        this.holes = List.copyOf(holes);
        this.gone = gone;
    }

    public boolean isCarrying() {
        return this.carries;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_THROWS, false);
    }

    private boolean isThrowing() {
        return this.entityData.get(DATA_THROWS);
    }

    @Override
    protected String attackName() {
        return "throw";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("throw", "pinch");
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return isThrowing() ? EnemyTimings.EVICTOR_THROW_TELEGRAPH : EnemyTimings.EVICTOR_PINCH_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return isThrowing() ? TelegraphShape.LINE : TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return isThrowing() ? 0.5f : 50;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        hold();
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> move();
            case TELEGRAPH -> {
                getNavigation().stop();
                faceYaw(aimYaw());
                if (isThrowing() && !this.carries) {
                    // Somebody hit it.
                    setEnemyState(EnemyState.RECOVER);
                    return;
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction(isThrowing() ? "attack_throw" : "attack_pinch");
                if (isThrowing()) hurl();
                else pinch();
            }
            case ATTACK -> {
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + REST;
                setEnemyState(EnemyState.MOVE);
            }
            case RECOVER -> {
                if (ticks >= 10) setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void move() {
        Player player = this.target;
        if (this.carries && !this.holes.isEmpty()) {
            run();
            return;
        }
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double away = distanceTo(player);
        if (!this.carries) {
            if (!wants() && this.tickCount >= this.takesAt && this.tickCount % LOOKS == 0) look();
            if (wants()) {
                fetch();
                return;
            }
        } else if (this.tickCount >= this.readyAt && away < THROWS && onGround() && hasLineOfSight(player)) {
            begin(player, true);
            return;
        }
        if (!this.carries && this.tickCount >= this.readyAt && away < PINCHES + 0.3 && Math.abs(player.getY() - getY()) < 1) {
            begin(player, false);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        if (away < (this.carries ? NEAREST : 1)) getNavigation().stop();
        else getNavigation().moveTo(player, 1.0);
    }

    private void begin(Player player, boolean throwing) {
        this.entityData.set(DATA_THROWS, throwing);
        this.aim = player.position();
        Vec3 way = this.aim.subtract(position());
        lockTelegraph(yawOf(way.x, way.z), throwing ? (float) way.horizontalDistance() + 0.5f : (float) REACH, floorBelow());
        faceYaw(aimYaw());
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction(throwing ? "telegraph_throw" : "telegraph_pinch");
        playEnemySound(throwing ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, 0.5f, 1.8f);
    }

    // ---- What it carries

    private boolean wants() {
        return this.item != null || this.body != null;
    }

    private Vec3 over() {
        return position().add(0, getBbHeight() + OVER, 0);
    }

    private void look() {
        if (!(level() instanceof ServerLevel server)) return;
        List<EvictorEntity> others = level().getEntitiesOfClass(EvictorEntity.class, getBoundingBox().inflate(SEES * 2), e -> e != this);
        ItemEntity thing = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SEES, 3, SEES), i -> loose(i) && others.stream().noneMatch(e -> e.item == i))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        double nearest = thing == null ? SEES * SEES : distanceToSqr(thing);
        this.item = thing;
        this.since = this.tickCount;
        if (!this.holes.isEmpty()) return;
        for (SableBridge.Body b : SableBridge.bodies(server)) {
            double far = b.position().distanceToSqr(position());
            if (far >= nearest || Math.abs(b.position().y - getY()) > 2 || !light(server, b) || others.stream().anyMatch(e -> b.id().equals(e.body))) continue;
            nearest = far;
            this.body = b.id();
            this.item = null;
        }
    }

    /** Nobody's in particular, and not one that is on its way to somebody or only on show. */
    private static boolean loose(ItemEntity thing) {
        // Tokens of the run are never picked up like items: they fly to whoever is near (Tokens).
        if (isMoney(thing)) return thing.isAlive() && thing.tickCount >= ItemTuning.COIN_FREE_TICKS;
        return thing.isAlive() && thing.getOwner() == null && thing.getTarget() == null && !thing.hasPickUpDelay() && !thing.isNoGravity();
    }

    private static boolean isMoney(ItemEntity thing) {
        return thing.getItem().is(ItemModule.TOKEN_COIN.get());
    }

    /** Nobody takes it out of its claws, and Tokens stay what they are. */
    private static void keep(ItemEntity thing, int ticks) {
        if (!isMoney(thing)) thing.setPickUpDelay(ticks);
    }

    private static boolean light(ServerLevel server, SableBridge.Body b) {
        return !b.pinned() && b.mass() <= PhysicsTuning.LIFT_MASS && b.box().getSize() < 1.6 && !KinematicMover.isPlatform(server, b.id()) && !GrabController.isHeld(b.id());
    }

    private void fetch() {
        Vec3 at = this.item != null ? this.item.position() : level() instanceof ServerLevel server ? SableBridge.position(server, this.body) : null;
        if (at == null || this.item != null && !this.item.isAlive() || this.tickCount - this.since > GIVES_UP) {
            letGo();
            return;
        }
        if (at.subtract(position()).horizontalDistance() < TAKES && Math.abs(at.y - getY()) < 2) {
            getNavigation().stop();
            this.carries = true;
            this.readyAt = this.tickCount + 15;
            if (this.item != null) {
                this.tookMoney |= isMoney(this.item);
                keep(this.item, 20);
            }
            playEnemySound(SoundEvents.ITEM_PICKUP, 0.7f, 0.7f);
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        getNavigation().moveTo(at.x, at.y, at.z, 1.0);
        if (getNavigation().isDone()) getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0);
    }

    /** Once a tick, over its head. */
    private void hold() {
        if (!this.carries) return;
        if (this.item != null) {
            if (!this.item.isAlive()) {
                letGo();
                return;
            }
            this.item.setPos(over());
            this.item.setDeltaMovement(Vec3.ZERO);
            keep(this.item, 10);
            this.item.hasImpulse = true;
        } else if (this.body != null && level() instanceof ServerLevel server) {
            SableBridge.Body b = SableBridge.info(server, this.body);
            // Torn out of its claws, or somebody's Tool Use has it.
            if (b == null || !light(server, b) || b.position().distanceTo(over()) > 4) {
                letGo();
                return;
            }
            Vec3 gap = over().add(0, 0.2, 0).subtract(b.position()).scale(8);
            SableBridge.steer(server, this.body, gap.length() > 8 ? gap.normalize().scale(8) : gap, 0.8, true, 0.5);
        }
    }

    private void letGo() {
        if (this.carries && this.item != null && this.item.isAlive()) keep(this.item, 5);
        this.item = null;
        this.body = null;
        this.carries = false;
        this.takesAt = this.tickCount + DROPPED;
    }

    private void hurl() {
        if (!(level() instanceof ServerLevel server)) return;
        playEnemySound(SoundEvents.SNOWBALL_THROW, 1f, 0.6f);
        if (this.body != null) {
            Vec3 at = SableBridge.position(server, this.body);
            if (at != null) SableBridge.steer(server, this.body, toss(at, this.aim.add(0, 0.9, 0), -SableBridge.gravity(server).y), 1, true, 0);
        } else if (this.item != null) {
            // A drawer of its box, and what it took rides on it.
            ParcelEntity.lob(server, this, over(), this.aim, ATTACK);
            Vec3 way = this.aim.subtract(this.item.position()).scale(1.0 / ParcelEntity.FLIGHT_TICKS);
            this.item.setDeltaMovement(way.x, 0.3, way.z);
            this.item.hasImpulse = true;
        }
        letGo();
    }

    /** The flat one of the two ways to throw it there, or as far as it goes. */
    private static Vec3 toss(Vec3 from, Vec3 to, double gravity) {
        Vec3 flat = to.subtract(from).multiply(1, 0, 1);
        double x = Math.max(0.1, flat.length()), y = to.y - from.y, v = THROW_SPEED * THROW_SPEED, g = Math.max(0.1, gravity);
        double root = v * v - g * (g * x * x + 2 * y * v);
        double angle = root < 0 ? Math.PI / 4 : Math.atan((v - Math.sqrt(root)) / (g * x));
        return flat.scale(Math.cos(angle) * THROW_SPEED / x).add(0, Math.sin(angle) * THROW_SPEED, 0);
    }

    private void pinch() {
        playEnemySound(SoundEvents.PLAYER_ATTACK_WEAK, 1f, 1.5f);
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            if (!isValidTarget(player) || to.horizontalDistance() > REACH + 0.15 || Math.abs(to.y) > 1.2) continue;
            if (to.horizontalDistance() > 0.3 && to.multiply(1, 0, 1).normalize().dot(dir) < Math.cos(Math.toRadians(55))) continue;
            Combat.api().damage(DamageEvent.of(this, player, PINCH, DamageEvent.Kind.MELEE, PINCH_DAMAGE).knockback(dir.scale(0.2).add(0, 0.1, 0)));
        }
    }

    private void run() {
        Vec3 hole = this.holes.stream().min(Comparator.comparingDouble(h -> h.distanceToSqr(position()))).orElseThrow();
        if (hole.distanceTo(position()) < 1.3) {
            ItemEntity thing = this.item;
            letGo();
            if (thing != null) {
                this.gone.accept(thing);
                thing.discard();
            }
            playEnemySound(SoundEvents.CHEST_CLOSE, 0.8f, 1.4f);
            discard();
            return;
        }
        if (--this.repathIn > 0) return;
        this.repathIn = REPATH;
        getNavigation().moveTo(hole.x, hole.y, hole.z, 1.0);
        if (getNavigation().isDone()) getMoveControl().setWantedPosition(hole.x, hole.y, hole.z, 1.0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean applied = super.hurt(source, amount);
        if (applied && !level().isClientSide && this.carries && isAlive()) letGo();
        return applied;
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel server) {
            letGo();
            // A little more than it took.
            if (this.tookMoney) {
                ItemEntity more = new ItemEntity(server, getX(), getY() + 0.5, getZ(), new ItemStack(ItemModule.TOKEN_COIN.get()));
                more.setNeverPickUp();
                server.addFreshEntity(more);
            }
            this.tookMoney = false;
        }
        super.die(source);
    }
}
