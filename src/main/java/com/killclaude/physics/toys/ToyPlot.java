package com.killclaude.physics.toys;

import com.killclaude.KcIds;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Things to roll, blow about, tip and swing on, side by side. Left to right as you look at them: the swing, the stone and the crates, the ramp. */
@PlaygroundStation
public final class ToyPlot extends BasicStation {
    private static final int WIDTH = 35, HEIGHT = 16, DEPTH = 44;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/toys";
    private static final String TARGET = "kc_toy_target";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Bodies are there only while someone is this near, and go before their chunks can unload with them. */
    private static final double WAKE = 48, SLEEP = 64;

    // The ramp: from RAMP_TOP down to the ground, half a block a step.
    private static final int RAMP_X = 2, RAMP_TOP = 6, RAMP_FROM = 9;
    // The stone's two banks, the gap between them, and the stone at the edge of the first.
    private static final int BANK_X = 13, BANK = 4, GAP_FROM = 21, GAP_TO = 26, STONE = 9;
    // The swing over its pool.
    private static final int SWING_X = 29, SWING_Z = 23, SWING_Y = 3, ROPE = 7;
    static final BlockPos TNT = new BlockPos(17, 0, 6);
    private static final int FUSE = 40;

    private static int made;
    private static int readyFor;
    private static int fuse = -1;
    private static UUID lit;

    public ToyPlot() {
        super("toys", "PHYSICS TOYS", District.PLOTS, 10, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("roll", "Barrels", "push them down", p -> at(p, RAMP_X + 3.5, RAMP_TOP, 5.5)),
                StationButton.action("stone", "Tip the stone", "lean on it", p -> at(p, BANK_X + 4, BANK, 17.5)),
                StationButton.action("swing", "Swing", "W, then jump", p -> at(p, SWING_X + 0.5, SWING_Y, 15.5)),
                StationButton.action("bang", "Bang", "crates fly", this::bang),
                StationButton.action("crates", "Crates", "hit them", this::crates),
                StationButton.action("push", "Push a crate", "walk into it", this::push),
                StationButton.action("targets", "Tokens", "to hit", p -> targets(p.serverLevel())),
                StationButton.action("tool", "Tool Use", "grab + throw", p -> p.getInventory().add(new ItemStack(PhysicsModule.TOOL_USE.get()))),
                StationButton.action("reset", "Reset", "all back", p -> reset(p.serverLevel())));
    }

