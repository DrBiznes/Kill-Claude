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
    public enum Kind { SPARK, EMBER, FROST, ECHO, FORK, ROCK, NIGHT, MOON, HOP, STACK, FLOAT, CRESCENT, DISC, BIG_DISC, BUBBLE, BIG_BUBBLE, ARROW, GREAT_ARROW, GUST }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.BYTE);

    private @Nullable UUID ownerId;
    private int life = SpellTuning.BOLT_LIFE;
    private int age;
    private int casterId = -1;
    /** Ticks it still hangs in the air before it flies where its caster looks then. */
    private int waits;
    private double speed;
    /** Whom a crescent has gone through already. */
    private final java.util.Set<Integer> cut = new java.util.HashSet<>();
    /** A ring on its way back to its caster. */
    private boolean returning;
    /** How often a marble has bounced. */
    private int hops;

    int hops() {
        return hops;
    }

    /** What an arrow does, which depends on how long it was drawn. */
    private double power;

    void power(double damage) {
        power = damage;
    }

    double damageNow() {
        return damage();
    }

    double power() {
        return power;
    }

    /** Half the width of the kinds that go through everybody, or 0 for the others. */
    private double goesThrough() {
        return switch (kind()) {
            case CRESCENT, GUST -> SpellTuning.CRESCENT_HALF_WIDTH;
            case DISC -> SpellTuning.DISC_HALF_WIDTH;
            case BIG_DISC -> SpellTuning.PROMISE_HALF_WIDTH;
            case GREAT_ARROW -> SpellTuning.THINK_HALF_WIDTH;
            default -> 0;
        };
    }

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

    /** One that appears somewhere near the caster, waits, and then flies to where they look. */
    static void wait(ServerPlayer owner, Kind kind, Vec3 start, int ticks, double speed, int life) {
        SpellBoltEntity bolt = new SpellBoltEntity(SpellModule.BOLT_ENTITY.get(), owner.level());
        bolt.ownerId = owner.getUUID();
        bolt.casterId = owner.getId();
        bolt.entityData.set(KIND, (byte) kind.ordinal());
        bolt.life = life + ticks;
        bolt.waits = ticks;
        bolt.speed = speed;
        bolt.setPos(start);
        owner.level().addFreshEntity(bolt);
    }

    private double damage() {
        return switch (kind()) {
            case SPARK -> SpellTuning.SPARK_DAMAGE;
            case EMBER -> SpellTuning.EMBER_DAMAGE;
            case FROST -> SpellTuning.FROST_DAMAGE;
            case ECHO -> SpellTuning.ECHO_DAMAGE;
            case ROCK -> SpellTuning.ROCK_DAMAGE;
            case NIGHT -> SpellTuning.NIGHT_DAMAGE;
            case HOP -> SpellTuning.HOP_DAMAGE * (1 + SpellTuning.HOP_BONUS * hops);
            case STACK -> SpellTuning.STACK_DAMAGE;
            case FLOAT -> SpellTuning.FLOAT_DAMAGE;
            case CRESCENT -> SpellTuning.CRESCENT_DAMAGE;
            case DISC -> SpellTuning.DISC_DAMAGE;
            case BIG_DISC -> SpellTuning.PROMISE_DAMAGE;
            case BUBBLE -> SpellTuning.BUBBLE_DAMAGE;
            case ARROW, GREAT_ARROW -> power;
            case GUST -> SpellTuning.GUST_DAMAGE;
            case FORK, MOON, BIG_BUBBLE -> 0;
        };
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
            if (owner != null && owner.level() == level() && kind() == Kind.MOON) Spells.moonBursts(owner, position());
            if (owner != null && owner.level() == level() && kind() == Kind.BIG_BUBBLE) Spells.bubbleBursts(owner, position());
            if (owner != null && owner.level() == level() && kind() == Kind.BUBBLE) Spells.bubblePops(owner, position());
            discard();
            return;
        }
        if (waits > 0) {
            if (kind() == Kind.ROCK) setPos(getX(), getY() + SpellTuning.ROCK_RISE, getZ());
            if (--waits > 0) return;
            Vec3 way = Spells.aim(owner, SpellTuning.AIM_RANGE).subtract(position());
            // Something right in front of the caster's nose may lie behind it.
            setDeltaMovement((way.dot(owner.getLookAngle()) > 0.5 ? way.normalize() : owner.getLookAngle()).scale(speed));
        }
        Vec3 vel = getDeltaMovement();
        if (kind() == Kind.SPARK || kind() == Kind.STACK) vel = seek(owner, vel, SpellTuning.SPARK_TURN);
        if (kind() == Kind.NIGHT) vel = seek(owner, vel, SpellTuning.NIGHT_TURN);
        if (kind() == Kind.HOP) vel = vel.add(0, -SpellTuning.HOP_GRAVITY, 0);
        boolean ring = kind() == Kind.DISC || kind() == Kind.BIG_DISC;
        if (ring) {
            if (!returning && age >= SpellTuning.DISC_OUT) turnBack();
            if (returning) {
                Vec3 home = owner.getEyePosition().subtract(0, 0.4, 0).subtract(position());
                if (home.length() < 1.6) {
                    discard();
                    return;
                }
                vel = home.normalize().scale(SpellTuning.DISC_SPEED);
            }
        }
        setDeltaMovement(vel);

        Vec3 from = position();
        Vec3 to = from.add(vel);
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : SableBridge.toWorld(level(), block.getLocation());

        if (kind() == Kind.MOON || kind() == Kind.BIG_BUBBLE) {
            // It goes through everybody, and only a wall stops it.
            setPos(end);
            if (kind() == Kind.MOON) Spells.moonPasses(owner, end, age);
            else Spells.bubblePasses(owner, end);
            if (block.getType() == HitResult.Type.MISS) return;
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.METEOR, owner);
            if (kind() == Kind.MOON) Spells.moonBursts(owner, end.subtract(vel.normalize().scale(0.3)));
            else Spells.bubbleBursts(owner, end.subtract(vel.normalize().scale(0.3)));
            discard();
            return;
        }

        double through = goesThrough();
        if (through > 0) {
            // It goes through everybody once. Only a wall stops it, and a ring on its way home not even that.
            if (ring && returning) end = to;
            AABB wide = getBoundingBox().expandTowards(end.subtract(from)).inflate(through, 0.5, through);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, wide, e -> KitTargeting.isValidTarget(owner, e))) {
                if (cut.add(e.getId())) Spells.boltHit(owner, this, e);
            }
            KitTargeting.SpotHit weak = KitTargeting.spotOnTheWay(owner, level(), from, end, through);
            if (weak != null && cut.add(weak.target().getId())) Spells.boltHit(owner, this, weak.target());
            if (isRemoved()) return;
            if (ring && returning) {
                setPos(to);
                return;
            }
            setPos(end);
            if (block.getType() == HitResult.Type.MISS) return;
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.byDamage(damage()), owner);
            Spells.boltHitBlock(owner, this, end);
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
            Spells.boltHit(owner, this, target);
            discard();
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            LooseHits.shot(owner.serverLevel(), block, vel, LooseHits.byDamage(damage()), owner);
            // A moving body's faces are turned its own way, so a marble only bounces off the world itself.
            if (kind() == Kind.HOP && hops < SpellTuning.HOP_MOST && end.distanceToSqr(block.getLocation()) < 1e-6) {
                bounce(owner, block, vel);
                return;
            }
            Spells.boltHitBlock(owner, this, end);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    /** Off the face it met: the speed into it comes back out, and off a floor never too little to hop again. */
    private void bounce(ServerPlayer owner, BlockHitResult block, Vec3 vel) {
        hops++;
        var face = block.getDirection();
        Vec3 out = switch (face.getAxis()) {
            case X -> new Vec3(-vel.x, vel.y, vel.z);
            case Y -> new Vec3(vel.x, -vel.y, vel.z);
            case Z -> new Vec3(vel.x, vel.y, -vel.z);
        };
        out = out.scale(SpellTuning.HOP_KEEPS);
        if (face == net.minecraft.core.Direction.UP) out = new Vec3(out.x, Math.max(out.y, SpellTuning.HOP_RISE), out.z);
        Vec3 at = block.getLocation().add(face.getStepX() * 0.15, face.getStepY() * 0.15, face.getStepZ() * 0.15);
        setPos(at);
        setDeltaMovement(out);
        hasImpulse = true;
        Spells.hopped(owner, at, face, hops);
    }

    private void turnBack() {
        returning = true;
        cut.clear();
    }

    /** Turn a little toward the nearest enemy ahead. */
    private Vec3 seek(ServerPlayer owner, Vec3 vel, double turn) {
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
