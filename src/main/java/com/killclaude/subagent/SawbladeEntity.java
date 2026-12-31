package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Sawblade's saw. It flies out in a straight line, and back to whoever threw it, through everything alive: each enemy is cut once on the way
 * out and once on the way back. A wall turns it round early, a floor it skims along. Never saved.
 */
public class SawbladeEntity extends Entity implements GeoEntity, PlayerAlly, Shape {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_sawblade");
    private static final DustParticleOptions SILVER = new DustParticleOptions(new Vector3f(0.82f, 0.85f, 0.90f), 0.8f);
    private static final int LIFE = 100;

    private static final EntityDataAccessor<Float> BIG = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> LOOK = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.LONG);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> cut = new HashSet<>();
    private @Nullable UUID ownerId;
    private Vec3 way = Vec3.ZERO;
    private double gone, range = SawbladeThrow.RANGE, damage = SawbladeThrow.DAMAGE;
    private boolean back;

    public SawbladeEntity(EntityType<? extends SawbladeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static SawbladeEntity launch(ServerPlayer owner, Vec3 from, Vec3 way, long look, Sheet has) {
        SawbladeEntity saw = new SawbladeEntity(SubagentModule.SAW.get(), owner.level());
        saw.ownerId = owner.getUUID();
        saw.entityData.set(LOOK, look);
        saw.way = way;
        saw.range = SawbladeThrow.RANGE * has.times(Boost.LINGER);
        saw.damage = SawbladeThrow.DAMAGE * has.times(Boost.PUNCH);
        saw.entityData.set(BIG, has.times(Boost.SIZE));
        saw.setPos(from);
        // Its face, with the eyes in the middle, is towards whoever throws it.
        saw.setYRot(owner.getYRot());
        owner.level().addFreshEntity(saw);
        return saw;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != level || tickCount > LIFE) {
            discard();
            return;
        }
        Vec3 from = position(), to;
        if (back) {
            Vec3 home = owner.getEyePosition().add(0, -0.35, 0).subtract(from);
            if (home.length() <= SawbladeThrow.SPEED) {
                cut(owner, from, from.add(home));
                discard();
                return;
            }
            to = from.add(home.normalize().scale(SawbladeThrow.SPEED));
        } else {
            to = from.add(way.scale(Math.min(SawbladeThrow.SPEED, range - gone)));
            BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) {
                if (wall.getDirection() == Direction.UP && way.multiply(1, 0, 1).lengthSqr() > 0.01) {
                    way = way.multiply(1, 0, 1).normalize();
                    to = wall.getLocation().add(0, 0.2, 0);
                } else {
                    to = wall.getLocation().subtract(way.scale(0.3));
                    gone = range;
                }
                KitFx.particles(level, ParticleTypes.CRIT, wall.getLocation(), 6, 0.1, 0.2);
            }
        }
        cut(owner, from, to);
        setDeltaMovement(to.subtract(from));
        setPos(to);
        KitFx.particles(level, SILVER, from, 2, 0.05, 0);
        // A whine that falls on the way out and rises again on the way back.
        if (tickCount % 3 == 0) {
            float far = (float) Math.min(1, to.distanceTo(owner.getEyePosition()) / range);
            KitFx.sound(level, to, SoundEvents.GRINDSTONE_USE, 0.35f, 2.0f - far * 0.7f);
        }
        if (!back) {
            gone += from.distanceTo(to);
            if (gone >= range - 0.01) {
                back = true;
                cut.clear();
            }
        }
    }

    private void cut(ServerPlayer owner, Vec3 from, Vec3 to) {
        AABB path = new AABB(from, to);
        double wide = SawbladeThrow.WIDE * big();
        for (LivingEntity enemy : Targets.near(owner, path.getCenter(), from.distanceTo(to) / 2 + wide + 1)) {
            AABB box = enemy.getBoundingBox().inflate(wide);
            if (!box.contains(from) && !box.contains(to) && box.clip(from, to).isEmpty()) continue;
            if (!cut.add(enemy.getUUID())) continue;
            Vec3 along = to.subtract(from).normalize();
            Targets.hit(this, owner, enemy, SOURCE, DamageEvent.Kind.RANGED, damage, SawbladeThrow.PROC, along.multiply(0.15, 0, 0.15));
            if (level() instanceof ServerLevel level) KitFx.particles(level, ParticleTypes.CRIT, enemy.getBoundingBox().getCenter(), 10, 0.2, 0.3);
            KitFx.sound(enemy, SoundEvents.AXE_STRIP, 0.8f, 1.6f);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, 0L);
        builder.define(BIG, 1f);
    }

    /** How much bigger than modelled it is, and how much wider it cuts. */
    public float big() {
        return entityData.get(BIG);
    }

    @Override
    public long look() {
        return entityData.get(LOOK);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
