package com.killclaude.rooms.content.branches.rink;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.GoalkeeperEntity;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Connects {@link GoalkeeperEntity} to The Rink's Room 6 (50x28 full rink with a garage-sized goal,
 * two curling stones always on the ice, glowing goal lamp, and round-3 gliding goal + Tokens).
 */
final class GoalkeeperArena {
    private GoalkeeperArena() {}

    static final int GOAL_Z = 278;
    static final double GOAL_HALF = 6.5;
    static final BlockPos STONE_A = new BlockPos(-6, Rink.FEET, 244);
    static final BlockPos STONE_B = new BlockPos(6, Rink.FEET, 244);

    static void build(Site site, String fight, Vec3 spawn) {
        List<String> stoneIds = List.of("boss_stone_a", "boss_stone_b");
        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.GOALKEEPER.id(),
                spawn,
                (live, boss) -> ((GoalkeeperEntity) boss).setArena(new Room(live, stoneIds)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.goalkeeper.round" + round)),
                player -> {}));
    }

    private static final class Room implements GoalkeeperEntity.Arena {
        private final LiveSite live;
        private final List<String> stoneIds;
        private double goalX;
        private int lastTokenTick = -200;

        Room(LiveSite live, List<String> stoneIds) {
            this.live = live;
            this.stoneIds = stoneIds;
        }

        @Override
        public Vec3 goalCentre() {
            return live.site.world(new Vec3(goalX + 0.5, Rink.FEET, GOAL_Z + 0.5));
        }

        @Override
        public double goalHalfWidth() {
            return GOAL_HALF;
        }

        @Override
        public @Nullable Vec3 nearestStone(Vec3 from) {
            ensureStones();
            Vec3 best = null;
            double bestDist = Double.MAX_VALUE;
            for (String id : stoneIds) {
                SableBridge.Body body = SableBridge.info(live.level, live.bodyId(id));
                if (body == null) continue;
                double d = body.position().distanceToSqr(from);
                if (d < bestDist) {
                    bestDist = d;
                    best = body.position();
                }
            }
            return best;
        }

        @Override
        public boolean pollGoalScored() {
            ensureStones();
            Vec3 goal = goalCentre();
            for (int i = 0; i < stoneIds.size(); i++) {
                String id = stoneIds.get(i);
                UUID bodyId = live.bodyId(id);
                SableBridge.Body body = SableBridge.info(live.level, bodyId);
                if (body == null) continue;
                Vec3 pos = body.position();
                if (Math.abs(pos.x - goal.x) <= GOAL_HALF && pos.z >= goal.z - 1.5 && pos.z <= goal.z + 3.5) {
                    // Scored! Reset this stone back onto the faceoff dot after a brief beat.
                    SableBridge.remove(live.level, List.of(bodyId));
                    BlockPos respawn = i == 0 ? STONE_A : STONE_B;
                    live.after(20, () -> live.putBody(id, live.site.world(respawn),
                            RinkTuning.STONE_BLOCK.defaultBlockState(), RinkTuning.STONE_MASS));
                    live.level.playSound(null, goal.x, goal.y + 3, goal.z,
                            SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.5f, 1.2f);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean clearNearestStone(Vec3 from, Vec3 dir) {
            for (String id : stoneIds) {
                UUID bodyId = live.bodyId(id);
                SableBridge.Body body = SableBridge.info(live.level, bodyId);
                if (body == null) continue;
                if (body.position().distanceToSqr(from) < 10.0 * 10.0) {
                    Push.at(live.level, bodyId, body.position(), dir.scale(3.6), null);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void flashGoal(boolean lit) {
            if (lit) live.stage("goal_lamp_lit");
            else live.unstage("goal_lamp_lit");
        }

        @Override
        public void tickRound3(int tick) {
            // Goal glides slowly along the end board in round 3.
            goalX = Math.sin(tick * 0.025) * 4.5;
            if (tick % 8 == 0) {
                Vec3 g = goalCentre();
                live.level.sendParticles(ParticleTypes.FLAME, g.x - GOAL_HALF, g.y + 1.0, g.z, 2, 0.1, 0.5, 0.1, 0.01);
                live.level.sendParticles(ParticleTypes.FLAME, g.x + GOAL_HALF, g.y + 1.0, g.z, 2, 0.1, 0.5, 0.1, 0.01);
            }
            // Keep up to 2 Tokens skating in front of the goal (NEW_WORLD §3: 1-2 small enemies, not waves).
            if (tick - lastTokenTick >= 160) {
                lastTokenTick = tick;
                AABB rink = live.site.world(Site.box(-14, Rink.FEET, 232, 14, Rink.FEET + 6, 282));
                long tokens = live.level.getEntitiesOfClass(Mob.class, rink,
                        m -> m.isAlive() && BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).equals(KcIds.TOKEN)).size();
                if (tokens < 2) {
                    Mob token = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(live.level);
                    if (token != null) {
                        Vec3 at = live.site.world(new Vec3((tokens == 0 ? -4 : 4) + 0.5, Rink.FEET, 266.5));
                        token.moveTo(at.x, at.y, at.z);
                        live.level.addFreshEntity(token);
                    }
                }
            }
        }

        private void ensureStones() {
            for (int i = 0; i < stoneIds.size(); i++) {
                String id = stoneIds.get(i);
                UUID bodyId = live.bodyId(id);
                if (bodyId != null && SableBridge.exists(live.level, bodyId)) continue;
                BlockPos respawn = i == 0 ? STONE_A : STONE_B;
                live.putBody(id, live.site.world(respawn),
                        RinkTuning.STONE_BLOCK.defaultBlockState(), RinkTuning.STONE_MASS);
            }
        }
    }
}
