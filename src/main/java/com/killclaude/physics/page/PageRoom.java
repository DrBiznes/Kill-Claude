package com.killclaude.physics.page;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.page.Puzzle.Spot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;

/**
 * A {@link Puzzle} in the world. A cell is two blocks each way. The paper decides, the bodies only show it: a parcel is held to its cell and
 * slides one cell for one shove, so none ever leans in a corner, and every room can be solved the way it was on paper.
 */
public final class PageRoom {
    /** Blocks along the hinge, and how far out the rim and the wall behind it are. */
    public static final int LENGTH = Puzzle.SIZE * 2, RIM = (int) Turning.OUTER, WALL = RIM + 2;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SLIDE = 8, HIGH = 5, OVER_IT = 4;
    /** Where the doors begin, from the north end. They are two wide and three high. */
    public static final int DOOR_ALONG = 5;
    /** A red ribbon down the middle of every page, so that some red is in reach from wherever you stand. */
    public static final int RIBBON = 8;
    private static final double MASS = 40;

    private static final List<PageRoom> ALL = new ArrayList<>();

    private final class Parcel implements Page.Loose {
        Spot spot;
        Vec3 from;
        int slides;
        boolean flipped;

        Parcel(Spot spot) {
            this.spot = spot;
            this.from = middle(spot);
        }

        @Override
        public @Nullable UUID make(ServerLevel level, BlockPos lowest, String owner) {
            BlockPos high = lowest.offset(1, 1, 1);
            for (BlockPos pos : BlockPos.betweenClosed(lowest, high)) level.setBlock(pos, PageBlocks.PARCEL.get().defaultBlockState(), FLAGS);
            UUID id = SableBridge.assemble(level, lowest, high, lowest, null);
            if (id != null) SableBridge.setMass(level, id, MASS);
            flipped = false;
            return id;
        }

        @Override
        public int wide() {
            return 2;
        }

        @Override
        public int deep() {
            return 2;
        }
    }

    /** What stands round a book that is not in the playground: its door, and who leaves by it. */
    public interface Frame {
        void door(boolean open);

        default void left(ServerPlayer player) {}
    }

    private final ServerLevel level;
    private final BlockPos corner;
    private final @Nullable Frame frame;
    private final Puzzle puzzle;
    private final Page page;
    private final Runnable again;
    private final List<Parcel> parcels = new ArrayList<>();
    private final Set<UUID> out = new HashSet<>();
    private Puzzle.State state;
    private boolean open;
    private int turns, shoves;

    private PageRoom(ServerLevel level, BlockPos corner, Puzzle puzzle, Page page, Runnable again, @Nullable Frame frame) {
        this.frame = frame;
        this.level = level;
        this.corner = corner;
        this.puzzle = puzzle;
        this.page = page;
        this.again = again;
        state = puzzle.start();
    }

    /**
     * Lays the book of a room into a shell that stands ({@link #shell}).
     *
     * @param corner the first block east of the hinge, at the height of feet, at the north end
     * @param again  what a click on the blue block does
     */
    public static @Nullable PageRoom lay(ServerLevel level, String owner, BlockPos corner, Puzzle puzzle, Runnable again) {
        return lay(level, owner, corner, puzzle, again, null);
    }

    /** The same inside walls somebody else built, with a door of their own at the same place. */
    public static @Nullable PageRoom lay(ServerLevel level, String owner, BlockPos corner, Puzzle puzzle, Runnable again, @Nullable Frame frame) {
        for (int out = 2; out < RIM; out++) {
            for (int along = 0; along < LENGTH; along++) {
                level.setBlock(corner.offset(out, -1, along), paint(puzzle, Puzzle.EAST, out, along), FLAGS);
                level.setBlock(corner.offset(-1 - out, -1, along), paint(puzzle, Puzzle.WEST, out, along), FLAGS);
            }
        }
        BiFunction<Integer, Integer, BlockState> front = (out, along) -> paint(puzzle, Puzzle.FRONT, out, along), back = (out, along) -> paint(puzzle, Puzzle.BACK, out, along);
        Page page = Page.lay(level, owner, corner, LENGTH, front, back, stands(puzzle, Puzzle.FRONT), stands(puzzle, Puzzle.BACK), stands(puzzle, Puzzle.EAST), stands(puzzle, Puzzle.WEST));
        if (page == null) return null;
        page.fold(fold());
        PageRoom room = new PageRoom(level, corner, puzzle, page, again, frame);
        page.rules(room.new Rules());
        for (Spot spot : puzzle.parcels()) {
            Parcel parcel = room.new Parcel(spot);
            room.parcels.add(parcel);
            page.put(level, parcel, parcel.from.add(0, -1, 0));
        }
        room.door(false);
        ALL.removeIf(old -> old.corner.equals(corner) && old.level == level);
        ALL.add(room);
        return room;
    }

