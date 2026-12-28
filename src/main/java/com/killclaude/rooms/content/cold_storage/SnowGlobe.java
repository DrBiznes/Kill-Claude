package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.enemy.Asks.many;
import static com.killclaude.enemy.Asks.one;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.SkaterEntity;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.WoolStand;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Snow Globe, Cold Storage's landmark building branch on {@code wide_spot} (92, 62, -14)
 * (docs/layers/cold_storage/README.md §4a).
 *
 * <p>The music box in the foot ({@link MusicBox}), a fight in the garden, the house, and a second fight that begins when a shake brings
 * the shelf down which leads to the attic. From the lookout over the pond the party jumps down to The Skater.
 *
 * <p>A 50-block glass ball on a wooden music-box foot. Turning the brass shake key rumbles for 1.5 s,
 * tosses loose enemies 6 blocks up, cycles the snow drifts through three ground plans (lifting players
 * safely onto rising drifts), and knocks The Skater upside down when shaken mid-jump.
 */
public final class SnowGlobe {
    private SnowGlobe() {}

    public static final String ID = "snow_globe";
    private static final int COOLDOWN_TICKS = 400; // 20 s
    private static final int RUMBLE_TICKS = 30;    // 1.5 s

    private static final class GlobeState {
        int plan;
        long readyAt;
        boolean shaking;
        SkaterEntity boss;
    }

    private static final WeakHashMap<LiveSite, GlobeState> STATES = new WeakHashMap<>();

