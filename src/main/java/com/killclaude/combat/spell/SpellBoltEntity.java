package com.killclaude.combat.spell;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * One projectile type for every bolt-shaped spell. It has no model: the client draws it by its type's id
 * ({@code client/BoltFx}, or a spell's own {@code BoltLook}). What it does is its {@link BoltType}. Never saved.
 */
public class SpellBoltEntity extends Entity {
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.STRING);

    private @Nullable UUID ownerId;
    private int life = SpellTuning.BOLT_LIFE;
    private int age;
    private int casterId = -1;
    /** Ticks it still hangs in the air before it flies where its caster looks then. */
    private int waits;
    private double speed;
    /** Whom a bolt that goes through people has gone through already. */
    private final Set<Integer> cut = new HashSet<>();
    /** A ring on its way back to its caster. */
    private boolean returning;
    /** How often a marble has bounced. */
    private int hops;
    /** A number of the spell's own: what an arrow does, or where on its circle a mote started. */
    private double power;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static SpellBoltEntity fire(ServerPlayer owner, BoltType type, Vec3 direction, double speed, int life) {
        SpellBoltEntity bolt = make(owner, type);
        bolt.life = life;
        Vec3 start = owner.getEyePosition().add(direction.normalize().scale(0.5)).subtract(0, 0.15, 0);
        bolt.setPos(start.x, start.y, start.z);
        bolt.setDeltaMovement(direction.normalize().scale(speed));
        owner.level().addFreshEntity(bolt);
        return bolt;
    }

    /** One that appears somewhere near the caster, waits, and then flies to where they look. */
    public static SpellBoltEntity wait(ServerPlayer owner, BoltType type, Vec3 start, int ticks, double speed, int life) {
        SpellBoltEntity bolt = make(owner, type);
        bolt.life = life + ticks;
        bolt.waits = ticks;
        bolt.speed = speed;
        bolt.setPos(start);
        owner.level().addFreshEntity(bolt);
        return bolt;
    }

    private static SpellBoltEntity make(ServerPlayer owner, BoltType type) {
        SpellBoltEntity bolt = new SpellBoltEntity(SpellModule.BOLT_ENTITY.get(), owner.level());
        bolt.ownerId = owner.getUUID();
        bolt.casterId = owner.getId();
        bolt.entityData.set(TYPE, type.id);
        return bolt;
    }

    /** The id of its {@link BoltType}; both sides. */
    public String typeId() {
        return this.entityData.get(TYPE);
    }

    /** Null for an id nothing registered. */
    public @Nullable BoltType type() {
        return SpellModule.bolt(typeId());
    }

    public int age() {
        return age;
    }

    public int hops() {
        return hops;
    }

    public void bounced() {
        hops++;
    }

    public double power() {
        return power;
    }

    public void power(double value) {
        power = value;
    }

    public double damageNow() {
        BoltType type = type();
        return type == null ? 0 : type.damage(this);
    }

    public boolean returning() {
        return returning;
    }

    public void turnBack() {
        returning = true;
        cut.clear();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TYPE, "");
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        BoltType type = type();
        if (type == null || owner == null || owner.level() != level() || ++age > life) {
            if (type != null && owner != null && owner.level() == level()) type.expired(owner, this);
            discard();
            return;
        }
        if (waits > 0) {
            if (type.rise() != 0) setPos(getX(), getY() + type.rise(), getZ());
            if (--waits > 0) return;
            Vec3 way = Magic.aim(owner, SpellTuning.AIM_RANGE).subtract(position());
            // Something right in front of the caster's nose may lie behind it.
            setDeltaMovement((way.dot(owner.getLookAngle()) > 0.5 ? way.normalize() : owner.getLookAngle()).scale(speed));
        }
        Vec3 vel = type.steer(owner, this, getDeltaMovement());
        if (isRemoved()) return;
        setDeltaMovement(vel);
        boolean ring = type.ring();

        Vec3 from = position();
        Vec3 to = from.add(vel);
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : SableBridge.toWorld(level(), block.getLocation());

        if (type.passes()) {
            // It goes through everybody, and only a wall stops it.
            setPos(end);
            type.passing(owner, end, age);
            if (block.getType() == HitResult.Type.MISS) return;
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.METEOR, owner);
            type.burst(owner, end.subtract(vel.normalize().scale(0.3)));
            discard();
            return;
        }

        double through = type.through();
        if (through > 0) {
            // It goes through everybody once. Only a wall stops it, and a ring on its way home not even that.
            if (ring && returning) end = to;
            AABB wide = getBoundingBox().expandTowards(end.subtract(from)).inflate(through, 0.5, through);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, wide, e -> KitTargeting.isValidTarget(owner, e))) {
                if (cut.add(e.getId())) type.hit(owner, this, e);
            }
            KitTargeting.SpotHit weak = KitTargeting.spotOnTheWay(owner, level(), from, end, through);
            if (weak != null && cut.add(weak.target().getId())) type.hit(owner, this, weak.target());
            if (isRemoved()) return;
            if (ring && returning) {
                setPos(to);
                return;
            }
            setPos(end);
            if (block.getType() == HitResult.Type.MISS) return;
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.byDamage(type.damage(this)), owner);
            type.hitBlock(owner, this, end);
            if (ring) {
                setPos(end.subtract(vel.normalize().scale(0.4)));
                turnBack();
                return;
            }
            discard();
            return;
        }

        AABB sweep = getBoundingBox().expandTowards(end.subtract(from)).inflate(SpellTuning.BOLT_HIT_INFLATE);
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, sweep, e -> KitTargeting.isValidTarget(owner, e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        KitTargeting.SpotHit spot = target != null ? null : KitTargeting.spotOnTheWay(owner, level(), from, end, SpellTuning.BOLT_HIT_INFLATE);
        if (spot != null) target = spot.target();
        if (target != null) {
            type.hit(owner, this, target);
            discard();
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.byDamage(type.damage(this)), owner);
            if (type.bounce(owner, this, block, end, vel)) return;
            type.hitBlock(owner, this, end);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    /** Turn a little toward the nearest enemy ahead. */
    public Vec3 seek(ServerPlayer owner, Vec3 vel, double turn) {
        Vec3 here = position();
        Vec3 dir = vel.normalize();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double r = SpellTuning.SPARK_SEEK_RANGE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(here, here).inflate(r), e -> KitTargeting.isValidTarget(owner, e))) {
            Vec3 to = KitTargeting.aimPoint(owner, e).subtract(here);
            double d = to.length();
            if (d > r || d < 1e-3 || to.normalize().dot(dir) < 0.3) continue;
            if (d < bestScore) {
                bestScore = d;
                best = e;
            }
        }
        if (best == null) return vel;
        Vec3 want = KitTargeting.aimPoint(owner, best).subtract(here).normalize();
        Vec3 turned = dir.add(want.subtract(dir).scale(turn)).normalize();
        return turned.scale(vel.length());
    }

    @Nullable ServerPlayer owner() {
        if (ownerId == null || !(level() instanceof ServerLevel server)) return null;
        return server.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        casterId = packet.getData();
    }

    /** The caster's entity id travels with the spawn packet, so the client can draw the bolt leaving their hand. */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, entity, casterId);
    }

    /** Entity id of who cast it; both sides. */
    public int casterId() {
        return casterId;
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