    /** Takes a book away again. The shell stays. */
    public void remove(String owner) {
        ALL.remove(this);
        page.tidy(level);
        PhysicsRegistry.remove(level, owner);
    }

    static void clear() {
        ALL.clear();
    }

    /** What never changes: rims, the red fold, four walls with red card along the rims, and a small room behind either door. */
    public static void shell(ServerLevel level, BlockPos corner) {
        BlockState paper = Blocks.SMOOTH_SANDSTONE.defaultBlockState(), card = Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState(), cover = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        for (int x = -WALL - 1; x <= WALL; x++) {
            int far = x < 0 ? -1 - x : x;
            for (int z = -1; z <= LENGTH; z++) {
                boolean end = z < 0 || z == LENGTH;
                level.setBlock(corner.offset(x, -1, z), paper, FLAGS);
                if (far < WALL && !end) {
                    if (far == 0) level.setBlock(corner.offset(x, 0, z), PageBlocks.EDGE.get().defaultBlockState(), FLAGS);
                    continue;
                }
                for (int y = 0; y < 26; y++) {
                    boolean strip = !end && y == 1;
                    level.setBlock(corner.offset(x, y, z), y > 7 ? Blocks.BARRIER.defaultBlockState() : y == 7 ? cover : strip ? PageBlocks.EDGE.get().defaultBlockState()
                            : (x + z) % 4 == 0 ? card : paper, FLAGS);
                }
            }
        }
        for (int way : new int[] {1, -1}) {
            level.setBlock(at(corner, way, WALL, 1, LENGTH - 1), PageBlocks.BACK.get().defaultBlockState(), FLAGS);
            for (int far = WALL; far <= WALL + 4; far++) {
                for (int along = DOOR_ALONG - 1; along <= DOOR_ALONG + 2; along++) {
                    for (int y = -1; y <= 3; y++) {
                        boolean inside = far > WALL && far < WALL + 4 && along >= DOOR_ALONG && along < DOOR_ALONG + 2 && y >= 0 && y < 3;
                        if (far == WALL && y != 3) continue;
                        level.setBlock(at(corner, way, far, y, along), inside ? Blocks.AIR.defaultBlockState() : y == 3 && far == WALL + 2 ? Blocks.SHROOMLIGHT.defaultBlockState() : card, FLAGS);
                    }
                }
            }
        }
    }

    private static BlockPos at(BlockPos corner, int way, int far, int up, int along) {
        return corner.offset(way > 0 ? far : -1 - far, up, along);
    }

    // ---- What it looks like

    private static BlockState paint(Puzzle puzzle, int side, int out, int along) {
        Spot spot = new Spot(side, (out - 2) / 2, along / 2);
        if (puzzle.plates().contains(spot)) return Blocks.GOLD_BLOCK.defaultBlockState();
        if (out == RIBBON || out == RIM - 1 && (side == Puzzle.FRONT || side == Puzzle.BACK)) return PageBlocks.EDGE.get().defaultBlockState();
        boolean dark = (spot.out() + spot.along()) % 2 == 0;
        return (switch (side) {
            case Puzzle.WEST -> dark ? Blocks.BROWN_TERRACOTTA : Blocks.PACKED_MUD;
            case Puzzle.FRONT -> dark ? Blocks.GREEN_TERRACOTTA : Blocks.LIME_TERRACOTTA;
            case Puzzle.BACK -> dark ? Blocks.BLUE_TERRACOTTA : Blocks.CYAN_TERRACOTTA;
            default -> dark ? Blocks.ORANGE_TERRACOTTA : Blocks.TERRACOTTA;
        }).defaultBlockState();
    }

