package com.killclaude.playground.stations;

import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.EnemyTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Every enemy and boss on show, standing still side by side: do they look like one crew, and can you tell them apart from
 * 20 blocks (docs/ENEMIES.md §1)? Fills itself. Also the example of a station with ground of its own.
 */
@PlaygroundStation
public final class LineUpStation implements Station {
    private static final int SPACING = 6, PER_ROW = 8, ROW_DEPTH = 8, FRONT = 22;

    @Override
    public String id() {
        return "line_up";
    }

    @Override
    public String title() {
        return "LINE-UP";
    }

    @Override
    public Block colour() {
        return Blocks.WHITE_CONCRETE;
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("near", "Up close", "4 blocks", player -> stand(player, 4)),
                StationButton.action("far", "From afar", "20 blocks", player -> stand(player, 20)));
    }

    private void stand(ServerPlayer player, int away) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) plot.put(player, plot.size().getX() / 2.0, 0, FRONT - away, 0);
    }

    @Override
    public Vec3i ground() {
        int rows = Math.max(1, (EnemyTypes.all().size() + PER_ROW - 1) / PER_ROW);
        return new Vec3i(PER_ROW * SPACING + 2, 12, FRONT + rows * ROW_DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        List<EnemyTypes.Entry> all = EnemyTypes.all();
        for (int i = 0; i < all.size(); i++) {
            // Each row behind stands two blocks higher.
            int row = i / PER_ROW, x = 1 + (i % PER_ROW) * SPACING, z = FRONT + row * ROW_DEPTH, up = 1 + row * 2;
            for (BlockPos pos : BlockPos.betweenClosed(plot.at(x, 0, z), plot.at(x + 4, up - 1, z + 4))) {
                level.setBlock(pos, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            if (!(BuiltInRegistries.ENTITY_TYPE.get(all.get(i).id()).create(level) instanceof Mob mob)) continue;
            mob.moveTo(plot.origin().getX() + x + 2.5, plot.origin().getY() + up, plot.origin().getZ() + z + 2.5, 180, 0);
            mob.yHeadRot = mob.yBodyRot = 180;
            mob.setNoAi(true);
            mob.setInvulnerable(true);
            mob.setCustomName(Component.literal(all.get(i).name()));
            mob.setCustomNameVisible(true);
            PlaygroundEntities.add(level, mob);
        }
    }
}
