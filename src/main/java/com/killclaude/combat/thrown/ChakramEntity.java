package com.killclaude.combat.thrown;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown Chakram of any tier (docs/m1b/arsenal.md §4). Flies straight, ricochets off block faces
 * (steering at an enemy ahead of the bounce), hits each enemy at most once per {@code rehitTicks}, then
 * flies back through walls and is caught. Never saved: a chakram that outlives its owner, its level or
 * its time just disappears and the item is ready again.
 *
 * <p>The client runs the same flight (straight line, reflect, home to the owner) between server
 * updates, so the disc moves every frame instead of in 20 Hz steps. The server stays authoritative and
 * its position updates win.
 */
public class ChakramEntity extends Entity {
    private static final EntityDataAccessor<Boolean> RETURNING = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IN_WINDOW = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOUNCES = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(ChakramEntity.class, EntityDataSerializers.ITEM_STACK);

    /** The live chakram per thrower and tier (server). One in flight per Chakram item. */
    private static final Map<String, ChakramEntity> LIVE = new HashMap<>();
    /** Client: "owner entity id|item id" -> game time a chakram of theirs was last seen (hollow hotbar icon). */
    private static final Map<String, Long> CLIENT_OUT = new ConcurrentHashMap<>();
    /** A press this many ticks before the disc enters the catch window still counts as a Perfect catch. */
    private static final int PERFECT_BUFFER = 3;
    /** Farther than this from its thrower, a live disc is stray (see {@link #live}). */
    private static final double STRAY_DISTANCE = 96;

    private @Nullable UUID ownerId;
    private int age;
    private int hits;
    private double travelled;
    private int perfectQueuedAt = -100;
    private final Map<Integer, Integer> lastHit = new HashMap<>();

    public ChakramEntity(EntityType<? extends ChakramEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static ChakramEntity throwFrom(ServerPlayer owner, ChakramItem item) {
        ChakramEntity old = LIVE.remove(key(owner, item));
        if (old != null) old.discard();
        ChakramEntity c = new ChakramEntity(ThrownModule.CHAKRAM_ENTITY.get(), owner.level());
        c.ownerId = owner.getUUID();
        c.entityData.set(OWNER, owner.getId());
        c.entityData.set(STACK, new ItemStack(item));
        Vec3 look = owner.getLookAngle();
        Vec3 start = owner.getEyePosition().add(look.scale(0.6)).subtract(0, 0.25, 0);
        c.setPos(start.x, start.y - ThrownTuning.CHAKRAM_SIZE / 2, start.z);
        c.setDeltaMovement(look.scale(item.stats().speed()));
        owner.level().addFreshEntity(c);
        LIVE.put(key(owner, item), c);
        return c;
    }

    static @Nullable ChakramEntity live(ServerPlayer owner, ChakramItem item) {
        String key = key(owner, item);
        ChakramEntity c = LIVE.get(key);
        if (c == null) return null;
        if (c.isRemoved()) {
            LIVE.remove(key);
            return null;
        }
        // Backstop: a disc that ended up far away or in a chunk that doesn't tick would never come
        // back or time out, and the Chakram could never be thrown again. Drop it; the throw goes ahead.
        if (c.level() != owner.level() || c.distanceToSqr(owner) > STRAY_DISTANCE * STRAY_DISTANCE
                || !owner.serverLevel().isPositionEntityTicking(c.blockPosition())) {
            c.vanish(owner);
            return null;
        }
        return c;
    }

    private static String key(ServerPlayer owner, Item item) {
        return owner.getUUID() + "|" + BuiltInRegistries.ITEM.getKey(item);
    }

    static void clearAll() {
        LIVE.clear();
        CLIENT_OUT.clear();
    }

    /** Client: is a chakram of this item, thrown by this entity, in flight right now? */
    public static boolean clientOut(Entity owner, Item item, long gameTime) {
        Long seen = CLIENT_OUT.get(owner.getId() + "|" + BuiltInRegistries.ITEM.getKey(item));
        return seen != null && gameTime - seen <= 2;
    }

    public boolean isReturning() {
        return this.entityData.get(RETURNING);
    }

    /** Returning and close enough that LMB is a Perfect catch. */
    public boolean inCatchWindow() {
        return this.entityData.get(IN_WINDOW);
    }

    public int bounces() {
        return this.entityData.get(BOUNCES);
    }

    /** The item it was thrown from (its tier); the renderer draws this. */
    public ItemStack stack() {
        return this.entityData.get(STACK);
    }

    ChakramStats stats() {
        return stack().getItem() instanceof ChakramItem item ? item.stats() : ChakramStats.BASE;
    }

    void recall() {
        if (!isReturning()) {
            this.entityData.set(RETURNING, true);
            lastHit.clear(); // the way back may hit everything again (still once per rehitTicks)
            playSound(SoundEvents.TRIDENT_RETURN, 0.6f, 1.6f);
        }
    }

    /** LMB while it's on its way back: true if that was a Perfect catch (caught now), else queued briefly. */
    boolean tryPerfectCatch() {
        if (!isReturning()) return false;
        if (inCatchWindow()) return true;
        perfectQueuedAt = age;
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RETURNING, false);
        builder.define(IN_WINDOW, false);
        builder.define(OWNER, -1);
        builder.define(BOUNCES, 0);
        builder.define(STACK, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive() || owner.level() != level() || ++age > ThrownTuning.CHAKRAM_MAX_TICKS) {
            vanish(owner);
            return;
        }
        ChakramStats stats = stats();
        if (isReturning()) {
            Vec3 to = catchPoint(owner).subtract(position());
            double dist = to.length();
            if (!inCatchWindow() && dist <= stats.perfectWindow()) {
                this.entityData.set(IN_WINDOW, true);
                if (age - perfectQueuedAt <= PERFECT_BUFFER) {
                    perfect(owner);
                    return;
                }
                // A cue only the thrower hears: press now.
                owner.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7f, 1.9f);
            }
            if (dist < ThrownTuning.CHAKRAM_CATCH_RADIUS) {
                if (stack().getItem() instanceof ChakramItem item) item.caught(owner);
                LIVE.remove(key(owner, stack().getItem()), this);
                discard();
                return;
            }
            Vec3 vel = homing(to, dist, stats);
            setDeltaMovement(vel);
            hitAlong(owner, vel, stats);
            setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
            return;
        }

