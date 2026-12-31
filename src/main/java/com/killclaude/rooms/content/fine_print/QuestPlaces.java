package com.killclaude.rooms.content.fine_print;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Where the two Subagent quests of The Fine Print are played (docs/SUBAGENTS.md §4). The level builds the ground and the paper
 * catapult; what moves or vanishes is put there by the quest itself.
 */
final class QuestPlaces {
    private QuestPlaces() {}

    /** Parry: the mat one stands on, the catapult it faces, and where the lost one stands. All on the sheets east of the inkwell. */
    private static final int MAT_X = -87, PARRY_Z = -96, CATAPULT_X = -99, PARRY_HOME_Z = -91;

    /**
     * Search: where the lost one stands, and then note, page, note, page, note, page. A note lies beside what came before it, so
     * that the next one is found where the last page was.
     */
    private static final int[] SEARCH_HOME = {-10, 80};
    private static final int[][] TRAIL = {{-12, 80}, {66, 88}, {68, 88}, {36, -60}, {34, -60}, {-46, -58}};

    /** Nothing grows here, and nothing else is put here. */
    static boolean near(int x, int z) {
        if (x >= CATAPULT_X - 6 && x <= MAT_X + 6 && z >= PARRY_Z - 7 && z <= PARRY_HOME_Z + 6) return true;
        if (Math.abs(x - SEARCH_HOME[0]) <= 4 && Math.abs(z - SEARCH_HOME[1]) <= 6) return true;
        for (int[] at : TRAIL) if (Math.abs(x - at[0]) <= 4 && Math.abs(z - at[1]) <= 4) return true;
        return false;
    }

    static void build(Site site, Sculpt s, Land land) {
        parry(site, s, land);
        search(site, s, land);
    }

    private static void parry(Site site, Sculpt s, Land land) {
        int y = land.top(MAT_X, PARRY_Z), f = y + 1, x = CATAPULT_X, z = PARRY_Z;
        for (int px = CATAPULT_X - 2; px <= MAT_X + 2; px++) for (int pz = PARRY_Z - 3; pz <= PARRY_HOME_Z + 5; pz++) level(s, px, y, pz);
        // The mat to stand on: brown card, five square, with a dark middle.
        s.box(MAT_X - 2, y, z - 2, MAT_X + 2, y, z + 2, PaperBlocks.CARD.get());
        s.set(MAT_X, y, z, PaperBlocks.CLOTH.get());
        // The catapult: a card sled, two cane posts, and an arm that leans towards the mat with its cup of ink.
        s.box(x - 2, f, z - 1, x + 1, f, z + 1, PaperBlocks.CARD_PALE.get());
        for (int side = -1; side <= 1; side += 2) for (int h = 1; h <= 2; h++) s.set(x, f + h, z + side, PaperBlocks.cane(Direction.Axis.Y));
        s.set(x, f + 2, z, PaperBlocks.cane(Direction.Axis.Z));
        s.set(x - 1, f + 1, z, PaperBlocks.cane(Direction.Axis.Y));
        s.set(x, f + 3, z, PaperBlocks.cane(Direction.Axis.X));
        s.set(x + 1, f + 3, z, PaperBlocks.INK.get());

        site.quest("parry", new BlockPos(MAT_X, f, PARRY_HOME_Z), new BlockPos(x + 2, f + 3, z), new BlockPos(MAT_X, f, z));
        site.camera("quest_parry", MAT_X + 5, f + 4, PARRY_HOME_Z + 7, CATAPULT_X + 4, f + 1, PARRY_Z)
                .camera("quest_parry_far", MAT_X + 14, f + 12, PARRY_Z + 16, CATAPULT_X - 4, f, PARRY_Z - 2);
    }

    private static void search(Site site, Sculpt s, Land land) {
        BlockPos home = spot(s, land, SEARCH_HOME[0], SEARCH_HOME[1]);
        BlockPos[] marks = new BlockPos[TRAIL.length];
        for (int i = 0; i < TRAIL.length; i++) marks[i] = spot(s, land, TRAIL[i][0], TRAIL[i][1]);
        site.quest("search", home, marks);
        site.camera("quest_search", home.getX() + 6, home.getY() + 5, home.getZ() + 9, home.getX() - 1, home.getY(), home.getZ());
        // Straight down enough to see past the crowns, on each of the three pages.
        for (int i = 1; i < marks.length; i += 2) {
            BlockPos p = marks[i];
            site.camera("quest_page_" + (i + 1) / 2, p.getX() + 1, p.getY() + 14, p.getZ() + 7, p.getX(), p.getY(), p.getZ());
        }
    }

    /** A small clear patch of page, and the place on it where a foot or a thing goes. */
    private static BlockPos spot(Sculpt s, Land land, int x, int z) {
        int y = land.top(x, z);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level(s, x + dx, y, z + dz);
        return new BlockPos(x, y + 1, z);
    }

    private static void level(Sculpt s, int x, int y, int z) {
        for (int h = y; h > y - 4 && s.v.isAir(x, h, z); h--) s.set(x, h, z, PaperBlocks.PAGE.get());
        s.clear(x, y + 1, z, x, y + 5, z);
    }
}
