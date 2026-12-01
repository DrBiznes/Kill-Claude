package com.killclaude.world;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Stamps the playground: hub pad, the open arena, the physics yard and the button consoles.
 * Idempotent; rebuilds when {@link #BUILD_VERSION} changes. Everything a button does is a plain
 * command in a command block, so a console can be read and edited in game.
 */
public final class PlaygroundBuilder {
    private PlaygroundBuilder() {}

    /** Bump to make existing playground worlds rebuild the next time someone arrives. */
    public static final int BUILD_VERSION = 3;

    private static final String DATA_NAME = "killclaude_playground";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int Y = Playground.GROUND_Y;

    /** Everything we ever place is inside this box (x, z); rebuild resets it to flat grass. */
    private static final int MIN_X = -50, MAX_X = 30, MIN_Z = -56, MAX_Z = 30, CLEAR_TOP_Y = Y + 40;

    // Physics yard, west of the hub. The physics console stands on its east edge, looking in.
    static final int YARD_MIN_X = -46, YARD_MAX_X = -17, YARD_MIN_Z = -52, YARD_MAX_Z = -23;
    /** Loose props appear here and fall. */
    public static final BlockPos PROP_DROP = new BlockPos(-31, Y + 4, -37);
    /** Ground-level spots for props that are built in place. */
    public static final BlockPos WALL_SPOT = new BlockPos(-36, Y + 1, -29);
    public static final BlockPos SEESAW_SPOT = new BlockPos(-33, Y + 1, -46);
    private static final BlockPos JENGA_SPOT = new BlockPos(-41, Y + 1, -42);

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState HUB_FLOOR = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState PATH = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState YARD_FLOOR = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState YARD_EDGE = Blocks.YELLOW_CONCRETE.defaultBlockState();
    private static final BlockState MARK = Blocks.SEA_LANTERN.defaultBlockState();

    /** One button: sign text comes from {@code killclaude.playground.btn.<id>} (and {@code .sub} if set). */
    private record Button(String id, boolean sub, String command) {}

    private static Button button(String id, String command) {
        return new Button(id, false, command);
    }

    private static Button buttonSub(String id, String command) {
        return new Button(id, true, command);
    }

    public static void ensureBuilt(ServerLevel level) {
        if (state(level).version != BUILD_VERSION) rebuild(level);
    }

    public static void rebuild(ServerLevel level) {
        long start = System.nanoTime();
        ArenaSpawner.clear(level);
        SableBridge.removeAll(level);
        flatten(level);
        ArenaBuilder.stampOpen(level);
        hub(level);
        yard(level);
        consoles(level);
        ArenaBuilder.BuildState state = state(level);
        state.version = BUILD_VERSION;
        state.setDirty();
        KillClaude.LOGGER.info("Built playground v{} in {} ms", BUILD_VERSION, (System.nanoTime() - start) / 1_000_000);
    }

    private static ArenaBuilder.BuildState state(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ArenaBuilder.BuildState.FACTORY, DATA_NAME);
    }

    private static void flatten(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                // The layer under the surface holds the consoles' command blocks.
                if (!level.getBlockState(pos.set(x, Y - 1, z)).is(Blocks.DIRT)) level.setBlock(pos, Blocks.DIRT.defaultBlockState(), FLAGS);
                if (!level.getBlockState(pos.set(x, Y, z)).is(Blocks.GRASS_BLOCK)) level.setBlock(pos, GRASS, FLAGS);
                for (int y = Y + 1; y <= CLEAR_TOP_Y; y++) {
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) level.setBlock(pos, AIR, FLAGS);
                }
            }
        }
    }

    private static void hub(ServerLevel level) {
        fillGround(level, -13, -41, 12, -29, HUB_FLOOR);
        // Path to the arena, and a lantern under the spawn point.
        fillGround(level, -2, -28, 1, ArenaLayout.MIN - 1, PATH);
        fillGround(level, -1, -37, 0, -36, MARK);
    }

    private static void yard(ServerLevel level) {
        fillGround(level, YARD_MIN_X, YARD_MIN_Z, YARD_MAX_X, YARD_MAX_Z, YARD_EDGE);
        fillGround(level, YARD_MIN_X + 1, YARD_MIN_Z + 1, YARD_MAX_X - 1, YARD_MAX_Z - 1, YARD_FLOOR);
        // A one-block curb keeps loose props in the yard; the gap is the way in from the hub.
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = YARD_MIN_X; x <= YARD_MAX_X; x++) {
            for (int z = YARD_MIN_Z; z <= YARD_MAX_Z; z++) {
                boolean edge = x == YARD_MIN_X || x == YARD_MAX_X || z == YARD_MIN_Z || z == YARD_MAX_Z;
                boolean gate = x == YARD_MAX_X && z >= -38 && z <= -35;
                if (edge && !gate) level.setBlock(pos.set(x, Y + 1, z), YARD_EDGE, FLAGS);
            }
        }
        // Path from the hub.
        fillGround(level, YARD_MAX_X + 1, -38, -14, -35, PATH);
        // Where loose props land.
        fillGround(level, PROP_DROP.getX() - 1, PROP_DROP.getZ() - 1, PROP_DROP.getX() + 1, PROP_DROP.getZ() + 1, MARK);
    }

    /**
     * @param first  ground position under the first button
     * @param along  direction the row runs in; chosen so the row reads left to right from where the player stands
     * @param facing direction the signs face, which is where the player stands
     * @param base   ground block under the buttons, one colour per console
     */
    private record Console(BlockPos first, Direction along, Direction facing, String category, BlockState base, ChatFormatting color,
            List<Button> buttons) {}

    /** A console button as placed in the world, for dev checks that press every button. */
    public record PlacedButton(String console, String id, String command, BlockPos commandBlock) {
        public BlockPos buttonPos() {
            return commandBlock.above(2);
        }
    }

    /** Every console and its buttons, in reading order. */
    private static List<Console> layout() {
        return List.of(
                // Straight ahead of the spawn, either side of the path to the arena.
                new Console(new BlockPos(10, Y, -31), Direction.WEST, Direction.NORTH, "enemies", Blocks.RED_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_RED, List.of(
                        buttonSub("token", "killclaude arena spawn token"),
                        buttonSub("tokens", "killclaude arena spawn token 5"),
                        button("cursor", "killclaude arena spawn cursor"),
                        button("spinner", "killclaude arena spawn spinner"),
                        buttonSub("wave1", "killclaude arena wave 1"),
                        buttonSub("wave2", "killclaude arena wave 2"),
                        buttonSub("wave3", "killclaude arena wave 3"),
                        buttonSub("wave4", "killclaude arena wave 4"),
                        buttonSub("clear", "killclaude arena clear"))),
                new Console(new BlockPos(-3, Y, -31), Direction.WEST, Direction.NORTH, "kits", Blocks.BLUE_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_BLUE, List.of(
                        buttonSub("duelist", "execute as @p run killclaude arena duelist"),
                        buttonSub("gunslinger", "execute as @p run killclaude arena gunslinger"),
                        buttonSub("engineer", "execute as @p run killclaude arena engineer"),
                        buttonSub("guns", "execute as @p run killclaude arena give guns"),
                        button("ammo", "execute as @p run killclaude arena give ammo"))),
                // To the left of the spawn (east).
                new Console(new BlockPos(6, Y, -38), Direction.SOUTH, Direction.WEST, "player", Blocks.GREEN_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_GREEN, List.of(
                        buttonSub("heal", "execute as @p run killclaude arena heal"),
                        buttonSub("fight", "gamemode adventure @p"),
                        buttonSub("build", "gamemode creative @p"),
                        buttonSub("rebuild", "killclaude playground rebuild"))),
                // To the right of the spawn (west), on the edge of the physics yard.
                new Console(new BlockPos(-14, Y, -32), Direction.NORTH, Direction.EAST, "physics", Blocks.PURPLE_CONCRETE.defaultBlockState(),
                        ChatFormatting.DARK_PURPLE, List.of(
                        button("crate", "killclaude playground prop crate"),
                        buttonSub("weight", "killclaude playground prop weight"),
                        buttonSub("big_crate", "killclaude playground prop big_crate"),
                        buttonSub("stack", "killclaude playground prop stack"),
                        buttonSub("beam", "killclaude playground prop beam"),
                        buttonSub("wall", "killclaude playground prop wall"),
                        buttonSub("seesaw", "killclaude playground prop seesaw"),
                        buttonSub("jenga", "execute positioned " + JENGA_SPOT.getX() + " " + JENGA_SPOT.getY() + " " + JENGA_SPOT.getZ()
                                + " run sable spawn jenga 6"),
                        buttonSub("kick", "killclaude playground kick"),
                        buttonSub("clear_bodies", "killclaude playground clear"))));
    }

    public static List<PlacedButton> placedButtons() {
        List<PlacedButton> out = new java.util.ArrayList<>();
        for (Console console : layout()) {
            for (int i = 0; i < console.buttons().size(); i++) {
                Button button = console.buttons().get(i);
                out.add(new PlacedButton(console.category(), button.id(), button.command(), console.first().relative(console.along(), i).below()));
            }
        }
        return out;
    }

    private static void consoles(ServerLevel level) {
        for (Console console : layout()) console(level, console);
    }

    /**
     * A row of floor buttons with a labelled sign behind each. The command block sits one block under
     * the ground block the button is on: a button strongly powers the block it is attached to, and a
     * command block next to a strongly powered one would fire too, so the command blocks must not
     * be the blocks the buttons stand on.
     */
    private static void console(ServerLevel level, Console console) {
        Direction facing = console.facing();
        Component title = Component.translatable("killclaude.playground.cat." + console.category()).withStyle(console.color(), ChatFormatting.BOLD);
        BlockState buttonState = Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        BlockState signState = Blocks.OAK_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, RotationSegment.convertToSegment(facing));
        for (int i = 0; i < console.buttons().size(); i++) {
            Button button = console.buttons().get(i);
            BlockPos ground = console.first().relative(console.along(), i);
            level.setBlock(ground.below(), Blocks.COMMAND_BLOCK.defaultBlockState(), FLAGS);
            if (level.getBlockEntity(ground.below()) instanceof CommandBlockEntity commandBlock) {
                commandBlock.getCommandBlock().setCommand(button.command());
                commandBlock.setChanged();
            }
            level.setBlock(ground, console.base(), FLAGS);
            level.setBlock(ground.above(), buttonState, FLAGS);

            BlockPos signPos = ground.above().relative(facing.getOpposite());
            level.setBlock(signPos, signState, FLAGS);
            if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
                String key = "killclaude.playground.btn." + button.id();
                SignText text = new SignText()
                        .setMessage(0, title)
                        .setMessage(1, Component.translatable(key));
                if (button.sub()) text = text.setMessage(2, Component.translatable(key + ".sub"));
                sign.setText(text, true);
                // Waxed: right-clicking a label must not open the sign editor.
                sign.setWaxed(true);
                sign.setChanged();
            }
        }
    }

    private static void fillGround(ServerLevel level, int x0, int z0, int x1, int z1, BlockState state) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) level.setBlock(pos.set(x, Y, z), state, FLAGS);
        }
    }
}
