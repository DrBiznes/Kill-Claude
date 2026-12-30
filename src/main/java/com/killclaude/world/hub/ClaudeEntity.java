package com.killclaude.world.hub;

import com.killclaude.combat.PlayerAlly;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Claude: a person with a player's body and a skin of their own. Cannot be hurt, pushed or saved with the world;
 * {@link Hub} puts everyone in their place and does the talking.
 */
public class ClaudeEntity extends PathfinderMob implements PlayerAlly {
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(ClaudeEntity.class, EntityDataSerializers.STRING);
    /** Holding still in a way nobody holds still. */
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(ClaudeEntity.class, EntityDataSerializers.BOOLEAN);

    private String role = "";
    private Vec3 post = Vec3.ZERO;
    private float postYaw;
    private int roam;
    private boolean renovated;
    private int stuckFor;

    public ClaudeEntity(EntityType<? extends ClaudeEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8, 0.15f));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.55, 0.004f) {
            @Override
            public boolean canUse() {
                return roam > 0 && super.canUse();
            }
        });
        // Someone at a post keeps facing whoever comes up to it.
        goalSelector.addGoal(3, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return roam > 0 && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, "host");
        builder.define(STUCK, false);
    }

    protected void cast(String role, String skin, Vec3 at, float yaw, int roam, boolean renovated) {
        this.role = role;
        this.post = at;
        this.postYaw = yaw;
        this.roam = roam;
        this.renovated = renovated;
        entityData.set(SKIN, skin);
        if (roam > 0) restrictTo(BlockPos.containing(at), roam);
        goHome();
    }

    /** Whether they stay at their place and turn back to it. Whoever walks about on their own doesn't. */
    protected boolean keepsPost() {
        return true;
    }

    private void goHome() {
        getNavigation().stop();
        moveTo(post.x, post.y, post.z, postYaw, 0);
        setYHeadRot(postYaw);
        setYBodyRot(postYaw);
    }

    /** Held in the air by a scene that moves him itself, a call for each tick. */
    public void hover(Vec3 at, float yaw) {
        post = at;
        postYaw = yaw;
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        setPos(at);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    public String role() {
        return role;
    }

    /** For a picture of somebody who is in no world (client/dev/FaceShots). */
    public void wear(String skin) {
        entityData.set(SKIN, skin);
    }

    public String skin() {
        return entityData.get(SKIN);
    }

    /** On the ground, legs out. */
    public boolean sits() {
        return false;
    }

    /** How the arms are held, beyond what they carry. */
    public enum Stance { NONE, READ, FISH }

    public Stance stance() {
        return Stance.NONE;
    }

    public boolean stuck() {
        return entityData.get(STUCK);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (keepsPost() && position().distanceToSqr(post) > (roam + 6) * (roam + 6)) goHome();
        if (!renovated) return;
        if (stuckFor > 0) {
            getNavigation().stop();
            if (--stuckFor == 0) entityData.set(STUCK, false);
        } else if (getRandom().nextInt(900) == 0) {
            stuckFor = 35;
            entityData.set(STUCK, true);
        }
    }

    /** Someone at a post turns back to it when nobody is near. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && keepsPost() && roam == 0 && tickCount % 40 == 0 && level().getNearestPlayer(this, 6) == null) {
            setYRot(postYaw);
            getLookControl().setLookAt(getX() - Math.sin(Math.toRadians(postYaw)) * 4, getEyeY(), getZ() + Math.cos(Math.toRadians(postYaw)) * 4);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) Hub.talk(server, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
