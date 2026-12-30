package com.killclaude.rooms.content.frontier.hidden.heist;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.boss.MailHookEntity;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.rooms.content.sandbox.HookBranch;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Heist, a hidden branch of The Frontier (README §5e): through the baggage car's door, and inside is the same train on the day
 * it ran. The layer's Hookshot branch: mail sacks hang on posts that go by, and what the Hookshot brings is thrown on.
 *
 * <p>The train stands still and the canyon goes past it ({@link Passing}). The lobby lends the Hookshot and asks for one sack in a hopper. Then a
 * fight in and on two passenger cars, the mail run over two gaps ({@link MailRun}), a fight in the dining car, and The Mail Hook on the van, whose
 * last round is in a tunnel that is built over the van when it starts. Signal arms sweep one half of the passenger cars' roofs. Every
 * thirty seconds a bend comes and crates slide to the outside. Nothing pushes a player (PLAYTESTS, b6). Fall off and you are back on the train.
 */
public final class Heist {
    private Heist() {}

    public static final String ID = "heist";
    static final BlockPos ORIGIN = new BlockPos(2048, 112, 1152);
    private static final int F = 1, ROOF = F + 5, HALF = 3;
    /** The passenger cars, whose roofs the signal arms sweep, and the train's far end. */
    private static final int FIRST = 20, LAST = 58, END = 221;
    /** The land goes by at this pace, and so does everything that stands beside the line. */
    static final Vec3 GOES = new Vec3(0, 0, -Passing.SPEED);
    static final int ARM_EVERY = 240;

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
        HookBranch.pedestal(site, s, null);
        firstSack(site, s);
        Halls.corridor(s, 0, 9, 0, 19, F);
        // Two passenger cars, a flat car, two gaps with half a car between them, the dining car, the tender, the mail van.
        car(s, 20, 37, true);
        car(s, 41, 58, true);
        car(s, 62, 79, false);
        MailRun.build(site, s, F);
        car(s, 132, 163, true);
        car(s, 167, 180, false);
        car(s, 184, END, false);
        for (int z : new int[] {38, 59, 129, 164, 181}) coupling(s, z);
        // The way from the van on to the wool, in the engine.
        Halls.corridor(s, 0, 222, 0, 232, F);
        Halls.woolRoom(site, s, ID, 0, 242, F, Direction.NORTH);
        Halls.gate(site, s, "first_out", 0, F, 12, Direction.SOUTH, true);
        Halls.gate(site, s, "cars_in", 0, F, 17, Direction.SOUTH, false);
        Halls.gate(site, s, "cars_out", 0, F, 60, Direction.SOUTH, true);
        Halls.gate(site, s, "flats_out", 0, F, 130, Direction.SOUTH, true);
        Halls.gate(site, s, "dining_out", 0, F, 165, Direction.SOUTH, true);
        Halls.gate(site, s, "van_in", 0, F, 182, Direction.SOUTH, false);
        Halls.gate(site, s, "van_out", 0, F, 227, Direction.SOUTH, true);
        rooms(site, s);
        // Nobody is left behind: whoever falls is put back.
        site.pits.add(box(-200, -80, -60, 200, F - 3, 330));
        site.onSetup.add(live -> live.after(ARM_EVERY / 2, () -> arms(live, 1)));
        site.onSetup.add(live -> live.after(20, () -> herd(live, new java.util.HashMap<>())));
        site.onSetup.add(live -> Passing.start(live, F, FIRST, END, List.of("flat_0", "flat_1")));
        // The line under the train: ballast and two rails, which look the same standing as running.
        s.box(-3, F - 5, -8, 3, F - 5, 258, Blocks.GRAVEL);
        s.box(-4, F - 6, -8, 4, F - 6, 258, Blocks.COARSE_DIRT);
        for (int x : new int[] {-2, 2}) s.box(x, F - 4, -8, x, F - 4, 258, Blocks.IRON_BARS);
        // The tunnel of the hook's last round: rock over the van from end to end, wide enough for a signal arm, and lit, so that everything is seen.
        site.stage("tunnel", o -> {
            for (int x : new int[] {-9, 9}) o.box(x, F - 4, 178, x, F + 9, 226, Blocks.DEEPSLATE);
            o.box(-9, F + 10, 178, 9, F + 10, 226, Blocks.DEEPSLATE);
            for (int z : new int[] {178, 226}) o.box(-9, F + 7, z, 9, F + 10, z, Blocks.DEEPSLATE);
            for (int z = 182; z <= 222; z += 5) for (int x : new int[] {-5, 5}) o.set(x, F + 5, z, Blocks.LIGHT);
        });
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("cars", -14, 10, 16, 0, 3, 44).camera("inside", 0, 3, 22, 0, 2, 36).camera("mail_run", -16, 12, 62, 0, 2, 98).camera("scale", 2, 4, 66, 0, 0, 80).camera("ledge", 3, 5, 106, -1, 1, 126).camera("first_sack", -4, 4, 0, 6, 3, 3)
                .camera("dining", 0, 4, 134, 0, 2, 160).camera("van", -14, 10, 178, 0, 2, 208).camera("wool", 6, 5, 234, -2, 2, 243);
        site.hints(ID)
                .step("hook", live -> !live.facts().has("heist", "first"))
                .step("cars", live -> !live.isCleared("cars"))
                .step("mail", live -> !MailRun.done(live))
                .step("dining", live -> !live.isCleared("dining"))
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
        // Mail to throw at them, in the closed cars.
        rack(site, 0, F + 4, 27);
        rack(site, 0, F + 4, 48);
        rack(site, 0, F + 4, 139);
        rack(site, 0, F + 4, 151);
        // 3. The dining car: tables laid down both sides, and what comes in at the windows.
        for (int z = 136; z <= 158; z += 4) for (int x : new int[] {-2, 2}) {
            s.set(x, F, z, Blocks.SPRUCE_FENCE);
            s.set(x, F + 1, z, Blocks.WHITE_CARPET);
        }
        site.fights.add(new Site.Fight("dining", box(-HALF, F, 133, HALF, F + 4, 163), List.of("flats_out"), List.of("dining_out"),
                List.of(ground(0, F, 160), ground(0, F, 154), ground(0, F, 148), ground(0, F, 142), ground(-1, F, 158), ground(1, F, 152), air(-7, F + 2, 140), air(7, F + 2, 146), air(-7, F + 2, 154), air(7, F + 2, 158)),
                20, 3, false, null, null).wave(Asks.one(Tag.GROUND, Tag.NORMAL), Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.two(Tag.FLYING), Asks.many(Tag.GROUND, Tag.FODDER)));
        // The tender: supplies, and where a run that starts at the last fight begins.
        s.box(-2, F, 177, 2, F, 178, Blocks.COAL_BLOCK);
        site.supply("tender", -2, F, 169, Direction.EAST);
        site.arrival("boss", 0.5, F, 172.5, 0);
        // 4. The mail van, a long flat roof.
        s.box(-HALF, F - 1, 184, HALF, F - 1, END, Blocks.DARK_OAK_PLANKS);
        for (int z = 188; z <= 218; z += 10) for (int x : new int[] {-HALF, HALF}) s.set(x, F, z, Blocks.SPRUCE_FENCE);
        site.fights.add(new Site.Fight("van", box(-HALF, F, 185, HALF, F + 6, END), List.of("van_in"), List.of("van_out"),
                List.of(ground(0, F, 214), ground(0, F, 210), ground(0, F, 202), ground(-1, F, 212), ground(1, F, 206), air(-8, F + 3, 194), air(8, F + 3, 204), air(-8, F + 3, 214)),
                24, 3, true, null, null));
        // The Mail Hook at the far end. Its posts and signal arms come from ahead, over the engine.
        Vec3 middle = new Vec3(0.5, F, 203);
        site.bosses.put("van", new Site.Boss(EnemyEntities.MAIL_HOOK.id(), new Vec3(0.5, F, 218.5), (live, boss) -> {
            MailHookEntity hook = (MailHookEntity) boss;
            // For the playground: straight to the round that was asked for.
            if (live.memory().remove("practise_round") instanceof Integer round) hook.comesInAt(round);
            if (hook.round() < 3) live.unstage("tunnel");
            else live.stage("tunnel");
            hook.setRoof(new MailHookEntity.Roof() {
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
            });
        }, (live, round) -> {
            live.run.say(Component.translatable("killclaude.boss.mail_hook.round" + round));
            if (round == 2) {
                live.stage("tunnel");
                live.sound(new BlockPos(0, F, 203), SoundEvents.PORTAL_TRAVEL, 0.4f, 0.5f);
            }
        }, player -> {}));
    }

    // ---- Mail ------------------------------------------------------------------------------------

    /** Three by three and one deep, with a bright edge: a sack that is thrown in stays in. {@code x, z} is its middle. */
    static void hole(Sculpt s, int x, int z, Block floor, Block edge) {
        s.box(x - 1, F - 2, z - 1, x + 1, F - 2, z + 1, floor);
        s.clear(x - 1, F - 1, z - 1, x + 1, F - 1, z + 1);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) == 2) s.set(x + dx, F - 1, z + dz, edge);
    }

    /** The sacks that lie in such a hole. One that somebody carries over it is not in it. */
    static List<MailSackEntity> inHole(LiveSite live, int x, int z) {
        Vec3 a = live.site.world(new Vec3(x - 1.2, F - 1.6, z - 1.2)), b = live.site.world(new Vec3(x + 2.2, F + 0.1, z + 2.2));
        return MailSackEntity.in(live.level, new net.minecraft.world.phys.AABB(a, b)).stream().filter(sack -> sack.mode() == MailSackEntity.Mode.LOOSE && b.y > sack.getY()).toList();
    }

    /** A sack that hangs still. When it is taken another hangs there three seconds later. */
    private static void rack(Site site, int x, int y, int z) {
        MailSackEntity[] hangs = {null};
        site.onSetup.add(live -> live.after(20, () -> rackTick(live, new Vec3(x + 0.5, y, z + 0.5), hangs, 0)));
    }

    private static void rackTick(LiveSite live, Vec3 loop, MailSackEntity[] hangs, int empty) {
        Vec3 at = live.site.world(loop);
        boolean there = hangs[0] != null && !hangs[0].isRemoved() && hangs[0].mode() == MailSackEntity.Mode.HUNG;
        boolean near = live.playersHere().stream().anyMatch(player -> player.position().closerThan(at, 60));
        if (!there && near && empty >= 60) hangs[0] = MailSackEntity.hang(live.level, at, Vec3.ZERO, -1, live.site.world(new Vec3(0, F - 2.5, 0)).y).lasts(600);
        live.after(20, () -> rackTick(live, loop, hangs, there ? 0 : near ? empty + 20 : 40));
    }

    /** The first door: a sack out of reach, and the hopper it belongs in. */
    private static void firstSack(Site site, Sculpt s) {
        s.box(8, F, 0, 8, F + 6, 0, Blocks.STRIPPED_SPRUCE_LOG);
        s.box(6, F + 6, 0, 7, F + 6, 0, Blocks.SPRUCE_PLANKS);
        rack(site, 6, F + 6, 0);
        hole(s, 5, 5, Blocks.GRAY_WOOL, Blocks.WHITE_CONCRETE);
        s.text(5, F + 1, 5, "killclaude.text.heist.first");
        site.onSetup.add(live -> {
            if (live.facts().has("heist", "first")) live.openDoor("first_out");
            else live.after(10, () -> waits(live));
        });
    }

    private static void waits(LiveSite live) {
        List<MailSackEntity> in = inHole(live, 5, 5);
        if (in.isEmpty()) {
            live.after(5, () -> waits(live));
            return;
        }
        in.getFirst().vanish(live.level);
        live.facts().mark("heist", "first");
        live.openDoor("first_out");
        live.sound(new BlockPos(5, F, 5), SoundEvents.BUNDLE_INSERT, 1.6f, 0.7f);
    }

    // ---- Whoever can't be reached ----------------------------------------------------------------

    /** The closed cars, whose roofs are out of reach from inside. */
    private static final int[][] CLOSED = {{20, 37}, {41, 58}, {132, 163}};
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
            if (Math.abs(at.x) > 60 || at.z < 0 || at.z > 230 || Math.abs(at.y) > 60) continue;
            boolean under = at.y < F - 1.5, up = false;
            if (!under && entity.onGround() && at.y >= ROOF - 0.5 && !somebodyUp) for (int[] car : CLOSED) up |= at.z >= car[0] && at.z <= car[1] + 1;
            int count = up ? waited.merge(entity.getUUID(), 1, Integer::sum) : 0;
            if (!up) waited.remove(entity.getUUID());
            if (!under && count < 3) continue;
            waited.remove(entity.getUUID());
            // Not over a gap of the mail run.
            double z = at.z > 78 && at.z < 134 ? 134.5 : Math.max(21.5, Math.min(220.5, at.z));
            Vec3 to = live.site.world(new Vec3(0.5, F, z));
            entity.teleportTo(to.x, to.y, to.z);
            entity.setDeltaMovement(Vec3.ZERO);
            live.level.sendParticles(ParticleTypes.POOF, to.x, to.y + 1, to.z, 8, 0.3, 0.5, 0.3, 0.02);
            herded++;
        }
    }

    // ---- Signal arms -------------------------------------------------------------------------------

    /** While the passenger cars are fought over: a bell, and an arm comes down the line over one half of their roofs, then over the other. */
    private static void arms(LiveSite live, int side) {
        if (live.isCleared("cars")) return;
        live.after(ARM_EVERY, () -> arms(live, -side));
        if (live.playersHere().stream().noneMatch(player -> player.getZ() - live.site.origin.getZ() > 15)) return;
        live.sound(new BlockPos(0, ROOF, 58), SoundEvents.BELL_BLOCK, 4, 1.6f);
        double high = ROOF + Passer.ARM_HIGH;
        Passer.send(live.level, Passer.Kind.ARM, live.site.world(new Vec3(0.5, high, LAST + 55)), GOES, side, high - F + 6, (int) ((LAST + 65 - FIRST) / Passing.SPEED));
    }
}
