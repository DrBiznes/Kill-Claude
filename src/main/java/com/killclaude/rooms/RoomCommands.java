package com.killclaude.rooms;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /killclaude room ...}: wiring for the playground's Rooms console; nobody is meant to type it.
 * <ul>
 * <li>{@code load <id> [layer]} stamps a baked room on the review pad and puts the player inside its {@code in} socket</li>
 * <li>{@code markers} shows or hides the loaded room's markers as floating labels</li>
 * <li>{@code reset} puts the loaded room and its physics bodies back as baked</li>
 * <li>{@code wave} spawns a test wave at the loaded room's spawn markers</li>
 * </ul>
 */
public final class RoomCommands {
    private RoomCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("killclaude")
                .then(Commands.literal("room")
                        .requires(RoomCommands::mayUse)
                        .then(Commands.literal("load")
                                .then(Commands.argument("id", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(RoomLibrary.ids(ctx.getSource().getServer()), builder))
                                        .executes(ctx -> load(ctx, null))
                                        .then(Commands.argument("layer", StringArgumentType.word())
                                                .executes(ctx -> load(ctx, StringArgumentType.getString(ctx, "layer"))))))
                        .then(Commands.literal("markers").executes(RoomCommands::markers))
                        .then(Commands.literal("reset").executes(RoomCommands::reset))
                        .then(Commands.literal("wave").executes(RoomCommands::wave))));
    }

    private static boolean mayUse(CommandSourceStack source) {
        if (source.hasPermission(2)) return true;
        return source.getEntity() instanceof ServerPlayer player && source.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    private static int load(CommandContext<CommandSourceStack> ctx, @Nullable String layer) {
        CommandSourceStack source = ctx.getSource();
        String id = ResourceLocationArgument.getId(ctx, "id").getPath();
        RoomReview.Loaded loaded;
        try {
            loaded = RoomReview.load(source.getLevel(), id, layer);
        } catch (RoomReview.Problem problem) {
            source.sendFailure(problem.message);
            return 0;
        }
        if (source.getEntity() instanceof ServerPlayer player) RoomReview.enter(player, loaded);
        source.sendSuccess(() -> Component.translatable("killclaude.room.loaded", id, loaded.layer(),
                loaded.skin().size().getX(), loaded.skin().size().getY(), loaded.skin().size().getZ()), true);
        return 1;
    }

    private static @Nullable RoomReview.Loaded loaded(CommandSourceStack source) {
        RoomReview.Loaded loaded = RoomReview.current();
        if (loaded == null) source.sendFailure(Component.translatable("killclaude.room.error.none_loaded"));
        return loaded;
    }

    private static int markers(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        RoomReview.Loaded loaded = loaded(source);
        if (loaded == null) return 0;
        int shown = RoomReview.toggleMarkers(source.getLevel(), loaded);
        source.sendSuccess(() -> shown > 0
                ? Component.translatable("killclaude.room.markers.shown", shown, loaded.room().id())
                : Component.translatable("killclaude.room.markers.hidden"), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        RoomReview.Loaded loaded = loaded(source);
        if (loaded == null) return 0;
        int bodies = RoomReview.reset(source.getLevel(), loaded);
        if (bodies < 0) {
            source.sendFailure(Component.translatable("killclaude.room.error.structure", loaded.skin().structure().toString()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("killclaude.room.reset", loaded.room().id(), bodies), true);
        return 1;
    }

    private static int wave(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        RoomReview.Loaded loaded = loaded(source);
        if (loaded == null) return 0;
        int spawned = RoomReview.wave(source.getLevel(), loaded);
        if (spawned == 0) {
            source.sendFailure(Component.translatable("killclaude.room.wave.none", loaded.room().id()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("killclaude.room.wave", spawned, loaded.room().id()), true);
        return spawned;
    }
}
