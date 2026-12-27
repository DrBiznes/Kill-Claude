package com.killclaude.combat.spell;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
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
 * One projectile type for every bolt-shaped spell. It has no model: the client draws it by
 * {@link Kind} in {@code client/BoltFx}. What a hit does is in {@link Spells}. Stops on the first enemy or block.
 * Never saved.
 */
public class SpellBoltEntity extends Entity {
    public enum Kind { SPARK, EMBER, FROST, ECHO, FORK }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.BYTE);

    private @Nullable UUID ownerId;
    private int life = SpellTuning.BOLT_LIFE;
    private int age;
    private int casterId = -1;
    /** How much of its damage it does, and whether an item fired it instead of the player. */
    private double share = 1;
    private boolean along;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static SpellBoltEntity fire(ServerPlayer owner, Kind kind, Vec3 direction, double speed, int life) {
        SpellBoltEntity bolt = new SpellBoltEntity(SpellModule.BOLT_ENTITY.get(), owner.level());
        bolt.ownerId = owner.getUUID();
        bolt.casterId = owner.getId();
        bolt.entityData.set(KIND, (byte) kind.ordinal());
        bolt.life = life;
        Vec3 start = owner.getEyePosition().add(direction.normalize().scale(0.5)).subtract(0, 0.15, 0);
        bolt.setPos(start.x, start.y, start.z);
        bolt.setDeltaMovement(direction.normalize().scale(speed));
        owner.level().addFreshEntity(bolt);
        return bolt;
    }

    /** One that leaves from beside the player instead of from their hand, for a share of the damage. */
    static void fireAlong(ServerPlayer owner, Kind kind, Vec3 from, Vec3 direction, double speed, int life, double share) {
        SpellBoltEntity bolt = new SpellBoltEntity(SpellModule.BOLT_ENTITY.get(), owner.level());
        bolt.ownerId = owner.getUUID();
        bolt.entityData.set(KIND, (byte) kind.ordinal());
        bolt.life = life;
        bolt.share = share;
        bolt.along = true;
        bolt.setPos(from);
        bolt.setDeltaMovement(direction.normalize().scale(speed));
        owner.level().addFreshEntity(bolt);
    }

    private double damage() {
        return share * switch (kind()) {
            case SPARK -> SpellTuning.SPARK_DAMAGE;
            case EMBER -> SpellTuning.EMBER_DAMAGE;
            case FROST -> SpellTuning.FROST_DAMAGE;
            case ECHO -> SpellTuning.ECHO_DAMAGE;
            case FORK -> 0;
        };
    }

    double share() {
        return share;
    }

    boolean along() {
        return along;
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(this.entityData.get(KIND), Kind.values().length)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        if (owner == null || owner.level() != level() || ++age > life) {
            if (owner != null && kind() == Kind.FORK) Spells.forkBomb(owner, position());
            discard();
            return;
        }
        Vec3 vel = getDeltaMovement();
        if (kind() == Kind.SPARK) vel = seek(owner, vel);
        setDeltaMovement(vel);

        Vec3 from = position();
        Vec3 to = from.add(vel);
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : SableBridge.toWorld(level(), block.getLocation());

        AABB sweep = getBoundingBox().expandTowards(end.subtract(from)).inflate(SpellTuning.BOLT_HIT_INFLATE);
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, sweep, e -> KitTargeting.isValidTarget(owner, e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
        if (target != null) {
            Spells.boltHit(owner, this, target);
            discard();
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.byDamage(damage()), owner);
            Spells.boltHitBlock(owner, this, end);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    /** Turn a little toward the nearest enemy ahead. */
    private Vec3 seek(ServerPlayer owner, Vec3 vel) {
        Vec3 here = position();
        Vec3 dir = vel.normalize();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        double r = SpellTuning.SPARK_SEEK_RANGE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(here, here).inflate(r), e -> KitTargeting.isValidTarget(owner, e))) {
            Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(here);
            double d = to.length();
            if (d > r || d < 1e-3 || to.normalize().dot(dir) < 0.3) continue;
            if (d < bestScore) {
                bestScore = d;
                best = e;
            }
        }
        if (best == null) return vel;
        Vec3 want = best.position().add(0, best.getBbHeight() / 2, 0).subtract(here).normalize();
        Vec3 turned = dir.add(want.subtract(dir).scale(SpellTuning.SPARK_TURN)).normalize();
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
