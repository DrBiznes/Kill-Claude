package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import static com.killclaude.enemy.Asks.many;
import static com.killclaude.enemy.Asks.one;
import static com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell.BALLROOM;
import static com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell.BREAKFAST;
import static com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell.LOBBY;
import static com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell.SAUNA;
import static com.killclaude.rooms.content.cold_storage.built.ice_hotel.HotelShell.TOP;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.ConciergeEntity;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.ChandelierEntity.Look;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Ice Hotel, the branch in the tall building of Cold Storage (docs/layers/cold_storage/README.md §4b). The lift only goes up, and reception is on the
 * ground floor: the party goes down one floor at a time, by dropping a chandelier through every spot of thin floor.
 *
 * <p>A corridor with a chandelier too many, a breakfast room where the one there is runs on a rail, a ballroom with three on two rails that cross
 * ({@link HotelRings}), a sauna to rest in, and The Concierge in the lobby, whose floor doesn't last either.
 */
public final class IceHotel {
    private IceHotel() {}

    public static final String ID = "ice_hotel";
    public static final int CELLAR = LOBBY - 13, CAVE = CELLAR - 13;

    /** The lobby inside its walls, and everything under it. The tower stands in the south-east corner of the lobby. */
    private static final int WEST = -113, EAST = -89, NORTH = -48, SOUTH = -20, TOWER_X = -95, TOWER_Z = -26;
    /** The floors over it. */
    private static final int WEST2 = -110, EAST2 = -92, NORTH2 = -45, SOUTH2 = -23;
    private static final AABB CAR_DOWN = box(-92, LOBBY, -23, -90, LOBBY + 2, -21), CAR_UP = box(-92, TOP, -23, -90, TOP + 2, -21);
    private static final Vec3 MIDDLE = new Vec3(-100.5, 0, -34.5);

