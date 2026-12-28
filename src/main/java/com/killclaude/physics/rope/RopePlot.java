package com.killclaude.physics.rope;

import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The four kinds of rope to walk through, weights that hang on real ones, and two crates tied together. */
@PlaygroundStation
public final class RopePlot extends BasicStation {
    private static final int WIDTH = 25, HEIGHT = 14, DEPTH = 32, BEAM = 9, BEAM_Z = 17;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/ropes";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Bodies are there only while someone is this near, and go before their chunks can unload with them. */
    private static final double WAKE = 48, SLEEP = 64;

    private static int made, readyFor;

    public RopePlot() {
        super("ropes", "ROPES", District.PLOTS, 12, Blocks.BROWN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("walk", "Walk through", "four kinds", p -> at(p, 6.5, 2.5)),
                StationButton.action("weights", "Weights", "walk into them", p -> at(p, 12.5, 13.5)),
                StationButton.action("shove", "Shove them", "all three", this::shove),
                StationButton.action("pair", "Two crates", "one pulls one", p -> {
                    at(p, 12.5, 22.5);
                    p.getInventory().add(new ItemStack(PhysicsModule.TOOL_USE.get()));
                }),
                StationButton.action("reset", "Reset", "all back", p -> reset(p.serverLevel())));
    }

    private void at(ServerPlayer player, double x, double z) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        plot.put(player, x, 0, z, 0);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, 1);
        for (int[] post : new int[][] {{2, 6, 3}, {11, 6, 3}, {13, 6, 3}, {22, 6, 3}, {2, 11, 1}, {11, 11, 6}, {13, 11, 6}, {22, 11, 1}}) {
            s.box(post[0], 0, post[1], post[0], post[2], post[1], Blocks.STRIPPED_SPRUCE_LOG);
        }
        s.rope(new Vec3(3, 3.4, 6.5), new Vec3(11, 3.4, 6.5), 2.2, RopeLook.ROPE);
        s.rope(new Vec3(14, 3.4, 6.5), new Vec3(22, 3.4, 6.5), 2.2, RopeLook.CHAIN);
        s.rope(new Vec3(3, 1.4, 11.5), new Vec3(11, 6.4, 11.5), 0.1, RopeLook.CABLE);
        s.rope(new Vec3(14, 6.4, 11.5), new Vec3(22, 1.4, 11.5), 1.4, RopeLook.HEAVY_CHAIN);
        for (int x : new int[] {2, 22}) s.box(x, 0, BEAM_Z, x, BEAM, BEAM_Z, Blocks.STRIPPED_SPRUCE_LOG);
        s.box(3, BEAM, BEAM_Z, 21, BEAM, BEAM_Z, Blocks.SPRUCE_PLANKS);
        s.connect();
        volume.forEachSection((key, states) -> {
            for (int i = 0; i < states.length; i++) {
                if (states[i] == null) continue;
                level.setBlock(plot.at((SectionPos.x(key) << 4) + (i & 15), (SectionPos.y(key) << 4) + (i >> 8), (SectionPos.z(key) << 4) + (i >> 4 & 15)), states[i], FLAGS);
            }
        });
        volume.blockEntities().long2ObjectEntrySet().forEach(entry -> {
            BlockEntity entity = level.getBlockEntity(plot.origin().offset(BlockPos.of(entry.getLongKey())));
            if (entity == null) return;
            entity.loadWithComponents(entry.getValue(), level.registryAccess());
            entity.setChanged();
        });
    }

    private void reset(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) set(level, plot);
    }

    private static void set(ServerLevel level, Plot plot) {
        hang(level, plot, 6, 2, Blocks.BARREL.defaultBlockState(), 1, RopeLook.ROPE);
        hang(level, plot, 12, 2, Blocks.IRON_BLOCK.defaultBlockState(), 16, RopeLook.HEAVY_CHAIN);
        hang(level, plot, 18, 4, Blocks.HAY_BLOCK.defaultBlockState(), 2, RopeLook.CHAIN);
        BlockState crate = com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get().defaultBlockState();
        UUID a = body(level, plot.at(10, 0, 26), crate, 0.5), b = body(level, plot.at(14, 0, 26), crate, 0.5);
        if (a != null && b != null) {
            Ropes.tie(level, OWNER, RopeEnd.on(a, Vec3.atCenterOf(plot.at(10, 0, 26)).add(0.5, 0, 0)), RopeEnd.on(b, Vec3.atCenterOf(plot.at(14, 0, 26)).subtract(0.5, 0, 0)), 5, RopeLook.ROPE);
        }
        made = PhysicsRegistry.count(level, OWNER);
        readyFor = 0;
    }

    private static void hang(ServerLevel level, Plot plot, int x, int y, BlockState block, double mass, RopeLook look) {
        BlockPos at = plot.at(x, y, BEAM_Z);
        UUID id = body(level, at, block, mass);
        if (id == null) return;
        Vec3 knot = Vec3.atCenterOf(at).add(0, 0.5, 0), top = Vec3.atBottomCenterOf(plot.at(x, BEAM, BEAM_Z));
        Ropes.tie(level, OWNER, RopeEnd.at(top), RopeEnd.on(id, knot), top.distanceTo(knot), look);
    }

    private static UUID body(ServerLevel level, BlockPos at, BlockState block, double mass) {
        level.setBlock(at, block, FLAGS);
        UUID id = PhysicsRegistry.track(level, OWNER, SableBridge.assemble(level, at, at, at, name()));
        if (id != null) SableBridge.setMass(level, id, mass);
        return id;
    }

    private static String name() {
        return "kc_ropes";
    }

    private void shove(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        at(player, 12.5, 11.8);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        for (UUID id : PhysicsRegistry.bodies(level, OWNER)) {
            Vec3 at = SableBridge.position(level, id);
            if (at != null && at.z < plot.at(0, 0, 23).getZ()) SableBridge.addVelocity(level, id, new Vec3(1.5, 0, 6));
        }
    }

    /** As with the physics toys: built when someone comes, gone when everybody has left. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        SableBridge.removeStrays(level, name(), here);
        if (near > SLEEP) {
            PhysicsRegistry.remove(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && (here.isEmpty() || here.size() < made) && ++readyFor >= 3) {
            reset(level);
        }
    }
}
