package com.killclaude.follower;

import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.TalkingClaude;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Claude's body in a run. {@link WalkingClaude} decides what it does. Shots, hits, crosshairs and people go through it. */
public class FollowerEntity extends TalkingClaude {
    private static final int CLAY = 0xD97757;
    private static final EntityDataAccessor<Boolean> WRONG = SynchedEntityData.defineId(FollowerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(FollowerEntity.class, EntityDataSerializers.BYTE);

    public FollowerEntity(EntityType<? extends FollowerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WRONG, false);
        builder.define(STANCE, (byte) 0);
    }

    void appear(Vec3 at, float yaw) {
        cast(Hub.HOST, Hub.HOST, at, yaw, 0, false);
        setCustomName(Component.translatable("killclaude.hub.name.host").withColor(CLAY));
        setCustomNameVisible(true);
    }

    @Override
    protected boolean keepsPost() {
        return false;
    }

    /** For a moment the face isn't his (STORY §2). */
    public boolean wrongFace() {
        return entityData.get(WRONG);
    }

    void wrongFace(boolean on) {
        entityData.set(WRONG, on);
    }

    @Override
    public Stance stance() {
        return Stance.values()[entityData.get(STANCE)];
    }

    void stance(Stance stance) {
        entityData.set(STANCE, (byte) stance.ordinal());
    }

    // ---- Never in anybody's way ---------------------------------------------------------------------

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    /** Runs are started at the gate, not here. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
