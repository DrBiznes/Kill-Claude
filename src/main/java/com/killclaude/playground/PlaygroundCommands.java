package com.killclaude.playground;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import com.killclaude.items.Passive;
import com.killclaude.items.ItemModule;
import com.killclaude.KcIds;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.run.Locator;
import com.killclaude.physics.PhysicsProps;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.PlatformProps;
import com.killclaude.physics.SableBridge;
import com.killclaude.world.ArenaSpawner;
import com.killclaude.playground.menu.PlaygroundMenu;
import com.killclaude.world.Playground;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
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
public final class PlaygroundCommands {
    private PlaygroundCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> branch() {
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
                .then(Commands.literal("press").then(Commands.argument("station", StringArgumentType.word())
                        .then(Commands.argument("button", StringArgumentType.word()).executes(PlaygroundCommands::press))))
                .then(prop)
                .then(platform)
                .then(Commands.literal("kick").executes(PlaygroundCommands::kick))
                .then(Commands.literal("tool").executes(PlaygroundCommands::tool))
                .then(Commands.literal("targets").executes(PlaygroundCommands::targets))
                .then(Commands.literal("clear").executes(PlaygroundCommands::clear))
                .then(Commands.literal("bodies").executes(PlaygroundCommands::bodies))
                .then(moves())
                .then(PlaygroundItems.branch())
                .then(locator());
    }

    /** The same as pressing the button in the menu. */
    private static int press(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        String key = StringArgumentType.getString(ctx, "station") + "/" + StringArgumentType.getString(ctx, "button");
        if (PlaygroundMenu.find(key) == null) {
            ctx.getSource().sendFailure(Component.translatable("killclaude.playground.error.no_button", key));
            return 0;
        }
        return PlaygroundMenu.run(player, key).success() ? 1 : 0;
    }

    // ---- Moves console: the items that give a move, and lending one -------

    private static LiteralArgumentBuilder<CommandSourceStack> moves() {
        LiteralArgumentBuilder<CommandSourceStack> moves = Commands.literal("moves");
        for (Move move : Move.values()) moves.then(Commands.literal(move.id()).executes(ctx -> cycle(ctx, Passive.of(move))));
        return moves
                .then(Commands.literal("all").executes(ctx -> allMoves(ctx, true)))
                .then(Commands.literal("none").executes(ctx -> allMoves(ctx, false)))
                .then(Commands.literal("air_jump").executes(PlaygroundCommands::cycleAirJumps))
                .then(Commands.literal("tail_call").executes(ctx -> cycle(ctx, Passive.TAIL_CALL)))
                .then(Commands.literal("lend").executes(PlaygroundCommands::toggleLent))
                .then(Commands.literal("course").executes(PlaygroundCommands::jumpCourse));
    }

