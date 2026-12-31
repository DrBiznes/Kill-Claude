package com.killclaude.rooms.style;

import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.monument.Sundial;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The monument of a main area: where the party's wools go (docs/layers/onboarding/MONUMENT.md). What it does is the same in every
 * layer and is kept here: three sockets of two by two by two, a bed and a band for each that take the wool's colour,
 * twelve hours that light, four for each wool, and a middle that wakes with the second ({@code level/show/PlaceShow}
 * plays all of it). What it looks like is a {@link Design} of the layer's own, in {@code style/monument}.
 */
public final class Monument {
    private Monument() {}

    /** Everything stays inside this, from the floor to {@link #HEIGHT} blocks over it: the last fights clear that much away. */
    public static final int RADIUS = 9, HEIGHT = 9;

    /** One layer's monument. It builds on a {@link Plan} and tells it which blocks do what. */
    public interface Design {
        /** For {@link Site.Dial#design()}. */
        String id();

        void build(Plan plan);
    }

    /** Layer 1's garden sundial. */
    public static void build(Site site, Sculpt s, int cx, int feet, int cz) {
        build(site, s, cx, feet, cz, new Sundial());
    }

    /**
     * Faces south. Its middle is the north-west corner of block (cx, cz), so roads four wide, from -2 to 1, meet it evenly.
     *
     * @param feet the first open block over the floor
     */
    public static void build(Site site, Sculpt s, int cx, int feet, int cz, Design design) {
        Plan plan = new Plan(s, cx, feet, cz);
        design.build(plan);
        plan.finish(site, design.id());
    }

    /** What a design builds on. Places are counted from the monument's middle, and {@code h} from the first open block over the floor. */
    public static final class Plan {
        public final Sculpt s;
        public final int cx, feet, cz;
        private final List<Site.Socket> sockets = new ArrayList<>();
        private final List<List<BlockPos>> cells = new ArrayList<>(), beds = new ArrayList<>(), bands = new ArrayList<>();
        private final Map<BlockPos, String> kinds = new HashMap<>();
        private List<BlockPos> marks = new ArrayList<>();
        private Map<BlockPos, BlockState> sun = new LinkedHashMap<>();
        private BlockState lit = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        private final Map<String, java.util.function.Function<net.minecraft.world.item.DyeColor, BlockState>> own = new HashMap<>();
        private int signX = 2, signZ = 8;

        private Plan(Sculpt s, int cx, int feet, int cz) {
            this.s = s;
            this.cx = cx;
            this.feet = feet;
            this.cz = cz;
        }

        public BlockPos at(int dx, int h, int dz) {
            return new BlockPos(cx + dx, feet + h, cz + dz);
        }

        public void set(int dx, int h, int dz, BlockState state) {
            s.set(cx + dx, feet + h, cz + dz, state);
        }

        public void set(int dx, int h, int dz, Block block) {
            s.set(cx + dx, feet + h, cz + dz, block);
        }

        public void set(int dx, int h, int dz, Mix mix) {
            s.set(cx + dx, feet + h, cz + dz, mix);
        }

        /** From the middle of the monument, which is a corner between four blocks. */
        public static double r(int dx, int dz) {
            return Math.hypot(dx + 0.5, dz + 0.5);
        }

        /**
         * A socket whose lowest north-west cell is here: two by two by two, so a placed wool is seen from across the map. The
         * side to its south stays open, for the hand that clicks it and for the name over it.
         *
         * @return its number, for {@link #bed} and {@link #band}
         */
        public int socket(int dx, int h, int dz) {
            List<BlockPos> list = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                BlockPos p = at(dx + i % 2, h + i / 4, dz + i / 2 % 2);
                s.set(p.getX(), p.getY(), p.getZ(), RoomBlocks.WOOL_SOCKET.get());
                list.add(p);
            }
            cells.add(list);
            beds.add(new ArrayList<>());
            bands.add(new ArrayList<>());
            return cells.size() - 1;
        }

        /**
         * A block that takes the colour of the wool in this socket, after the socket itself, nearest first.
         *
         * @param asleep what stands there until then
         * @param kind   which of vanilla's sixteen it becomes: {@code concrete}, {@code stained_glass}, {@code carpet}...
         */
        public void bed(int socket, int dx, int h, int dz, BlockState asleep, String kind) {
            tinted(beds.get(socket), dx, h, dz, asleep, kind);
        }

        /** As {@link #bed}, and done sooner: for the little there is right beside the socket. */
        public void band(int socket, int dx, int h, int dz, BlockState asleep, String kind) {
            tinted(bands.get(socket), dx, h, dz, asleep, kind);
        }

