package com.killclaude.rooms.style;

import com.killclaude.combat.loot.ShrinePlate;
import com.killclaude.director.LootRolls.Source;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.ShrineModule;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Onboarding indoors: the spaces and machines sealed wings are put together from. A space is a shape
 * emptied out of nothing with a skin around it, so spaces that touch run into each other.
 * {@code feet} is always the height a player stands at, one above the floor block.
 */
public final class Halls {
    private Halls() {}

    /** A loose object's stand-in block and weight: the same in every room, so players know it at a glance. */
    /** Light enough to push by walking into it. */
    public static final double CRATE_MASS = 0.5;
    private static final double DECK_MASS = 100;

    @FunctionalInterface
    public interface Ribs {
        boolean at(int x, int z);
    }

    /** Ribs for walls that run along x or z. */
    public static final Ribs STRAIGHT = (x, z) -> Math.floorMod(x + z, 8) == 0;

    /** Ribs for a round room. */
    public static Ribs round(double cx, double cz, int count) {
        return (x, z) -> {
            double a = (Math.atan2(z + 0.5 - cz, x + 0.5 - cx) / (Math.PI * 2) + 1) * count;
            double r = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            return Math.abs(a - Math.round(a)) * Math.PI * 2 * r / count < 0.75;
        };
    }

    /** Lab walls with dark ribs that carry the lights. Below the floor they darken into rock; with depth the rock comes through. */
    public static Mix wall(int feet, Ribs ribs) {
        return (x, y, z, seed, depth) -> {
            int v = y - feet;
            double wear = Noise.at(seed + 3, x / 8.0, y / 6.0, z / 8.0);
            if (wear < depth * 0.5 - 0.02) return wear < depth * 0.14 ? Blocks.MOSS_BLOCK.defaultBlockState() : Onb.ROCK.at(x, y, z, seed, depth);
            boolean rib = ribs.at(x, z);
            if (v < 0) {
                if (rib) return Math.floorMod(v, 9) == 5 ? Onb.LIGHT : Blocks.GRAY_CONCRETE.defaultBlockState();
                return (v < -11 ? Onb.ROCK : Math.floorMod(v, 9) == 0 ? Onb.PANEL : Onb.STEEL).at(x, y, z, seed, depth);
            }
            if (v == 0) return Onb.BASE.at(x, y, z, seed, depth);
            if (rib) return v % 6 == 3 ? Onb.LIGHT : Blocks.GRAY_CONCRETE.defaultBlockState();
            return (v % 12 == 6 || v % 12 == 7 ? Onb.PANEL : Onb.WALL).at(x, y, z, seed, depth);
        };
    }

    public static final Mix CEILING = (x, y, z, seed, depth) -> {
        int u = Math.floorMod(x, 6), w = Math.floorMod(z, 6);
        if (u == 3 && w == 3) return Onb.LIGHT;
        return (u == 0 || w == 0 ? Onb.PANEL : Onb.ROOF).at(x, y, z, seed, depth);
    };

    /** Empties {@code inside} and puts a skin round it wherever nothing has been built yet. */
    public static void hall(Sculpt s, Sdf inside, Mix wall, Mix floor, Mix ceiling) {
        Sdf skin = inside.grow(2);
        double[] b = skin.bounds();
        for (int y = (int) Math.floor(b[1]); y <= (int) Math.ceil(b[4]); y++) {
            for (int z = (int) Math.floor(b[2]); z <= (int) Math.ceil(b[5]); z++) {
                for (int x = (int) Math.floor(b[0]); x <= (int) Math.ceil(b[3]); x++) {
                    if (inside.at(x + 0.5, y + 0.5, z + 0.5) <= 0) s.set(x, y, z, Sculpt.AIR);
                    else if (skin.at(x + 0.5, y + 0.5, z + 0.5) <= 0 && s.v.get(x, y, z) == null) {
                        boolean under = inside.at(x + 0.5, y + 1.5, z + 0.5) <= 0, over = inside.at(x + 0.5, y - 0.5, z + 0.5) <= 0;
                        s.set(x, y, z, under ? floor : over ? ceiling : wall);
                    }
                }
            }
        }
    }

