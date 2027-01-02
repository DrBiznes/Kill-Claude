package com.killclaude.rooms.sets;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sets.Piece.Strength;
import com.killclaude.rooms.sets.RoomSet.Room;
import com.killclaude.rooms.style.Halls;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** One branch out of a {@link RoomSet}: which rooms, in which order, and how they stand. The same seed always gives the same. */
public final class Layout {
    /** How far a layout may reach from its set's origin, to each side and up and down. */
    static final int WIDE = 170, HIGH = 48;
    private static final Strength NONE = new Strength(0, 0);
    /** Rooms tried in a place before the whole layout starts over with other turns. */
    private static final int PATIENCE = 150, STARTS = 80;

    /** Which rooms a seed gives, without building any. */
    public record Plan(long seed, List<Room> fights, Room breather, Room boss) {
        public List<String> names() {
            List<String> out = new ArrayList<>();
            for (int i = 0; i < fights.size(); i++) {
                if (i == fights.size() - 1) out.add(breather.id());
                out.add(fights.get(i).id());
            }
            out.add(boss.id());
            return out;
        }

        /** The same way there, and another boss at its end. */
        Plan with(Room boss) {
            return new Plan(seed, fights, breather, boss);
        }
    }

    public final RoomSet set;
    public final Plan plan;
    public final Site site;
    /** In the branch's own coordinates. */
    final List<Piece.KegSpot> kegs = new ArrayList<>();
    final List<Piece.Plug> plugs = new ArrayList<>();
    /** By room. */
    final Map<String, List<BlockPos>> belts = new java.util.HashMap<>();
    final List<Piece.SwitchSpot> switches = new ArrayList<>();
    final List<Piece.Press> presses = new ArrayList<>();
    /** Where the playground's two signs stand, in the lobby and at the end. */
    final List<Post> posts = new ArrayList<>();

    /** Kegs that would stand inside a block, where no burst can see them. In the branch's own coordinates. */
    public List<BlockPos> buriedKegs() {
        return kegs.stream().map(k -> BlockPos.containing(k.at())).filter(at -> {
            var state = site.sculpt.v.get(at.getX(), at.getY(), at.getZ());
            return state != null && !state.isAir();
        }).toList();
    }

    /** The middles of what is under its presses, for the robot. In the branch's own coordinates. */
    public List<net.minecraft.world.phys.Vec3> pressed() {
        return presses.stream().map(p -> p.under().getCenter()).toList();
    }

    record Post(BlockPos left, BlockPos right, Direction faces) {}

    /** @param boss one to end with whatever the seed says, or null */
    public static Plan plan(RoomSet set, long seed, @Nullable String boss) {
        Random random = new Random(seed * 0x9E3779B97F4A7C15L ^ set.id().hashCode());
        List<Room> fights = new ArrayList<>(set.fights());
        Collections.shuffle(fights, random);
        Room breather = set.breathers().get(random.nextInt(set.breathers().size()));
        // Always drawn, so that asking for a boss changes nothing else.
        Room end = set.bosses().get(random.nextInt(set.bosses().size()));
        if (boss != null) end = set.bosses().stream().filter(b -> b.id().equals(boss)).findFirst().orElseThrow();
        return new Plan(seed, List.copyOf(fights.subList(0, set.strengths().size())), breather, end);
    }

