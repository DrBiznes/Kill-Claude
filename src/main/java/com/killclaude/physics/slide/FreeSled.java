package com.killclaude.physics.slide;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A sled for two that nothing holds. It is an ordinary loose body, and all that is done to it are pushes: one up from each of its four
 * runners while that is near the ground, square to the slope there; one against sliding sideways; and a turn from whoever sits on it.
 * Left and right steer, forward kicks it off from a stand, back digs the heels in, jump hops. Sneaking gets off.
 */
public final class FreeSled {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int LONG = 2;
    public static final double MASS = 6;

    /** Where the runners touch, from the middle of the deck's underside, and how far that hangs over the ground at rest. */
    private static final double SIDE = 1.15, END = 1.9;
    static final double RIDES = 0.5;
    /** The runners' springs, per mass: how stiff, how damped, and the hardest they push. */
    private static final double STIFF = 260, DAMP = 17, HARDEST = 140;
    /** Share of the sideways speed the runners take away each second, and of the forward speed; and the air's drag. */
    private static final double GRIP = 2.4, RUBS = 0.02, AIR = 0.003, KEEPS = 0.85;
    /** More pull down a slope than a body has by itself, so that a gentle one is quick too. */
    private static final double WAX = 9;
    /** Radians per second at full lock, how quickly it gets there, and how strongly the runners turn it into its own way. */
    private static final double TURNS = 1.7, TURN_IN = 7, FOLLOWS = 1.5;
    private static final double KICK = 9, KICK_TO = 7, HEELS = 9, HOP = 6.2, BOOST = 22, BOOST_TO = 22;
    private static final int REST = 25, HOP_REST = 16;

    private static final Map<UUID, FreeSled> ALL = new HashMap<>();
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    private final ResourceKey<Level> level;
    public final UUID id;
    /** The middle of the deck's underside in the sled's own grid. */
    private final Vec3 own;
    private final Vec3[] places;
    private final SledSeatEntity[] taken = new SledSeatEntity[2];
    private double steer, push;
    private int down, lastHop;
    private boolean flew, boosted, wasBoosted;
    /** Where it waits, held still, until somebody sits on it; or null once it is on its way. */
    private @Nullable Vec3 parked;
    private double parkedYaw;
    private double fell;
    /** A robot's hands. */
    private double @Nullable [] robot;

    private FreeSled(ServerLevel level, UUID id, Vec3 middle) {
        this.level = level.dimension();
        this.id = id;
        own = SableBridge.toBody(level, id, middle);
        places = new Vec3[] {own.add(0, SledBlock.BOARDS_TOP - 0.07, 0.45), own.add(0, SledBlock.BOARDS_TOP - 0.07, -0.55)};
    }

    /** Builds one with its deck's block at {@code deck} and then sets it down at {@code at}, on the ground, its nose turned {@code yaw}. */
    public static @Nullable FreeSled launch(ServerLevel level, BlockPos deck, Vec3 at, double yaw, String owner) {
        for (int z = -LONG; z <= LONG; z++) for (int x = -1; x <= 1; x++) level.setBlock(deck.offset(x, 0, z), deck(x, z), FLAGS);
        UUID id = SableBridge.assemble(level, deck.offset(-1, 0, -LONG), deck.offset(1, 0, LONG), deck, name(owner));
        if (id == null) return null;
        SableBridge.setMass(level, id, MASS);
        // Or the physics damage takes a fast sled for something that has run into whoever sits on it, or on the one beside it.
        SableBridge.harmless(id, true);
        PhysicsRegistry.track(level, owner, id);
        FreeSled made = new FreeSled(level, id, Vec3.atBottomCenterOf(deck));
        ALL.put(id, made);
        made.set(level, at, yaw);
        return made;
    }

    private static BlockState deck(int x, int z) {
        // Its nose is z+ in its own grid, so x- is the right hand side.
        return SlideModule.SLED.get().defaultBlockState().setValue(SledBlock.X, x + 1).setValue(SledBlock.Z, z + LONG);
    }

    public static String name(String owner) {
        return "kc_free_sled_" + owner;
    }

    public static @Nullable FreeSled of(@Nullable UUID body) {
        return body == null ? null : ALL.get(body);
    }

