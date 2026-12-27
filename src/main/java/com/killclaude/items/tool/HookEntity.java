package com.killclaude.items.tool;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.ItemModule;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The hook on its rope. The server decides what it bites and where the grip is now; the entity's
 * position is the grip, so the owner's client reels toward wherever a moving platform takes it.
 *
 * <p>Anchors, also those on a platform, and heavy enemies pull the player over. Small loose bodies and
 * light enemies come to the player. Anything else, a platform without an anchor included: the hook clinks off. Fired at something
 * {@link HookAim} found, it homes in and cannot miss.
 */
public final class HookEntity extends Entity {
    public enum Mode { FLYING, REEL_PLAYER, PULL_TARGET, RETURNING }

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> ANCHOR = SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final ResourceLocation ATTACK = KcIds.id("hookshot");
    /** How far past its closest approach the owner may drift before the rope lets go. */
    private static final double SLACK = 4;
    private static final int MAX_PULL_TICKS = 40;
    private static final double PULL_STOP = 2.2;

    private static final Map<UUID, HookEntity> LIVE = new HashMap<>();

    private @Nullable ServerPlayer owner;
    private Vec3 direction = Vec3.ZERO;
    private @Nullable HookAim.Target target;
    private boolean caught;
    private double travelled;
    private int attachedTicks;
    private double closest;
    /** Grip in raw block coordinates: on a Sable body these are plot coordinates, which move with it. */
    private @Nullable Vec3 gripPoint;
    private @Nullable UUID body;
    private @Nullable LivingEntity victim;
    /** The anchor block it holds. If that stops being one (a boss can put them out), the hook lets go. */
    private @Nullable BlockPos anchor;

