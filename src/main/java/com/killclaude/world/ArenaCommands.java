package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.run.classes.StartingClass;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.world.item.ItemStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The {@code /killclaude} root and its {@code arena} branch. Other modules may register their own
 * {@code literal("killclaude")} children; Brigadier merges nodes with the same name.
 */
final class ArenaCommands {
    private ArenaCommands() {}

    private static final int MAX_SPAWN_COUNT = 32;

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> arena = Commands.literal("arena")
                .executes(ctx -> enter(ctx, List.of(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("enter")
                        .executes(ctx -> enter(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> enter(ctx, EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("leave")
                        .executes(ctx -> leave(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> leave(ctx, EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("spawn")
                        .then(spawnLiteral("token", KcIds.TOKEN))
                        .then(spawnLiteral("cursor", KcIds.CURSOR))
                        .then(spawnLiteral("spinner", KcIds.SPINNER)))
                .then(Commands.literal("wave")
                        .executes(ctx -> wave(ctx, ArenaSpawner.nextWave()))
                        .then(Commands.argument("n", IntegerArgumentType.integer(1, ArenaSpawner.WAVE_COUNT))
                                .executes(ctx -> wave(ctx, IntegerArgumentType.getInteger(ctx, "n")))))
                .then(Commands.literal("clear").executes(ArenaCommands::clear))
                .then(Commands.literal("heal")
                        .executes(ctx -> heal(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> heal(ctx, EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("rebuild").executes(ArenaCommands::rebuild))
                .then(giveBranch(event.getBuildContext()));
        // In the playground these same commands act on the playground: its consoles run them from command blocks.
        for (StartingClass cls : StartingClass.values()) {
            arena.then(Commands.literal(cls.id())
                    .executes(ctx -> enterAsClass(ctx, cls, List.of(ctx.getSource().getPlayerOrException())))
                    .then(Commands.argument("targets", EntityArgument.players())
                            .executes(ctx -> enterAsClass(ctx, cls, EntityArgument.getPlayers(ctx, "targets")))));
        }

        event.getDispatcher().register(Commands.literal("killclaude")
                .requires(ArenaCommands::mayUse)
                .then(arena)
                .then(PlaygroundCommands.branch()));
    }

    /**
     * Operators, plus the owner of a singleplayer world even with cheats off: the arena is a playtest
     * tool and must be reachable from an ordinary survival world.
     */
    static boolean mayUse(CommandSourceStack source) {
        if (source.hasPermission(2)) return true;
        return source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                && source.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    /**
     * {@code give guns|ammo [count]|modifiers|item <item> [count]}: test loadouts for players already in
     * the arena. Stand-in for chests and shops (M3).
     */
    private static LiteralArgumentBuilder<CommandSourceStack> giveBranch(CommandBuildContext build) {
        return Commands.literal("give")
                .then(Commands.literal("guns").executes(ctx -> give(ctx, "guns", withAmmo(GunKit.artificeArsenal()))))
                .then(Commands.literal("ammo")
                        .executes(ctx -> give(ctx, "ammo", GunKit.bullets(GunTuning.ARENA_BULLETS)))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64 * 36))
                                .executes(ctx -> give(ctx, "ammo", GunKit.bullets(IntegerArgumentType.getInteger(ctx, "count"))))))
                .then(Commands.literal("modifiers").executes(ctx -> give(ctx, "modifiers", GunKit.allArtificeModifiers())))
                .then(Commands.literal("item")
                        .then(Commands.argument("item", ItemArgument.item(build))
                                .executes(ctx -> give(ctx, "item", List.of(ItemArgument.getItem(ctx, "item").createItemStack(1, false))))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> give(ctx, "item", List.of(ItemArgument.getItem(ctx, "item")
                                                .createItemStack(IntegerArgumentType.getInteger(ctx, "count"), false)))))));
    }

    private static List<ItemStack> withAmmo(List<ItemStack> guns) {
        List<ItemStack> out = new ArrayList<>(guns);
        out.addAll(GunKit.bullets(GunTuning.ARENA_BULLETS));
        return out;
    }

    private static int give(CommandContext<CommandSourceStack> ctx, String what, List<ItemStack> items) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!ArenaLayout.isArena(player.level()) && !Playground.isPlayground(player.level())) {
            source.sendFailure(Component.translatable("killclaude.arena.error.not_inside", player.getDisplayName()));
            return 0;
        }
        if (items.isEmpty()) {
            source.sendFailure(Component.translatable("killclaude.arena.error.give_empty", what));
            return 0;
        }
        int given = ArenaSession.give(player, items);
        source.sendSuccess(() -> Component.translatable("killclaude.arena.give", given), false);
        return given;
    }

    /** Enters the arena with the class's starting items, or swaps to them if already inside. */
    private static int enterAsClass(CommandContext<CommandSourceStack> ctx, StartingClass cls, Collection<ServerPlayer> targets) {
        CommandSourceStack source = ctx.getSource();
        if (!cls.available()) {
            source.sendFailure(Component.translatable("killclaude.arena.error.class_not_built", cls.displayName()));
            return 0;
        }
        int done = 0;
        for (ServerPlayer player : targets) {
            Component name = player.getDisplayName();
            var kit = cls.startingItems(player.getRandom());
            boolean inPlayground = Playground.isPlayground(player.level());
            if (inPlayground || (ArenaLayout.isArena(player.level()) && ArenaSession.hasStash(player))) {
                ArenaSession.rekit(player, kit);
                done++;
                source.sendSuccess(() -> Component.translatable("killclaude.arena.class", name, cls.displayName()), true);
                continue;
            }
            switch (ArenaSession.enter(player, kit)) {
                case ENTERED -> {
                    done++;
                    source.sendSuccess(() -> Component.translatable("killclaude.arena.enter", name), true);
                    source.sendSuccess(() -> Component.translatable("killclaude.arena.class", name, cls.displayName()), true);
                }
                case ALREADY_INSIDE -> source.sendFailure(Component.translatable("killclaude.arena.error.already_inside", name));
                case NO_DIMENSION -> source.sendFailure(Component.translatable("killclaude.arena.error.no_dimension"));
                case FAILED -> source.sendFailure(Component.translatable("killclaude.arena.error.enter_failed", name));
            }
        }
        return done;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> spawnLiteral(String name, ResourceLocation typeId) {
        return Commands.literal(name)
                .executes(ctx -> spawn(ctx, typeId, 1))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_SPAWN_COUNT))
                        .executes(ctx -> spawn(ctx, typeId, IntegerArgumentType.getInteger(ctx, "count"))));
    }

    private static int enter(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        CommandSourceStack source = ctx.getSource();
        int entered = 0;
        for (ServerPlayer player : targets) {
            Component name = player.getDisplayName();
            switch (ArenaSession.enter(player)) {
                case ENTERED -> {
                    entered++;
                    source.sendSuccess(() -> Component.translatable("killclaude.arena.enter", name), true);
                    if (!BuiltInRegistries.ITEM.containsKey(KcIds.BLADE) || !BuiltInRegistries.ITEM.containsKey(KcIds.REPEATER)) {
                        source.sendFailure(Component.translatable("killclaude.arena.warn.no_kit"));
                    }
                }
                case ALREADY_INSIDE -> source.sendFailure(Component.translatable("killclaude.arena.error.already_inside", name));
                case NO_DIMENSION -> source.sendFailure(Component.translatable("killclaude.arena.error.no_dimension"));
                case FAILED -> source.sendFailure(Component.translatable("killclaude.arena.error.enter_failed", name));
            }
        }
        return entered;
    }

    private static int leave(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        CommandSourceStack source = ctx.getSource();
        int left = 0;
        for (ServerPlayer player : targets) {
            Component name = player.getDisplayName();
            switch (ArenaSession.leave(player)) {
                case LEFT -> {
                    left++;
                    source.sendSuccess(() -> Component.translatable("killclaude.arena.leave", name), true);
                }
                case NOT_INSIDE -> source.sendFailure(Component.translatable("killclaude.arena.error.not_inside", name));
                case FAILED -> source.sendFailure(Component.translatable("killclaude.arena.error.leave_failed", name));
            }
        }
        return left;
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx, ResourceLocation typeId, int count) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel arena = occupiedArena(source);
        if (arena == null) return 0;
        ArenaSpawner.Result result = ArenaSpawner.spawn(arena, List.of(new ArenaSpawner.Group(typeId, count)));
        if (reportMissing(source, result)) return 0;
        source.sendSuccess(() -> Component.translatable("killclaude.arena.spawn", result.spawned(),
                Component.translatable("entity." + typeId.getNamespace() + "." + typeId.getPath())), true);
        return result.spawned();
    }

    private static int wave(CommandContext<CommandSourceStack> ctx, int n) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel arena = occupiedArena(source);
        if (arena == null) return 0;
        ArenaSpawner.Result result = ArenaSpawner.spawn(arena, ArenaSpawner.wave(n));
        if (reportMissing(source, result)) return 0;
        ArenaSpawner.markWave(n);
        source.sendSuccess(() -> Component.translatable("killclaude.arena.wave", n, result.spawned()), true);
        return result.spawned();
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel arena = Playground.isPlayground(source.getLevel()) ? source.getLevel() : source.getServer().getLevel(KcIds.ARENA);
        if (arena == null) {
            source.sendFailure(Component.translatable("killclaude.arena.error.no_dimension"));
            return 0;
        }
        int removed = ArenaSpawner.clear(arena);
        source.sendSuccess(() -> Component.translatable("killclaude.arena.clear", removed), true);
        return removed;
    }

