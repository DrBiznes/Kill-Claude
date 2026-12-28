package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.bladeKeys;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.jumping;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.items.Passive;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundCommands;
import com.killclaude.playground.Yards;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Jumps, slams and the Blade's third swing, done by the robots on the client, for {@link PlaygroundSelfTest}. */
final class MoveScripts {
    private MoveScripts() {}

    static void blade(Map<String, PlacedButton> buttons) {
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
        for (String keys : new String[] {"", "w", "a", "s", "d", "wd", "sa"}) {
            then(15, player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KitRegistry.BLADE.get()));
                // Turned, so that a leap along the world's axes would show.
                player.teleportTo(player.serverLevel(), 28.5, Playground.STAND_Y, -7.5, 30f, 0f);
            });
            then(20, player -> bladeKeys = keys);
            then(45, player -> {});
            then(3, player -> bladeKeys = null);
        }
    }

    static void jumps(Map<String, PlacedButton> buttons) {
        press(buttons, "moves/none", 5);
        press(buttons, "player/clear_inv", 5);
        // {what the robot does, Tail Calls, moves}
        String[][] tries = {{"single", "0", ""}, {"double", "0", ""}, {"chain", "0", ""}, {"chain", "1", ""}, {"chain", "3", ""}, {"chain", "64", ""}, {"early", "1", ""}, {"back", "0", ""},
                {"single", "0", "leap"}, {"double", "0", "leap"}, {"late", "0", "leap"}, {"late", "1", "leap"}, {"double", "64", "leap"}, {"double", "0", "leap*64"}, {"late", "0", "leap*64"},
                {"slamfar", "0", "slam"}, {"slamfar", "64", "slam"}};
        for (String[] t : tries) {
            then(15, player -> {
                setUp(player, t);
                player.teleportTo(player.serverLevel(), 28.5, Playground.STAND_Y + (t[0].equals("slamfar") ? 20 : 0), -17.5, 0f, 10f);
            });
            then(70, player -> jumping = t[0]);
            then(3, player -> jumping = null);
        }
        // Off the Hookshot tower: slam, then jump as it lands.
        for (String tails : new String[] {"0", "1"}) {
            then(15, player -> {
                setUp(player, new String[] {"slam", tails, "slam"});
                player.teleportTo(player.serverLevel(), -43.5, Playground.STAND_Y + 12, -1.5, 180f, 10f);
            });
            then(60, player -> jumping = "slam");
            then(3, player -> jumping = null);
        }
        // Up the shaft, wall to wall.
        double[] highest = {0};
        then(15, player -> {
            setUp(player, new String[] {"climb", "0", "wall_kick"});
            player.teleportTo(player.serverLevel(), 63.35, Playground.STAND_Y, -10.5, 180f, 0f);
        });
        then(1, player -> jumping = "climb");
        for (int i = 0; i < 80; i++) then(1, player -> highest[0] = Math.max(highest[0], player.getY() - Playground.STAND_Y));
        then(3, player -> {
            jumping = null;
            check("jumps: up the wall-kick shaft", highest[0] > 11, "got " + highest[0] + " up");
        });
        for (String tails : new String[] {"0", "1"}) {
            press(buttons, "moves/none", 5);
            press(buttons, "moves/course", 5);
            then(10, player -> setUp(player, new String[] {"", tails, ""}));
            then(tails.equals("0") ? 260 : 160, player -> {
                closeUp = true;
                jumping = "course";
            });
            then(5, player -> {
                closeUp = false;
                jumping = null;
                int[] end = Yards.JUMP_PADS.get(Yards.JUMP_PADS.size() - 1);
                check("jumps: round the course with " + tails + " Tail Calls", player.getY() > Playground.STAND_Y + 1.9 && player.getX() > end[0] - 0.5 && player.getZ() < end[3] + 1.5,
                        player.position().toString());
            });
        }
        press(buttons, "moves/none", 5);
    }

    static void setUp(ServerPlayer player, String[] how) {
        player.setGameMode(GameType.ADVENTURE);
        player.getFoodData().setFoodLevel(2); // a hungry robot sprints all the same
        PlaygroundCommands.carry(player, Passive.TAIL_CALL, Integer.parseInt(how[1]));
        // "leap" is one copy of what gives it, "leap*64" a stack.
        String[] move = how[2].split("\\*");
        for (Move m : Move.values()) PlaygroundCommands.carry(player, Passive.of(m), !move[0].equals(m.id()) ? 0 : move.length > 1 ? Integer.parseInt(move[1]) : 1);
        KillClaude.LOGGER.info("[selftest] -- {} with {} Tail Calls {}", how[0], how[1], how[2]);
    }
}
