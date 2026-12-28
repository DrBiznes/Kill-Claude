package com.killclaude.sound;

import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Worlds;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Every piece of music on a button, to listen and pick (docs/SOUND.md §3a). The first press plays what the game has now, each further one
 * the next choice. What was last heard also counts in the runs started from here, until the game is closed.
 */
@PlaygroundStation
public final class MusicStation extends BasicStation {
    private static final int WIDTH = 7, DEPTH = 6;
    /** How far down the list "Next song" has gone. */
    private static int song;
    private static int placed;

    public MusicStation() {
        super("music", "MUSIC", District.PLOTS, 62, Blocks.JUKEBOX);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Tracks.Moment moment : Tracks.moments()) {
            out.add(StationButton.toggle(moment.id(), moment.label(), () -> sign(moment), player -> {
                if (Conductor.Demo.moment == moment) moment.pickNext();
                song = 0;
                play(player, moment);
            }));
        }
        out.add(StationButton.action("next", "Next song", "of that place", player -> {
            Tracks.Moment moment = Conductor.Demo.moment;
            if (moment == null || !calm(moment)) return;
            song++;
            play(player, moment);
        }));
        out.add(StationButton.action("round", "Next round", "of that boss", player -> Conductor.Demo.round()));
        out.add(StationButton.action("pulse", "Small fight", "harder, won", player -> Conductor.Demo.pulse()));
        out.add(StationButton.action("wool", "Wool placed", "first, second", player -> {
            placed = placed % 2 + 1;
            // As in a run, where the calm song makes way.
            Conductor.Demo.off();
            Quiet quiet = Conductor.place(player.level());
            if (quiet != null) quiet.stop();
            KcNetwork.sendToPlayer(player, new VictoryPayload(placed));
        }));
        out.add(StationButton.action("stop", "Stop", "", player -> {
            Conductor.Demo.off();
            Quiet quiet = Conductor.place(player.level());
            if (quiet != null) quiet.stop();
        }));
        out.add(StationButton.action("unlock", "All records", "in the jukebox", MusicStation::unlock));
        out.add(StationButton.action("jukebox", "Jukebox", "take me there", player -> stand(player)));
        return out;
    }

    private static boolean calm(Tracks.Moment moment) {
        return moment == Tracks.HUB || moment == Tracks.PLAYGROUND || Tracks.WORLDS.stream().anyMatch(w -> w.calm() == moment);
    }

    private static void play(ServerPlayer player, Tracks.Moment moment) {
        Track track = moment.songs().get(song % moment.songs().size());
        Conductor.Demo.play(moment, track, !calm(moment));
        player.sendSystemMessage(Component.literal(moment.label() + ": ").append(track.title()).append(", ").append(track.by()));
    }

    private static String sign(Tracks.Moment moment) {
        String name = calm(moment) ? moment.first().by().getString() : moment.first().title().getString();
        return name.length() <= StationButton.SUB ? name : name.substring(0, StationButton.SUB);
    }

    /** On the playground's copy only. */
    private static void unlock(ServerPlayer player) {
        for (Tracks.World world : Tracks.WORLDS) {
            Worlds.visit(player.getUUID(), world.map(), UUID.randomUUID());
            Worlds.beaten(player.getUUID(), world.map());
        }
        Wings.all().forEach(wing -> Branches.finish(player.getUUID(), wing.id()));
    }

    private static Plot plot() {
        return PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof MusicStation).findFirst().orElseThrow().plot();
    }

    /** The jukebox's foot. */
    public static BlockPos jukebox() {
        return plot().at(WIDTH / 2, 0, DEPTH - 2);
    }

    private static void stand(ServerPlayer player) {
        plot().put(player, WIDTH / 2.0, 0, 1.5, 0);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 5, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) level.setBlock(plot.at(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        Jukebox.build(plot.at(WIDTH / 2, 0, DEPTH - 2), Direction.NORTH, (at, state) -> level.setBlock(at, state, Block.UPDATE_ALL));
    }
}
