package com.killclaude.enemy.boss;

import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
 * An arm of {@link CollectorEntity}, and what it holds. It is a creature of its own so that every weapon finds it. Hit often enough it
 * lets go and is gone, and the thing lies where it stood.
 */
public class CollectorArmEntity extends Mob implements KcEnemy, FloorMarks, GeoEntity {
    /** What it took, and what it does with it. */
    public enum Thing {
        /** Comes down along a line and sticks. */
        ANCHOR(24, 36),
        /** A ring runs out along the floor. */
        BELL(22, 40),
        /** A jet that turns. */
        HOSE(20, 40),
        /** Gold rains on people. */
        IDOL(26, 40);

        public final int telegraph, attack;

        Thing(int telegraph, int attack) {
            this.telegraph = telegraph;
            this.attack = attack;
        }
    }

    public enum Phase {
        UNDER, RISING, UP, TELEGRAPH, ATTACK, SINKING,
        /** It has let go: only the thing is left, on the floor. */
        LIES,
        /** The same, with a hand feeling its way to it. */
        FELT_FOR;

        boolean isThere() {
            return this == UP || this == TELEGRAPH || this == ATTACK || this == SINKING;
        }
    }

    public static final int RISE = 16, SINK = 12;
    /** Before it comes up somewhere, the planks there lift for so long. */
    private static final int BUBBLES = 24, RESTS = 25, BORED = 140;

    public static final float ANCHOR_LENGTH = 13;
    private static final float ANCHOR_HALF = 1.3f, ANCHOR_DAMAGE = 5;
    public static final double RING_SPEED = 0.65;
    private static final double RING_OUT = 26;
    private static final float BELL_DAMAGE = 4, BELL_MARK = 3;
    public static final float HOSE_LENGTH = 14;
    private static final float HOSE_HALF = 12, HOSE_TURN = 2.5f, HOSE_DAMAGE = 1;
    private static final float GOLD_RADIUS = 2, GOLD_DAMAGE = 4;
    public static final int GOLD_BEAT = 16;
    private static final int GOLD_BEATS = 3;