    /** Houses, trees, towers and mushrooms: one wall each, and out of reach of a jump. */
    private static Scene stands(Puzzle puzzle, int side) {
        Scene scene = new Scene();
        Block low = switch (side) {
            case Puzzle.WEST -> Blocks.YELLOW_TERRACOTTA;
            case Puzzle.FRONT -> Blocks.BIRCH_LOG;
            case Puzzle.BACK -> Blocks.DEEPSLATE_BRICKS;
            default -> Blocks.MUSHROOM_STEM;
        }, high = switch (side) {
            case Puzzle.WEST -> Blocks.BRICKS;
            case Puzzle.FRONT -> Blocks.CHERRY_LEAVES;
            case Puzzle.BACK -> Blocks.PURPLE_TERRACOTTA;
            default -> Blocks.RED_MUSHROOM_BLOCK;
        };
        BlockState top = high.defaultBlockState();
        if (top.hasProperty(LeavesBlock.PERSISTENT)) top = top.setValue(LeavesBlock.PERSISTENT, true);
        int split = side == Puzzle.FRONT ? 2 : 3;
        for (Spot spot : puzzle.walls()) {
            if (spot.side() != side) continue;
            int out = 2 + 2 * spot.out(), along = 2 * spot.along();
            scene.box(out, 0, along, 2, split, 2, low.defaultBlockState()).box(out, split, along, 2, HIGH - split, 2, top).box(out, HIGH, along, 2, OVER_IT, 2, Blocks.BARRIER.defaultBlockState());
        }
        return scene;
    }

    /** The sheet between the two pages. */
    private static Scene fold() {
        return new Scene().box(-1, 1, 0, 2, 2, LENGTH, PageBlocks.EDGE.get().defaultBlockState()).box(-1, 3, 0, 2, 3, LENGTH, Blocks.SMOOTH_SANDSTONE.defaultBlockState()).box(-1, 6, 0, 2, 1, LENGTH, Blocks.RED_NETHER_BRICKS.defaultBlockState())
                .box(-1, 7, 0, 2, 3, LENGTH, Blocks.BARRIER.defaultBlockState());
    }

    // ---- Where things are

    /** The middle of a parcel in this cell. */
    private Vec3 middle(Spot spot) {
        boolean leaf = spot.side() == Puzzle.FRONT || spot.side() == Puzzle.BACK, east = spot.side() == Puzzle.FRONT || spot.side() == Puzzle.EAST;
        double out = 3 + 2 * spot.out();
        return new Vec3(corner.getX() + (east ? out : -out), corner.getY() + (leaf ? 2.05 : 1.02), corner.getZ() + 1 + 2 * spot.along());
    }

    /** Where feet are in the middle of a cell or of the rim. */
    public Vec3 feet(Spot spot) {
        Vec3 middle = middle(spot);
        return spot.out() == Puzzle.SIZE ? new Vec3(middle.x, corner.getY(), middle.z) : middle.add(0, -1, 0);
    }

    /** The cell somebody stands in now. */
    public Spot spot(Vec3 at) {
        double off = at.x - corner.getX();
        int far = (int) Math.floor((Math.abs(off) - 2) / 2), along = (int) Math.floor((at.z - corner.getZ()) / 2);
        return new Spot(Puzzle.up(state.over(), off > 0), Math.max(0, Math.min(Puzzle.SIZE, far)), Math.max(0, Math.min(Puzzle.SIZE - 1, along)));
    }

    private AABB cell(Spot spot) {
        return AABB.ofSize(middle(spot), 1.9, 1.9, 1.9);
    }

    public Puzzle puzzle() {
        return puzzle;
    }

    public Puzzle.State state() {
        return state;
    }

    public Page page() {
        return page;
    }

    public boolean open() {
        return open;
    }

    /** Whether somebody has gone out through the door. */
    public boolean left(ServerPlayer player) {
        return out.contains(player.getUUID());
    }

    public boolean still() {
        return page.lies() && parcels.stream().allMatch(parcel -> parcel.slides == 0);
    }

    /** Where the parcels' bodies really are, for robots: the furthest any is from where it should be. */
    public double off() {
        double most = 0;
        for (Parcel parcel : parcels) {
            UUID body = page.body(parcel);
            Vec3 at = body == null ? null : SableBridge.position(level, body);
            if (at != null) most = Math.max(most, at.distanceTo(middle(parcel.spot)));
        }
        return most;
    }

    /** Where they are and where they should be, in words, for robots. */
    public String where() {
        StringBuilder out = new StringBuilder();
        for (Parcel parcel : parcels) {
            UUID body = page.body(parcel);
            out.append(parcel.spot).append(" should be at ").append(middle(parcel.spot)).append(", is at ").append(body == null ? "nowhere, pressed" : SableBridge.position(level, body)).append("; ");
        }
        return out.toString();
    }

    /** A parcel's body, for robots. */
    public @Nullable UUID body(Spot spot) {
        for (Parcel parcel : parcels) if (parcel.spot.equals(spot)) return page.body(parcel);
        return null;
    }

    // ---- Turning