    // The corridor.
    private static final BlockPos DECOY = new BlockPos(-101, TOP, -33), WAY_DOWN = new BlockPos(-101, TOP, -39);
    // The breakfast room: three places on a rail, from where it hangs at first to over the thin floor.
    public static final List<BlockPos> RAIL = List.of(new BlockPos(-96, BREAKFAST, -30), new BlockPos(-102, BREAKFAST, -30), new BlockPos(-107, BREAKFAST, -30));
    public static final BlockPos RAIL_CRANK = new BlockPos(-104, BREAKFAST + 1, -26);
    // The ballroom.
    public static final List<BlockPos> PLACES = List.of(new BlockPos(-107, BALLROOM, -42), new BlockPos(-101, BALLROOM, -42), new BlockPos(-101, BALLROOM, -36), new BlockPos(-107, BALLROOM, -36),
            new BlockPos(-95, BALLROOM, -36), new BlockPos(-95, BALLROOM, -30), new BlockPos(-101, BALLROOM, -30));
    public static final BlockPos[] CRANKS = {new BlockPos(-104, BALLROOM + 1, -39), new BlockPos(-98, BALLROOM + 1, -33)};
    private static final Look[] LOOKS = {Look.ROSE, Look.GOLD, Look.SKY};
    private static final Block[] RIMS = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLUE_CONCRETE};
    private static final Block[] PANES = {Blocks.RED_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS};
    public static final BlockPos CHUTE = new BlockPos(-101, SAUNA, -38);
    // Where chandeliers hang on every floor of the last fight.
    private static final int[] LAST_X = {-107, -95};
    private static final int LAST_Z = -35;
    private static final int[][] PILLARS = {{-106, -44}, {-97, -44}, {-106, -26}, {-98, -26}};

    public static void build(Site site, Sculpt s) {
        // Before the porch, which has a window of its own in this wall.
        dress(s, WEST, EAST, NORTH, SOUTH, LOBBY, LOBBY + 9, Blocks.SMOOTH_QUARTZ, Blocks.DARK_OAK_PLANKS);
        way(site, s);
        corridor(site, s);
        breakfast(site, s);
        ballroom(site, s);
        sauna(site, s);
        lobby(site, s);
        under(site, s);
        reception(site);

        site.camera("hotel_porch", -82.5, LOBBY + 2, -30.5, -95, LOBBY + 2, -36);
        site.camera("hotel_top", -100.5, TOP + 2.2, -27, -101, TOP + 1, -41);
        site.camera("hotel_breakfast", -93, BREAKFAST + 6, -44, -104, BREAKFAST, -29);
        site.camera("hotel_ballroom", -109, BALLROOM + 6.5, -24, -99, BALLROOM, -39);
        site.camera("hotel_sauna", -93, SAUNA + 3, -28, -104, SAUNA, -38);
        site.camera("hotel_lobby", -90, LOBBY + 7, -28, -104, LOBBY, -44);
        site.camera("hotel_cellar", -90, CELLAR + 7, -22, -104, CELLAR, -42);
        site.camera("hotel_cave", -90, CAVE + 7, -22, -102, CAVE, -48);
        site.slots.add(ID);
        site.buildings.put(ID, new Site.Building(ID, List.of(box(-118, CAVE - 4, -66, -82, 134, -14)), box(-79, LOBBY, -36, -78, LOBBY + 2, -32)));
        site.mapInsides.add(box(-118, CAVE - 4, -66, -82, 134, -14));
        site.onSetup.add(live -> live.memory().put(ID, new Rooms(live)));
        site.hints(ID).step("corridor", live -> !live.facts().has(ID, "floor_1")).step("breakfast", live -> !live.facts().has(ID, "floor_2"))
                .step("ballroom", live -> !live.facts().has(ID, "floor_3")).step("boss", live -> !live.isCleared("hotel_boss")).step("wool", live -> true);
    }

    public static Rooms of(LiveSite live) {
        return (Rooms) live.memory().get(ID);
    }

    // ---- Blocks ----------------------------------------------------------------------------------------

    /** The portico as a warm porch with a look into the lobby, a passage to the tower, and the lift that only knows one floor. */
    private static void way(Site site, Sculpt s) {
        int feet = LOBBY;
        for (int z : new int[] {-40, -28}) s.box(-86, feet, z, -81, feet + 7, z, Blocks.PACKED_ICE);
        s.box(-81, feet, -40, -81, feet + 7, -28, Blocks.PACKED_ICE);
        for (int z : new int[] {-39, -29}) s.box(-81, feet + 1, z, -81, feet + 4, z, Blocks.OCHRE_FROGLIGHT);
        s.clear(-86, feet, -39, -82, feet + 7, -29);
        s.box(-86, feet - 1, -39, -82, feet - 1, -29, Blocks.SMOOTH_QUARTZ);
        s.box(-86, feet - 1, -36, -82, feet - 1, -32, Blocks.RED_WOOL);
        Halls.gate(site, s, "gate_" + ID, -81, feet, -34, Direction.EAST, true);
        site.arrival("gate_" + ID, -76.5, feet, -33.5, -90);
        site.arrival("in_" + ID, -83.5, feet, -33.5, 90);
        site.labels.put("gate_" + ID, new Vec3(-79.5, feet + 6, -33.5));
        // The lobby, behind glass: reception is right there, and shut.
        s.box(-88, feet, -40, -87, feet + 7, -28, Blocks.PACKED_ICE);
        s.box(-88, feet + 1, -38, -87, feet + 4, -30, Blocks.GLASS);
        for (int z : new int[] {-39, -29}) s.box(-87, feet + 1, z, -87, feet + 4, z, Blocks.OCHRE_FROGLIGHT);
        s.box(-86, feet + 7, -34, -86, feet + 7, -34, Blocks.STRIPPED_SPRUCE_LOG);
        s.hangingSign(-86, feet + 6, -34, Direction.EAST, "killclaude.sign.ice_hotel.reception", 4);

        // To the tower, along the outside of the lobby.
        s.box(-88, feet - 1, -28, -82, feet + 5, -19, Blocks.PACKED_ICE);
        s.clear(-86, feet, -29, -84, feet + 3, -21);
        s.box(-86, feet - 1, -29, -84, feet - 1, -21, Blocks.RED_WOOL);
        s.clear(-89, feet, -23, -84, feet + 3, -21);
        s.box(-89, feet - 1, -23, -86, feet - 1, -21, Blocks.RED_WOOL);
        s.box(-83, feet + 1, -27, -82, feet + 2, -21, Blocks.GLASS);
        for (int z : new int[] {-27, -22}) s.set(-85, feet + 4, z, Blocks.OCHRE_FROGLIGHT);
        car(s, feet);
        car(s, TOP);
        site.link(-91, feet, -22, -91, TOP, -22);
        site.arrival("hotel_street", -84.5, feet, -23.5, 180);
        site.arrival("hotel_top", -90.5, TOP, -27.5, 90);

        // Out of the tower into the top floor, over the roof terrace, in a box of glass.
        s.box(-94, TOP - 1, -32, -88, TOP + 5, -26, Blocks.PACKED_ICE);
        s.clear(-93, TOP, -30, -90, TOP + 3, -25);
        s.box(-93, TOP - 1, -30, -90, TOP - 1, -25, Blocks.RED_WOOL);
        s.box(-89, TOP + 1, -30, -88, TOP + 2, -28, Blocks.GLASS);
        s.set(-91, TOP + 4, -28, Blocks.OCHRE_FROGLIGHT);
        s.clear(-97, TOP, -29, -93, TOP + 2, -27);
        s.box(-97, TOP - 1, -29, -93, TOP - 1, -27, Blocks.RED_WOOL);
        site.door("hotel_lift", -94, TOP, -29, -94, TOP + 2, -27, Blocks.DARK_OAK_PLANKS.defaultBlockState(), false);
    }

    /** The lift's car, as it stands on both ends of its way. {@link Rooms} takes whoever stands in it to the other. */
    private static void car(Sculpt s, int feet) {
        s.box(-93, feet - 1, -24, -89, feet - 1, -20, Blocks.POLISHED_DEEPSLATE);
        s.box(-92, feet - 1, -23, -90, feet - 1, -21, Blocks.OCHRE_FROGLIGHT);
        s.clear(-93, feet, -24, -89, feet + 3, -20);
        s.box(-93, feet + 4, -24, -89, feet + 4, -20, Blocks.POLISHED_DEEPSLATE);
        s.set(-91, feet + 4, -22, Blocks.OCHRE_FROGLIGHT);
        for (int x : new int[] {-93, -89}) for (int z : new int[] {-24, -20}) s.box(x, feet, z, x, feet + 3, z, Blocks.CHISELED_DEEPSLATE);
    }

    private static void corridor(Site site, Sculpt s) {
        int feet = TOP;
        // Rooms on both sides that nobody has checked out of.
        for (int side : new int[] {-107, -97}) s.box(side, feet, -42, side + 2, feet + 6, -26, Frost.TIMBER);
        s.clear(-97, feet, -29, -95, feet + 2, -27);
        for (int z : new int[] {-41, -37, -33}) {
            for (int x : new int[] {-105, -97}) {
                s.box(x, feet, z, x, feet + 1, z, Blocks.DARK_OAK_PLANKS);
                s.set(x, feet + 2, z, Blocks.OCHRE_FROGLIGHT);
            }
        }
        s.box(-104, feet - 1, -42, -98, feet - 1, -26, Blocks.SPRUCE_PLANKS);
        s.box(-102, feet - 1, -42, -100, feet - 1, -26, Blocks.RED_WOOL);
        rail(s, List.of(DECOY), feet + 6);
        rail(s, List.of(WAY_DOWN), feet + 6);
        rim(s, DECOY, Blocks.GRAY_WOOL, null);
        thin(site, s, 1, WAY_DOWN, Blocks.IRON_BLOCK, Blocks.LIGHT_BLUE_STAINED_GLASS);
        grate(site, s, "hotel_grate_1", WAY_DOWN);
        for (BlockPos p : List.of(DECOY, WAY_DOWN)) winch(s, new BlockPos(-105, feet + 1, p.getZ() + 2), Direction.EAST);
        // Said once, where you come out of the lift: nothing else in the hotel says how to get down.
        s.text(-99, feet, -28, "killclaude.text.ice_hotel.chandelier");

        List<Site.Spawn> spawns = List.of(ground(-103, feet, -28), ground(-100, feet, -27), ground(-99, feet, -30), ground(-103, feet, -31));
        site.fights.add(new Site.Fight("hotel_corridor", box(-104, feet, -42, -98, feet + 3, -35), List.of("hotel_lift"), List.of("hotel_grate_1"), spawns, 6, 1, false, null, null)
                .only("token"));
    }

    private static void breakfast(Site site, Sculpt s) {
        int feet = BREAKFAST;
        floor(s, feet, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD);
        dress(s, WEST2, EAST2, NORTH2, SOUTH2, feet, feet + 8, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_PLANKS);
        snow(s, WAY_DOWN.getX(), feet, WAY_DOWN.getZ());
        // The buffet along the north wall, and tables on both sides of where you land.
        s.box(-108, feet, -45, -94, feet, -44, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {-107, -104, -98, -95}) s.set(x, feet + 1, -45, x % 2 == 0 ? Blocks.CAKE : Blocks.LANTERN);
        for (int[] table : new int[][] {{-108, -37}, {-94, -39}}) {
            s.set(table[0], feet, table[1], Blocks.STRIPPED_SPRUCE_LOG);
            s.box(table[0] - 1, feet + 1, table[1] - 1, table[0] + 1, feet + 1, table[1] + 1, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        }
        rail(s, RAIL, feet + 8);
        for (BlockPos stop : RAIL.subList(0, 2)) rim(s, stop, Blocks.GRAY_WOOL, null);
        thin(site, s, 2, RAIL.get(2), Blocks.IRON_BLOCK, Blocks.LIGHT_BLUE_STAINED_GLASS);
        grate(site, s, "hotel_grate_2", RAIL.get(2));
        crank(s, RAIL_CRANK, Blocks.POLISHED_DEEPSLATE);
        site.interacts.add(new Site.Interact("hotel_rail", RAIL_CRANK, (live, player) -> of(live).turnRail()));
        s.text(RAIL_CRANK.getX(), RAIL_CRANK.getY(), RAIL_CRANK.getZ(), "killclaude.text.ice_hotel.rail");

        List<Site.Spawn> spawns = List.of(ground(-108, feet, -41), ground(-95, feet, -42), ground(-105, feet, -34), ground(-97, feet, -34), ground(-102, feet, -31), ground(-98, feet, -29));
        site.fights.add(new Site.Fight("hotel_breakfast", box(WEST2, feet, NORTH2, EAST2, feet + 3, SOUTH2), List.of("hotel_lift"), List.of("hotel_grate_2"), spawns, 11, 2, false, null, null)
                .without(Tag.FIXED).wave(many(Tag.FODDER, Tag.GROUND)).wave(many(Tag.FODDER, Tag.GROUND), one(Tag.NORMAL, Tag.GROUND)));
    }

    private static void ballroom(Site site, Sculpt s) {
        int feet = BALLROOM;
        for (int x = WEST2; x <= EAST2; x++) for (int z = NORTH2; z <= SOUTH2; z++) {
            if (!tower(x, z)) s.set(x, feet - 1, z, (x + z & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE);
        }
        dress(s, WEST2, EAST2, NORTH2, SOUTH2, feet, feet + 8, Blocks.RED_WOOL, Blocks.SMOOTH_QUARTZ);
        snow(s, RAIL.get(2).getX(), feet, RAIL.get(2).getZ());
        // Each rail in its own colour, and in its middle the crank that turns it.
        for (int rail = 0; rail < 2; rail++) {
            Block colour = rail == 0 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_OXIDIZED_COPPER;
            int[] round = HotelRings.RAILS[rail];
            for (int i = 0; i < 4; i++) line(s, PLACES.get(round[i]), PLACES.get(round[(i + 1) % 4]), feet + 8, colour);
            crank(s, CRANKS[rail], colour);
            BlockPos c = CRANKS[rail];
            for (Direction d : Direction.Plane.HORIZONTAL) s.set(c.getX() + d.getStepX(), feet - 1, c.getZ() + d.getStepZ(), colour);
            int turned = rail;
            site.interacts.add(new Site.Interact("hotel_crank_" + rail, c, (live, player) -> of(live).turnRing(turned)));
            s.text(c.getX(), c.getY(), c.getZ(), "killclaude.text.ice_hotel.ring");
        }
        s.set(PLACES.get(2).getX(), feet + 8, PLACES.get(2).getZ(), Blocks.GOLD_BLOCK);
        for (int place = 0; place < HotelRings.PLACES; place++) {
            int whose = HotelRings.GOAL.indexOf(place);
            if (whose < 0) rim(s, PLACES.get(place), Blocks.LIGHT_GRAY_CONCRETE, null);
            else {
                rim(s, PLACES.get(place), RIMS[whose], null);
                pane(site, s, "hotel_floor_3_" + whose, PLACES.get(place), PANES[whose]);
                grate(site, s, "hotel_grate_3_" + whose, PLACES.get(place));
            }
        }
        List<Site.Spawn> spawns = List.of(ground(-109, feet, -33), ground(-98, feet, -44), ground(-93, feet, -43), ground(-104, feet, -33), ground(-98, feet, -39), ground(-97, feet, -27));
        site.fights.add(new Site.Fight("hotel_ballroom", box(WEST2, feet, NORTH2, EAST2, feet + 3, SOUTH2), List.of("hotel_lift"),
                List.of("hotel_grate_3_0", "hotel_grate_3_1", "hotel_grate_3_2"), spawns, 15, 2, false, null, live -> of(live).ballOver())
                .without(Tag.FIXED).wave(many(Tag.FODDER, Tag.GROUND)).wave(many(Tag.FODDER, Tag.GROUND), one(Tag.HEAVY, Tag.GROUND)));
    }

    private static void sauna(Site site, Sculpt s) {
        int feet = SAUNA;
        floor(s, feet, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS);
        for (int goal : HotelRings.GOAL) snow(s, PLACES.get(goal).getX(), feet, PLACES.get(goal).getZ());
        // Warm wood on every wall, benches in two steps, and stones on a fire.
        for (int x = WEST2; x <= EAST2; x++) for (int z = NORTH2; z <= SOUTH2; z++) {
            boolean edge = x == WEST2 || x == EAST2 || z == NORTH2 || z == SOUTH2;
            if (edge && !tower(x, z)) s.box(x, feet, z, x, feet + 4, z, Frost.TIMBER);
        }
        s.box(-109, feet, -44, -109, feet + 1, -24, Blocks.STRIPPED_SPRUCE_WOOD);
        s.box(-108, feet, -44, -108, feet, -24, Blocks.STRIPPED_SPRUCE_WOOD);
        s.box(-107, feet, -25, -105, feet, -24, Blocks.BRICKS);
        s.set(-106, feet + 1, -25, Blocks.CAMPFIRE);
        for (int z : new int[] {-41, -35, -29}) for (int x : new int[] {-104, -98}) s.set(x, feet + 5, z, Blocks.OCHRE_FROGLIGHT);
        site.supply("hotel_sauna_1", -106, feet, -35, Direction.EAST, SupplyKind.SUPPLY);
        site.supply("hotel_sauna_2", -97, feet, -34, Direction.WEST, SupplyKind.SUPPLY);

        // The laundry chute, with a rim to stop at and glass round it: look before you leap.
        int x = CHUTE.getX(), z = CHUTE.getZ();
        s.box(x - 3, feet - 1, z - 3, x + 3, feet - 1, z + 3, Blocks.GLASS);
        s.box(x - 2, feet - 1, z - 2, x + 2, feet - 1, z + 2, Blocks.RED_WOOL);
        s.clear(x - 1, feet - 1, z - 1, x + 1, feet - 1, z + 1);
        for (int side : new int[] {-2, 2}) {
            s.box(x - 2, feet, z + side, x + 2, feet, z + side, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
            s.box(x + side, feet, z - 2, x + side, feet, z + 2, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        }
        s.set(x, feet + 5, z, Blocks.STRIPPED_SPRUCE_LOG);
        s.hangingSign(x, feet + 4, z, Direction.SOUTH, "killclaude.sign.ice_hotel.chute", 4);
        site.sensors.add(new Site.Sensor("hotel_sauna", box(WEST2, feet, NORTH2, EAST2, feet + 3, SOUTH2), true, 1000, live -> live.facts().mark(ID, "sauna"), null));
    }

    private static void lobby(Site site, Sculpt s) {
        int feet = LOBBY;
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) {
            if (tower(x, z)) continue;
            s.set(x, feet - 1, z, (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_BLUE_TERRACOTTA);
            s.set(x, feet - 2, z, Blocks.PACKED_ICE);
        }
        s.box(-102, feet - 1, NORTH, -100, feet - 1, SOUTH, Blocks.RED_WOOL);
        // The desk, against the north wall, with everybody's keys behind it.
        s.box(-105, feet, NORTH, -97, feet + 5, NORTH, Frost.TIMBER);
        for (int x = -104; x <= -98; x++) for (int y = feet + 2; y <= feet + 4; y++) s.set(x, y, NORTH, (x + y & 1) == 0 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
        last(site, s, 1, feet, feet + 10);
        site.stage("hotel_lobby_gone", o -> {
            for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) if (!tower(x, z)) o.clear(x, feet - 2, z, x, feet - 1, z);
        });
    }

    /** The cellar and the cave under the lobby, as wide as it is. */
    private static void under(Site site, Sculpt s) {
        s.box(WEST - 3, CAVE - 3, NORTH - 3, EAST + 3, LOBBY - 3, SOUTH + 3, Blocks.PACKED_ICE);
        s.box(WEST - 3, LOBBY - 2, NORTH - 3, WEST - 1, LOBBY - 1, SOUTH + 3, Blocks.PACKED_ICE);

        // The cellar: bricks, barrels, and four pillars that carried the lobby.
        s.box(WEST - 1, CELLAR - 2, NORTH - 1, EAST + 1, LOBBY - 3, SOUTH + 1, Blocks.STONE_BRICKS);
        s.clear(WEST, CELLAR, NORTH, EAST, LOBBY - 3, SOUTH);
        s.box(WEST, CELLAR - 1, NORTH, EAST, CELLAR - 1, SOUTH, Blocks.SPRUCE_PLANKS);
        lights(s, CELLAR);
        for (int[] at : PILLARS) {
            s.box(at[0], CELLAR, at[1], at[0] + 1, LOBBY - 4, at[1] + 1, Blocks.STONE_BRICKS);
            s.box(at[0], LOBBY - 3, at[1], at[0] + 1, LOBBY - 3, at[1] + 1, Blocks.CHISELED_STONE_BRICKS);
        }
        last(site, s, 2, CELLAR, LOBBY - 3);
        site.stage("hotel_cellar_gone", o -> o.clear(WEST, CELLAR - 2, NORTH, EAST, CELLAR - 1, SOUTH));

        // The cave: clear ice, and what the hotel was cut from.
        s.box(WEST - 1, CAVE - 2, NORTH - 1, EAST + 1, CELLAR - 3, SOUTH + 1, Frost.GLACIER);
        s.clear(WEST, CAVE, NORTH, EAST, CELLAR - 3, SOUTH);
        s.box(WEST, CAVE - 1, NORTH, EAST, CAVE - 1, SOUTH, Blocks.PACKED_ICE);
        lights(s, CAVE);
        last(site, s, 3, CAVE, CELLAR - 3);

        // Its luggage room, where the wool is.
        s.box(-106, CAVE - 2, NORTH - 14, -96, CAVE + 8, NORTH - 1, Frost.GLACIER);
        s.clear(-104, CAVE, NORTH - 12, -98, CAVE + 6, NORTH - 1);
        s.box(-104, CAVE - 1, NORTH - 12, -98, CAVE - 1, NORTH - 1, Blocks.SPRUCE_PLANKS);
        for (int x : new int[] {-104, -98}) s.box(x, CAVE + 1, NORTH - 11, x, CAVE + 1, NORTH - 11, Blocks.OCHRE_FROGLIGHT);
        for (int x : new int[] {-104, -98}) s.set(x, CAVE, NORTH - 11, Blocks.DARK_OAK_PLANKS);
        s.set(-101, CAVE + 7, NORTH - 4, Blocks.OCHRE_FROGLIGHT);
        Halls.gate(site, s, "cage_" + ID, -101, CAVE, NORTH - 1, Direction.SOUTH, true);
        WoolStand.build(site, s, ID, -101, CAVE, NORTH - 8, Direction.SOUTH);

        // Down with the floor, and out with the wool.
        site.route(-101, LOBBY, -30, -101, CELLAR, -30);
        site.route(-101, CELLAR, -30, -101, CAVE, -30);
        site.route(-101, CAVE, NORTH - 5, -77, LOBBY, -34);
    }

    /** What every floor of the last fight has: a beam from wall to wall, two rims, and the winches by the walls. */
    private static void last(Site site, Sculpt s, int round, int feet, int beam) {
        BlockState across = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        s.box(WEST, beam - (round == 1 ? 1 : 0), LAST_Z, EAST, beam - (round == 1 ? 1 : 0), LAST_Z, across);
        for (int x : LAST_X) rim(s, new BlockPos(x, feet, LAST_Z), Blocks.GRAY_CONCRETE, null);
        winch(s, new BlockPos(WEST, feet + 1, LAST_Z), Direction.EAST);
        winch(s, new BlockPos(EAST, feet + 1, LAST_Z), Direction.WEST);
    }

    private static void reception(Site site) {
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int feet : new int[] {LOBBY, CELLAR, CAVE}) for (int[] at : new int[][] {{-109, -42}, {-93, -44}, {-109, -28}, {-102, -23}}) spawns.add(ground(at[0], feet, at[1]));
        // Not the corner with the tower: the lift goes from there.
        site.fights.add(new Site.Fight("hotel_boss", box(WEST, LOBBY, NORTH, EAST, LOBBY + 3, TOWER_Z - 1), List.of("hotel_lift"), List.of("cage_" + ID), spawns, 0, 1, true, null, null));
        site.arrival("boss_" + ID, -100.5, LOBBY, -27.5, 180);
        site.bosses.put("hotel_boss", new Site.Boss(EnemyEntities.CONCIERGE.id(), new Vec3(-100.5, LOBBY, -43.5), (live, boss) -> {
            ConciergeEntity concierge = (ConciergeEntity) boss;
            of(live).floor(concierge.round());
            concierge.setPerch(live.site.world(new Vec3(-95.5, CAVE, NORTH + 3.5)));
            concierge.setArena(new ConciergeEntity.Arena() {
                @Override
                public Vec3 centre(int round) {
                    return live.site.world(MIDDLE.add(0, feet(round), 0));
                }

                @Override
                public double halfX() {
                    return (EAST - WEST) / 2.0 - 1.2;
                }

                @Override
                public double halfZ() {
                    return (SOUTH - NORTH) / 2.0 - 1.8;
                }

                @Override
                public boolean isFree(Vec3 at) {
                    return free(at.subtract(Vec3.atLowerCornerOf(live.site.origin)), concierge.round());
                }

                @Override
                public List<Vec3> hanging() {
                    return of(live).hanging(concierge.round());
                }

                @Override
                public void begin(int round) {
                    of(live).floor(round);
                }
            });
        }, (live, round) -> live.run.say(Component.translatable("killclaude.boss.concierge.round" + round)), player -> {}));
    }

    public static int feet(int round) {
        return round == 1 ? LOBBY : round == 2 ? CELLAR : CAVE;
    }

    /** Whether something as wide as The Concierge fits there. */
    private static boolean free(Vec3 at, int round) {
        double half = 1.3;
        if (round == 1) return at.x + half < TOWER_X || at.z + half < TOWER_Z;
        if (round == 2) for (int[] p : PILLARS) if (at.x > p[0] - half && at.x < p[0] + 2 + half && at.z > p[1] - half && at.z < p[1] + 2 + half) return false;
        return true;
    }

    // ---- Parts -----------------------------------------------------------------------------------------

    /**
     * The inside of an outer wall: a niche in front of every window of {@link HotelShell}, stripes between them and panels below.
     * All four sides are where the room ends.
     */
    private static void dress(Sculpt s, int west, int east, int north, int south, int feet, int top, Block stripe, Block panel) {
        for (int x = west - 1; x <= east + 1; x++) for (int z = north - 1; z <= south + 1; z++) {
            boolean ends = x < west || x > east, sides = z < north || z > south;
            if (ends == sides || tower(x + 1, z + 1)) continue;
            // Windows are three wide and five apart, counted from the corner of the house.
            int along = ends ? z - (north - 2) : x - (west - 2), last = ends ? south + 2 - (north - 2) : east + 2 - (west - 2);
            int off = Math.floorMod(along - 4 + 2, 5) - 2, middle = along - off;
            boolean window = middle >= 4 && middle <= last - 4 && Math.abs(off) <= 1;
            for (int y = feet; y <= top; y++) {
                if (window && y >= feet + 2 && y <= Math.max(feet + 4, top - 2)) s.set(x, y, z, Sculpt.AIR);
                else if (y <= feet + 1) s.set(x, y, z, panel);
                else if (!window) s.set(x, y, z, stripe);
            }
        }
    }

    private static boolean tower(int x, int z) {
        return x >= TOWER_X && z >= TOWER_Z;
    }

    private static void floor(Sculpt s, int feet, Block one, Block other) {
        for (int x = WEST2; x <= EAST2; x++) for (int z = NORTH2; z <= SOUTH2; z++) if (!tower(x, z)) s.set(x, feet - 1, z, Math.floorMod(x, 4) == 0 ? other : one);
    }

    private static void lights(Sculpt s, int feet) {
        for (int z = NORTH + 3; z <= SOUTH - 3; z += 5) for (int x : new int[] {WEST - 1, EAST + 1}) s.box(x, feet + 3, z, x, feet + 5, z, Blocks.OCHRE_FROGLIGHT);
        for (int x = WEST + 4; x <= EAST - 4; x += 5) for (int z : new int[] {NORTH - 1, SOUTH + 1}) s.box(x, feet + 5, z, x, feet + 7, z, Blocks.OCHRE_FROGLIGHT);
    }

    /** Snow to land in, one deep. */
    private static void snow(Sculpt s, int x, int feet, int z) {
        disc(x, feet, z, 2.6).forEach(p -> s.set(p.getX(), p.getY(), p.getZ(), Blocks.SNOW_BLOCK));
    }

    private static List<BlockPos> disc(int x, int y, int z, double radius) {
        List<BlockPos> out = new ArrayList<>();
        int r = (int) Math.ceil(radius);
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (Math.hypot(a, b) <= radius) out.add(new BlockPos(x + a, y, z + b));
        return out;
    }

    /** The edge of what a chandelier covers, in the floor. */
    private static void rim(Sculpt s, BlockPos under, Block edge, Block inside) {
        for (BlockPos p : disc(under.getX(), under.getY() - 1, under.getZ(), 3.2)) {
            boolean in = Math.hypot(p.getX() - under.getX(), p.getZ() - under.getZ()) <= 2.3;
            if (in ? inside != null : true) s.set(p.getX(), p.getY(), p.getZ(), in ? inside : edge);
        }
    }

    /** A round of floor you can see through and a chandelier breaks. */
    private static void thin(Site site, Sculpt s, int nth, BlockPos under, Block edge, Block pane) {
        rim(s, under, edge, null);
        pane(site, s, "hotel_floor_" + nth, under, pane);
    }

    private static void pane(Site site, Sculpt s, String id, BlockPos under, Block pane) {
        round(site, s, id, disc(under.getX(), under.getY() - 1, under.getZ(), 2.3), pane.defaultBlockState());
    }

    /** What lies over it as long as the fight in this room isn't won. */
    private static void grate(Site site, Sculpt s, String id, BlockPos under) {
        round(site, s, id, disc(under.getX(), under.getY(), under.getZ(), 2.3), Blocks.WAXED_COPPER_GRATE.defaultBlockState());
    }

    private static void round(Site site, Sculpt s, String id, List<BlockPos> cells, BlockState closed) {
        site.doors.put(id, new Site.Door(id, cells, closed, true));
        cells.forEach(p -> s.set(p.getX(), p.getY(), p.getZ(), closed));
    }

    private static void rail(Sculpt s, List<BlockPos> stops, int y) {
        BlockPos a = stops.getFirst(), b = stops.getLast();
        line(s, a.west(2), b.east(2), y, Blocks.POLISHED_DEEPSLATE);
        line(s, a, b, y, Blocks.POLISHED_DEEPSLATE);
    }

    private static void line(Sculpt s, BlockPos a, BlockPos b, int y, Block block) {
        s.box(Math.min(a.getX(), b.getX()), y, Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), y, Math.max(a.getZ(), b.getZ()), block);
    }

    private static void crank(Sculpt s, BlockPos at, Block foot) {
        s.set(at.getX(), at.getY() - 1, at.getZ(), foot);
        s.set(at.getX(), at.getY(), at.getZ(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    /** A niche for a winch's target, with its chain going up. {@code at} is where the target sits. */
    private static void winch(Sculpt s, BlockPos at, Direction out) {
        s.set(at.getX(), at.getY() - 1, at.getZ(), Blocks.CHISELED_DEEPSLATE);
        s.clear(at.getX(), at.getY(), at.getZ(), at.getX(), at.getY() + 1, at.getZ());
        for (int y = at.getY() + 2; y < at.getY() + 40 && s.v.isAir(at.getX(), y, at.getZ()); y++) s.set(at.getX(), y, at.getZ(), Blocks.CHAIN);
        BlockPos behind = at.relative(out.getOpposite());
        s.box(behind.getX(), at.getY(), at.getZ(), behind.getX(), at.getY() + 1, at.getZ(), Blocks.POLISHED_DEEPSLATE);
    }

    private static Vec3 over(BlockPos under, double up) {
        return Vec3.atBottomCenterOf(under).add(0, up, 0);
    }

    // ---- In a run --------------------------------------------------------------------------------------

    /** The hotel in a run. */
    public static final class Rooms {
        private static final int LIFT_WAITS = 20, BACK = 160, LAST_BACK = 240, SLIDE = 24;

        private final LiveSite live;
        public final HotelRings rings = new HotelRings();
        private final Chandeliers lamps;
        private int stop, step = 1;
        private long slidUntil;
        private boolean ending;
        private int floor;
        /** How long somebody has stood in the lift. */
        private final Map<UUID, Integer> riding = new HashMap<>();

        Rooms(LiveSite live) {
            this.live = live;
            lamps = new Chandeliers(live);
            live.after(1, this::lift);
            lamps.add("decoy", Look.ICE, over(DECOY, 3.6), TOP + 6, TOP, BACK, over(new BlockPos(-105, TOP + 1, DECOY.getZ() + 2), 0), (at, by) -> {});
            lamps.add("down", Look.ICE, over(WAY_DOWN, 3.6), TOP + 6, TOP, BACK, over(new BlockPos(-105, TOP + 1, WAY_DOWN.getZ() + 2), 0), (at, by) -> through(1, "down", "hotel_corridor"));
            lamps.add("rail", Look.ICE, over(RAIL.getFirst(), 4.4), BREAKFAST + 8, BREAKFAST, BACK, null, (at, by) -> {
                if (over(RAIL.get(2), at.y - BREAKFAST).closerThan(at, 1.5)) through(2, "rail", "hotel_breakfast");
            });
            for (int i = 0; i < 3; i++) {
                int nth = i;
                lamps.add("ring_" + i, LOOKS[i], ringHome(i), BALLROOM + 8, BALLROOM, BACK, null, (at, by) -> {
                    if (ending) breakPane("hotel_floor_3_" + nth);
                    else arrived();
                });
            }
            for (int round = 1; round <= 3; round++) for (int side = 0; side < 2; side++) {
                int feet = feet(round);
                lamps.add(last(round, side), Look.ICE, over(new BlockPos(LAST_X[side], feet, LAST_Z), 5.4), round == 1 ? feet + 9 : feet + 10, feet, LAST_BACK,
                        over(new BlockPos(side == 0 ? WEST : EAST, feet + 1, LAST_Z), 0), (at, by) -> {});
            }
            boolean down = live.facts().has(ID, "floor_1"), rail = live.facts().has(ID, "floor_2");
            ending = live.facts().has(ID, "floor_3");
            if (down) live.openDoor("hotel_floor_1");
            if (rail) live.openDoor("hotel_floor_2");
            if (ending) for (int i = 0; i < 3; i++) live.openDoor("hotel_floor_3_" + i);
            for (String fight : List.of("corridor", "breakfast")) if (live.isCleared("hotel_" + fight)) live.openDoor(fight.equals("corridor") ? "hotel_grate_1" : "hotel_grate_2");
            if (live.isCleared("hotel_ballroom")) for (int i = 0; i < 3; i++) live.openDoor("hotel_grate_3_" + i);
            lamps.show("decoy", true);
            lamps.show("down", !down);
            lamps.show("rail", !rail);
            for (int i = 0; i < 3; i++) lamps.show("ring_" + i, !ending);
            if (!live.isCleared("hotel_boss")) floor(1);
        }

        public static String last(int round, int side) {
            return "last_" + round + "_" + side;
        }

        private Vec3 ringHome(int i) {
            return over(PLACES.get(rings.at(i)), 4.4);
        }

        /** A second in the car, and you are at the other end. Not while there is a fight up there: its door is shut then. */
        private void lift() {
            live.after(1, this::lift);
            for (ServerPlayer player : live.playersHere()) {
                Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
                boolean up = CAR_DOWN.contains(at.x, at.y + 0.1, at.z), down = CAR_UP.contains(at.x, at.y + 0.1, at.z);
                if (!up && !down || player.isSpectator() || live.fighting() && down) {
                    riding.remove(player.getUUID());
                    if (down && !player.isSpectator()) live.tellShut(player);
                    continue;
                }
                int since = riding.merge(player.getUUID(), 1, Integer::sum);
                if (since == 1) player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
                if (since < LIFT_WAITS) continue;
                riding.remove(player.getUUID());
                live.run.arrive(live, up ? "hotel_top" : "hotel_street", List.of(player));
                player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, up ? 1.6f : 0.9f);
            }
        }

        /** Whatever a chandelier does to thin floor, if nothing lies on it any more. */
        private void through(int nth, String lamp, String fight) {
            BlockPos at = nth == 1 ? WAY_DOWN : RAIL.get(2);
            if (!live.isCleared(fight)) {
                live.sound(at, SoundEvents.ANVIL_LAND, 1.4f, 1.4f);
                return;
            }
            if (!live.facts().mark(ID, "floor_" + nth)) return;
            lamps.show(lamp, false);
            breakPane("hotel_floor_" + nth);
        }

        private void breakPane(String id) {
            Site.Door pane = live.site.doors.get(id);
            BlockParticleOption shards = new BlockParticleOption(ParticleTypes.BLOCK, pane.closed());
            for (BlockPos p : pane.cells()) {
                Vec3 at = live.site.world(Vec3.atCenterOf(p));
                live.level.sendParticles(shards, at.x, at.y, at.z, 6, 0.4, 0.3, 0.4, 0.1);
                live.set(p, Blocks.AIR.defaultBlockState());
            }
            live.sound(pane.cells().getFirst(), SoundEvents.GLASS_BREAK, 2.5f, 0.5f);
            live.sound(pane.cells().getFirst(), SoundEvents.GENERIC_EXPLODE.value(), 1f, 1.3f);
        }

        private boolean sliding() {
            long now = live.level.getGameTime();
            if (now < slidUntil) return true;
            slidUntil = now + SLIDE;
            return false;
        }

        void turnRail() {
            if (live.facts().has(ID, "floor_2") || sliding()) return;
            if (stop + step < 0 || stop + step >= RAIL.size()) step = -step;
            stop += step;
            lamps.slide("rail", over(RAIL.get(stop), 4.4));
            live.sound(RAIL_CRANK, SoundEvents.CHAIN_PLACE, 1.6f, 0.7f);
            live.sound(RAIL.get(stop).above(6), SoundEvents.MINECART_RIDING, 0.5f, 1.4f);
        }

        public int stop() {
            return stop;
        }

        void turnRing(int rail) {
            if (ending || sliding()) return;
            boolean[] fitted = {rings.fits(0), rings.fits(1), rings.fits(2)};
            rings.turn(rail);
            for (int i = 0; i < 3; i++) lamps.slide("ring_" + i, ringHome(i));
            live.sound(CRANKS[rail], SoundEvents.CHAIN_PLACE, 1.6f, rail == 0 ? 0.7f : 0.9f);
            live.sound(PLACES.get(2).above(6), SoundEvents.MINECART_RIDING, 0.5f, 1.4f);
            live.after(SLIDE, () -> {
                for (int i = 0; i < 3; i++) if (rings.fits(i) && !fitted[i]) live.sound(PLACES.get(rings.at(i)), SoundEvents.NOTE_BLOCK_BELL.value(), 2f, 0.8f + 0.2f * i);
                arrived();
            });
        }

        /** The fight in the ballroom is won. */
        void ballOver() {
            arrived();
        }

        /** All three over their rims, nothing on the glass, and everything hanging still: down they come, one after another. */
        private void arrived() {
            if (ending || !rings.solved() || !live.isCleared("hotel_ballroom")) return;
            for (int i = 0; i < 3; i++) {
                if (lamps.get("ring_" + i).isHanging()) continue;
                // One of them lies in pieces just now.
                live.after(20, this::arrived);
                return;
            }
            ending = true;
            live.facts().mark(ID, "floor_3");
            for (int i = 0; i < 3; i++) {
                int nth = i;
                live.after(6 + i * 7, () -> {
                    live.sound(PLACES.get(rings.at(nth)), SoundEvents.NOTE_BLOCK_BELL.value(), 2.5f, new float[] {0.8f, 1.0f, 1.2f}[nth]);
                    lamps.drop("ring_" + nth, null);
                });
            }
            live.after(70, () -> {
                for (int i = 0; i < 3; i++) lamps.show("ring_" + i, false);
                // Whatever happened to one on its way.
                for (int i = 0; i < 3; i++) if (!live.level.getBlockState(live.site.world(live.site.doors.get("hotel_floor_3_" + i).cells().getFirst())).isAir()) breakPane("hotel_floor_3_" + i);
            });
        }

        /** Gets the floor of a round ready: what was over it goes, and its own lamps are let down. */
        void floor(int round) {
            if (floor == round) return;
            floor = round;
            for (int r = 1; r <= 3; r++) for (int side = 0; side < 2; side++) lamps.show(last(r, side), r == round);
            if (round >= 2) gone("hotel_lobby_gone", LOBBY);
            if (round >= 3) gone("hotel_cellar_gone", CELLAR);
        }

        private void gone(String stage, int feet) {
            if (live.level.getBlockState(live.site.world(new BlockPos(-101, feet - 1, -30))).isAir()) return;
            BlockState was = live.site.authored(new BlockPos(-104, feet - 1, -30));
            live.stage(stage);
            for (int x = WEST + 2; x < EAST; x += 4) for (int z = NORTH + 2; z < SOUTH; z += 4) {
                Vec3 at = live.site.world(new Vec3(x, feet - 1, z));
                live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, was), at.x, at.y, at.z, 16, 1.2, 0.5, 1.2, 0.1);
            }
            BlockPos middle = new BlockPos(-101, feet, -35);
            live.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 2.5f, 0.6f);
            live.sound(middle, SoundEvents.GLASS_BREAK, 2.5f, 0.5f);
        }

        /** The middles of what hangs over a round's floor now, in the world. */
        List<Vec3> hanging(int round) {
            List<Vec3> out = new ArrayList<>();
            for (int side = 0; side < 2; side++) {
                Chandeliers.Hanger h = lamps.get(last(round, side));
                if (h.isHanging()) out.add(live.site.world(h.home()));
            }
            return out;
        }

        /** The chandelier that hangs there now, or null. For the robot. */
        public ChandelierEntity lamp(String id) {
            return lamps.get(id).body();
        }
    }
}
