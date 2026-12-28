package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.SableBridge;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The Rocket's rocket. It turns towards its enemy, or the next one if that is gone, and goes off on the first enemy or block. Never saved. */
public class RocketEntity extends Entity implements GeoEntity, PlayerAlly {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_rocket");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID ownerId;
    private @Nullable LivingEntity target;

    public RocketEntity(EntityType<? extends RocketEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void launch(ServerPlayer owner, LivingEntity target, Vec3 from, Vec3 way) {
        RocketEntity rocket = new RocketEntity(SubagentModule.ROCKET.get(), owner.level());
        rocket.ownerId = owner.getUUID();
        rocket.target = target;
        rocket.setPos(from);
        rocket.fly(way.scale(SubagentTuning.ROCKET_SPEED));
        owner.level().addFreshEntity(rocket);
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
        if (owner == null || owner.level() != level || tickCount > SubagentTuning.ROCKET_LIFE) {
            discard();
            return;
        }
        if (target == null || !target.isAlive() || !Targets.open(owner, target)) {
            target = Targets.near(owner, position(), SubagentTuning.ROCKET_RANGE / 2).stream().findFirst().orElse(null);
        }
        Vec3 way = getDeltaMovement().normalize();
        if (target != null) way = way.add(target.getBoundingBox().getCenter().subtract(position()).normalize().subtract(way).scale(SubagentTuning.ROCKET_TURN)).normalize();
        fly(way.scale(SubagentTuning.ROCKET_SPEED));
        Vec3 from = position(), to = from.add(getDeltaMovement());
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) to = SableBridge.toWorld(level, wall.getLocation());
        LivingEntity struck = Targets.near(owner, to, 0.35).stream().findFirst().orElse(null);
        setPos(to);
        level.sendParticles(ParticleTypes.SMOKE, from.x, from.y + 0.1, from.z, 1, 0.02, 0.02, 0.02, 0);
        if (struck != null || wall.getType() != HitResult.Type.MISS) goOff(level, owner, struck);
    }

    private void goOff(ServerLevel level, ServerPlayer owner, @Nullable LivingEntity struck) {
        Vec3 at = position();
        discard();
        Targets.fx(level, Shape.BLAST, School.FIRE, at, Vec3.ZERO, SubagentTuning.ROCKET_BLAST, 0);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.5f);
        for (LivingEntity enemy : Targets.near(owner, at, SubagentTuning.ROCKET_BLAST)) {
            boolean direct = enemy == struck;
            Vec3 push = enemy.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.3).add(0, 0.12, 0);
            Targets.hit(this, owner, enemy, SOURCE, direct ? DamageEvent.Kind.RANGED : DamageEvent.Kind.AREA,
                    direct ? SubagentTuning.ROCKET_DAMAGE : SubagentTuning.ROCKET_SPLASH, direct ? 1 : 0.3, push);
        }
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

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
