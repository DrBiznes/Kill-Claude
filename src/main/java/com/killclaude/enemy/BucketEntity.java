package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Bucket, from The Sandbox: a crab under an upturned sand bucket (docs/ENEMIES.md §4). Shut, nothing hurts it. It lifts the bucket
 * to throw a ball of wet sand, and then it can be hit. A blast, something thrown at it or a hit that launches knocks the bucket off for good.
 */
public class BucketEntity extends KcEnemyEntity {
    public static final double MAX_HP = 45;
    public static final double MOVE_SPEED = 0.2;
    public static final ResourceLocation ATTACK = KcIds.id("bucket_sand");

    /** Open from this tick of the telegraph until that tick of the throw. */
    private static final int OPENS = 5, SHUTS = 8;
    private static final int THROW_TICK = 2, ATTACK_TICKS = 10;
    private static final double RANGE = 14, FAR = 11, NEAR = 5, CLAW = 0.9;
    private static final int REST = 34, REST_MORE = 20, REPATH = 14;
    /** A push up this strong, in blocks a tick, gets under the rim. */
    private static final double LAUNCH = 0.4;

    private static final EntityDataAccessor<Boolean> DATA_BARE = SynchedEntityData.defineId(BucketEntity.class, EntityDataSerializers.BOOLEAN);

    private int readyAt = 25;
    private int repathIn, clinkAt;
    private int side = 1;

    public BucketEntity(EntityType<? extends BucketEntity> type, Level level) {
        super(type, level);
        if (this.random.nextBoolean()) this.side = -1;
    }

    /** Has to be asked before the hit lands: what reaches {@link #hurt} no longer says what kind it is. */
    static void init() {
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof BucketEntity crab) || ctx.damage() == null || crab.isBare()) return;
            DamageEvent hit = ctx.damage();
            if (hit.kind == DamageEvent.Kind.AREA || hit.kind == DamageEvent.Kind.PHYSICS || hit.knockback.y >= LAUNCH) {
                crab.loseBucket();
            } else if (!crab.isOpen() && hit.kind != DamageEvent.Kind.STATUS) {
                hit.cancelled = true;
                crab.clink();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BARE, false);
    }

    /** Its bucket is gone. */
    public boolean isBare() {
        return this.entityData.get(DATA_BARE);
    }

    /** The bucket is up. */
    public boolean isOpen() {
        return isBare() || getEnemyState() == EnemyState.TELEGRAPH && this.stateTicks >= OPENS || getEnemyState() == EnemyState.ATTACK && this.stateTicks < SHUTS;
    }

    private void loseBucket() {
        this.entityData.set(DATA_BARE, true);
        playEnemySound(SoundEvents.BUCKET_EMPTY, 1.2f, 0.7f);
        playEnemySound(SoundEvents.ANVIL_LAND, 0.4f, 1.9f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_CONCRETE.defaultBlockState()), getX(), getY() + 1, getZ(), 40, 0.35, 0.25, 0.35, 0.3);
        }
    }

    private void clink() {
        if (this.tickCount < this.clinkAt || !(level() instanceof ServerLevel server)) return;
        this.clinkAt = this.tickCount + 4;
        playEnemySound(SoundEvents.SHIELD_BLOCK, 0.6f, 1.7f);
        server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.9, getZ(), 5, 0.4, 0.2, 0.4, 0.1);
    }

    @Override
    protected String attackName() {
        return "throw";
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.BUCKET_THROW_TELEGRAPH;
    }

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        switch (state) {
            case IDLE -> {
                getNavigation().stop();
                if (player != null) setEnemyState(EnemyState.MOVE);
            }
            case MOVE -> scuttle();
            case TELEGRAPH -> {
                getNavigation().stop();
                if (player != null) faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_throw");
            }
            case ATTACK -> {
                if (ticks == THROW_TICK && player != null && level() instanceof ServerLevel server) {
                    ParcelEntity.sand(server, this, position().add(0, CLAW, 0), under(player));
                    playEnemySound(SoundEvents.SNOWBALL_THROW, 1f, 0.6f);
                }
                if (ticks == SHUTS && !isBare()) playEnemySound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.6f, 1.5f);
                if (ticks < ATTACK_TICKS) return;
                this.readyAt = this.tickCount + REST + this.random.nextInt(REST_MORE);
                setEnemyState(EnemyState.MOVE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    /** Sideways round you, as crabs do. */
    private void scuttle() {
        Player player = this.target;
        if (player == null) {
            setEnemyState(EnemyState.IDLE);
            return;
        }
        double dx = player.getX() - getX(), dz = player.getZ() - getZ(), away = Math.hypot(dx, dz);
        if (this.tickCount >= this.readyAt && away < RANGE && onGround()) {
            getNavigation().stop();
            setEnemyState(EnemyState.TELEGRAPH);
            triggerAction("telegraph_throw");
            playEnemySound(SoundEvents.IRON_TRAPDOOR_OPEN, 0.6f, 1.4f);
            return;
        }
        if (--this.repathIn > 0 || away < 0.01) return;
        this.repathIn = REPATH;
        if (away > FAR) {
            getNavigation().moveTo(player, 1.0);
            return;
        }
        double back = away < NEAR ? -0.8 : 0;
        Vec3 way = new Vec3(dx / away * back - dz / away * this.side, 0, dz / away * back + dx / away * this.side);
        if (!getNavigation().moveTo(getX() + way.x * 3, getY(), getZ() + way.z * 3, 1.0) || this.random.nextInt(5) == 0) this.side = -this.side;
    }

    private Vec3 under(Player player) {
        double y = findFloorY(player.getX(), player.getY() + 0.3, player.getZ(), 5);
        return new Vec3(player.getX(), Double.isNaN(y) ? player.getY() : y, player.getZ());
    }

    /** It walks sideways and looks at you: walking turns a mob, so the turn is put back after. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive() || isNoAi() || this.target == null || getEnemyState() != EnemyState.MOVE) return;
        faceYaw(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KcBare", isBare());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BARE, tag.getBoolean("KcBare"));
    }
}
