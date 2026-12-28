package com.killclaude.physics.sled;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Rut;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A bob for four, three blocks wide and seven long, with a bell at its nose: ring it and it goes. Whoever stands on one side leans
 * it that way. Nobody can lose it: left alone it goes on to the bottom by itself, and the bells at the stations call it.
 */
public final class Sled implements KinematicMover.Path {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double MASS = 30;
    private static final int HALF_WIDE = 1, HALF_LONG = 3;
    /** Standing this far from the middle is leaning as far as it goes. */
    private static final double LEANS_AT = 0.7;
    /** Ticks at the top before it goes: with a crew that hasn't found the bell, and with nobody. */
    private static final int SITS = 300, WAITS = 600;

    /** Keeps the ground round a sled awake: a platform whose body sleeps is dropped from its path. */
    private static final TicketType<ChunkPos> UNDER_WAY = TicketType.create("kc_sled", Comparator.comparingLong(ChunkPos::toLong), 40);

    private static final Map<UUID, Sled> ALL = new HashMap<>();

    private final ResourceKey<Level> level;
    private final UUID id;
    private final Rut rut;
    private final Sledding sledding;
    private final List<Trough.Gate> gates;
    private final Vec3 start, own;
    private final BlockPos bell;
    private final Map<BlockPos, Integer> stations = new HashMap<>();
    private final Set<Integer> rung = new HashSet<>();
    private int still;
    private double last;
    private long clicked = -100;
    private int bestRide;

    private Sled(ServerLevel level, UUID id, Rut rut, List<Trough.Gate> gates, Vec3 start) {
        this.level = level.dimension();
        this.id = id;
        this.rut = rut;
        this.gates = List.copyOf(gates);
        this.start = start;
        sledding = new Sledding(rut);
        last = sledding.s;
        // Still lying where it was built, so the world's points are the body's.
        own = SableBridge.toBody(level, id, start);
        bell = BlockPos.containing(own.add(0, 0.5, HALF_LONG - 1));
    }

    /**
     * Builds a sled at the bottom station and puts it on the way.
     *
     * @param rut starts in the middle of a block, at a whole height, and has two landings
     * @return the sled, or null if Sable built nothing
     */
    public static @Nullable Sled launch(ServerLevel level, Rut rut, List<Trough.Gate> gates, String owner) {
        Vec3 start = rut.at(rut.landing(Sledding.BOTTOM));
        BlockPos deck = BlockPos.containing(start.x, start.y - 0.5, start.z);
        blocks(level, deck);
        UUID id = SableBridge.assemble(level, deck.offset(-HALF_WIDE, 0, -HALF_LONG), deck.offset(HALF_WIDE, 2, HALF_LONG), deck, name(owner));
        if (id == null) return null;
        SableBridge.setMass(level, id, MASS);
        PhysicsRegistry.track(level, owner, id);
        Sled made = new Sled(level, id, rut, gates, start);
        // Built with its nose to the south. There is no room in the trough to turn round.
        SableBridge.place(level, id, made.own, start, rut.yaw(rut.landing(Sledding.BOTTOM)));
        ALL.put(id, made);
        KinematicMover.start(level, id, made);
        return made;
    }

    /** What the body is called, so that one an unloaded chunk brings back can be told apart. */
    public static String name(String owner) {
        return "kc_sled_" + owner;
    }

