package com.killclaude.physics.turtle;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Rut;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * A giant sand turtle. {@link #sleep} lays it under its hill at the first stop of its way, {@link #wake} gets it up, and from then on
 * it crawls round by itself: nobody steers it, whoever is on its back is carried. Its shell is one physics body and each flipper
 * another. Server thread only.
 */
public final class Turtle {
    /** What happens to it, told to whoever made it. */
    public interface Keeper {
        /** It is a body now and starts to rise: its chest is at {@link Turtle#chest}. */
        default void up(Turtle turtle) {}

        /** Everybody has been far away for a while. */
        default void alone(Turtle turtle) {}
    }

    private enum Phase { SLEEPS, POURS, RISES, CRAWLS }

    /** Keeps the ground round it awake, so that a bell far off can call it: a platform whose body sleeps is dropped from its path. */
    private static final TicketType<ChunkPos> UNDER_WAY = TicketType.create("kc_turtle", Comparator.comparingLong(ChunkPos::toLong), 40);
    /** Nobody is thrown again for so many ticks. */
    private static final int THROWN = 10;

    private static final List<Turtle> ALL = new ArrayList<>();

    private final ResourceKey<Level> level;
    private final Rut way;
    private final String owner;
    private final Hill hill;
    private final Keeper keeper;
    private final Crawl crawl;
    private final Map<BlockPos, Integer> bells = new HashMap<>();
    private final Map<UUID, Long> thrown = new HashMap<>();

    private Phase phase = Phase.SLEEPS;
    private int ticks, alone, heaves;
    private @Nullable UUID body;
    private final List<UUID> bodies = new ArrayList<>();
    /** The middle of its belly in its own grid, and the chest's block there. */
    private Vec3 own = Vec3.ZERO;
    private @Nullable BlockPos chest;

    /** Where its belly is and how it is turned, worked out before every physics substep. */
    private Vec3 at;
    /** Turn round Y that it had when its blocks were laid: its grid is turned by that, seen from its own coordinates. */
    private final double lies;
    private final Quaterniond turned = new Quaterniond();
    /** 0 to 1: how far it has risen, and then how far its flippers have come loose. */
    private double risen, loose;

    private Turtle(ServerLevel level, Rut way, String owner, Function<BlockPos, BlockState> ground, Keeper keeper) {
        this.level = level.dimension();
        this.way = way;
        this.owner = owner;
        this.keeper = keeper;
        crawl = new Crawl(way);
        hill = hill(way, ground);
        lies = way.yaw(way.landing(0));
        at = Vec3.atBottomCenterOf(hill.belly());
    }

    /** Its hill at the first stop of this way, where the way has to go straight south, east, north or west. */
    private static Hill hill(Rut way, Function<BlockPos, BlockState> ground) {
        double yaw = way.yaw(way.landing(0));
        Direction head = Direction.getNearest(Math.sin(yaw), 0, Math.cos(yaw));
        if (Math.abs(head.getStepX() - Math.sin(yaw)) > 0.02 || Math.abs(head.getStepZ() - Math.cos(yaw)) > 0.02) throw new IllegalArgumentException("Its bed lies askew: " + Math.toDegrees(yaw));
        return new Hill(BlockPos.containing(way.at(way.landing(0)).add(0, 0.01, 0)).below(Hill.SUNK), head, ground);
    }

    /**
     * Lays one under its hill at the first stop. One there already, of the same owner, goes first.
     *
     * @param way    how high the sand is along its way. Starts at its bed: in the middle of a block, at a whole height, and going straight south, east, north or west
     * @param ground the world as it is without the turtle, also below the sand: what is put back wherever it lay
     */
    public static Turtle sleep(ServerLevel level, Rut way, String owner, Function<BlockPos, BlockState> ground, Keeper keeper) {
        Turtle made = make(level, way, owner, ground, keeper);
        made.hill.build(level);
        made.over(level, (x, z) -> Hill.surface(Mth.floor(x + 0.5), Mth.floor(z + 0.5)));
        return made;
    }

    private static Turtle make(ServerLevel level, Rut way, String owner, Function<BlockPos, BlockState> ground, Keeper keeper) {
        Turtle old = of(level, owner);
        if (old != null) old.remove(level);
        PhysicsRegistry.remove(level, owner);
        Turtle made = new Turtle(level, way, owner, ground, keeper);
        ALL.add(made);
        return made;
    }

    /** Nobody is buried under what has just come here: they stand on top of it. */
    private void over(ServerLevel level, java.util.function.DoubleBinaryOperator surface) {
        for (ServerPlayer player : level.players()) {
            Vec3 off = own(player.position().subtract(at));
            double high = player.isSpectator() ? 0 : surface.applyAsDouble(off.x, off.z);
            if (high > 0 && off.y < high && off.y > -Hill.SUNK) put(player, new Vec3(player.getX(), at.y + high, player.getZ()));
        }
    }

    /** The same for a hill that is part of a level and stands there already ({@link #hill(Rut, Function, BiConsumer)}). */
    public static Turtle inHill(ServerLevel level, Rut way, String owner, Function<BlockPos, BlockState> ground, Keeper keeper) {
        return make(level, way, owner, ground, keeper);
    }

    /**
     * One that has been awake for a while: it lies on the sand at its bed, its hill is gone, and it sets off after a rest. The ground
     * round its bed has to be loaded. Tells {@link Keeper#up} at once.
     */
    public static Turtle awake(ServerLevel level, Rut way, String owner, Function<BlockPos, BlockState> ground, Keeper keeper) {
        Turtle made = make(level, way, owner, ground, keeper);
        made.hill.clear(level);
        made.at = made.at.add(0, Hill.SUNK, 0);
        made.phase = Phase.CRAWLS;
        made.risen = made.loose = 1;
        made.over(level, TurtleShape::high);
        for (Map<BlockPos, BlockState> part : made.parts(Hill.SUNK)) part.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        made.loosen(level, Hill.SUNK);
        return made;
    }

    /** Lays the hill into something that isn't a world yet, block by block. @return where its sign is, which has nothing on it so far */
    public static BlockPos hill(Rut way, Function<BlockPos, BlockState> ground, BiConsumer<BlockPos, BlockState> set) {
        Hill hill = hill(way, ground);
        hill.lay(set);
        return hill.sign();
    }

    /** Every place at its bed that changes while it is there: whoever has to put a level back must know them. */
    public static Set<BlockPos> places(Rut way, Function<BlockPos, BlockState> ground) {
        return hill(way, ground).places();
    }

    /** Keeps the ground round the bed of a turtle loaded for the next two seconds. @return whether all of it is there */
    public static boolean load(ServerLevel level, Rut way) {
        BlockPos bed = BlockPos.containing(way.at(way.landing(0)));
        ChunkPos chunk = new ChunkPos(bed);
        level.getChunkSource().addRegionTicket(UNDER_WAY, chunk, 4, chunk);
        for (int x = -32; x <= 32; x += 16) for (int z = -32; z <= 32; z += 16) if (!level.isPositionEntityTicking(bed.offset(x, 0, z))) return false;
        return true;
    }

    /** Its shell with all that is on it, and its flippers, as they lie. */
    private List<Map<BlockPos, BlockState>> parts(int up) {
        List<Map<BlockPos, BlockState>> out = new ArrayList<>();
        out.add(hill.turtle(TurtleShape.BODY, up));
        for (TurtleShape.Flipper flipper : TurtleShape.FLIPPERS) out.add(hill.turtle(flipper.blocks(), up));
        return out;
    }

    /** From its own coordinates, z+ its head, to the grid its blocks lie in, and back. */
    private Vec3 grid(Vec3 own) {
        return turn(own, hill.turn());
    }

    private Vec3 own(Vec3 grid) {
        return turn(grid, switch (hill.turn()) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> hill.turn();
        });
    }

    private static Vec3 turn(Vec3 v, Rotation by) {
        return switch (by) {
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
            default -> v;
        };
    }

    /** What its bodies are called, so that ones an unloaded chunk brings back can be told apart. */
    public static String name(String owner) {
        return "kc_turtle_" + owner;
    }

    public static @Nullable Turtle of(ServerLevel level, String owner) {
        for (Turtle turtle : ALL) if (turtle.level == level.dimension() && turtle.owner.equals(owner)) return turtle;
        return null;
    }

    /** Forgets it, for when the ground it lay in is made anew. Its bodies have to be gone. */
    public static void forget(ServerLevel level, String owner) {
        ALL.remove(of(level, owner));
    }

    static void clear() {
        ALL.clear();
    }

    /** Takes it away, and the world is as if it had never been there. Whoever was on it stands on the ground. */
    public void remove(ServerLevel level) {
        List<ServerPlayer> riders = riders(level);
        PhysicsRegistry.remove(level, owner);
        hill.clear(level);
        ALL.remove(this);
        for (ServerPlayer rider : riders) {
            BlockPos column = rider.blockPosition();
            put(rider, new Vec3(rider.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()), rider.getZ()));
        }
    }

    // ---- Asking

    public boolean sleeps() {
        return phase == Phase.SLEEPS;
    }

    /** It has risen and is on its way, or lies at a stop. */
    public boolean crawls() {
        return phase == Phase.CRAWLS;
    }

    public Crawl crawl() {
        return crawl;
    }

    /** Its shell, or null while it is a hill. */
    public @Nullable UUID body() {
        return body;
    }

    /** Where its chest is, in the grid of its shell, or null while it is a hill. */
    public @Nullable BlockPos chest() {
        return chest;
    }

    /** Where it lies under its hill: the middle of its belly. */
    public Vec3 bed() {
        return Vec3.atBottomCenterOf(hill.belly());
    }

    /** The top of its hill, on the cross. */
    public Vec3 cross() {
        return cross(hill);
    }

    private static Vec3 cross(Hill hill) {
        BlockPos chest = TurtleShape.CHEST;
        return Vec3.atBottomCenterOf(hill.place(new BlockPos(chest.getX(), Hill.surface(chest.getX(), chest.getZ()), chest.getZ())));
    }

    /** The same before there is a turtle. */
    public static Vec3 cross(Rut way) {
        return cross(hill(way, at -> Blocks.AIR.defaultBlockState()));
    }

    /** Which way its chest opens, in the grid of its shell. */
    public Direction chestLooks() {
        return chestLooks(hill);
    }

    private static Direction chestLooks(Hill hill) {
        return hill.turn().rotate(TurtleShape.CHEST_LOOKS);
    }

    public static Direction chestLooks(Rut way) {
        return chestLooks(hill(way, at -> Blocks.AIR.defaultBlockState()));
    }

    /** Where a point of it is in the world now, counted from the middle of its belly. */
    public @Nullable Vec3 point(ServerLevel level, Vec3 from) {
        return body == null || !SableBridge.exists(level, body) ? null : SableBridge.toWorld(level, own.add(grid(from)));
    }

    /** A point of the world counted from the middle of its belly, as it lies now: z+ its head, y up. Null while it is a hill. */
    public @Nullable Vec3 on(ServerLevel level, Vec3 point) {
        Vec3 in = body == null ? null : SableBridge.toBody(level, body, point);
        return in == null ? null : own(in.subtract(own));
    }

    /** Everyone on its shell, or in the air just over it. */
    public List<ServerPlayer> riders(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            Vec3 off = player.isSpectator() || !player.isAlive() ? null : on(level, player.position());
            int high = off == null ? 0 : TurtleShape.high(off.x, off.z);
            if (high > 0 && off.y > high - 0.9 && off.y < high + 5) out.add(player);
        }
        return out;
    }

    /** The places round its bed that are not as they are without it. For tests. */
    public List<String> litter(ServerLevel level) {
        return hill.left(level);
    }

    /** Where feet go on its hill, counted from its belly. For tests. */
    public static int dune(int x, int z) {
        return Hill.surface(x, z);
    }

    // ---- The land it needs

    /** How high the sand may be in each column it passes over, with its shell, its flippers and its head. */
    public static Map<Long, Double> floor(Rut way) {
        Map<Long, Double> out = new HashMap<>(way.floor(12.5, 10.5, 0, 0));
        way.floor(9.5, 15, 0, 0).forEach((column, y) -> out.merge(column, y, Math::min));
        way.floor(19.5, 3.5, 0, 0).forEach((column, y) -> out.merge(column, y, Math::min));
        return out;
    }

    /** Blocks it would run into, at most a dozen for each part of it. For tests: a way that is clear gives none. */
    public static List<String> inTheWay(BlockGetter level, Rut way) {
        // The lowest a Rut looks is 1.05 under its line.
        Rut over = way.moved(new Vec3(0, 1.15, 0));
        List<String> out = new ArrayList<>(over.inTheWay(level, 11.5, 9, 9));
        out.addAll(over.inTheWay(level, 9, 14, 1));
        out.addAll(over.inTheWay(level, 18.5, 2.5, 4));
        return out;
    }

    /**
     * Blocks its shell, head, tail or chest would touch between two places of its way, at its highest and lowest, leaning either way
     * and nosing up and down: for something that is meant to stand close beside it. At most a dozen. Flippers stay near the sand and
     * aren't asked. For tests.
     */
    public static List<String> brushes(BlockGetter level, Rut way, double from, double to) {
        List<String> out = new ArrayList<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (double s = from; s <= to; s += 0.5) {
            for (double lift : new double[] {TurtleTuning.LIES, TurtleTuning.CRAWLS + TurtleTuning.HOPS}) {
                for (int pitch = -1; pitch <= 1; pitch += 2) for (int roll = -1; roll <= 1; roll += 2) {
                    Quaterniond turned = new Quaterniond().rotateY(way.yaw(s)).rotateX(-(Math.atan(way.slope(s)) + pitch * Math.toRadians(TurtleTuning.PITCH))).rotateZ(roll * Math.toRadians(TurtleTuning.ROLL));
                    Vec3 at = way.at(s).add(0, lift, 0);
                    for (BlockPos cell : TurtleShape.BODY.keySet()) {
                        for (int i = 0; i < 27; i++) {
                            Vector3d p = turned.transform(new Vector3d(cell.getX() + (i % 3 - 1) * 0.49, cell.getY() + 0.5 + (i / 3 % 3 - 1) * 0.49, cell.getZ() + (i / 9 - 1) * 0.49));
                            Vec3 point = at.add(p.x, p.y, p.z);
                            // What it lies on is not in its way.
                            if (point.y < way.at(s).y + 1.5) continue;
                            BlockPos pos = BlockPos.containing(point);
                            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
                            if (shape.isEmpty() || !seen.add(pos)) continue;
                            if (point.y >= pos.getY() + shape.min(Direction.Axis.Y) && point.y <= pos.getY() + shape.max(Direction.Axis.Y)) {
                                out.add(pos.toShortString() + " " + level.getBlockState(pos).getBlock().getDescriptionId() + " at " + Math.round(s));
                                if (out.size() >= 12) return out;
                            } else {
                                seen.remove(pos);
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    // ---- Waking

    /** The sand runs off and it gets up. Nothing happens if it is awake. */
    public void wake(ServerLevel level) {
        if (phase != Phase.SLEEPS) return;
        phase = Phase.POURS;
        ticks = 0;
        play(level, cross(), SoundEvents.TURTLE_AMBIENT_LAND, 3, 0.5f);
        play(level, cross(), SoundEvents.SAND_BREAK, 2, 0.5f);
    }

    /** Its blocks leave the world and become bodies, in the same place. */
    private void loosen(ServerLevel level, int up) {
        List<Map<BlockPos, BlockState>> parts = parts(up);
        body = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, List.copyOf(parts.getFirst().keySet()), hill.belly().above(up), name(owner)));
        if (body == null) return;
        bodies.add(body);
        own = SableBridge.toBody(level, body, at);
        chest = BlockPos.containing(own.add(grid(Vec3.atLowerCornerOf(TurtleShape.CHEST))).add(0, 0.5, 0));
        KinematicMover.start(level, body, new Shell(at));
        for (int i = 0; i < TurtleShape.FLIPPERS.size(); i++) {
            TurtleShape.Flipper flipper = TurtleShape.FLIPPERS.get(i);
            BlockPos shoulder = hill.place(BlockPos.containing(flipper.shoulder())).above(up);
            UUID id = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, List.copyOf(parts.get(i + 1).keySet()), shoulder, name(owner)));
            if (id == null) continue;
            bodies.add(id);
            Vec3 start = at.add(grid(flipper.shoulder()));
            KinematicMover.start(level, id, new Paddle(flipper, start, SableBridge.toBody(level, id, start)));
        }
        keeper.up(this);
    }

    // ---- KinematicMover.Path: called before every physics substep, the shell first

    private void step(double dt) {
        if (phase == Phase.RISES) risen = Math.min(1, risen + dt / TurtleTuning.RISE);
        if (phase == Phase.CRAWLS) {
            crawl.step(dt);
            loose = Math.min(1, loose + dt);
        }
        double s = crawl.along(), ease = 0.5 - 0.5 * Math.cos(Math.PI * risen);
        at = way.at(s).add(0, phase == Phase.CRAWLS ? crawl.lift() : Mth.lerp(ease, -Hill.SUNK, TurtleTuning.LIES), 0);
        turned.identity().rotateY(way.yaw(s)).rotateX(-crawl.pitch()).rotateZ(crawl.roll());
    }

    /** A body that is turned any way at all, as the mover wants to be told. */
    private abstract static class Turned implements KinematicMover.Path {
        private final Vec3 start, own;
        private double before;
        private Vector3d angles = new Vector3d();
        private Vec3 offset = Vec3.ZERO;

        Turned(Vec3 start, Vec3 own) {
            this.start = start;
            this.own = own;
        }

        abstract void step(double dt);

        abstract Vec3 at();

        abstract Quaterniond turned();

        @Override
        public Vec3 offset(double seconds) {
            if (seconds > before) {
                step(Math.min(0.1, seconds - before));
                before = seconds;
                offset = at().subtract(start);
                angles = turned().getEulerAnglesYXZ(new Vector3d());
            }
            return offset;
        }

        @Override
        public double yaw(double seconds) {
            return angles.y;
        }

        @Override
        public double pitch(double seconds) {
            return -angles.x;
        }

        @Override
        public double roll(double seconds) {
            return angles.z;
        }

        @Override
        public Vec3 own() {
            return own;
        }

        @Override
        public double topSpeed() {
            return TurtleTuning.PEAK * 1.5;
        }

        @Override
        public double topSpin() {
            return 3;
        }
    }

    private final class Shell extends Turned {
        Shell(Vec3 start) {
            super(start, own);
        }

        @Override
        void step(double dt) {
            Turtle.this.step(dt);
        }

        @Override
        Vec3 at() {
            return at;
        }

        @Override
        Quaterniond turned() {
            return new Quaterniond(turned).rotateY(-lies);
        }
    }

    /** A flipper on its shoulder: it lies back, reaches forward and pulls through. */
    private final class Paddle extends Turned {
        private final TurtleShape.Flipper flipper;

        Paddle(TurtleShape.Flipper flipper, Vec3 start, Vec3 own) {
            super(start, own);
            this.flipper = flipper;
        }

        @Override
        void step(double dt) {}

        @Override
        Vec3 at() {
            Vec3 shoulder = flipper.shoulder();
            Vector3d off = turned.transform(new Vector3d(shoulder.x, shoulder.y + crawl.reach() * TurtleTuning.LIFT, shoulder.z));
            return at.add(off.x, off.y, off.z);
        }

        @Override
        Quaterniond turned() {
            double back = TurtleTuning.BACK + (flipper.front() ? TurtleTuning.SWEEP : TurtleTuning.SWEEP_HIND) * crawl.stroke();
            return new Quaterniond(turned).rotateY(flipper.side() * loose * Math.toRadians(back)).rotateZ(flipper.side() * crawl.reach() * Math.toRadians(3)).rotateY(-lies);
        }
    }

    // ---- Once a tick

    static void tick(ServerLevel level) {
        for (Turtle turtle : List.copyOf(ALL)) if (turtle.level == level.dimension()) turtle.live(level);
    }

    private void live(ServerLevel level) {
        if (phase == Phase.SLEEPS) return;
        ticks++;
        // Something took it away, such as a chunk that went to sleep. Whoever keeps it lays it down again.
        if (phase != Phase.POURS && (body == null || bodies.stream().anyMatch(id -> !SableBridge.exists(level, id)))) {
            remove(level);
            return;
        }
        Vec3 here = phase == Phase.POURS ? cross() : point(level, new Vec3(0, 1, 0));
        if (ticks % 10 == 0) {
            ChunkPos chunk = new ChunkPos(BlockPos.containing(here));
            level.getChunkSource().addRegionTicket(UNDER_WAY, chunk, 4, chunk);
        }
        alone = level.players().stream().anyMatch(p -> p.position().closerThan(here, TurtleTuning.ALONE)) ? 0 : alone + 1;
        if (alone > TurtleTuning.ALONE_FOR * 20) {
            alone = 0;
            keeper.alone(this);
            return;
        }
        switch (phase) {
            case POURS -> pours(level);
            case RISES -> rises(level, here);
            case CRAWLS -> crawls(level, here);
            default -> {}
        }
        if (phase == Phase.RISES || phase == Phase.CRAWLS) people(level);
    }

    private void pours(ServerLevel level) {
        double done = ticks / (TurtleTuning.POUR * 20);
        hill.pour(level, Math.max(0, 1 - done));
        if (ticks % 4 == 0) play(level, cross(), SoundEvents.SAND_FALL, 2, 0.6f + 0.3f * (float) done);
        if (ticks % 15 == 0) play(level, cross(), SoundEvents.SAND_BREAK, 2, 0.5f);
        if (done < 1) return;
        phase = Phase.RISES;
        ticks = 0;
        loosen(level, 0);
        play(level, bed(), SoundEvents.TURTLE_AMBIENT_LAND, 3, 0.4f);
        play(level, bed(), SoundEvents.RAVAGER_STUNNED, 1.5f, 0.5f);
    }

    private void rises(ServerLevel level, Vec3 here) {
        double up = here.y - 1 - bed().y;
        // The ground closes under it as soon as there is room.
        for (int y = 0; y < Hill.SUNK; y++) if (up > y + 1.05) hill.fill(level, y);
        if (ticks % 3 == 0) {
            play(level, here, SoundEvents.SAND_STEP, 2, 0.5f);
            for (int i = 0; i < 12; i++) {
                double turn = level.random.nextDouble() * Math.PI * 2;
                dust(level, bed().add(grid(new Vec3(Math.cos(turn) * 9, Hill.SUNK + 0.2, Math.sin(turn) * 12))), 8, 0.5);
            }
        }
        if (risen < 1) return;
        // Once it hangs over the last of it.
        for (int y = 0; y < Hill.SUNK; y++) hill.fill(level, y);
        phase = Phase.CRAWLS;
        ticks = 0;
    }

    private void crawls(ServerLevel level, Vec3 here) {
        if (crawl.heaves() == heaves) return;
        heaves = crawl.heaves();
        play(level, here, SoundEvents.SAND_BREAK, 1.8f, 0.5f);
        play(level, here, SoundEvents.RAVAGER_STEP, 0.8f, 0.5f);
        if (heaves % 5 == 0) play(level, here, SoundEvents.TURTLE_AMBIENT_LAND, 2, 0.45f);
        for (int side : new int[] {-1, 1}) {
            dust(level, point(level, new Vec3(11 * side, 0, 5)), 40, 1.2);
            dust(level, point(level, new Vec3(7 * side, 0, -9)), 20, 0.8);
        }
    }

    private static void dust(ServerLevel level, @Nullable Vec3 where, int count, double wide) {
        if (where != null) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), where.x, where.y, where.z, count, wide, 0.15, wide, 0.15);
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Whoever is in its way is thrown aside, and whoever has got under or into it all the same stands on top of it: never run over, never stuck. */
    private void people(ServerLevel level) {
        double ahead = phase == Phase.CRAWLS && crawl.speed() > 2 ? 1 + crawl.speed() * TurtleTuning.LOOKS : -1;
        Set<UUID> mine = Set.copyOf(bodies);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            Vec3 off = on(level, player.position());
            if (off == null || off.horizontalDistanceSqr() > 30 * 30 || off.y > 8 || off.y < -4) continue;
            int high = TurtleShape.high(off.x, off.z);
            if (high > 0 && off.y < high - 0.9) {
                put(player, point(level, new Vec3(off.x, high + 0.1, off.z)));
                continue;
            }
            UUID under = SableBridge.bodyUnder(player);
            if (ahead < 0 || off.y > 2.5 || under != null && mine.contains(under) || !comes(off, ahead)) continue;
            long now = level.getGameTime();
            if (now - thrown.getOrDefault(player.getUUID(), -100L) < THROWN) continue;
            thrown.put(player.getUUID(), now);
            Vec3 side = SableBridge.direction(level, body, grid(new Vec3(off.x < 0 ? -1 : 1, 0, 0)));
            player.setDeltaMovement(side.x * TurtleTuning.ASIDE, TurtleTuning.ASIDE_UP, side.z * TurtleTuning.ASIDE);
            player.hurtMarked = true;
        }
    }

    /** Whether a part of it gets here within so many blocks of its way. */
    private static boolean comes(Vec3 off, double ahead) {
        for (double way = 0; way <= ahead; way += 0.5) {
            double z = off.z - way;
            if (TurtleShape.high(off.x, z) > 0 || Math.abs(off.x) < 14.5 && z > 2 && z < 8.5) return true;
        }
        return false;
    }

    private static void put(ServerPlayer player, Vec3 at) {
        player.teleportTo(at.x, at.y, at.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    // ---- Bells

    /** A bell in the world that calls it to a stop. */
    public void bell(BlockPos pos, int stop) {
        bells.put(pos.immutable(), stop);
    }

    static void rung(ServerLevel level, ServerPlayer player, BlockPos pos) {
        for (Turtle turtle : ALL) {
            Integer stop = turtle.level == level.dimension() ? turtle.bells.get(pos) : null;
            if (stop == null) continue;
            String says = turtle.phase != Phase.CRAWLS ? turtle.sleeps() ? "asleep" : "wakes" : switch (turtle.crawl.call(stop)) {
                case HERE -> "here";
                case COMES -> "comes";
                case BUSY -> "busy";
                case STAYS -> "home";
            };
            player.displayClientMessage(Component.translatable("killclaude.turtle." + says), true);
            return;
        }
    }
}
