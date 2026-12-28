package com.killclaude.rooms.content.fine_print;

import com.killclaude.director.LootRolls;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The small places in the margins of The Fine Print: food, shop, shrines and the big chest (docs/layers/fine_print/README.md §2). */
final class Margins {
    private Margins() {}

    static void build(Site site, Sculpt s, Land land) {
        tea(site, s);
        shop(site, s);
        chess(site, s);
        mountain(site, s);
        reroll(site, s);
        bigChest(site, s);
        Plot entry = FinePrint.plot("entry");
        s.chat(entry.x() - 5, entry.y() + 2, entry.z() - 5, "killclaude.sign.fine_print.request");
    }

    /** Tea and a biscuit: a cup as tall as a house, and the counter is what is left of the saucer's edge. */
    private static void tea(Site site, Sculpt s) {
        Plot p = FinePrint.plot("food");
        int f = p.y() + 1;
        Canteen.build(site, s, p.x(), f, p.z(), p.faces(), new Canteen.Look(PaperBlocks.CARD.get().defaultBlockState(), Sculpt.slab(PaperBlocks.CARD_SLAB.get(), true),
                PaperBlocks.CARD_PALE.get().defaultBlockState(), Blocks.BIRCH_FENCE.defaultBlockState(), PaperBlocks.PAGE.get(), PaperBlocks.CLOTH.get(), PaperBlocks.CARD.get()));
        double cx = p.x() - 13.5, cz = p.z() + 0.5;
        Mix china = Mix.of(Blocks.WHITE_CONCRETE), blue = Mix.of(Blocks.LIGHT_BLUE_CONCRETE);
        // The saucer lies on the page as it is, so it gets a foot down to wherever that is.
        s.fill(Sdf.cone(cx, cz, 6, 9.6, f - 4, f), china);
        s.fill(Sdf.cylinder(cx, cz, 9.9, f + 1, f + 1).cut(Sdf.cylinder(cx, cz, 8.6, f + 1, f + 1)), blue);
        s.fill(Sdf.cone(cx, cz, 4, 7.4, f + 1, f + 12), china);
        s.fill(Sdf.cylinder(cx, cz, 7.6, f + 13, f + 13), blue);
        s.carve(Sdf.cone(cx, cz, 4.6, 6.4, f + 6, f + 13));
        s.fill(Sdf.cylinder(cx, cz, 6.1, f + 11, f + 11), Mix.of(Blocks.ORANGE_TERRACOTTA));
        // Its handle, a tea bag's label on a string, and the biscuit.
        for (int i = 0; i <= 40; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 40;
            s.fill(Sdf.sphere(cx, f + 7 + Math.sin(a) * 4, cz - 6.2 - Math.cos(a) * 4.2, 1.1), china);
        }
        for (int h = 5; h <= 12; h++) s.set((int) cx + 7, f + h, (int) cz + 2, h > 7 ? Blocks.WHITE_CONCRETE : PaperBlocks.CLOTH.get());
        s.box((int) cx + 7, f + 4, (int) cz + 1, (int) cx + 7, f + 7, (int) cz + 3, PaperBlocks.CLOTH.get());
        for (int dx = -5; dx <= 5; dx++) for (int dz = -4; dz <= 4; dz++) {
            boolean scallop = Math.abs(dx) == 5 && Math.floorMod(dz, 2) == 1 || Math.abs(dz) == 4 && Math.floorMod(dx, 2) == 1;
            if (scallop) continue;
            int x = (int) cx + 2 + dx, z = (int) cz + 14 + dz, y = s.top(x, z, f + 2, f - 5) + 1;
            for (int h = y; h <= f + 1; h++) s.set(x, h, z, Math.abs(dx) % 3 == 0 && Math.abs(dz) % 2 == 0 && h == f + 1 ? Blocks.BROWN_TERRACOTTA : Blocks.SMOOTH_SANDSTONE);
        }
        site.camera("tea", p.x() + 14, f + 6, p.z() + 9, p.x() - 6, f + 4, p.z());
    }

