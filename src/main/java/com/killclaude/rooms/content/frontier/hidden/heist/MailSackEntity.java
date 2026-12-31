package com.killclaude.rooms.content.frontier.hidden.heist;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.items.tool.HookCargo;
import com.killclaude.items.tool.HookTarget;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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
 * A mail sack, The Heist's one thing to handle (The Frontier's README §5e). It hangs on a post that goes by or on a rack. The Hookshot
 * brings it, and then it is in front of whoever hooked it for everybody to see, until they throw it: either button. It flies, bounces,
 * lies where it lands, and can be hooked again from there. Thrown at an enemy it hits hard.
 *
 * <p>It is a living entity because the hook looks for those; no weapon finds it. Its place is its foot; it hangs by the loop, {@link #LOOP} higher.
 */
public final class MailSackEntity extends LivingEntity implements HookTarget, PlayerAlly, HookCargo, GeoEntity {
    public enum Mode {
        /** On a post, which moves, or on a rack. */
        HUNG,
        /** On its way to whoever hooked it. */
        LINE,
        /** In front of them. */
        HELD,
        /** Thrown, or lying somewhere. */
        LOOSE,
        /** Thrown by the Mail Hook, to a place it chose. */
        ARC,
        /** In the Mail Hook's claw. */
        CLAW
    }

    /** From its foot up to the top of the loop it hangs by. */
    public static final double LOOP = 1.5;
    public static final double THROW = 1.05, LIFT = 0.16, GRAVITY = 0.06, DRAG = 0.985;
    private static final float DAMAGE = 14;
    private static final double FAST = 0.35, CONE = 8, ARC_HIGH = 2.2, AWAY = 40;
    private static final int BLINKS = 60;

    private static final EntityDataAccessor<Byte> MODE = SynchedEntityData.defineId(MailSackEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(MailSackEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> GOES = SynchedEntityData.defineId(MailSackEntity.class, EntityDataSerializers.VECTOR3);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 speed = Vec3.ZERO, arcFrom = Vec3.ZERO, arcTo = Vec3.ZERO;
    private int since, arcTicks, hangs = -1, lasts = -1;
    private double lowest = Double.NEGATIVE_INFINITY;
    private @Nullable ServerPlayer holder, thrower;
    private @Nullable Runnable snatched, landed;
    private final Set<UUID> hit = new HashSet<>();

    public MailSackEntity(EntityType<? extends MailSackEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    // ---- Making one ------------------------------------------------------------------------------

    private static MailSackEntity make(ServerLevel level, Vec3 foot, double lowest) {
        MailSackEntity sack = new MailSackEntity(FrontierModule.MAIL_SACK.get(), level);
        sack.moveTo(foot.x, foot.y, foot.z);
        sack.lowest = lowest;
        sack.setGlowingTag(true);
        sack.addTag(Site.RUN_TAG);
        return sack;
    }

    /**
     * One that hangs with the top of its loop there, and goes along with what it hangs on.
     *
     * @param goes   blocks a tick, or zero for a rack
     * @param ticks  how long it is there if nobody takes it, or -1
     * @param lowest under this height it is lost: the line under the train
     */
    public static MailSackEntity hang(ServerLevel level, Vec3 loop, Vec3 goes, int ticks, double lowest) {
        MailSackEntity sack = make(level, loop.subtract(0, LOOP, 0), lowest);
        sack.entityData.set(GOES, goes.toVector3f());
        sack.hangs = ticks;
        level.addFreshEntity(sack);
        return sack;
    }

    /** One in the Mail Hook's claw, which moves it with {@link #setPos}. Whoever hooks it out of there has it, and {@code snatched} runs. */
    public static MailSackEntity inClaw(ServerLevel level, Vec3 foot, double lowest, Runnable snatched) {
        MailSackEntity sack = make(level, foot, lowest);
        sack.snatched = snatched;
        sack.mode(Mode.CLAW);
        level.addFreshEntity(sack);
        return sack;
    }

    /** One that lies there. */
    public static MailSackEntity lying(ServerLevel level, Vec3 foot, double lowest) {
        MailSackEntity sack = make(level, foot, lowest);
        sack.loose(Vec3.ZERO);
        level.addFreshEntity(sack);
        return sack;
    }

    /** All of them in a box, whatever they are doing. */
    public static List<MailSackEntity> in(Level level, AABB box) {
        return level.getEntitiesOfClass(MailSackEntity.class, box, sack -> !sack.isRemoved());
    }

    // ---- State -----------------------------------------------------------------------------------

    public Mode mode() {
        return Mode.values()[entityData.get(MODE)];
    }

    private void mode(Mode mode) {
        entityData.set(MODE, (byte) mode.ordinal());
        // In somebody's hands it needs no outline: that would only draw the eye off what they aim at.
        setGlowingTag(mode != Mode.HELD);
        noPhysics = mode != Mode.LOOSE;
        since = 0;
        hasImpulse = true;
    }

    /** It is gone this long after it came to lie somewhere. It blinks first. */
    public MailSackEntity lasts(int ticks) {
        lasts = ticks;
        return this;
    }

    /** Whoever has it on their line or in front of them. Server only. */
    public @Nullable ServerPlayer holder() {
        return holder;
    }

    /** It was thrown and is still in the air. Server only. */
    public boolean flies() {
        return mode() == Mode.LOOSE && !onGround() && speed.length() > 0.2;
    }

    /** Ticks since it began what it is doing. */
    public int since() {
        return since;
    }

    /** Off it goes, as something else has it: knocked back, or let go. */
    public void loose(Vec3 speed) {
        free();
        this.speed = speed;
        setOnGround(false);
        mode(Mode.LOOSE);
    }

    /** More speed for one that lies about: a bend. */
    public void push(Vec3 more) {
        speed = speed.add(more);
    }

    /** In a curve to a place, over so many ticks. {@code landed} runs there, unless somebody hooks it on its way. */
    public void arc(Vec3 to, int ticks, Runnable landed) {
        snatched = null;
        this.landed = landed;
        arcFrom = position();
        arcTo = to;
        arcTicks = ticks;
        mode(Mode.ARC);
    }

    private void free() {
        if (holder != null) HookshotItem.unload(holder, this);
        holder = null;
        entityData.set(HOLDER, -1);
    }

    /** At their left hip: the Hookshot is in the other hand, and the crosshair stays clear. Blocks ahead, to the right and up. */
    private static final Vec3 HIP = new Vec3(0.8, -0.8, 0.3);
    /** For the client whose own sack it is: a place that suits the view it plays in, or null for the usual one. */
    public static java.util.function.Function<Player, Vec3> ownView = player -> null;

    private static Vec3 hold(Player player) {
        Vec3 own = player.level().isClientSide ? ownView.apply(player) : null, at = own == null ? HIP : own;
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()), right = new Vec3(-ahead.z, 0, ahead.x);
        return player.position().add(ahead.scale(at.x)).add(right.scale(at.y)).add(0, at.z, 0);
    }

    /** Where a throw starts: right before them, so that it goes where the crosshair is and not beside it. */
    public static Vec3 leaves(Player player) {
        return player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(0.9)).add(0, 0.9, 0);
    }

    /** The same, but not on the far side of a wall. */
    private Vec3 out(Player player) {
        Vec3 from = player.position().add(0, 0.9, 0), to = leaves(player);
        BlockHitResult wall = level().clip(new ClipContext(from, to.add(to.subtract(from).normalize().scale(0.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? to : from.subtract(0, 0.3, 0);
    }

    private static Vec3 thrown(Player player) {
        return player.getLookAngle().scale(THROW).add(0, LIFT, 0);
    }

    @Override
    public void toss(ServerPlayer player) {
        // Still on its way: the press is for nothing.
        if (mode() != Mode.HELD) return;
        letFly(player, thrown(player));
        playSound(SoundEvents.SNOWBALL_THROW, 1f, 0.6f);
    }

    @Override
    public void setDown(ServerPlayer player) {
        letFly(player, Vec3.ZERO);
    }

    /** They are somewhere else altogether, back in the main area or in the hub: it does not come along. */
    private boolean leftBehind(ServerPlayer player) {
        return player.level() != level() || player.position().distanceTo(position()) > AWAY;
    }

    @Override
    public boolean carriedBy(ServerPlayer player) {
        return !isRemoved() && holder == player && !leftBehind(player);
    }

    private void letFly(ServerPlayer player, Vec3 speed) {
        if (holder != player) return;
        if (leftBehind(player)) {
            discard();
            return;
        }
        Vec3 from = out(player);
        loose(speed);
        setPos(from);
        thrower = player;
        hit.clear();
    }

    // ---- Ticking ---------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        since++;
        Mode mode = mode();
        if (!(level() instanceof ServerLevel level)) {
            // Both sides know how it goes, so nobody sees it late.
            if (mode == Mode.HUNG) setPos(position().add(new Vec3(entityData.get(GOES))));
            else if (mode == Mode.HELD && level().getEntity(entityData.get(HOLDER)) instanceof Player player) setPos(hold(player));
            return;
        }
        switch (mode) {
            case HUNG -> {
                setPos(position().add(new Vec3(entityData.get(GOES))));
                if (hangs >= 0 && since > hangs) discard();
            }
            case LINE, HELD -> held(level);
            case LOOSE -> fly(level);
            case ARC -> {
                double t = Math.min(1, since / (double) arcTicks);
                setPos(arcFrom.lerp(arcTo, t).add(0, 4 * ARC_HIGH * t * (1 - t), 0));
                if (t < 1) return;
                Runnable then = landed;
                landed = null;
                thrower = null;
                loose(Vec3.ZERO);
                if (then != null) then.run();
            }
            case CLAW -> {}
        }
    }

    private void held(ServerLevel level) {
        ServerPlayer player = holder;
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != level) {
            loose(Vec3.ZERO);
            return;
        }
        if (leftBehind(player)) {
            discard();
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof HookshotItem)) {
            setDown(player);
            return;
        }
        Vec3 to = hold(player);
        if (mode() == Mode.HELD) {
            setPos(to);
            if (since % 3 == 0) mark(level, player);
            return;
        }
        Vec3 way = to.subtract(position());
        double step = Math.min(1.8, 0.5 + since * 0.18);
        if (way.length() > step) {
            setPos(position().add(way.normalize().scale(step)));
            return;
        }
        setPos(to);
        mode(Mode.HELD);
        playSound(SoundEvents.BUNDLE_INSERT, 1.4f, 0.9f);
        player.displayClientMessage(Component.translatable("killclaude.heist.sack.held", Component.keybind("key.attack"), Component.keybind("key.use")), true);
    }

    /** A ring where it would come down, for whoever holds it. */
    private void mark(ServerLevel level, ServerPlayer player) {
        Vec3 at = out(player), go = thrown(player);
        for (int i = 0; i < 70; i++) {
            go = go.add(0, -GRAVITY, 0);
            Vec3 next = at.add(go);
            BlockHitResult ground = level.clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (ground.getType() != HitResult.Type.MISS) {
                Vec3 on = ground.getLocation();
                for (int k = 0; k < 8; k++) {
                    double turn = Math.PI * k / 4;
                    level.sendParticles(player, ParticleTypes.WAX_ON, true, on.x + Math.cos(turn) * 0.7, on.y + 0.1, on.z + Math.sin(turn) * 0.7, 1, 0, 0, 0, 0);
                }
                return;
            }
            at = next;
            go = go.scale(DRAG);
        }
    }

    private void fly(ServerLevel level) {
        speed = speed.add(0, -GRAVITY, 0);
        Vec3 was = position();
        if (speed.length() > FAST) strike(level);
        move(MoverType.SELF, speed);
        Vec3 went = position().subtract(was);
        double x = Math.abs(went.x - speed.x) > 1.0e-3 ? -speed.x * 0.3 : speed.x, z = Math.abs(went.z - speed.z) > 1.0e-3 ? -speed.z * 0.3 : speed.z;
        if (onGround()) {
            if (speed.y < -0.3) playSound(SoundEvents.WOOL_FALL, 1.4f, 0.7f);
            speed = new Vec3(x * 0.6, speed.y < -0.35 ? -speed.y * 0.25 : 0, z * 0.6);
        } else {
            speed = new Vec3(x, went.y > speed.y + 1.0e-3 ? 0 : speed.y, z).scale(DRAG);
        }
        if (getY() < lowest) {
            vanish(level);
            return;
        }
        if (lasts < 0) return;
        if (since > lasts) vanish(level);
        else if (since > lasts - BLINKS) setGlowingTag(since / 5 % 2 == 0);
    }

    public void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        discard();
    }

    /** What a thrown one meets: enemies are hit, crates are shoved. A boss answers for itself. */
    private void strike(ServerLevel level) {
        if (thrower == null) return;
        AABB way = getBoundingBox().expandTowards(speed).inflate(0.2);
        Vec3 flat = speed.multiply(1, 0, 1);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, way, e -> !(e instanceof BossEntity) && KitTargeting.isValidTarget(thrower, e))) {
            if (!hit.add(target.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(thrower, target, KcIds.id("mail_sack"), DamageEvent.Kind.AREA, DAMAGE).direct(this).noCrit().knockback(flat.scale(0.8).add(0, 0.25, 0)));
            playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.7f);
            speed = speed.scale(0.6);
        }
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (!body.pinned() && body.mass() < 3 && body.position().distanceTo(position().add(0, 0.5, 0)) < 1.3 && hit.add(body.id())) SableBridge.addVelocity(level, body.id(), flat.scale(7));
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) free();
        super.remove(reason);
    }

    // ---- For the hook ----------------------------------------------------------------------------

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        if (!canHook(player)) return Answer.SLIP;
        Runnable was = snatched;
        snatched = landed = null;
        holder = player;
        thrower = null;
        entityData.set(HOLDER, player.getId());
        mode(Mode.LINE);
        HookshotItem.load(player, this);
        if (was != null) was.run();
        return Answer.HOLD;
    }

    /** A line holds one thing: nobody who has a sack can hook another. */
    @Override
    public boolean canHook(Player player) {
        Mode mode = mode();
        return isAlive() && !isRemoved() && mode != Mode.LINE && mode != Mode.HELD && player.level() == level()
                && in(level(), player.getBoundingBox().inflate(26)).stream().noneMatch(sack -> sack.entityData.get(HOLDER) == player.getId());
    }

    @Override
    public boolean comesToYou() {
        return true;
    }

    @Override
    public double cone() {
        return CONE;
    }

    @Override
    public Vec3 aimPoint() {
        return position().add(0, 0.7, 0);
    }

    @Override
    public Vec3 hookPoint() {
        return aimPoint();
    }

    @Override
    public boolean holdsHook() {
        return mode() == Mode.LINE;
    }

    // ---- A thing and not a creature --------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, (byte) 0);
        builder.define(HOLDER, -1);
        builder.define(GOES, new Vector3f());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key) && level().isClientSide) since = 0;
    }

    /** What moves the same way on both sides is only nudged by what the server says. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (mode() == Mode.HELD) return;
        if (mode() != Mode.HUNG) {
            super.lerpTo(x, y, z, yaw, pitch, steps);
            return;
        }
        Vec3 off = new Vec3(x, y, z).subtract(position());
        setPos(position().add(off.scale(off.length() > 3 ? 1 : 0.1)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "loop", 3, state -> state.setAndContinue(RawAnimation.begin().thenLoop(switch (mode()) {
            case HUNG -> "idle";
            case CLAW -> "held";
            default -> "carried";
        }))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void travel(Vec3 way) {}

    @Override
    public float maxUpStep() {
        return 0;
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
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
