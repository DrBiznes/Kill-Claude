package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.items.Tokens;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Race Condition: two halves of one runner. They appear on both sides of you at the same moment, hold still, and cut
 * (docs/ENEMIES.md §4). Stepping sideways walks you into one of them; forward or back is out of both.
 *
 * <p>A fight buys one, and it brings its twin along. The one that was bought leads: it says when. One left alone goes on by itself.
 */
public class RaceConditionEntity extends KcEnemyEntity {
    public static final double MAX_HP = 24;
    public static final double MOVE_SPEED = 0.28;
    public static final float SLASH_DAMAGE = 2.4f;
    public static final ResourceLocation ATTACK = KcIds.id("race_slash");

    /** How far beside you it appears, how far its blade goes, and half as wide as that is. */
    static final double BESIDE = 1.9, REACH = 3.2, HALF_WIDTH = 0.75;
    private static final double TALL = 1.5;
    private static final int CUT_TICK = 3, ATTACK_TICKS = 10;
    /** It stands there after the cut: the moment to hit it. */
    private static final int REST_TICKS = 18;
    private static final int EVERY = 50, EVERY_MORE = 25;
    private static final double NEAR = 7, FAR = 11, RANGE = 20;
    private static final int TRIES = 16;

    /** The other half: mirrored. */
    private static final EntityDataAccessor<Boolean> DATA_MIRRORED = SynchedEntityData.defineId(RaceConditionEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable RaceConditionEntity twin;
    private boolean paired;
    private int readyAt = 25;
    /** Which side it takes when it is alone. */
    private int side = 1;

    public RaceConditionEntity(EntityType<? extends RaceConditionEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MIRRORED, false);
    }

    public boolean isMirrored() {
        return this.entityData.get(DATA_MIRRORED);
    }

    public @Nullable RaceConditionEntity twin() {
        return this.twin != null && this.twin.isAlive() ? this.twin : null;
    }

    @Override
    protected String attackName() {
        return "slash";
    }

    @Override
    public int telegraphDuration() {
        return EnemyTimings.RACE_SLASH_TELEGRAPH;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return TelegraphShape.LINE;
    }

    @Override
    public float telegraphHalfWidth() {
        return (float) HALF_WIDTH;
    }

    // ---------------------------------------------------------------- the pair

    @Override
    public void tick() {
        super.tick();
        if (!this.paired && isAlive() && level() instanceof ServerLevel server) bringTwin(server);
    }