    public Layout(RoomSet set, Plan plan) {
        this.set = set;
        this.plan = plan;
        this.site = new Site(set.id(), set.origin(), plan.seed);
        site.sculpt.look = set.look();
        site.mapInside = true;
        List<Piece> rooms = new ArrayList<>();
        rooms.add(piece("lobby", NONE, p -> {
            Halls.lobby(p.site, p.s, 0, 0, 1, Direction.NORTH, "killclaude.sign." + set.id());
            Halls.corridor(p.s, 0, -9, 0, -15, 1);
            Halls.mouth(p.s, 0, 1, -10, Direction.SOUTH);
            p.end(0, 1, -15, Direction.NORTH);
        }));
        rooms.add(piece(set.first(), NONE));
        for (int i = 0; i < plan.fights.size(); i++) {
            if (i == plan.fights.size() - 1) rooms.add(piece(plan.breather, NONE));
            rooms.add(piece(plan.fights.get(i), set.strengths().get(i)));
        }
        rooms.add(piece(set.before(), NONE));
        rooms.add(piece(plan.boss, NONE));
        rooms.add(piece("wool", NONE, p -> {
            Halls.woolRoom(p.site, p.s, set.id(), 0, -14, 1, Direction.SOUTH);
            Halls.corridor(p.s, 0, 0, 0, -5, 1);
            Halls.mouth(p.s, 0, 1, -4, Direction.NORTH);
        }));
        for (int i = 0; i < rooms.size(); i++) rooms.get(i).trim(i == 0);
        for (int attempt = 0; ; attempt++) {
            Random random = new Random(plan.seed ^ 0x5E7 ^ attempt * 7919L);
            tries = 0;
            if (place(rooms, 0, new Piece.Exit(new BlockPos(0, 1, 1), Direction.NORTH), random)) break;
            if (attempt == STARTS) throw new IllegalStateException(set.id() + " seed " + plan.seed + " can't be laid out: " + plan.names() + ", never got past " + rooms.get(deepest).id);
        }
        placed.forEach(this::merge);
        Piece end = placed.getLast();
        posts.add(new Post(placed.getFirst().at(new BlockPos(-5, 1, -5)), placed.getFirst().at(new BlockPos(-4, 1, -7)), placed.getFirst().turn.at(Direction.SOUTH)));
        posts.add(new Post(end.at(new BlockPos(-4, 1, -8)), end.at(new BlockPos(4, 1, -8)), end.turn.at(Direction.SOUTH)));
        site.onSetup.add(live -> {
            live.memory().put("layout", this);
            BeltRack.start(live, this);
            KegRack.start(live, this);
            SetPlay.signs(live, this);
        });
    }

    private int tries, deepest;
    private final List<Piece> placed = new ArrayList<>();

    private interface Writer {
        void write(Piece piece);
    }

    private Piece piece(Room room, Strength strength) {
        return piece(room.id(), strength, room.build()::accept);
    }

    private Piece piece(String id, Strength strength, Writer writer) {
        // A room looks the same in every layout: its seed is its own.
        Piece piece = new Piece(id, set.look(), id.hashCode() * 31L + set.id().hashCode(), strength);
        writer.write(piece);
        return piece;
    }

    // ---- Joining ----------------------------------------------------------------------------------

    /** What can stand between two rooms. A bend is a corner that also gets past the side of a wide room. */
    private enum Joint { DIRECT, STRAIGHT, CORNER, BEND, UP, DOWN }

    private Piece joint(Joint kind, int number) {
        Piece piece = piece("way_" + number, NONE, p -> {
            var s = p.s;
            switch (kind) {
                case DIRECT -> throw new IllegalArgumentException();
                case STRAIGHT -> {
                    Halls.corridor(s, 0, 0, 0, -9, 1);
                    p.end(0, 1, -9, Direction.NORTH);
                }
                case CORNER -> {
                    Halls.corridor(s, 0, 0, 0, -8, 1);
                    Halls.corridor(s, -2, -6, 9, -6, 1);
                    p.end(9, 1, -6, Direction.EAST);
                }
                case BEND -> {
                    Halls.corridor(s, 0, 0, 0, -8, 1);
                    Halls.corridor(s, -2, -6, 20, -6, 1);
                    p.end(20, 1, -6, Direction.EAST);
                }
                case UP -> {
                    Halls.passage(s, com.killclaude.rooms.sculpt.Sdf.box(-2, 1, -13, 2, 11, 0), 1);
                    s.box(-2, 0, -13, 2, 0, 0, s.look.floor);
                    s.box(-2, 0, -13, 2, 5, -9, s.look.fill);
                    s.box(-2, 6 - 1, -13, 2, 5, -9, s.look.floor);
                    s.flight(-2, 1, -4, Direction.NORTH, 5, 5, s.look.step, s.look.fill);
                    p.end(0, 6, -13, Direction.NORTH);
                }
                case DOWN -> {
                    Halls.passage(s, com.killclaude.rooms.sculpt.Sdf.box(-2, -4, -13, 2, 6, 0), -4);
                    s.box(-2, -5, -13, 2, -5, 0, s.look.floor);
                    s.box(-2, -5, -4, 2, -1, 0, s.look.fill);
                    s.box(-2, 0, -4, 2, 0, 0, s.look.floor);
                    s.flight(2, -4, -9, Direction.SOUTH, 5, 5, s.look.step, s.look.fill);
                    p.end(0, -4, -13, Direction.NORTH);
                }
            }
        });
        piece.trim(false);
        return piece;
    }