    private void at(ServerPlayer player, double x, double y, double z) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        plot.put(player, x, y, z, 0);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        ramp(level, plot);
        banks(level, plot);
        swing(level, plot);
        level.setBlock(plot.at(TNT.getX(), 0, TNT.getZ()), Blocks.TNT.defaultBlockState(), FLAGS);
        fill(level, plot, 14, -1, 3, 20, -1, 10, Blocks.SMOOTH_STONE.defaultBlockState());
    }

    private static void ramp(ServerLevel level, Plot plot) {
        BlockState wood = Blocks.SPRUCE_PLANKS.defaultBlockState(), rail = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        fill(level, plot, RAMP_X - 1, 0, 3, RAMP_X + 7, RAMP_TOP - 1, RAMP_FROM - 1, wood);
        for (int z = RAMP_FROM; z < RAMP_FROM + RAMP_TOP * 2; z++) {
            int halves = RAMP_TOP * 2 - (z - RAMP_FROM) - 1;
            if (halves > 1) fill(level, plot, RAMP_X, 0, z, RAMP_X + 6, halves / 2 - 1, z, wood);
            if (halves % 2 == 1) fill(level, plot, RAMP_X, halves / 2, z, RAMP_X + 6, halves / 2, z, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            for (int x : new int[] {RAMP_X - 1, RAMP_X + 7}) fill(level, plot, x, 0, z, x, (halves + 1) / 2, z, rail);
        }
        int end = RAMP_FROM + RAMP_TOP * 2;
        fill(level, plot, RAMP_X, -1, end, RAMP_X + 6, -1, DEPTH - 2, Blocks.SMOOTH_STONE.defaultBlockState());
        for (int x : new int[] {RAMP_X - 1, RAMP_X + 7}) fill(level, plot, x, 0, end, x, 0, DEPTH - 2, rail);
        fill(level, plot, RAMP_X - 1, 0, DEPTH - 1, RAMP_X + 7, 2, DEPTH - 1, Blocks.HAY_BLOCK.defaultBlockState());
    }

    private static void banks(ServerLevel level, Plot plot) {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        fill(level, plot, BANK_X, 0, 15, BANK_X + 7, BANK - 1, GAP_FROM - 1, stone);
        fill(level, plot, BANK_X, 0, GAP_TO + 1, BANK_X + 7, BANK - 1, 33, stone);
        fill(level, plot, BANK_X, -1, GAP_FROM, BANK_X + 7, -1, GAP_TO, Blocks.WATER.defaultBlockState());
        fill(level, plot, BANK_X + 1, 0, 14, BANK_X + 1, BANK - 1, 14, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        level.setBlock(plot.at(BANK_X + 4, BANK, 32), Blocks.GOLD_BLOCK.defaultBlockState(), FLAGS);
    }

    private static void swing(ServerLevel level, Plot plot) {
        BlockState wood = Blocks.SPRUCE_PLANKS.defaultBlockState(), post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        fill(level, plot, SWING_X - 3, 0, 13, SWING_X + 3, SWING_Y - 1, 19, wood);
        fill(level, plot, SWING_X - 1, 0, 12, SWING_X - 1, SWING_Y - 1, 12, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        fill(level, plot, SWING_X - 3, -1, 20, SWING_X + 3, -1, 31, Blocks.WATER.defaultBlockState());
        fill(level, plot, SWING_X - 3, 0, 32, SWING_X + 3, SWING_Y - 1, 42, wood);
        level.setBlock(plot.at(SWING_X, SWING_Y, 40), Blocks.GOLD_BLOCK.defaultBlockState(), FLAGS);
        int beam = SWING_Y + ROPE + 1;
        for (int x : new int[] {SWING_X - 4, SWING_X + 4}) fill(level, plot, x, 0, SWING_Z, x, beam, SWING_Z, post);
        fill(level, plot, SWING_X - 3, beam, SWING_Z, SWING_X + 3, beam, SWING_Z, wood);
    }

    private static void fill(ServerLevel level, Plot plot, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(plot.at(x0, y0, z0), plot.at(x1, y1, z1))) level.setBlock(pos, state, FLAGS);
    }

    // ---- What moves

    private void reset(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) set(level, plot);
    }

    private static void set(ServerLevel level, Plot plot) {
        for (int x : new int[] {1, 3, 5}) Toys.barrel(level, plot.at(RAMP_X + x, RAMP_TOP, 7), Direction.Axis.X, OWNER);
        for (int x : new int[] {2, 4}) Toys.crate(level, plot.at(RAMP_X + x, 0, 37), OWNER);
        Toys.standingStone(level, plot.at(BANK_X + 4, BANK, GAP_FROM - 1), Direction.SOUTH, STONE, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), OWNER);
        Toys.swing(level, plot.at(SWING_X, SWING_Y, SWING_Z), Direction.Axis.Z, ROPE, OWNER);
        for (int[] at : new int[][] {{15, 0, 7}, {17, 0, 8}, {17, 1, 8}, {19, 0, 7}}) Toys.crate(level, plot.at(at[0], at[1], at[2]), OWNER);
        level.setBlock(plot.at(TNT.getX(), 0, TNT.getZ()), Blocks.TNT.defaultBlockState(), FLAGS);
        made = PhysicsRegistry.count(level, OWNER);
        readyFor = 0;
    }

    /** Bodies aren't kept with the world: they are built when someone comes, and taken away when everybody has left. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        // What an unloaded chunk took with it comes back with the chunk, on top of the new ones.
        SableBridge.removeStrays(level, Toys.name(OWNER), Set.copyOf(here));
        if (near > SLEEP) {
            PhysicsRegistry.remove(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && (here.isEmpty() || here.size() < made) && ++readyFor >= 3) {
            reset(level);
        }
    }

    /** In front of fresh crates, to try a weapon on them. */
    private void crates(ServerPlayer player) {
        reset(player.serverLevel());
        at(player, 15.5, 0, 3.5);
    }

    /** Behind a fresh crate with room ahead. The pose shows only from outside, from behind or over the shoulder (docs/MOTION.md). */
    private void push(ServerPlayer player) {
        reset(player.serverLevel());
        at(player, 15.5, 0, 5.5);
    }

    private void bang(ServerPlayer player) {
        at(player, TNT.getX() + 0.5, 0, 0.5);
        fuse = FUSE;
        lit = player.getUUID();
    }

    /** The fuse of the button above. */
    static void tick(ServerLevel level) {
        if (fuse < 0 || level.dimension() != KcIds.PLAYGROUND) return;
        Plot plot = PlaygroundBuilder.plot(new ToyPlot());
        if (plot == null) return;
        Vec3 at = Vec3.atCenterOf(plot.at(TNT.getX(), 0, TNT.getZ()));
        if (fuse-- > 0) {
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.6, at.z, 2, 0.1, 0.1, 0.1, 0.01);
            if (fuse == FUSE - 1) level.playSound(null, at.x, at.y, at.z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
            return;
        }
        level.setBlock(BlockPos.containing(at), Blocks.AIR.defaultBlockState(), FLAGS);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2, 1);
        Push.blast(level, at.subtract(0, 0.4, 0), 4, 6, level.getServer().getPlayerList().getPlayer(lit));
    }

    /** Frozen, so that they wait to be hit. */
    private void targets(ServerLevel level) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        for (Entity old : level.getEntities((Entity) null, AABB.of(plot.box()).inflate(4), e -> e.getTags().contains(TARGET))) old.discard();
        double[][] spots = {{RAMP_X + 1.5, 0, 35.5}, {RAMP_X + 3.5, 0, 36.5}, {RAMP_X + 5.5, 0, 35.5}, {BANK_X + 4, BANK, 28.5}, {BANK_X + 3.5, BANK, 27.5}};
        for (double[] spot : spots) {
            if (!(BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level) instanceof Mob mob)) continue;
            Vec3 at = Vec3.atLowerCornerOf(plot.origin()).add(spot[0], spot[1], spot[2]);
            mob.moveTo(at.x, at.y, at.z, 180, 0);
            mob.yBodyRot = mob.yHeadRot = 180;
            mob.setNoAi(true);
            mob.addTag(TARGET);
            level.addFreshEntity(mob);
        }
    }
}
