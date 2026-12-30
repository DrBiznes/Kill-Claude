package com.killclaude.rooms.content.sandbox.hidden.high_noon;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BrainFreezeEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sun.SunRoom;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** What Brain Freeze's fight needs of High Noon's last yard (docs/BOSSES.md §36): its light, its mirrors, and a sun that goes from one to the other. */
final class BrainFreezeArena {
    private BrainFreezeArena() {}

    /**
     * @param fight  the fight it takes the place of the waves in
     * @param sun    the id of the {@link SunRoom}. Its holes are all open to begin with
     * @param middle of the floor, at foot height. Level coordinates
     */
    static void build(Site site, String fight, String sun, Vec3 middle, double radius) {
        site.bosses.put(fight, new Site.Boss(EnemyEntities.BRAIN_FREEZE.id(), middle.add(0, 0, 6),
                (live, boss) -> ((BrainFreezeEntity) boss).setArena(new Yard(live, SunRoom.of(live, sun), middle, radius)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.brain_freeze.round" + round)), player -> {}));
    }

    private record Yard(LiveSite live, SunRoom sun, Vec3 middle, double radius) implements BrainFreezeEntity.Arena {
        @Override
        public Vec3 centre() {
            return live.site.world(middle);
        }

        @Override
        public boolean lit(Vec3 at) {
            return sun.lit(at);
        }

        @Override
        public int mirrors() {
            return sun.mirrors();
        }

        @Override
        public Vec3 mirror(int i) {
            return sun.mirrorAt(i);
        }

        @Override
        public boolean inSun(int mirror) {
            return sun.inSun(mirror);
        }

        @Override
        public boolean shines(int mirror) {
            return sun.isLit(mirror);
        }

        @Override
        public boolean frozen(int mirror) {
            return sun.isFrozen(mirror);
        }

        @Override
        public void freeze(int mirror, boolean ice) {
            sun.freeze(mirror, ice);
        }

        @Override
        public void scatter() {
            sun.reset();
        }

        @Override
        public void sunMoves(boolean moves) {
            if (moves) sun.openInstead(0);
            else for (int i = 0; i < sun.holes(); i++) sun.openToo(i);
        }

        @Override
        public void moveSun() {
            sun.openInstead((sun.openHole() + 1) % sun.holes());
        }
    }
}
