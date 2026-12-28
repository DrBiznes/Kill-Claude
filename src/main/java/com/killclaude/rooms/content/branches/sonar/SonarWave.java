package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.AnglerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The sound of one room in Sonar (docs/layers/cache/README.md §7d). A bell sends out a ring of light that travels: what it has passed is
 * lit for {@link #LIT} ticks, and whatever listens hears it when it arrives and not before. A bell it reaches rings too, unless
 * it is wrapped in felt. The first hit takes the felt off. Server thread only.
 */
final class SonarWave {
    static final int LIT = 60;
    /** A bell that has just rung doesn't answer another one, or two of them would never stop. */
    private static final int QUIET = 100;
    private static final int GRID = 4;
    private static final BlockState FELT = Blocks.WHITE_WOOL.defaultBlockState(), BRIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12);

    private record Bell(BlockPos at, float pitch, BlockState block, Consumer<LiveSite> rung) {}

    private record Ear(BlockPos at, Consumer<LiveSite> hears) {}

    private final Site site;
    private final String id;
    private final AABB room;
    /** Blocks per tick, and how far it gets. */
    private final double speed, reach;
    private final Map<String, Bell> bells = new HashMap<>();
    private final List<Ear> ears = new ArrayList<>();

    /** What this run's room remembers: when each bell rang, and until when each cell is lit. */
    private static final class Heard {
        private final Map<BlockPos, Long> rang = new HashMap<>(), until = new HashMap<>();
    }

    /** @param room its inside, in blocks: from the first open one to the one after the last */
    SonarWave(Site site, String id, AABB room, double speed, double reach) {
        this.site = site;
        this.id = id;
        this.room = room;
        this.speed = speed;
        this.reach = reach;
        site.onSetup.add(live -> live.memory().put("sonar_wave_" + id, new Heard()));
    }

    // ---- Building ----------------------------------------------------------------------------------------

    /** A bell on a copper foot. */
    SonarWave bell(Sculpt s, String name, int x, int feet, int z, float pitch, boolean felt) {
        return bell(s, name, x, feet, z, pitch, felt, live -> {});
    }

    SonarWave bell(Sculpt s, String name, int x, int feet, int z, float pitch, boolean felt, Consumer<LiveSite> rung) {
        s.set(x, feet, z, Blocks.WAXED_CUT_COPPER);
        return add(s, name, new BlockPos(x, feet + 1, z), pitch, felt, BellAttachType.FLOOR, rung);
    }

    /** A bell under the ceiling. */
    SonarWave hanging(Sculpt s, String name, int x, int y, int z, float pitch, boolean felt, int ceiling) {
        s.box(x, y + 1, z, x, ceiling, z, Blocks.WAXED_CUT_COPPER);
        return add(s, name, new BlockPos(x, y, z), pitch, felt, BellAttachType.CEILING, live -> {});
    }

    private SonarWave add(Sculpt s, String name, BlockPos at, float pitch, boolean felt, BellAttachType hangs, Consumer<LiveSite> rung) {
        BlockState block = Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, hangs).setValue(BellBlock.FACING, Direction.NORTH);
        bells.put(name, new Bell(at, pitch, block, rung));
        s.set(at.getX(), at.getY(), at.getZ(), felt ? FELT : block);
        // One that hangs may only be in reach from a tile that isn't always there, so no check may ask who gets to it.
        if (hangs == BellAttachType.CEILING) site.onSetup.add(live -> live.onClick(at, player -> hit(live, name)));
        else site.interacts.add(new Site.Interact("sonar_" + id + "_" + name, at, (live, player) -> hit(live, name)));
        return this;
    }

    /** Something that listens: it is told when a ring gets to it. */
    void ear(BlockPos at, Consumer<LiveSite> hears) {
        ears.add(new Ear(at, hears));
    }

    // ---- In a run ----------------------------------------------------------------------------------------

    /** Ticks until the sound of this bell is there. */
    int delay(String bell, BlockPos to) {
        return (int) Math.round(Math.sqrt(bells.get(bell).at.distSqr(to)) / speed);
    }

    /** Wraps a bell up. */
    void felt(LiveSite live, String name) {
        BlockPos at = bells.get(name).at;
        live.set(at, FELT);
        live.sound(at, SoundEvents.WOOL_PLACE, 1.4f, 0.7f);
    }

    boolean wrapped(LiveSite live, String name) {
        return live.level.getBlockState(live.site.world(bells.get(name).at)).is(Blocks.WHITE_WOOL);
    }

    private void hit(LiveSite live, String name) {
        Bell bell = bells.get(name);
        if (!wrapped(live, name)) {
            ring(live, name);
            return;
        }
        live.set(bell.at, bell.block);
        live.sound(bell.at, SoundEvents.WOOL_BREAK, 1.4f, 0.8f);
        Vec3 at = live.site.world(Vec3.atCenterOf(bell.at));
        live.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.03);
    }

    private void ring(LiveSite live, String name) {
        Bell bell = bells.get(name);
        Heard heard = (Heard) live.memory().get("sonar_wave_" + id);
        long now = live.level.getGameTime();
        if (now - heard.rang.getOrDefault(bell.at, -999L) < 8) return;
        heard.rang.put(bell.at, now);
        live.level.playSound(null, live.site.world(bell.at), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.8f, bell.pitch);
        bell.rung.accept(live);
        light(live, bell, heard);
        for (Ear ear : ears) if (near(bell, ear.at)) live.after(delay(name, ear.at), () -> ear.hears.accept(live));
        for (Map.Entry<String, Bell> other : bells.entrySet()) {
            BlockPos at = other.getValue().at;
            if (at.equals(bell.at) || !near(bell, at)) continue;
            live.after(delay(name, at), () -> {
                if (wrapped(live, other.getKey())) {
                    live.sound(at, SoundEvents.WOOL_HIT, 2, 0.6f);
                    live.sound(at, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.5f, 0.6f);
                } else if (live.level.getGameTime() - heard.rang.getOrDefault(at, -999L) > QUIET) {
                    ring(live, other.getKey());
                }
            });
        }
        foes(live, name, bell);
    }

    private boolean near(Bell bell, BlockPos at) {
        return bell.at.distSqr(at) <= reach * reach;
    }

    /** The ring itself, and invisible lamps that burn behind it for a while. */
    private void light(LiveSite live, Bell bell, Heard heard) {
        for (int x = (int) room.minX + 2; x < room.maxX; x += GRID) for (int z = (int) room.minZ + 2; z < room.maxZ; z += GRID) {
            BlockPos at = new BlockPos(x, (int) room.minY + 1, z);
            if (!live.site.volume.isAir(x, at.getY(), z) || !near(bell, at)) continue;
            int there = (int) Math.round(Math.sqrt(bell.at.distSqr(at)) / speed);
            live.after(there, () -> {
                if (!live.level.getBlockState(live.site.world(at)).isAir()) return;
                heard.until.put(at, live.level.getGameTime() + LIT);
                live.set(at, BRIGHT);
            });
            live.after(there + LIT, () -> {
                if (live.level.getGameTime() >= heard.until.getOrDefault(at, 0L) && live.level.getBlockState(live.site.world(at)).is(Blocks.LIGHT)) live.set(at, Blocks.AIR.defaultBlockState());
            });
        }
        Vec3 middle = Vec3.atCenterOf(bell.at);
        double y = room.minY + 0.25;
        for (int t = 2; t * speed <= reach; t += 2) {
            double r = t * speed;
            live.after(t, () -> {
                int points = (int) (r * 6);
                for (int i = 0; i < points; i++) {
                    double a = i * Math.PI * 2 / points;
                    Vec3 p = new Vec3(middle.x + Math.cos(a) * r, y, middle.z + Math.sin(a) * r);
                    if (!room.contains(p)) continue;
                    Vec3 w = live.site.world(p);
                    live.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, w.x, w.y, w.z, 1, 0, 0, 0, 0);
                }
            });
        }
    }

    /** It dazes who it reaches and draws their outline, and The Angler gets it in the eye. */
    private void foes(LiveSite live, String name, Bell bell) {
        for (KcEnemyEntity foe : live.level.getEntitiesOfClass(KcEnemyEntity.class, live.site.world(room))) {
            double far = foe.position().distanceTo(live.site.world(Vec3.atCenterOf(bell.at)));
            if (far > reach) continue;
            if (foe instanceof AnglerEntity angler) {
                if (angler.onBellRung() && angler.round() >= 2) live.after(30, () -> felt(live, name));
                continue;
            }
            live.after((int) (far / speed), () -> {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4, false, true));
                foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, LIT, 0, false, false));
            });
        }
    }
}