    public static void hall(Sculpt s, Sdf inside, int feet, Ribs ribs) {
        hall(s, inside, wall(feet, ribs), Onb.FLOOR, CEILING);
    }

    /** A passage of any height, without posts. */
    public static void passage(Sculpt s, Sdf plan, int feet) {
        Space.passage(s, plan, feet);
    }

    /** A passage five wide and five high along one axis. Ends are included. */
    public static void corridor(Sculpt s, int x0, int z0, int x1, int z1, int feet) {
        boolean alongX = z0 == z1;
        int ax = Math.min(x0, x1) - (alongX ? 0 : 2), bx = Math.max(x0, x1) + (alongX ? 0 : 2), az = Math.min(z0, z1) - (alongX ? 2 : 0), bz = Math.max(z0, z1) + (alongX ? 2 : 0);
        Space.passage(s, Sdf.box(ax, feet, az, bx, feet + 4, bz), feet);
        // The walls it broke through leave no floor of their own.
        s.box(ax, feet - 1, az, bx, feet - 1, bz, s.look.floor);
    }

    /**
     * Dresses the side of an opening that a room sees: posts, a lintel and a lamp, standing one block out from the wall.
     *
     * @param x,z the middle of the opening, on the room's own first block
     * @param in  into the room
     */
    public static void mouth(Sculpt s, int x, int feet, int z, Direction in) {
        Direction right = in.getCounterClockWise();
        Look look = s.look;
        for (int w = -4; w <= 4; w++) {
            int px = x + right.getStepX() * w, pz = z + right.getStepZ() * w;
            int a = Math.abs(w);
            if (a == 3) {
                s.set(px, feet, pz, look.foot);
                s.box(px, feet + 1, pz, px, feet + 4, pz, look.trim == null ? look.jamb : look.trim.along(Direction.Axis.Y));
                s.set(px, feet + 3, pz, look.light);
            }
            if (a <= 3) s.set(px, feet + 5, pz, look.trim == null ? look.frame : a == 3 ? look.trim.corner().get().defaultBlockState() : look.trim.along(right.getAxis()));
            if (a == 4) s.set(px, feet + 5, pz, Sculpt.stairs(look.step, w < 0 ? right : right.getOpposite(), true));
            if (a <= 2) s.set(px, feet + 6, pz, a == 2 ? Sculpt.stairs(look.step, w < 0 ? right : right.getOpposite(), false) : look.frame);
            if (a <= 2) s.box(px, feet, pz, px, feet + 4, pz, Sculpt.AIR);
        }
        // Two dots and a line: he signed his doors.
        smile(s, x, feet + 5, z, in);
    }

    /** The smile, three blocks wide: buttons for eyes would be cheating, so it is light and shade. */
    private static void smile(Sculpt s, int x, int y, int z, Direction in) {
        Direction right = in.getCounterClockWise();
        for (int w = -1; w <= 1; w += 2) s.set(x + right.getStepX() * w, y + 1, z + right.getStepZ() * w, s.look.light);
        for (int w = -1; w <= 1; w++) s.set(x + right.getStepX() * w, y, z + right.getStepZ() * w, s.look.dark);
    }

    /**
     * A framed doorway five wide and four high with a door in it.
     *
     * @param shut how it starts; a door that starts open is one a fight shuts behind you
     */
    public static void gate(Site site, Sculpt s, String id, int cx, int feet, int cz, Direction faces, boolean shut) {
        Direction right = faces.getCounterClockWise();
        int x0 = cx - right.getStepX() * 2, z0 = cz - right.getStepZ() * 2;
        Onb.doorFrame(s, x0, feet, z0, faces, 5, 4, 1);
        site.door(id, Math.min(x0, x0 + right.getStepX() * 4), feet, Math.min(z0, z0 + right.getStepZ() * 4), Math.max(x0, x0 + right.getStepX() * 4), feet + 3,
                Math.max(z0, z0 + right.getStepZ() * 4), Onb.DOOR, shut);
    }

