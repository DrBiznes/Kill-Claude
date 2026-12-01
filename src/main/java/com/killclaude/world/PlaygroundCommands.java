package com.killclaude.world;

import com.killclaude.physics.PhysicsProps;
import com.killclaude.physics.SableBridge;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
        return Commands.literal("playground")
                .executes(PlaygroundCommands::enter)
                .then(Commands.literal("rebuild").executes(ctx -> rebuild(ctx.getSource())))
                .then(prop)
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
                props == PhysicsProps.SEESAW ? PlaygroundBuilder.SEESAW_SPOT : PlaygroundBuilder.WALL_SPOT);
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
        int removed = SableBridge.removeAll(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.clear", removed), true);
        return removed;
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
