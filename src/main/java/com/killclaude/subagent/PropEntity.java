package com.killclaude.subagent;

import com.killclaude.combat.PlayerAlly;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A thing a Subagent turns into or brings: only seen, never hit, never saved. It goes after its {@link #life}. */
public class PropEntity extends Entity implements GeoEntity, PlayerAlly, Shape {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Quaternionf> TURNED = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Float> BIG = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> LOOK = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.LONG);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), OPENS = RawAnimation.begin().thenPlay("spawn").thenLoop("idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Ticks until it goes by itself. */
    protected int life = 200;

    public PropEntity(EntityType<? extends PropEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Puts one into the world, in the {@link Shape#lookOf look} of the pet it comes from. */
    static <T extends PropEntity> T spawn(EntityType<T> type, ServerPlayer owner, Vec3 at, int life, long look) {
        T prop = type.create(owner.level());
        PropEntity made = prop;
        made.life = life;
        made.entityData.set(OWNER, owner.getId());
        made.entityData.set(LOOK, look);
        prop.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        owner.level().addFreshEntity(prop);
        return prop;
    }

    /** The entity id of whoever it belongs to, on both sides. */
    public int ownerId() {
        return entityData.get(OWNER);
    }

    /** How much bigger than usual it is drawn. */
    public float big() {
        return entityData.get(BIG);
    }

    void big(float times) {
        entityData.set(BIG, times);
    }

    public Quaternionf turned() {
        return entityData.get(TURNED);
    }

    void turned(Quaternionf to) {
        entityData.set(TURNED, to);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && tickCount > life) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(BIG, 1f);
        builder.define(LOOK, 0L);
        builder.define(TURNED, new Quaternionf());
    }

    @Override
    public long look() {
        return entityData.get(LOOK);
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
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The flower has a "spawn" of its own: it opens from a bud.
        controllers.add(new AnimationController<>(this, "base", 0, state -> state.setAndContinue(getType() == SubagentProps.FLOWER.get() ? OPENS : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected @Nullable ServerPlayer serverOwner() {
        return level().getEntity(ownerId()) instanceof ServerPlayer player ? player : null;
    }
}
