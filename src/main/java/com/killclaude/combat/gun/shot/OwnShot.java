package com.killclaude.combat.gun.shot;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.SableBridge;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One thing a gun of ours shot, or a weapon that is thrown. The server moves it, a new kind only says what happens each tick. Its position is its middle. Never saved. */
public abstract class OwnShot extends Entity {
    private @Nullable UUID ownerId;
    private int shooterId = -1;
    /** The gun as it was when it fired, so that its version counts whatever the hand does since. */
    protected ItemStack gun = ItemStack.EMPTY;
    protected double damage;
    /** How readily its hits set items off, from the gun that fired it (GunTuning.procCoefficient). */
    private double proc = 1;

    public final void proc(double coefficient) {
        this.proc = coefficient;
    }

    protected OwnShot(EntityType<? extends OwnShot> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** @param faster how many times its own speed */
    final void shoot(ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way, double faster) {
        this.ownerId = owner.getUUID();
        this.shooterId = owner.getId();
        this.gun = gun;
        this.damage = damage;
        setPos(from);
        setDeltaMovement(way.normalize().scale(speed() * faster));
        if (joins(owner)) owner.level().addFreshEntity(this);
    }

    /** Called with its place and way set, before it enters the world. False for a shot that only feeds one that is already there, as each pulse of a beam does. */
    protected boolean joins(ServerPlayer owner) {
        return true;
    }

    /** Blocks a tick as it leaves the gun. */
    protected abstract double speed();

    /** Server only, with whoever shot it still in this world. */
    protected abstract void fly(ServerLevel level, ServerPlayer owner);

    @Override
    public final void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != level) discard();
        else fly(level, owner);
    }

    // --- For the kinds --------------------------------------------------------------------------------

    /** What stands in the way of this tick's step, in world coordinates. */
    protected final @Nullable BlockHitResult wall(Vec3 from, Vec3 to) {
        BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    protected final Vec3 world(HitResult hit) {
        return SableBridge.toWorld(level(), hit.getLocation());
    }

    /** The first enemy on the way. */
    protected final @Nullable LivingEntity struck(ServerPlayer owner, Vec3 from, Vec3 to, double wide) {
        return crossed(owner, from, to, wide).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    /** Every enemy on the way. */
    protected final List<LivingEntity> crossed(ServerPlayer owner, Vec3 from, Vec3 to, double wide) {
        List<LivingEntity> met = level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide), e -> KitTargeting.isValidTarget(owner, e)
                && (e.getBoundingBox().inflate(wide).contains(from) || e.getBoundingBox().inflate(wide).clip(from, to).isPresent()));
        KitTargeting.SpotHit spot = KitTargeting.spotOnTheWay(owner, level(), from, to, wide);
        if (spot != null && !met.contains(spot.target())) met.add(spot.target());
        return met;
    }

    protected final List<LivingEntity> around(ServerPlayer owner, Vec3 at, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
                e -> KitTargeting.isValidTarget(owner, e) && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
    }

    /** The shot itself: it can crit and sets off items like a bullet. */
    protected final void hit(ServerPlayer owner, LivingEntity target, double amount, Vec3 push, int hitStop) {
        Combat.api().damage(event(owner, target, DamageEvent.Kind.RANGED, amount).knockback(push).hitStop(hitStop).proc(proc, 0));
    }

    /** What else it hurts: no crit, items answer half as often, as for the blast of any other gun. */
    protected final void splash(ServerPlayer owner, LivingEntity target, double amount, Vec3 push) {
        Combat.api().damage(event(owner, target, DamageEvent.Kind.AREA, amount).knockback(push).noCrit().hitStop(0).proc(GunTuning.SECONDARY_PROC_COEFFICIENT, 0));
    }

    private DamageEvent event(ServerPlayer owner, LivingEntity target, DamageEvent.Kind kind, double amount) {
        return DamageEvent.of(owner, target, BuiltInRegistries.ITEM.getKey(gun.getItem()), kind, amount).direct(this).weapon(gun);
    }

    // --- An entity ------------------------------------------------------------------------------------

    /** Entity id of who shot it; both sides. */
    public final int shooterId() {
        return shooterId;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        shooterId = packet.getData();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, entity, shooterId);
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
}
