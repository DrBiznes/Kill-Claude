package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.killclaude.world.Playground;
import com.killclaude.world.PlaygroundBuilder;
import com.killclaude.world.PlaygroundBuilder.PlacedButton;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Dev check for the playground, on when {@code -Dkillclaude.dev.playgroundSelfTest=true} (set by
 * {@code KC_PLAYGROUND_SELFTEST=1 gradlew runPlayground}). Once a player is in the playground it
 * rebuilds it, presses every console button the way a player would, and logs what each command block
 * answered, moving the player between viewpoints so the client's periodic screenshots show each area.
 * Results are {@code [selftest]} lines in the log.
 */
public final class PlaygroundSelfTest {
    private PlaygroundSelfTest() {}

    public static final boolean ENABLED = Boolean.getBoolean("killclaude.dev.playgroundSelfTest");

    private record Step(int delay, Consumer<ServerPlayer> action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean finished;
    private static int wait;

    public static void register(IEventBus gameBus) {
        if (!ENABLED) return;
        gameBus.addListener(PlaygroundSelfTest::onServerTick);
    }

    /** True while the script is still running; the client stops taking screenshots when it ends. */
    public static boolean running() {
        return ENABLED && !finished;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (finished) return;
        MinecraftServer server = event.getServer();
        ServerPlayer player = server.getPlayerList().getPlayers().stream()
                .filter(p -> Playground.isPlayground(p.level())).findFirst().orElse(null);
        if (player == null) return;
        if (!started) {
            started = true;
            script();
            wait = 60;
            KillClaude.LOGGER.info("[selftest] starting with {} steps", STEPS.size());
        }
        if (wait-- > 0) return;
        Step step = STEPS.poll();
        if (step == null) {
            finished = true;
            KillClaude.LOGGER.info("[selftest] DONE");
            return;
        }
        try {
            step.action().accept(player);
        } catch (RuntimeException e) {
            KillClaude.LOGGER.error("[selftest] step threw", e);
        }
        wait = step.delay();
    }

    private static void script() {
        Map<String, PlacedButton> buttons = PlaygroundBuilder.placedButtons().stream()
                .collect(Collectors.toMap(b -> b.console() + "/" + b.id(), b -> b));

        then(40, p -> PlaygroundBuilder.rebuild(p.serverLevel()));
        view(60, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
        // Look down each front console.
        view(40, 6.0, Playground.STAND_Y, -34.5, 0, 35, false);
        view(40, -5.0, Playground.STAND_Y, -34.5, 0, 35, false);
        view(40, 3.5, Playground.STAND_Y, -36.0, -90, 30, false);
        view(20, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);

        for (String id : new String[] {"duelist", "gunslinger", "engineer", "guns", "ammo"}) press(buttons, "kits/" + id, 10);
        for (String id : new String[] {"heal", "build", "fight"}) press(buttons, "player/" + id, 10);
        for (String id : new String[] {"token", "tokens", "cursor", "spinner"}) press(buttons, "enemies/" + id, 10);
        then(80, p -> {});
        press(buttons, "enemies/clear", 10);
        for (int wave = 1; wave <= 4; wave++) {
            press(buttons, "enemies/wave" + wave, 30);
            press(buttons, "enemies/clear", 10);
        }
        press(buttons, "player/heal", 10);

        view(30, -12.5, Playground.STAND_Y, -37.0, 90, 12, false);
        for (String id : new String[] {"crate", "weight", "big_crate", "stack", "beam", "wall", "seesaw", "jenga"}) press(buttons, "physics/" + id, 25);
        then(100, p -> {});
        then(5, PlaygroundSelfTest::logBodies);
        view(60, -31.5, Playground.STAND_Y + 24, -37.5, 90, 89, true);
        press(buttons, "physics/kick", 15);
        view(70, -12.5, Playground.STAND_Y, -37.0, 90, 0, false);
        then(5, PlaygroundSelfTest::logBodies);
        view(40, -22.0, Playground.STAND_Y, -44.0, 135, 10, false);
        press(buttons, "physics/clear_bodies", 20);
        then(5, PlaygroundSelfTest::logBodies);

        view(60, 0.0, Playground.STAND_Y + 34, -30.0, 0, 89, true);
        press(buttons, "player/rebuild", 40);
        view(20, Playground.SPAWN.x, Playground.STAND_Y, Playground.SPAWN.z, 0, 8, false);
    }

    private static void then(int delay, Consumer<ServerPlayer> action) {
        STEPS.add(new Step(delay, action));
    }

    /** Moves the player to a viewpoint; {@code fly} hovers there in creative, otherwise adventure on the ground. */
    private static void view(int delay, double x, double y, double z, float yaw, float pitch, boolean fly) {
        then(delay, player -> {
            player.setGameMode(fly ? GameType.CREATIVE : GameType.ADVENTURE);
            if (fly) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            player.teleportTo(player.serverLevel(), x, y, z, Set.of(), yaw, pitch);
        });
    }

    /** Presses the real button, then reads the command block's answer a few ticks later. */
    private static void press(Map<String, PlacedButton> buttons, String key, int delayAfter) {
        PlacedButton button = buttons.get(key);
        if (button == null) {
            then(0, p -> KillClaude.LOGGER.error("[selftest] FAIL no such button {}", key));
            return;
        }
        then(4, player -> {
            ServerLevel level = player.serverLevel();
            BlockState state = level.getBlockState(button.buttonPos());
            if (!(state.getBlock() instanceof ButtonBlock block)) {
                KillClaude.LOGGER.error("[selftest] FAIL {}: no button at {}", key, button.buttonPos());
                return;
            }
            block.press(state, level, button.buttonPos(), null);
        });
        then(delayAfter, player -> {
            if (player.serverLevel().getBlockEntity(button.commandBlock()) instanceof CommandBlockEntity commandBlock) {
                KillClaude.LOGGER.info("[selftest] {} -> success {} | {} | {}", key, commandBlock.getCommandBlock().getSuccessCount(),
                        commandBlock.getCommandBlock().getLastOutput().getString(), button.command());
            } else {
                KillClaude.LOGGER.error("[selftest] FAIL {}: no command block at {}", key, button.commandBlock());
            }
        });
    }

    private static void logBodies(ServerPlayer player) {
        var lines = SableBridge.describe(player.serverLevel());
        KillClaude.LOGGER.info("[selftest] {} physics bodies", lines.size());
        for (String line : lines) KillClaude.LOGGER.info("[selftest]   {}", line);
    }
}
