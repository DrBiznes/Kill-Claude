package com.killclaude.world.locals;

import com.killclaude.combat.PlayerAlly;
import com.killclaude.world.shop.Vendor;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Somebody who lives in a layer: does their one thing, looks up and says a line when you come near, and hides from a fight.
 * You walk through them, shots pass through them, and nothing hurts them.
 */
public class LocalEntity extends PathfinderMob implements GeoEntity, PlayerAlly, Vendor {
    /** What they are up to on top of their one thing. */
    public enum Mood { USUAL, HIDING, CHEERING }

    private static final EntityDataAccessor<Integer> LOOKS = SynchedEntityData.defineId(LocalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(LocalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(LocalEntity.class, EntityDataSerializers.COMPONENT);

    /** Somebody this near has come to them, and has left only when they are this far. */
    private static final double IN = 4.5, OUT = 9;
    /** Whoever comes back sooner than this is not greeted again. */
    private static final int AWAY = 20 * 60;
    /** How long somebody who walks stays at each end. */
    private static final int REST = 50;
    private static final double PACE = 0.35;
    /** Called over, they hurry, and stop this far from where they were called to. */
    private static final double RUN = 0.62, COMES = 2.6;

    private static final RawAnimation MOVE = RawAnimation.begin().thenLoop("move"), TALK = RawAnimation.begin().thenLoop("talk"), CHEER = RawAnimation.begin().thenLoop("cheer"),
            HIDE = RawAnimation.begin().thenPlayAndHold("hide"), WAVE = RawAnimation.begin().thenPlay("wave");
    private static final RawAnimation[] ACTS = java.util.Arrays.stream(Act.values()).map(act -> RawAnimation.begin().thenLoop(act.animation())).toArray(RawAnimation[]::new);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String who = "";
    private Vec3 post = Vec3.ZERO;
    private float postYaw;
    private @Nullable Vec3 other;
    private boolean outward, glad;
    private int restUntil, gladSince;
    private final Map<UUID, Boolean> near = new HashMap<>();
    private final Map<UUID, Integer> left = new HashMap<>();
    /** What is still unsaid, for each event. Everything is said once before anything is said twice. */
    private final Map<String, Deque<String>> unsaid = new HashMap<>();
    private final Map<String, String> last = new HashMap<>();
    private int quietAt, faceUntil;
    private @Nullable Vec3 face;
    /** Client side: when the line began. */
    private int saysSince;
    /** Somebody has called them over for a talk: where to, and how long they have got nowhere. */
    private @Nullable Vec3 called;
    private int stuck;
    private Vec3 was = Vec3.ZERO;
    /** Until when they may take their time walking home. */
    private int homeBy;

    public LocalEntity(EntityType<? extends LocalEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    /** They turn as a whole: their head is most of them. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = yHeadRot = getYRot();
            }
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOKS, 0);
        builder.define(MOOD, 0);
        builder.define(SAYS, Component.empty());
    }

    /**
     * @param who    where their lines are, as {@link LocalLines} has it
     * @param paint  from 1 to {@link Folk#PAINTS}
     * @param at     feet, in the world
     * @param other  the far end of their walk, or null
     * @param keeper whether they mind the shop, and so wear the apron
     */
    public void settle(Folk folk, String who, int paint, Act act, Vec3 at, float yaw, @Nullable Vec3 other, boolean keeper) {
        this.who = who;
        this.post = at;
        this.postYaw = yaw;
        this.other = other;
        entityData.set(LOOKS, folk.ordinal() | paint << 4 | act.ordinal() << 8 | (keeper ? 1 << 16 : 0) | folk.dress(who) << 20);
        setCustomName(Component.translatable(LocalLines.name(who)));
        setCustomNameVisible(true);
        moveTo(at.x, at.y, at.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    public String who() {
        return who;
    }

    public Folk folk() {
        return Folk.values()[entityData.get(LOOKS) & 15];
    }

    public int paint() {
        return Math.max(1, entityData.get(LOOKS) >> 4 & 15);
    }

    public Act act() {
        return Act.values()[entityData.get(LOOKS) >> 8 & 255];
    }

    public boolean keeper() {
        return (entityData.get(LOOKS) >> 16 & 1) != 0;
    }

    /** {@link Folk#dress}. */
    public int dress() {
        return entityData.get(LOOKS) >> 20 & 63;
    }

    public Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    /** Down while a fight is near. */
    public void hide(boolean on) {
        if (on == (mood() == Mood.HIDING)) return;
        if (on) {
            getNavigation().stop();
            hush();
        }
        entityData.set(MOOD, (on ? Mood.HIDING : glad ? Mood.CHEERING : Mood.USUAL).ordinal());
    }

    /** Their Opus is free. From now on they cheer, and say so. */
    public void rejoice() {
        if (glad) return;
        glad = true;
        gladSince = tickCount;
        left.clear();
        near.clear();
        getNavigation().stop();
        hush();
        entityData.set(MOOD, Mood.CHEERING.ordinal());
    }

    /** For how many ticks they have been cheering. */
    int gladFor() {
        return glad ? tickCount - gladSince : 0;
    }

    // ---- What they do ---------------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount >= quietAt && talking()) hush();
        if (called != null) {
            come();
            return;
        }
        if (mood() != Mood.HIDING && tickCount % 5 == 0) greet();
        if (position().distanceToSqr(post) > 32 * 32 || getY() < post.y - 8) {
            getNavigation().stop();
            moveTo(post.x, post.y, post.z, postYaw, 0);
        }
        boolean busy = mood() != Mood.USUAL || talking() || tickCount < faceUntil;
        if (busy) {
            if (!getNavigation().isDone()) getNavigation().stop();
            restUntil = tickCount + 10;
            if (face != null && tickCount < faceUntil) turn((float) (Mth.atan2(face.z - getZ(), face.x - getX()) * Mth.RAD_TO_DEG) - 90);
        } else if (other != null) {
            walk();
        } else if (position().subtract(post).horizontalDistanceSqr() > 0.6) {
            goHome();
        } else {
            turn(postYaw);
        }
    }

    // ---- Called over (the first arrival, world/hub/opening) -------------------------------------

    /**
     * Come here for a talk, at a run. They stay until {@link #release}, greet nobody and say only what {@link #say(Component, int)}
     * gives them. A way they can't walk they take in a puff, like the Claude who comes along.
     */
    public void call(Vec3 to) {
        if (called == null) stuck = 0;
        called = to;
    }

    /** Whether they have been called, and are as near as they come. */
    public boolean there() {
        return called != null && position().subtract(called).horizontalDistanceSqr() < COMES * COMES && Math.abs(getY() - called.y) < 3;
    }

    /** Look there while they are called. */
    public void attend(Vec3 at) {
        face = at;
    }

    /** One line of a talk somebody else leads. */
    public void say(Component line, int ticks) {
        entityData.set(SAYS, line, true);
        quietAt = tickCount + ticks;
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.6f);
    }

    /** Back to their post and their one thing. Whoever stands by has been greeted. */
    public void release() {
        if (called == null) return;
        called = null;
        face = null;
        hush();
        homeBy = tickCount + 20 * 20;
        restUntil = tickCount + 15;
        for (ServerPlayer player : ((ServerLevel) level()).players()) if (player.distanceTo(this) < OUT) near.put(player.getUUID(), true);
    }

    private void come() {
        if (mood() == Mood.HIDING) return;
        if (there()) {
            if (!getNavigation().isDone()) getNavigation().stop();
            if (face != null) turn((float) (Mth.atan2(face.z - getZ(), face.x - getX()) * Mth.RAD_TO_DEG) - 90);
            stuck = 0;
            return;
        }
        if (tickCount % 5 == 0) getNavigation().moveTo(called.x, called.y, called.z, RUN);
        stuck = position().distanceToSqr(was) < 0.0025 ? stuck + 1 : Math.max(0, stuck - 1);
        was = position();
        if (stuck > 30) {
            // Two steps short of it, on whatever side they came from.
            Vec3 from = position().subtract(called).multiply(1, 0, 1);
            Vec3 at = from.lengthSqr() < 0.01 ? called : called.add(from.normalize().scale(COMES - 0.6));
            puffTo(level().noCollision(getDimensions(getPose()).makeBoundingBox(at)) ? at : called);
            stuck = 0;
        }
    }

    private void goHome() {
        if (tickCount > homeBy) {
            puffTo(post);
            setYRot(postYaw);
            setYHeadRot(postYaw);
        } else if (tickCount >= restUntil && getNavigation().isDone()) {
            getNavigation().moveTo(post.x, post.y, post.z, PACE * 1.3);
            restUntil = tickCount + 20;
        }
    }

    private void puffTo(Vec3 at) {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 8, 0.3, 0.3, 0.3, 0);
        getNavigation().stop();
        teleportTo(at.x, at.y, at.z);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.6, at.z, 8, 0.3, 0.3, 0.3, 0);
    }

    private void walk() {
        Vec3 goal = outward ? other : post;
        if (position().subtract(goal).horizontalDistanceSqr() < 0.6) {
            outward = !outward;
            getNavigation().stop();
            restUntil = tickCount + REST;
        } else if (tickCount >= restUntil && getNavigation().isDone()) {
            getNavigation().moveTo(goal.x, goal.y, goal.z, PACE);
            // No way there just now: not every tick.
            restUntil = tickCount + 20;
        }
    }

    private void turn(float yaw) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
        setYHeadRot(getYRot());
    }

