package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.rooms.content.cold_storage.ColdStorageModule;
import com.killclaude.rooms.hook.WeightTarget;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A chandelier of ice and iron on a chain, five blocks across (docs/layers/cold_storage/README.md §4b). Three hits from any weapon and it
 * comes down after 0.6 s, on whatever is under it. Like a keg it is a living entity so that every weapon finds it by itself, and
 * a hit on it counts as none. {@link Chandeliers} hangs it up and hangs up the next.
 */
public class ChandelierEntity extends LivingEntity {
    /** Under it when it lands. */
    public static final double RADIUS = 2.6;
    /** Ticks from the last hit until it lets go. */
    static final int CRACKS = 12;
    static final int HITS = 3;
    static final ResourceLocation HIT = KcIds.id("chandelier");
    private static final double DAMAGE = 40, PLAYER_DAMAGE = 3, GLIDE = 0.3, PULL = 0.09, FASTEST = 1.5;
    private static final int REST = 4;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(1f, 1f, 1f), 1.4f);

    private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(ChandelierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_CEILING = SynchedEntityData.defineId(ChandelierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_HITS = SynchedEntityData.defineId(ChandelierEntity.class, EntityDataSerializers.INT);

    /** What it looks like. The three painted ones belong over the rims of their colour in the ballroom. */
    public enum Look { ICE, ROSE, GOLD, SKY }

    private Vec3 home = Vec3.ZERO;
    private double floor;
    private int cracking = -1;
    private double speed;
    private boolean falling;
    private int lastHit = -REST;
    private @Nullable Entity thrown;
    private @Nullable ServerPlayer by;
    private @Nullable BiConsumer<Vec3, ServerPlayer> onLanded;

    public ChandelierEntity(EntityType<? extends ChandelierEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        noCulling = true;
    }

    /**
     * @param home     the middle of its underside, in the world
     * @param ceiling  where its chain ends
     * @param floor    how far down it falls
     * @param onLanded told where, and who brought it down
     */
    static ChandelierEntity hang(ServerLevel level, Look look, Vec3 home, double ceiling, double floor, BiConsumer<Vec3, ServerPlayer> onLanded) {
        ChandelierEntity out = new ChandelierEntity(ColdStorageModule.CHANDELIER.get(), level);
        out.home = home;
        out.floor = floor;
        out.onLanded = onLanded;
        out.entityData.set(DATA_LOOK, look.ordinal());
        out.entityData.set(DATA_CEILING, (float) ceiling);
        // Let down from the ceiling.
        out.moveTo(home.x, ceiling, home.z, 0, 0);
        level.addFreshEntity(out);
        return out;
    }

    public Look look() {
        return Look.values()[entityData.get(DATA_LOOK)];
    }

    public double ceiling() {
        return entityData.get(DATA_CEILING);
    }

    /** How often it has been hit. At {@link #HITS} it is on its way. */
    public int hits() {
        return entityData.get(DATA_HITS);
    }

    /** Hangs in its place, and nobody has brought it down yet. */
    boolean isHanging() {
        return isAlive() && hits() < HITS && position().closerThan(home, 0.05);
    }

    /** Slides along its rail to another place. */
    void slideTo(Vec3 home) {
        this.home = home;
    }

    /** As if somebody had hit it often enough. */
    void drop(@Nullable ServerPlayer by) {
        if (cracking >= 0 || falling) return;
        this.by = by;
        entityData.set(DATA_HITS, HITS);
        cracking = CRACKS;
        playSound(SoundEvents.CHAIN_BREAK, 2f, 0.6f);
        playSound(SoundEvents.GLASS_BREAK, 1.2f, 1.4f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || !(source.getEntity() instanceof ServerPlayer player)) return false;
        Entity with = source.getDirectEntity();
        if (with != null && with != player) {
            if (with == thrown) return false;
            thrown = with;
        }
        if (tickCount - lastHit < REST || cracking >= 0 || falling) return false;
        lastHit = tickCount;
        if (hits() + 1 >= HITS) {
            drop(player);
            return false;
        }
        entityData.set(DATA_HITS, hits() + 1);
        playSound(SoundEvents.CHAIN_HIT, 1.6f, 0.7f + 0.2f * hits());
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 0.8f + 0.2f * hits());
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY() + 1, getZ(), 14, 1.4, 0.3, 1.4, 0);
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (falling) {
            fall(level);
        } else if (cracking >= 0) {
            if (cracking % 3 == 0) ring(level);
            if (cracking-- == 0) {
                falling = true;
                playSound(SoundEvents.CHAIN_BREAK, 2f, 1f);
            }
        } else {
            Vec3 way = home.subtract(position());
            double left = way.length();
            Vec3 to = left <= GLIDE ? home : position().add(way.scale(GLIDE / left));
            if (left > 1e-4) setPos(to.x, to.y, to.z);
        }
    }

    private void fall(ServerLevel level) {
        speed = Math.min(FASTEST, speed + PULL);
        double from = getY(), to = Math.max(floor, from - speed);
        for (LivingEntity boss : level.getEntitiesOfClass(LivingEntity.class, new AABB(getX(), to, getZ(), getX(), from + 0.5, getZ()).inflate(RADIUS, 0, RADIUS), e -> e instanceof WeightTarget && e.isAlive())) {
            if (boss.position().subtract(position()).horizontalDistance() > RADIUS + boss.getBbWidth() / 4) continue;
            ((WeightTarget) boss).onWeight(new Vec3(getX(), to, getZ()), by);
            land(level, new Vec3(getX(), boss.getY(), getZ()));
            return;
        }
        setPos(getX(), to, getZ());
        if (to <= floor) land(level, position());
    }

    private void land(ServerLevel level, Vec3 at) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.6, at.z, 110, 1.6, 0.4, 1.6, 0.2);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.4, at.z, 40, 1.8, 0.3, 1.8, 0.1);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 24, 1.8, 0.1, 1.8, 0.05);
        playSound(SoundEvents.GLASS_BREAK, 2.4f, 0.6f);
        playSound(SoundEvents.ANVIL_LAND, 1.2f, 0.6f);
        ServerPlayer by = this.by != null && !this.by.isRemoved() ? this.by : null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS + 1.5, 2.5, RADIUS + 1.5))) {
            if (target instanceof ChandelierEntity) continue;
            Vec3 to = target.position().subtract(at).multiply(1, 0, 1);
            if (to.length() - target.getBbWidth() / 2 > RADIUS) continue;
            Vec3 out = to.lengthSqr() < 1e-4 ? Vec3.ZERO : to.normalize();
            if (target instanceof ServerPlayer player) {
                if (!player.isSpectator()) Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(out.scale(0.5).add(0, 0.25, 0)));
            } else if (KitTargeting.isValidTarget(by, target)) {
                Combat.api().damage(DamageEvent.of(by, target, HIT, DamageEvent.Kind.AREA, DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH).knockback(out.scale(0.6).add(0, 0.4, 0)));
            }
        }
        discard();
        if (onLanded != null) onLanded.accept(at, by);
    }

    /** Where it will land, drawn on the floor. */
    private void ring(ServerLevel level) {
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            level.sendParticles(RING, getX() + Math.cos(a) * RADIUS, floor + 0.12, getZ() + Math.sin(a) * RADIUS, 1, 0, 0, 0, 0);
        }
    }

    // ---- A thing and not a creature ----------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOOK, 0);
        builder.define(DATA_CEILING, 0f);
        builder.define(DATA_HITS, 0);
    }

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
