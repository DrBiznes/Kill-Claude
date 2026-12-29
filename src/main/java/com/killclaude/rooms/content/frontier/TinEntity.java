package com.killclaude.rooms.content.frontier;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A thing of tin that the layer's games move about: a target, The Barker, Odds-On, his horse. It is a model and nothing more.
 * The game that owns it says where it is, which loop it plays and what it does once, and keeps the boxes that a shot can hit.
 * Nothing touches it, nothing saves it.
 */
public class TinEntity extends Entity implements GeoEntity, com.killclaude.camera.Filmed {
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(TinEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LOOP = SynchedEntityData.defineId(TinEntity.class, EntityDataSerializers.STRING);

    /** What can be played once, by any kind that has it. Those that hold stay as they end until the next. */
    private static final String[] ONCE = {"up", "spawn", "attack_hat", "attack_megaphone", "attack_left_hand", "attack_right_hand", "hit_hat", "hit_megaphone",
            "hit_left_hand", "hit_right_hand", "cabinet_open", "attack_bale", "start", "hurt"};
    private static final String[] HELD = {"hit", "telegraph_hat", "telegraph_megaphone", "telegraph_left_hand", "telegraph_right_hand", "rocket", "telegraph_bale", "jump",
            "rocket_off"};

    /** Not to be seen yet: its film still shows the place without it, or it belongs to something that is being filmed. */
    private static final EntityDataAccessor<Boolean> WAITS = SynchedEntityData.defineId(TinEntity.class, EntityDataSerializers.BOOLEAN);
    private int shownAt = -1, upTicks = 20;
    /** Somebody can right-click it, and what happens then, on the server. */
    private static final EntityDataAccessor<Boolean> TALKS = SynchedEntityData.defineId(TinEntity.class, EntityDataSerializers.BOOLEAN);
    private java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> used;
    private String rises = "";

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TinEntity(EntityType<? extends TinEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, "target_can");
        builder.define(LOOP, "idle");
        builder.define(WAITS, false);
        builder.define(TALKS, false);
    }

    /** From now on a right click on it does this. */
    public void talks(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> used) {
        this.used = used;
        entityData.set(TALKS, true);
    }

    @Override
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (!entityData.get(TALKS)) return net.minecraft.world.InteractionResult.PASS;
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player instanceof net.minecraft.server.level.ServerPlayer server && used != null) used.accept(server);
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    /**
     * It comes in with a film, as a boss does (README §5: the third round is against the branch's machine): out of sight for
     * {@code lead} ticks, then there, doing {@code rises} once.
     *
     * @param rises what it does as it appears, or "" for nothing: must be one of the things it can do once
     * @param up    how long that takes
     */
    public void comesIn(int lead, String rises, int up) {
        entityData.set(WAITS, true);
        shownAt = tickCount + lead;
        this.rises = rises;
        upTicks = up;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || shownAt < 0 || tickCount < shownAt) return;
        shownAt = -1;
        entityData.set(WAITS, false);
        if (!rises.isEmpty()) act(rises);
    }

    @Override
    public String filmId() {
        return kind();
    }

    @Override
    public net.minecraft.network.chat.Component filmName() {
        return net.minecraft.network.chat.Component.translatable("killclaude.frontier." + kind());
    }

    @Override
    public boolean waits() {
        return entityData.get(WAITS);
    }

    @Override
    public int getUpTicks() {
        return upTicks;
    }

    /** @param kind the name of its files, such as {@code target_duck}; {@code target_duck_gold} is the duck in another paint */
    public TinEntity kind(String kind) {
        entityData.set(KIND, kind);
        return this;
    }

    public String kind() {
        return entityData.get(KIND);
    }

    /** What it does when it does nothing else. */
    public void loop(String animation) {
        if (!entityData.get(LOOP).equals(animation)) entityData.set(LOOP, animation);
    }

    /** Once, now, for everybody who sees it. */
    public void act(String animation) {
        triggerAnim("act", animation);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "loop", 3, state -> state.setAndContinue(RawAnimation.begin().thenLoop(entityData.get(LOOP)))));
        AnimationController<TinEntity> act = new AnimationController<>(this, "act", 0, state -> PlayState.STOP);
        for (String name : ONCE) act.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        for (String name : HELD) act.triggerableAnim(name, RawAnimation.begin().thenPlayAndHold(name));
        controllers.add(act);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    /** The biggest of them is four blocks tall and eleven long, and it must not blink out at the screen's edge. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    public boolean isPickable() {
        return entityData.get(TALKS);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