    private void greet() {
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            UUID id = player.getUUID();
            double far = player.distanceTo(this);
            if (near.containsKey(id)) {
                if (far < OUT && player.isAlive()) continue;
                near.remove(id);
                left.put(id, tickCount);
            } else if (far < IN && player.isAlive() && !player.isSpectator()) {
                near.put(id, true);
                if (tickCount - left.getOrDefault(id, -AWAY) < AWAY || talking()) continue;
                face(player);
                if (act().holds.isEmpty() && act() != Act.SIT) triggerAnim("action", "wave");
                say(glad ? LocalLines.GLAD : LocalLines.WORRIED);
            }
        }
    }

    private void face(Player player) {
        // Whoever sits stays as they sit.
        if (act() == Act.SIT) return;
        face = player.position();
        faceUntil = tickCount + 70;
    }

    // ---- Talking --------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // Not while the last line is still being written.
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer && called == null && mood() != Mood.HIDING && tickCount > quietAt - 50) {
            face(player);
            say(glad ? LocalLines.GLAD : LocalLines.WORRIED);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void bought() {
        triggerAnim("action", "wave");
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.1, getZ(), 8, 0.4, 0.3, 0.4, 0);
        say(LocalLines.BUY);
    }

    @Override
    public void tooPoor(int missing) {
        say(LocalLines.POOR, missing);
    }

    @Override
    public void alreadyHad() {
        say(LocalLines.HAD);
    }

    private void say(String event, Object... with) {
        if (mood() == Mood.HIDING) return;
        Deque<String> bag = unsaid.computeIfAbsent(event, k -> new ArrayDeque<>());
        if (bag.isEmpty()) {
            List<String> lines = new ArrayList<>(LocalLines.of(who, event));
            if (lines.isEmpty()) return;
            // The first time in the order they were written, because the first says most about them.
            if (last.containsKey(event)) {
                Collections.shuffle(lines, new java.util.Random(getRandom().nextLong()));
                if (lines.size() > 1 && lines.getFirst().equals(last.get(event))) Collections.swap(lines, 0, 1);
            }
            bag.addAll(lines);
        }
        String line = bag.poll();
        last.put(event, line);
        Component said = Component.translatable(line, with);
        entityData.set(SAYS, said, true);
        quietAt = tickCount + 60 + said.getString().length();
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.6f);
    }

    public void hush() {
        quietAt = tickCount;
        entityData.set(SAYS, Component.empty());
    }

    public boolean talking() {
        return !says().getString().isEmpty();
    }

    /** Empty while they are quiet. */
    public Component says() {
        return entityData.get(SAYS);
    }

    public int saysFor() {
        return tickCount - saysSince;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) saysSince = tickCount;
    }

    // ---- Small things in the air, on the client ---------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) return;
        double yaw = Math.toRadians(getYRot());
        Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        if (folk() == Folk.COTTAGER && tickCount % 9 == 0) {
            Vec3 at = position().add(right.scale(4.5 / 16)).add(ahead.scale(-2 / 16.0));
            level().addParticle(ParticleTypes.SMOKE, at.x, at.y + (mood() == Mood.HIDING ? 0.7 : 1.3), at.z, 0, 0.02, 0);
        }
        if (mood() != Mood.USUAL || talking()) return;
        Vec3 at = position().add(ahead.scale(0.9)).add(right.scale(0.2));
        switch (act()) {
            case WATER -> {
                if (tickCount % 3 == 0) level().addParticle(ParticleTypes.FALLING_WATER, at.x + getRandom().nextGaussian() * 0.1, at.y + 0.4, at.z + getRandom().nextGaussian() * 0.1, 0, 0, 0);
            }
            case DIG, SWEEP -> {
                if (tickCount % 20 != 0) return;
                BlockState ground = level().getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
                if (ground.isAir()) return;
                for (int i = 0; i < 4; i++) level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, ahead.x * 0.1, 0.1, ahead.z * 0.1);
            }
            default -> {}
        }
    }

    // ---- In nobody's way --------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    /** Nobody to click on while they hide: a fight is on. */
    @Override
    public boolean isPickable() {
        return mood() != Mood.HIDING && super.isPickable();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    // ---- Animation --------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<LocalEntity>(this, "base", 4, state -> state.setAndContinue(switch (mood()) {
            case HIDING -> HIDE;
            case CHEERING -> CHEER;
            case USUAL -> state.isMoving() ? MOVE : talking() && act() != Act.SIT ? TALK : ACTS[act().ordinal()];
        })));
        controllers.add(new AnimationController<LocalEntity>(this, "action", 3, state -> PlayState.STOP).triggerableAnim("wave", WAVE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
