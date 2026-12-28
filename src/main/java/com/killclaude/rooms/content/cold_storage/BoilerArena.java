package com.killclaude.rooms.content.cold_storage;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BoilerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Connects {@link BoilerEntity} to Thaw's Room 6 (boiler room with central freeze/thaw pool and two levers). */
final class BoilerArena {
    private BoilerArena() {}

    static final int POOL_Z = 254;
    static final int POOL_R = 8;
    static final int ROOM_R = 16;

    static void build(Site site, String fight, Vec3 spawn) {
        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.BOILER.id(),
                spawn,
                (live, boss) -> {
                    Room room = new Room(live);
                    ((BoilerEntity) boss).setArena(room);
                    live.facts().mark("boiler_room", "active");
                    ACTIVE.put(live, room);
                },
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.boiler.round" + round)),
                player -> {}));
    }

    private static final java.util.WeakHashMap<LiveSite, Room> ACTIVE = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<LiveSite, Boolean> IDLE_THAWED = new java.util.WeakHashMap<>();

    static void flipLever(LiveSite live, int leverIndex) {
        Room room = ACTIVE.get(live);
        if (room == null) {
            boolean thawed = !IDLE_THAWED.getOrDefault(live, false);
            IDLE_THAWED.put(live, thawed);
            if (thawed) live.stage("r6_thawed");
            else live.unstage("r6_thawed");
            show(live, !thawed);
            return;
        }
        room.flipByPlayer(leverIndex);
    }

    private static void show(LiveSite live, boolean cold) {
        live.set(Thaw.BOSS_LEVER_NORTH, PoolBlocks.lever(net.minecraft.core.Direction.SOUTH, cold));
        live.set(Thaw.BOSS_LEVER_SOUTH, PoolBlocks.lever(net.minecraft.core.Direction.NORTH, cold));
    }

    private static final class Room implements BoilerEntity.Arena {
        private final LiveSite live;
        private boolean frozen;
        private final long[] hotUntil = new long[2];

        Room(LiveSite live) {
            this.live = live;
        }

        void flipByPlayer(int leverIndex) {
            long now = live.level.getGameTime();
            if (leverIndex >= 0 && leverIndex < 2 && now < hotUntil[leverIndex]) {
                Vec3 c = centre();
                live.level.playSound(null, c.x, c.y + 1, c.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.5f);
                return;
            }
            setFrozen(!frozen);
        }

        @Override
        public Vec3 centre() {
            return live.site.world(new Vec3(0.5, Thaw.FEET, POOL_Z + 0.5));
        }

        @Override
        public double poolRadius() {
            return POOL_R;
        }

        @Override
        public double roomRadius() {
            return ROOM_R;
        }

        @Override
        public boolean isFrozen() {
            return frozen;
        }

        @Override
        public void setFrozen(boolean next) {
            this.frozen = next;
            if (next) live.unstage("r6_thawed");
            else live.stage("r6_thawed");
            show(live, next);
            Vec3 c = centre();
            live.level.playSound(null, c.x, c.y + 1, c.z,
                    next ? SoundEvents.GLASS_PLACE : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.4f, next ? 1.2f : 0.85f);
            live.level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1.0, c.z, 30, 4.0, 0.5, 4.0, 0.03);
        }

        @Override
        public void heatLever(int index, int ticks) {
            if (index < 0 || index >= 2) return;
            hotUntil[index] = live.level.getGameTime() + ticks;
            BlockPos leverPos = index == 0 ? Thaw.BOSS_LEVER_NORTH : Thaw.BOSS_LEVER_SOUTH;
            Vec3 w = live.site.world(Vec3.atCenterOf(leverPos));
            live.level.sendParticles(ParticleTypes.FLAME, w.x, w.y + 0.6, w.z, 18, 0.3, 0.4, 0.3, 0.03);
        }

        @Override
        public void crackIce(Vec3 at, int ticks) {
            BlockPos center = BlockPos.containing(at).below();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = center.offset(dx, 0, dz);
                    if (live.level.getBlockState(p).is(Blocks.PACKED_ICE)) {
                        live.level.setBlock(p, Blocks.WATER.defaultBlockState(), 3);
                        live.after(ticks, () -> {
                            if (frozen && live.level.getBlockState(p).is(Blocks.WATER)) {
                                live.level.setBlock(p, Blocks.PACKED_ICE.defaultBlockState(), 3);
                            }
                        });
                    }
                }
            }
        }
    }
}