    /** Finds a place for this room and all after it. Turns, mirrors and joints are tried in the seed's order until nothing overlaps. */
    private boolean place(List<Piece> rooms, int i, Piece.Exit from, Random random) {
        if (i == rooms.size()) return true;
        deepest = Math.max(deepest, i);
        List<Joint> kinds = new ArrayList<>(i < 2 ? List.of(Joint.DIRECT) : List.of(Joint.values()));
        Collections.shuffle(kinds, random);
        // Most rooms go straight through, so a branch would run off its plot without this.
        if (i >= 2 && random.nextInt(3) == 0) Collections.swap(kinds, 0, kinds.indexOf(random.nextBoolean() ? Joint.CORNER : Joint.BEND));
        boolean flip = random.nextBoolean();
        for (Joint kind : kinds) {
            for (int m = 0; m < 4; m++) {
                if (tries++ > PATIENCE) return false;
                boolean mirror = flip ^ (m & 1) != 0, jointMirror = (m & 2) != 0 ^ flip;
                if (kind != Joint.CORNER && kind != Joint.BEND && m > 1) break;
                Piece.Exit at = from;
                Piece between = null;
                if (kind != Joint.DIRECT) {
                    between = joint(kind, i);
                    if (!put(between, at, jointMirror)) continue;
                    at = exitOf(between);
                }
                Piece room = rooms.get(i);
                if (put(room, at, mirror)) {
                    if (place(rooms, i + 1, room.exit == null ? at : exitOf(room), random)) return true;
                    take(room);
                }
                if (between != null) take(between);
            }
        }
        return false;
    }

    private static Piece.Exit exitOf(Piece piece) {
        return new Piece.Exit(piece.turn.at(piece.exit.cell()), piece.turn.at(piece.exit.way()));
    }

