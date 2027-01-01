package com.killclaude.rooms.content.frontier;

import net.minecraft.core.BlockPos;
import com.killclaude.world.locals.Folk;
import com.killclaude.world.locals.Act;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.director.LootRolls;
import com.killclaude.director.Meal;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Main Street (docs/layers/frontier/README.md §2): two rows of square false fronts from the stage stop up to the station's yard.
 *
 * <p>Claude had only seen a cowboy town in films, so he built the film. A front that is a place has a house behind it: the general
 * store, the cantina, the sheriff's office, the bank, the saloon, the hotel, the stage line, the parlor and the Lint Trap. Every other front is a
 * flat, held up from behind by two timbers. The saloon's doors and the gallery are built by their own classes.
 */
final class Street {
    private Street() {}

    private static final int F = Frontier.FLOOR;
    /** Where a front stands, and the outer edge of its boardwalk. */
    private static final int FACE = 7, WALK = 5;

    /** What a front is made of: wall, trim, the false front above the roof. */
    private record Wood(Block wall, Block trim, Block face, Block stair, Block slab, Block door, Block fence) {}

    private static final Wood SPRUCE = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood DARK = new Wood(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_FENCE);
    private static final Wood WHITE = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_PLANKS, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood RED = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood OAK = new Wood(Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_DOOR, Blocks.OAK_FENCE);
    private static final Wood BANK = new Wood(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.IRON_DOOR, Blocks.DARK_OAK_FENCE);

    /** The bank's roof, which only a Leap from the water tower reaches ({@link Hideaways}). */
    static final int BANK_ROOF = F + 12, BANK_Z0 = 101, BANK_Z1 = 109, BANK_BACK = -19;
    /** The alley between the stage line and the hotel, with a loft over its end ({@link Hideaways}). */
    static final int ALLEY_Z = 149, ALLEY_HIGH = 12, ALLEY_DEEP = 10;

    static void build(Site site, Sculpt s) {
        // West, from the stage stop north. The first two lots are the hitching rail and the road to the corral.
        flat(s, -1, 131, 139, 6, 3, OAK, 1, "assay");
        house(s, -1, 115, 129, 12, 6, 4, WHITE, 2, false, true, "store");
        house(s, -1, BANK_Z0, BANK_Z1, -BANK_BACK - FACE, BANK_ROOF - F, 3, BANK, 0, false, true, "bank");
        house(s, -1, 78, 96, 16, 8, 4, RED, 1, true, false, "saloon");
        house(s, -1, 55, 65, 10, 6, 3, DARK, 0, false, false, "sheriff");
        house(s, -1, 41, 49, 9, 6, 4, SPRUCE, 2, false, true, "parlor");
        // East. The gallery stands in the middle of this side, and the road to the ranch leaves north of it.
        house(s, 1, ALLEY_Z + 2, 159, ALLEY_DEEP, ALLEY_HIGH, 2, SPRUCE, 0, false, true, "stage_line");
        house(s, 1, 141, ALLEY_Z - 1, ALLEY_DEEP, ALLEY_HIGH, 3, WHITE, 1, true, true, "hotel");
        house(s, 1, 124, 136, 11, 6, 3, OAK, 1, false, false, "cantina");
        flat(s, 1, 111, 119, 5, 4, DARK, 0, "undertaker");
        church(s);
        house(s, 1, 44, 56, 10, 6, 4, WHITE, 2, false, false, "lint_trap");

        store(site, s);
        cantina(site, s);
        lintTrap(site, s);
        sheriff(site, s);
        bank(s);
        parlor(site, s);
        climbs(s);
        // Oil lamps along the boardwalks, both sides. The first wool lights them (Wools).
        for (int[] at : LAMPS) lamp(s, at[0], F + 1, at[1], false);
        grok(s);
        grayStreet(site, s);
    }

    /** Every street lamp: {x, z}. */
    static final int[][] LAMPS = lamps();

