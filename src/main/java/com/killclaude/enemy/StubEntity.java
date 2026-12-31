package com.killclaude.enemy;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.HookTarget;
import com.killclaude.physics.GrabTarget;
import com.killclaude.physics.PhysicsTuning;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Stub, of the branches that lend a tool (docs/ENEMIES.md §4): the Digger's cousin that never comes up to rest. It swims under any floor,
 * comes up under you and is gone again, and nothing hurts it down there. Only its handle shows. Take hold of that with the branch's tool,
 * the Hookshot or Tool Use, and it comes out of the ground and lies there for a while: that is when it can be hurt.
 *
 * <p>No fight buys it, since without a tool nobody could end that fight. A room that lends one asks for it by name ({@code Fight.endsWith}).
 */
public class StubEntity extends DiggerEntity implements HookTarget, GrabTarget {
    public static final double MAX_HP = 24;
    /** How long it lies there once pulled out. */
    public static final int OUT_TICKS = 90;
    private static final int REST_UNDER = 30;
    private static final double TOWARDS = 0.38, UP = 0.62;
    /** Its own moves, over the Digger's: out by the ring, on its side while it lies there, and screwing itself back in. */
    private static final String CTRL_PULLED = "pulled", CTRL_DIG = "dig";
    private static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("stunned");

    /** Pulled out and helpless. */
    private static final EntityDataAccessor<Boolean> DATA_PULLED = SynchedEntityData.defineId(StubEntity.class, EntityDataSerializers.BOOLEAN);

    private int pulledTicks, clinkAt, hookedAt = -100;

    public StubEntity(EntityType<? extends StubEntity> type, Level level) {
        super(type, level);
    }

    /** Has to be asked before the hit lands, as for the Bucket. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof StubEntity stub) || ctx.damage() == null || stub.isPulled()) return;
            ctx.damage().cancelled = true;
            stub.clink();
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PULLED, false);
    }

    /** Out of the ground by somebody's tool, and open to everything until it digs in again. */
    public boolean isPulled() {
        return this.entityData.get(DATA_PULLED);
    }

    private void clink() {
        if (this.tickCount < this.clinkAt || !(level() instanceof ServerLevel server)) return;
        this.clinkAt = this.tickCount + 4;
        playEnemySound(SoundEvents.SHIELD_BLOCK, 0.6f, 1.3f);
        server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.4, getZ(), 5, 0.3, 0.1, 0.3, 0.1);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<StubEntity>(this, CTRL_PULLED, 0, state -> PlayState.STOP)
                .triggerableAnim("pulled", RawAnimation.begin().thenPlay("pulled")));
        // Blended, so that it gets up off its side and doesn't jump there.
        controllers.add(new AnimationController<StubEntity>(this, CTRL_DIG, 3, state -> PlayState.STOP)
                .triggerableAnim("dig", RawAnimation.begin().thenPlay("dig")));
    }

    @Override
    protected RawAnimation restAnimation() {
        return isPulled() ? STUNNED : super.restAnimation();
    }

    @Override
    protected void comeOut(boolean out) {
        if (!out && isOut()) triggerAnim(CTRL_DIG, "dig");
        super.comeOut(out);
    }

    /** It digs through anything: there is no floor it has to walk on. */
    @Override
    protected boolean hard(double x, double y, double z) {
        return false;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        if (isPulled()) {
            getNavigation().stop();
            if (this.tickCount % 6 == 0 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() + 0.2, getZ(), 2, 0.25, 0.1, 0.25, 0.02);
            }
            if (--this.pulledTicks > 0) return;
            this.entityData.set(DATA_PULLED, false);
            setEnemyState(EnemyState.MOVE);
            return;
        }
        if (state == EnemyState.IDLE) {
            // The Digger stands on the sand when it has nobody. This one waits under it.
            getNavigation().stop();
            if (onGround()) comeOut(false);
            if (this.target != null) setEnemyState(EnemyState.MOVE);
            return;
        }
        if (state == EnemyState.RECOVER) {
            getNavigation().stop();
            if (onGround()) comeOut(false);
            if (ticks >= REST_UNDER) setEnemyState(EnemyState.MOVE);
            return;
        }
        super.tickState(state, ticks);
    }

    /**
     * Out it comes, towards whoever pulled.
     *
     * @return false if it is out already
     */
    public boolean pull(ServerPlayer by) {
        if (isPulled() || !isAlive() || getEnemyState() == EnemyState.DYING || getEnemyState() == EnemyState.SPAWNING) return false;
        comeOut(true);
        this.pulledTicks = OUT_TICKS;
        this.entityData.set(DATA_PULLED, true);
        setEnemyState(EnemyState.RECOVER);
        Vec3 to = by.position().subtract(position()).multiply(1, 0, 1);
        Vec3 way = to.lengthSqr() < 0.01 ? Vec3.ZERO : to.normalize().scale(TOWARDS);
        setDeltaMovement(way.x, UP, way.z);
        this.hasImpulse = true;
        this.hurtMarked = true;
        spray(30);
        playEnemySound(SoundEvents.SAND_BREAK, 1.4f, 0.6f);
        playEnemySound(SoundEvents.ITEM_PICKUP, 0.9f, 0.6f);
        // Pulled in the middle of its wind-up, it lets go of that pose.
        stopTriggeredAnim(CTRL_ACTION, "telegraph_rise");
        triggerAnim(CTRL_PULLED, "pulled");
        return true;
    }

    private boolean inGround() {
        return isAlive() && !isPulled() && !isOut();
    }

    // ---- Tool Use -------------------------------------------------------------------------------

    @Override
    public boolean canGrab(Player player) {
        return inGround() && distanceToSqr(player) <= (PhysicsTuning.GRAB_RANGE + 1) * (PhysicsTuning.GRAB_RANGE + 1);
    }

    @Override
    public void grabbed(ServerPlayer player) {
        pull(player);
    }

    // ---- The Hookshot ---------------------------------------------------------------------------

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        if (!pull(player)) return Answer.SLIP;
        this.hookedAt = this.tickCount;
        return Answer.HOLD;
    }

    @Override
    public boolean canHook(Player player) {
        return inGround() && distanceToSqr(player) <= HookMotion.RANGE * HookMotion.RANGE;
    }

    @Override
    public boolean comesToYou() {
        return true;
    }

    @Override
    public Vec3 aimPoint() {
        return position().add(0, getBbHeight() * 0.5, 0);
    }

    @Override
    public Vec3 hookPoint() {
        return aimPoint();
    }

    /** For the moment it flies out, so that the chain is seen to have done it. */
    @Override
    public boolean holdsHook() {
        return this.tickCount - this.hookedAt < 8;
    }
}
