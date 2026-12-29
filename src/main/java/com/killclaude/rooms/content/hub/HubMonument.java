package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The monument (docs/HUB.md §2): a slot for each branch in the game. Each player's own game draws the wool they have earned
 * ({@code world/hub/client/MonumentWool}).
 */
public final class HubMonument {
    private HubMonument() {}

    private static final Plot MONUMENT = Homestead.plot("hub_monument");
    /** How many blocks from the middle the monument's wall stands, and how many niches it has in each of its two rows. */
    private static final int ROUND = 5, ROW = 9;

    /** The niches wool goes into, in the order the branches came into the game: lower row first, from the south end. */
    public static final List<BlockPos> SLOTS = slots();

    private static List<BlockPos> slots() {
        List<BlockPos> out = new ArrayList<>();
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < ROW; i++) {
                double a = Math.PI / 2 * 1.12 - i * Math.PI * 1.12 / (ROW - 1);
                out.add(new BlockPos((int) Math.round(MONUMENT.x() + Math.cos(a) * ROUND), MONUMENT.y() + 2 + row * 2, (int) Math.round(MONUMENT.z() + Math.sin(a) * ROUND)));
            }
        }
        return List.copyOf(out);
    }

    /** Half a ring of stone that opens to the yard: two rows of niches, and room for more when there are more worlds. */
    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        int x = MONUMENT.x(), z = MONUMENT.z(), g = MONUMENT.y(), f = g + 1;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
                if (d < 6.9) s.set(x + dx, g, z + dz, d > 3.4 && d < 4.4 ? Mix.of(Blocks.WAXED_CUT_COPPER) : Lodge.BRICK);
                boolean wall = d > 4.4 && d < 6.5 && Math.abs(a) < Math.PI / 2 * 1.24;
                if (!wall) continue;
                int top = f + 4 + (int) Math.round(1.6 * Math.cos(a * 0.8));
                s.box(x + dx, f, z + dz, x + dx, top, z + dz, Lodge.BRICK);
                s.set(x + dx, top + 1, z + dz, d > 5.6 ? Mix.of(slab(Blocks.STONE_BRICK_SLAB, false)) : Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, false)));
            }
        }
        // A branch that is in the game has an open niche with its color in front. The others are still shut.
        List<Wings.Wing> wings = Wings.all();
        for (int i = 0; i < SLOTS.size(); i++) {
            BlockPos slot = SLOTS.get(i);
            Vec3 in = new Vec3(x - slot.getX(), 0, z - slot.getZ()).normalize();
            int nx = (int) Math.round(slot.getX() + in.x), nz = (int) Math.round(slot.getZ() + in.z);
            s.clear(nx, slot.getY() - 1, nz, nx, slot.getY() + 1, nz);
            if (i >= wings.size()) {
                s.set(slot.getX(), slot.getY(), slot.getZ(), Blocks.CHISELED_STONE_BRICKS);
                continue;
            }
            s.set(slot.getX(), slot.getY(), slot.getZ(), Sculpt.AIR);
            s.set(slot.getX(), slot.getY() - 1, slot.getZ(), tile(wings.get(i).wool()));
            s.set(slot.getX(), slot.getY() + 1, slot.getZ(), Blocks.WAXED_COPPER_BLOCK);
        }
        // Behind the niches it stays closed.
        for (int dx = 0; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 5.6 && d < 6.5) for (int y = f; y <= f + 4; y++) if (s.v.isAir(x + dx, y, z + dz) && !SLOTS.contains(new BlockPos(x + dx, y, z + dz))) s.set(x + dx, y, z + dz, Lodge.BRICK);
        }
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, f, f), Mix.of(Blocks.SMOOTH_STONE));
        s.set(x, f + 1, z, before ? Blocks.CRACKED_STONE_BRICKS : Blocks.CHISELED_STONE_BRICKS);
        s.set(x, f + 2, z, Blocks.LANTERN);
        s.chat(x - 5, f, z + 3, "killclaude.hub.sign.monument");
        Lodge.lawn(s, MONUMENT);
        site.camera("mono_front", x - 10, f + 4, z + 2, x + 2, f + 2, z).camera("mono_near", x - 2, f + 1.7, z, x + 5, f + 2, z + 1);
    }

    /** Glazed tile in the color of a wool. */
    private static Block tile(Block wool) {
        return BuiltInRegistries.BLOCK.get(BuiltInRegistries.BLOCK.getKey(wool).withPath(path -> path.replace("_wool", "_glazed_terracotta")));
    }
}
