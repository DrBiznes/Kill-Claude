package com.killclaude.physics.yacht;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A sand yacht: five blocks wide, nine long, a mast with a sail and a winch to set it. {@link #launch} puts one on its
 * {@link Rut}. Nobody can lose it: with no one aboard it goes on to its home landing by itself, and a bell calls it.
 */
public final class Yacht implements KinematicMover.Path {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double MASS = 40;
    private static final int HALF_WIDE = 2, HALF_LONG = 4, MAST_Z = -2, YARD = 8;
    /** Rows of cloth under the yard for each step of the sail. The lowest leaves room for heads and a jump. */
    private static final int[] ROWS = {0, 1, 2, 4};
    /** Ticks without a crew before it goes home: out on the way, and lying at another landing. */
    private static final int LEFT = 100, WAITS = 600;

    /** Keeps the ground round a yacht awake, so that a bell far off can call it: a platform whose body sleeps is dropped from its path. */
    private static final TicketType<ChunkPos> UNDER_WAY = TicketType.create("kc_yacht", Comparator.comparingLong(ChunkPos::toLong), 40);

    private static final Map<UUID, Yacht> ALL = new HashMap<>();

    private final ResourceKey<Level> level;
    private final UUID id;
    private final Rut rut;
    private final Sailing sailing;
    private final Vec3 start, own;
    private final BlockPos winch, yard;
    private final Map<BlockPos, Integer> bells = new HashMap<>();
    /** Still in the sand. */
    private final List<Buried> buried = new ArrayList<>();
    private final Tow tow;
    private final String owner;
    private @Nullable Digs digs;
    private @Nullable UUID helm;
    private int home;
    private int shown, empty;
    private boolean gusting;
    private long clicked = -100;

    private Yacht(ServerLevel level, UUID id, Rut rut, Vec3 start, String owner) {
        this.owner = owner;
        tow = new Tow(id, () -> stern(level));
        this.level = level.dimension();
        this.id = id;
        this.rut = rut;
        this.start = start;
        sailing = new Sailing(rut);
        // Still lying where it was built, so the world's points are the body's.
        own = SableBridge.toBody(level, id, start);
        winch = BlockPos.containing(own.add(1, 0.5, MAST_Z));
        yard = BlockPos.containing(own.add(0, YARD + 0.5, MAST_Z));
    }

    /**
     * Builds a yacht at the first landing of its rut and puts it on the way.
     *
     * @param rut starts in the middle of a block, at a whole height, going south (z+)
     * @return the yacht, or null if Sable built nothing
     */
    public static @Nullable Yacht launch(ServerLevel level, Rut rut, String owner) {
        return launch(level, rut, owner, 0);
    }

    /** @param home the landing where it lies when nobody needs it, and from the start. Unless that is the first, there has to be air from 20 to 31 blocks over it */
    public static @Nullable Yacht launch(ServerLevel level, Rut rut, String owner, int home) {
        // Built the way its blocks lie, and only then turned the way it goes.
        Vec3 start = home == 0 ? rut.at(rut.landing(0)) : Vec3.atBottomCenterOf(BlockPos.containing(rut.at(rut.landing(home))).above(20));
        BlockPos deck = BlockPos.containing(start.x, start.y - 0.5, start.z);
        blocks(level, deck);
        UUID id = SableBridge.assemble(level, deck.offset(-HALF_WIDE, 0, -HALF_LONG), deck.offset(HALF_WIDE, 1 + YARD, HALF_LONG), deck, name(owner));
        if (id == null) return null;
        SableBridge.setMass(level, id, MASS);
        PhysicsRegistry.track(level, owner, id);
        Yacht made = new Yacht(level, id, rut, start, owner);
        ALL.put(id, made);
        KinematicMover.start(level, id, made);
        if (home != 0) {
            made.home = home;
            made.sailing.moor(home);
            SableBridge.place(level, id, made.own, rut.at(made.sailing.s), rut.yaw(made.sailing.s));
        }
        return made;
    }

    /** What the body is called, so that one an unloaded chunk brings back can be told apart. */
    public static String name(String owner) {
        return "kc_yacht_" + owner;
    }

    private static void blocks(ServerLevel level, BlockPos deck) {
        BlockState wood = Blocks.ACACIA_PLANKS.defaultBlockState(), dark = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), rail = Blocks.DARK_OAK_FENCE.defaultBlockState();
        for (int x = -HALF_WIDE; x <= HALF_WIDE; x++) {
            for (int z = -HALF_LONG; z <= HALF_LONG; z++) {
                boolean side = Math.abs(x) == HALF_WIDE, end = Math.abs(z) == HALF_LONG;
                level.setBlock(deck.offset(x, 0, z), side ? dark.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.Z) : wood, FLAGS);
                // Open in the middle of either side.
                if (end || side && Math.abs(z) > 1) level.setBlock(deck.offset(x, 1, z), rail, Block.UPDATE_CLIENTS);
            }
            level.setBlock(deck.offset(x, 1 + YARD, MAST_Z), dark.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.X), FLAGS);
        }
        for (int y = 1; y <= YARD; y++) level.setBlock(deck.offset(0, y, MAST_Z), dark, FLAGS);
        level.setBlock(deck.offset(1, 1, MAST_Z), Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), FLAGS);
    }

    /** A bell in the world that calls the yacht to a landing while nobody sails it. */
    public void bell(BlockPos pos, int landing) {
        bells.put(pos.immutable(), landing);
    }

    /** What happens to the crates along the way, told to whoever made the yacht. */
    public interface Digs {
        /** It is out of the sand: its flag comes down. */
        void hooked(Buried what);

        /** It has been brought to a landing and broke open there, at a place in the world. */
        void home(Buried what, Vec3 at);
    }

    /** Crates to fetch. Their blocks stand in the world already ({@link Buried#crate}). */
    public void buried(List<Buried> what, Digs digs) {
        buried.addAll(what);
        this.digs = digs;
    }

    /** Ids of the crates on the rope, the nearest first. */
    public List<String> towed() {
        return tow.train().stream().map(crate -> crate.what().id()).toList();
    }

    /** Where they are now. */
    public List<Vec3> towedAt(ServerLevel level) {
        return tow.train().stream().map(crate -> SableBridge.position(level, crate.body())).filter(java.util.Objects::nonNull).toList();
    }

    private void dig(ServerLevel level, List<ServerPlayer> crew) {
        ServerPlayer at = helm == null ? null : level.getServer().getPlayerList().getPlayer(helm);
        tow.tick(level, at);
        if (digs == null) return;
        for (Buried what : List.copyOf(buried)) {
            // Beside it in this tick, with somebody aboard.
            if (crew.isEmpty() || rut.ahead(what.along(), sailing.s) > Math.max(0.5, sailing.speed() / 20 * 1.5)) continue;
            if (sailing.speed() < what.speed()) {
                say(crew, Component.translatable("killclaude.yacht.slow", Component.translatable("killclaude.yacht.sail." + what.sail())));
                continue;
            }
            if (!tow.hook(level, rut, what, owner)) continue;
            buried.remove(what);
            digs.hooked(what);
            say(crew, Component.translatable("killclaude.yacht.hooked"));
        }
        if (tow.train().isEmpty()) return;
        for (int i = 0; i < rut.landings.length; i++) {
            if (!sailing.liesAt(i)) continue;
            // They slide up to the stern first.
            if (++lying < 30) return;
            for (Tow.Found found : tow.open(level)) digs.home(found.what(), found.at());
            break;
        }
        lying = 0;
    }

    private int lying;

    private static void say(List<ServerPlayer> crew, Component what) {
        for (ServerPlayer mate : crew) mate.displayClientMessage(what, true);
    }

    /** Where the rope is tied on. */
    private Vec3 stern(ServerLevel level) {
        return SableBridge.toWorld(level, own.add(0, 0.4, -HALF_LONG - 0.5));
    }

    static void physics(ServerLevel level, double dt) {
        for (Yacht yacht : ALL.values()) {
            if (yacht.level != level.dimension() || yacht.tow.train().isEmpty()) continue;
            Vec3 stern = yacht.stern(level), speed = SableBridge.velocityAt(level, yacht.id, stern);
            if (speed != null) yacht.tow.pull(level, yacht.rut, stern, speed, yacht.sailing.s, dt);
        }
    }

    public UUID id() {
        return id;
    }

    public Sailing sailing() {
        return sailing;
    }

    /** The winch in the yacht's own grid, for robots. */
    public BlockPos winch() {
        return winch;
    }

    public static @Nullable Yacht of(@Nullable UUID body) {
        return body == null ? null : ALL.get(body);
    }

    /** Where something is on the deck: 0 is the middle, z+ the bow. Null if the yacht is gone. */
    public @Nullable Vec3 onDeck(ServerLevel level, Vec3 point) {
        Vec3 at = SableBridge.toBody(level, id, point);
        return at == null ? null : at.subtract(own);
    }

    static void clear() {
        ALL.clear();
    }

    // ---- KinematicMover.Path: called before every physics substep

    private double before;

    @Override
    public Vec3 offset(double seconds) {
        if (seconds > before) sailing.step(Math.min(0.1, seconds - before));
        before = seconds;
        Vec3 at = rut.at(sailing.s);
        return new Vec3(at.x, sailing.y, at.z).subtract(start);
    }

    @Override
    public double yaw(double seconds) {
        return rut.yaw(sailing.s);
    }

    @Override
    public double pitch(double seconds) {
        return sailing.pitch();
    }

    @Override
    public Vec3 own() {
        return own;
    }

    @Override
    public double topSpeed() {
        return sailing.topSpeed();
    }

    @Override
    public double topSpin() {
        return 2;
    }

    // ---- Once a tick

    static void tick(ServerLevel level) {
        if (ALL.isEmpty()) return;
        ALL.values().removeIf(yacht -> yacht.level == level.dimension() && !SableBridge.exists(level, yacht.id));
        for (Yacht yacht : ALL.values()) if (yacht.level == level.dimension()) yacht.sail(level);
    }

    /** Everyone on the deck, or in the air just over it. */
    public List<ServerPlayer> crew(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            Vec3 at = player.isSpectator() || !player.isAlive() ? null : SableBridge.toBody(level, id, player.position());
            if (at == null) continue;
            Vec3 off = at.subtract(own);
            if (Math.abs(off.x) < HALF_WIDE + 0.7 && Math.abs(off.z) < HALF_LONG + 0.7 && off.y > -0.6 && off.y < 4) out.add(player);
        }
        return out;
    }

    private void sail(ServerLevel level) {
        List<ServerPlayer> crew = crew(level);
        // On its way to someone who rang it doesn't count, so it waits for them there.
        empty = crew.isEmpty() && !sailing.sent() ? empty + 1 : 0;
        boolean lies = false;
        for (int i = 0; i < rut.landings.length; i++) lies |= sailing.liesAt(i);
        if (!sailing.sent() && !sailing.liesAt(home) && empty >= (lies ? WAITS : LEFT)) sailing.send(home);
        if (sailing.sail() != shown) cloth(level);
        Vec3 deck = SableBridge.toWorld(level, own);
        if (level.getGameTime() % 10 == 0) {
            ChunkPos chunk = new ChunkPos(BlockPos.containing(deck));
            level.getChunkSource().addRegionTicket(UNDER_WAY, chunk, 4, chunk);
        }
        effects(level, deck);
        aside(level, crew, deck);
        dig(level, crew);
    }

    /** Lets out or takes in the cloth, in the body's own grid. */
    private void cloth(ServerLevel level) {
        shown = sailing.sail();
        for (int row = 1; row <= ROWS[Sailing.FULL]; row++) {
            for (int x = -HALF_WIDE; x <= HALF_WIDE; x++) {
                BlockPos pos = yard.offset(x, -row, 1);
                level.setBlock(pos, row > ROWS[shown] ? Blocks.AIR.defaultBlockState() : (row % 2 == 1 ? Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL).defaultBlockState(), FLAGS);
            }
        }
    }

    private void effects(ServerLevel level, Vec3 deck) {
        double speed = sailing.speed(), thump = sailing.landed();
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        Vec3 back = SableBridge.direction(level, id, new Vec3(0, 0, -1));
        if (thump > 2.5) {
            play(level, deck, SoundEvents.SAND_FALL, 1.5f, 0.6f);
            play(level, deck, SoundEvents.WOOD_FALL, 1.2f, 0.6f);
            level.sendParticles(sand, deck.x, deck.y - 0.9, deck.z, 60, 2.4, 0.1, 2.4, 0.2);
        }
        if (speed > 3 && !sailing.flies()) {
            Vec3 at = deck.add(back.scale(HALF_LONG + 0.5));
            level.sendParticles(sand, at.x, at.y - 0.9, at.z, (int) (speed / 3), 1.6, 0.1, 0.4, 0.1);
            if (level.getGameTime() % 6 == 0) play(level, deck, SoundEvents.SAND_STEP, (float) Math.min(1, speed / 12), 0.7f);
        }
        boolean gust = sailing.gust() && sailing.sail() > 0;
        if (gust && !gusting) play(level, deck, SoundEvents.ELYTRA_FLYING, 0.35f, 1.6f);
        if (gust) {
            Vec3 at = deck.add(back.scale(6)).add(0, 3, 0), way = back.scale(-1);
            for (int i = 0; i < 3; i++) {
                level.sendParticles(ParticleTypes.CLOUD, at.x + level.random.nextGaussian() * 2, at.y + level.random.nextGaussian(), at.z + level.random.nextGaussian() * 2, 0, way.x, 0.02, way.z, 1.2);
            }
        }
        gusting = gust;
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Whoever stands in the rut is thrown clear of the bow, never run over. */
    private void aside(ServerLevel level, List<ServerPlayer> crew, Vec3 deck) {
        if (sailing.speed() < 2) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || crew.contains(player) || player.position().distanceToSqr(deck) > 100) continue;
            Vec3 at = SableBridge.toBody(level, id, player.position());
            Vec3 off = at == null ? Vec3.ZERO : at.subtract(own);
            if (Math.abs(off.x) > HALF_WIDE + 0.6 || off.z < HALF_LONG || off.z > HALF_LONG + 1 + sailing.speed() * 0.15 || off.y > 1 || off.y < -3) continue;
            Vec3 side = SableBridge.direction(level, id, new Vec3(off.x < 0 ? -1 : 1, 0, 0));
            player.setDeltaMovement(side.x * 0.9, 0.55, side.z * 0.9);
            player.hurtMarked = true;
        }
    }

    /** @return true if the block belongs to a yacht or calls one */
    static boolean use(ServerLevel level, ServerPlayer player, BlockPos pos) {
        for (Yacht yacht : ALL.values()) {
            if (yacht.level != level.dimension()) continue;
            if (pos.equals(yacht.winch)) {
                // A held button clicks again every four ticks. However long it is held, it is one step.
                long now = level.getGameTime(), last = yacht.clicked;
                yacht.clicked = now;
                if (now - last < 7) return true;
                int step = player.isShiftKeyDown() ? yacht.sailing.sail() - 1 : (yacht.sailing.sail() + 1) % (Sailing.FULL + 1);
                yacht.sailing.sail(step);
                yacht.helm = player.getUUID();
                play(level, player.position(), step == 0 ? SoundEvents.WOOL_BREAK : SoundEvents.CHAIN_PLACE, 1, 0.7f + 0.15f * step);
                for (ServerPlayer mate : yacht.crew(level)) mate.displayClientMessage(Component.translatable("killclaude.yacht.sail." + yacht.sailing.sail()), true);
                return true;
            }
            Integer landing = yacht.bells.get(pos);
            if (landing == null) continue;
            boolean here = yacht.sailing.liesAt(landing), sailed = !yacht.crew(level).isEmpty();
            if (!here && !sailed) yacht.sailing.send(landing);
            player.displayClientMessage(Component.translatable(here ? "killclaude.yacht.here" : sailed ? "killclaude.yacht.sailed" : "killclaude.yacht.comes"), true);
            return false;
        }
        return false;
    }
}