    public HookEntity(EntityType<? extends HookEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    // ---- Per-player API ----------------------------------------------------------------------

    static void fire(ServerPlayer owner, @Nullable HookAim.Target target) {
        drop(owner);
        HookEntity hook = new HookEntity(ItemModule.HOOK_ENTITY.get(), owner.level());
        hook.owner = owner;
        hook.direction = owner.getLookAngle();
        hook.target = target;
        hook.entityData.set(OWNER, owner.getId());
        Vec3 eye = owner.getEyePosition();
        hook.setPos(eye.x, eye.y, eye.z);
        owner.level().addFreshEntity(hook);
        LIVE.put(owner.getUUID(), hook);
    }

    /** This player's hook has hold of that. */
    public static boolean holds(ServerPlayer owner, Entity target) {
        HookEntity hook = live(owner);
        return hook != null && hook.victim == target && (hook.mode() == Mode.REEL_PLAYER || hook.mode() == Mode.PULL_TARGET);
    }

    public static @Nullable HookEntity live(ServerPlayer owner) {
        HookEntity hook = LIVE.get(owner.getUUID());
        if (hook == null || !hook.isRemoved()) return hook;
        LIVE.remove(owner.getUUID());
        return null;
    }

    static void jumpedOff(ServerPlayer owner) {
        HookEntity hook = live(owner);
        if (hook == null || hook.mode() != Mode.REEL_PLAYER) return;
        hook.setMode(Mode.RETURNING);
        // Off the rope is a jump off something, not an air jump.
        MoveServer.refillAirJumps(owner);
    }

    /** The button came up. */
    public static void letGo(ServerPlayer owner) {
        HookEntity hook = live(owner);
        if (hook != null) hook.setMode(Mode.RETURNING);
    }

    /** Removes the hook at once. */
    static void drop(ServerPlayer owner) {
        HookEntity hook = LIVE.remove(owner.getUUID());
        if (hook != null) hook.discard();
    }

    static void clearAll() {
        LIVE.clear();
    }

    // ---- State -------------------------------------------------------------------------------

    public Mode mode() {
        return Mode.values()[this.entityData.get(MODE)];
    }

    private void setMode(Mode mode) {
        this.entityData.set(MODE, (byte) mode.ordinal());
    }

    /** It holds an anchor, not an enemy or a body. Works on both sides. */
    public boolean onAnchor() {
        return this.entityData.get(ANCHOR);
    }

    /** The anchor somebody is reeling in to or hanging on, in raw block coordinates, or null. Server only. */
    public @Nullable BlockPos anchorHeld() {
        return mode() == Mode.REEL_PLAYER ? this.anchor : null;
    }

    /** Works on both sides. */
    public @Nullable Player ownerPlayer() {
        return level().getEntity(this.entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(ANCHOR, false);
        builder.define(MODE, (byte) Mode.FLYING.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer player = this.owner;
        if (player == null || player.isRemoved() || !player.isAlive() || player.level() != level || !CombatZones.isCombatZone(player)) {
            discard();
            return;
        }
        switch (mode()) {
            case FLYING -> fly(level, player);
            case REEL_PLAYER -> holdGrip(level, player);
            case PULL_TARGET -> pull(level, player);
            case RETURNING -> comeBack(player);
        }
    }

    private void fly(ServerLevel level, ServerPlayer player) {
        Vec3 from = position();
        if (this.target != null) {
            home(level, player, from, this.target);
            return;
        }
        Vec3 to = from.add(this.direction.scale(Math.min(HookMotion.FLY_SPEED, HookMotion.RANGE - this.travelled)));
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 blockAt = block.getType() == HitResult.Type.MISS ? null : SableBridge.toWorld(level, block.getLocation());
        Vec3 reach = blockAt == null ? to : blockAt;
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, this, from, reach,
                getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0), e -> KitTargeting.isValidTarget(player, e), 0.3f);
        if (entity != null && entity.getEntity() instanceof LivingEntity target) {
            biteEntity(player, target);
        } else if (blockAt != null) {
            setPos(blockAt.x, blockAt.y, blockAt.z);
            biteBlock(level, player, block.getBlockPos(), block.getLocation(), block.getDirection());
        } else {
            setPos(to.x, to.y, to.z);
            this.travelled += to.distanceTo(from);
            if (this.travelled >= HookMotion.RANGE - 1.0e-3) setMode(Mode.RETURNING);
        }
    }

    /** The line was clear when it was fired, and the flight is over in a few ticks: straight there. */
    private void home(ServerLevel level, ServerPlayer player, Vec3 from, HookAim.Target target) {
        LivingEntity enemy = target.entity();
        if (enemy != null && !enemy.isAlive()) {
            setMode(Mode.RETURNING);
            return;
        }
        Vec3 to = target.point(level).subtract(from);
        if (to.length() > HookMotion.FLY_SPEED) {
            Vec3 next = from.add(to.normalize().scale(HookMotion.FLY_SPEED));
            setPos(next.x, next.y, next.z);
        } else if (enemy != null) {
            biteEntity(player, enemy);
        } else {
            biteBlock(level, player, target.pos(), target.grip(), target.face());
        }
    }

    private void biteBlock(ServerLevel level, ServerPlayer player, BlockPos pos, Vec3 at, Direction face) {
        BlockState state = level.getBlockState(pos);
        this.body = SableBridge.bodyAt(level, pos);
        boolean anchor = state.is(HookshotItem.ANCHORS);
        if (!anchor && !HookLoose.comes(level, this.body)) {
            KitFx.sound(level, position(), SoundEvents.CHAIN_HIT, 0.8f, 1.6f);
            setMode(Mode.RETURNING);
            return;
        }
        if (anchor) this.anchor = pos.immutable();
        this.entityData.set(ANCHOR, anchor);
        // An anchor always holds, whatever it is mounted on; its grip is the middle of the face that was hit.
        this.gripPoint = anchor ? Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)) : at;
        attach(level, player, anchor ? Mode.REEL_PLAYER : Mode.PULL_TARGET);
    }

    private void biteEntity(ServerPlayer player, LivingEntity target) {
        if (target instanceof HookTarget answers) {
            HookTarget.Answer answer = answers.hooked(player, this.target != null);
            if (answer == HookTarget.Answer.SLIP) {
                KitFx.sound(player.serverLevel(), position(), SoundEvents.CHAIN_HIT, 0.8f, 1.6f);
                setMode(Mode.RETURNING);
                return;
            }
            this.victim = target;
            attach(player.serverLevel(), player, answer == HookTarget.Answer.REEL ? Mode.REEL_PLAYER : Mode.PULL_TARGET);
            return;
        }
        this.victim = target;
        // Bitten first, so a kill leaves nothing to hold on to.
        Combat.api().damage(DamageEvent.of(player, target, ATTACK, DamageEvent.Kind.RANGED, HookMotion.HOOK_DAMAGE).direct(this).hitStop(0));
        if (!target.isAlive()) {
            setMode(Mode.RETURNING);
            return;
        }
        attach(player.serverLevel(), player, HookAim.isLight(target) ? Mode.PULL_TARGET : Mode.REEL_PLAYER);
    }

    private void attach(ServerLevel level, ServerPlayer player, Mode mode) {
        Vec3 grip = grip(level);
        if (grip == null) {
            setMode(Mode.RETURNING);
            return;
        }
        setPos(grip.x, grip.y, grip.z);
        this.closest = grip.distanceTo(HookMotion.chest(player));
        setMode(mode);
        this.caught = true;
        ItemModule.HOOKSHOT.get().caught(player);
        KitFx.particles(level, ParticleTypes.CRIT, grip, 6, 0.1, 0.2);
        KitFx.sound(level, grip, SoundEvents.CHAIN_PLACE, 1.0f, 1.3f);
        KitFx.sound(player, SoundEvents.CHAIN_PLACE, 0.6f, 1.6f);
    }

    /** Where the thing it bit is now, or null if it is gone. */
    private @Nullable Vec3 grip(ServerLevel level) {
        if (this.victim instanceof HookTarget target && !target.holdsHook()) return null;
        if (this.anchor != null && !level.getBlockState(this.anchor).is(HookshotItem.ANCHORS)) return null;
        if (this.victim instanceof HookTarget target) return this.victim.isAlive() ? target.hookPoint() : null;
        if (this.victim != null) return this.victim.isAlive() ? this.victim.getBoundingBox().getCenter() : null;
        if (this.gripPoint == null || (this.body != null && !SableBridge.exists(level, this.body))) return null;
        return this.body == null ? this.gripPoint : SableBridge.toWorld(level, this.gripPoint);
    }

    private void holdGrip(ServerLevel level, ServerPlayer player) {
        Vec3 grip = grip(level);
        double distance = grip == null ? 0 : grip.distanceTo(HookMotion.chest(player));
        // Drifting off means the client already let go in a way we weren't told about (a wall kick).
        if (grip == null || ++this.attachedTicks > HookMotion.MAX_ATTACHED_TICKS || distance > this.closest + SLACK) {
            setMode(Mode.RETURNING);
            return;
        }
        this.closest = Math.min(this.closest, distance);
        setPos(grip.x, grip.y, grip.z);
        player.resetFallDistance();
        MoveServer.refillAirJumps(player);
    }

    private void pull(ServerLevel level, ServerPlayer player) {
        Vec3 grip = grip(level);
        Vec3 to = grip == null ? Vec3.ZERO : HookMotion.chest(player).subtract(grip);
        double distance = to.length();
        if (grip == null || distance <= PULL_STOP || ++this.attachedTicks > MAX_PULL_TICKS) {
            setMode(Mode.RETURNING);
            return;
        }
        setPos(grip.x, grip.y, grip.z);
        Vec3 wanted = to.scale(HookMotion.PULL_SPEED / distance);
        if (this.victim instanceof HookTarget) {
            // Moves itself.
        } else if (this.victim != null) {
            this.victim.setDeltaMovement(wanted.add(0, 0.08, 0));
            this.victim.hasImpulse = true;
            this.victim.hurtMarked = true;
        } else if (this.body != null) {
            Vec3 now = SableBridge.velocity(level, this.body);
            if (now != null) SableBridge.addVelocity(level, this.body, wanted.scale(20).subtract(now));
        }
    }

    private void comeBack(ServerPlayer player) {
        Vec3 to = HookMotion.chest(player).subtract(position());
        double step = HookMotion.FLY_SPEED * 1.5;
        if (to.length() <= step) {
            discard();
            if (!this.caught) ItemModule.HOOKSHOT.get().missed(player);
            return;
        }
        Vec3 next = position().add(to.normalize().scale(step));
        setPos(next.x, next.y, next.z);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
