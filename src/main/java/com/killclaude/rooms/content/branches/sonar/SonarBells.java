package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.AnglerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Interactive bells for Sonar (docs/layers/cache/README.md §7d):
 * ringing sends an expanding sonar ring of light particles, chimes, dazes nearby enemies
 * for 1.5 s, and blinds The Angler if its shutter is open.
 */
final class SonarBells {
    private SonarBells() {}

    static void place(Site site, Sculpt s, String id, int x, int feet, int z, float pitch) {
        s.set(x, feet, z, Blocks.WAXED_CUT_COPPER);
        BlockPos pos = new BlockPos(x, feet + 1, z);
        s.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.BELL.defaultBlockState()
                .setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                .setValue(BellBlock.FACING, Direction.NORTH));
        site.interacts.add(new Site.Interact("sonar_bell_" + id, pos, (live, player) -> ring(live, pos, pitch)));
    }

    private static void ring(LiveSite live, BlockPos localPos, float pitch) {
        BlockPos worldPos = live.site.world(localPos);
        Vec3 centre = Vec3.atCenterOf(worldPos);
        live.level.playSound(null, worldPos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.8f, pitch);

        // Expanding sonar ring in 4 quick waves (lasts ~3 s visually).
        for (int step = 0; step < 5; step++) {
            final double radius = 3.0 + step * 3.2;
            live.after(step * 4, () -> {
                int pts = 24;
                for (int i = 0; i < pts; i++) {
                    double a = i * Math.PI * 2 / pts;
                    live.level.sendParticles(ParticleTypes.END_ROD,
                            centre.x + Math.cos(a) * radius, centre.y + 0.2, centre.z + Math.sin(a) * radius,
                            1, 0, 0, 0, 0);
                }
            });
        }

        // Daze nearby enemies for 1.5 s (30 ticks) and notify The Angler if present.
        AABB area = new AABB(centre, centre).inflate(18.0, 8.0, 18.0);
        for (KcEnemyEntity foe : live.level.getEntitiesOfClass(KcEnemyEntity.class, area)) {
            if (foe instanceof AnglerEntity angler) {
                angler.onBellRung(centre);
            } else {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4, false, true));
                live.level.sendParticles(ParticleTypes.GLOW, foe.getX(), foe.getY(0.8), foe.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
            }
        }
    }
}