    static void build(Site site, Sculpt s) {
        Plot p = ColdStorage.plot("wide_spot");
        int cx = p.x(), cy = p.y(), cz = p.z(); // (92, 62, -14)
        int footFeet = cy + 1;                  // 63
        int floorY = cy + 9;                    // 71
        int floorFeet = floorY + 1;             // 72
        double r = 24.0;

        // 1. Dark wood & gold cylindrical foot (hollow inside for Room 1: The Foot)
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r, cy, cy + 1), Mix.of(Blocks.BLACK_CONCRETE));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 0.5, cy + 2, cy + 6), Mix.of(Blocks.DARK_OAK_PLANKS));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r + 0.2, cy + 7, cy + 8), Mix.of(Blocks.GOLD_BLOCK));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 0.8, floorY, floorY), Mix.of(Blocks.SNOW_BLOCK));

        // Hollow out Room 1 (The Foot) at y = 63..69
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 19.0, footFeet, cy + 7), Mix.of(Blocks.AIR));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 19.5, cy, cy), Mix.of(Blocks.SPRUCE_PLANKS));
        // Warm floor lamps in the foot
        for (int dx : new int[] {-10, 0, 10}) {
            for (int dz : new int[] {-8, 8}) {
                s.set(cx + dx, cy, cz + dz, Blocks.OCHRE_FROGLIGHT);
            }
        }

        // West entrance arch facing approach (61, 63, -14)
        int doorX = cx - 23; // 69
        s.clear(doorX - 3, footFeet, cz - 2, doorX + 6, footFeet + 4, cz + 2);
        s.box(doorX - 3, cy, cz - 3, doorX + 6, cy, cz + 3, Blocks.SPRUCE_PLANKS);
        Frost.lamp(s, doorX - 3, footFeet, cz - 4);
        Frost.lamp(s, doorX - 3, footFeet, cz + 4);
        s.set(doorX, footFeet + 5, cz, Blocks.OCHRE_FROGLIGHT);

        // Register building branch door, slot, arrivals, label, and building volume
        Halls.gate(site, s, "gate_" + ID, doorX, footFeet, cz, Direction.WEST, true);
        site.slots.add(ID);
        site.arrival("gate_" + ID, doorX - 4.5, footFeet, cz + 0.5, 90);
        site.arrival("in_" + ID, doorX + 2.5, footFeet, cz + 0.5, -90);
        site.labels.put("gate_" + ID, new Vec3(doorX - 1.5, footFeet + 6, cz + 0.5));
        site.buildings.put(ID, new Site.Building(ID,
                List.of(box(cx - 24, cy, cz - 24, cx + 24, cy + 44, cz + 24)),
                box(doorX - 2, footFeet, cz - 2, doorX - 1, footFeet + 2, cz + 2)));

        // Room 1 music-box crank + wide stair rising from the foot (y=63) up to the globe floor (y=72)
        for (int step = 0; step < 9; step++) {
            int sx = cx - 14 + step;
            s.box(sx, footFeet + step, cz - 2, sx, footFeet + step, cz + 2, Blocks.SPRUCE_PLANKS);
            s.clear(sx, footFeet + step + 1, cz - 2, sx, footFeet + step + 6, cz + 2);
        }
        // Clear landing opening through the globe floor above the stair
        s.clear(cx - 9, floorY, cz - 2, cx - 4, floorY + 5, cz + 2);

        MusicBox.build(site, s, new BlockPos(cx, footFeet, cz), cy + 7);
        // Shut while there is a fight up there.
        site.door("globe_hatch", cx - 14, floorY, cz - 2, cx - 7, floorY, cz + 2, Blocks.SPRUCE_PLANKS.defaultBlockState(), false);

        // 2. Glass dome shell rising from y = 71 to y = 105
        double domeY = cy + 19.0;
        Sdf domeShell = Sdf.sphere(cx + 0.5, domeY, cz + 0.5, r).shell(1.35)
                .and(Sdf.box(cx - 26, floorY, cz - 26, cx + 26, cy + 45, cz + 26));
        s.fill(domeShell, (x, y, z, seed, depth) -> {
            double frost = Noise.at(922, x / 5.0, y / 5.0, z / 5.0);
            return (frost > 0.72 ? Blocks.WHITE_STAINED_GLASS : Blocks.GLASS).defaultBlockState();
        });

        // 3. Flat snowy globe floor + central ice pond (never blue ice!) + warm flush lights
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 1.5, floorY, floorY), Frost.SNOW);
        // Re-carve headroom above every stair step (cx - 14..cx - 6) while keeping each step solid!
        for (int step = 0; step < 9; step++) {
            int sx = cx - 14 + step;
            s.box(sx, footFeet + step, cz - 2, sx, footFeet + step, cz + 2, Blocks.SPRUCE_PLANKS);
            s.clear(sx, footFeet + step + 1, cz - 2, sx, floorY + 5, cz + 2);
        }
        for (int x = cx - 12; x <= cx + 12; x++) {
            for (int z = cz - 4; z <= cz + 12; z++) {
                if (Math.hypot(x - cx, z - (cz + 4)) <= 10.0) {
                    s.set(x, floorY, z, Blocks.PACKED_ICE);
                }
            }
        }
        for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI * 2.0 / 12.0;
            s.set(cx + (int) Math.round(Math.cos(ang) * 16), floorY, cz + (int) Math.round(Math.sin(ang) * 16), Blocks.OCHRE_FROGLIGHT);
        }

        // 4. Three ground-plan snow drift stages (cycled by shaking the globe!)
        site.stage("globe_plan_1", o -> {
            drift(o, cx - 12, floorFeet, cz + 9, 4, 3);
            drift(o, cx + 12, floorFeet, cz + 9, 4, 3);
        });
        site.stage("globe_plan_2", o -> {
            drift(o, cx - 13, floorFeet, cz - 7, 4, 3);
            drift(o, cx + 13, floorFeet, cz - 5, 4, 3);
            drift(o, cx, floorFeet, cz + 16, 4, 2);
        });
        site.stage("globe_plan_3", o -> {
            drift(o, cx - 6, floorFeet, cz + 14, 4, 3);
            drift(o, cx + 14, floorFeet, cz + 3, 4, 3);
        });

        // 5. Central brass shake key at (cx, floorFeet, cz - 6) (in easy reach of the whole pond!)
        int kx = cx, kz = cz - 6;
        s.set(kx, floorFeet, kz, Blocks.GOLD_BLOCK);
        s.set(kx, floorFeet + 1, kz, Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        site.interacts.add(new Site.Interact("globe_shake_key", new BlockPos(kx, floorFeet + 1, kz),
                (live, player) -> triggerShake(live, cx, floorFeet, cz)));

        // 6. The house on the north side: a warm room, an attic, and a lookout over the pond.
        int hx = cx, hz = cz - 14;
        house(site, s, hx, floorFeet, hz);
        site.onSetup.add(live -> {
            if (!live.facts().has(ID, "shelf")) shelf(live, hx, floorFeet, hz, false);
        });

        // 7. Gated wool stand inside the cottage's back alcove (opened when The Skater is defeated)
        s.clear(hx - 2, floorFeet, hz - 4, hx + 2, floorFeet + 3, hz - 4);
        Halls.gate(site, s, "cage_" + ID, hx, floorFeet, hz - 4, Direction.SOUTH, true);
        // A closed shed that sticks out of the back of the globe, on brackets: the ball is too narrow there for the whole stand.
        for (int down = 1; down <= 5; down++) s.box(hx - 4, floorY - down, hz - 14 + 2 * down, hx + 4, floorY - down, hz - 5, Blocks.SPRUCE_PLANKS);
        s.box(hx - 4, floorY, hz - 14, hx + 4, floorFeet + 7, hz - 5, Blocks.SPRUCE_PLANKS);
        s.clear(hx - 3, floorFeet, hz - 13, hx + 3, floorFeet + 6, hz - 5);
        s.set(hx, floorFeet + 7, hz - 7, Blocks.OCHRE_FROGLIGHT);
        WoolStand.build(site, s, ID, hx, floorFeet, hz - 10, Direction.SOUTH);

        // 8. Boss fight: The Skater on the pond in front of the house (center cx, floorFeet, cz + 4)
        List<Site.Spawn> bossSpawns = List.of(
                ground(cx - 8, floorFeet, cz + 4), ground(cx + 8, floorFeet, cz + 4),
                ground(cx, floorFeet, cz + 11), ground(cx, floorFeet, cz - 2));
        List<Site.Spawn> all = List.of(
                ground(cx - 14, floorFeet, cz + 6), ground(cx + 14, floorFeet, cz - 1), ground(cx - 5, floorFeet, cz + 9),
                ground(cx + 6, floorFeet, cz + 12), ground(cx + 9, floorFeet, cz + 5), ground(cx + 3, floorFeet, cz + 17));
        site.fights.add(new Site.Fight("globe_garden", box(cx - 4, floorFeet, cz - 3, cx + 14, floorFeet + 5, cz + 14),
                List.of("globe_hatch"), List.of("globe_house"), all, 8, 1, false, null, null));
        // Whoever brings the shelf down starts it.
        site.fights.add(new Site.Fight("globe_whiteout", box(-999, floorFeet, -999, -998, floorFeet, -998),
                List.of("globe_hatch"), List.of("globe_attic"), all, 14, 2, false, null, null)
                .wave(many(Tag.FODDER, Tag.GROUND)).wave(many(Tag.FODDER, Tag.GROUND), one(Tag.SHOOTER, Tag.GROUND)));
        // It waits until the party stands in the lookout.
        site.fights.add(new Site.Fight("globe_boss",
                box(hx - 4, floorFeet + 4, hz + 5, hx + 4, floorFeet + 7, hz + 6),
                List.of("globe_hatch"), List.of("cage_" + ID, "globe_lookout"), bossSpawns, 0, 1, true, null, null));

        site.bosses.put("globe_boss", new Site.Boss(
                EnemyEntities.SKATER.id(),
                new Vec3(cx + 0.5, floorFeet, cz + 4.5),
                (live, boss) -> {
                    SkaterEntity skater = (SkaterEntity) boss;
                    GlobeState st = state(live);
                    st.boss = skater;
                    live.openDoor("globe_lookout");
                    skater.setArena(new SkaterEntity.Arena() {
                        @Override
                        public Vec3 centre() {
                            return live.site.world(new Vec3(cx + 0.5, floorFeet, cz + 4.5));
                        }

                        @Override
                        public double radius() {
                            return 15.0;
                        }

                        @Override
                        public void readyKey() {
                            st.readyAt = 0;
                        }
                    });
                },
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.skater.round" + round)),
                player -> {}));

        site.arrival("boss_" + ID, hx + 0.5, floorFeet + 4, hz + 5.5, 0);
        site.mapInsides.add(box(cx - 24, cy, cz - 24, cx + 24, cy + 44, cz + 24));
    }

    private static GlobeState state(LiveSite live) {
        return STATES.computeIfAbsent(live, k -> new GlobeState());
    }

    private static void triggerShake(LiveSite live, int cx, int floorFeet, int cz) {
        GlobeState st = state(live);
        long now = live.level.getGameTime();
        if (st.shaking || now < st.readyAt) return;
        st.shaking = true;
        st.readyAt = now + COOLDOWN_TICKS;

        Vec3 mid = live.site.world(new Vec3(cx + 0.5, floorFeet + 2, cz + 0.5));
        live.level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.RAVAGER_ROAR, SoundSource.BLOCKS, 1.4f, 0.55f);
        live.level.sendParticles(ParticleTypes.SNOWFLAKE, mid.x, mid.y, mid.z, 90, 14.0, 2.0, 14.0, 0.08);

        live.after(RUMBLE_TICKS, () -> {
            st.shaking = false;
            // 1. Cycle through the 3 snow-drift ground plans.
            if (st.plan > 0) live.unstage("globe_plan_" + st.plan);
            st.plan = (st.plan % 3) + 1;
            live.stage("globe_plan_" + st.plan);

            // 2. Toss non-boss enemies 6 blocks up, lift any player inside a rising drift onto top, and check Skater!
            AABB globeBox = live.site.world(box(cx - 21, floorFeet - 1, cz - 21, cx + 21, floorFeet + 16, cz + 21));
            for (LivingEntity entity : live.level.getEntitiesOfClass(LivingEntity.class, globeBox, LivingEntity::isAlive)) {
                if (entity instanceof ServerPlayer player) {
                    // Lift safely out of any rising snow drift.
                    BlockPos feetPos = player.blockPosition();
                    if (!live.level.getBlockState(feetPos).isAir()) {
                        player.teleportTo(player.getX(), feetPos.getY() + 3.0, player.getZ());
                    }
                } else if (entity instanceof KcEnemy && !(entity instanceof BossEntity)) {
                    entity.setDeltaMovement(entity.getDeltaMovement().x, 1.05, entity.getDeltaMovement().z);
                    entity.hurtMarked = true;
                }
            }
            if (live.isCleared("globe_garden") && live.facts().has(ID, "house") && live.facts().mark(ID, "shelf")) {
                shelf(live, cx, floorFeet, cz - 14, true);
                live.start("globe_whiteout");
            }
            if (st.boss != null && st.boss.isAlive()) {
                st.boss.onGlobeShaken();
            }
            live.level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.1f, 0.7f);
            live.level.sendParticles(ParticleTypes.SNOWFLAKE, mid.x, mid.y + 4, mid.z, 140, 15.0, 4.0, 15.0, 0.12);
        });
    }

    /** Eleven by nine, two floors. The way up is a shelf that has yet to come down, and the lookout's front is glass until the boss is there. */
    private static void house(Site site, Sculpt s, int hx, int feet, int hz) {
        s.box(hx - 5, feet, hz - 4, hx + 5, feet + 7, hz + 4, Frost.TIMBER);
        s.clear(hx - 4, feet, hz - 3, hx + 4, feet + 2, hz + 3);
        s.box(hx - 4, feet + 3, hz - 3, hx + 4, feet + 3, hz + 3, Blocks.SPRUCE_PLANKS);
        s.clear(hx - 4, feet + 4, hz - 3, hx + 4, feet + 7, hz + 3);
        site.door("globe_house", hx - 1, feet, hz + 4, hx + 1, feet + 2, hz + 4, Blocks.DARK_OAK_PLANKS.defaultBlockState(), true);
        site.door("globe_attic", hx - 1, feet + 4, hz + 4, hx + 1, feet + 6, hz + 4, Blocks.DARK_OAK_PLANKS.defaultBlockState(), true);
        for (int side : new int[] {-1, 1}) s.box(hx + side * 3, feet + 1, hz + 4, hx + side * 3, feet + 2, hz + 4, Blocks.OCHRE_FROGLIGHT);
        for (int step = 0; step <= 4; step++) s.box(hx - 6, feet + 8 + step, hz - 5 + step, hx + 6, feet + 8 + step, hz + 5 - step, Blocks.SNOW_BLOCK);
        s.set(hx, feet + 8, hz, Blocks.OCHRE_FROGLIGHT);

        // Warm: a fire in a hearth, and its chimney.
        s.box(hx - 4, feet, hz + 1, hx - 4, feet + 2, hz + 3, Blocks.BRICKS);
        s.set(hx - 4, feet, hz + 2, Blocks.CAMPFIRE);
        s.set(hx - 4, feet + 1, hz + 2, Blocks.AIR);
        s.box(hx - 4, feet + 8, hz + 1, hx - 3, feet + 14, hz + 2, Blocks.BRICKS);
        for (int side : new int[] {-1, 1}) s.set(hx + side * 2, feet + 3, hz - 1, Blocks.OCHRE_FROGLIGHT);
        s.box(hx - 1, feet - 1, hz - 1, hx + 1, feet - 1, hz + 1, Blocks.RED_WOOL);
        site.supply("globe_house", hx - 3, feet, hz - 2, Direction.EAST, SupplyKind.SUPPLY);
        site.sensors.add(new Site.Sensor("globe_house", box(hx - 4, feet, hz - 3, hx + 4, feet + 2, hz + 2), true, 1000, live -> live.facts().mark(ID, "house"), null));

        // The shelf as it lies when it has come down: a stair of books into the attic.
        s.clear(hx + 3, feet + 3, hz, hx + 4, feet + 3, hz + 3);
        for (int step = 0; step < 3; step++) s.box(hx + 3, feet, hz + 2 - step, hx + 4, feet + step, hz + 2 - step, Blocks.BOOKSHELF);
        site.supply("globe_attic", hx - 3, feet + 4, hz - 2, Direction.EAST, SupplyKind.SUPPLY);

        // The lookout.
        s.box(hx - 5, feet + 3, hz + 5, hx + 5, feet + 3, hz + 7, Blocks.SPRUCE_PLANKS);
        s.clear(hx - 4, feet + 4, hz + 5, hx + 4, feet + 6, hz + 6);
        for (int side : new int[] {-5, 5}) {
            s.box(hx + side, feet + 4, hz + 5, hx + side, feet + 6, hz + 7, Blocks.GLASS);
            s.box(hx + side, feet, hz + 7, hx + side, feet + 2, hz + 7, Blocks.STRIPPED_SPRUCE_LOG);
        }
        s.box(hx - 5, feet + 7, hz + 5, hx + 5, feet + 7, hz + 7, Blocks.SPRUCE_PLANKS);
        s.set(hx, feet + 7, hz + 6, Blocks.OCHRE_FROGLIGHT);
        site.door("globe_lookout", hx - 4, feet + 4, hz + 7, hx + 4, feet + 6, hz + 7, Blocks.GLASS.defaultBlockState(), true);
        // Snow to land in.
        for (int side : new int[] {-3, 3}) s.box(hx + side - 1, feet, hz + 8, hx + side + 1, feet, hz + 9, Blocks.SNOW_BLOCK);
    }

    /** Up to the ceiling and against it, or down as a stair. */
    private static void shelf(LiveSite live, int hx, int feet, int hz, boolean down) {
        for (int x = hx + 3; x <= hx + 4; x++) for (int step = 0; step < 3; step++) for (int up = step + 1; up <= 3; up++) {
            live.set(new BlockPos(x, feet + up, hz + 2 - step), (down ? Blocks.AIR : Blocks.BOOKSHELF).defaultBlockState());
        }
        if (!down) return;
        BlockPos at = new BlockPos(hx + 3, feet + 2, hz + 1);
        live.sound(at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.6f, 0.7f);
        live.sound(at, SoundEvents.CHISELED_BOOKSHELF_PICKUP, 2, 0.6f);
    }

    private static void drift(Sculpt s, int cx, int y0, int cz, int radius, int height) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > radius) continue;
                int h = Math.max(1, (int) Math.round(height * (1.15 - d * d / (radius * radius))));
                for (int dy = 0; dy < h; dy++) {
                    s.set(cx + dx, y0 + dy, cz + dz, Blocks.SNOW_BLOCK);
                }
            }
        }
    }
}
