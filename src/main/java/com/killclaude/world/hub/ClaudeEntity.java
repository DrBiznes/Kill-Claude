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
import org.jetbrains.annotations.Nullable;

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
    /** Where somebody has sent them, away from their post, or null. */
    private @Nullable Vec3 errand;
    private Vec3 lastSeen = Vec3.ZERO;
    private int noFurther;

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

    private void goHome() {
        getNavigation().stop();
        moveTo(post.x, post.y, post.z, postYaw, 0);
        setYHeadRot(postYaw);
        setYBodyRot(postYaw);
    }

    /** On foot to somewhere else, which is their post from then on. Safe to call again while they are on their way. */
    public void walkTo(Vec3 to) {
        errand = to;
        post = to;
    }

    /** @return true while they are on their way */
    private boolean walk() {
        if (errand == null) return false;
        if (position().distanceToSqr(errand) < 1.5 * 1.5) {
            errand = null;
            getNavigation().stop();
            return false;
        }
        if (getNavigation().isDone()) getNavigation().moveTo(errand.x, errand.y, errand.z, 1.15);
        if (tickCount % 20 != 0) return true;
        noFurther = position().distanceToSqr(lastSeen) < 1 ? noFurther + 1 : 0;
        lastSeen = position();
        // Something is in the way that should not be. Better a hop than a guide who stands at a fence.
        if (noFurther >= 4) {
            moveTo(errand.x, errand.y, errand.z, getYRot(), 0);
            noFurther = 0;
        }
        return true;
    }

    public String role() {
        return role;
    }

    public String skin() {
        return entityData.get(SKIN);
    }

    /** On the ground, legs out. */
    public boolean sits() {
        return false;
    }

    public boolean stuck() {
        return entityData.get(STUCK);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (walk()) return;
        if (position().distanceToSqr(post) > (roam + 6) * (roam + 6)) goHome();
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
        if (!level().isClientSide && roam == 0 && tickCount % 40 == 0 && level().getNearestPlayer(this, 6) == null) {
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