    private static int heal(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        CommandSourceStack source = ctx.getSource();
        int healed = 0;
        for (ServerPlayer player : targets) {
            try {
                Combat.api().heal(player, player.getMaxHealth());
                // Hunger is live in combat zones and the arena kit has no food, so heal also feeds.
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(5.0f);
            } catch (IllegalStateException e) {
                source.sendFailure(Component.translatable("killclaude.arena.error.no_combat"));
                return healed;
            }
            healed++;
            Component name = player.getDisplayName();
            source.sendSuccess(() -> Component.translatable("killclaude.arena.heal", name), true);
        }
        return healed;
    }

    private static int rebuild(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (Playground.isPlayground(source.getLevel())) return PlaygroundCommands.rebuild(source);
        ServerLevel arena = source.getServer().getLevel(KcIds.ARENA);
        if (arena == null) {
            source.sendFailure(Component.translatable("killclaude.arena.error.no_dimension"));
            return 0;
        }
        ArenaBuilder.rebuild(arena);
        source.sendSuccess(() -> Component.translatable("killclaude.arena.rebuild"), true);
        return 1;
    }

    /** The arena level if it exists and someone is in it (so its chunks are loaded and ticking). */
    private static @Nullable ServerLevel occupiedArena(CommandSourceStack source) {
        if (Playground.isPlayground(source.getLevel())) {
            PlaygroundBuilder.ensureBuilt(source.getLevel());
            return source.getLevel();
        }
        ServerLevel arena = source.getServer().getLevel(KcIds.ARENA);
        if (arena == null) {
            source.sendFailure(Component.translatable("killclaude.arena.error.no_dimension"));
            return null;
        }
        if (arena.players().isEmpty()) {
            source.sendFailure(Component.translatable("killclaude.arena.error.empty"));
            return null;
        }
        ArenaBuilder.ensureBuilt(arena);
        return arena;
    }

    private static boolean reportMissing(CommandSourceStack source, ArenaSpawner.Result result) {
        if (result.missing() == null) return false;
        source.sendFailure(Component.translatable("killclaude.arena.error.not_registered", result.missing().toString()));
        return true;
    }
}
