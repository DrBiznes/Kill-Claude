package com.killclaude.combat.belt;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The target on a post that turns a room's belts round. Any hit of a player does it. Like a keg it is a living entity so
 * that every weapon finds it by itself, and a hit on it counts as none.
 */
public class BeltSwitchEntity extends LivingEntity {
    private static final EntityDataAccessor<Integer> DATA_TURNS = SynchedEntityData.defineId(BeltSwitchEntity.class, EntityDataSerializers.INT);

    private int lastHit = -BeltTuning.SWITCH_REST;
    /** The last thing in flight that hit it. One that comes back, like a chakram, doesn't turn it again. */
    private @Nullable Entity thrown;
    private @Nullable Consumer<ServerPlayer> onHit;
    /** How far round it is drawn, in half turns. Client only. */
    public float shown, shownBefore;

    public BeltSwitchEntity(EntityType<? extends BeltSwitchEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** Puts one on top of a post. {@code feet} is the middle of its underside. */
    public static BeltSwitchEntity put(ServerLevel level, Vec3 feet, Consumer<ServerPlayer> onHit) {
        BeltSwitchEntity out = new BeltSwitchEntity(Belts.SWITCH.get(), level);
        out.onHit = onHit;
        out.moveTo(feet.x, feet.y, feet.z, 0, 0);
        level.addFreshEntity(out);
        return out;
    }

    public int turns() {
        return entityData.get(DATA_TURNS);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || !(source.getEntity() instanceof ServerPlayer player)) return false;
        boolean rested = tickCount - lastHit >= BeltTuning.SWITCH_REST;
        lastHit = tickCount;
        Entity with = source.getDirectEntity();
        if (with != null && with != player) {
            if (with == thrown) return false;
            thrown = with;
        }
        if (rested) turn(player);
        return false;
    }

    /** As if this player had hit it. */
    public void turn(ServerPlayer player) {
        entityData.set(DATA_TURNS, turns() + 1);
        playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.4f, turns() % 2 == 0 ? 0.9f : 1.15f);
        playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 1f, turns() % 2 == 0 ? 0.9f : 1.2f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 12, 0.4, 0.4, 0.4, 0.15);
        if (onHit != null) onHit.accept(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        shownBefore = shown;
        // One that comes into view stands still.
        shown = tickCount < 3 ? turns() : shown + (turns() - shown) * 0.3f;
    }

    // ---- A thing and not a creature ----------------------------------------------------------------

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity entity) {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURNS, 0);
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
