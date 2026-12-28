package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

/**
 * The lake arena (0, 60, 0), the monument, the ship's bell, and the ice-breaking finale for
 * The Thermostat (docs/layers/cold_storage/README.md §2–§3).
 *
 * <p>Promise to every final boss: middle (0, 0), radius 26, floor 60 (feet 61), flat snow over
 * packed ice, no piers, open sky, 9+ clear above. The breaking ring stays strictly outside r = 26
 * (26.5..34.0) so The Thermostat's floor layer is untouched.
 */
final class ColdArena {
    private ColdArena() {}

    static final int FLOOR = ColdStorage.LAKE;
    static final int FEET = FLOOR + 1;
    private static final int BELL_Z = 21;
    /** 6 seconds (120 ticks) for fountain sink + three staged breaking rings before the boss arrives. */
    private static final int BREAK_DELAY = 120;
    private static final int FLOES = 19;
    /** How often the ship puffs once it is free. */
    private static final int PUFFS = 60;

    static void build(Site site, Sculpt s) {
        underIceShape(s);
        warmLights(s);
        Monument.build(site, s, 0, FEET, 0);
        fountainJets(s);
        shipBell(site, s);
        woolStages(site);
        fight(site);
    }

    /** Dark silhouette of The Thermostat under clear non-melting glass around the monument (§3). */
    private static void underIceShape(Sculpt s) {
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x, z);
                if (d <= 12.5) {
                    s.set(x, FLOOR - 3, z, Blocks.BLACK_CONCRETE);
                    s.set(x, FLOOR - 2, z, Blocks.BLACK_CONCRETE);
                    boolean shape = d <= 9.5 || (Math.abs(x) <= 2 && Math.abs(z) <= 11);
                    s.set(x, FLOOR - 1, z, shape ? Blocks.BLACK_CONCRETE : Blocks.DEEPSLATE_TILES);
                    s.set(x, FLOOR, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        s.set(4, FLOOR - 1, 3, Blocks.OCHRE_FROGLIGHT);
    }

    /** Warm flush floor lights in concentric rings so the entire arena snow floor has light >= 10 (§1 Rule 3). */
    private static void warmLights(Sculpt s) {
        int[][] lightRings = {{14, 10}, {21, 14}, {25, 16}};
        for (int[] ring : lightRings) {
            int rad = ring[0], count = ring[1];
            for (int k = 0; k < count; k++) {
                double a = k * Math.PI * 2.0 / count;
                int fx = (int) Math.round(Math.cos(a) * rad);
                int fz = (int) Math.round(Math.sin(a) * rad);
                s.set(fx, FLOOR, fz, Blocks.OCHRE_FROGLIGHT);
            }
        }
    }

    /** Three arching pale-ice fountain jets rising above the monument (cleared when the finale begins). */
    private static void fountainJets(Sculpt s) {
        double[] angles = {-Math.PI / 2.0, Math.PI / 6.0, 5.0 * Math.PI / 6.0};
        for (double a : angles) {
            double ca = Math.cos(a), sa = Math.sin(a);
            Vec3 p0 = new Vec3(0.5 + ca * 1.2, FEET + 6.5, 0.5 + sa * 1.2);
            Vec3 p1 = new Vec3(0.5 + ca * 4.5, FEET + 9.0, 0.5 + sa * 4.5);
            Vec3 p2 = new Vec3(0.5 + ca * 7.5, FEET + 6.0, 0.5 + sa * 7.5);
            s.fill(Sdf.tube(0.6, p0, p1, p2), Mix.of(Blocks.PACKED_ICE));
        }
    }

    /** The ship's bell suspended on a spruce gallows at the south edge of the floe (cleared when the finale starts). */
    private static void shipBell(Site site, Sculpt s) {
        for (int x : new int[] {-4, 3}) {
            s.box(x, FEET, BELL_Z, x, FEET + 4, BELL_Z, Blocks.SPRUCE_LOG);
        }
        BlockState beam = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -5; x <= 4; x++) s.set(x, FEET + 3, BELL_Z, beam);
        for (int x : new int[] {-2, 1}) {
            s.set(x, FEET + 2, BELL_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        for (int x = -1; x <= 0; x++) {
            s.set(x, FEET + 2, BELL_Z, Blocks.BELL.defaultBlockState()
                    .setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                    .setValue(BellBlock.FACING, Direction.NORTH));
            site.interacts.add(new Site.Interact("finale_bell_" + (x + 1), new BlockPos(x, FEET + 2, BELL_Z),
                    (live, player) -> live.run.ringBell(player)));
        }
        site.examBell = new BlockPos(0, FEET + 2, BELL_Z);
        s.sign(4, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.cold_storage.bell", 4);
    }

    /**
     * What each wool does (§2):
     * 1st wool: ship's flag goes up on the bridge mast and warm deck lights come on.
     * 2nd wool: cracks run round the arena edge (r = 26..34) and the ship's horn sounds.
     */
    private static void woolStages(Site site) {
        site.stage("wool_1", o -> {
            for (int dx = 0; dx <= 5; dx++) {
                o.set(8 + dx, FLOOR + 41, -60, dx < 3 ? Blocks.RED_WOOL : Blocks.GOLD_BLOCK);
                if (dx < 4) o.set(8 + dx, FLOOR + 40, -60, Blocks.RED_WOOL);
            }
            for (int x = -30; x <= 30; x += 10) {
                o.set(x, FLOOR + 11, -50, Blocks.OCHRE_FROGLIGHT);
            }
        });
        site.stage("wool_2", o -> {
            for (int x = -34; x <= 34; x++) {
                for (int z = -34; z <= 34; z++) {
                    double r = Math.hypot(x, z);
                    if (r > ColdStorage.ARENA + 0.5 && r <= ColdStorage.ARENA_EDGE - 0.5) {
                        if (z > 0 && Math.abs(x) <= 2) continue;
                        double angle = Math.atan2(z, x);
                        boolean radial = Math.abs(Math.sin(angle * 6)) < 0.08;
                        boolean ring = Math.abs(r - 30.0) < 0.65;
                        if (radial || ring) {
                            o.set(x, FLOOR, z, Blocks.BLUE_ICE);
                        }
                    }
                }
            }
        });
        site.onWool = (live, count) -> {
            if (count == 1) {
                live.stage("wool_1");
            } else if (count == 2) {
                live.stage("wool_2");
                horn(live);
            }
        };
    }

    private static void fight(Site site) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 22), FEET, (int) Math.floor(Math.sin(a) * 22)));
        }
        for (int i = 0; i < 4; i++) {
            site.examSpawns.add(air(i % 2 == 0 ? 15 : -16, FEET + 9, i < 2 ? 15 : -16));
        }
        int r = ColdStorage.ARENA;
        site.examTrigger = box(-r, FEET, -r, r - 1, FEET + 8, r - 1);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), ColdStorage.ARENA, 0, new Vec3(0.5, FEET, -35.5));

        // Stage 0: sink fountain jets, clear bell frame, flatten the entire r <= 26 floor for The Thermostat.
        site.stage("arena_clear", o -> {
            for (int x = -13; x <= 13; x++) {
                for (int z = -13; z <= 13; z++) {
                    // As far as the clear ice over the shape goes, or a ring of it stays and looks like a ditch.
                    if (Math.hypot(x, z) <= 12.5) {
                        if (Math.hypot(x, z) <= 10.5) o.clear(x, FEET, z, x, FEET + 11, z);
                        o.set(x, FLOOR, z, Blocks.SNOW_BLOCK);
                        o.set(x, FLOOR - 1, z, Blocks.PACKED_ICE);
                    }
                }
            }
            o.clear(-5, FEET, BELL_Z - 1, 5, FEET + 5, BELL_Z + 2);
        });

        // Stages 1–3: the outer ice ring (26.5..34.0) breaks into black water in three concentric steps (§3).
        site.stage("break_ring_1", o -> breakRing(o, 31.5, 34.2));
        site.stage("break_ring_2", o -> breakRing(o, 29.0, 31.5));
        site.stage("break_ring_3", o -> breakRing(o, 26.5, 29.0));

        // Post-win: gangways across the black water, south for the party and north for the Keeper, who goes to the ship.
        site.stage("win_bridge", o -> {
            for (int z = 26; z <= 35; z++) {
                for (int x = -2; x <= 2; x++) {
                    o.set(x, FLOOR, z, Blocks.SPRUCE_PLANKS);
                    o.set(x, FLOOR, -z, Blocks.SPRUCE_PLANKS);
                    o.clear(x, FEET, z, x, FEET + 2, z);
                    o.clear(x, FEET, -z, x, FEET + 2, -z);
                }
            }
            // Ship searchlights along the bridge deck
            for (int x = -12; x <= 12; x += 6) {
                o.set(x, FLOOR + 26, -54, Blocks.OCHRE_FROGLIGHT);
            }
        });

        site.examDelay = BREAK_DELAY;
        site.onExamStart = ColdArena::start;
        site.onExamWon = ColdArena::won;
    }

    private static void breakRing(Sculpt o, double rMin, double rMax) {
        int lim = (int) Math.ceil(rMax);
        for (int x = -lim; x <= lim; x++) {
            for (int z = -lim; z <= lim; z++) {
                double d = Math.hypot(x, z);
                if (d > rMin && d <= rMax) {
                    o.set(x, FLOOR - 2, z, Blocks.BLACK_CONCRETE);
                    o.set(x, FLOOR - 1, z, Blocks.WATER);
                    o.set(x, FLOOR, z, Blocks.WATER);
                    o.clear(x, FEET, z, x, FEET + 2, z);
                    floe(o, x, z);
                }
            }
        }
    }

    /** What is left of the ring: pieces that have tipped, one side out of the water and the other under it. Nobody gets onto them. */
    private static void floe(Sculpt o, int x, int z) {
        for (int k = 0; k < FLOES; k++) {
            double turn = (k + 0.35 * Math.sin(k * 7.3)) * 2 * Math.PI / FLOES, out = 30.4 + 1.6 * Math.sin(k * 4.1), wide = 1.7 + 0.8 * Math.abs(Math.sin(k * 2.7));
            double dx = x + 0.5 - Math.cos(turn) * out, dz = z + 0.5 - Math.sin(turn) * out;
            if (Math.hypot(dx, dz) > wide) continue;
            double up = dx * Math.cos(k * 5.0) + dz * Math.sin(k * 5.0);
            if (up > wide * 0.45) o.set(x, FEET, z, Blocks.SNOW_BLOCK);
            if (up > -wide * 0.35) o.set(x, FLOOR, z, up > wide * 0.45 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK);
            o.set(x, FLOOR - 1, z, Blocks.PACKED_ICE);
            return;
        }
    }

    private static void start(LiveSite live) {
        horn(live);
        live.clearMonument();
        live.stage("arena_clear");
        // Nobody is dropped: move everyone onto the r <= 22 floe before the outer ring breaks.
        hold(live, false);

        live.after(20, () -> {
            live.stage("break_ring_1");
            crackEffects(live, 33.0);
        });
        live.after(50, () -> {
            live.stage("break_ring_2");
            crackEffects(live, 30.2);
        });
        live.after(80, () -> {
            live.stage("break_ring_3");
            crackEffects(live, 27.8);
            horn(live);
        });
        live.after(BREAK_DELAY + 10, () -> keepIn(live));
    }

    private static void won(LiveSite live) {
        live.stage("win_bridge");
        horn(live);
        steam(live, PUFFS);
    }

    /** The ship is free, and steams from its funnel for as long as somebody is likely to look (§3). */
    private static void steam(LiveSite live, int left) {
        Vec3 funnel = live.site.world(new Vec3(18, FLOOR + 39, -60));
        live.level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, funnel.x, funnel.y, funnel.z, left == PUFFS ? 40 : 6, 1.2, left == PUFFS ? 4 : 0.5, 1.2, 0.03);
        if (left > 0) live.after(20, () -> steam(live, left - 1));
    }

    private static void horn(LiveSite live) {
        Vec3 at = live.site.world(new Vec3(0, FLOOR + 20, -60));
        live.level.playSound(null, at.x, at.y, at.z,
                SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.BLOCKS, 4.0f, 0.55f);
    }

    private static void crackEffects(LiveSite live, double radius) {
        Vec3 mid = live.site.world(new Vec3(0, FEET, 0));
        live.level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2.5f, 0.55f);
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI * 2.0 / 16.0;
            Vec3 p = live.site.world(new Vec3(Math.cos(a) * radius, FEET + 0.4, Math.sin(a) * radius));
            live.level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 10, 0.6, 0.4, 0.6, 0.08);
            live.level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 0.5, p.z, 8, 0.6, 0.4, 0.6, 0.06);
        }
    }

    /**
     * Keeps players on the floe. Falling into the black water ring (26.5..35) costs 1.5 hearts (3.0)
     * and puts you back on the floe so nobody has to swim (§3).
     */
    private static void hold(LiveSite live, boolean hurtOnWater) {
        for (ServerPlayer player : live.playersHere()) {
            if (player.isSpectator()) continue;
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            boolean inWaterRing = r > ColdStorage.ARENA + 0.2 && r <= ColdStorage.ARENA_EDGE + 1.5 && at.y <= FEET + 0.2;
            if (r < ColdStorage.ARENA - 0.3 && at.y > FEET - 2) continue;
            if (hurtOnWater && inWaterRing) {
                player.hurt(live.level.damageSources().freeze(), 3.0f);
                live.level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.2f, 0.8f);
            }
            double scale = r < 1e-3 ? 0 : 22.0 / r;
            live.run.teleport(player, live.site.world(new Vec3(at.x * scale, FEET, at.z * scale)), player.getYRot());
        }
    }

    private static void keepIn(LiveSite live) {
        if (!live.fighting()) return;
        hold(live, true);
        live.after(5, () -> keepIn(live));
    }
}
