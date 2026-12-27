package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.client.RanchLife;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The ranch with a real client, for {@link PlaygroundSelfTest}: who is at home, one taken along, painted and brought back. */
final class RanchScript {
    private RanchScript() {}

    /** The one the robot walks up to. */
    private static volatile Vec3 near = Vec3.ZERO;

    static void ranch(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/many").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/many", 440);
        then(260, p -> check("twenty at home", RanchLife.seen.all() == 20 && RanchLife.seen.naps() == 8, RanchLife.seen.toString()));
        then(120, p -> {});
        // The toys, the album, the barn and the pots, each from where one would stand.
        see(new Vec3(-8, 3.5, -1), HubRanch.SEESAW.subtract(HubRanch.MIDDLE), 100);
        see(new Vec3(-4, 2.5, 8), HubRanch.BARREL.subtract(HubRanch.MIDDLE), 100);
        see(new Vec3(-13, 2.5, 7), HubRanch.BALL.subtract(HubRanch.MIDDLE), 80);
        see(new Vec3(-8.5, 1.7, -8), new Vec3(-8.5, 3, -15), 40);
        see(new Vec3(8, 2, 0), new Vec3(14, 0.5, -3), 40);
        see(new Vec3(-10, 1.7, 11), new Vec3(-10, 1, 15), 40);
        then(5, p -> check("somebody plays", RanchLife.seen.playing() > 0, RanchLife.seen.toString()));
        see(new Vec3(-20, 7, 9), new Vec3(0, 0, 0), 60);
        // One is taken along by a real click.
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        then(5, p -> p.setGameMode(GameType.ADVENTURE));
        for (int i = 0; i < 6; i++) {
            then(5, p -> {
                if (body(p) != null) return;
                Vec3 middle = world(Vec3.ZERO);
                RanchLife.seen.awake().stream().filter(at -> at.distanceTo(middle) < 14).min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(at -> {
                    near = at;
                    p.teleportTo(p.serverLevel(), at.x - 1.8, at.y, at.z, Set.of(), -90, 20);
                });
            });
            click(p -> body(p) != null ? null : RanchLife.seen.awake().stream().min(Comparator.comparingDouble(at -> at.distanceToSqr(near))).orElse(near).add(0, 0.35, 0));
        }
        then(20, p -> check("one comes along", body(p) != null && !herd(p).with().isEmpty() && RanchLife.seen.all() == 19, herd(p).with() + ", " + RanchLife.seen.all() + " at home"));
        // Into the gold.
        BlockPos pot = HubLayout.LAND.world(HubRanch.POTS.getFirst());
        then(5, p -> p.teleportTo(p.serverLevel(), pot.getX() + 0.5, pot.getY(), pot.getZ() - 1.5, Set.of(), 0, 30));
        click(p -> body(p) == null || body(p).skin() == SubagentSkin.GOLD ? null : Vec3.atCenterOf(pot).add(0, 0.2, -0.5));
        then(5, p -> check("painted gold", body(p) != null && body(p).skin() == SubagentSkin.GOLD, "it is " + (body(p) == null ? null : body(p).skin())));
        then(20, p -> {});
        for (int i = 0; i < 8; i++) then(4, p -> aim(p, q -> body(q) == null ? null : body(q).position().add(0, 0.35, 0)));
        // And back.
        for (int i = 0; i < 4; i++) {
            then(10, p -> {
                if (body(p) != null) p.teleportTo(p.serverLevel(), body(p).getX(), p.getY(), body(p).getZ() - 1.8, Set.of(), 0, 20);
            });
            click(p -> body(p) == null ? null : body(p).position().add(0, 0.35, 0));
        }
        then(20, p -> check("home again", body(p) == null && herd(p).with().isEmpty() && RanchLife.seen.all() == 20, "with " + herd(p).with() + ", " + RanchLife.seen.all() + " at home"));
        then(40, p -> {
            PlaygroundSelfTest.closeUp = false;
            Playground.enter(p);
        });
        then(60, p -> check("nobody is left behind", RanchLife.seen.all() == 0, RanchLife.seen.all() + " still there"));
    }

    /** Looks there, presses the client's own right button and lets go. {@code at} gives null for not now. */
    private static void click(Function<ServerPlayer, Vec3> at) {
        for (int i = 0; i < 4; i++) then(1, p -> aim(p, at));
        then(1, p -> PlaygroundSelfTest.holdUse = aim(p, at));
        // Shorter than the four ticks after which a held button counts again: a second click takes the paint off.
        then(2, p -> PlaygroundSelfTest.holdUse = false);
        then(8, p -> {});
    }

    private static boolean aim(ServerPlayer p, Function<ServerPlayer, Vec3> at) {
        Vec3 there = at.apply(p);
        if (there != null) PlaygroundSelfTest.look(p, there);
        return there != null;
    }

    /** From the middle of the meadow. */
    private static Vec3 world(Vec3 from) {
        return HubLayout.LAND.world(HubRanch.MIDDLE.add(from));
    }

    private static void see(Vec3 eye, Vec3 at, int ticks) {
        then(2, p -> {
            p.setGameMode(GameType.SPECTATOR);
            Vec3 from = world(eye), d = world(at).add(0, 0.5, 0).subtract(from);
            p.teleportTo(p.serverLevel(), from.x, from.y - p.getEyeHeight(), from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
        then(ticks, p -> {});
    }

    private static Herd herd(ServerPlayer p) {
        return Profiles.get(p, Herd.PART);
    }

    private static SubagentEntity body(ServerPlayer p) {
        return Subagents.body(p);
    }
}
