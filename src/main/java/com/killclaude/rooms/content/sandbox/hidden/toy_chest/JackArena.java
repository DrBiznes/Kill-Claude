package com.killclaude.rooms.content.sandbox.hidden.toy_chest;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** What Jack's fight needs of The Toy Chest's last room (docs/BOSSES.md §38): its loose crates, and the tool to throw them with. */
final class JackArena {
    private JackArena() {}

    /**
     * @param fight  the fight it takes the place of the waves in
     * @param crates what the ids of its crates begin with
     * @param middle of the floor, at foot height. Level coordinates
     */
    static void build(Site site, String fight, String crates, Vec3 middle) {
        List<String> ids = site.bodies.keySet().stream().filter(id -> id.startsWith(crates)).toList();
        site.bosses.put(fight, new Site.Boss(EnemyEntities.JACK.id(), middle, (live, boss) -> ((JackEntity) boss).setArena(new Room(live, middle, ids)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.jack.round" + round)), player -> {}));
    }

    private record Room(LiveSite live, Vec3 middle, List<String> ids) implements JackEntity.Arena {
        @Override
        public Vec3 centre() {
            return live.site.world(middle);
        }

        @Override
        public Map<String, Vec3> crates() {
            Map<String, Vec3> out = new LinkedHashMap<>();
            for (String id : ids) {
                SableBridge.Body body = SableBridge.info(live.level, live.bodyId(id));
                if (body != null && !GrabController.isHeld(body.id())) out.put(id, body.box().getCenter());
            }
            return out;
        }

        @Override
        public void steer(String crate, Vec3 velocity, double pull) {
            UUID id = live.bodyId(crate);
            if (id == null) return;
            PhysicsDamage.forget(id);
            SableBridge.steer(live.level, id, velocity, pull, true, 0.4);
        }

        @Override
        public double gravity() {
            return SableBridge.gravity(live.level).y;
        }
    }
}
