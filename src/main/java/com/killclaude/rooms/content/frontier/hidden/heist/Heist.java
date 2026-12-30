package com.killclaude.rooms.content.frontier.hidden.heist;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.boss.MailHookEntity;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Heist, a hidden branch of The Frontier (README §5e): through the baggage car's door, and inside is the same train on the day
 * it ran. A simple fight, car by car, forward to the mail van. No tool.
 *
 * <p>The train stands still and the canyon goes past it ({@link Passing}): the ground, poles, rocks and the walls. Every twenty
 * seconds a signal gantry sweeps the roofs of the passenger cars, and whoever stands up there and does not duck is hit for 4.
 * Every thirty a bend comes, and the crates on the flat cars slide to the outside. Nothing pushes a player (PLAYTESTS, b6). Fall off and
 * you are back on the train. The Mail Hook's last round is in a tunnel, which is built over the van when the round starts.
 */
public final class Heist {
    private Heist() {}

    public static final String ID = "heist";
    static final BlockPos ORIGIN = new BlockPos(2048, 112, 1152);
    private static final int F = 1, ROOF = F + 5, HALF = 3;
    /** The passenger cars, whose roofs the gantry sweeps. */
    private static final int FIRST = 20, LAST = 58;
    static final int GANTRY_EVERY = 400, GANTRY_WARNS = 30;
    static final float GANTRY_HURTS = 4;
    /** How many the gantry has hit since the game started: a robot is healed at once, and asks this. */
    public static int gantryHits;

    static final Look TRAIN = new Look() {
        {
            base = under = body = Mix.of(Blocks.MANGROVE_PLANKS);
            course = frieze = Mix.of(Blocks.DARK_OAK_PLANKS);
            pier = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            floor = Mix.of(Blocks.SPRUCE_PLANKS);
            border = dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            rim = Mix.of(Blocks.CUT_COPPER);
            fill = Mix.of(Blocks.SPRUCE_PLANKS);
            ceiling = roof = cover = Mix.of(Blocks.DARK_OAK_PLANKS);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            step = stair = Blocks.SPRUCE_STAIRS;
            slab = Blocks.SPRUCE_SLAB;
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x4E157L);
        site.mapInside = true;
        site.biome = Biomes.BADLANDS;
        Sculpt s = site.sculpt;
        s.look = TRAIN;
        Halls.lobby(site, s, 0, 0, F, Direction.SOUTH, null);
        Halls.corridor(s, 0, 9, 0, 19, F);
        // Two passenger cars, two flat cars, the dining car, the tender, the mail van.
        car(s, 20, 37, true);
        car(s, 41, 58, true);
        car(s, 62, 79, false);
        car(s, 83, 100, false);
        car(s, 104, 135, true);
        car(s, 139, 152, false);
        car(s, 156, 193, false);
        for (int z : new int[] {38, 59, 80, 101, 136, 153}) coupling(s, z);
        // The way from the van on to the wool, in the engine.
        Halls.corridor(s, 0, 194, 0, 204, F);
        Halls.woolRoom(site, s, ID, 0, 214, F, Direction.NORTH);
        Halls.gate(site, s, "cars_in", 0, F, 17, Direction.SOUTH, false);
        Halls.gate(site, s, "cars_out", 0, F, 60, Direction.SOUTH, true);
        Halls.gate(site, s, "flats_out", 0, F, 102, Direction.SOUTH, true);
        Halls.gate(site, s, "dining_out", 0, F, 137, Direction.SOUTH, true);
        Halls.gate(site, s, "van_in", 0, F, 154, Direction.SOUTH, false);
        Halls.gate(site, s, "van_out", 0, F, 199, Direction.SOUTH, true);
        rooms(site, s);
        // Nobody is left behind: whoever falls is put back.
        site.pits.add(box(-200, -80, -60, 200, F - 3, 300));
        site.onSetup.add(live -> live.after(GANTRY_EVERY, () -> gantry(live)));
        site.onSetup.add(live -> live.after(20, () -> herd(live, new java.util.HashMap<>())));
        s.text(2, F + 1, 62, "killclaude.text.heist.load");
        site.onSetup.add(live -> Passing.start(live, F, FIRST, 193, List.of("flat_0", "flat_1", "flat_2", "flat_3", "flat_4", "flat_5")));
        // The line under the train: ballast and two rails, which look the same standing as running.
        s.box(-3, F - 5, -8, 3, F - 5, 230, Blocks.GRAVEL);
        s.box(-4, F - 6, -8, 4, F - 6, 230, Blocks.COARSE_DIRT);
        for (int x : new int[] {-2, 2}) s.box(x, F - 4, -8, x, F - 4, 230, Blocks.IRON_BARS);
        // The tunnel of the hook's last round: rock over the van from end to end, and a lamp at every post.
        site.stage("tunnel", o -> {
            for (int x : new int[] {-7, 7}) o.box(x, F - 4, 150, x, F + 9, 198, Blocks.DEEPSLATE);
            o.box(-7, F + 10, 150, 7, F + 10, 198, Blocks.DEEPSLATE);
            for (int z : new int[] {150, 198}) o.box(-7, F + 5, z, 7, F + 10, z, Blocks.DEEPSLATE);
            for (int[] post : POSTS) o.set(post[0] < 0 ? -6 : 6, F + 4, post[1], Blocks.SOUL_LANTERN);
        });
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("cars", -14, 10, 16, 0, 3, 44).camera("inside", 0, 3, 22, 0, 2, 36).camera("flats", -14, 9, 60, 0, 2, 90)
                .camera("dining", 0, 4, 106, 0, 2, 132).camera("van", -14, 10, 150, 0, 2, 180).camera("wool", 6, 5, 206, -2, 2, 215);
        site.hints(ID)
                .step("cars", live -> !live.isCleared("cars"))
                .step("flats", live -> !live.isCleared("flats"))
                .step("dining", live -> !live.isCleared("dining"))
                .step("crane", live -> !live.facts().has("crane", "fed"))
                .step("boss", live -> !live.isCleared("van"))
                .step("wool", live -> true);
        return site;
    }

