package com.killclaude.rooms.content.fine_print.hidden.page_turner;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.StaplerEntity;
import com.killclaude.layout.Wings;
import com.killclaude.physics.page.PageBlocks;
import com.killclaude.physics.page.PageRoom;
import com.killclaude.physics.page.Puzzle;
import com.killclaude.rooms.content.fine_print.built.paper_dragon.PaperDragon;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Page Turner (docs/layers/fine_print/PAGE_TURNER.md). Five open books stand in a row on a shelf, with a narrow aisle past them. The
 * aisle is walled off beside each book, so the way on goes in at one end of its rim and out through the door in the middle of it.
 */
public final class PageTurner {
    private PageTurner() {}

    public static final String ID = "page_turner";
    public static final BlockPos ORIGIN = new BlockPos(2048, 112, -1216);
    static final int FEET = 1;
    /** How high a room is: a page throws people nearly twenty blocks up, and a parcel on its edge nearly forty. */
    private static final int HIGH = 42;
    private static final int WALL = PageRoom.WALL, RIM = PageRoom.RIM;
    /** The aisle in the east, and the short one in the west before the boss. */
    private static final int EAST_0 = WALL + 2, EAST_1 = EAST_0 + 6, WEST_1 = -WALL - 3, WEST_0 = WEST_1 - 6, AISLE_HIGH = 6;

    /**
     * A book: its first block along the hinge from the north, how long it is, and what is played on it.
     *
     * @param puzzle null where there is a fight
     */
    record Book(String id, int z0, int length, Puzzle puzzle) {
        int z1() {
            return z0 + length - 1;
        }

        BlockPos corner() {
            return new BlockPos(0, FEET, z0);
        }
    }

