package com.killclaude.world.plane;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A tower in the playground with a launch deck on it, as high as the hub's ledge stands over its bay. */
@PlaygroundStation
public final class PlanePlot extends BasicStation {
    private static final int WIDTH = 9, DEPTH = 16, TOP = 60, DECK = 12;
    /** In the plot's own coordinates. */
    private static final Planes.Pad PAD = new Planes.Pad(new Vec3(4.5, TOP + 1, DECK + 0.5), 0);

    private static @Nullable Planes.Field field;

    public PlanePlot() {
        super("plane", "PAPER PLANE", District.HUB, 31, Blocks.WHITE_WOOL);
    }

    /** In world coordinates. Where the plot lies never changes while the game runs. */
    static @Nullable Planes.Field field() {
        if (field == null) {
            Plot plot = PlaygroundBuilder.plot(new PlanePlot());
            if (plot != null) field = new Planes.Field(List.of(PAD), PAD.at(), 220).moved(Vec3.atLowerCornerOf(plot.origin()));
        }
        return field;
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("fly", "Take off", "look to steer", this::fly),
                StationButton.action("deck", "Do it yourself", "click the plane", this::stand));
    }

    private void fly(ServerPlayer player) {
        if (field() == null) return;
        ground(player);
        Planes.launch(player, field().pads().get(0));
    }

    private void stand(ServerPlayer player) {
        if (field() == null) return;
        ground(player);
        Planes.Pad pad = field().pads().get(0);
        PlaygroundBuilder.put(player, pad.at().add(0, 0, -4), pad.yaw());
    }

    private static void ground(ServerPlayer player) {
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, TOP + 8, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        BlockPos o = plot.origin();
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) for (int y = 0; y <= TOP; y++) {
            boolean edge = x == 2 || x == 6 || z == 2 || z == 6;
            if (edge || y == TOP) level.setBlock(o.offset(x, y, z), (y % 10 == 0 ? Blocks.WAXED_CUT_COPPER : Blocks.STONE_BRICKS).defaultBlockState(), 2);
        }
        for (int z = 7; z <= DECK; z++) for (int x = 2; x <= 6; x++) {
            level.setBlock(o.offset(x, TOP, z), (x == 4 ? Blocks.WAXED_CUT_COPPER : Blocks.SPRUCE_PLANKS).defaultBlockState(), 2);
            if ((x == 2 || x == 6) && z < DECK) level.setBlock(o.offset(x, TOP + 1, z), Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
        }
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) if ((x == 2 || x == 6 || z == 2) && !(x == 4 && z == 2)) level.setBlock(o.offset(x, TOP + 1, z), Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
    }
}
