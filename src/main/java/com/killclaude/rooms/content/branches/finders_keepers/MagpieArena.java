package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EvictorEntity;
import com.killclaude.enemy.boss.MagpieEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Magpie's vault arena wiring (docs/layers/cache/README.md §7c):
 * scatters GoldenThings around the vault for the Magpie to grab, lets players push them
 * into its dive landing, and sends Evictor thieves in round 2.
 */
final class MagpieArena {
    private MagpieArena() {}

    static void build(Site site, String fight, Vec3 middle, double radius, List<BlockPos> holes) {
        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.MAGPIE.id(),
                middle.add(0, 3, 4),
                (live, boss) -> ((MagpieEntity) boss).setArena(new Vault(live, middle, radius, holes)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.magpie.round" + round)),
                player -> {}));
    }

    private static final class Vault implements MagpieEntity.Arena {
        private final LiveSite live;
        private final Vec3 middle;
        private final double radius;
        private final List<BlockPos> holes;
        private final List<ItemEntity> gold = new ArrayList<>();

        Vault(LiveSite live, Vec3 middle, double radius, List<BlockPos> holes) {
            this.live = live;
            this.middle = middle;
            this.radius = radius;
            this.holes = holes;
        }

        @Override
        public Vec3 centre() {
            return live.site.world(middle);
        }

        @Override
        public double radius() {
            return radius;
        }

        @Override
        public void stockGold(int round) {
            gold.removeIf(e -> !e.isAlive() || e.isRemoved());
            int want = round >= 3 ? 3 : 5;
            for (int i = gold.size(); i < want; i++) {
                double ang = i * Math.PI * 2 / want + round * 0.7;
                double dist = 6.0 + (i % 2) * 3.5;
                Vec3 at = centre().add(Math.cos(ang) * dist, 0.5, Math.sin(ang) * dist);
                ItemEntity item = GoldenThings.put(live.level, GoldenThings.ALL.get(i % GoldenThings.ALL.size()).get(), at);
                item.addTag(TreasureHeist.GOLDEN_TAG);
                gold.add(item);
            }
        }

        @Override
        public boolean grabGoldNear(Vec3 at, double range) {
            double r2 = range * range;
            Iterator<ItemEntity> it = gold.iterator();
            while (it.hasNext()) {
                ItemEntity item = it.next();
                if (!item.isAlive() || item.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (item.position().distanceToSqr(at) <= r2) {
                    item.discard();
                    it.remove();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void dropGoldAt(Vec3 at) {
            ItemEntity item = GoldenThings.put(live.level, GoldenThings.ALL.get(gold.size() % GoldenThings.ALL.size()).get(), at);
            item.addTag(TreasureHeist.GOLDEN_TAG);
            gold.add(item);
        }

        @Override
        public void sendThieves() {
            if (holes.isEmpty()) return;
            List<Vec3> worldHoles = holes.stream().map(h -> Vec3.atBottomCenterOf(live.site.world(h))).toList();
            BlockPos spawn = holes.get(live.level.random.nextInt(holes.size()));
            EvictorEntity thief = EnemyEntities.EVICTOR.get().create(live.level);
            if (thief == null) return;
            Vec3 pos = Vec3.atBottomCenterOf(live.site.world(spawn));
            thief.moveTo(pos.x, pos.y, pos.z, 0, 0);
            thief.steal(worldHoles, item -> gold.remove(item));
            live.level.addFreshEntity(thief);
        }
    }
}