    private static final EntityDataAccessor<Byte> DATA_THING = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_AIM = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.FLOAT);
    /** The way the hose turns, 1 or -1. */
    private static final EntityDataAccessor<Byte> DATA_WAY = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_ASKS = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.BOOLEAN);
    /** The thing on the floor will be fetched. */
    private static final EntityDataAccessor<Boolean> DATA_WANTED = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where gold comes down: x and z from where it stands, in sixteenths of a block. */
    private static final EntityDataAccessor<CompoundTag> DATA_SPOTS = SynchedEntityData.defineId(CollectorArmEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private @Nullable CollectorEntity owner;
    /** In this phase. On clients too, counted there. */
    private int phaseTicks, wait, turns, place;
    private int lies;
    private boolean fetched;
    private Phase shown = Phase.UNDER;
    private final Set<UUID> struck = new HashSet<>();
    private final Map<UUID, Integer> wet = new HashMap<>();

    public CollectorArmEntity(EntityType<? extends CollectorArmEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    void grow(CollectorEntity owner, Thing thing, double health, int in) {
        this.owner = owner;
        this.wait = in;
        entityData.set(DATA_THING, (byte) thing.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
    }

    void moveInto(int place) {
        this.place = Math.floorMod(place, 8);
        setPos(owner.middle().equals(Vec3.ZERO) ? owner.position().add(CollectorEntity.place(this.place)) : owner.middle().add(CollectorEntity.place(this.place)));
    }

    int place() {
        return this.place;
    }

    // ---------------------------------------------------------------- what its owner asks

    public Thing thing() {
        return Thing.values()[entityData.get(DATA_THING)];
    }

    public Phase phase() {
        return Phase.values()[entityData.get(DATA_PHASE)];
    }

    private void phase(Phase phase) {
        phaseTicks = 0;
        entityData.set(DATA_PHASE, (byte) phase.ordinal());
    }

    public boolean isEmpty() {
        return phase() == Phase.LIES || phase() == Phase.FELT_FOR;
    }

    boolean isBusy() {
        return phase() == Phase.TELEGRAPH || phase() == Phase.ATTACK;
    }

    boolean isReady() {
        return phase() == Phase.UP && phaseTicks >= RESTS;
    }

    int turns() {
        return turns;
    }

    void ask(boolean asks) {
        entityData.set(DATA_ASKS, asks);
    }

    /** @return whether that player is in its reach, and it has set about it */
    boolean begin(Player at) {
        Vec3 to = at.position().subtract(position()).multiply(1, 0, 1);
        double reach = switch (thing()) {
            case ANCHOR -> ANCHOR_LENGTH;
            case HOSE -> HOSE_LENGTH;
            case BELL, IDOL -> 40;
        };
        if (to.length() > reach) return false;
        turns++;
        float yaw = KcEnemyEntity.yawOf(to.x, to.z);
        if (thing() == Thing.HOSE) {
            entityData.set(DATA_WAY, (byte) (random.nextBoolean() ? 1 : -1));
            yaw -= entityData.get(DATA_WAY) * 40;
        }
        entityData.set(DATA_AIM, yaw);
        if (thing() == Thing.IDOL) spots();
        phase(Phase.TELEGRAPH);
        sound(switch (thing()) {
            case ANCHOR -> SoundEvents.CHAIN_PLACE;
            case BELL -> SoundEvents.BELL_RESONATE;
            case HOSE -> SoundEvents.BUCKET_FILL;
            case IDOL -> SoundEvents.ARMOR_EQUIP_GOLD.value();
        }, 2f, 0.6f);
        return true;
    }

    /** Up again with this share of its health, wherever there is room. */
    void comeBack(double strength) {
        setHealth((float) (getMaxHealth() * strength));
        lies = 0;
        under(BUBBLES + 10);
    }

    private void under(int ticks) {
        int to = owner.freePlace();
        if (to >= 0) moveInto(to);
        wait = ticks;
        entityData.set(DATA_WANTED, false);
        phase(Phase.UNDER);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void tick() {
        super.tick();
        phaseTicks++;
        if (level().isClientSide) {
            if (phase() != shown) {
                shown = phase();
                phaseTicks = 0;
            }
            // It looks where it strikes, and at whoever is near while it has nothing to do.
            Player near = phase() == Phase.UP ? level().getNearestPlayer(this, 40) : null;
            float to = near != null ? KcEnemyEntity.yawOf(near.getX() - getX(), near.getZ() - getZ())
                    : phase() == Phase.TELEGRAPH ? aim() : phase() == Phase.ATTACK ? thing() == Thing.HOSE ? hoseYaw(phaseTicks) : aim() : yBodyRotO;
            yBodyRot = Mth.approachDegrees(yBodyRotO, to, phase() == Phase.UP ? 6 : 30);
            return;
        }
        if (owner == null || owner.isRemoved() || owner.isFreed()) {
            discard();
            return;
        }
        switch (phase()) {
            case UNDER -> {
                if (wait - phaseTicks < BUBBLES && phaseTicks % 3 == 0) {
                    owner.planks(position(), 14, 0.7);
                    if (phaseTicks % 6 == 0) sound(SoundEvents.WOOD_HIT, 1.4f, 0.6f);
                }
                if (phaseTicks < wait) return;
                phase(Phase.RISING);
                sound(SoundEvents.BARREL_OPEN, 1.6f, 0.6f);
            }
            case RISING -> {
                if (phaseTicks >= RISE) phase(Phase.UP);
            }
            case UP -> {
                // Nobody comes near it: it tries its luck elsewhere.
                if (owner.movesArms() && phaseTicks > BORED) phase(Phase.SINKING);
            }
            case TELEGRAPH -> {
                if (phaseTicks < thing().telegraph) return;
                struck.clear();
                wet.clear();
                phase(Phase.ATTACK);
            }
            case ATTACK -> {
                attack(phaseTicks);
                if (phaseTicks >= thing().attack) phase(owner.movesArms() ? Phase.SINKING : Phase.UP);
            }
            case SINKING -> {
                if (phaseTicks >= SINK) under(BUBBLES + 6);
            }
            case LIES, FELT_FOR -> {
                if (fetched || !owner.fetches()) return;
                entityData.set(DATA_WANTED, true);
                lies++;
                if (lies == CollectorEntity.FEELS_FROM) phase(Phase.FELT_FOR);
                if (lies < CollectorEntity.FETCHED_AFTER) return;
                fetched = true;
                sound(SoundEvents.ITEM_PICKUP, 2f, 0.5f);
                comeBack(owner.fetchedWith());
            }
        }
    }

    // ---------------------------------------------------------------- what it does with it

    private void attack(int ticks) {
        switch (thing()) {
            case ANCHOR -> {
                if (ticks != 3) return;
                Vec3 along = KcEnemyEntity.dirOfYaw(aim());
                for (Player player : level().players()) {
                    Vec3 to = player.position().subtract(position());
                    double ahead = to.dot(along), aside = to.x * along.z - to.z * along.x;
                    if (!owner.canHit(player) || ahead < 0 || ahead > ANCHOR_LENGTH || Math.abs(aside) > ANCHOR_HALF + 0.2 || to.y < -1 || to.y > 3) continue;
                    owner.strike(player, "anchor", ANCHOR_DAMAGE, new Vec3(along.z, 0, -along.x).scale(aside < 0 ? -0.8 : 0.8).add(0, 0.35, 0));
                }
                sound(SoundEvents.ANVIL_LAND, 1.6f, 0.5f);
                for (int i = 2; i < ANCHOR_LENGTH; i += 2) owner.planks(position().add(along.scale(i)), 10, 0.6);
            }
            case BELL -> {
                if (ticks == 1) sound(SoundEvents.BELL_BLOCK, 3f, 0.7f);
                double out = ringOut(ticks);
                for (Player player : level().players()) {
                    Vec3 to = player.position().subtract(position());
                    if (!owner.canHit(player) || Math.abs(to.horizontalDistance() - out) > RING_SPEED / 2 + 0.15 || to.y < -1 || to.y > 0.6 || !struck.add(player.getUUID())) continue;
                    owner.strike(player, "bell", BELL_DAMAGE, to.multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.3, 0));
                }
            }
            case HOSE -> {
                if (ticks % 5 == 1) sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1f, 1.2f);
                float yaw = hoseYaw(ticks);
                for (Player player : level().players()) {
                    Vec3 to = player.position().subtract(position());
                    if (!owner.canHit(player) || to.horizontalDistance() > HOSE_LENGTH || to.y < -1 || to.y > 4 || Mth.degreesDifferenceAbs(yaw, KcEnemyEntity.yawOf(to.x, to.z)) > HOSE_HALF) continue;
                    if (ticks - wet.getOrDefault(player.getUUID(), -99) < 8) continue;
                    wet.put(player.getUUID(), ticks);
                    owner.strike(player, "hose", HOSE_DAMAGE, KcEnemyEntity.dirOfYaw(yaw).scale(1.1).add(0, 0.25, 0));
                }
            }
            case IDOL -> {
                if ((ticks - 1) % GOLD_BEAT != 0) return;
                for (Vec3 spot : spotsAt()) {
                    for (Player player : level().players()) {
                        Vec3 to = player.position().subtract(spot);
                        if (!owner.canHit(player) || to.horizontalDistance() > GOLD_RADIUS || to.y < -1 || to.y > 3) continue;
                        owner.strike(player, "gold", GOLD_DAMAGE, new Vec3(0, 0.3, 0));
                    }
                    if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WAX_ON, spot.x, spot.y + 0.3, spot.z, 16, 0.9, 0.3, 0.9, 3);
                }
                sound(SoundEvents.CHAIN_BREAK, 2f, 1.6f);
                if ((ticks - 1) / GOLD_BEAT + 1 < GOLD_BEATS) spots();
                else entityData.set(DATA_SPOTS, new CompoundTag());
            }
        }
    }

    /** One on each of the first four players, and three more near them. */
    private void spots() {
        List<Vec3> at = new ArrayList<>();
        for (Player foe : owner.foes()) if (at.size() < 4) at.add(foe.position());
        for (int i = 0, first = at.size(); i < 3 && first > 0; i++) at.add(at.get(i % first).add(KcEnemyEntity.dirOfYaw(random.nextFloat() * 360).scale(4 + random.nextDouble() * 4)));
        int[] packed = new int[at.size() * 2];
        for (int i = 0; i < at.size(); i++) {
            packed[2 * i] = (int) Math.round((at.get(i).x - getX()) * 16);
            packed[2 * i + 1] = (int) Math.round((at.get(i).z - getZ()) * 16);
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("At", packed);
        entityData.set(DATA_SPOTS, tag);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ---------------------------------------------------------------- being hit

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (owner == null || !phase().isThere() || source.getEntity() == null) return false;
        boolean applied = super.hurt(source, Math.min(amount, getHealth() - 1));
        if (applied && getHealth() <= 1.05f) letGo();
        return applied;
    }

    /** Its hand flies open. */
    void letGo() {
        lies = 0;
        phase(Phase.LIES);
        setHealth(1);
        sound(SoundEvents.ITEM_BREAK, 2f, 0.6f);
        sound(SoundEvents.ANVIL_PLACE, 1f, 0.8f);
        owner.planks(position(), 30, 1);
        owner.letGo(this);
    }

    @Override
    public boolean isSpent() {
        return !phase().isThere();
    }

    @Override
    public boolean isPickable() {
        return !isSpent() && super.isPickable();
    }

    // ---------------------------------------------------------------- what clients see

    public float ticks(float partialTick) {
        return phaseTicks + partialTick;
    }

    public float aim() {
        return entityData.get(DATA_AIM);
    }

    public float hoseYaw(float ticks) {
        return aim() + entityData.get(DATA_WAY) * HOSE_TURN * ticks;
    }

    /** How far out the bell's ring is. */
    public static double ringOut(double ticks) {
        double out = 1 + ticks * RING_SPEED;
        return out > RING_OUT ? -9 : out;
    }

    public List<Vec3> spotsAt() {
        int[] packed = entityData.get(DATA_SPOTS).getIntArray("At");
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i + 1 < packed.length; i += 2) out.add(position().add(packed[i] / 16.0, 0, packed[i + 1] / 16.0));
        return out;
    }

    /** 0 to 1 as the next gold comes down. */
    public float goldFalls(float partialTick) {
        if (thing() != Thing.IDOL) return 0;
        float ticks = ticks(partialTick);
        return phase() == Phase.TELEGRAPH ? ticks / Thing.IDOL.telegraph : phase() == Phase.ATTACK ? Mth.positiveModulo(ticks - 1, GOLD_BEAT) / GOLD_BEAT : 0;
    }

    /** What is left until it lets go, 1 to 0. */
    public float grip() {
        return Mth.clamp((getHealth() - 1) / Math.max(1, getMaxHealth() - 1), 0, 1);
    }

    public boolean asks() {
        return entityData.get(DATA_ASKS) && phase().isThere();
    }

    /** How long the thing still lies there, 1 to 0, or -1 if nobody will fetch it. */
    public float lying(float partialTick) {
        if (!isEmpty() || !entityData.get(DATA_WANTED)) return -1;
        float gone = ticks(partialTick) + (phase() == Phase.FELT_FOR ? CollectorEntity.FEELS_FROM : 0);
        return Mth.clamp(1 - gone / CollectorEntity.FETCHED_AFTER, 0, 1);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        boolean telling = phase() == Phase.TELEGRAPH;
        if (!telling && !(phase() == Phase.ATTACK && (thing() == Thing.HOSE || thing() == Thing.IDOL))) return List.of();
        float ticks = ticks(partialTick), progress = telling ? Mth.clamp(ticks / thing().telegraph, 0, 1) : 1;
        boolean flash = telling && FloorMarks.flashes(thing().telegraph - ticks);
        return switch (thing()) {
            case ANCHOR -> List.of(Mark.line(position(), aim(), ANCHOR_LENGTH, ANCHOR_HALF, progress, flash, 0));
            case BELL -> List.of(Mark.disc(position(), BELL_MARK, progress, flash, 0));
            case HOSE -> List.of(Mark.fan(position(), telling ? aim() : hoseYaw(ticks), HOSE_LENGTH, HOSE_HALF, progress, flash));
            case IDOL -> {
                float falls = Mth.clamp(goldFalls(partialTick), 0, 1);
                yield spotsAt().stream().map(spot -> Mark.disc(spot, GOLD_RADIUS, falls, FloorMarks.flashes((1 - falls) * (telling ? thing().telegraph : GOLD_BEAT)), 0)).toList();
            }
        };
    }

    // ---------------------------------------------------------------- its model

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "phase", 0, state -> {
            // The end of a stroke goes over into swaying, every telegraph starts on its tick.
            boolean over = phase() == Phase.ATTACK && phaseTicks > thing().attack - 8;
            state.getController().transitionLength(over || phase() == Phase.SINKING ? 6 : 0);
            return state.setAndContinue(animation(over));
        }));
        controllers.add(new AnimationController<>(this, "hurt", 0, state -> hurtTime > 0 && phase().isThere() ? state.setAndContinue(HURT) : PlayState.STOP));
    }

    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("hurt");

    private RawAnimation animation(boolean over) {
        String thing = thing().name().toLowerCase(Locale.ROOT);
        return switch (phase()) {
            case UNDER, RISING -> RawAnimation.begin().thenPlayAndHold("rise");
            case UP -> RawAnimation.begin().thenLoop("idle");
            case TELEGRAPH -> RawAnimation.begin().thenPlayAndHold("telegraph_" + thing);
            case ATTACK -> over ? RawAnimation.begin().thenLoop("idle") : switch (thing()) {
                case ANCHOR -> RawAnimation.begin().thenPlayAndHold("attack_anchor");
                case BELL -> RawAnimation.begin().thenPlay("attack_bell").thenLoop("idle");
                case HOSE, IDOL -> RawAnimation.begin().thenLoop("attack_" + thing);
            };
            case SINKING -> RawAnimation.begin().thenPlayAndHold("sink");
            case LIES -> RawAnimation.begin().thenPlayAndHold("let_go");
            case FELT_FOR -> RawAnimation.begin().thenLoop("reach");
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---------------------------------------------------------------- what it isn't

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_THING, (byte) 0);
        builder.define(DATA_PHASE, (byte) 0);
        builder.define(DATA_AIM, 0f);
        builder.define(DATA_WAY, (byte) 1);
        builder.define(DATA_ASKS, false);
        builder.define(DATA_WANTED, false);
        builder.define(DATA_SPOTS, new CompoundTag());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COPPER_HIT;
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
    public boolean shouldBeSaved() {
        return false;
    }
}
