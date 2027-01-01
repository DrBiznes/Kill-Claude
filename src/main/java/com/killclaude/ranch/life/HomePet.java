package com.killclaude.ranch.life;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.physics.SableBridge;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentSkin;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * A pet at home, on the server and seen by everybody. {@link Meadow} makes it, thinks for it and takes it away, so it is never saved. It is a
 * puppet: {@link #go}, {@link #leap}, {@link #hold}, {@link #loop} and {@link #act} are what an {@link Activity} moves it with.
 */
public final class HomePet extends SubagentEntity {
    /** Two of its speeds, for {@link #go}: a stroll of two blocks a second and a run of four. */
    public static final double WALK = 0.56, RUN = 0.80;
    /** Ticks without getting anywhere until it gives up on a way. */
    private static final int STUCK = 30;

    /** What the others see of what it does. BUSY is anything with an activity. */
    public enum Seen { UP, NAP, BUSY }

    private static final EntityDataAccessor<Optional<UUID>> WHOSE = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> WRAPPED = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<Byte> SEEN = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.BYTE);
    /** The looping animation it is in instead of standing and walking, or empty. */
    private static final EntityDataAccessor<String> LOOP = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.STRING);
    /** Which seat of the toy it sits on. */
    private static final EntityDataAccessor<Byte> SEAT = SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.BYTE);

    // Server only.
    private @Nullable Meadow meadow;
    private Shares.Who who;
    private Herd.One one;
    /** What it has on, as well sewn and in the colours as its owner has them. */
    private Outfit wears;
    /** What it is doing, or null. Only {@link Activity} and {@link Meadow} change it. */
    @Nullable Activity doing;
    /** Whether it should be in bed, and whether it lies there. */
    boolean nap, lies;
    int bed = -1;
    /** Ticks until it has another idea of its own while nobody has one for it. */
    int rest;
    private @Nullable Vec3 goal, held;
    private double speed;
    private boolean straight, waits, lost;
    private int still, quietAt;
    private Vec3 last = Vec3.ZERO;
    private @Nullable Leap leap;

    private record Leap(Vec3 from, Vec3 to, double high, int ticks, int since, @Nullable Consumer<HomePet> then) {}

    private int saysSince;

    public HomePet(EntityType<? extends HomePet> type, Level level) {
        super(type, level);
    }

    static HomePet make(Meadow meadow, Shares.Who who, Herd.One one, Gear gear, Vec3 at) {
        HomePet pet = new HomePet(LifeModule.PET.get(), meadow.level);
        pet.meadow = meadow;
        pet.who = who;
        pet.entityData.set(WHOSE, Optional.of(who.owner()));
        pet.moveTo(at.x, at.y, at.z, pet.random.nextFloat() * 360, 0);
        pet.yBodyRot = pet.yHeadRot = pet.getYRot();
        pet.wear(one, gear);
        return pet;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WHOSE, Optional.empty());
        builder.define(WRAPPED, false);
        builder.define(SAYS, Component.empty());
        builder.define(SEEN, (byte) 0);
        builder.define(LOOP, "");
        builder.define(SEAT, (byte) 0);
    }

    // ---- Who it is -----------------------------------------------------------------------------------

    /** On both sides: whose it is. Null only for a moment on the client. */
    public @Nullable UUID whose() {
        return entityData.get(WHOSE).orElse(null);
    }

    public boolean of(Player player) {
        return player.getUUID().equals(whose());
    }

    /** Server only. */
    public Shares.Who who() {
        return who;
    }

    /** Server only: what its owner has written down about it. */
    public Herd.One one() {
        return one;
    }

    @Nullable Meadow meadow() {
        return meadow;
    }

    /** What it is painted with, wears and is called can change while it is here. */
    void wear(Herd.One now, Gear gear) {
        Outfit outfit = gear.outfit(now);
        if (now.equals(one) && outfit.equals(wears)) return;
        wears = outfit;
        boolean opened = one != null && one.wrapped() && !now.wrapped();
        one = now;
        entityData.set(WRAPPED, now.wrapped());
        if (now.wrapped()) {
            look(now.isA(), SubagentSkin.CLAY);
            return;
        }
        look(now.isA(), now.look());
        wear(outfit);
        if (opened) {
            hop(0.42);
            say(Component.translatable("killclaude.ranch.opened"));
        }
    }

    @Override
    public boolean wrapped() {
        return entityData.get(WRAPPED);
    }

    public Seen seen() {
        return Seen.values()[entityData.get(SEEN)];
    }

    // ---- What an activity moves it with ------------------------------------------------------------------

    /** Off to that point of the world, by itself: ask {@link #there}. Asking again for the same point costs nothing. */
    public void go(Vec3 to, double fast) {
        speed = fast;
        if (goal != null && goal.distanceToSqr(to) < 0.01) return;
        // A ball that rolls is a new goal each tick. It turns to it, and looks for a way only if it needs one.
        boolean near = goal != null && goal.distanceToSqr(to) < 4 && straight;
        goal = to;
        still = 0;
        lost = false;
        straight = meadow != null && meadow.straight(position(), to);
        if (straight) {
            getNavigation().stop();
            waits = false;
        } else if (!near || !waits) waits = true;
    }

    public void stop() {
        goal = null;
        waits = lost = false;
        still = 0;
        getNavigation().stop();
        setZza(0);
        setSpeed(0);
    }

    @Nullable Vec3 goal() {
        return goal;
    }

    public boolean going() {
        return goal != null;
    }

    /** Within that far of the point, seen from above and not a floor away. */
    public boolean there(Vec3 at, double near) {
        return from(at) < near && Math.abs(at.y - getY()) < 1.6;
    }

    /**
     * {@link #go}, as a question: true once it is there. Whoever gets nowhere, or takes longer than the way could take, is there with a puff, so
     * that nobody ever waits for somebody who doesn't come.
     */
    public boolean gone(Vec3 to, double fast) {
        if (there(to, 0.45)) {
            stop();
            return true;
        }
        go(to, fast);
        if (!lost) return false;
        pop(to);
        return true;
    }

    /** With a puff, somewhere else. */
    public void pop(Vec3 to) {
        stop();
        puff(4);
        moveTo(to.x, to.y, to.z, getYRot(), 0);
        setDeltaMovement(Vec3.ZERO);
        SableBridge.letGo(this);
        puff(4);
    }

    /** Distance seen from above. */
    public double from(Vec3 at) {
        return Math.hypot(at.x - getX(), at.z - getZ());
    }

    /** Turns to it, at most so many degrees now. */
    public void turn(Vec3 to, float most) {
        if (from(to) > 0.05) facing(Mth.approachDegrees(getYRot(), KcEnemyEntity.yawOf(to.x - getX(), to.z - getZ()), most));
    }

    public void facing(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** Up with so many blocks a tick, and down again by itself. */
    public void hop(double up) {
        if (onGround()) setDeltaMovement(getDeltaMovement().x, up, getDeltaMovement().z);
    }

    /** Off its feet at exactly that point, through anything, until {@link #down}. Say it every tick for one that moves. */
    public void hold(Vec3 at, float yaw) {
        goal = null;
        leap = null;
        held = at;
        loose(true);
        setPos(at.x, at.y, at.z);
        facing(yaw);
    }

    public boolean propped() {
        return held != null;
    }

    /** On its own feet again, wherever it is. */
    public void down() {
        held = null;
        leap = null;
        stopRiding();
        loose(false);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }

    /**
     * In a bow to that point, through anything, and there it stands on its own feet.
     *
     * @param high over the higher end of the two
     * @param then called on landing, or null. Not if the activity ends before
     */
    public void leap(Vec3 to, double high, int ticks, @Nullable Consumer<HomePet> then) {
        stopRiding();
        goal = null;
        held = null;
        leap = new Leap(position(), to, high, Math.max(1, ticks), tickCount, then);
        loose(true);
    }

    public boolean leaping() {
        return leap != null;
    }

    private void loose(boolean so) {
        noPhysics = so;
        setNoGravity(so);
        SableBridge.letGo(this);
        if (so) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
        }
    }

    /** One of its animations, over whatever it is doing. */
    public void act(String animation) {
        play(animation);
    }

    /** This one over and over instead of standing and walking, until it is empty. */
    public void loop(String animation) {
        if (!entityData.get(LOOP).equals(animation)) entityData.set(LOOP, animation);
    }

    public String loop() {
        return entityData.get(LOOP);
    }

    /** Something over its head for everybody to see, or nothing. */
    public void carry(ItemStack stack) {
        showHeld(stack);
    }

    /** Its trick, if it knows one. */
    public void showOff() {
        if (one.trick() != null && !one.wrapped()) act(one.trick());
    }

    /** What its kind does, acted out on the spot, with nothing coming of it. */
    public void perform() {
        if (!one.wrapped()) act(one.kind());
    }

    /** On a toy, in that seat. */
    boolean sit(Entity on, int seat) {
        stop();
        entityData.set(SEAT, (byte) seat);
        return startRiding(on, true);
    }

    int seat() {
        return entityData.get(SEAT);
    }

    /** As if nothing had ever been asked of it. */
    void calm() {
        stop();
        loop("");
        carry(ItemStack.EMPTY);
        setInvisible(false);
        if (held != null || leap != null || isPassenger()) down();
    }

    // ---- Each tick -------------------------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new PetPaths(this, level);
    }

    @Override
    protected void customServerAiStep() {
        if (meadow == null) return;
        if (tickCount == quietAt) entityData.set(SAYS, Component.empty());
        if (getY() < meadow.world(Vec3.ZERO).y - 60) pop(meadow.spot(null));
        if (leap != null) arc();
        else if (goal != null) step();
    }

    private void arc() {
        Leap now = leap;
        double t = Math.min(1, (tickCount - now.since) / (double) now.ticks);
        Vec3 flat = now.from.lerp(now.to, t);
        // Through both ends, and as high as asked over the higher one.
        double top = Math.max(now.from.y, now.to.y) + now.high, a = top - now.from.y, b = top - now.to.y;
        double turn = Math.sqrt(a) / (Math.sqrt(a) + Math.sqrt(b) + 1e-9), y = t < turn ? top - a * Mth.square((turn - t) / turn) : top - b * Mth.square((t - turn) / Math.max(1e-9, 1 - turn));
        setPos(flat.x, y, flat.z);
        if (t < 1) return;
        leap = null;
        loose(false);
        fallDistance = 0;
        if (now.then != null && doing != null) now.then.accept(this);
    }

    private void step() {
        if (from(goal) < 0.25 && Math.abs(goal.y - getY()) < 1.2) {
            stop();
            return;
        }
        if (waits) {
            // One search a tick for all of them together.
            if (!meadow.mayLook()) return;
            waits = false;
            Path path = ((PetPaths) getNavigation()).way(goal);
            if (path == null) lost = true;
            else getNavigation().moveTo(path, speed);
        }
        if (straight) getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, speed);
        else if (!lost && getNavigation().isDone()) {
            // The way ends in the middle of a block, and the point may be beside it.
            if (from(goal) < 1.8 && Math.abs(goal.y - getY()) < 1.2) getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, speed);
            else lost = true;
        } else getNavigation().setSpeedModifier(speed);
        still = position().subtract(last).horizontalDistanceSqr() < 0.0004 ? still + 1 : 0;
        last = position();
        if (still > STUCK) lost = true;
    }

    /** For tests: whether a way over the ranch leads there from where it stands. */
    public boolean reaches(Vec3 to) {
        Vec3 was = goal;
        goal = to;
        Path path = ((PetPaths) getNavigation()).way(to);
        goal = was;
        return path != null;
    }

    /** Whether it has given up on where it was going. */
    boolean lost() {
        return lost;
    }

    /** The same, for tests. */
    public boolean gaveUp() {
        return lost;
    }

    /** Whether it is in bed or on its way there, for tests. */
    public boolean nap() {
        return nap;
    }

    /** For {@link Meadow}: the state everybody sees. */
    void show() {
        byte now = (byte) (lies ? Seen.NAP : doing != null ? Seen.BUSY : Seen.UP).ordinal();
        if (entityData.get(SEEN) != now) entityData.set(SEEN, now);
    }

    void lie(Vec3 at, float yaw) {
        lies = true;
        hold(at, yaw);
        pose(Mode.RIDE);
    }

    void rise() {
        nap = lies = false;
        bed = -1;
        pose(Mode.WALK);
        down();
    }

    @Override
    public void travel(Vec3 way) {
        if (held == null && leap == null) super.travel(way);
    }

    // ---- With people -----------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && meadow != null) Hands.clicked(this, server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    void hearts() {
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.9, getZ(), 5, 0.3, 0.2, 0.3, 0);
        playSound(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.6f, 1.3f + random.nextFloat() * 0.3f);
    }

    // ---- Talking ----------------------------------------------------------------------------------------

    public void say(Component line) {
        entityData.set(SAYS, line, true);
        quietAt = tickCount + 60 + line.getString().length();
        chirp(1.4f);
    }

    /** One of the lines {@code killclaude.ranch.<event>.1} and up, if there are any. */
    public void say(String event) {
        Component line = Lines.any("killclaude.ranch." + event + ".", random);
        if (line != null) say(line);
    }

    /** Empty while it is quiet. */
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

    // ---- Show -------------------------------------------------------------------------------------------

    @Override
    protected @Nullable RawAnimation base() {
        String loop = entityData.get(LOOP);
        return loop.isEmpty() ? null : Moves.LOOPS.computeIfAbsent(loop, name -> RawAnimation.begin().thenLoop(name));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        AnimationController<HomePet> life = new AnimationController<>(this, "life", 1, state -> PlayState.STOP);
        for (String name : Moves.ONCE) life.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        controllers.add(life);
    }

    @Override
    protected void play(String animation) {
        if (Moves.ONCE.contains(animation)) triggerAnim("life", animation);
        else super.play(animation);
    }
}