    /** Copies carried: none, one, three, then none again. */
    private static int cycle(CommandContext<CommandSourceStack> ctx, Passive passive) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        Playground.fight(player);
        int had = player.getInventory().countItem(ItemModule.item(passive)), now = had == 0 ? 1 : had < 3 ? 3 : 0;
        carry(player, passive, now);
        ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.moves.copies", ItemModule.item(passive).getDescription(), now), true);
        return 1;
    }

    /** Exactly this many copies. Public for the self-test. */
    public static void carry(ServerPlayer player, Passive passive, int count) {
        Item item = ItemModule.item(passive);
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), -1, player.inventoryMenu.getCraftSlots());
        if (count > 0) player.getInventory().add(new ItemStack(item, count));
        player.inventoryMenu.broadcastChanges();
    }

    /** All three moves as a branch would lend them, or back again. */
    private static int toggleLent(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        Playground.fight(player);
        boolean had = MoveServer.isLent(player, Move.LEAP);
        MoveServer.lend(player, had ? Set.of() : EnumSet.allOf(Move.class));
        return 1;
    }

    /** To the start of the jump course. */
    private static int jumpCourse(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        BlockPos at = Yards.JUMP_START;
        Playground.fight(player);
        player.teleportTo(player.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 10);
        ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.moves.course"), true);
        return 1;
    }

    static @Nullable ServerPlayer playgroundPlayer(CommandSourceStack source) {
        if (playground(source) == null) return null;
        ServerPlayer player = source.getPlayer();
        if (player == null) source.sendFailure(Component.translatable("killclaude.playground.error.no_player"));
        return player;
    }

    private static int allMoves(CommandContext<CommandSourceStack> ctx, boolean on) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        for (Move move : Move.values()) carry(player, Passive.of(move), on ? 1 : 0);
        if (!on) {
            MoveServer.lend(player, Set.of());
            MoveServer.setExtraAirJumps(player, 0);
            carry(player, Passive.TAIL_CALL, 0);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable(on ? "killclaude.playground.moves.all" : "killclaude.playground.moves.none"), true);
        return 1;
    }

    /** Air jumps 1, 2, 3, then back to 1. */
    private static int cycleAirJumps(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        int extra = (MoveServer.extraAirJumps(player) + 1) % 3;
        MoveServer.setExtraAirJumps(player, extra);
        ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.moves.air_jumps", 1 + extra), true);
        return 1;
    }

    // ---- Locator console: test marks for the locator bar -------------------------------------

    private static LiteralArgumentBuilder<CommandSourceStack> locator() {
        return Commands.literal("locator")
                .then(Commands.literal("teammates").executes(ctx -> {
                    ServerLevel level = playground(ctx.getSource());
                    if (level == null) return 0;
                    int n = PlaygroundMarkers.teammates(level);
                    ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.locator.teammates", n), true);
                    return n;
                }))
                .then(Commands.literal("downed").executes(ctx -> {
                    if (playground(ctx.getSource()) == null) return 0;
                    Boolean downed = PlaygroundMarkers.toggleDowned();
                    if (downed == null) {
                        ctx.getSource().sendFailure(Component.translatable("killclaude.playground.locator.no_teammate"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable(downed
                            ? "killclaude.playground.locator.downed" : "killclaude.playground.locator.up"), true);
                    return 1;
                }))
                .then(objective("guardian", Locator.Kind.GUARDIAN, PlaygroundMarkers.GUARDIAN_SPOT))
                .then(objective("chest", Locator.Kind.CHEST, PlaygroundMarkers.CHEST_SPOT))
                .then(objective("exit", Locator.Kind.EXIT, PlaygroundMarkers.EXIT_SPOT))
                .then(icons("shops", List.of(Locator.Kind.SHOP, Locator.Kind.FOOD_SHOP, Locator.Kind.LOCAL_SHOP, Locator.Kind.GROVE),
                        List.of("killclaude.goal.shop", "killclaude.goal.food_shop", "killclaude.goal.local_shop", "killclaude.goal.grove")))
                .then(icons("shrines", List.of(Locator.Kind.CHANCE_SHRINE, Locator.Kind.COPY_PRESS, Locator.Kind.COMBAT_SHRINE, Locator.Kind.MOUNTAIN_SHRINE),
                        List.of("killclaude.loot.chance", "killclaude.goal.copy_press", "killclaude.loot.combat", "killclaude.loot.mountain")))
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerLevel level = playground(ctx.getSource());
                    if (level == null) return 0;
                    int n = PlaygroundMarkers.clear(level);
                    ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.locator.clear", n), true);
                    return Math.max(n, 1);
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> objective(String name, Locator.Kind kind, BlockPos at) {
        return Commands.literal(name).executes(ctx -> {
            ServerLevel level = playground(ctx.getSource());
            if (level == null) return 0;
            PlaygroundMarkers.objective(level, name, kind, at);
            ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.locator.objective",
                    Component.translatable("killclaude.playground.btn.loc_" + name), at.getX(), at.getY(), at.getZ()), true);
            return 1;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> icons(String name, List<Locator.Kind> kinds, List<String> names) {
        return Commands.literal(name).executes(ctx -> {
            ServerLevel level = playground(ctx.getSource());
            if (level == null) return 0;
            PlaygroundMarkers.icons(level, ctx.getSource().getPosition(), ctx.getSource().getRotation().y, kinds, names);
            return 1;
        });
    }

    /** Goes to the hub spawn. From another dimension only in the playground's own save, so nobody wanders in from the game. */
    private static int enter(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!Playground.owns(player.server) && !Playground.isPlayground(player.level())) {
            source.sendFailure(Component.translatable("killclaude.playground.error.not_dev"));
            return 0;
        }
        if (!Playground.enter(player)) {
            source.sendFailure(Component.translatable("killclaude.playground.error.no_dimension"));
            return 0;
        }
        return 1;
    }

    public static int rebuild(CommandSourceStack source) {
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
        int made = props.spawn(level, Yards.PROP_DROP,
                props == PhysicsProps.SEESAW ? Yards.SEESAW_SPOT : Yards.WALL_SPOT, PlaygroundBuilder.OWNER_PROPS);
        if (made == 0) {
            source.sendFailure(Component.translatable("killclaude.playground.error.prop_failed", props.id()));
            return 0;
        }
        int total = SableBridge.count(level);
        source.sendSuccess(() -> Component.translatable("killclaude.playground.prop", props.id(), made, total), true);
        return made;
    }

    /** Puts Tool Use in the player's hand (their held item moves to the inventory). */
    private static int tool(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playgroundPlayer(ctx.getSource());
        if (player == null) return 0;
        net.minecraft.world.item.ItemStack tool = new net.minecraft.world.item.ItemStack(com.killclaude.physics.PhysicsModule.TOOL_USE.get());
        boolean has = player.getInventory().contains(tool);
        if (!has) {
            net.minecraft.world.item.ItemStack held = player.getMainHandItem().copy();
            player.getInventory().setItem(player.getInventory().selected, tool);
            if (!held.isEmpty() && !player.getInventory().add(held)) player.drop(held, false);
        } else {
            int slot = player.getInventory().findSlotMatchingItem(tool);
            if (slot >= 0 && slot < 9) {
                player.getInventory().selected = slot;
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(slot));
            }
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("killclaude.playground.tool"), true);
        return 1;
    }

    /** Three Tokens in the physics yard, to throw things at. The Enemies console's Clear removes them. */
    private static int targets(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = playground(source);
        if (level == null) return 0;
        int spawned = 0;
        for (int i = -1; i <= 1; i++) {
            Vec3 at = Vec3.atBottomCenterOf(Yards.PROP_DROP.offset(-6, -3, i * 4));
            if (ArenaSpawner.spawnAt(level, com.killclaude.KcIds.TOKEN, at)) spawned++;
        }
        int count = spawned;
        source.sendSuccess(() -> Component.translatable("killclaude.playground.targets", count), true);
        return spawned;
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
            case SHUTTLE -> Yards.SHUTTLE_MIN;
            case LIFT -> Yards.LIFT_MIN;
            case TURNTABLE -> Yards.TURNTABLE_MIN;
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
        BlockPos above = Yards.TANK_MIN.above(Yards.TANK_DEPTH + 2);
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
