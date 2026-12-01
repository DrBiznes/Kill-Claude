package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.physics.PhysicsProps;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PlatformProps;
import com.killclaude.physics.SableBridge;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /killclaude playground}: what the playground's command blocks run for things that are not
 * already an arena command. Nobody is meant to type these; they are the wiring behind the buttons.
 */
final class PlaygroundCommands {
    private PlaygroundCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> branch() {
        LiteralArgumentBuilder<CommandSourceStack> prop = Commands.literal("prop");
        for (PhysicsProps props : PhysicsProps.values()) {
            prop.then(Commands.literal(props.id()).executes(ctx -> prop(ctx, props)));
        }
        LiteralArgumentBuilder<CommandSourceStack> platform = Commands.literal("platform");
        for (PlatformProps props : PlatformProps.values()) {
            platform.then(Commands.literal(props.id()).executes(ctx -> platform(ctx, props)));
        }
        platform.then(Commands.literal("cargo").executes(PlaygroundCommands::cargo))
                .then(Commands.literal("tokens").executes(PlaygroundCommands::tokens))
                .then(Commands.literal("float").executes(PlaygroundCommands::floatTest))
                .then(Commands.literal("stop").executes(PlaygroundCommands::stopPlatforms));
        return Commands.literal("playground")
                .executes(PlaygroundCommands::enter)
                .then(Commands.literal("rebuild").executes(ctx -> rebuild(ctx.getSource())))
                .then(prop)
                .then(platform)
                .then(Commands.literal("kick").executes(PlaygroundCommands::kick))
                .then(Commands.literal("clear").executes(PlaygroundCommands::clear))
                .then(Commands.literal("bodies").executes(PlaygroundCommands::bodies));
    }

