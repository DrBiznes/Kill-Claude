package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.camera.Films;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ship in a run: which side it lies on, and the roll. A roll takes everybody from one copy to the same place in another; each player's
 * view is turned back by as much and then let go ({@code camera.client.ShipRoll}), so what they see is the ship going over and themselves
 * coming off the floor. Server thread only.
 */
public final class Ship {
    /** Ticks from a pull to the roll, and from the roll until everything lies still. */
    static final int GROANS = 14, TURNS = 18;
    private static final int BETWEEN = 34, DAZED = 40;

    /** Told after everybody has moved. */
    @FunctionalInterface
    interface Rolled {
        void rolled(Side from, Side to);
    }

    final LiveSite live;
    private final List<Rolled> listeners = new ArrayList<>();
    private Side side = Side.KEEL;
    private long busyUntil;
    private boolean fast;

    Ship(LiveSite live) {
        this.live = live;
        live.after(1, this::tick);
    }

    public Side side() {
        return side;
    }

    void onRoll(Rolled listener) {
        listeners.add(listener);
    }

    private long now() {
        return live.level.getGameTime();
    }

    /** Whether it is on its way over, or something in it hasn't come to rest. */
    public boolean busy() {
        return now() < busyUntil;
    }

    /** Nobody rolls it for so long. */
    void hold(int ticks) {
        busyUntil = Math.max(busyUntil, now() + ticks);
    }

    /** It lies on its keel and stays there. */
    void settle() {
        if (fast) return;
        fast = true;
        if (side != Side.KEEL) live.after(20, () -> swap(Side.KEEL));
    }

    /** @param way -1 to port, 1 to starboard. @return whether it goes */
    public boolean roll(int way) {
        Side to = side.after(way);
        if (fast || busy() || to == null) return false;
        go(to);
        return true;
    }

    /** Something heavier than a winch rolls it, all the way if it must. */
    void force(Side to) {
        if (!fast && to != side) go(to);
    }

    private void go(Side to) {
        hold(GROANS + BETWEEN);
        for (ServerPlayer player : aboard()) {
            player.playNotifySound(SoundEvents.WARDEN_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.9f, 0.5f);
            player.playNotifySound(SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1.4f, 0.5f);
            Films.shake(player, 0.45f);
        }
        live.after(GROANS, () -> swap(to));
    }

    private Vec3 local(Vec3 world) {
        return world.subtract(Vec3.atLowerCornerOf(live.site.origin));
    }

    private static boolean aboard(Vec3 local) {
        return local.z >= Hull.STERN && local.z <= Hull.BOW + 1 && local.y >= Side.AXIS - Hull.WIDE - 1 && local.y <= Side.AXIS + Hull.WIDE + 2;
    }

    List<ServerPlayer> aboard() {
        return live.playersHere().stream().filter(p -> aboard(local(p.position()))).toList();
    }

    /** The whole inside of a copy, in the world. */
    private AABB copy(Side side) {
        double mid = side.step * Side.APART + 0.5, half = side.half() + 1;
        return live.site.world(new AABB(mid - half, side.feet() - 1, Hull.STERN, mid + half, 2 * Side.AXIS + 1 - side.feet() + 1, Hull.BOW + 1));
    }

    private void swap(Side to) {
        Side from = side;
        if (to == from) return;
        side = to;
        for (ServerPlayer player : aboard()) turn(player, from);
        for (Entity entity : live.level.getEntities((Entity) null, copy(from), e -> !(e instanceof ServerPlayer))) turn(entity, from);
        for (ServerPlayer player : aboard()) player.playNotifySound(SoundEvents.WARDEN_EMERGE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.4f);
        listeners.forEach(l -> l.rolled(from, to));
    }

    /** Whoever is in a copy that isn't the ship just now came in late, or was put down where a fight has its markers. */
    private void tick() {
        live.after(1, this::tick);
        if (now() % 4 != 0) return;
        List<ServerPlayer> here = aboard();
        if (here.isEmpty()) return;
        for (ServerPlayer player : here) {
            Side in = Side.at(local(player.position()).x);
            if (in != side) turn(player, in);
        }
        for (Side in : Side.values()) {
            if (in == side) continue;
            for (Entity entity : live.level.getEntities((Entity) null, copy(in), e -> e instanceof KcEnemy)) turn(entity, in);
        }
    }

