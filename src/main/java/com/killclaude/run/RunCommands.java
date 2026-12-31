package com.killclaude.run;

import com.killclaude.combat.Move;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.Levels;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

/** {@code /killclaude run}: the wiring behind the playground's Levels console. */
final class RunCommands {
    private RunCommands() {}

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> start = Commands.literal("start").executes(ctx -> start(ctx, null, null));
        for (String map : Levels.mainAreas()) {
            start.then(Commands.literal(map).executes(ctx -> start(ctx, map, null))
                    .then(Commands.argument("seed", LongArgumentType.longArg()).executes(ctx -> start(ctx, map, LongArgumentType.getLong(ctx, "seed")))));
        }
        LiteralArgumentBuilder<CommandSourceStack> trials = Commands.literal("trial");
        for (Run.Trial trial : Run.Trial.values()) {
            if (trial == Run.Trial.NONE) continue;
            LiteralArgumentBuilder<CommandSourceStack> on = Commands.literal(trial.name().toLowerCase(java.util.Locale.ROOT));
            for (String map : Levels.mainAreas()) on.then(Commands.literal(map).executes(ctx -> trial(ctx, map, trial)));
            trials.then(on);
        }
        LiteralArgumentBuilder<CommandSourceStack> sets = Commands.literal("set");
        for (StartingSet s : StartingSet.values()) {
            sets.then(Commands.literal(s.id()).executes(ctx -> {
                Loadouts.choose(ctx.getSource().getPlayerOrException(), s);
                ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.run.set", s.displayName()), true);
                return 1;
            }));
        }
        LiteralArgumentBuilder<CommandSourceStack> temperatures = Commands.literal("temperature");
        for (Temperature t : Temperature.values()) temperatures.then(Commands.literal(t.id()).executes(ctx -> temperature(ctx, t)));
        LiteralArgumentBuilder<CommandSourceStack> bosses = Commands.literal("boss");
        for (Wings.Wing wing : Wings.all()) {
            bosses.then(Commands.literal(wing.id()).executes(ctx -> start(ctx, mapWith(wing), null, wing.id())));
        }
        LiteralArgumentBuilder<CommandSourceStack> branches = Commands.literal("branch");
        for (Wings.Wing wing : Wings.all()) {
            branches.then(Commands.literal(wing.id()).executes(ctx -> start(ctx, mapWith(wing), null, Run.BRANCH + wing.id())));
        }
        // Branches the playground starts and no run draws, on a map that lends them a door.
        for (Wings.Guest guest : Wings.guests()) {
            if (guest.wing().made()) continue;
            bosses.then(Commands.literal(guest.wing().id()).executes(ctx -> start(ctx, guest.host(), null, guest.wing().id())));
            branches.then(Commands.literal(guest.wing().id()).executes(ctx -> start(ctx, guest.host(), null, Run.BRANCH + guest.wing().id())));
        }
        // Each has two of the freed bosses to help against The Tutorial; together, all of them.
        for (var lessons : Map.of("finale_a", "line_of_sight/containment", "finale_b", "moving_parts/load_test", "finale_c", "drop_tower/greenhouse", "finale_d", "firework_shed/containment").entrySet()) {
            bosses.then(Commands.literal(lessons.getKey()).executes(ctx -> start(ctx, "terraces", null, Run.FINALE + lessons.getValue())));
        }
        // The Sandbox's last: two of its branches done, before the bell.
        bosses.then(Commands.literal("finale_king").executes(ctx -> start(ctx, "sandbox", null, Run.FINALE + "hourglass/toy_boat/castle_king")));
        // Cold Storage's, in its own arena.
        bosses.then(Commands.literal("finale_thermostat").executes(ctx -> start(ctx, "cold_storage", null, Run.FINALE + "snow_globe/ice_hotel/thermostat")));
        // Any world's last boss, with two of its branches done.
        LiteralArgumentBuilder<CommandSourceStack> finals = Commands.literal("final");
        // As if this world's last boss were beaten: the way out of it, and into the next one.
        LiteralArgumentBuilder<CommandSourceStack> won = Commands.literal("won");
        for (Layer layer : Layers.ALL) {
            List<String> done = layer.branches().stream().map(Wings.Wing::id).toList();
            String two = String.join("/", done.subList(Math.max(0, done.size() - 2), done.size()));
            for (FinalBoss boss : layer.finals()) finals.then(Commands.literal(boss.id()).executes(ctx -> start(ctx, layer.maps().getFirst(), null, Run.FINALE + two + "/" + boss.id())));
            LiteralArgumentBuilder<CommandSourceStack> from = Commands.literal(layer.id());
            for (String next : Layers.after(layer.id())) from.then(Commands.literal(next).executes(ctx -> won(ctx, List.of(layer.id(), next))));
            won.then(from);
        }
        // A last boss whose world has no land yet, on a court of its own.
        LiteralArgumentBuilder<CommandSourceStack> courts = Commands.literal("court");
        for (Layer court : Layers.COURTS) {
            for (FinalBoss boss : court.finals()) courts.then(Commands.literal(boss.id()).executes(ctx -> start(ctx, court.id(), null, Run.FINALE + "trial_0/trial_1/" + boss.id())));
        }
        // A parked one, on the court kept with it.
        for (Layer parked : Layers.PARKED) {
            for (FinalBoss boss : parked.finals()) courts.then(Commands.literal(boss.id()).executes(ctx -> start(ctx, parked.id(), null, Run.FINALE + "trial_0/trial_1/" + boss.id())));
        }
        // From one stage of the parked ending to its end, as practice.
        LiteralArgumentBuilder<CommandSourceStack> ending = Commands.literal("ending");
        List<String> stages = List.of(com.killclaude.rooms.content.parked.ending.road.LongWay.ID, com.killclaude.rooms.content.parked.ending.boss.LastTown.LAYER.id());
        for (int i = 0; i < stages.size(); i++) {
            List<String> rest = stages.subList(i, stages.size());
            ending.then(Commands.literal(rest.getFirst()).executes(ctx -> route(ctx, rest, new Random().nextInt(1_000_000))));
        }
        event.getDispatcher().register(Commands.literal("killclaude").then(Commands.literal("run")
                .then(start)
                .then(trials)
                .then(sets)
                .then(temperatures)
                .then(bosses)
                .then(ending)
                .then(finals)
                .then(courts)
                .then(won)
                .then(Commands.literal("again").executes(RunCommands::again))
                .then(branches)
                .then(Commands.literal("moves").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    for (Move move : Move.values()) player.getInventory().placeItemBackInInventory(new ItemStack(ItemModule.item(Passive.of(move))));
                    return 1;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    if (RunManager.current() == null) {
                        ctx.getSource().sendFailure(Component.translatable("killclaude.run.none"));
                        return 0;
                    }
                    RunManager.leave();
                    return 1;
                }))
                .then(Commands.literal("continue").executes(ctx -> {
                    Component problem = RunManager.resume(ctx.getSource().getServer(), here(ctx.getSource()));
                    if (problem != null) ctx.getSource().sendFailure(problem);
                    return problem == null ? 1 : 0;
                }))
                .then(Commands.literal("quit").executes(ctx -> {
                    RunManager.quit();
                    ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.run.quit"), true);
                    return 1;
                }))));
    }

    private static int again(CommandContext<CommandSourceStack> ctx) {
        if (RunManager.lastRoute() != null) return route(ctx, RunManager.lastRoute(), RunManager.lastSeed());
        return start(ctx, RunManager.lastMap(), RunManager.lastSeed() < 0 ? null : RunManager.lastSeed(), RunManager.lastBoss());
    }

    private static int route(CommandContext<CommandSourceStack> ctx, List<String> layers, long seed) {
        CommandSourceStack source = ctx.getSource();
        Component problem = RunManager.startRoute(source.getServer(), here(source), layers, seed, null);
        if (problem != null) source.sendFailure(problem);
        return problem == null ? 1 : 0;
    }

    private static int won(CommandContext<CommandSourceStack> ctx, List<String> route) {
        CommandSourceStack source = ctx.getSource();
        Component problem = RunManager.startWon(source.getServer(), here(source), route, new Random().nextInt(1_000_000));
        if (problem != null) source.sendFailure(problem);
        return problem == null ? 1 : 0;
    }

    private static List<ServerPlayer> here(CommandSourceStack source) {
        return source.getLevel().players().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
    }

    /** For the next run. Behind the hub's chat buttons too, so only for whoever's game it is. */
    private static int temperature(CommandContext<CommandSourceStack> ctx, Temperature temperature) {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        ServerPlayer player = source.getPlayer();
        if (player != null && !server.isDedicatedServer() && !server.isSingleplayerOwner(player.getGameProfile())) {
            source.sendFailure(Component.translatable("killclaude.temperature.host"));
            return 0;
        }
        Temperature.choose(server, temperature);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(temperature.line());
            p.sendSystemMessage(temperature.describe());
        }
        if (RunManager.current() != null) source.sendSuccess(() -> Component.translatable("killclaude.temperature.next"), false);
        return 1;
    }

    private static int trial(CommandContext<CommandSourceStack> ctx, String map, Run.Trial trial) {
        CommandSourceStack source = ctx.getSource();
        List<ServerPlayer> players = here(source);
        Component problem = RunManager.startTrial(source.getServer(), players, map, null, trial);
        if (problem != null) source.sendFailure(problem);
        return problem == null ? 1 : 0;
    }

    /** The first map that has this branch. */
    private static String mapWith(Wings.Wing wing) {
        Layer layer = Layers.ALL.stream().filter(l -> l.branches().contains(wing)).findFirst().orElseThrow();
        return layer.maps().stream().filter(map -> !wing.building() || layer.buildings(map).contains(wing.id())).findFirst().orElseThrow();
    }

    private static int start(CommandContext<CommandSourceStack> ctx, @Nullable String map, @Nullable Long seed) {
        return start(ctx, map, seed, null);
    }

    private static int start(CommandContext<CommandSourceStack> ctx, @Nullable String map, @Nullable Long seed, @Nullable String boss) {
        CommandSourceStack source = ctx.getSource();
        List<ServerPlayer> players = here(source);
        Component problem = RunManager.start(source.getServer(), players, map, seed, null, boss);
        if (problem != null) {
            source.sendFailure(problem);
            return 0;
        }
        return 1;
    }
}
