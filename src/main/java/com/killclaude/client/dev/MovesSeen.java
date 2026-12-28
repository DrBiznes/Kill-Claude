package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.motion.Motions;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubeNets;
import com.killclaude.world.tube.TubeRideEntity;
import com.killclaude.world.tube.Tubes;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Part of {@link LobbySelfTest}: the host makes its moves in front of the guest, and the guest looks whether they arrive on its screen (docs/MOTION.md). */
final class MovesSeen {
    private MovesSeen() {}

    /** Ticks the host's show takes. It starts late enough for the guest to be let go too. */
    static final int LENGTH = 900;
    private static final int START = 240, EACH = 40, STEPS = START + 5 * EACH, RIDE = STEPS + 80;
    private static final String[] MOVES = {Motions.BLADE_1, Motions.BLADE_2, Motions.BLADE_3, Motions.GLIDE, Motions.PLANE};

    private static final TreeSet<String> seen = new TreeSet<>();
    private static int shots, watched;

    static void show(Minecraft mc, int tick) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (tick == START - 20) {
            onServer(server, mc, (host, guest) -> {
                Vec3 at = guest.position().add(Vec3.directionFromRotation(0, LobbyStage.GO_YAW).scale(4));
                host.teleportTo(host.serverLevel(), at.x, guest.getY(), at.z, LobbyStage.GO_YAW, 0);
            });
        } else if (tick >= START && tick < STEPS && (tick - START) % EACH == 0) {
            onServer(server, mc, (host, guest) -> Motions.play(host, MOVES[(tick - START) / EACH], 0));
        } else if (tick == STEPS) {
            onServer(server, mc, (host, guest) -> Motions.stop(host));
        } else if (tick == RIDE) {
            onServer(server, mc, (host, guest) -> ride(host));
        } else if (tick == RIDE + 15) {
            onServer(server, mc, (host, guest) -> ride(guest));
        }
        mc.options.keyLeft.setDown(tick > STEPS + 10 && tick < STEPS + 30);
        mc.options.keyRight.setDown(tick > STEPS + 40 && tick < STEPS + 60);
    }

    private interface Both {
        void act(ServerPlayer host, ServerPlayer guest);
    }

    private static void onServer(MinecraftServer server, Minecraft mc, Both act) {
        server.execute(() -> {
            ServerPlayer host = server.getPlayerList().getPlayer(mc.player.getUUID());
            server.getPlayerList().getPlayers().stream().filter(player -> player != host).findFirst().ifPresent(guest -> act.act(host, guest));
        });
    }

    private static void ride(ServerPlayer player) {
        TubeNet net = TubeNets.of(player.level());
        TubeNet.Line line = net.lines().getFirst();
        Vec3 out = net.stops().get(line.from()).out();
        player.teleportTo(out.x, out.y, out.z);
        Tubes.send(player, net, line.from(), line.to());
    }

    static void watch(Minecraft mc) {
        for (AbstractClientPlayer other : mc.level.players()) {
            if (other == mc.player || other.distanceTo(mc.player) > 40) continue;
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, other.position().add(0, 1, 0));
            for (String layer : new String[] {"move", "state"})
                if (PlayerAnimationAccess.getPlayerAnimationLayer(other, KcIds.id(layer)) instanceof PlayerAnimationController controller && controller.isActive()) seen.add(layer);
            if (other.getVehicle() instanceof TubeRideEntity) seen.add("ride");
            if (++watched % 5 == 0 && shots < 200) Screenshot.grab(mc.gameDirectory, String.format("moves_%03d.png", shots++), mc.getMainRenderTarget(), message -> {});
        }
    }

    /** Null when everything arrived. */
    static String missing() {
        KillClaude.LOGGER.info("Lobby self-test: moves of the other player seen: {}", seen);
        return seen.containsAll(List.of("move", "state", "ride")) ? null : "only saw " + seen + " of the host's moves";
    }
}
