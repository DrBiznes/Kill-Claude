package com.killclaude.enemy.boss;

import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTuning;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.rooms.block.RoomBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A boss somebody freed, back to help against The Tutorial. It sets something up, a player does the rest, and The Tutorial
 * goes over. Nothing can hurt it, and it hurts no player.
 */
public class FriendEntity extends Mob implements GeoEntity, PlayerAlly {
    /** So many clicks turn the wheel all the way. */
    public static final int TURNS = 5;
    public static final double LIGHT = 3.3;

    private static final int COMES = 40, FIRST_REST = 40, REST = 70, TURN_GAP = 7, UNWINDS = 70, LIGHT_STAYS = 320, DAZZLED = 8;
    private static final double RAILS = 13, TRAIN_SPEED = 0.95, CRATE_SPEED = 0.95, WAVE_SPEED = 0.45, WAVE_FAR = 26;
    /** A crate hit within this many degrees of The Tutorial finds it. */
    private static final double AIM = 40;

    private static final int KEGS = 3, FIRST_KEG = 23, KEG_GAP = 6, KEGS_LIE = 58;
    /** Up out of its mouth, blocks a tick. */
    private static final double LOB = 0.75;
    private static final DustParticleOptions OURS = new DustParticleOptions(new Vector3f(0.28f, 0.92f, 0.85f), 1.1f);
    private static final RawAnimation HAPPY = RawAnimation.begin().thenLoop("happy"), MOVE = RawAnimation.begin().thenLoop("move"),
            MORTAR = RawAnimation.begin().thenPlay("telegraph_mortar").thenPlay("attack_mortar").thenLoop("happy");

    enum State { COMING, RESTING, READY, ACTING, CHEERING }

