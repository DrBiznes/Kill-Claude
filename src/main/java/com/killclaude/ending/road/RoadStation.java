package com.killclaude.ending.road;

import static com.killclaude.ending.road.LongWay.HIGH;
import static com.killclaude.ending.road.LongWay.LOW;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The way home, whole or from the start of any stretch. Everybody in the game comes along. */
@PlaygroundStation
public final class RoadStation extends BasicStation {
    /** In front of each stretch, feet. The third is where the gate is in sight, with everybody at the controls. */
    public static final Vec3 CRASH = new Vec3(0.5, HIGH + 1, LongWay.CRASH + 8.5), BOSS = new Vec3(0.5, LOW + 1, LongWay.DEAD_END - 3.5),
            GATE = new Vec3(0.5, LOW + 1, LongWay.GATE + 44.5), SHORE = new Vec3(0.5, HomeShore.ground(0, LongWay.SHORE - 8) + 1, LongWay.SHORE - 7.5);

    public RoadStation() {
        super("road", "THE LONG WAY HOME", District.ENDING, 10, Blocks.SMOOTH_QUARTZ);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("portal", "Portal home", "Claude goes in", player -> portal(player, "cold_storage")),
                StationButton.action("portal_cache", "Portal home", "in The Cache", player -> portal(player, "cache")),
                StationButton.action("all", "Play it", "from the start", player -> play(player, null)),
                StationButton.action("crash", "Everything", "at once", player -> play(player, CRASH)),
                StationButton.action("boss", "You become", "the boss", player -> play(player, BOSS)),
                StationButton.action("gate", "The gate", "and the flight", player -> play(player, GATE)),
                StationButton.action("shore", "The beach", "and the door", player -> play(player, SHORE)));
    }

    /** @param from where to start, or null for the beginning */
    public static void play(ServerPlayer player, @Nullable Vec3 from) {
        RoadShow.startAt(from);
        Component problem = RunManager.startRoute(player.server, player.server.getPlayerList().getPlayers(), List.of(LongWay.ID), new Random().nextInt(1_000_000), null);
        if (problem == null) return;
        RoadShow.startAt(null);
        player.displayClientMessage(problem, true);
    }

    /** The end of this layer, as if it were the last one, and then the road. */
    public static void portal(ServerPlayer player, String world) {
        Component problem = RunManager.startWon(player.server, player.server.getPlayerList().getPlayers(), List.of(world, LongWay.ID), new Random().nextInt(1_000_000));
        if (problem != null) player.displayClientMessage(problem, true);
    }

    /** Where the road goes on from this z, for the robot that walks it. */
    public static Vec3 onward(double z) {
        Falling road = LongWay.falling;
        return road == null || z - 5 <= LongWay.DEAD_END ? new Vec3(0.5, 0, z - 5) : Vec3.atBottomCenterOf(road.spot((int) Math.floor(z) - 5));
    }

    public static double street(double z) {
        return HomeShore.street((int) Math.floor(z)) + 0.5;
    }
}