    /** One car on its frame. A closed one has walls with windows, a roof to walk on, and a way through at both ends. */
    private static void car(Sculpt s, int z0, int z1, boolean closed) {
        s.box(-HALF, F - 1, z0, HALF, F - 1, z1, Blocks.SPRUCE_PLANKS);
        s.box(-HALF + 1, F - 2, z0 + 1, HALF - 1, F - 2, z1 - 1, Blocks.POLISHED_DEEPSLATE);
        for (int z = z0 + 2; z <= z1 - 2; z += Math.max(4, (z1 - z0 - 4) / 3)) for (int x : new int[] {-HALF, HALF}) s.set(x, F - 2, z, Blocks.IRON_BLOCK);
        s.clear(-HALF, F, z0, HALF, F + 9, z1);
        if (!closed) {
            for (int z = z0; z <= z1; z++) for (int x : new int[] {-HALF, HALF}) if (z == z0 || z == z1 || z % 6 == 0) s.set(x, F, z, Blocks.DARK_OAK_FENCE);
            return;
        }
        for (int z = z0; z <= z1; z++) for (int x : new int[] {-HALF, HALF}) {
            boolean window = z > z0 + 1 && z < z1 - 1 && (z - z0) % 4 >= 2;
            s.box(x, F, z, x, F + 3, z, Blocks.MANGROVE_PLANKS);
            if (window) s.box(x, F + 1, z, x, F + 2, z, Blocks.GLASS_PANE);
        }
        for (int z : new int[] {z0, z1}) {
            s.box(-HALF, F, z, HALF, F + 3, z, Blocks.MANGROVE_PLANKS);
            s.clear(-1, F, z, 1, F + 2, z);
        }
        s.box(-HALF, F + 4, z0, HALF, F + 4, z1, Blocks.DARK_OAK_PLANKS);
        for (int z = z0 + 4; z <= z1 - 4; z += 6) s.set(0, F + 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Ladders up both ends, outside.
        BlockState north = Sculpt.facing(Blocks.LADDER, Direction.NORTH), south = Sculpt.facing(Blocks.LADDER, Direction.SOUTH);
        for (int y = F; y <= F + 4; y++) {
            s.set(2, y, z0 - 1, north);
            s.set(-2, y, z1 + 1, south);
        }
    }

    /** The plates between two cars: three long, three wide. */
    private static void coupling(Sculpt s, int z) {
        s.box(-1, F - 1, z, 1, F - 1, z + 2, Blocks.POLISHED_DEEPSLATE);
        s.clear(-HALF, F, z, HALF, F + 9, z + 2);
    }

    private static void rooms(Site site, Sculpt s) {
        // 1. The passenger cars: inside and on the roofs.
        for (int z : new int[] {26, 32, 47, 53}) for (int x : new int[] {-2, 2}) s.set(x, F, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, z % 2 == 0 ? Direction.NORTH : Direction.SOUTH, false));
        site.fights.add(new Site.Fight("cars", box(-HALF, F, 21, HALF, ROOF + 4, 58), List.of("cars_in"), List.of("cars_out"),
                List.of(ground(0, F, 35), ground(0, F, 45), ground(0, F, 55), ground(-1, F, 50), ground(1, F, 30), ground(0, ROOF, 30), ground(0, ROOF, 50), ground(1, ROOF, 55), air(-7, F + 4, 40), air(7, F + 4, 48)),
                16, 3, false, null, null).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.SHOOTER)));
        // 2. The flat cars: crates for cover, and what keeps pace beside the train.
        int[][] crates = {{-2, 66}, {1, 70}, {-1, 75}, {2, 87}, {-2, 91}, {0, 96}};
        for (int i = 0; i < crates.length; i++) Halls.crate(site, s, "flat_" + i, crates[i][0], F, crates[i][1]);
        site.fights.add(new Site.Fight("flats", box(-HALF, F, 63, HALF, F + 6, 100), List.of("cars_out"), List.of("flats_out"),
                List.of(air(-8, F + 3, 70), air(8, F + 3, 76), air(-8, F + 3, 88), air(8, F + 3, 94), ground(0, F, 78), ground(0, F, 98), ground(-1, F, 85), ground(1, F, 93)),
                18, 3, false, null, null).wave(Asks.two(Tag.SHOOTER), Asks.many(Tag.GROUND, Tag.FODDER)));
        // 3. The dining car: tables laid down both sides, and what comes in at the windows.
        for (int z = 108; z <= 130; z += 4) for (int x : new int[] {-2, 2}) {
            s.set(x, F, z, Blocks.SPRUCE_FENCE);
            s.set(x, F + 1, z, Blocks.WHITE_CARPET);
        }
        site.fights.add(new Site.Fight("dining", box(-HALF, F, 105, HALF, F + 4, 135), List.of("flats_out"), List.of("dining_out"),
                List.of(ground(0, F, 132), ground(0, F, 126), ground(0, F, 120), ground(0, F, 114), ground(-1, F, 130), ground(1, F, 124), air(-7, F + 2, 112), air(7, F + 2, 118), air(-7, F + 2, 126), air(7, F + 2, 130)),
                20, 3, false, null, null).wave(Asks.one(Tag.GROUND, Tag.NORMAL), Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.two(Tag.FLYING), Asks.many(Tag.GROUND, Tag.FODDER)));
        // The tender: supplies, and where a run that starts at the last fight begins.
        s.box(-2, F, 149, 2, F, 150, Blocks.COAL_BLOCK);
        site.supply("tender", -2, F, 141, Direction.EAST);
        MailCrane.build(site, s, F);
        site.arrival("boss", 0.5, F, 144.5, 0);
        // 4. The mail van, a long flat roof.
        s.box(-HALF, F - 1, 156, HALF, F - 1, 193, Blocks.DARK_OAK_PLANKS);
        for (int z = 160; z <= 190; z += 10) for (int x : new int[] {-HALF, HALF}) s.box(x, F, z, x, F + 2, z, Blocks.SPRUCE_FENCE);
        site.fights.add(new Site.Fight("van", box(-HALF, F, 157, HALF, F + 6, 193), List.of("van_in"), List.of("van_out"),
                List.of(ground(0, F, 190), ground(0, F, 182), ground(0, F, 174), ground(-1, F, 186), ground(1, F, 178), air(-8, F + 3, 166), air(8, F + 3, 176), air(-8, F + 3, 186)),
                24, 3, true, null, null));
        // The Mail Hook at the far end, and three posts along each edge where a sack can hang.
        for (int post = 0; post < POSTS.length; post++) s.box(POSTS[post][0], F, POSTS[post][1], POSTS[post][0], F + 1, POSTS[post][1], Blocks.DARK_OAK_FENCE);
        Vec3 middle = new Vec3(0.5, F, 175);
        site.bosses.put("van", new Site.Boss(EnemyEntities.MAIL_HOOK.id(), new Vec3(0.5, F, 190.5), (live, boss) -> {
            live.unstage("tunnel");
            MailCrane.end(live);
            ((MailHookEntity) boss).setRoof(new MailHookEntity.Roof() {
            @Override
            public Vec3 centre() {
                return live.site.world(middle);
            }

            @Override
            public double halfWide() {
                return HALF + 0.5;
            }

            @Override
            public double halfLong() {
                return 18;
            }

            @Override
            public int posts() {
                return POSTS.length;
            }

            @Override
            public Vec3 post(int post) {
                return live.site.world(new Vec3(POSTS[post][0] + 0.5, F, POSTS[post][1] + 0.5));
            }

            @Override
            public void sack(int post, boolean there) {
                    live.hide("sack_" + post);
                    // Beside its post, on the roof's side of it, with its loop at the post's top.
                    if (there) com.killclaude.enemy.boss.MailSack.hang(live.level, live.site.world(new Vec3(POSTS[post][0] + 0.5 - Math.signum(POSTS[post][0]) * 0.8, F + 2.1, POSTS[post][1] + 0.5)), "idle", "kc_show_sack_" + post);
                    if (there) live.label("sack_" + post, Component.translatable("killclaude.boss.mail_hook.sack"), 0xFFD27A, new Vec3(POSTS[post][0] + 0.5, F + 3.6, POSTS[post][1] + 0.5));
            }
        });
        }, (live, round) -> {
            live.run.say(Component.translatable("killclaude.boss.mail_hook.round" + round));
            if (round == 2) {
                live.stage("tunnel");
                live.sound(new BlockPos(0, F, 175), SoundEvents.PORTAL_TRAVEL, 0.4f, 0.5f);
            }
        }, player -> {}));
    }

    /** Where a mail sack can hang: three posts on the west edge of the van, then three on the east. */
    private static final int[][] POSTS = {{-HALF, 165}, {-HALF, 175}, {-HALF, 185}, {HALF, 165}, {HALF, 175}, {HALF, 185}};

    // ---- Whoever can't be reached ----------------------------------------------------------------

    /** The closed cars, whose roofs are out of reach from inside. */
    private static final int[][] CLOSED = {{20, 37}, {41, 58}, {104, 135}};
    /** Enemies put back so far since the game started: a robot asks. */
    public static int herded;

    /**
     * Once a second: an enemy that fell to the line under the train is back on the floor of the car above it, and one that has
     * stood on a closed car's roof for three seconds with no player up there comes down inside.
     */
    private static void herd(LiveSite live, java.util.Map<java.util.UUID, Integer> waited) {
        live.after(20, () -> herd(live, waited));
        List<ServerPlayer> here = live.playersHere();
        if (here.isEmpty()) return;
        boolean somebodyUp = here.stream().anyMatch(player -> !player.isSpectator() && player.getY() - live.site.origin.getY() >= ROOF - 0.5);
        Vec3 origin = Vec3.atLowerCornerOf(live.site.origin);
        for (net.minecraft.world.entity.Entity entity : live.level.getAllEntities()) {
            if (!(entity instanceof com.killclaude.enemy.KcEnemy enemy) || !entity.isAlive() || enemy.isSpent() || entity instanceof com.killclaude.enemy.boss.BossEntity) continue;
            Vec3 at = entity.position().subtract(origin);
            if (Math.abs(at.x) > 60 || at.z < 0 || at.z > 200 || Math.abs(at.y) > 60) continue;
            boolean under = at.y < F - 1.5, up = false;
            if (!under && entity.onGround() && at.y >= ROOF - 0.5 && !somebodyUp) for (int[] car : CLOSED) up |= at.z >= car[0] && at.z <= car[1] + 1;
            int count = up ? waited.merge(entity.getUUID(), 1, Integer::sum) : 0;
            if (!up) waited.remove(entity.getUUID());
            if (!under && count < 3) continue;
            waited.remove(entity.getUUID());
            Vec3 to = live.site.world(new Vec3(0.5, F, Math.max(21.5, Math.min(192.5, at.z))));
            entity.teleportTo(to.x, to.y, to.z);
            entity.setDeltaMovement(Vec3.ZERO);
            live.level.sendParticles(ParticleTypes.POOF, to.x, to.y + 1, to.z, 8, 0.3, 0.5, 0.3, 0.02);
            herded++;
        }
    }

    // ---- The gantry -------------------------------------------------------------------------------

    private static boolean onRoof(LiveSite live, ServerPlayer player) {
        Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
        return !player.isSpectator() && at.y >= ROOF - 0.5 && at.z >= FIRST && at.z <= LAST + 1;
    }

    /** A warning, a second and a half, then the bar: it hits whoever stands on a roof of the passenger cars and does not duck. */
    private static void gantry(LiveSite live) {
        live.after(GANTRY_EVERY, () -> gantry(live));
        List<ServerPlayer> here = live.playersHere();
        if (here.isEmpty()) return;
        live.sound(new BlockPos(0, ROOF, 40), SoundEvents.BELL_BLOCK, 3, 1.6f);
        for (ServerPlayer player : here) if (onRoof(live, player)) player.displayClientMessage(Component.translatable("killclaude.frontier.gantry"), true);
        live.after(GANTRY_WARNS, () -> {
            for (int z = FIRST; z <= LAST; z += 2) {
                Vec3 at = live.site.world(new Vec3(0.5, ROOF + 1.3, z));
                live.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 6, 1.6, 0.05, 0.3, 0);
            }
            live.sound(new BlockPos(0, ROOF, 40), SoundEvents.ANVIL_LAND, 2, 0.7f);
            for (ServerPlayer player : live.playersHere()) {
                if (!onRoof(live, player) || player.isCrouching()) continue;
                gantryHits++;
                player.hurt(live.level.damageSources().generic(), GANTRY_HURTS);
            }
        });
    }
}
