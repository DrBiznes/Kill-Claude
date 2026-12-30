package com.killclaude.enemy.boss;

import com.killclaude.camera.Films;
import com.killclaude.camera.Intro;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.sound.KcSounds;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * A boss beaten in {@value #ROUNDS} rounds (docs/BOSSES.md §1). It takes damage only while down, never more than the
 * round it is in has left, so no build skips one. At the end it is {@link EnemyState#FREED}, not dead.
 * Bosses move themselves: they have no gravity, no collision and no knockback.
 */
public abstract class BossEntity extends KcEnemyEntity implements com.killclaude.camera.Filmed {
    public static final int ROUNDS = 3;
    protected static final int BREAK_TICKS = 30;
    /** Into {@code break}, when the piece bursts off. */
    private static final int BURST_TICK = 20;
    private static final int FREED_TICKS = 60;

    private static final EntityDataAccessor<Integer> DATA_LOST = SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.INT);
    /** Not there yet: its film is still showing where it will be (docs/CAMERA.md §4a). */
    private static final EntityDataAccessor<Boolean> DATA_WAITS = SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.BOOLEAN);
    /** It is up, and strikes a pose for its name. */
    private static final EntityDataAccessor<Boolean> DATA_POSES = SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation ANIM_STRAIN = RawAnimation.begin().thenLoop("strain");
    private static final RawAnimation ANIM_YANKED = RawAnimation.begin().thenLoop("yanked");
    private static final RawAnimation ANIM_STUNNED = RawAnimation.begin().thenLoop("stunned");
    private static final RawAnimation ANIM_BREAK = RawAnimation.begin().thenPlayAndHold("break");
    private static final RawAnimation ANIM_FREED = RawAnimation.begin().thenPlay("freed").thenLoop("happy");

    private int round = 1;
    private int clinkAt;
    private int sinceOpened;
    /** Who is still watching its film, and how long it waits for them before it gets up and after. */
    private final Set<UUID> watchers = new HashSet<>();
    /** Those of them who want it skipped. It is, once that is all of them. */
    private final Set<UUID> voters = new HashSet<>();
    /** Whether a watcher is still there to watch. */
    private Predicate<UUID> here = id -> level().getPlayerByUUID(id) instanceof Player player && player.isAlive();
    private int lead, hold;
    private boolean shown;
    private @Nullable RawAnimation pose;
    /** Its bullet hell, if it has one (docs/BOSSES.md §1b). */
    private @Nullable Barrage barrage;
    private boolean barrageAsked;
    /** Which layer of the run it is met in, from 1. Alone in a test world it is the second. */
    private int depth = 2;
    /** Where it goes and stays once it is free. */
    protected @Nullable Vec3 perch;

    protected BossEntity(EntityType<? extends BossEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    // ---------------------------------------------------------------- per-boss hooks

    /** Every tick in a state of its own: not BREAKING or FREED. */
    protected abstract void tickFight(EnemyState state, int ticks);

    /** Into the first state of a round. */
    protected abstract void startRound(int round);

    /** Brings it down as if a player had done it right, for the robot and for tests. */
    public abstract void forceDown();

    // ---------------------------------------------------------------- rounds

    /** The round being fought, from 1. Works on both sides. */
    public int round() {
        return level().isClientSide ? Math.min(ROUNDS, piecesLost() + 1) : this.round;
    }

    /** How many pieces have come off. Synced. */
    public int piecesLost() {
        return this.entityData.get(DATA_LOST);
    }

    public boolean isFreed() {
        return getEnemyState() == EnemyState.FREED;
    }

    @Override
    public boolean isSpent() {
        return isFreed();
    }

    public boolean isDown() {
        return getEnemyState() == EnemyState.STUNNED;
    }

    /** Ticks since a player last brought it down, for hints. */
    public int sinceOpened() {
        return this.sinceOpened;
    }

    public void setPerch(Vec3 perch) {
        this.perch = perch;
    }

    /** Before it is added to the world: scaled for the party, and in a later round if it is being put back. */
    public void prepare(double healthScale, int round) {
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(health.getBaseValue() * healthScale);
        this.round = Mth.clamp(round, 1, ROUNDS);
        this.entityData.set(DATA_LOST, this.round - 1);
        setHealth(getMaxHealth() * (ROUNDS + 1 - this.round) / ROUNDS);
    }

    /** Which layer of the run this is, from 1. Deeper, its bullet hell is thicker. */
    public void setDepth(int depth) {
        this.depth = Math.max(1, depth);
    }

    /** What it fires between its own attacks. Null for none, as with every boss of the first layer. */
    protected @Nullable Barrage.Kit barrageKit() {
        return Barrage.kitOf(filmId());
    }

    /** Where those shots start and what is flat for them. */
    protected Barrage.Frame barrageFrame() {
        return () -> new Vec3(getX(), floorBelow(), getZ());
    }

    /** It stands and fights, so its bullet hell may run. Not while it is down, breaking, or still coming in. */
    protected boolean barrageMayRun() {
        return switch (getEnemyState()) {
            case MOVE, AIM, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** For tests of a boss's own rules, which count every hit: it has no bullet hell. Before it first ticks. */
    public void withoutBarrage() {
        this.barrageAsked = true;
        this.barrage = null;
    }

    /** For tests and the playground: its next bullet hell begins now. */
    public boolean barrageNow() {
        if (this.barrage != null) this.barrage.hurry();
        return this.barrage != null;
    }

    public boolean barrageRuns() {
        return this.barrage != null && this.barrage.runs();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (!this.barrageAsked) {
            this.barrageAsked = true;
            Barrage.Kit kit = barrageKit();
            if (kit != null) this.barrage = new Barrage(this, kit, barrageFrame());
        }
        if (this.barrage != null) this.barrage.tick(server, barrageMayRun(), this.depth);
    }

    /** Health at which this round is lost. */
    private float roundFloor() {
        return this.round >= ROUNDS ? 1 : getMaxHealth() * (ROUNDS - this.round) / ROUNDS;
    }

    /** All that is left of the fight, 1 to 0. */
    public float fightLeft() {
        return isFreed() ? 0 : Mth.clamp((getHealth() - 1) / (getMaxHealth() - 1), 0, 1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!isDown()) {
            // Only a player's own hit opens it, not one of a companion's.
            boolean players = !(source.getDirectEntity() instanceof com.killclaude.combat.PlayerAlly);
            if (!isFreed() && source.getEntity() != null && !(players && knockedOpen(source))) clink();
            return false;
        }
        boolean applied = super.hurt(source, Math.min(amount, getHealth() - roundFloor()));
        if (applied && getHealth() <= roundFloor() + 0.05f) {
            enter(EnemyState.BREAKING);
            playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 1.6f, 0.6f);
        }
        return applied;
    }

    /**
     * Down, it lies as {@code stunned} has it. {@code hurt} sets the same bone upright again, so each hit sat it up for a moment
     * (james, 2026-12-29: "he sits up and down and up and down"). The red flash and the numbers say that the hit counted.
     */
    @Override
    protected boolean flinches() {
        return !isDown() && getEnemyState() != EnemyState.BREAKING;
    }

    /** Hit while it is shut. A boss that opens to a blow in the right place says so here. */
    protected boolean knockedOpen(DamageSource source) {
        return false;
    }

    /** Says that it did nothing. */
    protected void clink() {
        if (tickCount < this.clinkAt || !(level() instanceof ServerLevel server)) return;
        this.clinkAt = tickCount + 4;
        playEnemySound(SoundEvents.SHIELD_BLOCK, 0.5f, 1.7f);
        server.sendParticles(ParticleTypes.CRIT, getX(), getY(0.5), getZ(), 5, getBbWidth() * 0.45, getBbHeight() * 0.3, getBbWidth() * 0.45, 0.1);
    }

    /** Changes state and drops whatever attack animation was running. */
    protected void enter(EnemyState state) {
        for (String name : attackNames()) {
            stopTriggeredAnim(CTRL_ACTION, "telegraph_" + name);
            stopTriggeredAnim(CTRL_ACTION, "attack_" + name);
        }
        if (state == EnemyState.STUNNED) this.sinceOpened = 0;
        setEnemyState(state);
    }

    @Override
    protected final void tickState(EnemyState state, int ticks) {
        this.sinceOpened++;
        switch (state) {
            case BREAKING -> {
                if (ticks == BURST_TICK) {
                    burst();
                    if (this.round >= ROUNDS) shove(1.2); // it is about to lift off
                }
                if (ticks < BREAK_TICKS) return;
                if (this.round >= ROUNDS) {
                    enter(EnemyState.FREED);
                    // He made it, so it is wood and bells again.
                    playEnemySound(KcSounds.BOSS_FREED.value(), 2f, 1f);
                    playEnemySound(KcSounds.BOSS_FREED_ECHO.value(), 2f, 1f);
                } else {
                    this.round++;
                    this.sinceOpened = 0;
                    startRound(this.round);
                }
            }
            case FREED -> tickFreed(ticks);
            default -> tickFight(state, ticks);
        }
    }

    @Override
    public String filmId() {
        return getType().builtInRegistryHolder().key().location().getPath();
    }

    @Override
    public net.minecraft.network.chat.Component filmName() {
        return getType().getDescription();
    }

    /** The way from it to where its film is shot from, if it can only be looked at from one side. */
    @Override
    public @Nullable Vec3 filmedFrom() {
        return null;
    }

    /** Off to its perch, looking at whoever is near. */
    protected void tickFreed(int ticks) {
        if (ticks > FREED_TICKS && this.perch != null) glide(this.perch, 0.25);
        if (this.target != null) turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 4);
    }

    /** The fight may end now. A boss with something left to show once it is free says when. */
    public boolean isDone() {
        return isFreed();
    }

    /** What to tell players who are stuck: the last part of a translation key. */
    public String hint() {
        return "hint" + round();
    }

    /** Ticks into a round before that is said for the first time. */
    public int firstHintAfter() {
        return 500;
    }

    private void burst() {
        this.entityData.set(DATA_LOST, this.round);
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAY_CONCRETE.defaultBlockState()), getX(), getY(0.5), getZ(), 90, 1.1, 1.1, 1.1, 0.3);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 2, 0.6, 0.6, 0.6, 0);
        playEnemySound(SoundEvents.ITEM_BREAK, 1.8f, 0.5f);
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 1f, 1.3f);
    }

    // ---------------------------------------------------------------- moving

    /** Down, it is as solid as a crate: you stand on it or beside it, never in it. */
    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && (isDown() || getEnemyState() == EnemyState.BREAKING);
    }

    /** For the parts of a boss that hit by themselves. */
    final boolean canHit(Player player) {
        return isValidTarget(player);
    }

    /** Everybody it may throw things at. */
    final java.util.List<net.minecraft.server.level.ServerPlayer> foes() {
        return ((ServerLevel) level()).players().stream().filter(p -> isValidTarget(p) && p.distanceToSqr(this) < 60 * 60).toList();
    }

    /** Pushes players off who are touching it or stand within this much of it. */
    protected void shove(double margin) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(margin), p -> !p.isSpectator())) {
            Vec3 out = new Vec3(player.getX() - getX(), 0, player.getZ() - getZ());
            out = out.lengthSqr() < 0.01 ? dirOfYaw(getYRot()) : out.normalize();
            player.setDeltaMovement(out.x * 0.55, 0.35, out.z * 0.55);
            player.hurtMarked = true;
        }
    }

    /** One tick toward a point. @return true once there */
    protected boolean glide(Vec3 to, double speed) {
        Vec3 way = to.subtract(position());
        double left = way.length();
        // Slows into its place instead of stopping dead.
        double step = Math.min(left, Math.min(speed, Math.max(0.04, left * 0.2)));
        if (left > 1.0e-3) moveBy(way.scale(step / left));
        return left < 0.3;
    }

    /** The same at full speed all the way. @return true once there */
    protected boolean rush(Vec3 to, double speed) {
        Vec3 way = to.subtract(position());
        double left = way.length();
        if (left > 1.0e-3) moveBy(way.scale(Math.min(left, speed) / left));
        return left <= speed;
    }

    private void moveBy(Vec3 step) {
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    protected void turnTo(float yaw, float degrees) {
        faceYaw(Mth.approachDegrees(getYRot(), yaw, degrees));
    }

    @Override
    public void travel(Vec3 travelVector) {
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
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

    // ---------------------------------------------------------------- synced, saved, animated

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOST, 0);
        builder.define(DATA_WAITS, false);
        builder.define(DATA_POSES, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KcRound", this.round);
        tag.putBoolean("KcFreed", isFreed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.round = Mth.clamp(tag.getInt("KcRound"), 1, ROUNDS);
        this.entityData.set(DATA_LOST, tag.getBoolean("KcFreed") ? ROUNDS : this.round - 1);
        if (tag.getBoolean("KcFreed")) setEnemyState(EnemyState.FREED);
    }

    /** How long its {@code spawn} animation is. */
    @Override
    public int getUpTicks() {
        return 40;
    }

    /**
     * It comes in with a film: it isn't there for {@code lead} ticks, gets up, and stands for {@code hold} more.
     * All of that only for as long as somebody watches, so a party that skips it waits for nothing.
     */
    public void film(int lead, int hold, Collection<UUID> watchers) {
        this.watchers.clear();
        this.voters.clear();
        this.watchers.addAll(watchers);
        this.lead = lead;
        this.hold = hold;
        this.entityData.set(DATA_WAITS, !this.watchers.isEmpty() && lead > 0);
    }

    /**
     * It looks at the party it comes in before, as its film is shot from their side (docs/CAMERA.md §4a). A boss that is only
     * looked at from one side keeps the way it was put down.
     */
    public void facePartyFor(Collection<? extends Entity> party) {
        if (filmedFrom() != null || party.isEmpty()) return;
        double x = 0, z = 0;
        for (Entity member : party) {
            x += member.getX() - getX();
            z += member.getZ() - getZ();
        }
        if (x * x + z * z < 0.25) return;
        faceFilm(yawOf(x, z));
    }

    /** Turned for its film. A boss that hangs on something goes round it. */
    protected void faceFilm(float yaw) {
        turnTo(yaw, 360);
    }

    /** This player doesn't watch its film any more: nobody waits for them, and their say isn't needed to skip it. */
    public void seen(UUID player) {
        this.watchers.remove(player);
        this.voters.remove(player);
    }

    /** For tests, which have no players that are really in the world. */
    public void watchersAreHere(Predicate<UUID> here) {
        this.here = here;
    }

    /** This player wants its film skipped. */
    public void votes(UUID player) {
        if (this.watchers.contains(player)) this.voters.add(player);
    }

    /** Who still watches its film, and how many of them want it skipped. */
    public Set<UUID> watchers() {
        return Set.copyOf(this.watchers);
    }

    public int votes() {
        return this.voters.size();
    }

    /** For the playground: it comes in and then only stands there. */
    public void onShow() {
        this.shown = true;
    }

    /** Whether its film still shows the place without it. On both sides. */
    @Override
    public boolean waits() {
        return this.entityData.get(DATA_WAITS);
    }

    /** Whether it is still coming in, when it does nothing and nothing can hurt whoever watches. */
    public boolean entering() {
        return isAlive() && getEnemyState() == EnemyState.SPAWNING;
    }

    private RawAnimation pose() {
        if (this.pose == null) this.pose = RawAnimation.begin().thenPlayAndHold(Intro.pose(this));
        return this.pose;
    }

    private boolean watched() {
        // Whoever has left can't hold up the others, in watching or in skipping.
        this.watchers.removeIf(id -> !this.here.test(id));
        this.voters.retainAll(this.watchers);
        if (!this.watchers.isEmpty() && this.voters.size() == this.watchers.size()) {
            Films.skip(this);
            this.watchers.clear();
            this.voters.clear();
        }
        return !this.watchers.isEmpty();
    }

    @Override
    protected final boolean holdsSpawn() {
        if (waits()) {
            if (this.lead-- > 0 && watched()) return true;
            this.entityData.set(DATA_WAITS, false);
        }
        this.entityData.set(DATA_POSES, this.hold > 0 && this.stateTicks >= getUpTicks() - 1);
        return this.shown && this.stateTicks >= getUpTicks();
    }

    /**
     * The animation it holds while its name is up: the wind-up of the attack it is known for, unless {@link Intro} names another.
     * A boss that gets an animation made for this only needs its name there.
     */
    public String entrancePose() {
        return "telegraph_" + attackNames().getFirst();
    }

    @Override
    protected final int spawnDuration() {
        return getUpTicks() + (watched() ? this.hold : 0);
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return switch (state) {
            case OPEN -> ANIM_STRAIN;
            case YANKED -> ANIM_YANKED;
            case STUNNED -> ANIM_STUNNED;
            case BREAKING -> ANIM_BREAK;
            case FREED -> ANIM_FREED;
            case SPAWNING -> waits() ? null : this.entityData.get(DATA_POSES) ? pose() : super.stateAnimation(state);
            default -> super.stateAnimation(state);
        };
    }
}