    /** The round glass lift car that joins a wing to its hub. {@code floor} is the floor block. */
    public static void car(Sculpt s, int cx, int cz, int floor, Direction faces) {
        int f = floor + 1;
        s.carve(Sdf.cylinder(cx + 0.5, cz + 0.5, 4.6, f, f + 5));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 4.6, floor, floor), s.look.dark);
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 3.2, floor, floor), s.look.deck);
        s.set(cx, floor, cz, s.look.light);
        Sdf wall = Sdf.cylinder(cx + 0.5, cz + 0.5, 4.2, f, f + 4).cut(Sdf.cylinder(cx + 0.5, cz + 0.5, 3.1, f, f + 4));
        s.fill(wall, (x, y, z, seed, depth) -> {
            double a = Math.atan2(z - cz, x - cx) / (Math.PI / 4);
            return Math.abs(a - Math.round(a)) < 0.2 && Math.floorMod((int) Math.round(a), 2) == 1 ? s.look.stand
                    : y == f ? s.look.rim.at(x, y, z, seed, depth) : s.look.glass;
        });
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 4.9, f + 5, f + 5), s.look.roof);
        s.set(cx, f + 5, cz, s.look.light);
        Direction right = faces.getCounterClockWise();
        for (int w = -1; w <= 1; w++) {
            for (int d = 3; d <= 4; d++) {
                for (int h = 0; h <= 3; h++) {
                    s.set(cx + faces.getStepX() * d + right.getStepX() * w, f + h, cz + faces.getStepZ() * d + right.getStepZ() * w, Sculpt.AIR);
                }
            }
        }
    }

    /** The door that fills a car's way in, shut to begin with. */
    public static void carDoor(Site site, Sculpt s, String id, int cx, int cz, int floor, Direction faces) {
        Direction right = faces.getCounterClockWise();
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        for (int w = -1; w <= 1; w++) {
            for (int h = 0; h <= 3; h++) {
                BlockPos p = new BlockPos(cx + faces.getStepX() * 3 + right.getStepX() * w, floor + 1 + h, cz + faces.getStepZ() * 3 + right.getStepZ() * w);
                cells.add(p);
                s.set(p.getX(), p.getY(), p.getZ(), Onb.DOOR);
            }
        }
        site.doors.put(id, new Site.Door(id, cells, Onb.DOOR, true));
    }

    /**
     * The weapon shrine: its box, facing this way, with the hammer that updates on your left as you stand before it and the reels that gamble on your right. Seven blocks wide and three deep.
     *
     * @param floor what lies under the three of them
     */
    public static void weaponShrine(Site site, Sculpt s, int x, int feet, int z, Direction faces, Block floor) {
        Direction left = faces.getClockWise();
        for (int w = -3; w <= 3; w++) for (int d = -1; d <= 1; d++) s.set(x + left.getStepX() * w + faces.getStepX() * d, feet - 1, z + left.getStepZ() * w + faces.getStepZ() * d, floor);
        BlockPos box = new BlockPos(x, feet, z);
        machine(s, box, faces, "reroll_shrine");
        machine(s, box.relative(left, ShrinePlate.ASIDE), faces, "shrine_update");
        machine(s, box.relative(left, -ShrinePlate.ASIDE), faces, "shrine_gamble");
        site.shrine = box;
        site.camera("weapon_shrine", x + 0.5 + faces.getStepX() * 6 + left.getStepX() * 1.5, feet + 2.8, z + 0.5 + faces.getStepZ() * 6 + left.getStepZ() * 1.5, x + 0.5, feet + 1, z + 0.5);
    }

    /** Digs the ground free in front of a chest where a dune or a bank of snow runs down to it, so that there is room to stand and for what comes out. */
    public static void chestFront(Sculpt s, int x, int feet, int z, Direction faces) {
        for (int far = 2; far <= 3; far++) for (int side = -1; side <= 1; side++) {
            BlockPos p = new BlockPos(x, feet, z).relative(faces, far).relative(faces.getClockWise(), side);
            if (s.v.isAir(p.getX(), feet + 2, p.getZ())) s.clear(p.getX(), feet, p.getZ(), p.getX(), feet + 1, p.getZ());
        }
    }

    private static void machine(Sculpt s, BlockPos at, Direction faces, String id) {
        Block block = ours(id);
        s.set(at.getX(), at.getY(), at.getZ(), block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, faces));
        ShrineModule.PART.get().around(((ShrineBlock) block).shrine(), faces, at, p -> s.v.isAir(p.getX(), p.getY(), p.getZ()), (p, part) -> s.set(p.getX(), p.getY(), p.getZ(), part));
    }

    private static Block ours(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(com.killclaude.KcIds.id(id));
    }

    private static void backPortal(Site site, String id, int cx, int cz, int feet) {
        site.portals.add(new Site.Portal(id, Site.box(cx - 2, feet, cz - 2, cx + 2, feet + 2, cz + 2), true, "back"));
    }

    /** Where a wing starts: the lift behind you, one way on. The room is round, 21 across. */
    public static void lobby(Site site, Sculpt s, int cx, int cz, int feet, Direction on, @org.jetbrains.annotations.Nullable String sign) {
        Space.build(s, Sdf.cylinder(cx + 0.5, cz + 0.5, 10.3, feet, feet + 9), Space.dome(cx + 0.5, cz + 0.5, 10.3, feet + 4, 6), feet, Space.Bays.round(cx + 0.5, cz + 0.5, 12));
        int bx = cx - on.getStepX() * 5, bz = cz - on.getStepZ() * 5;
        car(s, bx, bz, feet - 1, on);
        backPortal(site, "start_back", bx, bz, feet);
        site.arrival("in", cx + 0.5 + on.getStepX() * 2, feet, cz + 0.5 + on.getStepZ() * 2, on.toYRot());
        Direction side = on.getClockWise();
        // Newer branches have floating text instead.
        if (sign != null) s.sign(cx + on.getStepX() * 7 + side.getStepX() * 4, feet, cz + on.getStepZ() * 7 + side.getStepZ() * 4, on.getOpposite(), sign, 4);
        Onb.planter(s, cx - side.getStepX() * 7 - 1, feet, cz - side.getStepZ() * 7 - 1, cx - side.getStepX() * 7 + 1, cz - side.getStepZ() * 7 + 1);
        Onb.planter(s, cx + side.getStepX() * 7 - 1, feet, cz + side.getStepZ() * 7 - 1, cx + side.getStepX() * 7 + 1, cz + side.getStepZ() * 7 + 1);
    }

    /** Where a wing ends: the wool on its stand, a chest, and a lift back. {@code out} is the way you came in from. */
    public static void woolRoom(Site site, Sculpt s, String wing, int cx, int cz, int feet, Direction out) {
        Space.build(s, Sdf.cylinder(cx + 0.5, cz + 0.5, 10.3, feet, feet + 9), Space.dome(cx + 0.5, cz + 0.5, 10.3, feet + 4, 6), feet, Space.Bays.round(cx + 0.5, cz + 0.5, 12));
        int bx = cx - out.getStepX() * 5, bz = cz - out.getStepZ() * 5;
        car(s, bx, bz, feet - 1, out);
        backPortal(site, "end_back", bx, bz, feet);
        int px = cx + out.getStepX() * 3, pz = cz + out.getStepZ() * 3;
        WoolStand.build(site, s, wing, px, feet, pz, out);
        Direction side = out.getClockWise();
        site.supply("wool", cx + side.getStepX() * 7, feet, cz + side.getStepZ() * 7, side.getOpposite());
        Onb.planter(s, cx - side.getStepX() * 7 - 1, feet, cz - side.getStepZ() * 7 - 1, cx - side.getStepX() * 7 + 1, cz - side.getStepZ() * 7 + 1);
    }

    public static BlockState anchorBlock() {
        return com.killclaude.rooms.block.RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState();
    }

    /** A Hookshot anchor on a chain from the ceiling, with a lamp over it so it is found from across a room. */
    public static void anchor(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, anchorBlock());
        s.set(x, y + 1, z, s.look.light);
        for (int up = y + 2; up < y + 40 && s.v.isOpen(x, up, z); up++) s.set(x, up, z, Blocks.CHAIN);
    }

    /** A low block to stand behind in a fight. */
    public static void cover(Sculpt s, int x, int feet, int z) {
        s.box(x - 1, feet, z, x + 1, feet + 1, z, s.look.cover);
        s.set(x, feet + 1, z, s.look.dark);
    }

    // ---- Machines -------------------------------------------------------------------------------

    /** A driven deck, one block thick, whose top is flush with a floor at {@code feet}. */
    public static void deck(Site site, Sculpt s, String id, int x0, int z0, int x1, int z1, int feet, KinematicMover.Path path) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                // It takes the place of a floor that may be one block thick, and then leaves.
                if (s.v.isFull(x, feet - 1, z) && s.v.isAir(x, feet - 2, z)) s.set(x, feet - 2, z, s.look.dark);
                s.set(x, feet - 1, z, rim ? s.look.deckRim.at(x, feet - 1, z, s.seed, s.depth) : s.look.deck.at(x, feet - 1, z, s.seed, s.depth));
            }
        }
        s.set((x0 + x1) / 2, feet - 1, (z0 + z1) / 2, s.look.light);
        site.body(new Site.Body(id, new BlockPos(x0, feet - 1, z0), new BlockPos(x1, feet - 1, z1), DECK_MASS, path, null, null));
    }

    /** A deck that rises {@code rise} and comes back. */
    public static void lift(Site site, Sculpt s, String id, int x0, int z0, int x1, int z1, int feet, int rise, double speed, double dwell) {
        // A hair above the floor it left, so its underside never grinds on what is below.
        lift(site, s, id, x0, z0, x1, z1, feet, 0.05, rise, speed, dwell);
    }

    /** A {@link #lift} that stops {@code rest} above the floor at the bottom: 0 for one that crates are pushed onto, over a hole. */
    public static void lift(Site site, Sculpt s, String id, int x0, int z0, int x1, int z1, int feet, double rest, int rise, double speed, double dwell) {
        deck(site, s, id, x0, z0, x1, z1, feet, KinematicMover.shuttle(new Vec3(0, rest, 0), new Vec3(0, rise, 0), speed, dwell));
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        site.link(cx, feet, cz, cx, feet + rise, cz);
    }

    /** A deck that runs {@code travel} blocks and comes back, stopping just short of both docks. */
    public static void shuttle(Site site, Sculpt s, String id, int x0, int z0, int x1, int z1, int feet, Direction dir, int travel, double speed, double dwell) {
        Vec3 way = new Vec3(dir.getStepX(), 0, dir.getStepZ());
        deck(site, s, id, x0, z0, x1, z1, feet, KinematicMover.shuttle(way.scale(0.2), way.scale(travel - 0.2), speed, dwell));
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        site.link(cx, feet, cz, cx + dir.getStepX() * travel, feet, cz + dir.getStepZ() * travel);
    }

    /** A disc ten blocks in radius with three bites out of it, turning. */
    public static void turntable(Site site, Sculpt s, String id, int cx, int cz, int feet, double spin) {
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 10.4, feet - 1, feet - 1), (x, y, z, seed, depth) -> {
            double dx = x - cx, dz = z - cz, r = Math.hypot(dx, dz), a = (Math.atan2(dz, dx) / (Math.PI * 2) + 1) * 3;
            if (r > 4.6 && Math.abs(a - Math.round(a)) < 0.14) return Sculpt.AIR;
            if (r < 1) return s.look.light;
            return r > 9.3 || r > 3.6 && r < 4.7 ? s.look.deckRim.at(x, y, z, seed, depth) : s.look.deck.at(x, y, z, seed, depth);
        });
        site.body(new Site.Body(id, new BlockPos(cx - 10, feet - 1, cz - 10), new BlockPos(cx + 10, feet - 1, cz + 10), DECK_MASS, KinematicMover.turntable(Vec3.ZERO, spin), null, null));
    }

    public static void crate(Site site, Sculpt s, String id, int x, int y, int z) {
        s.set(x, y, z, com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get().defaultBlockState());
        site.body(new Site.Body(id, new BlockPos(x, y, z), new BlockPos(x, y, z), CRATE_MASS, null, null, null));
    }

    /**
     * A floor plate three across that a crate holds down. Players are too light for it, on purpose. Once pressed it
     * stays pressed: a crate that rolls off later locks nobody out.
     *
     * @param cx,cz its middle
     * @param on    called again when a run is opened that was left, so it may only set things as they are with the plate down
     */
    public static void plate(Site site, Sculpt s, String id, int cx, int feet, int cz, java.util.function.Consumer<com.killclaude.rooms.level.LiveSite> on) {
        s.box(cx - 2, feet - 1, cz - 2, cx + 2, feet - 1, cz + 2, s.look.dark);
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, Blocks.CHISELED_COPPER);
        BlockState lit = s.look.light;
        site.stage(id + "_lit", o -> o.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, lit));
        site.catchPlate(cx, feet, cz);
        site.sensors.add(new Site.Sensor(id, Site.box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1), false, CRATE_MASS * 0.8, live -> {
            if (!live.facts().mark("plate", id)) return;
            live.stage(id + "_lit");
            live.sound(new BlockPos(cx, feet, cz), net.minecraft.sounds.SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.2f, 0.6f);
            on.accept(live);
        }, null));
        site.onSetup.add(live -> {
            if (!live.facts().has("plate", id)) return;
            live.stage(id + "_lit");
            on.accept(live);
        });
    }

    /**
     * A plate like {@link #plate} that is down only while a crate rests on it: when the crate leaves, it comes up half a second
     * later and its light goes out. Players are too light for it too. What it works is a {@link #heldDoor}.
     */
    public static void heldPlate(Site site, Sculpt s, String id, int cx, int feet, int cz) {
        HeldPlates.plate(site, s, id, cx, feet, cz);
    }

    /**
     * Makes a door open while every one of these {@link #heldPlate held plates} is down, and shut again when one comes up. Once
     * somebody has gone through, it stays open and the plates stay lit for the rest of the run, so nobody is shut in behind it.
     * Not for a door that a fight locks as well.
     *
     * @param onward the way players go through it
     */
    public static void heldDoor(Site site, String door, Direction onward, String... plates) {
        HeldPlates.door(site, door, onward, java.util.List.of(plates));
    }

    /**
     * A door that is open only while its {@link #heldPlate held plates} are down, and shuts again behind whoever went through: for a
     * locker, not for the way on. It shuts nobody in and waits for a crate in the doorway.
     *
     * @param inward from the room into what it shuts
     * @param depth  how far that goes, in blocks
     */
    public static void heldGate(Site site, String door, Direction inward, int depth, String... plates) {
        HeldPlates.gate(site, door, inward, depth, java.util.List.of(plates));
    }

    /** A button on a wall that puts a room's crates back. */
    public static void reset(Site site, Sculpt s, String prefix, int x, int y, int z, Direction faces) {
        s.set(x - faces.getStepX(), y, z - faces.getStepZ(), s.look.stand);
        s.set(x, y, z, Sculpt.facing(Blocks.BIRCH_BUTTON, faces));
        s.wallSign(x, y + 1, z, faces, "killclaude.sign.reset", 2);
        site.interacts.add(new Site.Interact("reset_" + prefix, new BlockPos(x, y, z), (live, player) -> live.resetBodies(prefix)));
    }

    // ---- Dressing -------------------------------------------------------------------------------

    /** A glass specimen tank. {@code content} 0 plant, 1 water, 2 empty and broken. */
    public static void tank(Sculpt s, int cx, int cz, int feet, int height, int content) {
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 2.4, feet, feet), s.look.dark);
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 2.4, feet + height, feet + height), s.look.dark);
        Sdf glass = Sdf.cylinder(cx + 0.5, cz + 0.5, 2.4, feet + 1, feet + height - 1);
        Block in = content == 1 ? Blocks.WATER : Blocks.AIR;
        s.fill(glass, (x, y, z, seed, depth) -> {
            boolean edge = Math.hypot(x - cx, z - cz) > 1.5;
            if (!edge) return in.defaultBlockState();
            return content == 2 && Noise.at(seed, x, y / 1.5, z) < 0.55 ? Sculpt.AIR : Blocks.GLASS.defaultBlockState();
        });
        s.set(cx, feet, cz, s.look.light);
        s.set(cx, feet + height, cz, s.look.light);
        if (content == 0) {
            s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 1.6, feet + 1, feet + 1), Onb.MOSS);
            s.set(cx, feet + 2, cz, Blocks.FLOWERING_AZALEA);
            s.set(cx + 1, feet + 2, cz, Blocks.FERN);
        } else if (content == 1) {
            for (int y = feet + 1; y < feet + height - 1; y++) s.set(cx, y, cz, y == feet + height - 2 ? Blocks.KELP : Blocks.KELP_PLANT);
        } else {
            Onb.rubble(s, cx, cz, 5, feet, feet - 1, 0.5);
        }
    }

    /** A fat pipe between two points with collars. */
    public static void pipe(Sculpt s, Vec3 a, Vec3 b, double r) {
        s.fill(Sdf.capsule(a, b, r), s.look.rim);
        double len = a.distanceTo(b);
        for (double t = 6; t < len - 2; t += 10) s.fill(Sdf.sphere(a.x + (b.x - a.x) * t / len, a.y + (b.y - a.y) * t / len, a.z + (b.z - a.z) * t / len, r + 0.6), s.look.dark);
    }

    /** Glowing water at the bottom of a drop, so the depth reads. */
    public static void pool(Sculpt s, Sdf hall, int bottom) {
        double[] b = hall.bounds();
        for (int x = (int) Math.floor(b[0]); x <= b[3]; x++) {
            for (int z = (int) Math.floor(b[2]); z <= b[5]; z++) {
                if (hall.at(x + 0.5, bottom + 0.5, z + 0.5) > 0) continue;
                s.set(x, bottom - 1, z, s.roll(x, 0, z, 90) < 0.06 ? s.look.light : Blocks.STONE.defaultBlockState());
                s.set(x, bottom, z, Blocks.WATER);
                s.set(x, bottom + 1, z, Blocks.WATER);
            }
        }
    }

    /** A platform clipped to the hall it is in: two thick, with a bright edge. */
    public static void platform(Sculpt s, Sdf hall, Sdf plan, int feet) {
        double[] b = plan.bounds();
        for (int x = (int) Math.floor(b[0]); x <= b[3]; x++) {
            for (int z = (int) Math.floor(b[2]); z <= b[5]; z++) {
                if (plan.at(x + 0.5, feet - 0.5, z + 0.5) > 0 || hall.at(x + 0.5, feet - 0.5, z + 0.5) > 0.9) continue;
                boolean edge = false;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    double px = x + 0.5 + d.getStepX(), pz = z + 0.5 + d.getStepZ();
                    edge |= plan.at(px, feet - 0.5, pz) > 0 && hall.at(px, feet - 0.5, pz) <= 0;
                }
                s.set(x, feet - 1, z, edge ? s.look.rim : s.look.floor);
                s.set(x, feet - 2, z, edge ? s.look.dark : s.look.fill);
            }
        }
    }

    public static List<String> ids(String... ids) {
        return List.of(ids);
    }
}
