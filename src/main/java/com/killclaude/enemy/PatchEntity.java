package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.status.Statuses;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A round place on the floor that does something to players: white while it is only a warning, then it goes off once or stays
 * for a while. A Crawler's web and what the modifiers leave behind (docs/ENEMIES.md §4 and §5).
 */
public class PatchEntity extends Entity {
    /** What it does. {@code stays} is 0 for one that goes off once. */
    public enum Kind {
        WEB(1.8f, 20, 100, 1.0), EMBER(0.7f, 10, 60, 0.6), SHOCK(1.5f, 16, 0, 1.6), FROST(2f, 20, 0, 1.6), ECHO(1.2f, 16, 0, 1.6),
        /** The Ghostwriter's full stop: a drop of ink that hits once and leaves a puddle that slows. */
        INK(2f, 20, 120, 1.0);

        public final float radius;
        public final int warning, stays;
        /** Feet this high over it are clear of it. */
        final double tall;

        Kind(float radius, int warning, int stays, double tall) {
            this.radius = radius;
            this.warning = warning;
            this.stays = stays;
            this.tall = tall;
        }
    }

    public static final ResourceLocation EMBER = KcIds.id("embers"), SHOCK = KcIds.id("shock_ring"), ECHO = KcIds.id("echo"), INK = KcIds.id("ink_drop");
    /** A second. With what a modifier adds to every hit, 3 over the whole time. */
    public static final double BURN = 0.67;
    public static final double SHOCK_DAMAGE = 2, ECHO_DAMAGE = 1.6, INK_DAMAGE = 3;
    public static final int BURN_SECONDS = 3;
    private static final double WEB_SLOW = 0.4, FROST_SLOW = 0.6, INK_SLOW = 0.5;
    private static final int SLOW_TICKS = 40;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(PatchEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(PatchEntity.class, EntityDataSerializers.FLOAT);

    /** Whose pale picture stands there while it warns, and where from the middle of it. 0 for nobody's. */
    private static final EntityDataAccessor<Integer> DATA_GHOST = SynchedEntityData.defineId(PatchEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_GHOST_AT = SynchedEntityData.defineId(PatchEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_GHOST_YAW = SynchedEntityData.defineId(PatchEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable LivingEntity owner;

    public PatchEntity(EntityType<? extends PatchEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** On the floor at or up to three blocks under this point. */
    public static @Nullable PatchEntity place(Kind kind, LivingEntity owner, Vec3 over, float radius) {
        if (!(owner.level() instanceof ServerLevel level)) return null;
        var floor = level.clip(new ClipContext(over.add(0, 0.5, 0), over.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (floor.getType() == HitResult.Type.MISS) return null;
        PatchEntity patch = new PatchEntity(EnemyEntities.PATCH.get(), level);
        patch.owner = owner;
        patch.entityData.set(DATA_KIND, (byte) kind.ordinal());
        patch.entityData.set(DATA_RADIUS, radius);
        patch.setPos(floor.getLocation());
        level.addFreshEntity(patch);
        return patch;
    }

    public static @Nullable PatchEntity place(Kind kind, LivingEntity owner, Vec3 over) {
        return place(kind, owner, over, kind.radius);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_RADIUS, 1f);
        builder.define(DATA_GHOST, 0);
        builder.define(DATA_GHOST_AT, new Vector3f());
        builder.define(DATA_GHOST_YAW, 0f);
    }

    public Kind kind() {
        return Kind.values()[this.entityData.get(DATA_KIND)];
    }

    public float radius() {
        return this.entityData.get(DATA_RADIUS);
    }

    /** Leaves a picture of this enemy as it stands now. */
    public void showGhost(KcEnemyEntity enemy) {
        this.entityData.set(DATA_GHOST, enemy.getId());
        this.entityData.set(DATA_GHOST_AT, enemy.position().subtract(position()).toVector3f());
        this.entityData.set(DATA_GHOST_YAW, enemy.getYRot());
    }

    /** The enemy to draw a picture of, or null once there is nothing to show. */
    public @Nullable KcEnemyEntity ghost() {
        int id = this.entityData.get(DATA_GHOST);
        return id != 0 && isWarning() && level().getEntity(id) instanceof KcEnemyEntity enemy ? enemy : null;
    }

    public Vector3f ghostOffset() {
        return this.entityData.get(DATA_GHOST_AT);
    }

    public float ghostYaw() {
        return this.entityData.get(DATA_GHOST_YAW);
    }

    public boolean isWarning() {
        return this.tickCount < kind().warning;
    }

    /** How far the warning is, 0 to 1. */
    public float progress(float partialTick) {
        return Math.min(1, (this.tickCount + partialTick) / kind().warning);
    }

    /** How much of its time is left, 1 to 0, once it is there. */
    public float left(float partialTick) {
        return kind().stays == 0 ? 0 : Math.clamp(1 - (this.tickCount + partialTick - kind().warning) / kind().stays, 0f, 1f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        Kind kind = kind();
        // The Crawler hasn't thrown it yet.
        if (kind == Kind.WEB && isWarning() && (this.owner == null || !this.owner.isAlive())) {
            discard();
            return;
        }
        if (this.tickCount < kind.warning) return;
        if (this.tickCount == kind.warning) goOff(server, kind);
        for (Player player : level().getEntitiesOfClass(Player.class, AABB.ofSize(position(), radius() * 2 + 1, 6, radius() * 2 + 1))) {
            if (reaches(player, kind)) touch(player, kind);
        }
        if (this.tickCount >= kind.warning + kind.stays) discard();
        else if (kind == Kind.EMBER && this.tickCount % 6 == 0) server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 2, radius() * 0.4, 0.05, radius() * 0.4, 0.01);
    }

    private boolean reaches(Player player, Kind kind) {
        if (!player.isAlive() || player.isSpectator() || !CombatZones.isCombatZone(player)) return false;
        double up = player.getY() - getY();
        return player.position().subtract(position()).horizontalDistance() <= radius() + 0.15 && up < kind.tall && up > -1;
    }

    private void touch(Player player, Kind kind) {
        switch (kind) {
            case WEB -> Statuses.slow(player, WEB_SLOW, SLOW_TICKS);
            case FROST -> Statuses.slow(player, FROST_SLOW, SLOW_TICKS);
            case EMBER -> Statuses.burn(this.owner, player, EMBER, BURN, BURN_SECONDS);
            case SHOCK -> hit(player, SHOCK, SHOCK_DAMAGE);
            case ECHO -> hit(player, ECHO, ECHO_DAMAGE);
            case INK -> Statuses.slow(player, INK_SLOW, SLOW_TICKS);
        }
    }

    private void hit(Player player, ResourceLocation source, double amount) {
        Vec3 away = player.position().subtract(position()).multiply(1, 0, 1);
        Combat.api().damage(DamageEvent.of(this.owner, player, source, DamageEvent.Kind.AREA, amount).direct(this)
                .knockback((away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(0.25)).add(0, 0.15, 0)));
    }

    private void goOff(ServerLevel server, Kind kind) {
        ParticleOptions dust = switch (kind) {
            case WEB -> ParticleTypes.POOF;
            case EMBER -> ParticleTypes.FLAME;
            case SHOCK -> ParticleTypes.ELECTRIC_SPARK;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case ECHO -> ParticleTypes.CLOUD;
            case INK -> ParticleTypes.SQUID_INK;
        };
        SoundEvent sound = switch (kind) {
            case WEB -> SoundEvents.COBWEB_PLACE;
            case EMBER -> SoundEvents.FIRE_AMBIENT;
            case SHOCK -> SoundEvents.FIREWORK_ROCKET_TWINKLE;
            case FROST -> SoundEvents.GLASS_BREAK;
            case ECHO -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case INK -> SoundEvents.SLIME_BLOCK_FALL;
        };
        float r = radius();
        // The drop itself hits once. What it leaves only slows.
        if (kind == Kind.INK) for (Player player : level().getEntitiesOfClass(Player.class, AABB.ofSize(position(), r * 2 + 1, 6, r * 2 + 1))) if (reaches(player, kind)) hit(player, INK, INK_DAMAGE);
        server.sendParticles(dust, getX(), getY() + 0.15, getZ(), kind == Kind.EMBER ? 4 : 26, r * 0.45, 0.12, r * 0.45, kind == Kind.SHOCK ? 0.4 : 0.05);
        server.playSound(null, getX(), getY(), getZ(), sound, getSoundSource(), kind == Kind.EMBER ? 0.4f : 0.9f, kind == Kind.SHOCK ? 1.5f : 1.1f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
