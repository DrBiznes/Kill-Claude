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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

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
        site.bosses.put(fight, new Site.Boss(EnemyEntities.JACK.id(), middle, (live, boss) -> {
            JackEntity jack = (JackEntity) boss;
            // For the playground: straight to the round that was asked for.
            if (live.memory().remove("practise_round") instanceof Integer round) jack.prepare(1, round);
            jack.setArena(new Room(live, middle, ids));
        },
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

        @Override
        public @Nullable String crateOf(UUID body) {
            for (String id : ids) if (body.equals(live.bodyId(id))) return id;
            return null;
        }

        @Override
        public boolean isHeld(String crate) {
            UUID id = live.bodyId(crate);
            return id != null && GrabController.isHeld(id);
        }

        @Override
        public @Nullable ServerPlayer thrower(String crate) {
            UUID id = live.bodyId(crate);
            return id == null ? null : PhysicsDamage.creditor(live.level, id);
        }

        @Override
        public void offer(String crate) {
            UUID id = live.bodyId(crate);
            if (id != null) GrabController.offer(live.level, id);
        }

        @Override
        public void letGo(String crate) {
            UUID id = live.bodyId(crate);
            if (id != null) GrabController.drop(live.level, id);
        }

        @Override
        public JackEntity.@Nullable Marker marker(String crate) {
            UUID id = live.bodyId(crate);
            AABB blocks = id == null ? null : SableBridge.blocks(live.level, id);
            return blocks == null ? null : new JackEntity.Marker(id, BlockPos.containing(blocks.getCenter()));
        }
    }
}
