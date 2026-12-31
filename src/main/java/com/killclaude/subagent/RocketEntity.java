package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.SableBridge;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The Rocket's rocket. It turns towards its enemy, or the next one if that is gone, and goes off on the first enemy or block. Never saved. */
public class RocketEntity extends Entity implements GeoEntity, PlayerAlly, Shape {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_rocket");
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.90f, 0.08f, 0.10f), 1.5f);

    private static final EntityDataAccessor<Long> LOOK = SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.LONG);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID ownerId;
    private @Nullable LivingEntity target;
    private Sheet has = Sheet.NONE;

    public RocketEntity(EntityType<? extends RocketEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void launch(ServerPlayer owner, LivingEntity target, Vec3 from, Vec3 way) {
        launch(owner, target, from, way, 0, Sheet.NONE);
    }

    /** Public for tests. */
    public static RocketEntity launch(ServerPlayer owner, LivingEntity target, Vec3 from, Vec3 way, long look, Sheet has) {
        RocketEntity rocket = new RocketEntity(SubagentModule.ROCKET.get(), owner.level());
        rocket.ownerId = owner.getUUID();
        rocket.entityData.set(LOOK, look);
        rocket.target = target;
        rocket.has = has;
        rocket.setPos(from);
        rocket.fly(way.scale(RocketBarrage.SPEED));
        owner.level().addFreshEntity(rocket);
        return rocket;
    }

    /** Its nose goes where it flies. */
    private void fly(Vec3 velocity) {
        setDeltaMovement(velocity);
        setYRot((float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance())));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != level || tickCount > RocketBarrage.LIFE * has.times(Boost.LINGER)) {
            discard();
            return;
        }
        if (target == null || !target.isAlive() || !Targets.open(owner, target)) {
            target = Targets.near(owner, position(), RocketBarrage.RANGE / 2).stream().findFirst().orElse(null);
        }
        Vec3 way = getDeltaMovement().normalize();
        if (target != null) way = way.add(target.getBoundingBox().getCenter().subtract(position()).normalize().subtract(way).scale(Math.min(RocketBarrage.TURN_MOST, RocketBarrage.TURN + tickCount * RocketBarrage.TURN_MORE))).normalize();
        fly(way.scale(RocketBarrage.SPEED));
        Vec3 from = position(), to = from.add(getDeltaMovement());
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) to = SableBridge.toWorld(level, wall.getLocation());
        LivingEntity struck = Targets.near(owner, to, 0.35).stream().findFirst().orElse(null);
        setPos(to);
        // The trail winds round the way it flies.
        Vec3 across = way.cross(new Vec3(0, 1, 0)).normalize(), up = across.cross(way).normalize();
        Vec3 wound = from.add(across.scale(Math.cos(tickCount * 1.3) * 0.25)).add(up.scale(Math.sin(tickCount * 1.3) * 0.25));
        level.sendParticles(ParticleTypes.SMOKE, wound.x, wound.y + 0.1, wound.z, 1, 0, 0, 0, 0);
        if (struck != null || wall.getType() != HitResult.Type.MISS) goOff(level, owner, struck);
    }

    private void goOff(ServerLevel level, ServerPlayer owner, @Nullable LivingEntity struck) {
        Vec3 at = position();
        discard();
        // Red, small and our own: an orange blast is what an enemy warns with.
        KitFx.particles(level, RED, at, 14, 0.35 * has.times(Boost.SIZE), 0);
        KitFx.particles(level, ParticleTypes.POOF, at, 4, 0.2, 0.05);
        KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f, 1.2f + random.nextFloat() * 0.4f);
        for (LivingEntity enemy : Targets.near(owner, at, RocketBarrage.BLAST * has.times(Boost.SIZE))) {
            boolean direct = enemy == struck;
            Vec3 push = enemy.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.1).add(0, 0.04, 0);
            Targets.hit(this, owner, enemy, SOURCE, direct ? DamageEvent.Kind.RANGED : DamageEvent.Kind.AREA,
                    (direct ? RocketBarrage.DAMAGE : RocketBarrage.SPLASH) * has.times(Boost.PUNCH), direct ? RocketBarrage.PROC : RocketBarrage.SPLASH_PROC, push);
        }
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, 0L);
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
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
