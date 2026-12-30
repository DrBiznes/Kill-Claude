package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Digger, from The Sandbox: a toy spade that swims under the sand towards you, a bump with a handle on it, and comes up where you stand
 * (docs/ENEMIES.md §4). Keep moving, or stand on something it can't dig through: there it has to climb out and walk. After its
 * jump it stands about for a while.
 */
public class DiggerEntity extends KcEnemyEntity {
    public static final double MAX_HP = 30;
    public static final double MOVE_SPEED = 0.27;
    public static final float RISE_DAMAGE = 3f;
    public static final double RADIUS = 1.5;
    public static final ResourceLocation ATTACK = KcIds.id("digger_rise");
    /** Paths, decks, walls: whoever stands on these is safe from it. */
    public static final TagKey<Block> TOO_HARD = TagKey.create(Registries.BLOCK, KcIds.id("too_hard_to_dig"));

    /** {@code WALKING} is a part of its speed under the ground. */
    private static final double WALKING = 0.5, REACH = 0.7, TALL = 1.6;
    private static final int RISE_TICK = 2, ATTACK_TICKS = 12, REST_TICKS = 40, REST_MORE = 12, REPATH = 5;
    private static final EntityDimensions BUMP = EntityDimensions.fixed(0.8f, 0.45f);
    private static final RawAnimation SWIMS = RawAnimation.begin().thenLoop("move");

    /** Its whole body is out: it rests, or the ground is too hard. */
    private static final EntityDataAccessor<Boolean> DATA_OUT = SynchedEntityData.defineId(DiggerEntity.class, EntityDataSerializers.BOOLEAN);

    private int repathIn;
    private int restTicks;

    public DiggerEntity(EntityType<? extends DiggerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OUT, true);
    }

    public boolean isOut() {
        return this.entityData.get(DATA_OUT);
    }

    protected void comeOut(boolean out) {
        if (isOut() == out) return;
        this.entityData.set(DATA_OUT, out);
        spray(out ? 14 : 10);
        playEnemySound(SoundEvents.SAND_BREAK, 0.8f, out ? 1.1f : 0.7f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(DATA_OUT)) refreshDimensions();
    }

    /** Only the bump is there to be hit while it digs. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isOut() ? super.getDefaultDimensions(pose) : BUMP;
    }

    @Override
    public boolean isPushable() {
        return isOut() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (isOut()) super.pushEntities();
    }

    @Override
    protected String attackName() {
        return "rise";
    }

    @Override
    protected RawAnimation restAnimation() {
        return isOut() ? super.restAnimation() : SWIMS;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.DIGGER_RISE_TELEGRAPH;
    }

    /** A fan all the way round is a disc. */
    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.FAN;
    }

    @Override
    public float telegraphHalfWidth() {
        return 180;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                comeOut(true);
                if (this.target != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> hunt();
            case TELEGRAPH -> {
                stand();
                if (ticks % 4 == 1) spray(4);
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_rise");
            }
            case ATTACK -> {
                stand();
                if (ticks == RISE_TICK) rise();
                if (ticks < ATTACK_TICKS) return;
                this.restTicks = REST_TICKS + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                getNavigation().stop();
                if (ticks >= this.restTicks) setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    private void stand() {
        getNavigation().stop();
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.4, v.y, v.z * 0.4);
    }

    private void hunt() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        if (onGround()) comeOut(hard(this.getX(), this.getY(), this.getZ()));
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (!isOut() && away < REACH && Math.abs(player.getY() - getY()) < 1.3 && onGround()) {
            lockTelegraph(getYRot(), (float) RADIUS, getY());
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_rise");
            playEnemySound(SoundEvents.SAND_STEP, 1.4f, 0.6f);
            return;
        }
        if (!isOut() && this.tickCount % 3 == 0) spray(2);
        if (away < 3) {
            // The navigator stops within a block of its goal, just out of reach.
            getNavigation().stop();
            // Somebody on hard ground is waited for beside it.
            if (away > REACH * 0.5 && (isOut() || !hard(player.getX(), player.getY(), player.getZ()))) getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), isOut() ? WALKING : 1.0);
        } else if (--this.repathIn <= 0) {
            this.repathIn = REPATH;
            getNavigation().moveTo(player, isOut() ? WALKING : 1.0);
        }
    }

    /** What lies under these feet. In the air it is what they jumped from, two blocks down at most. */
    protected boolean hard(double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y - 0.1, z);
        for (int i = 0; i < 3; i++, at = at.below()) {
            BlockState state = level().getBlockState(at);
            if (!state.getCollisionShape(level(), at).isEmpty()) return state.is(TOO_HARD);
        }
        return false;
    }

    private void rise() {
        comeOut(true);
        spray(30);
        playEnemySound(SoundEvents.SAND_BREAK, 1.4f, 0.5f);
        playEnemySound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8f, 1.1f);
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 to = player.position().subtract(position());
            if (to.horizontalDistance() > RADIUS + 0.15 || to.y > TALL || to.y < -1) continue;
            Vec3 out = to.horizontalDistance() < 0.05 ? Vec3.ZERO : to.multiply(1, 0, 1).normalize().scale(0.2);
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, RISE_DAMAGE).knockback(out.add(0, 0.55, 0)));
        }
    }

    /** Of whatever it digs in. */
    protected void spray(int count) {
        if (!(level() instanceof ServerLevel server)) return;
        BlockState ground = getBlockStateOn();
        if (!ground.isAir()) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.15, getZ(), count, 0.35, 0.1, 0.35, 0.1);
    }
}