    static void clear() {
        ALL.clear();
        RESTING.clear();
    }

    static void rest(ServerPlayer player) {
        RESTING.put(player.getUUID(), player.level().getGameTime() + REST);
    }

    /**
     * Puts it somewhere at once, lying still, with whoever sits on it. Empty, it stays exactly there until somebody sits down: ice
     * is ice, and four sleds left to themselves slid off the top before anyone was on them (james, 2026-12-29).
     */
    public void set(ServerLevel level, Vec3 ground, double yaw) {
        Vec3 to = ground.add(0, RIDES + 0.05, 0);
        SableBridge.place(level, id, own, to, yaw);
        SableBridge.steer(level, id, Vec3.ZERO, 1, true, 1);
        parked = riders().isEmpty() && robot == null ? to : null;
        parkedYaw = yaw;
        flew = false;
        fell = 0;
    }

    /** Where the ground under it would be if it stood level: the middle of its runners. */
    public Vec3 position(ServerLevel level) {
        return SableBridge.toWorld(level, own);
    }

    public Vec3 nose(ServerLevel level) {
        return SableBridge.direction(level, id, new Vec3(0, 0, 1));
    }

    public ResourceKey<Level> level() {
        return level;
    }

    /** How many of its four runners are on the ground. */
    public int runnersDown() {
        return down;
    }

    public List<ServerPlayer> riders() {
        List<ServerPlayer> out = new ArrayList<>();
        for (SledSeatEntity seat : taken) if (seat != null && !seat.isRemoved() && seat.getFirstPassenger() instanceof ServerPlayer player) out.add(player);
        return out;
    }

    /** Steers without anybody on it: left is 1, and forward is 1. Null lets go. */
    public void robot(double @Nullable [] hands) {
        robot = hands;
        if (hands != null) parked = null;
    }

    // ---- Physics, before every substep

    static void physics(ServerLevel level, double seconds) {
        for (FreeSled sled : ALL.values()) if (sled.level == level.dimension()) sled.push(level, seconds);
    }