        Vec3 vel = getDeltaMovement();
        Vec3 from = position().add(0, ThrownTuning.CHAKRAM_SIZE / 2, 0);
        Surface hit = surface(from, vel);
        hitAlong(owner, hit == null ? vel : hit.at.subtract(from), stats);
        if (hit != null) {
            LooseHits.shot((ServerLevel) level(), hit.hit, vel, LooseHits.CHAKRAM, owner);
            moveToHit(hit.at, vel);
            bounce(owner, hit.normal, stats);
            return;
        }
        advance(vel);
        if (travelled > stats.range() || age > stats.outTicks()) recall();
    }

    /** The client's copy of the flight, plus the trail. Server updates overwrite it. */
    private void clientTick() {
        Entity owner = level().getEntity(this.entityData.get(OWNER));
        if (owner != null) CLIENT_OUT.put(owner.getId() + "|" + BuiltInRegistries.ITEM.getKey(stack().getItem()), level().getGameTime());
        if (isReturning()) {
            if (owner != null) {
                Vec3 to = catchPoint(owner).subtract(position());
                double dist = to.length();
                if (dist > ThrownTuning.CHAKRAM_CATCH_RADIUS) {
                    Vec3 vel = homing(to, dist, stats());
                    setDeltaMovement(vel);
                    setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
                }
            }
        } else {
            Vec3 vel = getDeltaMovement();
            Vec3 from = position().add(0, ThrownTuning.CHAKRAM_SIZE / 2, 0);
            Surface hit = surface(from, vel);
            if (hit != null) {
                // Predict the plain reflection; the server's (maybe steered) course arrives next update.
                moveToHit(hit.at, vel);
                Vec3 n = hit.normal;
                setDeltaMovement(vel.subtract(n.scale(2 * vel.dot(n))).scale(ThrownTuning.CHAKRAM_BOUNCE_KEEP));
            } else {
                advance(vel);
            }
        }
        trail();
    }

    /** Teal sparks along this tick's path; brighter with every bounce, brightest in the catch window. */
    private void trail() {
        Vec3 now = position().add(0, 0.1, 0);
        Vec3 prev = new Vec3(xo, yo + 0.1, zo);
        int bounces = bounces();
        int steps = 3;
        for (int i = 0; i < steps; i++) {
            Vec3 p = prev.lerp(now, i / (double) steps);
            level().addParticle(bounces > 0 || inCatchWindow() ? KitFx.TEAL : KitFx.TEAL_SMALL, p.x, p.y, p.z, 0, 0, 0);
        }
        if (bounces > 0 && tickCount % (bounces >= 2 ? 1 : 2) == 0) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, now.x, now.y, now.z, 0, 0, 0);
        }
        if (inCatchWindow()) level().addParticle(KitFx.TEAL_BIG, now.x, now.y, now.z, 0, 0, 0);
    }

    private static Vec3 catchPoint(Entity owner) {
        return owner.position().add(0, owner.getBbHeight() * 0.55, 0);
    }

    /** Back toward the thrower; it slows inside the catch window so a Perfect catch is a fair reaction. */
    private static Vec3 homing(Vec3 to, double dist, ChakramStats stats) {
        double speed = dist <= stats.perfectWindow() ? ThrownTuning.CHAKRAM_WINDOW_SPEED : stats.returnSpeed();
        return to.normalize().scale(Math.min(speed, dist));
    }

    /** Where this tick's path meets a surface, in world space, and that surface's outward normal. */
    private record Surface(Vec3 at, Vec3 normal, BlockHitResult hit) {}

    /**
     * The first block face along this tick's path, world or Sable body. A body hit comes back from
     * {@code clip} in the body's plot coordinates, so it is projected onto the body first; a hit that
     * still isn't on the path is ignored (flying into a far-away plot is what used to lose the disc).
     */
    private @Nullable Surface surface(Vec3 from, Vec3 vel) {
        BlockHitResult block = level().clip(new ClipContext(from, from.add(vel), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() == HitResult.Type.MISS) return null;
        Vec3 raw = block.getLocation();
        Vec3 face = Vec3.atLowerCornerOf(block.getDirection().getNormal());
        Vec3 at = SableBridge.toWorld(level(), raw);
        Vec3 normal = SableBridge.toWorldDirection(level(), raw, face);
        if (at.distanceToSqr(from) > Math.pow(vel.length() + 1.5, 2)) return null;
        return new Surface(at, normal, block);
    }

    private void moveToHit(Vec3 at, Vec3 vel) {
        setPos(at.x - vel.x * 0.05, at.y - ThrownTuning.CHAKRAM_SIZE / 2 - vel.y * 0.05, at.z - vel.z * 0.05);
    }

    private void advance(Vec3 vel) {
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        travelled += vel.length();
        // Flat for the first stretch, then a gentle drop, like a disc losing lift.
        if (travelled > ThrownTuning.CHAKRAM_FLAT_BLOCKS) setDeltaMovement(vel.add(0, -ThrownTuning.CHAKRAM_GRAVITY, 0));
    }

    private void bounce(ServerPlayer owner, Vec3 n, ChakramStats stats) {
        Vec3 v = getDeltaMovement();
        Vec3 reflected = v.subtract(n.scale(2 * v.dot(n))).scale(ThrownTuning.CHAKRAM_BOUNCE_KEEP);
        int bounces = bounces() + 1;
        this.entityData.set(BOUNCES, bounces);
        // A bounce buys airtime: the flat stretch starts again.
        travelled = Math.max(0, travelled - ThrownTuning.CHAKRAM_BOUNCE_AIRTIME);
        LivingEntity aim = assistTarget(owner, reflected, stats);
        if (aim != null) {
            reflected = aim.getBoundingBox().getCenter().subtract(position().add(0, ThrownTuning.CHAKRAM_SIZE / 2, 0))
                    .normalize().scale(reflected.length());
        }
        setDeltaMovement(reflected);
        this.hasImpulse = true; // send the new course now
        ServerLevel server = (ServerLevel) level();
        KitFx.particles(server, KitFx.TEAL_BIG, position(), 8 + 3 * bounces, 0.15, 0.08);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.1, getZ(), 6, 0.1, 0.1, 0.1, 0.25);
        KitFx.sound(server, position(), SoundEvents.TRIDENT_HIT_GROUND, 0.7f, 1.4f + 0.12f * bounces);
        KitFx.sound(server, position(), SoundEvents.AMETHYST_BLOCK_HIT, 1.0f, 1.2f + 0.2f * bounces);
        if (aim != null) KitFx.sound(server, position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.6f + 0.1f * bounces);
        if (bounces >= stats.bounces()) recall();
    }

    /** The trick-shot assist: the closest-to-course enemy in sight within the cone after a bounce. */
    private @Nullable LivingEntity assistTarget(ServerPlayer owner, Vec3 course, ChakramStats stats) {
        Vec3 from = position().add(0, ThrownTuning.CHAKRAM_SIZE / 2, 0);
        Vec3 dir = course.normalize();
        double minCos = Math.cos(Math.toRadians(stats.assistAngle()));
        LivingEntity best = null;
        double bestCos = minCos;
        for (Entity e : level().getEntities(this, getBoundingBox().inflate(stats.assistRange()), e -> KitTargeting.isValidTarget(owner, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(from);
            double dist = to.length();
            if (dist < 0.5 || dist > stats.assistRange()) continue;
            double cos = to.scale(1 / dist).dot(dir);
            if (cos < bestCos) continue;
            if (level().clip(new ClipContext(from, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() != HitResult.Type.MISS) continue;
            best = (LivingEntity) e;
            bestCos = cos;
        }
        return best;
    }

    /** Hits every valid target the disc sweeps through this tick, each at most once per rehitTicks. */
    private void hitAlong(ServerPlayer owner, Vec3 move, ChakramStats stats) {
        AABB sweep = getBoundingBox().expandTowards(move)
                .inflate(ThrownTuning.CHAKRAM_HIT_INFLATE, ThrownTuning.CHAKRAM_HIT_INFLATE_Y, ThrownTuning.CHAKRAM_HIT_INFLATE);
        for (Entity e : level().getEntities(this, sweep, e -> KitTargeting.isValidTarget(owner, e))) {
            Integer last = lastHit.get(e.getId());
            if (last != null && age - last < stats.rehitTicks()) continue;
            lastHit.put(e.getId(), age);
            int bounces = bounces();
            double dmg = stats.damage() * (1 + stats.bounceBonus() * bounces);
            Vec3 push = move.lengthSqr() > 1e-6 ? move.normalize().scale(ThrownTuning.CHAKRAM_KNOCKBACK).add(0, 0.15, 0) : Vec3.ZERO;
            Combat.api().damage(DamageEvent.of(owner, (LivingEntity) e, BuiltInRegistries.ITEM.getKey(stack().getItem()),
                    DamageEvent.Kind.RANGED, dmg).direct(this).knockback(push).hitStop(2));
            hits++;
            ServerLevel server = (ServerLevel) level();
            Vec3 at = e.getBoundingBox().getCenter();
            KitFx.particles(server, KitFx.TEAL_BIG, at, 10 + 4 * bounces, 0.25, 0.1);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 4 + 3 * bounces, 0.2, 0.2, 0.2, 0.3);
            // Each enemy cut this throw rings a little higher; a banked hit lands heavier.
            KitFx.sound(server, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, Math.min(2f, 1.3f + 0.1f * hits));
            KitFx.sound(server, at, bounces > 0 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.TRIDENT_HIT, 0.9f, 1.2f + 0.1f * bounces);
        }
    }

    /** Caught out of the air by a well-timed LMB: rethrown at once. */
    private void perfect(ServerPlayer owner) {
        LIVE.remove(key(owner, stack().getItem()), this);
        discard();
        if (stack().getItem() instanceof ChakramItem item) item.perfectCatch(owner);
    }

    void perfectNow(ServerPlayer owner) {
        perfect(owner);
    }

    private void vanish(@Nullable ServerPlayer owner) {
        if (ownerId != null && owner != null) LIVE.remove(key(owner, stack().getItem()), this);
        if (owner != null && stack().getItem() instanceof ChakramItem item) item.lost(owner);
        discard();
    }

    private @Nullable ServerPlayer owner() {
        if (ownerId == null || !(level() instanceof ServerLevel server)) return null;
        return server.getServer().getPlayerList().getPlayer(ownerId) instanceof ServerPlayer p ? p : null;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