    static final Book ONE = new Book("one_leaf", 0, PageRoom.LENGTH, Puzzle.ALL.get(0));
    static final Book FIGHT = new Book("marginal", -24, 20, null);
    static final Book LONG = new Book("long_way", -40, PageRoom.LENGTH, Puzzle.ALL.get(1));
    static final Book TWO = new Book("two_parcels", -64, PageRoom.LENGTH, Puzzle.ALL.get(2));
    static final Book BOSS = new Book("boss", -98, 30, null);
    static final List<Book> BOOKS = List.of(ONE, FIGHT, LONG, TWO, BOSS);

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            PageTurner::build,
            EnemyEntities.STAPLER.id(),
            Blocks.LIGHT_BLUE_WOOL,
            0x5FA8D3,
            "Every room is an open book of two pages with one thick leaf that turns. Clicking anything red turns it: a second of warning in white, then everybody and everything on the leaf is thrown up and lands mirrored on the other side; whoever stands on the rim stays. Enemies that come over with it are hurt and slow. Puzzles are parcels shoved one cell at a time onto gold. Boss: The Stapler, which gets stuck in the leaf for three seconds after a bite; turn the page then and it lies on its back for six.");

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x7B0C4A11E9DL);
        site.mapInside = true;
        site.biome = Biomes.BIRCH_FOREST;
        Sculpt s = site.sculpt;
        s.look = PaperDragon.PAPER;

        for (Book book : BOOKS) shell(s, book);
        aisle(s, EAST_0, EAST_1, TWO.z0 + 6, 15);
        aisle(s, WEST_0, WEST_1, BOSS.z1() - 8, TWO.z1() + 1);
        Halls.lobby(site, s, 21, 28, FEET, Direction.NORTH, null);
        Halls.corridor(s, 21, 24, 21, 13, FEET);

        rims(site, s, ONE, true);
        fight(site, s);
        rims(site, s, LONG, true);
        nook(site, s);
        rims(site, s, TWO, false);
        boss(site, s);
        Halls.woolRoom(site, s, ID, 34, -83, FEET, Direction.WEST);
        Halls.corridor(s, WALL + 2, -83, 26, -83, FEET);
        site.onSetup.add(live -> new Books(live).start());
        site.hints(ID)
                .step("one_leaf", live -> !live.facts().has("page", ONE.id()))
                .step("marginal", live -> !live.isCleared("marginal"))
                .step("long_way", live -> !live.facts().has("page", LONG.id()))
                .step("two_parcels", live -> !live.facts().has("page", TWO.id()))
                .step("boss", live -> !live.isCleared("boss"))
                .step("wool", live -> true);

        site.arrival("boss", WEST_1 - 2.5, FEET, BOSS.z1() - 4.5, -90);
        site.camera("far", 90, 60, 60, 0, 10, -45)
                .camera("lobby", 21, 3, 18, 21, 3, 0)
                .camera("one", 14, 9, 11, -8, 2, 3)
                .camera("one_up", 0, 3, 11, 0, 22, 0)
                .camera("aisle", 21, 3, 1, 21, 3, -12)
                .camera("marginal", 13, 9, -6, -8, 2, -18)
                .camera("long", 14, 9, -29, -8, 2, -37)
                .camera("nook", 20, 3, -40, 29, 3, -47)
                .camera("two", 14, 9, -53, -8, 2, -61)
                .camera("boss", -14, 8, -70, 6, 2, -90)
                .camera("boss_up", -14, 3, -70, 4, 20, -90)
                .camera("wool", 27, 3, -83, 36, 3, -83);
        return site;
    }

    // ---- What every book has -----------------------------------------------------------------------------

    /** The walls round a book, the paper under it and its red. The leaf itself is laid by {@link Books}. */
    private static void shell(Sculpt s, Book book) {
        BlockState red = PageBlocks.EDGE.get().defaultBlockState();
        for (int x = -WALL - 2; x <= WALL + 1; x++) {
            int far = x < 0 ? -1 - x : x;
            for (int z = book.z0 - 2; z <= book.z1() + 2; z++) {
                boolean end = z < book.z0 || z > book.z1(), side = far >= WALL;
                boolean ribbon = book.puzzle == null && far == PageRoom.RIBBON && !end;
                s.set(x, FEET - 1, z, ribbon ? red : far == 0 ? PaperBlocks.CARD.get().defaultBlockState() : paper(far, z, side || end));
                s.set(x, FEET - 2, z, PaperBlocks.CARD_PALE.get());
                for (int y = FEET; y <= FEET + HIGH; y++) {
                    if (end || side) s.set(x, y, z, side && !end && far == WALL && y == FEET + 1 ? red : wall(end ? x : z, y, end ? z < book.z0 ? 1 : 2 : x < 0 ? 3 : 4));
                    else s.set(x, y, z, y == FEET + HIGH ? PaperBlocks.CARD.get().defaultBlockState() : Sculpt.AIR);
                }
                if (end || side) continue;
                // The crease between the pages. Beside it a step, clear of the leaf's edge.
                if (far == 0) s.set(x, FEET, z, red);
                if (far == 1 && book.puzzle == null) s.set(x, FEET, z, PaperBlocks.CARD_SLAB.get());
                // Nothing may hang where people fly, so the light has no lamp.
                if ((x == -9 || x == 0 || x == 8) && Math.floorMod(z - book.z0, 8) == 4) {
                    for (int up = 11; up < HIGH; up += 11) s.set(x, FEET + up, z, Blocks.LIGHT);
                }
            }
        }
    }

    static BlockState paper(int far, int z, boolean plain) {
        boolean line = !plain && far > 2 && far < RIM - 1 && Math.floorMod(z, 3) == 1 && Math.floorMod(far * 7 + z * 5, 11) != 0;
        return (line ? PaperBlocks.PRINT : PaperBlocks.PAGE).get().defaultBlockState();
    }

    private static final Block[] CLOTHS = {Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.PURPLE_TERRACOTTA};

    /** Pale card up to where people walk, and over it the shelves of other books. None of their backs is red: red turns pages. */
    private static BlockState wall(int along, int y, int side) {
        int up = y - FEET;
        if (up <= 6) return (up == 6 || Math.floorMod(along, 6) == 0 ? PaperBlocks.CARD : PaperBlocks.CARD_PALE).get().defaultBlockState();
        int shelf = (up - 7) / 10, h = (up - 7) % 10;
        if (h == 0) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        int book = Math.floorDiv(along, 3), hash = Math.floorMod(book * 7919 + shelf * 104729 + side * 1299709, 97), high = 6 + hash % 4;
        if (h > high) return PaperBlocks.CARD_BLACK.get().defaultBlockState();
        if (h == high - 1 || h == 2) return PaperBlocks.BAND.get().defaultBlockState();
        return CLOTHS[hash % CLOTHS.length].defaultBlockState();
    }

    /** A passage past the books, from north to south. */
    private static void aisle(Sculpt s, int x0, int x1, int z0, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean wall = x < x0 || x > x1 || z < z0 || z > z1, lamp = !wall && x == (x0 + x1) / 2 && Math.floorMod(z, 6) == 0;
            s.set(x, FEET - 1, z, x == x0 || x == x1 ? PaperBlocks.CARD_PALE.get() : PaperBlocks.CARD.get());
            // The books' own walls stay as they are.
            for (int y = FEET; y <= FEET + AISLE_HIGH; y++) if (!(wall && s.v.get(x, y, z) != null)) {
                s.set(x, y, z, wall ? wall(z, y, 5) : y == FEET + AISLE_HIGH ? (lamp ? PaperBlocks.SHADE : PaperBlocks.CARD).get().defaultBlockState() : Sculpt.AIR);
            }
        }
    }

    /** A wall of card across the east aisle. */
    private static void across(Sculpt s, int z) {
        for (int x = EAST_0; x <= EAST_1; x++) for (int y = FEET; y < FEET + AISLE_HIGH; y++) s.set(x, y, z, wall(x, y, 6));
    }

    /** A way through a book's side wall, three high. */
    private static void opening(Sculpt s, boolean east, int z0, int z1) {
        int x0 = east ? WALL : -WALL - 2, x1 = east ? WALL + 1 : -WALL - 1;
        for (int z = z0 - 1; z <= z1 + 1; z++) for (int x = x0; x <= x1; x++) for (int y = FEET; y <= FEET + 3; y++) {
            boolean open = z >= z0 && z <= z1 && y < FEET + 3;
            s.set(x, y, z, open ? Sculpt.AIR : PaperBlocks.CARD.get().defaultBlockState());
        }
    }

    /** A puzzle's way in at the south end of the east rim, its golden door, and the blue block that starts it over. */
    private static void rims(Site site, Sculpt s, Book book, boolean eastDoor) {
        int z = book.z0 + PageRoom.DOOR_ALONG, back = eastDoor ? WALL : -WALL - 1;
        opening(s, true, book.z1() - 2, book.z1() - 1);
        across(s, book.z1() - 3);
        opening(s, eastDoor, z, z + 1);
        site.door(book.id + "_out", back, FEET, z, back, FEET + 2, z + 1, Blocks.GOLD_BLOCK.defaultBlockState(), true);
        for (int x : new int[] {WALL, -WALL - 1}) s.set(x, FEET + 1, book.z0 + 1, PageBlocks.BACK.get());
    }

    // ---- 2: Marginal gains -------------------------------------------------------------------------------

    /** They come in along the margins. Whoever is on the leaf when it turns comes down hard on the other side. */
    private static void fight(Site site, Sculpt s) {
        Book b = FIGHT;
        BlockState card = PaperBlocks.CARD_PALE.get().defaultBlockState();
        opening(s, true, b.z1() - 3, b.z1() - 1);
        across(s, b.z1() - 5);
        opening(s, true, b.z0 + 2, b.z0 + 4);
        site.door("marginal_in", WALL, FEET, b.z1() - 3, WALL, FEET + 2, b.z1() - 1, card, false);
        site.door("marginal_out", WALL, FEET, b.z0 + 2, WALL, FEET + 2, b.z0 + 4, card, true);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int along : new int[] {3, 8, 13, 17}) spawns.add(Site.ground(-RIM - 1, FEET, b.z0 + along));
        for (int along : new int[] {4, 9}) spawns.add(Site.ground(RIM, FEET, b.z0 + along));
        site.fights.add(new Site.Fight("marginal", Site.box(-RIM - 1, FEET, b.z0, RIM - 1, FEET + 20, b.z1()), List.of("marginal_in"), List.of("marginal_out"), spawns, 10, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .without(Tag.FLYING));
    }

    // ---- 4: A slow chapter -------------------------------------------------------------------------------

    /** A corner to sit down in between two books: a lamp, an armchair, and supplies. */
    private static void nook(Site site, Sculpt s) {
        int x0 = EAST_1 + 1, x1 = x0 + 9, z0 = -51, z1 = -42, mx = x0 + 5;
        for (int x = x0; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean wall = x > x1 || z < z0 || z > z1;
            s.set(x, FEET - 1, z, wall ? PaperBlocks.CARD.get() : Math.hypot(x - mx, z + 46.5) < 3.6 ? Blocks.CYAN_WOOL : PaperBlocks.CARD.get());
            for (int y = FEET; y <= FEET + 8; y++) s.set(x, y, z, wall ? wall(x > x1 ? z : x, y + (y > FEET + 6 ? 1 : 0), 7) : y == FEET + 8 ? PaperBlocks.CARD.get().defaultBlockState() : Sculpt.AIR);
        }
        // Open to the aisle, under a beam.
        for (int z = z0; z <= z1; z++) for (int y = FEET + AISLE_HIGH; y <= FEET + 8; y++) s.set(x0, y, z, PaperBlocks.CARD.get());
        site.supply("slow_chapter", x1 - 1, FEET, -49, Direction.WEST);
        // The armchair, too big for anybody who ever comes here, and a reading lamp.
        int cx = x1 - 2, cz = -44;
        s.box(cx - 1, FEET, cz - 1, cx + 1, FEET, cz + 1, Blocks.CYAN_TERRACOTTA);
        s.box(cx + 1, FEET + 1, cz - 1, cx + 1, FEET + 2, cz + 1, Blocks.CYAN_TERRACOTTA);
        for (int side = -1; side <= 1; side += 2) s.set(cx, FEET + 1, cz + side, Blocks.CYAN_TERRACOTTA);
        for (int y = FEET; y <= FEET + 3; y++) s.set(cx + 1, y, cz - 3, PaperBlocks.cane(Direction.Axis.Y));
        s.set(cx + 1, FEET + 4, cz - 3, PaperBlocks.SHADE.get());
        s.set(x0 + 2, FEET + 7, -46, PaperBlocks.SHADE.get());
        for (int i = 0; i < 3; i++) s.set(cx - 3, FEET + i, cz + 1, i == 1 ? PaperBlocks.PRINT.get() : PaperBlocks.PAGE.get());
    }

    // ---- 6: The Stapler ----------------------------------------------------------------------------------

    private static void boss(Site site, Sculpt s) {
        Book b = BOSS;
        BlockState card = PaperBlocks.CARD_PALE.get().defaultBlockState();
        opening(s, false, b.z1() - 6, b.z1() - 3);
        opening(s, true, -85, -81);
        site.door("boss_in", -WALL - 1, FEET, b.z1() - 6, -WALL - 1, FEET + 2, b.z1() - 3, card, false);
        site.door("boss_out", WALL, FEET, -85, WALL, FEET + 2, -81, card, true);
        int mid = b.z0 + b.length / 2;
        site.fights.add(new Site.Fight("boss", Site.box(-RIM - 1, FEET, b.z0, RIM, FEET + 22, b.z1()), List.of("boss_in"), List.of("boss_out"),
                List.of(Site.ground(-RIM - 1, FEET, mid - 8), Site.ground(-RIM - 1, FEET, mid + 8), Site.ground(RIM, FEET, mid - 8), Site.ground(RIM, FEET, mid + 8)),
                0, 1, true, null, null));
        site.bosses.put("boss", new Site.Boss(
                EnemyEntities.STAPLER.id(),
                // On the bare page, so that it stands on the paper whichever way the leaf lies.
                new Vec3(-7.5, FEET, mid - 4.5),
                (live, entity) -> {
                    StaplerEntity stapler = (StaplerEntity) entity;
                    live.memory().put("stapler", stapler);
                    stapler.setArena(new StaplerBook(live));
                    stapler.setPerch(live.site.world(new Vec3(-14.5, FEET, mid - 8)));
                },
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.stapler.round" + round)),
                player -> {}));
    }
}
