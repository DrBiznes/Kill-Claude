package com.killclaude.rooms.lift;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import com.killclaude.rooms.style.LiftStation;
import com.killclaude.world.ArenaSpawner;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A short chairlift in the playground, with everything a long one has. */
@PlaygroundStation
public final class LiftPlot extends BasicStation {
    private static final int WIDTH = 13, HEIGHT = 26, DEPTH = 42, RISE = 10;
    /** In the plot's own coordinates: feet are at 0. */
    private static final Lift LIFT = Lift.between("playground", new Vec3(6.5, 0, 6.5), new Vec3(6.5, RISE, 35.5), new Vec3(6.5, 10, 21.5));

    public LiftPlot() {
        super("chairlift", "CHAIRLIFT", District.WORLDS, 14, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Ride up", "wait on the mat", player -> board(player, false)),
                StationButton.action("down", "Ride down", "from the top", player -> board(player, true)),
                StationButton.asPlayer("terraces", "On The Terraces", "starts a run", "killclaude run trial lift terraces"));
    }

    private void board(ServerPlayer player, boolean high) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        // The lift lets anyone who flies pass.
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 at = new LiftPath(LIFT).boarding(high);
        plot.put(player, at.x, at.y, at.z, high ? 180 : 0);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, 1);
        s.box(0, -2, 0, WIDTH - 1, -1, DEPTH - 1, Blocks.GRASS_BLOCK);
        // What the upper station stands on.
        s.box(4, 0, 32, 8, RISE - 1, 38, Blocks.SMOOTH_SANDSTONE);
        LiftStation.build(s, LIFT, (x, z) -> {});
        s.connect();
        volume.forEachSection((key, states) -> {
            for (int i = 0; i < states.length; i++) {
                BlockState state = states[i];
                BlockPos at = new BlockPos((SectionPos.x(key) << 4) + (i & 15), (SectionPos.y(key) << 4) + (i >> 8), (SectionPos.z(key) << 4) + (i >> 4 & 15));
                if (state != null && at.getY() >= -1) level.setBlock(plot.origin().offset(at), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        volume.blockEntities().long2ObjectEntrySet().forEach(entry -> {
            BlockEntity entity = level.getBlockEntity(plot.origin().offset(BlockPos.of(entry.getLongKey())));
            if (entity == null) return;
            entity.loadWithComponents(entry.getValue(), level.registryAccess());
            entity.setChanged();
        });
    }

    /** The lift itself is not saved. A rebuild takes it away with the other fixtures. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Lift lift = LIFT.moved(Vec3.atLowerCornerOf(plot.origin()));
        BlockPos middle = BlockPos.containing(lift.low().lerp(lift.high(), 0.5));
        if (!level.isPositionEntityTicking(middle)) return;
        if (level.getEntities(LiftModule.CHAIRLIFT.get(), e -> e.blockPosition().equals(middle)).isEmpty()) ChairliftEntity.spawn(level, lift, ArenaSpawner.FIXTURE);
    }
}
