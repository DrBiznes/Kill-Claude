package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The worktables with the miniature worlds (docs/HUB.md §4a), to both sides of the last climb to the gate. */
public final class HubTables {
    private HubTables() {}

    /** On the path, just before the first of them. The height is the ground's. */
    public static final Vec3 BEFORE_THEM = new Vec3(0.5, Homestead.UPLAND + 16, -32.5);

    /** The block a world's table stands on the ground with. */
    public static BlockPos at(int world) {
        Plot plot = Homestead.plot(MiniWorld.ALL.get(world).plot());
        return new BlockPos(plot.x(), plot.y() + 1, plot.z());
    }

    static void build(Site site) {
        Sculpt s = site.sculpt;
        // All of them are lawn, with a table or without: a bare patch would tell a player that something is still to come.
        for (Plot plot : Homestead.PLOTS) {
            if (!plot.id().startsWith("table_")) continue;
            int r = plot.radius();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (Math.hypot(x, z) < r + 0.5) s.set(plot.x() + x, plot.y(), plot.z() + z, Blocks.GRASS_BLOCK);
        }
        for (int i = 0; i < MiniWorld.ALL.size(); i++) {
            BlockPos at = at(i);
            s.set(at.getX(), at.getY(), at.getZ(), WorldTables.BLOCK.get().defaultBlockState().setValue(WorldTableBlock.WORLD, i)
                    .setValue(WorldTableBlock.FACING, Homestead.plot(MiniWorld.ALL.get(i).plot()).faces()));
        }
    }
}