    private final class Rules implements Page.Rules {
        @Override
        public boolean mayTurn(ServerLevel level) {
            if (parcels.stream().anyMatch(parcel -> parcel.slides > 0)) return false;
            boolean wall = false, squash = false;
            for (Spot stop : puzzle.stops(state)) {
                blink(Puzzle.turned(stop));
                wall = true;
            }
            Puzzle.State after = puzzle.turn(state);
            for (LivingEntity one : page.riders(level)) {
                double off = one.getX() - corner.getX();
                if (Math.abs(off) < 2) continue;
                Spot now = spot(one.position());
                boolean onLeaf = now.side() == Puzzle.FRONT || now.side() == Puzzle.BACK;
                Spot to = new Spot(onLeaf ? Puzzle.turned(now).side() : Puzzle.up(after.over(), off > 0), Math.min(now.out(), Puzzle.SIZE - 1), now.along());
                boolean stops = puzzle.walls().contains(to) || !onLeaf && after.parcels().contains(to);
                if (stops && !(one instanceof ServerPlayer)) {
                    // Claude, or somebody's pet: they make way.
                    Vec3 rim = feet(new Spot(now.side(), Puzzle.SIZE, now.along()));
                    one.teleportTo(rim.x, rim.y, rim.z);
                } else if (puzzle.walls().contains(to)) {
                    blink(to);
                    wall = true;
                } else if (!onLeaf && after.parcels().contains(to)) {
                    blink(to);
                    squash = true;
                }
            }
            if (!wall && !squash) return true;
            say(Component.translatable(wall ? "killclaude.page.wall" : "killclaude.page.squash"));
            Page.play(level, corner.getCenter(), SoundEvents.VILLAGER_NO, 1, 1);
            return false;
        }

        @Override
        public void thrown() {
            state = puzzle.turn(state);
            turns++;
            for (Parcel parcel : parcels) {
                Spot to = Puzzle.turned(parcel.spot);
                if (!to.equals(parcel.spot)) parcel.flipped = !parcel.flipped;
                parcel.spot = to;
                parcel.from = middle(to);
            }
            door(false);
        }
    }

    /** Shows a place in red. It may be on a side that can't be seen now, so it is shown where that will be. */
    private void blink(Spot spot) {
        Vec3 at = middle(spot).add(0, -0.7, 0);
        for (int i = 0; i < 24; i++) {
            double turn = Math.PI * 2 * i / 24, wide = 1 / Math.max(Math.abs(Math.cos(turn)), Math.abs(Math.sin(turn)));
            for (double up = 0; up <= 1; up += 0.5) Page.spark(level, ParticleTypes.FLAME, at.add(Math.cos(turn) * wide, up, Math.sin(turn) * wide));
        }
    }

    private void say(Component text) {
        for (ServerPlayer player : level.players()) if (near(player)) player.displayClientMessage(text, true);
    }

    private boolean near(ServerPlayer player) {
        return Math.abs(player.getX() - corner.getX()) < WALL + 8 && Math.abs(player.getZ() - corner.getZ() - Puzzle.SIZE) < 16;
    }

    // ---- Shoving

    static boolean shove(ServerPlayer player, BlockPos pos) {
        UUID body = SableBridge.bodyAt(player.level(), pos);
        for (PageRoom room : ALL) {
            if (body == null || room.level != player.level()) continue;
            for (Parcel parcel : room.parcels) {
                if (!body.equals(room.page.body(parcel))) continue;
                room.shove(player, parcel);
                return true;
            }
        }
        return false;
    }

    /** As a click on the parcel in this cell would, for robots. */
    public void shove(ServerPlayer player, Spot spot) {
        for (Parcel parcel : parcels) if (parcel.spot.equals(spot)) {
            shove(player, parcel);
            return;
        }
    }

    private void shove(ServerPlayer player, Parcel parcel) {
        if (!still()) return;
        Vec3 middle = middle(parcel.spot), off = player.position().subtract(middle);
        boolean across = Math.abs(off.x) > Math.abs(off.z);
        double beside = across ? Math.abs(off.z) : Math.abs(off.x);
        int east = across ? off.x > 0 ? -1 : 1 : 0, along = across ? 0 : off.z > 0 ? -1 : 1;
        int out = middle.x > corner.getX() ? east : -east;
        // From beside it, not from its top or past its corner.
        Puzzle.State after = beside > 1.35 || off.y > 0.6 ? null : puzzle.shove(state, parcel.spot, out, along);
        if (after == null) {
            say(Component.translatable("killclaude.page.stuck"));
            Page.play(level, middle, SoundEvents.WOOD_HIT, 1, 0.6f);
            return;
        }
        Spot to = parcel.spot.by(out, along);
        if (!level.getEntitiesOfClass(LivingEntity.class, cell(to), one -> !one.isSpectator()).isEmpty()) {
            say(Component.translatable("killclaude.page.taken"));
            return;
        }
        state = after;
        shoves++;
        parcel.from = middle;
        parcel.spot = to;
        parcel.slides = SLIDE;
        Page.play(level, middle, SoundEvents.WOOL_BREAK, 1.5f, 0.6f);
    }

