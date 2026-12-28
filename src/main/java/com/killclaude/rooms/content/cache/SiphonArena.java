package com.killclaude.rooms.content.cache;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.SiphonEntity;
import com.killclaude.rooms.level.Site;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The Siphon's top-basin boss wiring inside The Pump House (docs/layers/cache/README.md §7b). */
final class SiphonArena {
    private SiphonArena() {}

    static void build(Site site, String fight, Vec3 middle, double radius) {
        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.SIPHON.id(),
                middle,
                (live, boss) -> ((SiphonEntity) boss).setArena(new SiphonEntity.Arena() {
                    @Override
                    public Vec3 centre() {
                        return live.site.world(middle);
                    }

                    @Override
                    public double radius() {
                        return radius;
                    }
                }),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.siphon.round" + round)),
                player -> {}));
    }
}
