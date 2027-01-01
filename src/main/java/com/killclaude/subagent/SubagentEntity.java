package com.killclaude.subagent;

import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Subagent's body. {@link Subagents} makes it, takes it away and makes another whenever its owner is somewhere else, so it is never
 * saved. What has to outlast it is in its {@link Subagents.Pet}. It is in nobody's way: no shot, door or plate notices it, it pushes nothing,
 * and nothing hurts it.
 *
 * <p>It is its owner's equipment (docs/SUBAGENTS.md §1): where there can be a fight it flies beside them and does one thing when they press
 * F, its {@link Ability}. At the ranch it walks.
 */
public class SubagentEntity extends PathfinderMob implements PlayerAlly, GeoEntity, Dressed {
    /** FLY wherever there can be a fight (docs/SUBAGENTS.md §3). WALK and RIDE at the ranch, where those at home are a {@code ranch/life/HomePet}. DOWN only for the lost. */
    public enum Mode { WALK, RIDE, DOWN, FLY }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> SKIN = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    /** What it wears: 0 is nothing, 1 the first of all {@link Clothes}. */
    private static final EntityDataAccessor<Byte> HAT = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> SCARF = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> BACK = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    /** How that is sewn and dyed, a {@link ClothesCut}. */
    private static final EntityDataAccessor<Integer> CUT = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.INT);
    /** In the middle of its ability, for whoever draws it. */
    private static final EntityDataAccessor<Boolean> BUSY = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> HELD = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.BYTE);
    /** The entity id of its owner, or -1 for one that only stands there to be looked at. */
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.INT);
    /** How long until F works again, in ticks, and how long that wait was at its start. For the face beside the hotbar. */
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAIT_OF = SynchedEntityData.defineId(SubagentEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), MOVE = RawAnimation.begin().thenLoop("move"),
            RIDING = RawAnimation.begin().thenLoop("ride"), LYING = RawAnimation.begin().thenLoop("down"), FLYING = RawAnimation.begin().thenLoop("fly");
    /** On the shoulder: to the right, up, and up while sneaking. */
    private static final double SIDE = 0.40, UP = 1.36, UP_SNEAKING = 1.05;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Server only.
    private @Nullable Subagents.Pet pet;
    private int inAir, onGround, stuck, repath;
    private boolean following;
    private @Nullable Ability ability;
    /** In the middle of its ability, and close to its owner because a wall was in the way of it. */
    private boolean using, tight;
    /** Which side of its owner's look it keeps to: 1 is right. It changes when a wall is there. */
    private int side = 1, sideWait;
    /** Where its ability sends it instead, or null. */
    private @Nullable Vec3 errand;
    private Vec3 last = Vec3.ZERO;

    public SubagentEntity(EntityType<? extends SubagentEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, SubagentTuning.HEALTH).add(Attributes.MOVEMENT_SPEED, SubagentTuning.SPEED)
                .add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.FOLLOW_RANGE, 32);
    }

    public void look(SubagentKind kind, SubagentSkin skin) {
        entityData.set(KIND, (byte) kind.ordinal());
        entityData.set(SKIN, (byte) skin.ordinal());
    }

    public void wear(Outfit outfit) {
        entityData.set(HAT, (byte) (outfit.hat() == null ? 0 : outfit.hat().ordinal() + 1));
        entityData.set(SCARF, (byte) (outfit.scarf() == null ? 0 : outfit.scarf().ordinal() + 1));
        entityData.set(BACK, (byte) (outfit.back() == null ? 0 : outfit.back().ordinal() + 1));
        cut(outfit.cut());
        setCustomName(outfit.name().isEmpty() ? null : Component.literal(outfit.name()));
    }

    /** Also on a client alone, for one that no server knows. */
    public void cut(ClothesCut cut) {
        entityData.set(CUT, cut.bits());
    }

    @Override
    public ClothesCut cut() {
        return new ClothesCut(entityData.get(CUT));
    }

    /** On both sides: whether it is doing its one thing right now. */
    public boolean busy() {
        return entityData.get(BUSY);
    }

    /** What is written on its name tag, or empty. */
    public String tag() {
        return getCustomName() == null ? "" : getCustomName().getString();
    }

    @Override
    public @Nullable Clothes hat() {
        return piece(HAT);
    }

    @Override
    public @Nullable Clothes scarf() {
        return piece(SCARF);
    }

    @Override
    public @Nullable Clothes back() {
        return piece(BACK);
    }

    private @Nullable Clothes piece(EntityDataAccessor<Byte> where) {
        int number = entityData.get(where);
        return number < 1 || number > Clothes.values().length ? null : Clothes.values()[number - 1];
    }

    void bind(Subagents.Pet pet, ServerPlayer owner) {
        this.pet = pet;
        look(pet.kind, pet.skin);
        wear(pet.wears);
        entityData.set(OWNER, owner.getId());
        entityData.set(MODE, (byte) Mode.WALK.ordinal());
        ability = pet.kind.ability();
        showWait(pet.wait, pet.waitOf);
    }

    /** How much of its wait is left: 1 right after a use, 0 when it is ready. */
    public float waiting() {
        int of = entityData.get(WAIT_OF);
        return of <= 0 ? 0 : Mth.clamp(entityData.get(WAIT) / (float) of, 0, 1);
    }

    void showWait(int left, int of) {
        entityData.set(WAIT, left);
        entityData.set(WAIT_OF, of);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, (byte) 0);
        builder.define(SKIN, (byte) 0);
        builder.define(HAT, (byte) 0);
        builder.define(SCARF, (byte) 0);
        builder.define(BACK, (byte) 0);
        builder.define(CUT, 0);
        builder.define(BUSY, false);
        builder.define(HELD, ItemStack.EMPTY);
        builder.define(MODE, (byte) 0);
        builder.define(OWNER, -1);
        builder.define(WAIT, 0);
        builder.define(WAIT_OF, 0);
    }

    public SubagentKind kind() {
        return SubagentKind.byNumber(entityData.get(KIND));
    }

    @Override
    public SubagentSkin skin() {
        return SubagentSkin.byNumber(entityData.get(SKIN));
    }

    public Mode mode() {
        return Mode.values()[entityData.get(MODE)];
    }

    /** For one that no server knows: how it holds itself. */
    protected void pose(Mode mode) {
        entityData.set(MODE, (byte) mode.ordinal());
    }

    /** Nobody knows yet what it is: it shows no gear, and carries a bundle. */
    public boolean wrapped() {
        return false;
    }

    /** What floats over it: what a Lost Subagent has for you, or wants. Nothing over your own. */
    public ItemStack held() {
        return entityData.get(HELD);
    }

    protected void showHeld(ItemStack stack) {
        entityData.set(HELD, stack);
    }

    private void mode(Mode mode) {
        entityData.set(MODE, (byte) mode.ordinal());
        noPhysics = mode == Mode.RIDE || mode == Mode.FLY;
        setNoGravity(noPhysics);
        inAir = onGround = stuck = 0;
        if (mode != Mode.WALK) stand();
    }

    /** On both sides, if its owner is here. */
    public @Nullable Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    // ---- On the shoulder -------------------------------------------------------------------------

    /** Where its feet are while it sits there. */
    public static Vec3 shoulder(Player owner, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        return owner.getPosition(partialTick).add(-Mth.cos(yaw) * SIDE, owner.isCrouching() ? UP_SNEAKING : UP, -Mth.sin(yaw) * SIDE);
    }

    private void sitOn(Player owner) {
        setPos(shoulder(owner, 1));
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        setYRot(owner.yBodyRot);
        yBodyRot = owner.yBodyRot;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Player owner = mode() == Mode.RIDE ? owner() : null;
            if (owner != null) {
                sitOn(owner);
                yBodyRotO = owner.yBodyRotO;
                yHeadRot = owner.yBodyRot;
                yHeadRotO = owner.yBodyRotO;
            }
            sparkle();
            return;
        }
        if (pet == null) return;
        if (!(owner() instanceof ServerPlayer owner) || pet.body != this) {
            discard();
            return;
        }
        if (mode() == Mode.RIDE) sitOn(owner);
    }

    /** A whole outfit shows: now and then something of its world drifts off it. On the client. */
    private void sparkle() {
        GearSet set = Outfit.whole(hat(), scarf(), back());
        if (set == null || isInvisible() || tickCount % 8 != 0) return;
        ParticleOptions what = switch (set) {
            case GARDENER -> ParticleTypes.CHERRY_LEAVES;
            case SANDCASTLE -> new DustParticleOptions(new Vector3f(0.93f, 0.87f, 0.68f), 0.7f);
            // Straw, and not a flame: orange is a shot that is coming.
            case DEPUTY -> new DustParticleOptions(new Vector3f(0.80f, 0.66f, 0.38f), 0.7f);
            case SNOWBOUND -> ParticleTypes.SNOWFLAKE;
            case SCRIBE -> ParticleTypes.ENCHANT;
        };
        level().addParticle(what, getRandomX(0.8), getY() + 0.2 + random.nextDouble() * 0.7, getRandomZ(0.8), 0, set == GearSet.SCRIBE ? 0.3 : 0.01, 0);
    }

    /** Follows its owner's feet: up after longer in the air than a jump takes, or at once on something that carries them. */
    private void climb(ServerPlayer owner) {
        boolean firm = owner.onGround() && !owner.isPassenger();
        inAir = firm ? 0 : inAir + 1;
        onGround = firm ? onGround + 1 : 0;
        if (mode() == Mode.WALK && (inAir >= SubagentTuning.CLIMB_TICKS || owner.isPassenger())) {
            puff(3);
            mode(Mode.RIDE);
            sitOn(owner);
            chirp(1.7f);
        } else if (mode() == Mode.RIDE && onGround >= SubagentTuning.HOP_OFF_TICKS) {
            mode(Mode.WALK);
            popTo(owner);
        }
    }

    // ---- What it does ------------------------------------------------------------------------------

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        if (pet == null || !(owner() instanceof ServerPlayer owner)) return;
        // At the ranch everyone walks, but for while one shows what it can at the dummy.
        boolean fly = !Ranch.at(owner) || using;
        if (fly != (mode() == Mode.FLY)) {
            letGo();
            mode(fly ? Mode.FLY : Mode.WALK);
            if (!fly) popTo(owner);
        }
        if (fly) {
            soar(owner);
            return;
        }
        climb(owner);
        if (mode() == Mode.RIDE) return;
        if (getY() < level().getMinBuildHeight() || distanceTo(owner) > SubagentTuning.POP_RANGE + (following ? 0 : 4)) popTo(owner);
        else follow(owner);
    }

    // ---- Flying, and the one thing it does (2.0) --------------------------------------------------------

    /** Like a drone: beside where its owner looks and a little above, never on the line to their crosshair. Walls don't hold it, so it is never stuck. */
    private void soar(ServerPlayer owner) {
        if (sideWait > 0) sideWait--;
        if (using && ability != null && !ability.tick(this, owner)) letGo();
        Vec3 step = post(owner).subtract(position());
        double far = step.length();
        if (far > SubagentTuning.POP_RANGE) {
            puff(4);
            setPos(position().add(step));
            puff(4);
        } else if (far > 1.0e-3) {
            setPos(position().add(step.scale(Math.min(SubagentTuning.FLY_EASE, SubagentTuning.FLY_FASTEST / far))));
        }
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        if (!using) {
            setYRot(owner.getYRot());
            yBodyRot = yHeadRot = owner.getYRot();
        }
    }

    /** Where its feet want to be. Pulled in to this side of a wall, and over to the other side of its owner if there is no room here. */
    private Vec3 post(ServerPlayer owner) {
        if (errand != null) return errand.add(0, -getBbHeight() / 2, 0);
        Vec3 eye = owner.getEyePosition();
        float angle = tight ? SubagentTuning.TIGHT_ANGLE : SubagentTuning.FLY_ANGLE + 10 * Mth.sin(tickCount * 0.031f);
        double out = tight ? SubagentTuning.TIGHT_OUT : SubagentTuning.FLY_OUT;
        double up = (tight ? SubagentTuning.TIGHT_UP : SubagentTuning.FLY_UP) + 0.12 * Mth.sin(tickCount * 0.13f);
        Vec3 here = eye;
        for (int tries = 0; tries < 2; tries++) {
            Vec3 want = eye.add(KcEnemyEntity.dirOfYaw(owner.getYRot() + side * angle).scale(out)).add(0, up, 0);
            HitResult wall = level().clip(new ClipContext(eye, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            double whole = want.distanceTo(eye), free = wall.getType() == HitResult.Type.MISS ? whole : wall.getLocation().distanceTo(eye) - 0.45;
            here = eye.add(want.subtract(eye).scale(Mth.clamp(free / whole, 0.1, 1))).add(0, -getBbHeight() / 2, 0);
            if (free >= whole * 0.5 || sideWait > 0) break;
            side = -side;
            sideWait = 40;
        }
        return here;
    }

    /** Its owner pressed F and it is ready. @param has what the ranch makes better @return the wait that follows in ticks, or 0 if there is nothing for it to do, which costs nothing */
    int use(ServerPlayer owner, Sheet has) {
        if (ability == null || using) return 0;
        boolean trial = Ranch.at(owner);
        if (trial && mode() != Mode.FLY) mode(Mode.FLY);
        if (mode() != Mode.FLY) return 0;
        if (!ability.start(this, owner, has)) {
            if (trial) {
                mode(Mode.WALK);
                popTo(owner);
            }
            return 0;
        }
        using = true;
        entityData.set(BUSY, true);
        return Math.round(ability.waitTicks() * has.times(Boost.RECHARGE));
    }

    boolean using() {
        return using;
    }

    private void letGo() {
        if (using && ability != null) ability.drop();
        using = tight = false;
        entityData.set(BUSY, false);
        errand = null;
        // A Dragon, a Black Hole and others hide it for as long as they last.
        setInvisible(false);
    }

    /** Taken out of the world in the middle of its ability, as when its owner changes places: that lets go of everything too. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) letGo();
        super.remove(reason);
    }

    /** Its ability sends it somewhere, where its middle will be, until it says null. To its owner's side is how it winds up for what happens round them. */
    void errand(@Nullable Vec3 where) {
        errand = where;
    }

    /** Comes in close beside its owner, or goes back out. */
    void tight(boolean close) {
        tight = close;
    }

    /** Not now: it is still waiting, or there is nothing to do it to. */
    void no() {
        play("no");
        chirp(0.9f);
    }

    /** The wait is over. */
    void ready() {
        play("ready");
        chirp(2.0f);
        if (level() instanceof ServerLevel server) KitFx.particles(server, ParticleTypes.WAX_ON, position().add(0, 0.5, 0), 6, 0.3, 0);
    }

    private void follow(ServerPlayer owner) {
        double far = distanceTo(owner);
        following = far > (following ? SubagentTuning.FOLLOW_TO : SubagentTuning.FOLLOW_FROM);
        if (!following) {
            stand();
            stuck = 0;
            getLookControl().setLookAt(owner);
            return;
        }
        walkTo(owner.position(), far > 8 ? 1.15 : far > 5 ? 1.0 : 0.8);
        stuck = position().distanceToSqr(last) < 0.0016 ? stuck + 1 : 0;
        last = position();
        if (stuck > SubagentTuning.STUCK_TICKS) popTo(owner);
    }

    void walkTo(Vec3 at, double speed) {
        if (--repath > 0 && !getNavigation().isDone()) return;
        repath = 5;
        getNavigation().moveTo(at.x, at.y, at.z, speed);
    }

    void stand() {
        getNavigation().stop();
        repath = 0;
    }

    void face(Vec3 at) {
        float yaw = KcEnemyEntity.yawOf(at.x - getX(), at.z - getZ());
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    Vec3 wayTo(Vec3 at) {
        return at.subtract(getEyePosition()).normalize();
    }

    /** Where the thing on its back lets go of whatever it fires. */
    Vec3 muzzle(Vec3 way) {
        return position().add(0, 0.8, 0).add(way.scale(0.5));
    }

    boolean sees(Entity other) {
        return level().clip(new ClipContext(getEyePosition(), other.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    /** To its owner's side with a puff: behind them if there is room, or right where they stand. */
    void popTo(ServerPlayer owner) {
        puff(4);
        setPos(beside(owner));
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        stand();
        stuck = 0;
        puff(4);
    }

    static Vec3 beside(ServerPlayer owner) {
        for (int turn : new int[] {150, -150, 180, 90, -90}) {
            Vec3 at = owner.position().add(KcEnemyEntity.dirOfYaw(owner.getYRot() + turn).scale(1.4));
            AABB box = SubagentModule.SUBAGENT.get().getDimensions().makeBoundingBox(at.add(0, 0.05, 0));
            if (owner.level().noCollision(box) && !owner.level().noCollision(box.move(0, -0.6, 0))) return at;
        }
        return owner.position();
    }

    // ---- In nobody's way -----------------------------------------------------------------------------

    /** Nothing hurts it: no fall, fire or stray blast has a say. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && getY() >= level().getMinBuildHeight()) discard();
        return false;
    }

    /** Only at the ranch can it be pointed at. Anywhere else the crosshair goes through. */
    @Override
    public boolean isPickable() {
        return mode() == Mode.WALK && owner() != null && Ranch.at(this);
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void checkDespawn() {}

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return null;
    }

    // ---- Show ------------------------------------------------------------------------------------------

    /** Hearts, and a wave or its trick. */
    void petted(@Nullable String trick) {
        if (!(level() instanceof ServerLevel server)) return;
        KitFx.particles(server, ParticleTypes.HEART, position().add(0, 0.9, 0), 5, 0.3, 0);
        KitFx.sound(this, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.6f, 1.3f + random.nextFloat() * 0.3f);
        play(trick != null && random.nextInt(3) == 0 ? trick : "wave");
    }

    public void chirp(float pitch) {
        KitFx.sound(this, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.5f, pitch);
    }

    public void puff(int count) {
        if (level() instanceof ServerLevel server) KitFx.particles(server, ParticleTypes.POOF, position().add(0, 0.35, 0), count, 0.2, 0.02);
    }

    /** Also on the screen of its owner, for one that is only there. */
    protected void play(String animation) {
        triggerAnim("action", animation);
    }

    /** The body is drawn the way it faces, also when it turns on the spot to shoot. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
            }
        };
    }

    /** One loop instead of all that {@link #mode} says, or null. The pets at home have some of their own. */
    protected @Nullable RawAnimation base() {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 3, state -> state.setAndContinue(base() != null ? base() : switch (mode()) {
            case RIDE -> RIDING;
            case DOWN -> LYING;
            case FLY -> FLYING;
            case WALK -> state.isMoving() ? MOVE : IDLE;
        })));
        AnimationController<SubagentEntity> action = new AnimationController<>(this, "action", 1, state -> PlayState.STOP);
        for (String name : new String[] {"wave", "spin", "shoot", "launch", "cast", "give", "up", "hurt", "burst", "ready", "no",
                "fork", "rocket", "storm", "dragon", "black_hole", "delivery", "sawblade", "parry", "parry_catch", "parry_miss", "sprout", "search"}) action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