    private void turn(ServerPlayer player, Side from) {
        Vec3 up = new Vec3(0, player.getEyeHeight(), 0);
        Vec3 eye = from.to(side, local(player.position()).add(up));
        Vec3 feet = eye.subtract(up);
        double most = side.half() + 0.1, mid = side.axis(0).x;
        feet = new Vec3(clamp(feet.x, mid - most, mid + most), clamp(feet.y, side.feet(), 2 * Side.AXIS - side.feet() - 0.9), feet.z);
        // The roll first: it has to be there when the new place is.
        Films.roll(player, side.angle() - from.angle(), TURNS);
        live.run.teleport(player, live.site.world(free(player, feet)), player.getYRot());
    }

    private void turn(Entity entity, Side from) {
        if (entity instanceof Display || entity instanceof DeckCannonEntity || entity instanceof BossEntity || entity.isPassenger()) return;
        if (entity instanceof Projectile) {
            entity.discard();
            return;
        }
        Vec3 at = from.to(side, local(entity.position()).add(0, 0.4, 0));
        double most = side.half() - entity.getBbWidth() / 2, mid = side.axis(0).x;
        at = new Vec3(clamp(at.x, mid - most, mid + most), clamp(at.y, side.feet(), 2 * Side.AXIS - side.feet() - entity.getBbHeight()), at.z);
        if (entity instanceof LivingEntity living && !living.isNoGravity()) at = new Vec3(at.x, floor(at), at.z);
        at = live.site.world(free(entity, at));
        entity.teleportTo(at.x, at.y, at.z);
        entity.setDeltaMovement(Vec3.ZERO);
        if (!(entity instanceof KcEnemy) || !(entity instanceof LivingEntity enemy)) return;
        enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZED, 6, false, true));
        live.level.sendParticles(ParticleTypes.CRIT, at.x, at.y + enemy.getBbHeight(), at.z, 8, 0.3, 0.1, 0.3, 0.1);
    }

    private static double clamp(double value, double least, double most) {
        return Math.max(least, Math.min(most, value));
    }

    /** The floor under a place, or the top of what stands there. */
    double floor(Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(live.site.world(at)).mutable();
        while (p.getY() > live.site.origin.getY() + side.feet() && live.level.getBlockState(p.below()).getCollisionShape(live.level, p.below()).isEmpty()) p.move(0, -1, 0);
        return p.getY() - live.site.origin.getY();
    }

    /** The nearest place with room for it: what stood on the floor sticks out of a wall now. */
    private Vec3 free(Entity entity, Vec3 at) {
        for (int far = 0; far <= 6; far++) for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) for (int dy = 0; dy <= far; dy++) {
            if (Math.max(Math.max(Math.abs(dx), Math.abs(dz)), dy) != far) continue;
            Vec3 to = at.add(dx, dy, dz);
            if (!aboard(to) || Math.abs(to.x - side.axis(0).x) > side.half() + 0.2) continue;
            Vec3 w = live.site.world(to);
            if (live.level.noBlockCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(w))) return to;
        }
        return at;
    }

    /** A block of the ship, wherever it is now and in the other copies too. */
    void set(int u, int v, int z, net.minecraft.world.level.block.state.BlockState state) {
        for (Side copy : Side.values()) live.set(new BlockPos(copy.x(u, v), copy.y(u, v), z), copy.turned(state));
    }

    /** The middle of a block of the ship as it lies now, in the level. */
    Vec3 at(int u, int v, int z) {
        return Vec3.atCenterOf(new BlockPos(side.x(u, v), side.y(u, v), z));
    }

    void crash(Vec3 local, int bits) {
        Vec3 at = live.site.world(local);
        live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), at.x, at.y + 0.4, at.z, bits, 0.8, 0.4, 0.8, 0.15);
    }

    static @Nullable Ship of(LiveSite live) {
        return live.memory().get(Wreck.ID) instanceof Ship ship ? ship : null;
    }

    static final String TAG = Site.RUN_TAG;
}
