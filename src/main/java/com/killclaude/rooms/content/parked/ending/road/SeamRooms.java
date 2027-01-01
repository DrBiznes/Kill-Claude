package com.killclaude.rooms.content.parked.ending.road;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How the seam behaves in each of the three rooms. They stand still while nobody is near. */
final class SeamRooms {
    private SeamRooms() {}

    private abstract static class Room extends Show {
        protected final Seam seam;
        /** Where each player last stood on ground that both versions have. */
        private final Map<UUID, Vec3> firm = new HashMap<>();

        Room(LiveSite live, Seam.Plan plan) {
            super(live);
            this.seam = new Seam(live, plan);
        }

        /** @param here everybody alive in the room or right in front of it */
        abstract void run(List<ServerPlayer> here);

        @Override
        protected boolean play() {
            Seam.Plan p = seam.plan;
            AABB near = site.site.world(Site.box(p.x0 - 6, p.y0 - 20, p.z0 - 9, p.x1 + 6, p.y1 + 20, p.z1 + 9));
            List<ServerPlayer> here = site.playersHere().stream().filter(one -> !one.isSpectator() && near.contains(one.position())).toList();
            if (here.isEmpty()) return false;
            run(here);
            here.forEach(this::footing);
            return false;
        }

        /** Whoever falls comes back to ground that is there in both versions. */
        private void footing(ServerPlayer player) {
            if (player.onGround() && !player.isPassenger()) {
                BlockPos under = player.getOnPos().subtract(site.site.origin);
                boolean stays = true;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                    BlockPos p = under.offset(x, 0, z);
                    stays &= !seam.changes(p) && site.site.volume.isFull(p.getX(), p.getY(), p.getZ());
                }
                if (stays) firm.put(player.getUUID(), player.position());
            }
            Vec3 back = firm.get(player.getUUID());
            if (back == null) return;
            site.safeAt(player, back);
            // Before the pit gets them, which would hurt: here the ground is taken away, so a fall costs only the way.
            if (player.getY() - site.site.origin.getY() > LongWay.HIGH - 9) return;
            site.run.teleport(player, back, player.getYRot());
            site.level.playSound(null, BlockPos.containing(back), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.8f);
        }

        @Override
        public void end() {
            seam.end();
            super.end();
        }
    }

    /** Room 1: it goes to the far end and comes back, at a walk. Claude's side is behind it. */
    static final class WalkWithIt extends Room {
        private static final double SPEED = 4.0 / 20;
        /** Ticks it rests at the near end, and at the far one: there the last bridge goes from its far end, so whoever waited for all of it needs time to walk it. */
        private static final int WAITS = 24, WAITS_FAR = 70;
        private int rested;

        WalkWithIt(LiveSite live, Seam.Plan plan) {
            super(live, plan);
        }

        @Override
        void run(List<ServerPlayer> here) {
            Seam.Plan p = seam.plan;
            if (seam.rests() && ++rested > (seam.goal() == p.low() ? WAITS_FAR : WAITS)) {
                rested = 0;
                seam.send(seam.goal() > (p.low() + p.high()) / 2.0 ? p.low() : p.high() + 1);
            }
            seam.tick(SPEED);
        }
    }

    /** Room 2: it goes where a plate sends it, and back to the middle a while after the last one was left. */
    static final class Plates extends Room {
        private static final double SPEED = 9.0 / 20;
        /** Long enough for somebody alone to get from the plate over the gap. */
        private static final int HOLDS = 160;
        private final Set<BlockPos> down = new HashSet<>();
        private int left;

        Plates(LiveSite live, Seam.Plan plan) {
            super(live, plan);
        }

        @Override
        void run(List<ServerPlayer> here) {
            boolean claude = false, grok = false;
            for (TwoVersions.Plate plate : TwoVersions.PLATES) {
                BlockPos f = plate.feet();
                AABB on = site.site.world(Site.box(f.getX() - 1, f.getY(), f.getZ() - 1, f.getX() + 1, f.getY() + 1, f.getZ() + 1));
                boolean pressed = here.stream().anyMatch(p -> on.contains(p.position().add(0, 0.1, 0)));
                if (pressed) {
                    if (plate.claude()) claude = true;
                    else grok = true;
                }
                if (pressed ? down.add(f) : down.remove(f)) site.sound(f, pressed ? SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON : SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF, 1f, plate.claude() ? 1.1f : 0.7f);
            }
            Seam.Plan p = seam.plan;
            // With one of each it stays as it is, so that nobody loses the ground because a friend steps somewhere.
            if (claude != grok) seam.send(claude ? p.high() + 1 : p.low());
            if (claude || grok) left = HOLDS;
            else if (left > 0 && --left == 0) seam.send(p.start);
            seam.tick(SPEED);
        }
    }

    /** Room 3: it never rests, and Grok's enemies are only real where the world is his. */
    static final class BothSides extends Room {
        private static final double SPEED = 5.0 / 20;
        private boolean cleared;

        BothSides(LiveSite live, Seam.Plan plan) {
            super(live, plan);
        }

        @Override
        void run(List<ServerPlayer> here) {
            Seam.Plan p = seam.plan;
            if (site.isCleared(TwoVersions.FIGHT)) {
                // Won: all of it is Claude's.
                if (!cleared) seam.send(p.high() + 1);
                cleared = true;
            } else if (site.fighting(TwoVersions.FIGHT) && seam.rests()) {
                // Once each way all of it is his: whoever was thrown against a wall is real then too, or the gate would never open.
                seam.send(seam.goal() > 0 ? p.low() : p.high() - 4);
            }
            seam.tick(SPEED);
            AABB room = site.site.world(Site.box(p.x0 - 1, p.y0 - 1, p.z0 - 4, p.x1 + 1, p.y1 + 6, p.z1 + 4));
            for (KcEnemyEntity enemy : site.level.getEntitiesOfClass(KcEnemyEntity.class, room)) if (enemy.isAlive()) real(enemy, !seam.claude(enemy.position().subtract(Vec3.atLowerCornerOf(site.site.origin))));
        }

        /** On Claude's side they are a shimmer: they stand still, hurt nobody and can't be hurt. */
        private void real(KcEnemyEntity enemy, boolean real) {
            if (enemy.isNoAi() == real) {
                enemy.setNoAi(!real);
                enemy.setInvulnerable(!real);
                enemy.setInvisible(!real);
                Vec3 at = enemy.getBoundingBox().getCenter();
                site.level.sendParticles(real ? ParticleTypes.SMOKE : ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 14, 0.4, 0.5, 0.4, 0.02);
            } else if (!real && t % 4 == 0) {
                Vec3 at = enemy.getBoundingBox().getCenter();
                site.level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 6, enemy.getBbWidth() / 2, enemy.getBbHeight() / 3, enemy.getBbWidth() / 2, 0);
                site.level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, enemy.getBbWidth() / 2, enemy.getBbHeight() / 3, enemy.getBbWidth() / 2, 0);
            }
        }
    }
}
