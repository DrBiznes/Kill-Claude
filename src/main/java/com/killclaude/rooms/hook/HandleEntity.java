package com.killclaude.rooms.hook;

import com.killclaude.combat.PlayerAlly;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookTarget;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An orange handle. The Hookshot takes hold of it, and after a short tug whatever it belongs to comes out to the player. It is
 * a living entity because the hook looks for those; no weapon finds it. Whoever owns it moves it and says when it can be pulled.
 */
public class HandleEntity extends LivingEntity implements HookTarget, PlayerAlly {
    /** Hold on this long. Long enough to feel the weight, short enough to do in a fight. */
    public static final int TUG = 9;
    private static final double TOO_NEAR = 2.6;
    private static final EntityDataAccessor<Boolean> READY = SynchedEntityData.defineId(HandleEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable ServerPlayer holder;
    private int tugged;
    private @Nullable Consumer<ServerPlayer> onPull;

    public HandleEntity(EntityType<? extends HandleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param middle in the world */
    public static HandleEntity put(ServerLevel level, Vec3 middle, float yaw, Consumer<ServerPlayer> onPull) {
        HandleEntity handle = new HandleEntity(HookParts.HANDLE.get(), level);
        handle.onPull = onPull;
        handle.place(middle, yaw);
        level.addFreshEntity(handle);
        return handle;
    }

    public void place(Vec3 middle, float yaw) {
        moveTo(middle.x, middle.y - getBbHeight() / 2, middle.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    public boolean isReady() {
        return entityData.get(READY);
    }

    public void setReady(boolean ready) {
        entityData.set(READY, ready);
    }

    /** From 0 to 1 while somebody pulls. Server only. */
    public boolean isHeld() {
        return holder != null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || holder == null) return;
        if (!isReady() || !HookEntity.holds(holder, this)) {
            holder = null;
            return;
        }
        server.sendParticles(ParticleTypes.WAX_ON, getX(), getY(0.5), getZ(), 2, 0.4, 0.4, 0.4, 0.5);
        if (tugged % 4 == 0) playSound(SoundEvents.CHAIN_HIT, 0.8f, 0.7f + 0.05f * tugged);
        if (++tugged < TUG) return;
        ServerPlayer by = holder;
        holder = null;
        setReady(false);
        playSound(SoundEvents.PISTON_EXTEND, 1.4f, 0.7f);
        if (onPull != null) onPull.accept(by);
    }

    // ---- For the hook ------------------------------------------------------------------------------

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        if (!isReady()) return Answer.SLIP;
        if (holder == null) tugged = 0;
        holder = player;
        return Answer.HOLD;
    }

    @Override
    public boolean canHook(Player player) {
        return isReady() && isAlive() && player.level() == level() && player.getEyePosition().distanceTo(aimPoint()) > TOO_NEAR;
    }

    @Override
    public boolean comesToYou() {
        return true;
    }

    @Override
    public Vec3 aimPoint() {
        return getBoundingBox().getCenter();
    }

    @Override
    public Vec3 hookPoint() {
        return aimPoint();
    }

    @Override
    public boolean holdsHook() {
        return isReady();
    }

    // ---- A thing and not a creature ----------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(READY, true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void travel(Vec3 way) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity entity) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
