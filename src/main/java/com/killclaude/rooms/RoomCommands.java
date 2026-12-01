package com.killclaude.rooms;

import com.killclaude.world.Playground;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Optional;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /killclaude room load <id> [layer]}: stamps a baked room on the playground's review pad,
 * replacing the last one, and puts the player inside its {@code in} socket. Wiring for the
 * playground's Rooms console; nobody is meant to type it.
 */
public final class RoomCommands {
    private RoomCommands() {}

    /** The room's south edge sits on this line, north of the playground's moves course, centred on x = 0. */
    private static final int REVIEW_SOUTH_Z = -62;
    private static final String DATA_NAME = "killclaude_room_review";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("killclaude")
                .then(Commands.literal("room")
                        .requires(RoomCommands::mayUse)
                        .then(Commands.literal("load")
                                .then(Commands.argument("id", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(RoomLibrary.ids(ctx.getSource().getServer()), builder))
                                        .executes(ctx -> load(ctx, null))
                                        .then(Commands.argument("layer", StringArgumentType.word())
                                                .executes(ctx -> load(ctx, StringArgumentType.getString(ctx, "layer"))))))));
    }

    private static boolean mayUse(CommandSourceStack source) {
        if (source.hasPermission(2)) return true;
        return source.getEntity() instanceof ServerPlayer player && source.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    private static int load(CommandContext<CommandSourceStack> ctx, @Nullable String layer) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        if (!Playground.isPlayground(level)) {
            source.sendFailure(Component.translatable("killclaude.playground.error.not_inside"));
            return 0;
        }
        String id = ResourceLocationArgument.getId(ctx, "id").getPath();
        Optional<RoomLibrary.Room> found = RoomLibrary.load(source.getServer(), id);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable("killclaude.room.error.unknown", id));
            return 0;
        }
        RoomLibrary.Room room = found.get();
        String skinId = layer != null ? layer : room.skins().keySet().stream().findFirst().orElse("");
        RoomLibrary.Skin skin = room.skins().get(skinId);
        if (skin == null) {
            source.sendFailure(Component.translatable("killclaude.room.error.layer", id, skinId, String.join(", ", room.skins().keySet())));
            return 0;
        }

        // Local y = 0 is where feet go; the playground's ground block is one below that.
        BlockPos origin = new BlockPos(-(skin.origin().getX() + skin.size().getX() / 2), Playground.GROUND_Y + 1,
                REVIEW_SOUTH_Z - (skin.origin().getZ() + skin.size().getZ() - 1));
        ReviewState state = level.getDataStorage().computeIfAbsent(ReviewState.FACTORY, DATA_NAME);
        if (state.box != null) restoreGround(level, state.box);
        RoomStamper.Placed placed = RoomStamper.stamp(level, skin, origin);
        if (placed == null) {
            state.box = null;
            state.setDirty();
            source.sendFailure(Component.translatable("killclaude.room.error.structure", skin.structure().toString()));
            return 0;
        }
        state.box = placed.box();
        state.setDirty();

        if (source.getEntity() instanceof ServerPlayer player) {
            RoomLibrary.Socket entry = room.sockets().getOrDefault("in", room.sockets().values().stream().findFirst().orElse(null));
            Vec3 at;
            float yaw = 0;
            if (entry != null) {
                // From the socket's mouth through the wall, to two blocks inside the room.
                Direction in = entry.facing().getOpposite();
                at = Vec3.atBottomCenterOf(placed.toWorld(entry.pos()).relative(in, 5));
                yaw = in.toYRot();
            } else {
                at = Vec3.atBottomCenterOf(placed.box().getCenter());
            }
            player.teleportTo(level, at.x, at.y, at.z, Set.of(), yaw, 0f);
            player.fallDistance = 0;
        }
        source.sendSuccess(() -> Component.translatable("killclaude.room.loaded", id, skinId,
                skin.size().getX(), skin.size().getY(), skin.size().getZ()), true);
        return 1;
    }

    /** Puts the flat world back where the last room stood. */
    private static void restoreGround(ServerLevel level, BoundingBox box) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    BlockState want = y > Playground.GROUND_Y ? air
                            : y == Playground.GROUND_Y ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : y == Playground.GROUND_Y - 1 ? Blocks.DIRT.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    if (level.getBlockState(pos.set(x, y, z)) != want) level.setBlock(pos, want, FLAGS);
                }
            }
        }
    }

    /** Where the last reviewed room stands, so the next load can clear it. */
    static final class ReviewState extends SavedData {
        static final SavedData.Factory<ReviewState> FACTORY = new SavedData.Factory<>(ReviewState::new, ReviewState::load);

        @Nullable BoundingBox box;

        static ReviewState load(CompoundTag tag, HolderLookup.Provider registries) {
            ReviewState state = new ReviewState();
            int[] box = tag.getIntArray("box");
            if (box.length == 6) state.box = new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]);
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (box != null) tag.putIntArray("box", new int[] {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            return tag;
        }
    }
}
