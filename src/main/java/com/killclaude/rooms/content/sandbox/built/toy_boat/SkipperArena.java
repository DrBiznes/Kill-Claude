package com.killclaude.rooms.content.sandbox.built.toy_boat;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.SkipperEntity;
import com.killclaude.physics.deck.TippingDeck;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** What the Skipper's fight needs of the main deck (docs/BOSSES.md §28): how it tips now, and a swell. Deck and fight belong to The Toy Boat. */
final class SkipperArena {
    private SkipperArena() {}

    /**
     * @param fight  the fight it takes the place of the waves in
     * @param deck   the id of the {@link TippingDeck}
     * @param middle of the level deck, where the mast stands, at foot height. Level coordinates
     */
    static void build(Site site, String fight, String deck, Vec3 middle, double halfLength, double halfWidth) {
        site.bosses.put(fight, new Site.Boss(EnemyEntities.SKIPPER.id(), middle.add(7, 0, 0),
                (live, boss) -> ((SkipperEntity) boss).setArena(new Deck(live, TippingDeck.of(live, deck), middle, halfLength, halfWidth)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.skipper.round" + round)), player -> {}));
    }

    private record Deck(LiveSite live, TippingDeck deck, Vec3 middle, double halfLength, double halfWidth) implements SkipperEntity.Arena {
        @Override
        public Vec3 centre() {
            return live.site.world(middle);
        }

        @Override
        public List<Vec3> masts() {
            return List.of(Vec3.ZERO);
        }

        @Override
        public double tilt() {
            return deck.tilt();
        }

        @Override
        public void swell(double degrees) {
            deck.swell(degrees);
        }

        @Override
        public Vec3 onDeck(Vec3 level) {
            return deck.onDeck(level.subtract(live.site.world(Vec3.ZERO)));
        }
    }
}
