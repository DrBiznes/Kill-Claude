package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** One of The Concierge's cases. It slides along the floor in a straight line, hits everybody once, and stays a moment where a wall stops it. */
public class SuitcaseEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_STOPPED = SynchedEntityData.defineId(SuitcaseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.7;
    private static final float DAMAGE = 3;
    private static final int LIFE = 60, LIES = 16;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> hit = new HashSet<>();
    private @Nullable BossEntity from;
    private Vec3 way = Vec3.ZERO;
    private int stoppedAt = -1;

    public SuitcaseEntity(EntityType<? extends SuitcaseEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void slide(ServerLevel level, BossEntity from, Vec3 at, Vec3 dir) {
        SuitcaseEntity out = new SuitcaseEntity(EnemyEntities.SUITCASE.get(), level);
        out.from = from;
        out.way = dir.scale(SPEED);
        out.moveTo(at.x, at.y, at.z, BossEntity.yawOf(dir.x, dir.z), 0);
        out.addTag(Site.RUN_TAG);
        level.addFreshEntity(out);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (stoppedAt >= 0 ? tickCount - stoppedAt > LIES : tickCount > LIFE || from == null || !from.isAlive() || from.isFreed()) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 6, 0.25, 0.1, 0.25, 0.02);
            discard();
            return;
        }
        if (stoppedAt >= 0) return;
        Vec3 next = position().add(way);
        BlockPos ahead = BlockPos.containing(next.add(way.normalize().scale(0.5)).add(0, 0.2, 0));
        if (!level().getBlockState(ahead).getCollisionShape(level(), ahead).isEmpty()) {
            stoppedAt = tickCount;
            entityData.set(DATA_STOPPED, true);
            playSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1.2f, 0.7f);
            return;
        }
        setPos(next.x, next.y, next.z);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.15, 0, 0.15), from::canHit)) {
            if (!hit.add(player.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(from, player, KcIds.id("concierge_luggage"), DamageEvent.Kind.RANGED, DAMAGE).knockback(way.normalize().scale(0.6).add(0, 0.25, 0)));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STOPPED, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(entityData.get(DATA_STOPPED) ? RawAnimation.begin().thenPlayAndHold("stop") : RawAnimation.begin().thenLoop("slide"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