    private static void blocks(ServerLevel level, BlockPos deck) {
        for (int z = -HALF_LONG; z <= HALF_LONG; z++) for (int x = -HALF_WIDE; x <= HALF_WIDE; x++) {
            level.setBlock(deck.offset(x, 0, z), (x == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState(), FLAGS);
            // Thin sides, open in the middle to get on. The nose is closed.
            if (x != 0 && Math.abs(z) > 0 && z < HALF_LONG) level.setBlock(deck.offset(x, 1, z), side(x < 0 ? Direction.EAST : Direction.WEST), FLAGS);
            if (z == HALF_LONG) level.setBlock(deck.offset(x, 1, z), (x == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState(), FLAGS);
            if (z == -HALF_LONG && x == 0) level.setBlock(deck.offset(x, 1, z), side(Direction.SOUTH), FLAGS);
        }
        level.setBlock(deck.offset(0, 1, HALF_LONG - 1), Blocks.BELL.defaultBlockState(), FLAGS);
        level.setBlock(deck.offset(0, 2, HALF_LONG), Blocks.LANTERN.defaultBlockState(), FLAGS);
    }

    /** A board on the outer edge of its block, which is the side away from where it faces. */
    private static BlockState side(Direction faces) {
        return Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, faces).setValue(TrapDoorBlock.OPEN, true);
    }

    /** A bell in the world that calls the sled to a station while nobody is on it. */
    public void station(BlockPos pos, int landing) {
        stations.put(pos.immutable(), landing);
    }

    public UUID id() {
        return id;
    }

    public Sledding sledding() {
        return sledding;
    }

    /** The bell on the nose in the sled's own grid, for robots. */
    public BlockPos bell() {
        return bell;
    }

    /** Most gates rung in one ride. */
    public int bestRide() {
        return bestRide;
    }

    public static @Nullable Sled of(@Nullable UUID body) {
        return body == null ? null : ALL.get(body);
    }

    /** Where something is on the sled: 0 is the middle, z+ the nose, x+ the left. Null if the sled is gone. */
    public @Nullable Vec3 onDeck(ServerLevel level, Vec3 point) {
        Vec3 at = SableBridge.toBody(level, id, point);
        return at == null ? null : at.subtract(own);
    }

    /** How far it is from where it should be. More than a block and something holds it. */
    public double off(ServerLevel level) {
        return SableBridge.toWorld(level, own).distanceTo(start.add(offset(before)));
    }

    static void clear() {
        ALL.clear();
    }

    // ---- KinematicMover.Path: called before every physics substep

    private double before;

    @Override
    public Vec3 offset(double seconds) {
        if (seconds > before) sledding.step(Math.min(0.1, seconds - before));
        before = seconds;
        Vec3 at = rut.at(sledding.s).subtract(rut.right(sledding.s).scale(sledding.side));
        return new Vec3(at.x, sledding.height(), at.z).subtract(start);
    }

    @Override
    public double yaw(double seconds) {
        return rut.yaw(sledding.s);
    }

    @Override
    public double pitch(double seconds) {
        return sledding.pitch();
    }

    @Override
    public double roll(double seconds) {
        return sledding.roll();
    }

    @Override
    public Vec3 own() {
        return own;
    }

    @Override
    public double topSpeed() {
        return Sledding.FASTEST * 1.2;
    }

    @Override
    public double topSpin() {
        return 3;
    }

    // ---- Once a tick

    static void tick(ServerLevel level) {
        if (ALL.isEmpty()) return;
        ALL.values().removeIf(sled -> sled.level == level.dimension() && !SableBridge.exists(level, sled.id));
        for (Sled sled : ALL.values()) if (sled.level == level.dimension()) sled.ride(level);
    }

    /** Everyone on it, or in the air just over it. */
    public List<ServerPlayer> crew(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            Vec3 off = player.isSpectator() || !player.isAlive() ? null : onDeck(level, player.position());
            if (off != null && Math.abs(off.x) < HALF_WIDE + 0.8 && Math.abs(off.z) < HALF_LONG + 0.8 && off.y > -0.6 && off.y < 3) out.add(player);
        }
        return out;
    }

    private void ride(ServerLevel level) {
        List<ServerPlayer> crew = crew(level);
        sledding.lean(crew.stream().mapToDouble(p -> onDeck(level, p.position()).x / LEANS_AT).average().orElse(0));
        still = sledding.phase() == Sledding.Phase.TOP ? still + 1 : 0;
        if (still >= (crew.isEmpty() ? WAITS : SITS)) go(level);
        Vec3 deck = SableBridge.toWorld(level, own);
        if (level.getGameTime() % 10 == 0) {
            ChunkPos chunk = new ChunkPos(BlockPos.containing(deck));
            level.getChunkSource().addRegionTicket(UNDER_WAY, chunk, 4, chunk);
        }
        if (sledding.phase() == Sledding.Phase.RIDES) gates(level);
        last = sledding.s;
        effects(level, deck);
        aside(level, crew, deck);
    }