    /** A librarian's desk under an arch of card. Whatever you buy is stamped. */
    private static void shop(Site site, Sculpt s) {
        Plot p = FinePrint.plot("shop");
        int px = p.x(), f = p.y() + 1, pz = p.z();
        // An open book on end, as a roof: two boards that lean together, with their pages under them.
        for (int z = pz - 7; z <= pz + 7; z++) for (int i = 0; i <= 8; i++) {
            int y = f + 9 - (i + 1) / 2;
            boolean end = Math.abs(z - pz) == 7;
            for (int side = -1; side <= 1; side += 2) {
                s.set(px + side * i, y + 1, z, PaperBlocks.CLOTH.get());
                if (i < 8) s.set(px + side * i, y, z, end ? PaperBlocks.CARD_PALE.get() : PaperBlocks.PAGE.get());
            }
        }
        for (int dx = -7; dx <= 7; dx += 14) for (int dz = -6; dz <= 6; dz += 12) s.box(px + dx, f, pz + dz, px + dx, f + 5, pz + dz, PaperBlocks.CARD_PALE.get());
        for (int dz = -4; dz <= 4; dz += 4) {
            s.set(px, f + 8, pz + dz, PaperBlocks.cane(Direction.Axis.Y));
            s.set(px, f + 7, pz + dz, PaperBlocks.SHADE.get());
        }
        // Shelves of books behind the desk.
        for (int z = pz - 6; z <= pz + 6; z++) for (int h = 0; h <= 4; h++) s.set(px - 7, f + h, z, Math.floorMod(z - pz, 6) == 0 ? PaperBlocks.CARD.get() : h % 2 == 1 || Math.abs(z - pz) < 6 && h < 4 ? Blocks.BOOKSHELF : PaperBlocks.CARD.get());
        LootRolls.Kind[] kinds = {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON, LootRolls.Kind.ITEM};
        for (int i = 0; i < 3; i++) {
            int z = pz - 4 + i * 4;
            s.set(px + 2, f, z, PaperBlocks.CARD_PALE.get());
            site.goods("shop_" + kinds[i].name().toLowerCase(Locale.ROOT) + (i == 2 ? "_2" : ""), px + 2, f + 1, z, kinds[i]);
        }
        for (int z = pz - 4; z <= pz + 4; z++) s.set(px - 2, f, z, Math.abs(z - pz) == 4 ? PaperBlocks.CARD_PALE.get().defaultBlockState() : Sculpt.slab(PaperBlocks.CARD_SLAB.get(), true));
        s.set(px - 2, f + 1, pz - 4, PaperBlocks.SHADE.get());
        // The stamp and its pad.
        s.set(px - 2, f + 1, pz + 4, Blocks.STRIPPED_DARK_OAK_WOOD);
        site.clerk(Site.Trade.SHOP, px - 4, f, pz, Direction.EAST, 1);
        site.mapInsides.add(new AABB(px - 8, f - 1, pz - 7, px + 9, f + 10, pz + 8));
        site.camera("shop", px + 17, f + 5, pz + 9, px, f + 3, pz);
    }

