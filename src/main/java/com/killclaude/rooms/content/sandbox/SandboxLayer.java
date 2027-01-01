package com.killclaude.rooms.content.sandbox;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.sandbox.built.hourglass.Hourglass;
import com.killclaude.rooms.content.sandbox.built.pyramid.Pyramid;
import com.killclaude.rooms.content.sandbox.built.toy_boat.ToyBoat;
import com.killclaude.rooms.content.sandbox.hidden.garbage_collection.GarbageCollection;
import com.killclaude.rooms.content.sandbox.hidden.high_noon.HighNoon;
import com.killclaude.rooms.content.sandbox.hidden.pull_request.PullRequest;
import com.killclaude.rooms.content.sandbox.hidden.toy_chest.ToyChest;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 2, The Sandbox (docs/layers/sandbox/README.md).
 *
 * <p>A new hidden branch is an entry in {@link #OWN} and its text: any of the four doors can lead to it. One that stands on
 * the map is an entry there and a {@code Layer.Spot} ({@code tall_spot} or {@code wide_spot}), built from {@link Sandbox#build}.
 */
public final class SandboxLayer {
    private SandboxLayer() {}

    /** The two crossed with the Hookshot. */
    public static final List<Wing> HOOKS = List.of(
            new Wing("garbage_collection", GarbageCollection::build, EnemyEntities.SWEEPER.id(), Blocks.BROWN_WOOL, 0xB07A4A,
                    "The inside of a sandcastle. Every anchor crumbles once somebody hangs on it and falls as a weight. Boss: the Sweeper, opened by dropping weights on it."),
            new Wing("pull_request", PullRequest::build, EnemyEntities.STACKER.id(), Blocks.RED_WOOL, 0xE0574A,
                    "A wall of drawers. Pull them out by their orange handles with the Hookshot and walk on them. Boss: the Stacker, pulled off its pile from up on the drawers in its walls."));

    /** Those on its landmark spots, two for the wide one. */
    public static final List<Wing> LANDMARKS = List.of(
            new Wing(Hourglass.ID, null, EnemyEntities.EGG_TIMER.id(), Blocks.WHITE_WOOL, 0xF4EAD2,
                    "An hourglass as tall as a tower. You fight on sand that runs out under you; wheels fill it and lift you again. Boss: the Egg Timer, stuck in the neck when it stands on the ring as the sand goes."),
            new Wing(ToyBoat.ID, null, EnemyEntities.SKIPPER.id(), Blocks.BLUE_WOOL, 0x4F7FE0,
                    "A toy boat as big as a ship. Its decks tip to the heavier side; barrels, enemies and players slide, and whoever goes overboard is out or put back. Boss: the Skipper, open when it slides into the mast."),
            Pyramid.WING);

    private static final Wing HIGH_NOON = new Wing("high_noon", HighNoon::build, EnemyEntities.BRAIN_FREEZE.id(), Blocks.LIGHT_GRAY_WOOL, 0xC9C2B4,
            "A yard at noon. Sunlight burns everybody in it, shade is safe. Shutters, a turning parasol and mirrors move the light, so players cook enemies in it. Boss: Brain Freeze, an ice lolly in a block of ice that sunlight melts.");

    private static final Wing TOY_CHEST = new Wing("toy_chest", ToyChest::build, EnemyEntities.JACK.id(), Blocks.GREEN_WOOL, 0x6FA84A,
            "The inside of a toy box. With Tool Use players grab, carry and throw crates: onto plates, into a bin that lifts them, over their heads as a roof against marbles, on a floor with holes, at enemies. Boss: Jack, a jack-in-the-box. He throws their crate back, they catch it and throw it again before a clock runs out.");

    public static final Layer LAYER = new Layer("sandbox", List.of(new Spot("tall_spot", List.of(Hourglass.ID)), new Spot("wide_spot", List.of(ToyBoat.ID, Pyramid.ID))), Sandbox::build,
            Stream.of(LANDMARKS, HOOKS, List.of(HIGH_NOON, TOY_CHEST)).flatMap(List::stream).toList(), List.of(CastleArena.KING), SandboxLayer::mixed);

    /** At least one on the map, and at most one with the Hookshot. */
    private static boolean mixed(Collection<String> dealt) {
        return LANDMARKS.stream().anyMatch(wing -> dealt.contains(wing.id())) && HOOKS.stream().filter(wing -> dealt.contains(wing.id())).count() <= 1;
    }
}
