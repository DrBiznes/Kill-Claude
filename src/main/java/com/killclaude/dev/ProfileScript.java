package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.phys.Vec3;

/** The buttons of the progress board, for {@link PlaygroundSelfTest}. */
final class ProfileScript {
    private ProfileScript() {}

    static void progress(Map<String, PlacedButton> buttons) {
        BlockPos button = buttons.get("progress/hour").buttonPos();
        then(60, player -> {
            Direction out = player.serverLevel().getBlockState(button).getValue(ButtonBlock.FACING);
            Vec3 stand = Vec3.atBottomCenterOf(button.relative(out, 4)).with(Direction.Axis.Y, Playground.STAND_Y);
            player.teleportTo(player.serverLevel(), stand.x, stand.y, stand.z, Set.of(), out.getOpposite().toYRot(), 0);
        });
        push(buttons, "clear", w -> w.visits() == 0);
        push(buttons, "visit", w -> w.visits() == 1 && w.beaten() == 0);
        push(buttons, "beat", w -> w.beaten() == 1);
        push(buttons, "hour", w -> w.seconds() == 3600);
        push(buttons, "show", w -> w.visits() == 1 && w.beaten() == 1);
        for (int i = 1; i <= 2; i++) {
            int want = i;
            press(buttons, "progress/branch", 30);
            then(5, player -> branches(player, want));
        }
        push(buttons, "clear", w -> w.equals(Worlds.World.NEW));
        then(5, player -> branches(player, 0));
    }

    private static void branches(ServerPlayer player, int want) {
        var done = Profiles.get(player, Branches.PART).finished();
        KillClaude.LOGGER.info("[selftest] {} finished branches: {}", done.size() == want ? "ok" : "FAIL", done);
    }

    private static void push(Map<String, PlacedButton> buttons, String key, Predicate<Worlds.World> want) {
        press(buttons, "progress/" + key, 30);
        then(5, player -> {
            Worlds.World world = Profiles.get(player, Worlds.PART).get("terraces");
            KillClaude.LOGGER.info("[selftest] {} progress button {}: {}", want.test(world) ? "ok" : "FAIL", key, world);
        });
    }
}
