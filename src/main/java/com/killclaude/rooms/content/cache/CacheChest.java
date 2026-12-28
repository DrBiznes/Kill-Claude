package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Monument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

/**
 * The giant chest's lock (monument), ship's bell, staged lid opening, front ramp, cookie box,
 * and finale arena for The Collector (docs/layers/cache/README.md §2, §4; docs/BOSSES.md §42).
 *
 * <p>Arena promise: centre (0, 0), radius 26 clear, floor 48 (feet 49), dark oak planks,
 * no piers, open above once the lid lifts in three jerks. The Keeper walks out south over the ramp.
 */
final class CacheChest {
    private CacheChest() {}

    static final int FEET = Cache.MOUND + 1; // 49
    static final double ARENA_RADIUS = 26.0;
    private static final int BELL_X = 8, BELL_Z = 36;
    private static final int LID_Y0 = Cache.MOUND + 25; // 73
    private static final int LID_Y1 = Cache.MOUND + 39; // 87

    static void build(Site site, Sculpt s) {
        // Walkable south archway into the chest (widens into the ramp when the finale starts).
        for (int x = -4; x <= 4; x++) {
            for (int z = 28; z <= 33; z++) {
                s.set(x, Cache.MOUND, z, Blocks.DARK_OAK_PLANKS);
                for (int y = FEET; y <= FEET + 7; y++) {
                    s.set(x, y, z, Sculpt.AIR);
                }
            }
        }
        // Decorative treasure mounds tucked strictly against the outer chest walls (outside radius 26).
        for (int[] corner : new int[][] {{-28, -26}, {28, -26}, {-28, 26}, {28, 26}}) {
            s.box(corner[0] - 2, FEET, corner[1] - 2, corner[0] + 2, FEET + 1, corner[1] + 2, Blocks.GOLD_BLOCK);
            s.set(corner[0], FEET + 2, corner[1], Blocks.RAW_GOLD_BLOCK);
        }

        // Full monument (3 sockets, 12 hour marks, flower beds, sun) inside the chest; cleared when the finale starts.
        Monument.build(site, s, 0, FEET, 0);

        // Ship's bell beside the lock to start the finale.
        s.box(BELL_X - 1, FEET, BELL_Z, BELL_X - 1, FEET + 3, BELL_Z, Blocks.DARK_OAK_LOG);
        s.box(BELL_X + 1, FEET, BELL_Z, BELL_X + 1, FEET + 3, BELL_Z, Blocks.DARK_OAK_LOG);
        BlockState beam = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = BELL_X - 1; x <= BELL_X + 1; x++) s.set(x, FEET + 3, BELL_Z, beam);
        s.set(BELL_X, FEET + 2, BELL_Z, Blocks.BELL.defaultBlockState()
                .setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                .setValue(BellBlock.FACING, Direction.SOUTH));
        BlockPos bellPos = new BlockPos(BELL_X, FEET + 2, BELL_Z);
        site.interacts.add(new Site.Interact("finale_bell", bellPos, (live, player) -> live.run.ringBell(player)));
        site.examBell = bellPos;
        s.set(BELL_X + 2, FEET, BELL_Z, Blocks.DARK_OAK_FENCE);
        s.set(BELL_X + 2, FEET + 1, BELL_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        s.sign(BELL_X + 2, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.cache_bell", 4);

        wools(site);

        // Finale floor, trigger, spawns.
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8.0 + i * Math.PI / 4.0;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 21), FEET, (int) Math.floor(Math.sin(a) * 21)));
        }
        for (int i = 0; i < 4; i++) {
            site.examSpawns.add(air(i % 2 == 0 ? 14 : -14, FEET + 9, i < 2 ? 14 : -14));
        }
        int r = (int) ARENA_RADIUS;
        // As far as the bell: whoever rings it stands outside the chest, and a ring counts only from in here. hold() brings them in.
        site.examTrigger = box(-r, FEET, -r, r - 1, FEET + 8, BELL_Z + 3);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), ARENA_RADIUS, 0, new Vec3(0.5, FEET, 38.5));

        // The floor the last fight needs, where the monument stood.
        site.stage("arena_clear", o -> {
            int wide = Monument.RADIUS;
            o.clear(-wide, FEET, -wide, wide, FEET + Monument.HEIGHT, wide);
            // The lamps under the lid hang on nothing once it is open.
            for (int y = LID_Y0 - 4; y < LID_Y0; y++) for (int x = -28; x <= 28; x++) for (int z = -26; z <= 26; z++) if (site.volume.at(x, y, z).is(Blocks.OCHRE_FROGLIGHT)) o.set(x, y, z, Sculpt.AIR);
            o.box(-wide, Cache.MOUND, -wide, wide, Cache.MOUND, wide, Blocks.DARK_OAK_PLANKS);
        });

        // Three-jerk lid opening stages (each clears a third of the lid so the sun shines straight in).
        site.stage("lid_open_1", o -> o.clear(-33, LID_Y0, 11, 33, LID_Y1, 31));
        site.stage("lid_open_2", o -> o.clear(-33, LID_Y0, -10, 33, LID_Y1, 10));
        site.stage("lid_open_3", o -> o.clear(-33, LID_Y0, -31, 33, LID_Y1, -11));

        // Front ramp falls outward when the chest opens.
        site.stage("front_ramp", o -> {
            o.clear(-6, FEET, 29, 6, FEET + 10, 33);
            for (int x = -6; x <= 6; x++) {
                for (int z = 29; z <= 35; z++) {
                    o.set(x, Cache.MOUND, z, Math.abs(x) == 6 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
                }
            }
        });

        // Front closes behind the party during the Collector fight.
        site.stage("chest_shut", o -> {
            for (int x = -6; x <= 6; x++) {
                for (int y = FEET; y <= FEET + 10; y++) {
                    o.set(x, y, 31, Math.abs(x) == 6 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
                }
            }
        });

        // After the win: a small box in the middle with cookies ("for whoever comes").
        site.stage("cookie_box", o -> {
            o.box(-1, FEET, -1, 1, FEET, 1, Blocks.DARK_OAK_PLANKS);
            o.set(0, FEET + 1, 0, Sculpt.facing(Blocks.CHEST, Direction.SOUTH));
            o.sign(2, FEET, 1, Direction.SOUTH, "killclaude.sign.cache_cookies", 3);
        });

        site.examDelay = 60;
        site.onExamStart = CacheChest::startFight;
        site.onExamWon = CacheChest::afterWin;
    }

    /** Each wool turns a key. With the first, the front chains pull tight; with the second, the lock falls off and gold light comes out under the lid. */
    private static void wools(Site site) {
        for (int i = 0; i < 2; i++) {
            int x = i == 0 ? -5 : 5;
            site.stage("key_" + (i + 1), o -> {
                o.box(x - 1, FEET + 13, 32, x + 1, FEET + 15, 32, Blocks.OCHRE_FROGLIGHT);
                o.box(x, FEET + 10, 32, x, FEET + 12, 32, Blocks.OCHRE_FROGLIGHT);
            });
        }
        site.stage("chains_tight", o -> {
            for (int x : new int[] {-30, 30}) for (int side = -1; side <= 1; side += 2) for (int y = LID_Y0 + 14; y <= LID_Y0 + 30; y++) o.set(x + side, y, 28, y % 2 == 0 ? Blocks.CHAIN : Blocks.WAXED_CUT_COPPER);
        });
        site.stage("lock_falls", o -> {
            o.box(-9, FEET + 7, 32, 9, FEET + 19, 32, Sculpt.AIR);
            // It lies on the mound beside the way in, face up.
            for (int x = -30; x <= -12; x++) for (int z = 34; z <= 37; z++) if (Math.hypot(x, z) < 45) o.set(x, FEET, z, x == -21 && z < 37 || Math.abs(x + 21) == 5 && z == 35 ? Blocks.DEEPSLATE_BRICKS : Blocks.GOLD_BLOCK);
            // The lid stands open by a crack.
            for (int x = -28; x <= 28; x++) if (Math.abs(Math.abs(x) - 16) > 1 && Math.abs(x) > 2) o.box(x, LID_Y0, 29, x, LID_Y0 + 1, 31, x % 3 == 0 ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : Sculpt.AIR);
        });
        site.onWool = (live, count) -> {
            if (count > 2) return;
            live.stage("key_" + count);
            if (count == 1) {
                live.stage("chains_tight");
                live.sound(new BlockPos(0, LID_Y0, 28), SoundEvents.CHAIN_PLACE, 3, 0.5f);
            } else {
                live.stage("lock_falls");
                live.sound(new BlockPos(-20, FEET, 35), SoundEvents.ANVIL_LAND, 2, 0.5f);
                live.sound(new BlockPos(0, LID_Y0, 28), SoundEvents.CHAIN_BREAK, 3, 0.6f);
            }
        };
    }

    private static void startFight(LiveSite live) {
        live.clearMonument();
        live.stage("arena_clear");
        // When the finale starts, the tide goes low by itself and stays there.
        CacheTide.of(live).lowForGood();

        // Jerk 1 (t = 0): chains pull, dust falls, south third of lid opens + front ramp drops.
        jerk(live, "lid_open_1", 18, 0.7f);
        live.stage("front_ramp");

        // Jerk 2 (t = 18): middle third opens.
        live.after(18, () -> jerk(live, "lid_open_2", 0, 0.85f));

        // Jerk 3 (t = 36): north third opens -> sunlight floods the arena.
        live.after(36, () -> {
            jerk(live, "lid_open_3", -18, 1.0f);
            live.level.playSound(null, live.site.world(new BlockPos(0, FEET + 4, 0)),
                    SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2.0f, 0.9f);
        });

        // Pull party inside and close the front behind them just before the Collector arrives.
        live.after(50, () -> {
            hold(live);
            live.stage("chest_shut");
        });
        live.after(live.site.examDelay + 20, () -> keepIn(live));
    }

    private static void jerk(LiveSite live, String stage, int zBand, float pitch) {
        live.stage(stage);
        BlockPos soundAt = live.site.world(new BlockPos(0, LID_Y0, zBand));
        live.level.playSound(null, soundAt, SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.BLOCKS, 2.0f, pitch);
        live.level.playSound(null, soundAt, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.8f, pitch);
        for (int x = -24; x <= 24; x += 8) {
            Vec3 p = live.site.world(new Vec3(x, LID_Y0 - 2, zBand));
            live.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 8, 2.0, 1.0, 2.0, 0.03);
        }
    }

    private static void afterWin(LiveSite live) {
        live.unstage("chest_shut");
        live.stage("cookie_box");
        BlockPos chestPos = live.site.world(new BlockPos(0, FEET + 1, 0));
        if (live.level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, new ItemStack(Items.COOKIE, 16));
        }
    }

    private static void hold(LiveSite live) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < ARENA_RADIUS - 1 && at.y >= FEET - 1) continue;
            live.run.teleport(player, live.site.world(new Vec3(0.5, FEET, 20.5)), 180);
        }
    }

    private static void keepIn(LiveSite live) {
        if (!live.fighting()) return;
        hold(live);
        live.after(20, () -> keepIn(live));
    }
}