    private static final EntityDataAccessor<Byte> DATA_WHO = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_TURNED = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.BYTE);
    /** Where its light falls, where its plate lies, where its crate is in the air, or how far its wave has come. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.VECTOR3);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TutorialEntity boss;
    private int ticks;
    private int rest = FIRST_REST;
    private int spots;
    private Vec3 home = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;
    private boolean aimed;
    private int dazzled;
    private int turnedAt;
    private double wave;
    /** The Party Popper's, on the floor or on their way there, and where they were sent. */
    private final List<KegEntity> kegs = new ArrayList<>();
    private final List<Vec3> landing = new ArrayList<>();
    /** Client: where the crate was a tick ago. */
    private Vec3 spotBefore = Vec3.ZERO, spotNow = Vec3.ZERO;

    public FriendEntity(EntityType<? extends FriendEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** @param cheers it is over, and it only came to see */
    void come(TutorialEntity boss, Friend who, int number, boolean cheers) {
        this.boss = boss;
        this.spots = number;
        this.entityData.set(DATA_WHO, (byte) who.ordinal());
        settle();
        setPos(home.x, home.y, home.z);
        look(boss.position());
        state(cheers ? State.CHEERING : State.COMING);
        effect(ParticleTypes.CLOUD, home.add(0, 1.5, 0), 30, 1);
        sound(SoundEvents.PLAYER_LEVELUP, 1.4f, 0.8f);
    }

    // ---------------------------------------------------------------- what both sides know

    public Friend who() {
        return Friend.values()[Mth.clamp(this.entityData.get(DATA_WHO), 0, Friend.values().length - 1)];
    }

    private State state() {
        return State.values()[this.entityData.get(DATA_STATE)];
    }

    /** It waits for a player to do something. */
    public boolean isReady() {
        return state() == State.READY;
    }

    public boolean isActing() {
        return state() == State.ACTING;
    }

    public int turned() {
        return this.entityData.get(DATA_TURNED);
    }

    public Vec3 spot() {
        return new Vec3(this.entityData.get(DATA_SPOT));
    }

    /** Client: the same between two ticks. */
    public Vec3 spot(float partialTick) {
        return this.spotBefore.lerp(this.spotNow, partialTick);
    }

    /** Hitting it is what it is there for, just now. Otherwise weapons leave it alone. */
    @Override
    public boolean wantsHit() {
        return isReady() && switch (who()) {
            case STATIONMASTER, DOCKHAND, GARDENER -> true;
            default -> false;
        };
    }

    /** It stands on the floor and is walked round. */
    boolean blocks() {
        return switch (who()) {
            case HALL_MONITOR, HIGH_STRIKER, GARDENER, PARTY_POPPER -> state() != State.CHEERING;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- its turn

    private void state(State state) {
        this.entityData.set(DATA_STATE, (byte) state.ordinal());
        this.ticks = 0;
    }

    /** After it worked, or didn't. */
    private void rest(int ticks) {
        this.rest = ticks;
        this.entityData.set(DATA_TURNED, (byte) 0);
        state(State.RESTING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            this.spotBefore = this.spotNow;
            this.spotNow = spot();
            if (this.spotBefore.distanceToSqr(this.spotNow) > 9) this.spotBefore = this.spotNow;
            return;
        }
        if (this.boss == null || this.boss.isRemoved()) {
            discard();
            return;
        }
        this.ticks++;
        switch (state()) {
            case COMING -> {
                if (this.ticks >= COMES) rest(FIRST_REST);
            }
            case RESTING -> {
                // It lies on the floor, or it is not over that yet.
                if (!this.boss.canFall()) this.ticks = 0;
                if (this.ticks >= this.rest) ready();
            }
            case READY -> tickReady();
            case ACTING -> tickActing();
            case CHEERING -> {}
        }
        glide();
        if (state() != State.ACTING && who() != Friend.STATIONMASTER) look(this.boss.position());
    }

    /** Where it stays: in a ring round the middle, and never where The Tutorial is. The rails go across the middle. */
    private void settle() {
        TutorialEntity.Arena arena = this.boss.arena();
        Vec3 middle = arena.centre();
        double out = Math.min(9, arena.radius() - 1.5);
        Vec3 at = middle;
        for (int i = 0; i < 4; i++) {
            at = middle.add(KcEnemyEntity.dirOfYaw(this.spots++ * 90 + 45 * (i / 4)).scale(out));
            if (at.subtract(this.boss.position()).horizontalDistance() > 6) break;
        }
        this.home = switch (who()) {
            case STATIONMASTER -> onRails(this.home.x > middle.x ? -rails() : rails());
            case STARGAZER -> at.add(0, 7, 0);
            case DOCKHAND -> at.add(0, 1.7, 0);
            default -> at;
        };
        // Its back to the edge.
        Vec3 in = middle.subtract(at).multiply(1, 0, 1).normalize();
        spot(who() == Friend.HIGH_STRIKER ? at.add(in.scale(2.8)) : at);
    }

    private double rails() {
        return Math.min(RAILS, this.boss.arena().radius());
    }

    /** The rails are blocks, and the middle of the floor may be a corner between four. */
    private Vec3 onRails(double along) {
        Vec3 middle = this.boss.arena().centre();
        return new Vec3(middle.x + along, middle.y, Math.floor(middle.z) + 0.5);
    }

    private void spot(Vec3 at) {
        this.entityData.set(DATA_SPOT, at.toVector3f());
    }

    private void glide() {
        if (who() == Friend.STATIONMASTER && isActing()) return;
        Vec3 left = this.home.subtract(position());
        if (left.lengthSqr() < 1.0e-4) return;
        Vec3 step = left.length() < 0.45 ? left : left.normalize().scale(0.45);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    private void look(Vec3 at) {
        float yaw = who() == Friend.STATIONMASTER ? getX() > this.boss.arena().centre().x ? 90 : -90 : KcEnemyEntity.yawOf(at.x - getX(), at.z - getZ());
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void ready() {
        this.dazzled = 0;
        this.turnedAt = tickCount;
        if (who() == Friend.STARGAZER) shine();
        if (who() == Friend.STATIONMASTER) look(this.home);
        if (who() == Friend.PARTY_POPPER) {
            state(State.ACTING);
            sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2f, 0.8f);
            return;
        }
        waitForHelp();
    }

    private void waitForHelp() {
        state(State.READY);
        sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2f, 1.2f);
    }

    /** Somewhere it is not yet, with room to stand behind. */
    private void shine() {
        TutorialEntity.Arena arena = this.boss.arena();
        Vec3 middle = arena.centre(), best = middle;
        double far = -1;
        for (int i = 0; i < 12; i++) {
            Vec3 at = middle.add(KcEnemyEntity.dirOfYaw(this.random.nextFloat() * 360).scale(this.random.nextDouble() * Math.min(9, arena.radius() - 3)));
            if (arena.piers().stream().anyMatch(p -> p.subtract(at).horizontalDistance() < 6)) continue;
            double away = Math.min(10, at.subtract(this.boss.position()).horizontalDistance());
            if (away <= far) continue;
            far = away;
            best = at;
        }
        spot(best);
        // Over the edge of it, so that The Tutorial has to look up.
        Vec3 out = best.subtract(middle).multiply(1, 0, 1);
        this.home = best.add((out.length() < 0.5 ? new Vec3(1, 0, 0) : out.normalize()).scale(3.5)).add(0, 7.5, 0);
        sound(SoundEvents.BEACON_ACTIVATE, 1.6f, 1.5f);
    }

    private void tickReady() {
        if (who() == Friend.STARGAZER) {
            boolean in = this.boss.canFall() && this.boss.position().subtract(spot()).horizontalDistance() < LIGHT;
            this.dazzled = in ? this.dazzled + 1 : 0;
            if (in) effect(ParticleTypes.END_ROD, this.boss.position().add(0, 4.5, 0), 3, 0.5);
            if (this.dazzled >= DAZZLED) {
                sound(SoundEvents.BEACON_POWER_SELECT, 2f, 1.6f);
                worked();
            } else if (this.ticks > LIGHT_STAYS && !in) {
                ready();
            }
        } else if (who() == Friend.GARDENER && turned() > 0 && tickCount - this.turnedAt > UNWINDS) {
            // Left alone, it creeps back.
            this.turnedAt = tickCount;
            this.entityData.set(DATA_TURNED, (byte) (turned() - 1));
            sound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1f, 0.6f);
        } else if (who() == Friend.PARTY_POPPER) {
            watchKegs();
        }
    }

    /** It did it, with somebody's help. */
    private void worked() {
        this.boss.knockedDown();
        settle();
        rest(REST);
    }

    /** The Tutorial ran into its sign. */
    void hitBy() {
        effect(ParticleTypes.CRIT, position().add(0, 2, 0), 30, 0.6);
        sound(SoundEvents.BELL_BLOCK, 2f, 1.4f);
        settle();
        rest(REST);
    }

    /** The Tutorial went over by its plate or one of its kegs. */
    void thrown() {
        clearKegs();
        settle();
        rest(REST);
    }

    /** A hit or a click. */
    private boolean used(Player player) {
        if (!wantsHit()) return false;
        switch (who()) {
            case STATIONMASTER -> {
                this.way = new Vec3(getX() > this.boss.arena().centre().x ? -TRAIN_SPEED : TRAIN_SPEED, 0, 0);
                sound(SoundEvents.BELL_BLOCK, 2f, 1.5f);
                sound(SoundEvents.GHAST_SCREAM, 1f, 1.8f);
                state(State.ACTING);
            }
            case DOCKHAND -> launch(player);
            case GARDENER -> turn();
            default -> {}
        }
        return true;
    }

    /** The way it was hit, or straight at The Tutorial if that was meant. */
    private void launch(Player player) {
        Vec3 from = position().add(0, -0.4, 0);
        Vec3 to = from.subtract(player.position()).multiply(1, 0, 1), at = this.boss.position().subtract(from).multiply(1, 0, 1);
        if (to.lengthSqr() < 0.01) to = at;
        this.aimed = Mth.degreesDifferenceAbs(KcEnemyEntity.yawOf(to.x, to.z), KcEnemyEntity.yawOf(at.x, at.z)) < AIM;
        this.way = (this.aimed ? at : to).normalize().scale(CRATE_SPEED);
        spot(from);
        sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.6f, 0.8f);
        state(State.ACTING);
    }

    private void turn() {
        if (tickCount - this.turnedAt < TURN_GAP && turned() > 0) return;
        this.turnedAt = tickCount;
        int now = turned() + 1;
        this.entityData.set(DATA_TURNED, (byte) now);
        sound(SoundEvents.IRON_TRAPDOOR_OPEN, 1.2f, 0.6f + now * 0.15f);
        effect(ParticleTypes.SPLASH, position().add(0, 1.3, 0), 10, 0.5);
        if (now < TURNS) return;
        this.wave = 1;
        spot(position().add(this.wave, 0, 0));
        sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.5f, 0.6f);
        state(State.ACTING);
    }

    private void tickActing() {
        switch (who()) {
            case STATIONMASTER -> run();
            case DOCKHAND -> fly();
            case GARDENER -> wash();
            case PARTY_POPPER -> lob();
            default -> rest(REST);
        }
    }

    /** To the other end of its rails, over whatever stands on them. */
    private void run() {
        // The whistle first: that is the moment to get off the rails.
        if (this.ticks < 8) return;
        setPos(getX() + this.way.x, getY(), getZ());
        if (this.ticks % 3 == 0) {
            effect(ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 3.4, 0), 1, 0.1);
            sound(SoundEvents.MINECART_RIDING, 0.6f, 1.6f);
        }
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.5), p -> !p.isSpectator())) {
            player.setDeltaMovement(this.way.x * 0.5, 0.4, player.getZ() < getZ() ? -0.6 : 0.6);
            player.hurtMarked = true;
        }
        Vec3 off = this.boss.position().subtract(position());
        if (this.boss.canFall() && Math.abs(off.x) < 2.9 && Math.abs(off.z) < 2.6) {
            effect(ParticleTypes.EXPLOSION, position().add(off.scale(0.5)).add(0, 1.5, 0), 2, 0.4);
            sound(SoundEvents.ANVIL_LAND, 1.6f, 0.7f);
            this.boss.knockedDown();
        }
        Vec3 middle = this.boss.arena().centre();
        double end = middle.x + Math.signum(this.way.x) * rails();
        if (Math.abs(end - getX()) > TRAIN_SPEED && this.ticks < 80) return;
        this.home = onRails(end - middle.x);
        rest(REST);
    }

    private void fly() {
        Vec3 at = spot();
        if (this.aimed) this.way = this.boss.position().subtract(at).multiply(1, 0, 1).normalize().scale(CRATE_SPEED);
        Vec3 next = at.add(this.way);
        spot(next);
        boolean hit = this.boss.canFall() && this.boss.position().subtract(next).horizontalDistance() < 2.2;
        boolean gone = next.subtract(this.boss.arena().centre()).horizontalDistance() > this.boss.arena().radius() + 3 || this.ticks > 60;
        if (!hit && !gone) return;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, RoomBlocks.PUSH_CRATE.get().defaultBlockState()), next.x, next.y, next.z, 60, 0.5, 0.5, 0.5, 0.15);
            server.playSound(null, next.x, next.y, next.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.PLAYERS, 1.2f, 0.9f);
        }
        if (hit) worked();
        else rest(REST);
    }

    /** One keg after the other out of its top, and they come down spread over the floor. */
    private void lob() {
        int since = this.ticks - FIRST_KEG;
        if (since >= 0 && since % KEG_GAP == 0 && since / KEG_GAP < KEGS && level() instanceof ServerLevel server) {
            Vec3 mouth = position().add(0, 3.2, 0), way = kegSpot().subtract(mouth);
            // As a living thing flies: every tick it keeps 0.91 of its speed along and 0.98 of that up or down, and falls 0.08 faster.
            double along = 0, part = 1, height = -way.y;
            for (double up = LOB; height > 0; up = (up - 0.08) * 0.98) {
                height += up;
                along += part;
                part *= 0.91;
            }
            KegEntity keg = KegEntity.drop(server, mouth);
            keg.setDeltaMovement(way.x / along, LOB, way.z / along);
            keg.onBurst((at, by) -> this.boss.shatterKeys(at, KegTuning.RADIUS));
            this.kegs.add(keg);
            effect(ParticleTypes.FIREWORK, mouth, 12, 0.2);
            sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6f, 0.8f);
        }
        if (this.ticks >= KEGS_LIE) waitForHelp();
    }

    /** Away from The Tutorial, the piers, itself and the other kegs, so that they don't set each other off. */
    private Vec3 kegSpot() {
        TutorialEntity.Arena arena = this.boss.arena();
        List<Vec3> others = new ArrayList<>(arena.piers());
        others.add(position());
        others.add(this.boss.position());
        others.addAll(this.landing);
        Vec3 best = arena.centre();
        double far = -1;
        for (int i = 0; i < 24; i++) {
            Vec3 at = arena.centre().add(KcEnemyEntity.dirOfYaw(this.random.nextFloat() * 360).scale(Math.sqrt(this.random.nextDouble()) * Math.min(10, arena.radius() - 2)));
            double room = others.stream().mapToDouble(o -> o.subtract(at).horizontalDistance()).min().orElse(0);
            if (room <= far) continue;
            far = room;
            best = at;
        }
        this.landing.add(best);
        return best;
    }

    /** Marks the ones nobody hit yet. Once all are gone it needs a moment for new ones. */
    private void watchKegs() {
        TutorialEntity.Arena arena = this.boss.arena();
        for (KegEntity keg : this.kegs) {
            if (keg.isRemoved() || keg.isLit()) continue;
            // Over the edge nobody gets it back.
            if (keg.getY() < arena.centre().y - 2 || keg.position().subtract(arena.centre()).horizontalDistance() > arena.radius() + 3) keg.discard();
            else if (this.ticks % 5 == 0) for (int i = 0; i < 12; i++) effect(OURS, keg.position().add(KcEnemyEntity.dirOfYaw(i * 30).scale(0.95)).add(0, 0.1, 0), 1, 0);
        }
        this.kegs.removeIf(Entity::isRemoved);
        if (this.kegs.isEmpty()) {
            this.landing.clear();
            rest(REST);
        }
    }

    private void clearKegs() {
        for (KegEntity keg : this.kegs) {
            if (!keg.isRemoved()) effect(ParticleTypes.POOF, keg.position().add(0, 0.4, 0), 8, 0.2);
            keg.discard();
        }
        this.kegs.clear();
        this.landing.clear();
    }

    /** The ones that wait for somebody to hit them. */
    public List<KegEntity> kegs() {
        return this.kegs.stream().filter(k -> !k.isRemoved() && !k.isLit()).toList();
    }

    /** A ring of water over the whole floor. It does nothing to players. */
    private void wash() {
        this.wave += WAVE_SPEED;
        spot(position().add(this.wave, 0, 0));
        if (level() instanceof ServerLevel server) {
            Vec3 middle = this.boss.arena().centre();
            for (int i = 0, n = (int) (this.wave * 5); i < n; i++) {
                Vec3 at = position().add(KcEnemyEntity.dirOfYaw(i * 360f / n).scale(this.wave));
                if (at.subtract(middle).horizontalDistance() > this.boss.arena().radius() + 2) continue;
                server.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 2, 0.15, 0.2, 0.15, 0.1);
                if (i % 2 == 0) server.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 0.9, at.z, 1, 0.2, 0.2, 0.2, 0);
            }
            if (this.ticks % 6 == 0) sound(SoundEvents.GENERIC_SPLASH, 1.4f, 0.7f);
        }
        if (this.boss.canFall() && Math.abs(this.boss.position().subtract(position()).horizontalDistance() - this.wave) < 1.2) {
            worked();
            return;
        }
        if (this.wave > WAVE_FAR) rest(REST);
    }

    private void effect(ParticleOptions kind, Vec3 at, int count, double spread) {
        if (level() instanceof ServerLevel server) server.sendParticles(kind, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Off again. */
    void leave() {
        effect(ParticleTypes.CLOUD, position().add(0, 1.5, 0), 30, 1);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) clearKegs();
        super.remove(reason);
    }

    // ---------------------------------------------------------------- hit and clicked

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player) used(player);
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !wantsHit()) return InteractionResult.PASS;
        if (!level().isClientSide) used(player);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---------------------------------------------------------------- odds and ends

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WHO, (byte) 0);
        builder.define(DATA_STATE, (byte) 0);
        builder.define(DATA_TURNED, (byte) 0);
        builder.define(DATA_SPOT, new Vector3f());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> state.setAndContinue(!isActing() ? HAPPY : switch (who()) {
            case STATIONMASTER -> MOVE;
            case PARTY_POPPER -> MORTAR;
            default -> HAPPY;
        })));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 by) {
        setDeltaMovement(Vec3.ZERO);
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

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Its light and its crate go far beyond it. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(24, 10, 24);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
