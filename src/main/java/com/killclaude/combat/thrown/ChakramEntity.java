package com.killclaude.combat.thrown;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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

/**
 * A thrown Chakram (docs/m1b/arsenal.md §4). Flies straight, ricochets off block faces, pierces every
 * enemy once, then flies back through walls to its thrower and is caught. Never saved: a chakram that
 * outlives its owner, its level or its time just disappears and the item is ready again.
 */
public class ChakramEntity extends Entity {
    private static final EntityDataAccessor<Boolean> RETURNING = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.BOOLEAN);

    /** The live chakram per thrower (server). One in flight per player. */
    private static final Map<UUID, ChakramEntity> LIVE = new HashMap<>();

    private @Nullable UUID ownerId;
    private int age;
    private int bounces;
    private double travelled;
    private final Set<Integer> hit = new HashSet<>();

    public ChakramEntity(EntityType<? extends ChakramEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static ChakramEntity throwFrom(ServerPlayer owner) {
        ChakramEntity old = LIVE.remove(owner.getUUID());
        if (old != null) old.discard();
        ChakramEntity c = new ChakramEntity(ThrownModule.CHAKRAM_ENTITY.get(), owner.level());
        c.ownerId = owner.getUUID();
        Vec3 look = owner.getLookAngle();
        Vec3 start = owner.getEyePosition().add(look.scale(0.6)).subtract(0, 0.25, 0);
        c.setPos(start.x, start.y - ThrownTuning.CHAKRAM_SIZE / 2, start.z);
        c.setDeltaMovement(look.scale(ThrownTuning.CHAKRAM_SPEED));
        owner.level().addFreshEntity(c);
        LIVE.put(owner.getUUID(), c);
        return c;
    }

    static @Nullable ChakramEntity live(ServerPlayer owner) {
        ChakramEntity c = LIVE.get(owner.getUUID());
        if (c != null && c.isRemoved()) {
            LIVE.remove(owner.getUUID());
            return null;
        }
        return c;
    }

    static void clearAll() {
        LIVE.clear();
    }

    public boolean isReturning() {
        return this.entityData.get(RETURNING);
    }

    void recall() {
        if (!isReturning()) {
            this.entityData.set(RETURNING, true);
            playSound(SoundEvents.TRIDENT_RETURN, 0.6f, 1.6f);
        }
    }

    public int bounces() {
        return bounces;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RETURNING, false);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 vel = getDeltaMovement();
        if (level().isClientSide) {
            // The server streams the position every tick (bounces change course); the client adds a trail.
            if (tickCount % 2 == 0) level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.1, getZ(), 0, 0, 0);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive() || owner.level() != level() || ++age > ThrownTuning.CHAKRAM_MAX_TICKS) {
            vanish(owner);
            return;
        }
        if (isReturning()) {
            Vec3 target = owner.position().add(0, owner.getBbHeight() * 0.55, 0);
            Vec3 to = target.subtract(position());
            double dist = to.length();
            if (dist < ThrownTuning.CHAKRAM_CATCH_RADIUS) {
                ChakramItem.caught(owner, !owner.onGround());
                LIVE.remove(owner.getUUID(), this);
                discard();
                return;
            }
            vel = to.normalize().scale(Math.min(ThrownTuning.CHAKRAM_RETURN_SPEED, dist));
            setDeltaMovement(vel);
            hitAlong(owner, vel);
            setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
            return;
        }

        // Outbound: ricochet off whatever block face the move would cross.
        Vec3 from = position().add(0, ThrownTuning.CHAKRAM_SIZE / 2, 0);
        Vec3 dest = from.add(vel);
        BlockHitResult block = level().clip(new ClipContext(from, dest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        hitAlong(owner, block.getType() == HitResult.Type.MISS ? vel : block.getLocation().subtract(from));
        if (block.getType() != HitResult.Type.MISS) {
            Vec3 at = block.getLocation();
            setPos(at.x - vel.x * 0.05, at.y - ThrownTuning.CHAKRAM_SIZE / 2 - vel.y * 0.05, at.z - vel.z * 0.05);
            bounce(block.getDirection());
            return;
        }
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        travelled += vel.length();
        // Flat for the first stretch, then a gentle drop, like a disc losing lift.
        if (travelled > ThrownTuning.CHAKRAM_FLAT_BLOCKS) setDeltaMovement(vel.add(0, -ThrownTuning.CHAKRAM_GRAVITY, 0));
        if (travelled > ThrownTuning.CHAKRAM_RANGE || age > ThrownTuning.CHAKRAM_OUT_TICKS) recall();
    }

    private void bounce(Direction face) {
        Vec3 v = getDeltaMovement();
        Vec3 n = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 reflected = v.subtract(n.scale(2 * v.dot(n)));
        bounces++;
        // A bounce buys airtime: the flat stretch starts again.
        travelled = Math.max(0, travelled - ThrownTuning.CHAKRAM_BOUNCE_AIRTIME);
        setDeltaMovement(reflected.scale(ThrownTuning.CHAKRAM_BOUNCE_KEEP));
        if (level() instanceof ServerLevel server) {
            KitFx.particles(server, KitFx.TEAL_BIG, position(), 6, 0.1, 0.05);
            KitFx.sound(server, position(), SoundEvents.ANVIL_LAND, 0.25f, 1.9f + 0.1f * bounces);
        }
        if (bounces >= ThrownTuning.CHAKRAM_BOUNCES) recall();
    }

    /** Hits every valid target the disc sweeps through this tick, each once per throw. */
    private void hitAlong(ServerPlayer owner, Vec3 move) {
        AABB sweep = getBoundingBox().expandTowards(move)
                .inflate(ThrownTuning.CHAKRAM_HIT_INFLATE, ThrownTuning.CHAKRAM_HIT_INFLATE_Y, ThrownTuning.CHAKRAM_HIT_INFLATE);
        for (Entity e : level().getEntities(this, sweep, e -> KitTargeting.isValidTarget(owner, e))) {
            if (!hit.add(e.getId())) continue;
            double dmg = ThrownTuning.CHAKRAM_DAMAGE * (1 + ThrownTuning.CHAKRAM_BOUNCE_BONUS * bounces);
            Vec3 push = move.lengthSqr() > 1e-6 ? move.normalize().scale(0.25).add(0, 0.12, 0) : Vec3.ZERO;
            Combat.api().damage(DamageEvent.of(owner, (LivingEntity) e, ThrownModule.CHAKRAM.getId(), DamageEvent.Kind.RANGED, dmg)
                    .direct(this).knockback(push).hitStop(1));
        }
    }

    private void vanish(@Nullable ServerPlayer owner) {
        if (ownerId != null) LIVE.remove(ownerId, this);
        if (owner != null) ChakramItem.lost(owner);
        discard();
    }

    private @Nullable ServerPlayer owner() {
        if (ownerId == null || !(level() instanceof ServerLevel server)) return null;
        return server.getServer().getPlayerList().getPlayer(ownerId) instanceof ServerPlayer p ? p : null;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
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
}
