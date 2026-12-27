package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.ProjectilePatterns;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A giant key The Tutorial drops. The entity stands on the floor from the start and only its picture falls, so nobody sees
 * it stutter. Once it is down it is solid, stops shots, and Space throws up whoever steps on it.
 */
public class KeyCapEntity extends Entity implements GeoEntity {
    public static final float SIZE = 2.2f, HEIGHT = 1.15f;
    /** The shadow alone, and the fall at the end of it. */
    public static final int LANDS = 28, FALL = 7;
    private static final int LIFE = 280;
    private static final float DAMAGE = 5;
    private static final double SPRING = 0.95;
    private static final String[] LEGENDS = {"W", "A", "S", "D", "SPACE"};
    public static final int SPACE = LEGENDS.length - 1;

    private static final EntityDataAccessor<Byte> DATA_KEY = SynchedEntityData.defineId(KeyCapEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_DOWN = SynchedEntityData.defineId(KeyCapEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TutorialEntity owner;

    public KeyCapEntity(EntityType<? extends KeyCapEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    void drop(TutorialEntity owner, int key, Vec3 floor) {
        this.owner = owner;
        this.entityData.set(DATA_KEY, (byte) key);
        setPos(floor.x, floor.y, floor.z);
    }

    public String legend() {
        return LEGENDS[Math.floorMod(this.entityData.get(DATA_KEY), LEGENDS.length)];
    }

    /** Landed, and solid. Works on both sides. */
    public boolean isDown() {
        return this.entityData.get(DATA_DOWN);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (this.owner == null || !this.owner.isAlive()) {
            discard();
            return;
        }
        if (!isDown()) {
            if (tickCount >= LANDS) land(server);
            return;
        }
        if (tickCount > LIFE) {
            shatter();
            return;
        }
        for (EnemyProjectileEntity shot : level().getEntitiesOfClass(EnemyProjectileEntity.class, getBoundingBox())) shot.discard();
        if (this.entityData.get(DATA_KEY) != SPACE) return;
        AABB top = new AABB(getX() - SIZE / 2, getY() + HEIGHT - 0.1, getZ() - SIZE / 2, getX() + SIZE / 2, getY() + HEIGHT + 0.15, getZ() + SIZE / 2);
        for (Player player : level().getEntitiesOfClass(Player.class, top, p -> p.onGround() && !p.isSpectator())) {
            Vec3 now = player.getDeltaMovement();
            player.setDeltaMovement(now.x, SPRING, now.z);
            player.hurtMarked = true;
            player.resetFallDistance();
            triggerAnim("main", "press");
            sound(SoundEvents.SLIME_BLOCK_FALL, 1.2f, 1.2f);
        }
    }

    private void land(ServerLevel server) {
        this.entityData.set(DATA_DOWN, true);
        triggerAnim("main", "land");
        sound(SoundEvents.STONE_BUTTON_CLICK_ON, 2f, 0.5f);
        sound(SoundEvents.MACE_SMASH_GROUND, 1.2f, 1.1f);
        server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 16, SIZE * 0.5, 0.05, SIZE * 0.5, 0.05);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox(), p -> p.isAlive() && !p.isSpectator())) {
            // On top of it afterwards: nobody is ever stuck inside.
            player.teleportTo(player.getX(), getY() + HEIGHT, player.getZ());
            Combat.api().damage(DamageEvent.of(this.owner, player, KcIds.ATK_TUTORIAL_KEY, DamageEvent.Kind.AREA, DAMAGE).direct(this));
        }
        for (Vec3 way : ProjectilePatterns.ring(8, this.random.nextFloat() * 45)) {
            EnemyProjectiles.spawn(server, this.owner, position().add(way.scale(SIZE * 0.5 + 0.7)).add(0, 0.3, 0), way, 7, ProjectileColor.BLUE, 3, KcIds.ATK_TUTORIAL_KEY, 18, true);
        }
    }

    /** Broken by its time, by its maker walking into it, or by the end of the round. */
    void shatter() {
        if (isRemoved() || !(level() instanceof ServerLevel server)) return;
        if (isDown()) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_CONCRETE.defaultBlockState()), getX(), getY() + 0.6, getZ(), 50, 0.7, 0.4, 0.7, 0.1);
            sound(SoundEvents.CALCITE_BREAK, 1.6f, 0.7f);
        }
        discard();
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle")))
                .triggerableAnim("land", RawAnimation.begin().thenPlay("land")).triggerableAnim("press", RawAnimation.begin().thenPlay("press")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isDown() && !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    /** The picture starts high above it. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().expandTowards(0, isDown() ? 0 : 16, 0);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KEY, (byte) 0);
        builder.define(DATA_DOWN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