    /** @return false, and nothing changed, if something is in the way */
    private boolean put(Piece piece, Piece.Exit from, boolean mirror) {
        Turn turn = Turn.onto(from.cell().relative(from.way()), from.way(), mirror);
        LongArrayList cells = new LongArrayList();
        List<BlockState> states = new ArrayList<>();
        Map<BlockState, BlockState> turned = new java.util.IdentityHashMap<>();
        boolean[] free = {true};
        piece.site.volume.forEachSection((key, section) -> {
            if (!free[0]) return;
            int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
            for (int i = 0; i < 4096 && free[0]; i++) {
                if (section[i] == null) continue;
                BlockPos p = turn.at(new BlockPos(sx + (i & 15), sy + (i >> 8), sz + (i >> 4 & 15)));
                boolean inside = Math.abs(p.getX()) < WIDE && Math.abs(p.getZ()) < WIDE && Math.abs(p.getY()) < HIGH;
                if (!inside || site.volume.get(p.getX(), p.getY(), p.getZ()) != null) {
                    free[0] = false;
                    return;
                }
                cells.add(p.asLong());
                states.add(turned.computeIfAbsent(section[i], turn::at));
            }
        });
        if (!free[0]) return false;
        for (int i = 0; i < cells.size(); i++) {
            long p = cells.getLong(i);
            site.volume.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p), states.get(i));
        }
        piece.turn = turn;
        placed.add(piece);
        return true;
    }

    private void take(Piece piece) {
        placed.remove(piece);
        piece.site.volume.forEachSection((key, section) -> {
            int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                if (section[i] == null) continue;
                BlockPos p = piece.turn.at(new BlockPos(sx + (i & 15), sy + (i >> 8), sz + (i >> 4 & 15)));
                site.volume.set(p.getX(), p.getY(), p.getZ(), null);
            }
        });
    }

    // ---- What is in the rooms ---------------------------------------------------------------------

    private void merge(Piece piece) {
        Turn t = piece.turn;
        Site from = piece.site;
        for (var tag : from.volume.blockEntities().long2ObjectEntrySet()) {
            BlockPos p = t.at(BlockPos.of(tag.getLongKey()));
            site.volume.blockEntity(p.getX(), p.getY(), p.getZ(), tag.getValue());
        }
        for (Site.Door d : from.doors.values()) site.doors.put(d.id(), new Site.Door(d.id(), d.cells().stream().map(t::at).toList(), t.at(d.closed()), d.startsShut()));
        for (Site.Fight f : from.fights) {
            site.fights.add(new Site.Fight(f.id(), t.at(f.trigger()), f.locks(), f.opens(), f.spawns().stream().map(s -> new Site.Spawn(t.at(s.pos()), s.mode())).toList(), f.budget(), f.waves(),
                    f.elite(), f.poi(), f.onClear(), f.asks()));
        }
        from.bosses.forEach((id, b) -> site.bosses.put(id, new Site.Boss(b.entity(), t.at(b.at()), b.onEnter(), b.onRound(), b.ready(), b.crowd())));
        for (Site.Supply s : from.supplies) site.supplies.add(new Site.Supply(s.id(), t.at(s.pos()), t.at(s.facing()), s.kind()));
        for (Site.Portal p : from.portals) site.portals.add(new Site.Portal(p.id(), t.at(p.volume()), p.party(), p.to()));
        for (Site.Arrival a : from.arrivals.values()) site.arrivals.put(a.id(), new Site.Arrival(a.id(), t.at(a.pos()), t.yaw(a.yaw())));
        for (Site.Interact i : from.interacts) site.interacts.add(new Site.Interact(i.id(), t.at(i.pos()), i.action()));
        for (Site.Stage stage : from.stages.values()) {
            Map<BlockPos, BlockState> blocks = new java.util.LinkedHashMap<>();
            stage.blocks().forEach((p, state) -> blocks.put(t.at(p), t.at(state)));
            site.stages.put(stage.id(), new Site.Stage(stage.id(), blocks));
        }
        from.pits.forEach(pit -> site.pits.add(t.at(pit)));
        for (Site.Route r : from.routes) site.routes.add(new Site.Route(t.at(r.from()), t.at(r.to())));
        for (Site.Camera c : from.cameras) site.cameras.add(new Site.Camera(piece.id + (c.name().isEmpty() ? "" : "_" + c.name()), t.at(c.eye()), t.at(c.look())));
        from.wools.forEach((id, p) -> site.wools.put(id, t.at(p)));
        from.stands.forEach((id, s) -> site.stands.put(id, new Site.Stand(t.at(s.wool()), t.at(s.front()), s.petals().stream().map(t::at).toList())));
        if (!from.bodies.isEmpty() || !from.sensors.isEmpty() || !from.chests.isEmpty() || !from.zips.isEmpty() || !from.launches.isEmpty() || !from.hooks.isEmpty() || !from.lifts.isEmpty()) {
            throw new IllegalStateException(piece.id + " holds something Layout.merge can't turn yet");
        }
        for (Piece.KegSpot k : piece.kegs) kegs.add(new Piece.KegSpot(t.at(k.at()), k.fight()));
        if (!piece.belts.isEmpty()) belts.put(piece.id, piece.belts.stream().map(t::at).toList());
        for (Piece.SwitchSpot w : piece.switches) switches.add(new Piece.SwitchSpot(t.at(w.at()), w.room()));
        for (Piece.Press p : piece.presses) presses.add(new Piece.Press(t.at(p.under()), p.head().stream().map(t::at).toList(), p.offset(), p.waits()));
        for (Piece.Plug p : piece.plugs) plugs.add(new Piece.Plug(p.door(), t.at(p.at())));
    }
}