    private void bringTwin(ServerLevel server) {
        this.paired = true;
        RaceConditionEntity other = EnemyEntities.RACE_CONDITION.get().create(server);
        if (other == null) return;
        Vec3 side = dirOfYaw(getYRot() + 90).scale(0.8);
        AABB box = getBoundingBox().move(side);
        Vec3 at = server.noCollision(this, box) ? position().add(side) : position();
        other.moveTo(at.x, at.y, at.z, getYRot(), 0);
        other.paired = true;
        other.entityData.set(DATA_MIRRORED, true);
        // As tough as the fight made this one. What a modifier added stays with it.
        for (String tag : getTags()) if (!tag.equals(Modifiers.STRONG)) other.addTag(tag);
        var health = other.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && !getTags().contains(Modifiers.STRONG)) health.setBaseValue(getMaxHealth());
        other.setHealth(other.getMaxHealth());
        other.setNoAi(isNoAi());
        Tokens.share(this, other, 0.5);
        if (!server.addFreshEntity(other)) return;
        this.twin = other;
        other.twin = this;
    }

    /** The fight only knows the one it bought. */
    @Override
    public List<LivingEntity> heirs() {
        return !isMirrored() && twin() != null ? List.of(this.twin) : List.of();
    }

    private boolean leads() {
        return !isMirrored() || twin() == null;
    }

    // ---------------------------------------------------------------- what it does

    @Override
    protected void tickState(EnemyState state, int ticks) {
        Player player = this.target;
        setDeltaMovement(getDeltaMovement().multiply(0.6, 1, 0.6));
        switch (state) {
            case IDLE -> {
                if (player == null) return;
                faceYaw(yawOf(player.getX() - getX(), player.getZ() - getZ()));
                if (leads() && this.tickCount >= this.readyAt && (twin() == null || this.twin.getEnemyState() == EnemyState.IDLE)) strike(player);
            }
            case TELEGRAPH -> {
                faceYaw(aimYaw());
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_slash");
            }
            case ATTACK -> {
                faceYaw(aimYaw());
                if (ticks == CUT_TICK) cut();
                if (ticks >= ATTACK_TICKS) setEnemyState(EnemyState.RECOVER);
            }
            case RECOVER -> {
                if (ticks < REST_TICKS) return;
                if (player != null) leave(player);
                this.readyAt = this.tickCount + EVERY + this.random.nextInt(EVERY_MORE);
                setEnemyState(EnemyState.IDLE);
            }
            default -> setEnemyState(EnemyState.IDLE);
        }
    }

    /** Both at once, one on each side of the way the player looks. Pairs take turns with each other. */
    private void strike(Player player) {
        this.readyAt = this.tickCount + 5;
        if (!player.onGround() || distanceToSqr(player) > RANGE * RANGE) {
            if (distanceToSqr(player) > RANGE * RANGE) leave(player);
            return;
        }
        for (RaceConditionEntity other : level().getEntitiesOfClass(RaceConditionEntity.class, player.getBoundingBox().inflate(6))) {
            if (other != this && other != this.twin && (other.getEnemyState() == EnemyState.TELEGRAPH || other.getEnemyState() == EnemyState.ATTACK)) return;
        }
        Vec3 right = dirOfYaw(player.getYRot() + 90);
        RaceConditionEntity other = twin();
        boolean came = appear(player, right.scale(this.side));
        if (other != null) came |= other.appear(player, right.scale(-this.side));
        this.side = -this.side;
        // No room on either side: in a doorway they wait.
        if (!came) this.readyAt = this.tickCount + 15;
    }

    private boolean appear(Player player, Vec3 out) {
        Vec3 spot = floorAt(player.getX() + out.x * BESIDE, player.getY(), player.getZ() + out.z * BESIDE, 1.2);
        if (spot == null || !clearWay(spot, player)) return false;
        blinkTo(spot);
        this.target = player;
        float yaw = yawOf(-out.x, -out.z);
        lockTelegraph(yaw, (float) REACH, spot.y);
        faceYaw(yaw);
        setEnemyState(EnemyState.TELEGRAPH);
        triggerAction("telegraph_slash");
        playEnemySound(SoundEvents.TRIDENT_RETURN, 0.8f, isMirrored() ? 1.5f : 1.2f);
        return true;
    }

    private void cut() {
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, isMirrored() ? 1.4f : 1.1f);
        Vec3 dir = dirOfYaw(aimYaw());
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + dir.x * 1.3, getY() + 0.9, getZ() + dir.z * 1.3, 1, 0, 0, 0, 0);
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 to = player.position().subtract(position());
            double along = to.x * dir.x + to.z * dir.z, beside = Math.abs(to.x * dir.z - to.z * dir.x);
            if (along < -0.3 || along > REACH + 0.15 || beside > HALF_WIDTH + 0.15 || to.y > TALL || to.y < -player.getBbHeight()) continue;
            Combat.api().damage(DamageEvent.of(this, player, ATTACK, DamageEvent.Kind.MELEE, SLASH_DAMAGE).knockback(new Vec3(dir.x * 0.15, 0.1, dir.z * 0.15)));
        }
    }

    // ---------------------------------------------------------------- blinking

    private void leave(Player player) {
        for (int i = 0; i < TRIES; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2, far = NEAR + this.random.nextDouble() * (FAR - NEAR);
            Vec3 spot = floorAt(player.getX() + Math.cos(angle) * far, player.getY(), player.getZ() + Math.sin(angle) * far, 3);
            if (spot == null || !clearWay(spot, player)) continue;
            blinkTo(spot);
            return;
        }
    }

    /** A place to stand near this height, or null. */
    private @Nullable Vec3 floorAt(double x, double y, double z, double depth) {
        if (!level().isLoaded(BlockPos.containing(x, y, z))) return null;
        double floor = findFloorY(x, y + Math.min(depth, 1.5), z, depth * 2);
        if (Double.isNaN(floor)) return null;
        Vec3 spot = new Vec3(x, floor, z);
        return level().noCollision(this, getDimensions(getPose()).makeBoundingBox(spot.add(0, 0.01, 0))) ? spot : null;
    }

    private boolean clearWay(Vec3 spot, Player player) {
        return level().clip(new ClipContext(spot.add(0, 1, 0), player.position().add(0, 1, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void blinkTo(Vec3 spot) {
        if (level() instanceof ServerLevel server) {
            for (Vec3 at : List.of(position(), spot)) server.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 0.9, at.z, 14, 0.15, 0.5, 0.15, 0.3);
        }
        teleportTo(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        playEnemySound(SoundEvents.ENDERMAN_TELEPORT, 0.4f, 1.8f);
    }

    // ---------------------------------------------------------------- save

    /** Read back, the two are strangers: each goes on by itself, and neither brings another. */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KcPaired", this.paired);
        tag.putBoolean("KcMirrored", isMirrored());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.paired = tag.getBoolean("KcPaired");
        this.entityData.set(DATA_MIRRORED, tag.getBoolean("KcMirrored"));
    }
}
