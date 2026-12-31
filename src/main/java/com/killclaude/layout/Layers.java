package com.killclaude.layout;

import com.killclaude.rooms.content.cold_storage.ColdStorageLayer;
import com.killclaude.rooms.content.fine_print.FinePrintLayer;
import com.killclaude.rooms.content.onboarding.Onboarding;
import com.killclaude.rooms.content.sandbox.SandboxLayer;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;

/** Every layer of the game, and the ones a run crosses. */
public final class Layers {
    private Layers() {}

    public static final List<Layer> ALL = List.of(Onboarding.LAYER, SandboxLayer.LAYER, ColdStorageLayer.LAYER, FinePrintLayer.LAYER,
            com.killclaude.rooms.content.frontier.FrontierLayer.LAYER);

    /**
     * Where a run goes: for each of its layers the worlds it can be, and the seed picks one. A world that isn't ready to be played is
     * only in {@link #ALL}, and the playground starts it.
     */
    public static final List<List<String>> ROUTE = List.of(
            List.of(Onboarding.LAYER.id()),
            List.of(SandboxLayer.LAYER.id(), com.killclaude.rooms.content.frontier.FrontierLayer.LAYER.id()),
            List.of(ColdStorageLayer.LAYER.id(), FinePrintLayer.LAYER.id()));

    /**
     * The stages after the last layer, in the order a run crosses them. None for now: a run is won with its last layer. The ending that
     * was here, long_way and then last_town, is parked (docs/FINALE.md); naming its two stages here puts it back into runs.
     */
    public static final List<Layer> ENDING = List.of();

    /**
     * A last boss alone on a court, while its world has no land yet. Only the playground starts one ({@code /killclaude run court}):
     * no run goes there, and nothing that counts the worlds of the game sees it.
     */
    public static final List<Layer> COURTS = List.of(com.killclaude.rooms.content.fine_print.LastPage.COURT);

    /**
     * What is kept for a world that doesn't exist yet, on the least stage it needs: a scene as a {@link Layer#stage}, a final boss on a
     * court of its own. Only the playground starts them: no run goes there, and nothing that counts the worlds of the game or the
     * stages of the ending sees them.
     */
    public static final List<Layer> PARKED = List.of(com.killclaude.rooms.content.parked.kraken.KrakenDeep.STAGE, com.killclaude.rooms.content.parked.collector.CollectorCourt.COURT,
            com.killclaude.rooms.content.parked.ending.road.LongWay.STAGE, com.killclaude.rooms.content.parked.ending.boss.LastTown.LAYER);

    /** The layers and stages this seed's run crosses, by id. */
    public static List<String> route(long seed) {
        return Stream.concat(draw(ROUTE, seed).stream(), ENDING.stream().map(Layer::id)).toList();
    }

    /** One world for each layer. The pick for a layer stays the same when another layer gets more worlds. */
    public static List<String> draw(List<List<String>> worlds, long seed) {
        List<String> out = new ArrayList<>();
        for (List<String> layer : worlds) out.add(layer.get(new Random(HashCommon.mix(seed ^ 0x40B7EL + out.size())).nextInt(layer.size())));
        return out;
    }

    /** The worlds a run can go on to from this one; from the last layer the first stage of the ending, if there is one. */
    public static List<String> after(String id) {
        for (int i = 0; i < ROUTE.size() - 1; i++) if (ROUTE.get(i).contains(id)) return ROUTE.get(i + 1);
        return ENDING.stream().limit(1).map(Layer::id).toList();
    }

    /** A layer or a stage of the ending, or null. */
    public static @Nullable Layer find(String id) {
        return Stream.of(ALL, ENDING, COURTS, PARKED).flatMap(List::stream).filter(layer -> layer.id().equals(id)).findFirst().orElse(null);
    }

    public static Layer get(String id) {
        Layer layer = find(id);
        if (layer == null) throw new IllegalArgumentException("No layer " + id);
        return layer;
    }

    /** The layer a map belongs to, or null. */
    public static @Nullable Layer ofMap(String map) {
        return Stream.of(ALL, COURTS, PARKED).flatMap(List::stream).filter(layer -> layer.maps().contains(map)).findFirst().orElse(null);
    }

    /** The maps of all of them. A stage of the ending is none. */
    public static List<String> maps() {
        return ALL.stream().flatMap(layer -> layer.maps().stream()).toList();
    }
}
