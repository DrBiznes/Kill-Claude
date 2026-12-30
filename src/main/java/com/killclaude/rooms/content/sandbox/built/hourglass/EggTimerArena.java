package com.killclaude.rooms.content.sandbox.built.hourglass;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.EggTimerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sand.SandGlass;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * What the Egg Timer's fight needs of the upper glass (docs/BOSSES.md §26): its sand, and its wheels. Glass, ring, wheels and
 * fight belong to the Hourglass.
 */
public final class EggTimerArena {
    private EggTimerArena() {}

    /**
     * @param fight  the fight it takes the place of the waves in
     * @param sand   the id of the {@link SandGlass} it stands on
     * @param middle over the neck, feet on the lowest sand. Level coordinates, like everything here
     * @param radius from there to the wall while the glass is full
     * @param perch  where it stands once it is free, feet on the full glass
     */
    public static void build(Site site, String fight, String sand, Vec3 middle, double radius, Vec3 perch) {
        site.bosses.put(fight, new Site.Boss(EnemyEntities.EGG_TIMER.id(), perch.lerp(middle, 0.6).with(net.minecraft.core.Direction.Axis.Y, perch.y),
                (live, boss) -> enter(live, boss, sand, middle, radius, perch),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.egg_timer.round" + round)), player -> {},
                List.of(List.of(KcIds.TOKEN, KcIds.TOKEN), List.of(EnemyEntities.PING.id(), EnemyEntities.PING.id(), KcIds.TOKEN), List.of(EnemyEntities.POP_UP.id(), EnemyEntities.POP_UP.id()))));
    }

    private static void enter(LiveSite live, BossEntity boss, String sand, Vec3 middle, double radius, Vec3 perch) {
        SandGlass glass = SandGlass.of(live, sand);
        EggTimerEntity timer = (EggTimerEntity) boss;
        boss.setPerch(live.site.world(perch));
        glass.hands(true);
        // Put back after its chunk slept, it starts on a full glass like any other time.
        if (glass.height() < glass.top()) glass.run(glass.top(), 60);
        glass.onWheel((player, wheel) -> {
            if (!timer.wheel()) live.level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_HIT, player.getSoundSource(), 1f, 0.6f);
        });
        timer.setArena(new EggTimerEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(middle);
            }

            @Override
            public double radius() {
                return radius;
            }

            @Override
            public double floor() {
                return centre().y + glass.height();
            }

            @Override
            public void run(boolean out, int ticks) {
                glass.run(out ? 0 : glass.top(), ticks);
            }

            @Override
            public void done() {
                glass.onWheel(null);
                glass.hands(false);
                live.run.say(Component.translatable("killclaude.boss.egg_timer.free"));
            }
        });
    }
}