    private void push(ServerLevel level, double dt) {
        SableBridge.Body body = SableBridge.info(level, id);
        if (body == null) return;
        if (parked != null) {
            down = 4;
            SableBridge.drive(level, id, own, parked, parkedYaw, 0, 0, dt, 2, 2);
            return;
        }
        Vec3 up = SableBridge.direction(level, id, new Vec3(0, 1, 0)), nose = SableBridge.direction(level, id, new Vec3(0, 0, 1)), left = SableBridge.direction(level, id, new Vec3(1, 0, 0));
        Vec3 middle = position(level);
        Vec3[] feet = new Vec3[4];
        double[] ground = new double[4];
        for (int i = 0; i < 4; i++) {
            feet[i] = middle.add(left.scale(i % 2 == 0 ? SIDE : -SIDE)).add(nose.scale(i < 2 ? END : -END));
            ground[i] = ground(level, feet[i]);
        }
        down = 0;
        // Upside down or over nothing, the runners do nothing.
        Vec3 slope = new Vec3(0, 1, 0);
        boolean whole = ground[0] > -1e6 && ground[1] > -1e6 && ground[2] > -1e6 && ground[3] > -1e6;
        if (whole) {
            Vec3 along = at(feet[0], ground[0]).add(at(feet[1], ground[1])).subtract(at(feet[2], ground[2])).subtract(at(feet[3], ground[3]));
            Vec3 over = at(feet[0], ground[0]).add(at(feet[2], ground[2])).subtract(at(feet[1], ground[1])).subtract(at(feet[3], ground[3]));
            Vec3 n = along.cross(over).normalize();
            slope = n.y < 0 ? n.scale(-1) : n;
            // Half on a wall is not a slope.
            if (slope.y < 0.6) slope = slope.add(0, 0.6, 0).normalize();
        }
        if (up.y > 0.25) for (int i = 0; i < 4; i++) {
            double gap = (feet[i].y - ground[i]) * slope.y, in = RIDES - gap;
            if (ground[i] < -1e6 || in < -0.12) continue;
            down++;
            if (in <= 0) continue;
            Vec3 speed = SableBridge.velocityAt(level, id, feet[i]);
            double force = Math.clamp(STIFF * in - DAMP * speed.dot(slope), 0, HARDEST);
            SableBridge.push(level, id, feet[i], slope.scale(force * dt * MASS / 4));
        }
        Vec3 v = body.velocity();
        double speed = v.length();
        if (down >= 2) {
            Vec3 across = left.subtract(slope.scale(left.dot(slope))).normalize(), on = nose.subtract(slope.scale(nose.dot(slope))).normalize();
            double side = v.dot(across), forth = v.dot(on);
            // What the runners take from a skid mostly goes into the way ahead: a bend costs little speed.
            double grips = Math.min(1, GRIP * dt), kept = Math.sqrt(forth * forth + side * side * (1 - (1 - grips) * (1 - grips)) * KEEPS) - Math.abs(forth);
            Vec3 change = across.scale(-side * grips).add(on.scale(Math.signum(forth) * kept - forth * RUBS * dt));
            change = change.add(slope.scale(slope.y).subtract(0, 1, 0).scale(WAX * dt));
            if (push > 0.1 && forth < KICK_TO) change = change.add(on.scale(KICK * push * dt));
            if (push < -0.1 && speed > 0.2) change = change.subtract(v.scale(Math.min(1, HEELS * dt / speed)));
            boosted = boost(level, middle);
            if (boosted && forth < BOOST_TO) change = change.add(on.scale(BOOST * dt));
            SableBridge.addVelocity(level, id, change);
            // The runners want to go where the nose points, so the nose comes round to where the sled goes.
            Vec3 flat = v.multiply(1, 0, 1);
            double off = flat.length() < 2 ? 0 : Math.atan2(on.z * flat.x - on.x * flat.z, on.x * flat.x + on.z * flat.z);
            double wanted = steer * TURNS * Math.clamp(speed / 5, 0.35, 1) + (Math.abs(off) < 2.2 ? off * FOLLOWS : 0);
            SableBridge.turn(level, id, new Vec3(0, 1, 0), wanted, Math.min(1, TURN_IN * dt));
        } else {
            // In the air it keeps its spin round, and rights itself a little, so that it comes down on its runners.
            Vec3 tip = up.cross(new Vec3(0, 1, 0));
            SableBridge.righten(level, id, tip.scale(2.2), Math.min(1, 2.5 * dt));
            SableBridge.turn(level, id, new Vec3(0, 1, 0), steer * TURNS, Math.min(1, 2 * dt));
        }
        SableBridge.addVelocity(level, id, v.scale(-Math.min(0.2, AIR * speed * dt)));
    }

    private static boolean boost(ServerLevel level, Vec3 middle) {
        for (double down = 0.2; down < 1.7; down += 0.5) if (level.getBlockState(BlockPos.containing(middle.x, middle.y - down, middle.z)).is(SlideModule.BOOST.get())) return true;
        return false;
    }

    private static Vec3 at(Vec3 foot, double y) {
        return new Vec3(foot.x, y, foot.z);
    }

