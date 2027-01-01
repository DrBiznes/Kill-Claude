package com.killclaude.playground.stations;

import com.killclaude.camera.Films;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Our camera (docs/CAMERA.md): the view over the shoulder, the shakes, and each film without the way to it. */
@PlaygroundStation
public final class CameraStation extends BasicStation {
    public CameraStation() {
        super("camera", "CAMERA", District.MOVES, 20, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("shoulder", "Behind / own eyes", "or press V", player -> Films.play(player, Kind.SHOULDER)),
                StationButton.action("nearer", "Camera nearer", "or V and the wheel", player -> Films.distance(player, -0.4f)),
                StationButton.action("farther", "Camera farther", "or V and the wheel", player -> Films.distance(player, 0.4f)),
                StationButton.action("shake_small", "Small shake", "a hit nearby", player -> Films.shake(player, 0.45f)),
                StationButton.action("shake_big", "Big shake", "a boss lands", player -> Films.shake(player, 0.95f)),
                StationButton.action("entrance", "Entrance", "after the lobby", player -> Films.play(player, Kind.ENTRANCE)),
                StationButton.action("gate", "Into the gate", "without a gate", player -> Films.play(player, Kind.GATE)),
                StationButton.action("arrival", "Arrival", "in a new world", player -> Films.play(player, Kind.ARRIVAL)),
                StationButton.action("crossing", "The whole crossing", "each time another world", Films::cross),
                StationButton.command("boss", "Boss intro", "Line of Sight", "killclaude run boss line_of_sight"));
    }
}
