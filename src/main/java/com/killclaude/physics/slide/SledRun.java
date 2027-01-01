package com.killclaude.physics.slide;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Sleds on one chute. They wait at the top, side by side in one row. Who goes over the edge is put back on the ice a little before that place, and
 * a sled that is left lying goes back to the top by itself. Everything loose that stands about on the ice comes back with it.
 */
public final class SledRun {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Keeps the ground round a ridden sled awake. */
    private static final TicketType<ChunkPos> UNDER_WAY = TicketType.create("kc_free_sled", Comparator.comparingLong(ChunkPos::toLong), 40);
    /** So far under the ice counts as fallen, and so far aside of it. */
    private static final double FALLEN = 7, ASIDE = 9;
    /** From the middle of one waiting sled to the next. */
    private static final double ABREAST = 2.2;
    private static final int LEFT_LYING = 200, NO_WAY_ON = 80, BACK_AFTER = 40, STRAYED = 12;

    private static final List<SledRun> ALL = new ArrayList<>();

    /** One sled on its way. */
    private static final class Rider {
        FreeSled sled;
        final double home, side;
        double along, safe, mark;
        /** Ticks since it left the top, or -1; and since anybody sat on it; and since it got anywhere. */
        int time = -1, left, stuck, gone, strayed;
        boolean finished;

        Rider(FreeSled sled, double home, double side) {
            this.sled = sled;
            this.home = home;
            this.side = side;
            along = safe = home;
        }
    }

    private final ServerLevel level;
    public final Chute chute;
    private final String owner;
    private final List<Rider> riders = new ArrayList<>();
    private final List<Vec3> loose;
    private boolean strict;
    /** Told who is down, and after how many ticks. */
    private @Nullable BiConsumer<List<ServerPlayer>, Integer> finish;
    /** Told who went over the edge. */
    private @Nullable BiConsumer<FreeSled, List<ServerPlayer>> fell;

    private SledRun(ServerLevel level, Chute chute, String owner, List<Vec3> loose) {
        this.level = level;
        this.chute = chute;
        this.owner = owner;
        this.loose = List.copyOf(loose);
    }

    /**
     * Puts sleds at the top of a chute that has been built.
     *
     * @param chute in the world
     * @param count how many sleds
     * @param loose where snowballs stand about, on the ice, as {along, to the right, how many blocks up}
     */
    public static SledRun open(ServerLevel level, Chute chute, int count, String owner, List<Vec3> loose) {
        close(level, owner);
        SledRun run = new SledRun(level, chute, owner, loose);
        for (int i = 0; i < count; i++) {
            // In one row: a sled that waits is held where it stands, so one behind another could never leave.
            double home = 5, side = (i - (count - 1) / 2.0) * ABREAST;
            FreeSled made = run.launch(home, side, i);
            if (made != null) run.riders.add(new Rider(made, home, side));
        }
        run.stand();
        ALL.add(run);
        return run;
    }

    /** Built in the air over its place, and set down. */
    private @Nullable FreeSled launch(double home, double side, int nth) {
        return FreeSled.launch(level, BlockPos.containing(at(home, side).add(0, 6 + nth * 3, 0)), at(home, side), chute.yaw(home), owner);
    }

    /** One that went with its chunk, and didn't come back with it, is built again as soon as somebody is at the top. */
    private void missing(Rider r) {
        Vec3 home = at(r.home, r.side);
        boolean near = level.isPositionEntityTicking(BlockPos.containing(home)) && level.players().stream().anyMatch(p -> p.position().distanceTo(home) < 60);
        r.gone = near ? r.gone + 1 : 0;
        if (r.gone < BACK_AFTER) return;
        r.gone = 0;
        FreeSled made = launch(r.home, r.side, riders.indexOf(r));
        if (made == null) return;
        r.sled = made;
        r.along = r.safe = r.home;
        r.time = -1;
        r.left = r.stuck = 0;
        r.finished = false;
    }

    public static void close(ServerLevel level, String owner) {
        ALL.removeIf(run -> run.owner.equals(owner) && run.level == level);
        PhysicsRegistry.remove(level, owner);
    }

