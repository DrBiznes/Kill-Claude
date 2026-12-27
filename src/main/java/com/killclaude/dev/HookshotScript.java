package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.holdBack;
import static com.killclaude.dev.PlaygroundSelfTest.holdUse;
import static com.killclaude.dev.PlaygroundSelfTest.jumping;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;
import static com.killclaude.dev.PlaygroundSelfTest.wait;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundCommands;
import com.killclaude.playground.Yards;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Hookshot range, for {@link PlaygroundSelfTest}. */
final class HookshotScript {
    private HookshotScript() {}

    /** Swings the whole Hookshot range with the real client, letting go at speed, and looks at the marks and the model. */
    static void hookshot(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        press(buttons, "hookshot/take", 10);
        List<BlockPos> anchors = Yards.HOOK_ANCHORS;
        BlockPos start = Yards.HOOK_START;
        Consumer<ServerPlayer> toStart = player -> {
            holdUse = false;
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
        };
        then(40, toStart);
        then(1, player -> closeUp = true);
        // Seven degrees off: the mark sits on the anchor and the hook goes there all the same.
        Vec3 first = Vec3.atCenterOf(anchors.get(0));
        then(10, player -> look(player, first.add(1.4, 0, 0)));
        then(12, player -> frontCamera = true);
        then(12, player -> frontCamera = false);
        then(24, player -> holdUse = true);
        then(1, player -> check("hookshot: a near miss still holds", com.killclaude.items.tool.HookMotion.chest(player).distanceTo(first) < 2, ""));
        // Hanging still, then letting go: straight down.
        then(25, player -> holdUse = false);
        then(1, player -> check("hookshot: a rested hang drops straight", Math.abs(player.getZ() - first.z) < 3, "z " + player.getZ()));

        // One pull, let go at full speed.
        then(20, toStart);
        then(6, player -> look(player, first));
        swing(List.of(first), 45);
        then(1, player -> check("hookshot: letting go at speed throws you past the anchor", player.getZ() > first.z + 4, "z " + player.getZ() + ", anchor " + first.z));

        // The same, braking.
        then(20, toStart);
        then(6, player -> look(player, first));
        swing(List.of(first), 14);
        then(1, player -> holdBack = true);
        then(25, player -> {});
        // 6.7 blocks as a rule, about 0.4 more when the key lands a tick late, 12 without the brake.
        then(1, player -> check("hookshot: holding back after letting go brakes", player.getZ() > first.z && player.getZ() < first.z + 9, "z " + player.getZ() + ", anchor " + first.z));
        then(1, player -> holdBack = false);

        // Off the rope into a double jump and a chain (client/dev/JumpRobot logs where each lands).
        then(20, toStart);
        then(6, player -> {
            PlaygroundCommands.carry(player, com.killclaude.items.Passive.TAIL_CALL, 1);
            look(player, first);
        });
        swing(List.of(first), 13);
        then(50, player -> jumping = "rope");
        then(1, player -> check("hookshot: a throw runs on into jumps", player.getZ() > first.z + 24, "z " + player.getZ() + ", anchor " + first.z));
        then(1, player -> jumping = null);

        // The whole range without touching the ground.
        then(20, toStart);
        swing(anchors.stream().map(Vec3::atCenterOf).toList(), 110);
        then(1, player -> check("hookshot: three anchors in a row, over the gap", player.getZ() > 17,
                player.position().toString()));
        // An enemy that comes to you: the other mark.
        press(buttons, "fight/clear", 5);
        view(10, 0.5, Playground.STAND_Y, -20.5, 0, 0, false);
        press(buttons, "enemies/token", 5);
        then(12, player -> player.serverLevel().getEntitiesOfClass(com.killclaude.enemy.TokenEntity.class, player.getBoundingBox().inflate(40)).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).ifPresent(e -> look(player, e.getBoundingBox().getCenter())));
        press(buttons, "fight/clear", 5);
        // Too far.
        then(20, player -> {
            player.teleportTo(player.serverLevel(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
            look(player, Vec3.atCenterOf(anchors.get(2)));
        });
        then(5, player -> closeUp = false);
        press(buttons, "player/clear_inv", 10);
    }

    /** Flies from anchor to anchor the way a player does: let go a little before each, turn, fire at the next. */
    static void swing(List<Vec3> anchors, int ticks) {
        int[] at = {0}, wait = {0};
        for (int i = 0; i < ticks; i++) {
            then(1, player -> {
                if (at[0] >= anchors.size()) return;
                var hook = com.killclaude.items.tool.HookEntity.live(player);
                boolean pulling = hook != null && hook.mode() == com.killclaude.items.tool.HookEntity.Mode.REEL_PLAYER;
                // At speed it can sail past one and catch the next.
                for (int n = at[0] + 1; pulling && n < anchors.size(); n++) if (hook.position().distanceTo(anchors.get(n)) < 1) at[0] = n;
                Vec3 anchor = anchors.get(at[0]);
                if (pulling && holdUse && hook.position().distanceTo(anchor) < 1 && com.killclaude.items.tool.HookMotion.chest(player).distanceTo(anchor) < 4) {
                    holdUse = false;
                    wait[0] = 1;
                    at[0]++;
                    if (at[0] < anchors.size()) look(player, anchors.get(at[0]));
                } else if (!holdUse && --wait[0] <= 0) {
                    look(player, anchor);
                    holdUse = true;
                }
            });
        }
        then(1, player -> holdUse = false);
    }
}
