package com.killclaude.rooms.sand;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
 * A big hand wheel on a wall. Any weapon turns it, from any distance, and so does a hand. Like a keg it is a living entity so that
 * every weapon finds it, and has no health, so a hit on it sets off no item.
 */
public class SandWheel extends LivingEntity {
    private static final EntityDataAccessor<Integer> DATA_TURNS = SynchedEntityData.defineId(SandWheel.class, EntityDataSerializers.INT);
    /** Until it can be turned again: a burst of shots is one turn. */
    static final int REST = 25;

    private @Nullable Consumer<ServerPlayer> onTurn;
    private int rests;
    private float angle, angleBefore;

    public SandWheel(EntityType<? extends SandWheel> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /**
     * Hangs one up.
     *
     * @param middle the middle of the wheel, just in front of the wall
     * @param faces  away from the wall
     */
    public static SandWheel hang(ServerLevel level, Vec3 middle, Direction faces, Consumer<ServerPlayer> onTurn) {
        SandWheel wheel = new SandWheel(SandModule.WHEEL.get(), level);
        wheel.moveTo(middle.x, middle.y - wheel.getBbHeight() / 2, middle.z, faces.toYRot(), 0);
        wheel.onTurn = onTurn;
        level.addFreshEntity(wheel);
        return wheel;
    }

    /** How far round it is, in degrees. */
    public float angle(float partialTick) {
        return Mth.lerp(partialTick, angleBefore, angle);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer player) turn(player);
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) turn(server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** As if this player had hit it. */
    public void turn(ServerPlayer player) {
        if (rests > 0 || onTurn == null || !(level() instanceof ServerLevel level)) return;
        rests = REST;
        entityData.set(DATA_TURNS, entityData.get(DATA_TURNS) + 1);
        playSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1.4f, 0.6f);
        playSound(SoundEvents.CHAIN_PLACE, 1.4f, 0.7f);
        Vec3 at = getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.6, 0.6, 0.6, 0.1);
        onTurn.accept(player);
    }

    @Override
    public void tick() {
        // Nothing moves it: not a blow, not the sand, not a neighbour.
        setDeltaMovement(Vec3.ZERO);
        baseTick();
        if (rests > 0) rests--;
        if (!level().isClientSide) return;
        angleBefore = angle;
        float to = entityData.get(DATA_TURNS) * 180f;
        angle = Math.abs(to - angle) > 720 ? to : angle + Math.min(12, (to - angle) * 0.25f);
        if (angle == to) angleBefore = to;
    }

    // ---- A thing and not a creature ----------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURNS, 0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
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