    public static @Nullable SledRun of(ServerLevel level, String owner) {
        for (SledRun run : ALL) if (run.owner.equals(owner) && run.level == level) return run;
        return null;
    }

    public SledRun onFinish(BiConsumer<List<ServerPlayer>, Integer> told) {
        finish = told;
        return this;
    }

    public SledRun onFall(BiConsumer<FreeSled, List<ServerPlayer>> told) {
        fell = told;
        return this;
    }

    /**
     * For a slide with ground round it: a sled that leaves the ice is put back, and does not only have to fall a long way. On The
     * Lighthouse one could come off onto the mountain and sit there.
     */
    public SledRun strict() {
        strict = true;
        return this;
    }

    /** Whether a sled so far along is no longer on the chute. The end of it runs out onto the ground, and that is not leaving it. */
    public static boolean offTheIce(ServerLevel level, Chute chute, Vec3 at, double along, int runnersDown) {
        if (along > chute.length() - 14) return false;
        double off = at.subtract(chute.at(along)).dot(chute.right(along)), over = at.y - chute.height(along, off);
        if (Math.abs(off) > chute.half(along) + 1 || over < -3) return true;
        if (runnersDown < 2) return false;
        // Standing on something that is not the ride's ice.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (double down = -0.5; down <= 2; down += 0.5) {
            var block = level.getBlockState(BlockPos.containing(at.x + dx * 0.7, at.y - down, at.z + dz * 0.7)).getBlock();
            if (block instanceof IceBlock) return false;
        }
        return true;
    }

    /** Whoever is on the way down. */
    public List<ServerPlayer> underWay() {
        return riders.stream().filter(r -> r.time >= 0 && !r.finished).flatMap(r -> r.sled.riders().stream()).toList();
    }

    public List<FreeSled> sleds() {
        return riders.stream().map(r -> r.sled).filter(sled -> SableBridge.exists(level, sled.id)).toList();
    }

    /** How far down the chute a sled is. */
    public double along(FreeSled sled) {
        return riders.stream().filter(r -> r.sled == sled).findFirst().map(r -> r.along).orElse(0.0);
    }

    static void clear() {
        ALL.clear();
    }

    static void tick(ServerLevel level) {
        for (SledRun run : List.copyOf(ALL)) if (run.level == level) run.tick();
    }

    /** On the ice, so far along and to the right. */
    private Vec3 at(double s, double w) {
        Vec3 p = chute.at(s).add(chute.right(s).scale(w));
        return new Vec3(p.x, chute.height(s, w), p.z);
    }

    private void stand() {
        PhysicsRegistry.remove(level, owner + "/loose");
        for (Vec3 place : loose) {
            Vec3 on = at(place.x, place.y);
            BlockPos pos = BlockPos.containing(on.x, on.y + 1 + place.z, on.z);
            if (!level.getBlockState(pos).isAir()) continue;
            level.setBlock(pos, (place.z >= 1 ? Blocks.CARVED_PUMPKIN : Blocks.SNOW_BLOCK).defaultBlockState(), FLAGS);
            UUID id = SableBridge.assemble(level, pos, pos, pos, FreeSled.name(owner));
            if (id == null) continue;
            SableBridge.setMass(level, id, 0.3);
            // Things to knock over, not hazards.
            SableBridge.harmless(id, true);
            PhysicsRegistry.track(level, owner + "/loose", id);
        }
    }

    private void tick() {
        for (Rider r : riders) {
            if (SableBridge.exists(level, r.sled.id)) follow(r);
            else missing(r);
        }
    }

    private void follow(Rider r) {
        Vec3 at = r.sled.position(level);
        List<ServerPlayer> crew = r.sled.riders();
        r.along = chute.nearest(at, r.along);
        double off = at.subtract(chute.at(r.along)).dot(chute.right(r.along)), over = at.y - chute.height(r.along, off);
        boolean onIce = r.sled.runnersDown() >= 3 && Math.abs(off) < chute.half(r.along) - 1 && Math.abs(over) < 2;
        // Not where it is going over the edge, and not in front of a gap it has no speed for.
        if (onIce && r.along > r.safe + 4 && chute.kind(r.along) != Chute.Kind.GAP && !gapNear(r.along)) r.safe = r.along;
        if (r.time < 0 && r.along > r.home + 6) {
            r.time = 0;
            r.finished = false;
        }
        if (r.time >= 0) r.time++;
        if (!crew.isEmpty() && level.getGameTime() % 10 == 0) {
            ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
            level.getChunkSource().addRegionTicket(UNDER_WAY, chunk, 4, chunk);
        }
        r.left = crew.isEmpty() ? r.left + 1 : 0;
        if (crew.isEmpty() || r.time < 0 || r.finished || Math.abs(r.along - r.mark) > 1.5) {
            r.stuck = 0;
            r.mark = r.along;
        } else r.stuck++;
        if (!r.finished && r.along > chute.length() - 14 && Math.abs(over) < 3) {
            r.finished = true;
            if (!crew.isEmpty() && finish != null) finish.accept(crew, r.time);
        }
        boolean home = r.time < 0;
        r.strayed = strict && offTheIce(level, chute, at, r.along, r.sled.runnersDown()) ? r.strayed + 1 : 0;
        if (over < -FALLEN || Math.abs(off) > chute.half(r.along) + ASIDE || r.stuck > NO_WAY_ON || r.strayed > STRAYED) {
            if (crew.isEmpty()) back(r);
            else again(r, crew);
        } else if (!home && crew.isEmpty() && r.left > LEFT_LYING && level.players().stream().noneMatch(p -> p.position().distanceToSqr(at) < 9)) {
            back(r);
        }
    }

    private boolean gapNear(double s) {
        for (double on = 0; on < 26; on += 2) if (chute.kind(s + on) == Chute.Kind.GAP) return true;
        return false;
    }

    /** Onto the ice again, a little before the place where it was still all right. */
    private void again(Rider r, List<ServerPlayer> crew) {
        double s = Math.max(r.home, r.safe - 3);
        puff(r.sled.position(level));
        r.sled.set(level, at(s, 0), chute.yaw(s));
        r.along = r.safe = s;
        r.stuck = r.strayed = 0;
        // It is on its way at once: standing before a jump with no speed is no fun.
        SableBridge.addVelocity(level, r.sled.id, chute.ahead(s).scale(7));
        puff(chute.at(s));
        if (fell != null) fell.accept(r.sled, crew);
    }

    private void back(Rider r) {
        if (!SableBridge.exists(level, r.sled.id)) return;
        r.sled.set(level, at(r.home, r.side), chute.yaw(r.home));
        r.along = r.safe = r.home;
        r.time = -1;
        r.left = r.stuck = r.strayed = 0;
        r.finished = false;
        if (riders.stream().allMatch(other -> other.time < 0)) stand();
    }

    /**
     * Brings an empty sled to somebody who has lost theirs.
     *
     * @return where to put them so that they sit down on it, or null if every sled is taken
     */
    public @Nullable Vec3 fetch(double along) {
        for (Rider r : riders) {
            if (!SableBridge.exists(level, r.sled.id) || !r.sled.riders().isEmpty()) continue;
            double s = Math.clamp(along, r.home, chute.length() - 20);
            while (s > r.home && (chute.kind(s) == Chute.Kind.GAP || gapNear(s))) s -= 4;
            r.sled.set(level, at(s, 0), chute.yaw(s));
            r.along = r.safe = s;
            r.time = Math.max(0, r.time);
            r.left = r.stuck = 0;
            r.finished = false;
            puff(chute.at(s));
            return at(s, 0).add(0, 1.2, 0);
        }
        return null;
    }

    /** Every sled to the top, whoever sits on it with it. */
    public void reset() {
        riders.forEach(this::back);
        stand();
    }

    private void puff(Vec3 at) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 1, at.z, 40, 1.2, 0.8, 1.2, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.BLOCKS, 0.7f, 1.4f);
    }
}