    /** The ground near a runner: the mean of a few places round it, so that a step between two blocks comes gently. */
    private static double ground(ServerLevel level, Vec3 foot) {
        double sum = 0;
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            double y = column(level, foot.x + dx * 0.45, foot.y + 1.1, foot.z + dz * 0.45);
            if (y < -1e6) continue;
            sum += y;
            n++;
        }
        return n < 5 ? -1e9 : sum / n;
    }

    private static double column(ServerLevel level, double x, double from, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(from); y > from - 4; y--) {
            BlockState state = level.getBlockState(pos.set(Mth.floor(x), y, Mth.floor(z)));
            if (state.isAir()) continue;
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) continue;
            double top = y + shape.max(Direction.Axis.Y);
            if (top <= from + 0.5) return top;
        }
        return -1e9;
    }

    // ---- Once a tick

    static void tick(ServerLevel level) {
        if (ALL.isEmpty()) return;
        long now = level.getGameTime();
        if (now % 200 == 0) RESTING.values().removeIf(until -> until < now);
        ALL.values().removeIf(sled -> {
            if (sled.level != level.dimension() || SableBridge.exists(level, sled.id)) return false;
            for (SledSeatEntity seat : sled.taken) if (seat != null) seat.discard();
            return true;
        });
        for (FreeSled sled : ALL.values()) if (sled.level == level.dimension()) sled.ride(level, now);
    }

    private void ride(ServerLevel level, long now) {
        steer = robot == null ? 0 : robot[0];
        push = robot == null ? 0 : robot[1];
        int hands = 0;
        boolean hop = false;
        for (int i = 0; i < taken.length; i++) {
            if (taken[i] != null && taken[i].isRemoved()) taken[i] = null;
            if (taken[i] == null || !(taken[i].getFirstPassenger() instanceof ServerPlayer rider)) continue;
            rider.resetFallDistance();
            steer += Math.signum(rider.xxa) * (Math.abs(rider.xxa) > 0.05 ? 1 : 0);
            push += Math.signum(rider.zza) * (Math.abs(rider.zza) > 0.05 ? 1 : 0);
            hands++;
            hop |= taken[i].hops(rider);
        }
        if (hands > 0) parked = null;
        if (hands > 1) {
            steer /= hands;
            push /= hands;
        }
        Vec3 at = position(level), v = SableBridge.velocity(level, id);
        if (v == null) return;
        if (hop && down >= 2 && now - lastHop > HOP_REST) {
            lastHop = (int) now;
            SableBridge.addVelocity(level, id, new Vec3(0, HOP, 0));
            play(level, at, SoundEvents.WOOD_PLACE, 0.8f, 0.7f);
        }
        effects(level, at, v, now);
        for (ServerPlayer player : level.players()) board(level, player, now);
    }

    private void board(ServerLevel level, ServerPlayer player, long now) {
        if (player.isSpectator() || player.isPassenger() || !player.isAlive() || player.isShiftKeyDown() || player.getAbilities().flying
                || RESTING.getOrDefault(player.getUUID(), 0L) > now || player.position().distanceToSqr(position(level)) > 36) return;
        Vec3 at = SableBridge.toBody(level, id, player.position());
        if (at == null) return;
        Vec3 off = at.subtract(own);
        // On its boards, or against it from the ground beside it.
        if (Math.abs(off.x) > 1.15 || Math.abs(off.z) > 1.9 || off.y < -0.75 || off.y > 1.3) return;
        for (int i = 0; i < places.length; i++) {
            if (taken[i] != null) continue;
            SledSeatEntity seat = SledSeatEntity.spawn(level, places[i]);
            if (!player.startRiding(seat, true)) {
                seat.discard();
                return;
            }
            taken[i] = seat;
            play(level, player.position(), SoundEvents.WOOD_PLACE, 0.8f, 1);
            return;
        }
    }

    private void effects(ServerLevel level, Vec3 at, Vec3 v, long now) {
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        if (down == 0) {
            flew = true;
            fell = Math.min(fell, v.y);
            return;
        }
        if (flew && fell < -4) {
            play(level, at, SoundEvents.SNOW_FALL, 1.5f, 0.6f);
            level.sendParticles(snow, at.x, at.y - 0.4, at.z, 50, 1.4, 0.1, 1.6, 0.2);
        }
        flew = false;
        fell = 0;
        if (boosted && !wasBoosted) {
            play(level, at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1.2f);
            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 20, 1, 0.2, 1, 0.15);
        }
        wasBoosted = boosted;
        double speed = v.horizontalDistance();
        if (speed < 2) return;
        double drift = Math.abs(v.dot(SableBridge.direction(level, id, new Vec3(1, 0, 0))));
        Vec3 tail = at.subtract(nose(level).scale(2.4));
        level.sendParticles(snow, tail.x, tail.y - 0.3, tail.z, (int) (speed / 3 + drift * 1.5), 0.9, 0.1, 0.3, 0.1);
        if (now % 4 == 0) play(level, at, SoundEvents.SNOW_STEP, (float) Math.min(1, speed / 14), (float) (0.6 + speed / 40));
        if (drift > 3 && now % 5 == 0) play(level, at, SoundEvents.GLASS_HIT, 0.5f, 0.7f);
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
