package com.killclaude.playground.stations;

import com.killclaude.camera.Films;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.motion.Motions;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Moves of your own body (docs/MOTION.md), on the spot. They show from outside, so the first button is the view for it. */
@PlaygroundStation
public final class MotionStation extends BasicStation {
    public MotionStation() {
        super("motion", "PLAYER MOVES", District.MOVES, 21, Blocks.LIME_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("shoulder", "Shoulder view", "or press V", player -> Films.play(player, Kind.SHOULDER)),
                StationButton.action("chain", "Blade, 3 hits", "and the rise", player -> {
                    if (!player.getInventory().contains(new ItemStack(KitRegistry.BLADE.get()))) player.getInventory().add(new ItemStack(KitRegistry.BLADE.get()));
                    String[] hits = {Motions.BLADE_1, Motions.BLADE_2, Motions.BLADE_3, Motions.BLADE_RISE};
                    int[] when = {1, 8, 15, 32};
                    for (int i = 0; i < hits.length; i++) {
                        String hit = hits[i];
                        DelayedHits.later(when[i], () -> Motions.play(player, hit, 0));
                    }
                }),
                StationButton.action("tube", "Tube flight", "until Stop", player -> Motions.play(player, Motions.TUBE, 0)),
                StationButton.action("glide", "Glider", "until Stop", player -> Motions.play(player, Motions.GLIDE, 0)),
                StationButton.action("plane", "Paper plane", "until Stop", player -> Motions.play(player, Motions.PLANE, 0)),
                StationButton.action("stop", "Stop", "back to normal", Motions::stop));
    }
}