    /** Goes to the hub spawn. From another dimension only in playground dev mode, so a survival inventory can't wander in. */
    private static int enter(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!Playground.DEV_MODE && !Playground.isPlayground(player.level())) {
            source.sendFailure(Component.translatable("killclaude.playground.error.not_dev"));
            return 0;
        }
        if (!Playground.enter(player)) {
            source.sendFailure(Component.translatable("killclaude.playground.error.no_dimension"));
            return 0;
        }
        return 1;
    }

    static int rebuild(CommandSourceStack source) {
        ServerLevel level = playground(source);
        if (level == null) return 0;
        PlaygroundBuilder.rebuild(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.rebuild"), true);
        return 1;
    }

    private static int prop(CommandContext<CommandSourceStack> ctx, PhysicsProps props) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        int made = props.spawn(level, PlaygroundBuilder.PROP_DROP,
                props == PhysicsProps.SEESAW ? PlaygroundBuilder.SEESAW_SPOT : PlaygroundBuilder.WALL_SPOT, PlaygroundBuilder.OWNER_PROPS);
        if (made == 0) {
            source.sendFailure(Component.translatable("killclaude.playground.error.prop_failed", props.id()));
            return 0;
        }
        int total = SableBridge.count(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.prop", props.id(), made, total), true);
        return made;
    }

    /** Throws every body up with a little spin: the quickest way to see impulses, tumbling and landing. */
    private static int kick(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        int kicked = SableBridge.addVelocityToAll(level, new Vec3(0, 9, 0), new Vec3(1.5, 0, 1.0));
        source.sendSuccess(() -> Component.translatable("killclaude.playground.kick", kicked), true);
        return kicked;
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        // Ours first, so platforms stop being driven; then strays such as Sable's own jenga.
        int removed = PhysicsRegistry.remove(level, PlaygroundBuilder.OWNER) + SableBridge.removeAll(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.clear", removed), true);
        return removed;
    }

    private static String owner(PlatformProps props) {
        return PlaygroundBuilder.OWNER_PLATFORMS + "/" + props.id();
    }

    private static BlockPos spot(PlatformProps props) {
        return switch (props) {
            case SHUTTLE -> PlaygroundBuilder.SHUTTLE_MIN;
            case LIFT -> PlaygroundBuilder.LIFT_MIN;
            case TURNTABLE -> PlaygroundBuilder.TURNTABLE_MIN;
        };
    }

    /** Starts a platform from the beginning of its path; pressing again restarts it. */
    private static int platform(CommandContext<CommandSourceStack> ctx, PlatformProps props) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        if (props.spawn(level, spot(props), owner(props)) == null) {
            source.sendFailure(Component.translatable("killclaude.playground.error.prop_failed", props.id()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("killclaude.playground.platform", props.id()), true);
        return 1;
    }

    /** The shuttle's deck, started first if it is not running. */
    private static @Nullable UUID shuttle(ServerLevel level) {
        List<UUID> running = PhysicsRegistry.bodies(level, owner(PlatformProps.SHUTTLE));
        if (!running.isEmpty()) return running.get(0);
        return PlatformProps.SHUTTLE.spawn(level, spot(PlatformProps.SHUTTLE), owner(PlatformProps.SHUTTLE));
    }

    /** Loose crates on the shuttle: do they ride, and what do they do to the deck? */
    private static int cargo(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        UUID deck = level == null ? null : shuttle(level);
        if (deck == null) return 0;
        int made = PlatformProps.cargo(level, deck, PlaygroundBuilder.OWNER_PLATFORMS + "/cargo", 3);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.platform.cargo", made), true);
        return made;
    }

    /** Tokens on the shuttle: a fight on moving ground. */
    private static int tokens(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        UUID deck = level == null ? null : shuttle(level);
        if (deck == null) return 0;
        int spawned = 0;
        for (var spot : PlatformProps.riderSpots(level, deck, 3)) {
            if (ArenaSpawner.spawnAt(level, KcIds.TOKEN, spot)) spawned++;
        }
        int count = spawned;
        source.sendSuccess(() -> Component.translatable("killclaude.playground.platform.tokens", count), true);
        return spawned;
    }

    /** A wooden crate and an iron block dropped into the water tank. */
    private static int floatTest(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        String owner = PlaygroundBuilder.OWNER_PLATFORMS + "/float";
        PhysicsRegistry.remove(level, owner);
        BlockPos above = PlaygroundBuilder.TANK_MIN.above(PlaygroundBuilder.TANK_DEPTH + 2);
        int made = 0;
        BlockPos crate = above.offset(1, 0, 1);
        level.setBlock(crate, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (PhysicsRegistry.track(level, owner, SableBridge.assemble(level, crate, crate, crate, "kc_float_crate")) != null) made++;
        BlockPos iron = above.offset(3, 0, 3);
        level.setBlock(iron, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (PhysicsRegistry.track(level, owner, SableBridge.assemble(level, iron, iron, iron, "kc_float_iron")) != null) made++;
        int count = made;
        source.sendSuccess(() -> Component.translatable("killclaude.playground.platform.float", count), true);
        return made;
    }

    /** Removes the platforms and everything the platform buttons dropped; the docks stay. */
    private static int stopPlatforms(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        int removed = PhysicsRegistry.remove(level, PlaygroundBuilder.OWNER_PLATFORMS);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.platform.stop", removed), true);
        // Success even with nothing to remove: the button did what it says.
        return Math.max(removed, 1);
    }

    /** Dev readout: every physics body with its position and speed. */
    private static int bodies(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        var lines = SableBridge.describe(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.bodies", lines.size()), false);
        for (String line : lines) source.sendSuccess(() -> Component.literal(line), false);
        return lines.size();
    }

    /** The playground level, if that is where the command runs. */
    private static @Nullable ServerLevel playground(CommandSourceStack source) {
        if (Playground.isPlayground(source.getLevel())) return source.getLevel();
        source.sendFailure(Component.translatable("killclaude.playground.error.not_inside"));
        return null;
    }
}
