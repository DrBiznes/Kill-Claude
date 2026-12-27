package com.killclaude.rooms.content.sandbox;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.onboarding.Onboarding;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 2, The Sandbox (docs/layers/sandbox/README.md).
 *
 * <p>A new hidden branch is an entry in {@link #OWN} and its text: any of the four doors can lead to it. One that stands on
 * the map is an entry there and a {@code Layer.Spot} ({@code tall} or {@code hollow}), built from {@link Sandbox#build}.
 */
public final class SandboxLayer {
    private SandboxLayer() {}

    /** The two crossed with the Hookshot. */
    public static final List<Wing> HOOKS = List.of(
            new Wing("garbage_collection", GarbageCollection::build, EnemyEntities.SWEEPER.id(), Blocks.BROWN_WOOL, 0xB07A4A,
                    "The inside of a sandcastle. Every anchor crumbles once somebody hangs on it and falls as a weight. Boss: the Sweeper, opened by dropping weights on it."),
            new Wing("pull_request", PullRequest::build, EnemyEntities.STACKER.id(), Blocks.RED_WOOL, 0xE0574A,
                    "A wall of drawers. Pull them out by their orange handles with the Hookshot and walk on them. Boss: the Stacker, whose stack is pulled out from under it."));

    private static final List<Wing> OWN = HOOKS;

    /** On loan from layer 1, so that three doors can open. Each goes when one of its own comes: four hidden ones are enough. */
    private static final List<Wing> BORROWED = Onboarding.LAYER.branches().stream().filter(wing -> List.of("containment", "load_test").contains(wing.id())).toList();

    public static final Layer LAYER = new Layer("sandbox", List.of(), (map, buildings) -> Sandbox.build(),
            Stream.concat(OWN.stream(), BORROWED.stream()).toList(),
            // On loan too, until The Sandbox has a final boss of its own.
            Onboarding.LAYER.finals());
}