        private void tinted(List<BlockPos> list, int dx, int h, int dz, BlockState asleep, String kind) {
            BlockPos p = at(dx, h, dz);
            if (kinds.put(p, kind) != null) throw new IllegalStateException("two sockets want " + p.toShortString());
            s.set(p.getX(), p.getY(), p.getZ(), asleep);
            list.add(p);
        }

        /** A kind of this design's own for {@link #bed}: what it becomes is not one of vanilla's sixteen blocks. */
        public void kind(String kind, java.util.function.Function<net.minecraft.world.item.DyeColor, BlockState> painted) {
            own.put(kind, painted);
        }

        /** One of the twelve hours, in the order they light. */
        public void mark(int dx, int h, int dz, BlockState asleep) {
            BlockPos p = at(dx, h, dz);
            s.set(p.getX(), p.getY(), p.getZ(), asleep);
            marks.add(p);
        }

        /** What a lit hour is, where it is no froglight. */
        public void lit(BlockState lit) {
            this.lit = lit;
        }

        /** A block that changes with the second wool, when the monument is ready. */
        public void wake(int dx, int h, int dz, BlockState asleep, BlockState awake) {
            BlockPos p = at(dx, h, dz);
            s.set(p.getX(), p.getY(), p.getZ(), asleep);
            sun.put(p, awake);
        }

        /** Where the sign stands that says what to do, facing south. */
        public void sign(int dx, int dz) {
            signX = dx;
            signZ = dz;
        }

        /** A socket a design has built and sorted by itself. */
        public void socket(Site.Socket socket) {
            sockets.add(socket);
        }

        public void marks(List<BlockPos> marks) {
            this.marks = marks;
        }

        public void sun(Map<BlockPos, BlockState> sun) {
            this.sun = sun;
        }

        private void finish(Site site, String design) {
            for (int i = 0; i < cells.size(); i++) {
                Vec3 from = Vec3.atCenterOf(cells.get(i).get(0)).add(0.5, 0.5, 0.5);
                Comparator<BlockPos> nearest = Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(from));
                beds.get(i).sort(nearest);
                bands.get(i).sort(nearest);
                sockets.add(new Site.Socket(List.copyOf(cells.get(i)), List.copyOf(beds.get(i)), List.copyOf(bands.get(i))));
            }
            if (sockets.size() != 3 || marks.size() != 12) throw new IllegalStateException("the monument " + design + " needs three sockets and twelve hours, and has " + sockets.size() + " and " + marks.size());
            List<BlockPos> order = new ArrayList<>(sun.keySet());
            order.sort(Comparator.comparingInt(BlockPos::getY));
            Map<BlockPos, BlockState> upwards = new LinkedHashMap<>();
            order.forEach(p -> upwards.put(p, sun.get(p)));
            for (Site.Socket socket : sockets) {
                socket.cells().forEach(p -> inside(design, p));
                socket.bed().forEach(p -> inside(design, p));
                socket.band().forEach(p -> inside(design, p));
            }
            marks.forEach(p -> inside(design, p));
            order.forEach(p -> inside(design, p));

            Map<BlockPos, String> kinds = Map.copyOf(this.kinds);
            var own = Map.copyOf(this.own);
            Site.Tint tint = kinds.isEmpty() ? null : (cell, dye) -> {
                String kind = kinds.getOrDefault(cell, "concrete");
                if (own.containsKey(kind)) return own.get(kind).apply(dye);
                return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(dye.getName() + "_" + kind)).defaultBlockState();
            };
            for (Site.Socket socket : sockets) site.monument.add(socket.cells().get(0));
            s.sign(cx + signX, feet, cz + signZ, Direction.SOUTH, "killclaude.sign.monument", 4, "key.attack");
            site.dial = new Site.Dial(new Vec3(cx, feet + 4.5, cz), List.copyOf(sockets), List.copyOf(marks), upwards, design, lit, tint);
            // From a player's eyes, on the way in and from across the court.
            site.camera("monument_eye", cx + 0.5, feet + 1.6, cz + 13, cx, feet + 3, cz);
            site.camera("monument_eye_side", cx - 10, feet + 1.6, cz + 9, cx, feet + 3, cz);
            site.camera("monument", cx + 0.5, feet + 5, cz + 19, cx, feet + 3, cz);
            site.camera("monument_side", cx - 15, feet + 9, cz + 13, cx, feet + 2.5, cz);
            site.camera("monument_far", cx - 10, feet + 13, cz + 31, cx, feet + 3, cz);
        }

        private void inside(String design, BlockPos p) {
            int dx = p.getX() - cx, dz = p.getZ() - cz, h = p.getY() - feet;
            if (dx < -RADIUS || dx >= RADIUS || dz < -RADIUS || dz >= RADIUS || h < -1 || h > HEIGHT) throw new IllegalStateException("the monument " + design + " has " + p.toShortString() + " outside what a last fight clears");
        }
    }
}