    /** The combat shrine stands on a chess board that somebody drew into the margin, with the men that were taken round it. */
    private static void chess(Site site, Sculpt s) {
        Plot p = FinePrint.plot("combat_shrine");
        int px = p.x(), g = p.y(), f = g + 1, pz = p.z();
        for (int dx = -8; dx < 8; dx++) for (int dz = -8; dz < 8; dz++) {
            if (Math.floorMod(Math.floorDiv(dx, 2) + Math.floorDiv(dz, 2), 2) == 0 && Math.hypot(dx + 0.5, dz + 0.5) < 10.5) s.set(px + dx, g, pz + dz, PaperBlocks.CARD_PALE.get());
        }
        int[][] men = {{12, -7}, {14, 2}, {11, 9}, {2, 13}, {-6, 13}, {0, -14}, {-7, -13}};
        for (int i = 0; i < men.length; i++) man(s, px + men[i][0], pz + men[i][1], 5 + i * 5 % 4, i % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : PaperBlocks.CARD_BLACK.get(), i % 3);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int x = px + (int) Math.round(Math.cos(a) * 8), z = pz + (int) Math.round(Math.sin(a) * 8);
            spawns.add(i % 4 == 3 ? Site.air(x, g + 6, z) : Site.ground(x, f, z));
        }
        site.combatShrine("combat", px, f, pz, p.faces(), spawns);
        site.camera("combat", px - 18, f + 7, pz + 8, px, f + 1, pz);
    }

    /** A pawn, a rook or a king, from the ground there is. */
    private static void man(Sculpt s, int x, int z, int high, Block block, int kind) {
        int y = s.top(x, z, 80, 50) + 1;
        double cx = x + 0.5, cz = z + 0.5;
        Mix mix = Mix.of(block);
        s.fill(Sdf.cone(cx, cz, 2.6, 2.2, y - 2, y), mix);
        s.fill(Sdf.cone(cx, cz, 1.7, 1.1, y + 1, y + high), mix);
        if (kind == 0) s.fill(Sdf.sphere(cx, y + high + 1.5, cz, 1.9), mix);
        else if (kind == 1) {
            s.fill(Sdf.cylinder(cx, cz, 2.3, y + high, y + high + 1), mix);
            for (int i = 0; i < 4; i++) s.set(x + (i < 2 ? i * 4 - 2 : 0), y + high + 2, z + (i < 2 ? 0 : i * 4 - 10), block);
        } else {
            s.fill(Sdf.cone(cx, cz, 1.2, 2, y + high, y + high + 2), mix);
            s.box(x, y + high + 3, z, x, y + high + 6, z, block);
            s.box(x - 1, y + high + 5, z, x + 1, y + high + 5, z, block);
        }
    }

    /** A mountain as a child cuts one out: three sheets with a jagged top and white tips. */
    private static void mountain(Site site, Sculpt s) {
        Plot p = FinePrint.plot("mountain_shrine");
        int f = p.y() + 1;
        int[][] peaks = {{7, 0, 13}, {9, 5, 9}, {9, -5, 10}};
        for (int[] peak : peaks) for (int u = -peak[2]; u <= peak[2]; u++) for (int h = -4; h <= peak[2]; h++) {
            if (Math.abs(u) > (peak[2] - h) * 0.7) continue;
            boolean snow = h > peak[2] * 0.66 + Math.floorMod(u, 3), edge = Math.abs(u) + 1 > (peak[2] - h) * 0.7;
            int x = p.x() + peak[0], z = p.z() + peak[1] + u;
            if (h < 0 && !s.v.isAir(x, f + h, z)) continue;
            s.set(x, f + h, z, snow || edge ? PaperBlocks.CARD_PALE.get() : peak[0] == 7 ? Blocks.LIGHT_BLUE_TERRACOTTA : Blocks.CYAN_TERRACOTTA);
        }
        site.mountainShrine("mountain", p.x(), f, p.z(), p.faces());
        site.camera("mountain", p.x() - 12, f + 5, p.z() + 6, p.x() + 4, f + 3, p.z());
    }

    /** The weapon shrine, before a rubber as big as a cart: what was written can be written again. */
    private static void reroll(Site site, Sculpt s) {
        Plot p = FinePrint.plot("reroll_shrine");
        int f = p.y() + 1, px = p.x(), pz = p.z();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -9; dz <= -6; dz++) for (int h = -3; h <= 4; h++) {
            if (h < 0 && !s.v.isAir(px + dx, f + h, pz + dz)) continue;
            s.set(px + dx, f + h, pz + dz, dx < 1 + (h + 3) / 4 ? Blocks.PINK_TERRACOTTA : Blocks.LIGHT_BLUE_TERRACOTTA);
        }
        Halls.weaponShrine(site, s, px, f, pz, p.faces(), PaperBlocks.CARD_PALE.get());
        BlockPos note = new BlockPos(px + 4, f, pz + 2);
        s.sign(note.getX(), note.getY(), note.getZ(), Direction.SOUTH, "killclaude.sign.shrine", 3);
    }

    /** Free, once the first wool is in: a present, with its ribbon crossed over the ground. */
    private static void bigChest(Site site, Sculpt s) {
        Plot p = FinePrint.plot("big_chest");
        int g = p.y(), f = g + 1, px = p.x(), pz = p.z();
        for (int d = -4; d <= 4; d++) {
            s.set(px + d, g, pz, PaperBlocks.BAND.get());
            s.set(px, g, pz + d, PaperBlocks.BAND.get());
        }
        s.box(px - 1, f, pz - 1, px + 1, f, pz + 1, PaperBlocks.CARD_PALE.get());
        s.set(px, f + 1, pz, Sculpt.facing(Blocks.ENDER_CHEST, p.faces()));
        site.bigChest = new BlockPos(px, f + 1, pz);
        site.camera("big_chest", px - 9, f + 5, pz + 5, px, f + 1, pz);
    }
}