    static boolean startOver(ServerPlayer player, BlockPos pos) {
        PageRoom nearest = null;
        for (PageRoom room : ALL) {
            if (room.level != player.level() || pos.distSqr(room.corner) > 32 * 32) continue;
            if (nearest == null || pos.distSqr(room.corner) < pos.distSqr(nearest.corner)) nearest = room;
        }
        if (nearest == null) return false;
        nearest.again.run();
        return true;
    }

    static void physics(ServerLevel level, double seconds) {
        for (PageRoom room : ALL) {
            if (room.level != level) continue;
            for (Parcel parcel : room.parcels) {
                UUID body = room.page.body(parcel);
                if (body == null || room.page.flies(body)) continue;
                double share = 1 - parcel.slides / (double) SLIDE;
                Vec3 target = parcel.from.lerp(room.middle(parcel.spot), share);
                SableBridge.drive(level, body, null, target, parcel.flipped ? new Quaterniond().rotateZ(Math.PI) : new Quaterniond(), seconds, 12, 12);
            }
        }
    }

    static void tick(ServerLevel level) {
        ALL.removeIf(room -> room.level == level && Page.of(room.page.id()) == null);
        for (PageRoom room : List.copyOf(ALL)) if (room.level == level) room.step();
    }

    private void step() {
        for (Parcel parcel : parcels) if (parcel.slides > 0 && --parcel.slides == 0) parcel.from = middle(parcel.spot);
        if (!still()) return;
        if (puzzle.open(state) != open) {
            door(!open);
            say(Component.translatable(open ? "killclaude.page.open" : "killclaude.page.shut"));
            Page.play(level, doorAt(0, 0).getCenter(), open ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.WOODEN_DOOR_CLOSE, 2, 1);
        }
        AABB behind = AABB.encapsulatingFullBlocks(doorAt(0, 0).offset(puzzle.eastDoor() ? 1 : -1, 0, 0), doorAt(2, 1).offset(puzzle.eastDoor() ? 3 : -3, 0, 0));
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, behind)) {
            if (!out.add(player.getUUID())) continue;
            if (frame != null) frame.left(player);
            player.displayClientMessage(Component.translatable("killclaude.page.steps", turns, shoves), false);
            Page.play(level, player.position(), SoundEvents.PLAYER_LEVELUP, 1, 1);
        }
    }

    private BlockPos doorAt(int up, int along) {
        return at(corner, puzzle.eastDoor() ? 1 : -1, WALL, up, DOOR_ALONG + along);
    }

    private void door(boolean open) {
        this.open = open;
        if (frame != null) {
            frame.door(open);
            return;
        }
        for (int way : new int[] {1, -1}) {
            boolean ours = way > 0 == puzzle.eastDoor();
            for (int up = 0; up < 3; up++) {
                for (int along = 0; along < 2; along++) {
                    level.setBlock(at(corner, way, WALL, up, DOOR_ALONG + along), (ours && open ? Blocks.AIR : ours ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_SANDSTONE).defaultBlockState(), FLAGS);
                }
            }
        }
    }

    // ---- Help

    /** Shows whoever asks the next step of the shortest way from here. */
    public void hint(ServerPlayer player) {
        if (!still()) return;
        Spot here = spot(player.position());
        List<Puzzle.Step> steps = puzzle.solve(state, here);
        if (steps == null || steps.isEmpty()) {
            player.sendSystemMessage(Component.literal(steps == null ? "No way from here. Start over." : "The door is open."));
            return;
        }
        Puzzle.Step step = steps.getFirst();
        blink(step.at());
        player.sendSystemMessage(Component.literal(switch (step.kind()) {
            case SHOVE -> "Shove this parcel " + (step.along() < 0 ? "north" : step.along() > 0 ? "south" : step.out() > 0 ? "away from the fold" : "to the fold") + ".";
            case RIDE -> "Stand here and turn the page.";
            case STAY -> step.at().out() == Puzzle.SIZE ? "Go to the rim and turn the page, so that you stay." : "Stand here and turn the page.";
        } + " " + steps.size() + " steps left."));
    }

    static @Nullable PageRoom at(BlockPos corner) {
        return ALL.stream().filter(room -> room.corner.equals(corner)).findFirst().orElse(null);
    }
}