    private void go(ServerLevel level) {
        if (!sledding.lies()) return;
        rung.clear();
        sledding.go();
        play(level, SableBridge.toWorld(level, own), SoundEvents.BELL_BLOCK, 1.5f, 1);
    }

    /** Rings what it has just passed high enough up that side. Each one more rings higher. */
    private void gates(ServerLevel level) {
        double passed = rut.ahead(last, sledding.s);
        for (int i = 0; i < gates.size(); i++) {
            Trough.Gate gate = gates.get(i);
            if (rut.ahead(last, gate.at()) >= passed || (gate.left() ? sledding.side : -sledding.side) < Sledding.AT_GATE || !rung.add(i)) continue;
            Vec3 at = Trough.bell(rut, gate).getCenter();
            boolean all = rung.size() == gates.size();
            bestRide = Math.max(bestRide, rung.size());
            play(level, at, SoundEvents.BELL_BLOCK, 3, 0.9f + 0.25f * rung.size());
            level.sendParticles(all ? ParticleTypes.FIREWORK : ParticleTypes.WAX_ON, at.x, at.y, at.z, all ? 60 : 15, 0.6, 0.6, 0.6, all ? 0.2 : 0.1);
            if (all) play(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3, 1);
        }
    }

    private void effects(ServerLevel level, Vec3 deck) {
        double speed = sledding.speed(), thump = sledding.landed();
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        if (thump > 2.5) {
            play(level, deck, SoundEvents.SNOW_FALL, 1.5f, 0.6f);
            level.sendParticles(snow, deck.x, deck.y - 0.9, deck.z, 50, 1.4, 0.1, 2, 0.2);
        }
        if (speed < 3 || sledding.flies()) return;
        Vec3 at = deck.add(SableBridge.direction(level, id, new Vec3(0, 0, -1)).scale(HALF_LONG + 0.5));
        level.sendParticles(snow, at.x, at.y - 0.9, at.z, (int) (speed / 2), 1, 0.1, 0.3, 0.1);
        if (sledding.phase() == Sledding.Phase.TOWED) {
            if (level.getGameTime() % 12 == 0) play(level, deck, SoundEvents.CHAIN_STEP, 0.6f, 0.7f);
        } else if (level.getGameTime() % 4 == 0) {
            play(level, deck, SoundEvents.SNOW_STEP, (float) Math.min(1, speed / 14), (float) (0.6 + speed / 40));
        }
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Whoever stands in the trough is thrown clear of the nose, never run over. */
    private void aside(ServerLevel level, List<ServerPlayer> crew, Vec3 deck) {
        if (sledding.speed() < 2) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || crew.contains(player) || player.position().distanceToSqr(deck) > 100) continue;
            Vec3 off = onDeck(level, player.position());
            if (off == null || Math.abs(off.x) > HALF_WIDE + 0.9 || off.z < HALF_LONG || off.z > HALF_LONG + 1 + sledding.speed() * 0.15 || off.y > 1 || off.y < -3) continue;
            Vec3 side = SableBridge.direction(level, id, new Vec3(off.x < 0 ? -1 : 1, 0, 0));
            player.setDeltaMovement(side.x * 0.9, 0.75, side.z * 0.9);
            player.hurtMarked = true;
        }
    }

    /** @return true if the click was on a sled's own bell */
    static boolean use(ServerLevel level, BlockPos pos) {
        for (Sled sled : ALL.values()) {
            if (sled.level != level.dimension()) continue;
            if (pos.equals(sled.bell)) {
                // A held button clicks again every four ticks. However long it is held, it is one ring.
                long now = level.getGameTime(), last = sled.clicked;
                sled.clicked = now;
                if (now - last >= 7) sled.go(level);
                return true;
            }
            Integer landing = sled.stations.get(pos);
            if (landing == null) continue;
            Sledding.Phase here = landing == Sledding.BOTTOM ? Sledding.Phase.BOTTOM : Sledding.Phase.TOP;
            if (sled.sledding.lies() && sled.sledding.phase() != here && sled.crew(level).isEmpty()) sled.go(level);
            return false;
        }
        return false;
    }
}
