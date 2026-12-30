package com.killclaude.rooms.content.fine_print.built.paper_dragon;

import static com.killclaude.rooms.content.fine_print.built.paper_dragon.Coil.ramp;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Paper Dragon (docs/layers/fine_print/PAPER_DRAGON.md). A festival dragon lies asleep in a square coil round a court, among stacks of
 * loose sheets. You go in at the tail and walk up it, against its breath, to where it lies curled round its own head.
 */
public final class PaperDragon {
    private PaperDragon() {}

    public static final String ID = "paper_dragon";
    public static final BlockPos ORIGIN = new BlockPos(2048, 112, -384);
    static final int FEET = 1;
    /** From the middle of the court to the middle of the body. */
    static final int RING = 28;
    static final double LANTERN_MASS = 0.4;

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            PaperDragon::build,
            EnemyEntities.PAPER_DRAGON.id(),
            Blocks.RED_WOOL,
            0xC23A2E,
            "Inside a sleeping paper dragon that breathes. Breathing in, the floor lies flat. Breathing out, marked creases stand up as folds and a hot gust blows from the head down the body: it hurts and throws back whoever isn't behind a fold, enemies too, and flings loose lanterns. Boss: The Paper Dragon's own head, opened by standing behind the fold nearest its nose, which sends its breath back.");

    /** Card and paper, with the dragon's gold band round every door. */
    public static final Look PAPER = new Look() {
        {
            base = course = frieze = Mix.of(PaperBlocks.CARD_PALE.get());
            body = Mix.of(PaperBlocks.RICE.get());
            floor = border = Mix.of(PaperBlocks.CARD.get());
            dark = Mix.of(PaperBlocks.CARD.get());
            ceiling = roof = Mix.of(PaperBlocks.CARD_PALE.get());
            cover = Mix.of(PaperBlocks.CARD_PALE.get());
            pier = under = fill = rock = Mix.of(PaperBlocks.CARD_PALE.get());
            rim = Mix.of(PaperBlocks.BAND.get());
            deck = Mix.of(PaperBlocks.CARD.get());
            deckRim = Mix.of(PaperBlocks.BAND.get());
            light = PaperBlocks.SHADE.get().defaultBlockState();
            beam = shaft = jamb = stand = PaperBlocks.cane(Direction.Axis.Y);
            foot = head = frame = PaperBlocks.BAND.get().defaultBlockState();
            step = stair = Blocks.BIRCH_STAIRS;
            slab = Blocks.BIRCH_SLAB;
            heads = false;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % 6 == 3 && down > 1 ? light : shaft;
        }
    };

    /** The body of the level being built. */
    private static Coil body;

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x9A9E12D4A6L);
        site.mapInside = true;
        site.biome = Biomes.BIRCH_FOREST;
        Sculpt s = site.sculpt;
        s.look = PAPER;
        Coil coil = body = new Coil(FEET);

        // The tail, along the south: thin where you come in, and it grows.
        Coil.Stretch tail = coil.stretch(-14, RING, Direction.EAST, Direction.SOUTH, -1, 36, u -> 3.5 + 2.5 * ramp(u, 0, 20), u -> 3.5 + 2.5 * ramp(u, 0, 20), u -> 4.5 + 2 * ramp(u, 0, 20));
        // The ribs, along the east: it has swallowed something.
        Coil.Stretch ribs = coil.stretch(RING, 20, Direction.NORTH, Direction.EAST, -2, 42, u -> 6, u -> 6 + 6 * bump(u), u -> 6.5 + 2 * bump(u));
        // Two narrow necks along the north with the heart between them.
        Coil.Stretch chest = coil.stretch(20, -RING, Direction.WEST, Direction.NORTH, -2, 42, u -> 4, u -> 4, u -> 5);
        coil.chamber(0.5, -RING - 6.5, 13, 11, 3);
        // The belly, along the west.
        Coil.Stretch belly = coil.stretch(-RING, -20, Direction.SOUTH, Direction.WEST, -2, 42, u -> 6, u -> 6 + 2 * bump(u), u -> 7);
        for (int cx : new int[] {-RING, RING}) for (int cz : new int[] {-RING, RING}) coil.chamber(cx + 0.5, cz + 0.5, 7.5, 7, Coil.LIFT);

        Halls.lobby(site, s, -14, 51, FEET, Direction.NORTH, null);
        coil.build(s, -60, -64, 60, 44);
        Halls.corridor(s, -14, 30, -14, 41, FEET);
        tailTip(s);
        ground(s, coil);

        List<Breath.Lane> lanes = new ArrayList<>();
        lanes.add(tail(site, s, tail));
        lanes.add(ribs(site, s, ribs));
        lanes.add(heart(site, s, chest));
        lanes.add(belly(site, s, belly));
        Breath.author(site, lanes, FEET);
        lastRib(site, s);
        court(site, s);
        site.hints(ID)
                .step("ribs", live -> !live.isCleared("ribs"))
                .step("heart", live -> pumped(live) < 3, live -> new Object[] {String.valueOf(pumped(live))})
                .step("belly", live -> !live.isCleared("belly"))
                .step("boss", live -> !live.isCleared("boss"))
                .step("wool", live -> true);

        site.arrival("boss", -27.5, FEET, 28.5, -135);
        site.camera("far", -70, 46, 70, 0, 4, 0)
                .camera("far_north", 60, 40, -75, 0, 4, 0)
                .camera("above", 1, 110, 1, 0, 0, 0)
                .camera("court", -12, 3, 12, 6, 6, -14)
                .camera("tail", -12, 3, 28, 20, 3, 28)
                .camera("ribs", 28, 3, 17, 31, 4, -18)
                .camera("heart", 14, 4, -30, -4, 6, -36)
                .camera("heart_up", 0, 2, -24, 0, 9, -36)
                .camera("belly", -28, 3, -17, -30, 4, 18)
                .camera("last_rib", -30, 3, 24, -24, 3, 24)
                .camera("wool", 13, 3, 13, 18, 3, 18);
        return site;
    }

    // ---- Pieces every room uses --------------------------------------------------------------------------

    /**
     * A crease across a stretch, {@code u} blocks along it, wherever its floor is open between {@code w0} and {@code w1}. The cells from
     * {@code gap0} to {@code gap1} stay plain floor: there the fold has a gap, and the gust comes through.
     */
    private static Breath.Fold crease(Sculpt s, Coil.Stretch t, String id, int u, int w0, int w1, int gap0, int gap1, int when) {
        List<BlockPos> cells = new ArrayList<>();
        Direction.Axis line = t.out().getAxis();
        for (int w = w0; w <= w1; w++) {
            int x = t.x(u, w), z = t.z(u, w);
            if (w >= gap0 && w <= gap1 || !s.v.isAir(x, FEET, z) || !s.v.at(x, FEET - 1, z).is(PaperBlocks.CARD.get())) continue;
            s.set(x, FEET - 1, z, PaperBlocks.crease(line, false));
            cells.add(new BlockPos(x, FEET - 1, z));
        }
        return new Breath.Fold(id, cells, line, when);
    }

    /** A sheet of paper across the body with a door in it. */
    private static void screen(Site site, Sculpt s, Coil.Stretch t, String door, int u, boolean shut) {
        for (int w = -16; w <= 16; w++) for (int y = FEET; y <= FEET + 14; y++) {
            int x = t.x(u, w), z = t.z(u, w);
            if (!s.v.isAir(x, y, z) || !body.inside(x + 0.5, y + 0.5, z + 0.5)) continue;
            boolean cane = w == -3 || w == 3 || y == FEET + 5;
            s.set(x, y, z, cane ? PaperBlocks.cane(y == FEET + 5 ? t.out().getAxis() : Direction.Axis.Y) : PaperBlocks.RICE.get().defaultBlockState());
        }
        Halls.gate(site, s, door, t.x(u, 0), FEET, t.z(u, 0), t.head(), shut);
    }

    /** The inside of a stretch between two places along it, as a box of the level. */
    private static AABB inside(Coil.Stretch t, int u0, int u1, int w0, int w1, int high) {
        int xa = t.x(u0, w0), xb = t.x(u1, w1), za = t.z(u0, w0), zb = t.z(u1, w1);
        return Site.box(Math.min(xa, xb), FEET, Math.min(za, zb), Math.max(xa, xb) + 1, FEET + high, Math.max(za, zb) + 1);
    }

    private static Site.Spawn spawn(Coil.Stretch t, int u, int w) {
        return Site.ground(t.x(u, w), FEET, t.z(u, w));
    }

    /** A loose lantern: light enough for the gust to fling, heavy enough to hurt what it hits. */
    private static String lantern(Site site, Sculpt s, String id, int x, int z) {
        s.set(x, FEET, z, PaperBlocks.LANTERN.get());
        site.body(new Site.Body(id, new BlockPos(x, FEET, z), new BlockPos(x, FEET, z), LANTERN_MASS, null, null, null));
        return id;
    }

    // ---- 1: The tail (south, going east) -----------------------------------------------------------------

    /** Nothing lives here. Five creases, and never the same ones twice running. */
    private static Breath.Lane tail(Site site, Sculpt s, Coil.Stretch t) {
        List<Breath.Fold> folds = new ArrayList<>();
        folds.add(crease(s, t, "tail_1", 6, -8, 8, 1, 2, 0));
        folds.add(crease(s, t, "tail_2", 12, -8, 8, -3, -2, 0));
        folds.add(crease(s, t, "tail_3", 18, -8, 8, 9, 9, 1));
        folds.add(crease(s, t, "tail_4", 24, -8, 8, 2, 3, 0));
        folds.add(crease(s, t, "tail_5", 30, -8, 8, 9, 9, 2));
        return new Breath.Lane("tail", inside(t, -1, 36, -7, 7, 6), t.head().getOpposite(), folds, List.of());
    }

    // ---- 2: First ribs (east, going north) ---------------------------------------------------------------

    /** A fight. Whoever shoots from the far end has a free line while it breathes in and none while it breathes out. */
    private static Breath.Lane ribs(Site site, Sculpt s, Coil.Stretch t) {
        screen(site, s, t, "ribs_in", 1, false);
        screen(site, s, t, "ribs_out", 39, true);
        List<Breath.Fold> folds = new ArrayList<>();
        folds.add(crease(s, t, "ribs_1", 8, -8, 14, 0, 2, 1));
        folds.add(crease(s, t, "ribs_2", 14, -8, 14, 6, 8, 2));
        folds.add(crease(s, t, "ribs_3", 20, -8, 14, -4, -2, 1));
        folds.add(crease(s, t, "ribs_4", 26, -8, 14, 3, 5, 2));
        folds.add(crease(s, t, "ribs_5", 32, -8, 14, 9, 11, 1));
        List<String> loose = List.of(lantern(site, s, "ribs_lantern_1", t.x(35, -2), t.z(35, -2)), lantern(site, s, "ribs_lantern_2", t.x(35, 3), t.z(35, 3)),
                lantern(site, s, "ribs_lantern_3", t.x(35, 8), t.z(35, 8)));
        Halls.reset(site, s, "ribs_lantern", t.x(2, 4), FEET + 1, t.z(2, 4), t.head());
        site.fights.add(new Site.Fight("ribs", inside(t, 4, 37, -6, 12, 6), List.of("ribs_in"), List.of("ribs_out"),
                List.of(spawn(t, 34, -3), spawn(t, 34, 5), spawn(t, 29, 9), spawn(t, 23, -4), spawn(t, 23, 7), spawn(t, 17, 2)),
                8, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER), Asks.one(Tag.GROUND, Tag.SHIELDED))
                .without(Tag.FLYING));
        return new Breath.Lane("ribs", inside(t, 2, 38, -6, 12, 7), t.head().getOpposite(), folds, loose);
    }

    // ---- 3: The heart (north, going west) ----------------------------------------------------------------

    private static final int HEART_X = 0, HEART_Z = -35;

    /**
     * A lantern as big as a room, and it beats. Three bellows feed it, each on a ledge four over the floor, where nobody jumps: a fold
     * carries you up, if you stand on its crease when it rises. The third one rises with every second breath only.
     */
    private static Breath.Lane heart(Site site, Sculpt s, Coil.Stretch t) {
        screen(site, s, t, "heart_out", 37, true);
        List<Breath.Fold> folds = new ArrayList<>();
        // Along z, since the gust comes from the west here.
        folds.add(bellows(site, s, "heart_1", 7, -46, -38, -48, 0));
        folds.add(bellows(site, s, "heart_2", 0, -31, -24, -22, 0));
        folds.add(bellows(site, s, "heart_3", -7, -46, -38, -48, 2));

        // The heart, on four ropes.
        Sdf heart = Sdf.sphere(HEART_X + 0.5, FEET + 8.5, HEART_Z + 0.5, 3.3);
        s.fill(heart, Mix.of(PaperBlocks.LANTERN.get()));
        s.fill(Sdf.sphere(HEART_X + 0.5, FEET + 8.5, HEART_Z + 0.5, 2.2), Mix.of(PaperBlocks.SHADE.get()));
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) {
            s.rope(new Vec3(HEART_X + 0.5 + dx * 1.5, FEET + 11.3, HEART_Z + 0.5 + dz * 1.5), new Vec3(HEART_X + 0.5 + dx * 6, FEET + 13.2, HEART_Z + 0.5 + dz * 6), 0.4, RopeLook.ROPE);
        }
        site.stage("heart_lit", o -> o.fill(heart, Mix.of(PaperBlocks.SHADE.get())));
        site.onSetup.add(live -> {
            if (pumped(live) >= 3) {
                live.stage("heart_lit");
                live.openDoor("heart_out");
            }
            live.after(20, () -> beat(live));
        });
        return new Breath.Lane("heart", Site.box(-13, FEET, -48, 14, FEET + 8, -21), Direction.EAST, folds, List.of());
    }

    /** A crease along z at this x, and at its far end a bellows on a ledge in the wall. */
    private static Breath.Fold bellows(Site site, Sculpt s, String id, int x, int z0, int z1, int ledge, int when) {
        List<BlockPos> cells = new ArrayList<>();
        for (int z = z0; z <= z1; z++) {
            if (!s.v.isAir(x, FEET, z)) continue;
            s.set(x, FEET - 1, z, PaperBlocks.crease(Direction.Axis.Z, false));
            cells.add(new BlockPos(x, FEET - 1, z));
        }
        int from = Math.min(ledge, ledge + Integer.signum(ledge - z0)), to = Math.max(ledge, ledge + Integer.signum(ledge - z0));
        int near = ledge < z0 ? z0 - 1 : z1 + 1;
        // An alcove in the skin, out of the wind, and the bellows as its floor.
        for (int z = Math.min(from, near); z <= Math.max(to, near); z++) for (int dx = -1; dx <= 1; dx++) {
            for (int y = FEET; y <= FEET + 3; y++) s.set(x + dx, y, z, y == FEET + 3 ? PaperBlocks.BELLOWS.get().defaultBlockState() : PaperBlocks.CARD_PALE.get().defaultBlockState());
            for (int y = FEET + 4; y <= FEET + 6; y++) s.set(x + dx, y, z, Sculpt.AIR);
        }
        // The crease runs up to the foot of it.
        s.set(x, FEET + 5, ledge + Integer.signum(ledge - z0), PaperBlocks.SHADE.get());
        site.sensors.add(new Site.Sensor(id, Site.box(x - 1, FEET + 4, Math.min(from, near), x + 2, FEET + 6, Math.max(to, near) + 1), true, 999, live -> pump(live, id, new BlockPos(x, FEET + 4, ledge)), null));
        return new Breath.Fold(id, cells, Direction.Axis.Z, when);
    }

    private static int pumped(LiveSite live) {
        int n = 0;
        for (String id : List.of("heart_1", "heart_2", "heart_3")) if (live.facts().has("bellows", id)) n++;
        return n;
    }

    private static void pump(LiveSite live, String id, BlockPos at) {
        if (!live.facts().mark("bellows", id)) return;
        live.sound(at, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6f, 0.7f);
        live.sound(at, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2f, 0.6f);
        Vec3 from = live.site.world(Vec3.atCenterOf(at)), to = live.site.world(new Vec3(HEART_X + 0.5, FEET + 8.5, HEART_Z + 0.5));
        for (int i = 1; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            live.level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.01);
        }
        int n = pumped(live);
        live.run.say(Component.translatable("killclaude.paper_dragon.bellows", n, 3));
        if (n < 3) return;
        live.stage("heart_lit");
        live.sound(new BlockPos(HEART_X, FEET + 8, HEART_Z), SoundEvents.BEACON_ACTIVATE, 1.6f, 1.2f);
        live.openDoor("heart_out");
    }

    /** It beats once a second and a half, faster for each bellows that blows. */
    private static void beat(LiveSite live) {
        int n = pumped(live);
        live.after(n >= 3 ? 12 : 30 - n * 5, () -> beat(live));
        BlockPos at = new BlockPos(HEART_X, FEET + 8, HEART_Z);
        if (live.playersHere().stream().noneMatch(p -> p.blockPosition().closerThan(live.site.world(at), 40))) return;
        live.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2.5f, n >= 3 ? 1.3f : 0.8f + n * 0.12f);
        Vec3 w = live.site.world(Vec3.atCenterOf(at));
        live.level.sendParticles(ParticleTypes.END_ROD, w.x, w.y, w.z, 6, 2.6, 2.6, 2.6, 0.01);
    }

    // ---- 4: The belly (west, going south) ----------------------------------------------------------------

    /** Two waves. Lanterns lie at the far end: the gust sends them down the room and its breath draws them back. */
    private static Breath.Lane belly(Site site, Sculpt s, Coil.Stretch t) {
        screen(site, s, t, "belly_in", 1, false);
        screen(site, s, t, "belly_out", 39, true);
        List<Breath.Fold> folds = new ArrayList<>();
        folds.add(crease(s, t, "belly_1", 6, -8, 9, 4, 6, 1));
        folds.add(crease(s, t, "belly_2", 12, -8, 9, -4, -2, 2));
        folds.add(crease(s, t, "belly_3", 18, -8, 9, 0, 2, 1));
        folds.add(crease(s, t, "belly_4", 24, -8, 9, 5, 7, 2));
        folds.add(crease(s, t, "belly_5", 30, -8, 9, -5, -3, 1));
        List<String> loose = new ArrayList<>();
        for (int i = 0; i < 4; i++) loose.add(lantern(site, s, "belly_lantern_" + (i + 1), t.x(35, -4 + i * 3), t.z(35, -4 + i * 3)));
        Halls.reset(site, s, "belly_lantern", t.x(2, 4), FEET + 1, t.z(2, 4), t.head());
        site.fights.add(new Site.Fight("belly", inside(t, 4, 37, -6, 8, 6), List.of("belly_in"), List.of("belly_out"),
                List.of(spawn(t, 33, -3), spawn(t, 33, 4), spawn(t, 27, 0), spawn(t, 27, 6), spawn(t, 21, -3), spawn(t, 15, 3), spawn(t, 15, -4)),
                10, 2, true, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER), Asks.one(Tag.GROUND, Tag.BURSTER))
                .without(Tag.FLYING));
        return new Breath.Lane("belly", inside(t, 2, 38, -6, 8, 7), t.head().getOpposite(), folds, loose);
    }

    // ---- 5: The last rib (south-west corner) -------------------------------------------------------------

    /** Warm and quiet. Supplies, and a way out between the stacks to where its head lies. */
    private static void lastRib(Site site, Sculpt s) {
        site.supply("last_rib", -33, FEET, 30, Direction.EAST);
        // Out to the court, slanting between two stacks of sheets.
        List<BlockPos> door = new ArrayList<>();
        for (int x = -27; x <= -11; x++) for (int z = 11; z <= 27; z++) {
            double off = Math.abs((x + 0.5) + (z + 0.5)) / Math.sqrt(2), along = ((x + 0.5) - (z + 0.5)) / 2;
            if (off > 2.6 || along < -26 || along > -12) continue;
            boolean tunnel = Math.pow(Math.abs(x + 0.5), 4) + Math.pow(Math.abs(z + 0.5), 4) > Math.pow(21, 4);
            if (!tunnel) continue;
            for (int y = FEET; y <= FEET + 3; y++) {
                if (s.v.isAir(x, y, z)) continue;
                s.set(x, y, z, Sculpt.AIR);
                if (x - z == -42 || x - z == -41) door.add(new BlockPos(x, y, z));
            }
            s.set(x, FEET - 1, z, PaperBlocks.CARD.get());
            for (int y = FEET + 4; y <= FEET + 5; y++) if (s.v.isAir(x, y, z) || s.v.get(x, y, z) == null) s.set(x, y, z, PaperBlocks.CARD_PALE.get());
        }
        site.doors.put("boss_in", new Site.Door("boss_in", door, PaperBlocks.CARD_PALE.get().defaultBlockState(), false));
    }

    // ---- 6: The court ------------------------------------------------------------------------------------

    private static void court(Site site, Sculpt s) {
        nook(site, s, "wool_nook", 15, 15);
        WoolStand.build(site, s, ID, 17, FEET, 17, Direction.WEST);
        nook(site, s, "way_back", 15, -19);
        s.box(15, FEET - 1, -19, 19, FEET - 1, -15, PaperBlocks.BAND.get());
        s.box(16, FEET - 1, -18, 18, FEET - 1, -16, PaperBlocks.SHADE.get());
        site.portals.add(new Site.Portal("end_back", Site.box(15, FEET, -19, 20, FEET + 3, -14), true, "back"));

        site.fights.add(new Site.Fight("boss", Site.box(-16, FEET, -16, 16, FEET + 10, 16), List.of("boss_in"), List.of("wool_nook", "way_back"),
                List.of(Site.ground(-12, FEET, -12), Site.ground(12, FEET, -12), Site.ground(-12, FEET, 12), Site.ground(12, FEET, 12)),
                0, 1, true, null, null));
        DragonCourt.build(site, s, "boss", FEET);
    }

    /** A small room in the stack of sheets at a corner of the court, shut by a flap of card until the boss is free. */
    private static void nook(Site site, Sculpt s, String door, int x0, int z0) {
        int x1 = x0 + 4, z1 = z0 + 4;
        // The sides that face the court.
        int wallZ = z0 > 0 ? z0 - 1 : z1 + 1;
        s.box(x0 - 1, FEET - 1, Math.min(z0, wallZ), x1, FEET - 1, Math.max(z1, wallZ), PaperBlocks.CARD.get());
        s.box(x0 - 1, FEET, Math.min(z0, wallZ), x1, FEET + 4, Math.max(z1, wallZ), Sculpt.AIR);
        s.box(x0 - 1, FEET + 5, Math.min(z0, wallZ), x1, FEET + 5, Math.max(z1, wallZ), PaperBlocks.CARD_PALE.get());
        List<BlockPos> cells = new ArrayList<>();
        for (int y = FEET; y <= FEET + 4; y++) {
            for (int z = Math.min(z0, wallZ); z <= Math.max(z1, wallZ); z++) cells.add(new BlockPos(x0 - 1, y, z));
            for (int x = x0; x <= x1; x++) cells.add(new BlockPos(x, y, wallZ));
        }
        site.doors.put(door, new Site.Door(door, cells, PaperBlocks.CARD_PALE.get().defaultBlockState(), true));
    }

    /** 1 along the middle of a stretch, 0 at both ends. */
    private static double bump(double u) {
        return ramp(u, 1, 8) * (1 - ramp(u, 32, 39));
    }

    /**
     * The end of its tail: it lies round the way in, so that the lobby is inside it, and tapers away to a tuft. Solid but for what the
     * lobby and the corridor already made.
     */
    private static void tailTip(Sculpt s) {
        BlockState scales = PaperBlocks.SCALES.get().defaultBlockState(), band = PaperBlocks.BAND.get().defaultBlockState(), cloth = PaperBlocks.CLOTH.get().defaultBlockState();
        for (int i = 0; i <= 120; i++) {
            double t = i / 120.0;
            // From the tail's own end, south over the lobby, then round to the west and back north.
            double a = Math.PI * 1.15 * t;
            double cx = -14 - 20 * (1 - Math.cos(a)) * (0.4 + 0.6 * t), cz = 34 + 22 * Math.sin(a) + 6 * t, cy = FEET + 3 + 2 * t;
            double r = t < 0.45 ? 9 + 5 * Math.sin(Math.PI * t / 0.45) : 9 - 8 * (t - 0.45) / 0.55;
            for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int y = FEET - 2; y <= cy + r; y++) {
                double far = Math.sqrt(Math.pow(x + 0.5 - cx, 2) + Math.pow((y + 0.5 - cy) * 1.25, 2) + Math.pow(z + 0.5 - cz, 2));
                if (far > r || far < r - 2.2 && t < 0.45 || s.v.get(x, y, z) != null) continue;
                s.set(x, y, z, i % 8 == 0 ? band : scales);
            }
            if (i == 120) for (int k = 0; k < 14; k++) s.set((int) Math.floor(cx) + k % 3 - 1, (int) cy + k / 3, (int) Math.floor(cz) - k / 3, k % 4 == 3 ? band : cloth);
        }
    }

    /** The court inside the coil, the page the dragon lies on, and the stacks of loose sheets in the corners. */
    private static void ground(Sculpt s, Coil coil) {
        BlockState card = PaperBlocks.CARD.get().defaultBlockState(), page = PaperBlocks.PAGE.get().defaultBlockState(), print = PaperBlocks.PRINT.get().defaultBlockState(),
                pale = PaperBlocks.CARD_PALE.get().defaultBlockState();
        for (int x = -70; x <= 70; x++) for (int z = -74; z <= 70; z++) {
            double court = Math.pow(Math.abs(x + 0.5), 4) + Math.pow(Math.abs(z + 0.5), 4);
            boolean in = court <= Math.pow(21, 4), ring = Math.max(Math.abs(x), Math.abs(z)) <= RING;
            if (in) {
                if (s.v.get(x, FEET - 1, z) == null) s.set(x, FEET - 1, z, card);
                for (int y = FEET - 3; y < FEET - 1; y++) if (s.v.get(x, y, z) == null) s.set(x, y, z, pale);
                // Nobody climbs out over its back.
                if (s.v.get(x, FEET + 14, z) == null) s.set(x, FEET + 14, z, Blocks.BARRIER);
                continue;
            }
            // The page it lies on: lines of print run from west to east, with a margin.
            boolean line = Math.floorMod(z, 4) == 1 && Math.abs(x) < 62 && s.roll(x / 5, 0, z, 3) > 0.12;
            if (s.v.get(x, FEET - 3, z) == null) s.set(x, FEET - 3, z, line ? print : page);
            if (s.v.get(x, FEET - 4, z) == null) s.set(x, FEET - 4, z, page);
            if (!ring) continue;
            // Loose sheets, stacked, in the corners between the court and the coil.
            int high = FEET + 4 + (int) (s.roll(x / 3, 1, z / 3, 5) * 4);
            for (int y = FEET - 2; y <= high; y++) if (s.v.get(x, y, z) == null) s.set(x, y, z, y == high ? (s.roll(x, y, z, 8) > 0.5 ? print : page) : Math.floorMod(y, 3) == 0 ? pale : page);
            // Nor up its side.
            if (court <= Math.pow(23.5, 4)) for (int y = FEET; y <= FEET + 14; y++) if (s.v.get(x, y, z) == null) s.set(x, y, z, Blocks.BARRIER);
        }
    }
}
