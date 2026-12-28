package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.AnglerEntity;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The Angler's basin-hall boss wiring in Sonar (docs/layers/cache/README.md §7d). */
final class AnglerArena {
    private AnglerArena() {}

    static void build(Site site, SonarWave bells, String fight, Vec3 middle, double radius) {
        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.ANGLER.id(),
                middle.add(0, 3, 4),
                (live, boss) -> ((AnglerEntity) boss).setArena(new AnglerEntity.Arena() {
                    @Override
                    public Vec3 centre() {
                        return live.site.world(middle);
                    }

                    @Override
                    public double radius() {
                        return radius;
                    }
                }),
                (live, round) -> {
                    // It has learnt what the bells do to it.
                    for (String bell : round == 1 ? List.of("west", "east") : List.of("west", "east", "north", "south")) bells.felt(live, bell);
                    live.run.say(Component.translatable("killclaude.boss.angler.round" + round));
                },
                player -> {}));
    }
}
