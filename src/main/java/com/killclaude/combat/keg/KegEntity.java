package com.killclaude.combat.keg;

import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A powder keg. Any hit of a player lights it, and a blow up close also knocks it away. It is a living entity so that every
 * weapon finds it by itself, but it has no health: hits that light it count as no hit, so they set off no item.
 */
public class KegEntity extends LivingEntity {
    private static final EntityDataAccessor<Boolean> DATA_LIT = SynchedEntityData.defineId(KegEntity.class, EntityDataSerializers.BOOLEAN);
    /** Beyond this a hit was a shot, whatever it says it was. */
    private static final double UP_CLOSE = 6;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(1f, 0.95f, 0.85f), 1.1f);

    private int fuse = -1;
    private @Nullable ServerPlayer by;
    /** Told where it burst and who lit it. */
    private @Nullable BiConsumer<Vec3, ServerPlayer> onBurst;

    public KegEntity(EntityType<? extends KegEntity> type, Level level) {
        super(type, level);
    }

    /** Puts one down. {@code feet} is the middle of its underside. */
    public static KegEntity drop(ServerLevel level, Vec3 feet) {
        KegEntity keg = new KegEntity(Kegs.KEG.get(), level);
        keg.moveTo(feet.x, feet.y, feet.z, 0, 0);
        level.addFreshEntity(keg);
        level.sendParticles(ParticleTypes.POOF, feet.x, feet.y + 0.3, feet.z, 6, 0.25, 0.2, 0.25, 0.02);
        keg.playSound(SoundEvents.WOOD_PLACE, 0.8f, 0.7f);
        return keg;
    }

    public void onBurst(BiConsumer<Vec3, ServerPlayer> told) {
        onBurst = told;
    }

    public boolean isLit() {
        return entityData.get(DATA_LIT);
    }

    /** Starts the fuse, if it isn't burning yet, and knocks it along. */
    public void light(@Nullable ServerPlayer by, Vec3 push) {
        light(by, KegTuning.FUSE);
        if (push.lengthSqr() > 0) {
            setDeltaMovement(getDeltaMovement().add(push));
            hasImpulse = true;
            hurtMarked = true;
        }
    }

    void chain(@Nullable ServerPlayer by) {
        light(by, KegTuning.CHAIN_FUSE);
    }

    private void light(@Nullable ServerPlayer by, int ticks) {
        if (by != null) this.by = by;
        if (fuse >= 0) {
            fuse = Math.min(fuse, ticks);
            return;
        }
        fuse = ticks;
        entityData.set(DATA_LIT, true);
        playSound(SoundEvents.TNT_PRIMED, 1f, 1.2f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || !(source.getEntity() instanceof ServerPlayer player)) return false;
        boolean blow = source.getDirectEntity() == player && distanceTo(player) < UP_CLOSE;
        Vec3 way = blow ? player.getLookAngle() : position().subtract(player.position());
        way = way.multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize();
        Vec3 drawn = drawn(way, blow ? KegTuning.DRAW_BLOW : KegTuning.DRAW_SHOT);
        light(player, drawn != null ? drawn : blow ? way.scale(KegTuning.BAT).add(0, KegTuning.BAT_UP, 0) : way.scale(KegTuning.NUDGE));
        return false;
    }

    /** The throw that lands beside an enemy that draws kegs, if one stands about that way and no further than that. */
    private @Nullable Vec3 drawn(Vec3 way, double reach) {
        LivingEntity to = null;
        double nearest = reach;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach + 2, 4, reach + 2), e -> e instanceof KegTarget t && t.drawsKegs() && e.isAlive())) {
            Vec3 there = e.position().subtract(position()).multiply(1, 0, 1);
            double gap = there.length() - e.getBbWidth() / 2;
            if (gap > nearest || there.length() > 0.1 && there.normalize().dot(way) < Math.cos(Math.toRadians(KegTuning.DRAW_ANGLE))) continue;
            nearest = gap;
            to = e;
        }
        if (to == null) return null;
        // The further, the higher. In the air a thing keeps 0.91 of its speed every tick, and falls 0.08 faster.
        double up = 0.28 + 0.02 * nearest, air = up * 2 / 0.08;
        return to.position().subtract(position()).multiply(1, 0, 1).normalize().scale((nearest + 1) * 0.09 / (1 - Math.pow(0.91, air))).add(0, up, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || fuse < 0) return;
        stopAtEnemy(level);
        if (fuse % 3 == 0) {
            level.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 1.1, getZ(), 2, 0.05, 0.05, 0.05, 0.04);
            // How far it will reach.
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                level.sendParticles(RING, getX() + Math.cos(a) * KegTuning.RADIUS, getY() + 0.15, getZ() + Math.sin(a) * KegTuning.RADIUS, 1, 0, 0, 0, 0);
            }
        }
        if (fuse-- > 0) return;
        Vec3 at = getBoundingBox().getCenter();
        discard();
        ServerPlayer lit = by != null && !by.isRemoved() ? by : null;
        if (onBurst != null) onBurst.accept(at, lit);
        Kegs.burst(level, at, lit);
    }

    /** Enemies don't hold up a thing that flies by, bosses least of all. A keg sent at one has to stay there. */
    private void stopAtEnemy(ServerLevel level) {
        Vec3 flight = getDeltaMovement();
        if (flight.horizontalDistanceSqr() < 0.02) return;
        if (level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.1), e -> e instanceof KcEnemy && KitTargeting.isValidTarget(this, e)).isEmpty()) return;
        setDeltaMovement(0, Math.min(0, flight.y), 0);
        hurtMarked = true;
    }

    // ---- A thing and not a creature ----------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIT, false);
    }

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