    private static int[][] lamps() {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int z = 42; z <= 160; z += 15) for (int side = -1; side <= 1; side += 2) out.add(new int[] {side * 4, z});
        return out.toArray(int[][]::new);
    }

    /** A post with a lamp on it. */
    static void lamp(Sculpt s, int x, int y, int z, boolean lit) {
        s.box(x, y, z, x, y + 3, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 4, z, lit ? Blocks.LANTERN : Blocks.SOUL_LANTERN);
    }

    // ---- Fronts ----------------------------------------------------------------------------------

    /**
     * The face of a building on the street: a square front taller than whatever is behind it, a door, windows, a boarded walk and
     * an awning, and its name on a board.
     *
     * @param side    -1 west of the street, 1 east
     * @param high    of the wall behind the face
     * @param crown   how much higher than that the false front is
     * @param shape   0 a flat top, 1 stepped, 2 with a raised middle
     * @param balcony a gallery over the walk instead of an awning, with a door onto it. Wants a wall of 7 or more
     * @param door    false where another class cuts its own way in
     */
    private static void face(Sculpt s, int side, int z0, int z1, int high, int crown, Wood wood, int shape, boolean balcony, boolean door, String name) {
        int face = side * FACE, mid = (z0 + z1) / 2;
        Direction out = side > 0 ? Direction.WEST : Direction.EAST;
        for (int z = z0; z <= z1; z++) {
            int edge = Math.min(z - z0, z1 - z), top = F + high + crown - (shape == 1 && edge < 2 ? 2 - edge : 0) + (shape == 2 && edge >= (z1 - z0) / 2 - 1 ? 1 : 0);
            s.box(face, F + 1, z, face, top, z, edge == 0 ? wood.trim() : wood.face());
            s.set(face - side, top, z, Sculpt.stairs(wood.stair(), side > 0 ? Direction.EAST : Direction.WEST, true));
        }
        if (door) Town.door(s, face, F + 1, mid, out, wood.door());
        for (int z : new int[] {mid - 3, mid + 3}) if (z > z0 + 1 && z < z1 - 1) s.box(face, F + 2, z - 1 + (z > mid ? 0 : 1), face, F + 3, z + (z > mid ? 0 : 1), wood == BANK ? Blocks.IRON_BARS : Blocks.GLASS_PANE);
        if (high >= 7) for (int z = z0 + 2; z <= z1 - 2; z += 3) if (!balcony || z != mid) s.box(face, F + 6, z, face, F + 7, z, Blocks.GLASS_PANE);
        // The walk, and what is over it.
        int near = face - side, far = side * WALK;
        s.box(Math.min(near, far), F, z0, Math.max(near, far), F, z1, Mesa.PLANKS);
        if (balcony) {
            s.box(Math.min(near, far), F + 4, z0, Math.max(near, far), F + 4, z1, wood.wall());
            s.box(far, F + 5, z0, far, F + 5, z1, wood.fence());
            for (int z : new int[] {z0, z1}) s.set(near, F + 5, z, wood.fence());
            Town.door(s, face, F + 5, mid, out, wood.door());
        } else {
            s.box(Math.min(near, far), F + 4, z0, Math.max(near, far), F + 4, z1, Sculpt.slab(wood.slab(), false));
        }
        for (int z = z0; z <= z1; z += Math.max(3, (z1 - z0) / 2)) s.box(far, F + 1, z, far, F + 3, z, wood.fence());
        s.box(far, F + 1, z1, far, F + 3, z1, wood.fence());
        s.set(near, F + 3, mid + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Its name, on the false front where the whole street reads it, and small beside the door.
        s.wallSign(near, F + high + 1, mid, out, "killclaude.sign.frontier." + name, 2);
        s.hangingSign(far, F + 3, mid - 1, Direction.SOUTH, "killclaude.sign.frontier." + name, 2);
    }

    /** A front with a house behind it. */
    private static void house(Sculpt s, int side, int z0, int z1, int deep, int high, int crown, Wood wood, int shape, boolean balcony, boolean door, String name) {
        int face = side * FACE, back = side * (FACE + deep), x0 = Math.min(face, back), x1 = Math.max(face, back);
        s.box(x0, F, z0, x1, F, z1, Mesa.PLANKS);
        s.box(x0, F + 1, z0, x1, F + high, z1, wood.wall());
        s.clear(x0 + 1, F + 1, z0 + 1, x1 - 1, F + high - 1, z1 - 1);
        for (int x : new int[] {x0, x1}) for (int z : new int[] {z0, z1}) s.box(x, F + 1, z, x, F + high, z, wood.trim());
        face(s, side, z0, z1, high, crown, wood, shape, balcony, door, name);
    }

    /** A front with nothing behind it but two short walls and the timbers that hold it up. */
    private static void flat(Sculpt s, int side, int z0, int z1, int high, int crown, Wood wood, int shape, String name) {
        face(s, side, z0, z1, high, crown, wood, shape, false, true, name);
        int face = side * FACE;
        for (int z : new int[] {z0, z1}) s.box(Math.min(face + side, face + side * 2), F + 1, z, Math.max(face + side, face + side * 2), F + high, z, wood.wall());
        for (int z : new int[] {z0 + 2, z1 - 2}) for (int k = 1; k <= high; k++) {
            s.set(face + side * k, F + high - k + 1, z, Blocks.STRIPPED_SPRUCE_LOG);
            if (k == high) s.set(face + side * (k + 1), F + 1, z, Blocks.SPRUCE_SLAB);
        }
        s.box(Math.min(face + side, face + side * 3), F, z0, Math.max(face + side, face + side * 3), F, z1, Mesa.EARTH);
    }

    /** The church: a white front with a steeple and no back yet. The back lies beside it in numbered pieces. */
    private static void church(Sculpt s) {
        int z0 = 101, z1 = 109, mid = 105;
        flat(s, 1, z0, z1, 7, 2, WHITE, 2, "church");
        for (int y = F + 11; y <= F + 15; y++) s.box(FACE, y, mid - 1, FACE, y, mid + 1, y == F + 13 ? Blocks.STRIPPED_BIRCH_LOG : Blocks.BIRCH_PLANKS);
        s.set(FACE, F + 13, mid, Blocks.BELL);
        s.box(FACE, F + 16, mid, FACE, F + 18, mid, Blocks.BIRCH_FENCE);
        s.set(FACE, F + 17, mid - 1, Blocks.BIRCH_FENCE);
        s.set(FACE, F + 17, mid + 1, Blocks.BIRCH_FENCE);
        // The pieces: four walls' worth of boards in stacks, each with its number.
        for (int i = 0; i < 4; i++) {
            int x = 16 + i * 3, z = 103 + (i % 2) * 4;
            s.box(x, F, z - 1, x + 1, F, z + 1, Mesa.EARTH);
            s.box(x, F + 1, z - 1, x + 1, F + 1 + i % 3, z + 1, i % 2 == 0 ? Blocks.BIRCH_PLANKS : Blocks.SPRUCE_PLANKS);
            s.sign(x, F + 2 + i % 3, z, Direction.WEST, "killclaude.sign.frontier.piece_" + (i + 1), 1);
        }
    }

    // ---- Insides ---------------------------------------------------------------------------------

    /** The general store: three stands, the shopkeeper behind his counter at the back, and shelves to the ceiling. */
    private static void store(Site site, Sculpt s) {
        int f = F + 1;
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        for (int i = 0; i < 3; i++) {
            int z = 118 + i * 4;
            s.set(-11, f, z, Blocks.STRIPPED_SPRUCE_LOG);
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), -11, f + 1, z, kinds[i]);
        }
        for (int z = 119; z <= 125; z++) s.set(-15, f, z, Math.abs(z - 122) == 3 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        s.set(-15, f + 1, 119, Blocks.LANTERN);
        s.set(-15, f + 1, 125, Blocks.BELL);
        site.clerk(Site.Trade.SHOP, -17, f, 122, Direction.EAST, 1);
        // Its door stands open, and there is light inside.
        s.clear(-FACE, f, 122, -FACE, f + 1, 122);
        for (int z : new int[] {118, 122, 126}) for (int x : new int[] {-16, -10}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        // Shelves along the back and both ends: what a store has, as far as he could remember.
        BlockState[] wares = {Sculpt.facing(Blocks.BARREL, Direction.EAST), Blocks.BOOKSHELF.defaultBlockState(), Blocks.HAY_BLOCK.defaultBlockState(), Sculpt.facing(Blocks.BARREL, Direction.UP),
                Blocks.RED_WOOL.defaultBlockState(), Blocks.PUMPKIN.defaultBlockState(), Blocks.CHISELED_BOOKSHELF.defaultBlockState()};
        for (int z = 116; z <= 128; z++) for (int h = 0; h < 4; h++) {
            if (Math.abs(z - 122) <= 1 && h < 3) continue;
            s.set(-18, f + h, z, h % 2 == 1 && z % 3 == 0 ? Sculpt.slab(Blocks.SPRUCE_SLAB, true) : wares[Math.floorMod(z * 3 + h * 5, wares.length)]);
        }
        for (int x = -16; x <= -13; x++) for (int z : new int[] {116, 128}) {
            s.set(x, f, z, wares[Math.floorMod(x * 7 + z, wares.length)]);
            s.set(x, f + 2, z, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
            s.set(x, f + 3, z, Math.floorMod(x, 2) == 0 ? Blocks.LANTERN : Blocks.FLOWER_POT);
        }
        for (int z : new int[] {124, 125}) s.set(-8, f, z, Sculpt.facing(Blocks.BARREL, Direction.UP));
        s.set(-8, f + 1, 125, Sculpt.facing(Blocks.BARREL, Direction.UP));
        site.mapInsides.add(new AABB(-19, F, 115, -FACE, F + 7, 130));
    }

    /** The cantina: food over a long bar, two tables, and somebody behind it who has never been asked for anything but beans. */
    /**
     * The Lint Trap, the Drifters' own shop: a counter across the room with their three things on it, one of them behind it on a step,
     * and on the back wall what a Drifter thinks a shop should have, which is mostly hats.
     */
    private static void lintTrap(Site site, Sculpt s) {
        int f = F + 1, mid = 50, counter = 12;
        s.clear(FACE, f, mid, FACE, f + 1, mid);
        for (int z = mid - 4; z <= mid + 4; z++) {
            s.set(counter, f, z, Math.abs(z - mid) == 4 ? Blocks.STRIPPED_BIRCH_LOG.defaultBlockState() : (z - mid) % 3 == 0 ? Blocks.BIRCH_PLANKS.defaultBlockState() : Sculpt.slab(Blocks.BIRCH_SLAB, true));
            s.set(counter + 1, f, z, Blocks.SPRUCE_PLANKS);
        }
        for (LocalShop.Shelf shelf : LocalShop.Shelf.values()) site.localGoods(LocalShop.LINT_TRAP, shelf, counter, f + 1, mid + 3 * (shelf.ordinal() - 1));
        site.locals.add(new Site.Local("keeper", Folk.DRIFTER, 2, new BlockPos(counter + 1, f + 1, mid + 1), Direction.WEST.toYRot(), Act.IDLE, null, true));
        s.wallSign(counter - 1, f, mid, Direction.WEST, "killclaude.sign.local." + LocalShop.LINT_TRAP.id(), 4);
        // The back wall: pegs with hats on them (a carpet on a fence post), a barrel of lint, and a lamp at each end.
        Block[] hats = {Blocks.BROWN_CARPET, Blocks.BLACK_CARPET, Blocks.WHITE_CARPET, Blocks.GRAY_CARPET};
        for (int z = 46; z <= 54; z++) {
            if (z % 2 == 0) {
                s.box(16, f, z, 16, f + 1, z, Blocks.SPRUCE_FENCE);
                s.set(16, f + 2, z, hats[Math.floorMod(z / 2, hats.length)]);
            } else s.set(16, f, z, z == 49 || z == 51 ? Blocks.WHITE_WOOL.defaultBlockState() : Sculpt.facing(Blocks.BARREL, Direction.UP));
        }
        s.set(counter, f + 1, mid - 4, Blocks.LANTERN);
        s.set(counter, f + 1, mid + 4, Blocks.LANTERN);
        for (int z : new int[] {47, 53}) for (int x : new int[] {10, 15}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        site.camera("lint_trap", 8.5, f + 2.2, 46.5, 14, f + 1.2, 51.5);
    }

    private static void cantina(Site site, Sculpt s) {
        int f = F + 1, bar = 14;
        s.clear(FACE, f, 129, FACE, f + 2, 131);
        for (int z = 126; z <= 134; z++) s.set(bar, f, z, z == 126 || z == 134 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : (z - 130) % 3 == 0 ? Blocks.OAK_PLANKS.defaultBlockState() : Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        int i = 0;
        for (Meal meal : Meal.values()) site.meal("meal_" + meal.name().toLowerCase(Locale.ROOT), bar, f + 1, 133 - 3 * i++, meal);
        site.clerk(Site.Trade.FOOD, bar + 2, f, 131, Direction.WEST, 1);
        s.wallSign(bar - 1, f, 132, Direction.WEST, "killclaude.sign.canteen", 4);
        // The back wall: stoves, barrels, and bottles on a shelf.
        for (int z = 125; z <= 135; z++) {
            s.set(17, f, z, z % 4 == 1 ? Sculpt.facing(Blocks.SMOKER, Direction.WEST) : Sculpt.facing(Blocks.BARREL, Direction.WEST));
            s.set(17, f + 2, z, Sculpt.slab(Blocks.OAK_SLAB, true));
            if (z % 2 == 0) s.set(17, f + 3, z, z % 4 == 0 ? Blocks.FLOWER_POT : Blocks.LANTERN);
        }
        // Tables with a stool on each side.
        for (int z : new int[] {126, 134}) {
            s.set(10, f, z, Blocks.OAK_FENCE);
            s.set(10, f + 1, z, Blocks.BROWN_CARPET);
            s.set(9, f, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
            s.set(11, f, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        }
        for (int z : new int[] {127, 133}) for (int x : new int[] {10, 15}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        site.mapInsides.add(new AABB(FACE, F, 124, 19, F + 7, 137));
    }

    /** The sheriff's office. The wanted board is the weapon shrine: three machines along the back wall, seen from the street through a wide door. */
    private static void sheriff(Site site, Sculpt s) {
        int f = F + 1;
        s.clear(-FACE, f, 59, -FACE, f + 2, 61);
        Halls.weaponShrine(site, s, -14, f, 60, Direction.EAST, Blocks.SPRUCE_PLANKS);
        // The cell, which has never held anybody: he didn't want to.
        s.box(-16, f, 63, -12, f + 3, 63, Blocks.IRON_BARS);
        s.set(-14, f, 63, Blocks.AIR);
        s.set(-14, f + 1, 63, Blocks.AIR);
        s.set(-16, f, 64, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        s.set(-15, f, 64, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        // A desk by the door, with the keys on it.
        s.set(-9, f, 57, Blocks.DARK_OAK_FENCE);
        s.set(-9, f + 1, 57, Blocks.BROWN_CARPET);
        s.set(-10, f, 57, Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        s.set(-9, f, 56, Blocks.LECTERN);
        for (int z : new int[] {58, 62}) for (int x : new int[] {-15, -10}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        // Who is wanted, pinned up outside.
        s.wallSign(-FACE + 1, f + 1, 57, Direction.EAST, "killclaude.sign.frontier.wanted_1", 4);
        s.wallSign(-FACE + 1, f + 1, 63, Direction.EAST, "killclaude.sign.frontier.wanted_2", 4);
        site.mapInsides.add(new AABB(-17, F, 55, -FACE, F + 7, 66));
    }

    /**
     * What was the telegraph office is a parlor: the world's shrine spot at the back, in front of a curtain with a wheel of fortune on
     * it, on red cloth, with a card table to each side. What stands there is the run's choice (docs/LOOT.md, "Shrines").
     */
    private static void parlor(Site site, Sculpt s) {
        int f = F + 1, mid = 45;
        s.clear(-FACE, f, mid, -FACE, f + 1, mid);
        site.shrineSpot(-13, f, mid, Direction.EAST);
        for (int x = -14; x <= -10; x++) for (int z = mid - 2; z <= mid + 2; z++) s.set(x, F, z, Math.abs(z - mid) == 2 || x == -10 ? Blocks.BLACK_WOOL : Blocks.RED_WOOL);
        // The curtain, in folds.
        for (int z = 42; z <= 48; z++) s.box(-15, f, z, -15, f + 4, z, z % 2 == 0 ? Blocks.RED_WOOL : Blocks.NETHER_WART_BLOCK);
        // The wheel: a hub, and eight spokes by turns.
        for (int up = -1; up <= 1; up++) for (int z = -1; z <= 1; z++) s.set(-15, f + 3 + up, mid + z, up == 0 && z == 0 ? Blocks.GOLD_BLOCK : (up + z) % 2 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.BLACK_WOOL);
        // Card tables along both sides.
        for (int x : new int[] {-14, -11, -9}) for (int z : new int[] {42, 48}) {
            s.set(x, f, z, Sculpt.facing(Blocks.BARREL, Direction.UP));
            s.set(x, f + 1, z, x == -11 ? Blocks.LANTERN.defaultBlockState() : Blocks.GREEN_CARPET.defaultBlockState());
        }
        for (int z : new int[] {43, 47}) for (int x : new int[] {-14, -9}) s.set(x, F + 6, z, Blocks.OCHRE_FROGLIGHT);
        s.wallSign(-FACE + 1, f + 1, mid - 2, Direction.EAST, "killclaude.sign.shrine_spot", 3);
        site.mapInsides.add(new AABB(-16, F, 41, -FACE, F + 7, 50));
        site.camera("shrine_spot", -2.5, f + 2.2, mid + 3, -13, f + 1, mid + 0.5).camera("shrine_spot_in", -8.2, f + 2.4, mid + 1.8, -13.5, f + 1.4, mid);
    }

    /** The bank is shut, and what is in it shows through the bars: he had read that a bank has gold in it, so it has, on shelves. */
    private static void bank(Sculpt s) {
        int f = F + 1;
        for (int z = BANK_Z0 + 2; z <= BANK_Z1 - 2; z++) {
            s.box(-12, f, z, -12, f + 3, z, Blocks.IRON_BARS);
            for (int h = 0; h < 3; h++) if ((z + h) % 2 == 0) s.set(-17, f + h, z, Blocks.GOLD_BLOCK);
        }
        s.set(-10, F + BANK_ROOF - F - 1, 105, Blocks.OCHRE_FROGLIGHT);
        s.set(-15, f + 4, 105, Blocks.OCHRE_FROGLIGHT);
        // A low wall round the roof, with a gap to the west where a jump from the tower lands.
        for (int x = BANK_BACK; x <= -FACE - 1; x++) for (int z = BANK_Z0; z <= BANK_Z1; z++) {
            boolean edge = x == BANK_BACK || z == BANK_Z0 || z == BANK_Z1;
            if (edge && !(x == BANK_BACK && Math.abs(z - 105) <= 2)) s.set(x, BANK_ROOF + 1, z, Blocks.STONE_BRICK_WALL);
        }
    }

    /** Something to climb at every other front: crates and barrels in a stair, up onto the awning. */
    private static void climbs(Sculpt s) {
        int[][] at = {{-1, 140}, {1, 137}, {1, 120}, {-1, 97}, {-1, 50}, {1, 57}};
        for (int[] c : at) {
            int side = c[0], z = c[1], x = side * (WALK + 1);
            s.box(Math.min(x, side * FACE), F, z, Math.max(x, side * (FACE + 1)), F, z, Mesa.EARTH);
            s.set(side * WALK, F + 1, z, Sculpt.facing(Blocks.BARREL, Direction.UP));
            s.box(x, F + 1, z, x, F + 2, z, Blocks.SPRUCE_PLANKS);
            s.set(x, F + 2, z, Sculpt.facing(Blocks.BARREL, side > 0 ? Direction.WEST : Direction.EAST));
            s.box(side * FACE, F + 1, z, side * FACE, F + 3, z, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
    }

    /** Grok was here, a little: a welcome nobody proof-read, and the same cactus five times. Claude's own four stand beside them, to compare. */
    private static void grok(Sculpt s) {
        s.box(9, F + 1, 166, 9, F + 3, 166, Blocks.LIGHT_GRAY_CONCRETE);
        s.box(9, F + 3, 165, 9, F + 4, 167, Blocks.LIGHT_GRAY_CONCRETE);
        s.wallSign(8, F + 4, 166, Direction.WEST, "killclaude.sign.frontier.welcom", 3);
        // The ground rises a block on either side of the stage stop, so each stands on what is there, not on the street's level.
        for (int i = 0; i < 5; i++) {
            int x = 12 + i * 3, z = 170, g = ground(s, x, z);
            s.set(x, g, z, Blocks.RED_SAND);
            s.box(x, g + 1, z, x, g + 3, z, Blocks.CACTUS);
        }
        int[] tall = {1, 2, 3, 2};
        for (int i = 0; i < 4; i++) {
            int x = -14 - i * 3, z = 170, g = ground(s, x, z);
            s.set(x, g, z, Blocks.RED_SAND);
            s.box(x, g + 1, z, x, g + tall[i], z, Blocks.CACTUS);
        }
        int post = ground(s, -12, 172);
        s.set(-12, post, 172, Blocks.RED_SAND);
        s.sign(-12, post + 1, 172, Direction.SOUTH, "killclaude.sign.frontier.cactus", 3);
    }

    /** The top of the land here and right beside it, whatever the street's level is: nothing planted on it has earth against its side. */
    private static int ground(Sculpt s, int x, int z) {
        int top = F;
        for (int[] by : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) top = Math.max(top, s.top(x + by[0], z + by[1], F + 4, F - 3));
        return top;
    }

    /**
     * Grok was here: a second Main Street, gray, laid straight across the first one beside the bank. Its paving runs over the
     * roadway and through the alley, and behind the bank it has six fronts of its own, every one with its door, its awning and
     * its name on the side that faces away from the street.
     */
    private static void grayStreet(Site site, Sculpt s) {
        int z0 = 111, z1 = 113, west = -37;
        Block[] walls = {Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_ANDESITE, Blocks.GRAY_CONCRETE, Blocks.STONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE};
        for (int x = west - 1; x <= FACE; x++) for (int z = z0; z <= z1; z++) {
            s.box(x, F - 2, z, x, F, z, Math.floorMod(x * 3 + z, 5) == 0 ? Blocks.STONE : Blocks.LIGHT_GRAY_CONCRETE);
            if (x < -FACE - 12) s.clear(x, F + 1, z, x, F + 9, z);
        }
        for (int i = 0; i < 6; i++) {
            boolean north = i % 2 == 1;
            int x0 = -25 - (i / 2) * 6, x1 = x0 + 4, mid = x0 + 2, z = north ? z1 + 1 : z0 - 1, out = north ? 1 : -1, high = 6 + i % 3;
            Direction faces = north ? Direction.SOUTH : Direction.NORTH;
            s.box(x0, F - 2, z, x1, F, z, Blocks.STONE);
            s.clear(x0, F + 1, z + out, x1, F + high, z + out);
            s.box(x0, F + 1, z, x1, F + high, z, walls[i]);
            // All of this on the wrong side.
            Town.door(s, mid, F + 1, z, faces, Blocks.IRON_DOOR);
            s.box(x0, F - 2, z + out, x1, F, z + out, Blocks.STONE);
            s.box(x0, F + 4, z + out, x1, F + 4, z + out, Sculpt.slab(Blocks.SMOOTH_STONE_SLAB, false));
            s.wallSign(mid + 1, F + 2, z + out, faces, "killclaude.sign.frontier.gray_" + (i + 1), 2);
        }
        s.wallSign(-23, F + 2, z1, Direction.NORTH, "killclaude.sign.frontier.gray_street", 3);
        site.camera("gray_street", -9, F + 3, 112, -34, F + 2, 112).camera("gray_backs", -31, F + 4, 122, -31, F + 2, 114);
    }

    /** A ladder up a wall. */
    static void ladder(Sculpt s, int x, int y0, int y1, int z, Direction faces) {
        for (int y = y0; y <= y1; y++) s.set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, faces));
    }
}
