package com.killclaude.rooms.content.frontier.hidden.short_fuse;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.frontier.FrontierModule;
import net.minecraft.network.chat.Component;
import com.killclaude.enemy.boss.StampMillEntity;
import com.killclaude.enemy.EnemyEntities;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Short Fuse, the mine in the foot of the Rim and The Frontier's puzzle branch (README §5d). The tool is a bundle of dynamite:
 * throw a lit stick, cut its fuse to 1, 3 or 6 seconds. A blast breaks rock with gold in it and throws what is loose.
 *
 * <p>A first cut. Two rocks that only stay broken when both go within two and a half seconds; an ore cart (a crate) in a trench
 * that blasts send to a plate; a tunnel a wave comes down, where sticks are the best weapon; and a last room with an ordinary
 * fight where The Stamp Mill will stand. The cart's slope and the clock door of the design are still to come.
 */
public final class ShortFuse {
    private ShortFuse() {}

    public static final String ID = "short_fuse";
    static final BlockPos ORIGIN = new BlockPos(2048, 112, 768);
    private static final int F = 1;
    /** Rock a blast breaks. */
    private static final BlockState ROCK = Blocks.GILDED_BLACKSTONE.defaultBlockState();
    /** How long one of the two rocks waits for the other before it falls shut again. */
    static final int TOGETHER = 50;
    private static final String ROCK_A = "rock_a", ROCK_B = "rock_b";

    static final Look MINE = new Look() {
        {
            base = under = body = Mix.patches(Blocks.TUFF, 5, Blocks.COBBLED_DEEPSLATE, 2, Blocks.ANDESITE, 1);
            course = frieze = Mix.of(Blocks.DEEPSLATE_BRICKS);
            pier = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            floor = Mix.patches(Blocks.TUFF, 3, Blocks.PACKED_MUD, 1, Blocks.COARSE_DIRT, 2);
            border = dark = Mix.of(Blocks.DEEPSLATE_TILES);
            rim = Mix.of(Blocks.POLISHED_DEEPSLATE);
            fill = Mix.of(Blocks.TUFF);
            ceiling = roof = cover = Mix.of(Blocks.COBBLED_DEEPSLATE);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            step = stair = Blocks.COBBLED_DEEPSLATE_STAIRS;
            slab = Blocks.COBBLED_DEEPSLATE_SLAB;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % storey == 4 && down > 2 ? light : shaft;
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x5407F05EL);
        site.mapInside = true;
        site.biome = Biomes.BADLANDS;
        Sculpt s = site.sculpt;
        s.look = MINE;
        Halls.lobby(site, s, 0, 0, F, Direction.SOUTH, null);
        rack(site, s, "rack", -4, 6);
        s.text(-4, F + 2, 8, "killclaude.text.short_fuse.lobby", 3, "key.use", "key.sneak");
        walls(site, s);
        cart(site, s);
        caveIn(site, s);
        porch(site, s);
        lastRoom(site, s);
        Halls.corridor(s, 0, 9, 0, 19, F);
        Halls.corridor(s, 0, 51, 0, 59, F);
        Halls.corridor(s, 0, 93, 0, 101, F);
        Halls.corridor(s, 0, 141, 0, 147, F);
        Halls.corridor(s, 0, 161, 0, 167, F);
        Halls.corridor(s, 0, 205, 0, 213, F);
        Halls.woolRoom(site, s, ID, 0, 223, F, Direction.NORTH);
        Halls.gate(site, s, "fuse_out", 0, F, 12, Direction.SOUTH, true);
        Halls.gate(site, s, "walls_out", 0, F, 55, Direction.SOUTH, true);
        Halls.gate(site, s, "cart_out", 0, F, 97, Direction.SOUTH, true);
        Halls.gate(site, s, "cave_in", 0, F, 99, Direction.SOUTH, false);
        Halls.gate(site, s, "cave_out", 0, F, 144, Direction.SOUTH, true);
        Halls.gate(site, s, "mill_in", 0, F, 164, Direction.SOUTH, false);
        Halls.gate(site, s, "mill_out", 0, F, 209, Direction.SOUTH, true);
        int[][] mouths = {{20, 0}, {50, 1}, {60, 0}, {92, 1}, {102, 0}, {140, 1}, {148, 0}, {160, 1}};
        for (int[] m : mouths) Halls.mouth(s, 0, F, m[0], m[1] == 0 ? Direction.SOUTH : Direction.NORTH);
        site.onSetup.add(ShortFuse::setup);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("walls", 0, 8, 23, 0, 2, 44).camera("cart", -10, 8, 62, 4, 0, 84).camera("cave_in", 0, 6, 104, 0, 2, 136)
                .camera("porch", -6, 5, 149, 2, 2, 158).camera("mill", -8, 10, 174, 4, 2, 194).camera("wool", 6, 5, 215, -2, 2, 224);
        site.hints(ID)
                .step("sticks", live -> !live.facts().has("progress", "sticks"))
                .step("walls", live -> !live.facts().has("progress", "walls"))
                .step("cart", live -> !live.facts().has("plate", "cart"))
                .step("tunnel", live -> !live.isCleared("cave_in"))
                .step("boss", live -> !live.isCleared("mill"))
                .step("wool", live -> true);
        return site;
    }

    // ---- The sticks -------------------------------------------------------------------------------

    /** A rack: a post with a button. Everybody has five sticks again. */
    private static void rack(Site site, Sculpt s, String id, int x, int z) {
        s.set(x, F - 1, z, s.look.light);
        s.set(x, F, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        BlockPos button = new BlockPos(x, F + 1, z);
        s.set(x, F + 1, z, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        site.interacts.add(new Site.Interact(id, button, (live, player) -> take(live)));
    }

    private static void take(LiveSite live) {
        for (ServerPlayer player : live.run.party()) {
            Dynamite.fill(player);
            Dynamite.hold(player);
        }
        live.sound(new BlockPos(0, F, 6), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.2f, 0.8f);
        if (live.facts().mark("progress", "sticks")) live.openDoor("fuse_out");
    }

    private static void setup(LiveSite live) {
        var facts = live.facts();
        if (facts.has("progress", "sticks")) live.openDoor("fuse_out");
        live.after(40, () -> refill(live));
        if (facts.has("progress", "walls")) for (String door : List.of(ROCK_A, ROCK_B, "walls_out")) live.openDoor(door);
    }

    /** Nobody is left standing with none: a miss costs a moment, never a walk back to a rack. */
    private static void refill(LiveSite live) {
        if (live.facts().has("progress", "sticks")) for (ServerPlayer player : live.playersHere()) {
            if (player.getInventory().countItem(FrontierModule.DYNAMITE.get()) == 0) Dynamite.fill(player);
        }
        live.after(40, () -> refill(live));
    }

    /** A stick went off here, in the level's own coordinates. */
    static void blasted(LiveSite live, Vec3 at) {
        Vec3 world = live.site.world(at);
        for (StampMillEntity mill : live.level.getEntitiesOfClass(StampMillEntity.class, new net.minecraft.world.phys.AABB(world, world).inflate(8))) mill.blast(world);
        for (Site.Door door : live.site.doors.values()) {
            if (!door.id().startsWith("rock_") || open(live, door.id())) continue;
            if (door.cells().stream().noneMatch(cell -> Vec3.atCenterOf(cell).distanceTo(at) <= Dynamite.REACH)) continue;
            live.openDoor(door.id());
            broke(live, door.id());
        }
    }

    private static boolean open(LiveSite live, String door) {
        return live.level.getBlockState(live.site.world(live.site.doors.get(door).cells().getFirst())).isAir();
    }

    /** The two rocks of the first room stay broken only when both go nearly at once. */
    private static void broke(LiveSite live, String id) {
        if (!id.equals(ROCK_A) && !id.equals(ROCK_B)) return;
        if (open(live, id.equals(ROCK_A) ? ROCK_B : ROCK_A)) {
            if (!live.facts().mark("progress", "walls")) return;
            live.openDoor("walls_out");
            live.sound(new BlockPos(0, F, 48), SoundEvents.BELL_BLOCK, 2, 1.2f);
            return;
        }
        live.after(TOGETHER, () -> {
            if (live.facts().has("progress", "walls")) return;
            live.shutDoor(id);
            live.sound(live.site.doors.get(id).cells().getFirst(), SoundEvents.STONE_PLACE, 2, 0.6f);
        });
    }

    // ---- The rooms --------------------------------------------------------------------------------

    /** 1. Two rocks, too far apart to throw at both from one place. One alone falls shut again. */
    private static void walls(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-16, F, 20, 16, F + 9, 50, 2), null, F, Space.Bays.STRAIGHT);
        for (int side : new int[] {-1, 1}) {
            int x = side * 13;
            // A timber frame, and the rock in it.
            s.box(x, F, 32, x, F + 4, 32, Blocks.STRIPPED_SPRUCE_WOOD);
            s.box(x, F, 38, x, F + 4, 38, Blocks.STRIPPED_SPRUCE_WOOD);
            s.box(x, F + 4, 32, x, F + 4, 38, Blocks.STRIPPED_SPRUCE_WOOD);
            site.door(side < 0 ? ROCK_A : ROCK_B, x, F, 33, x, F + 3, 37, ROCK, true);
            // Gold in the floor before it, and a lamp at each end: this is what a stick is for.
            s.box(x - side * 2, F - 1, 33, x - side, F - 1, 37, Blocks.RAW_GOLD_BLOCK);
            for (int z : new int[] {32, 38}) s.set(x - side, F + 3, z, Blocks.LANTERN);
        }
        rack(site, s, "rack_walls", 0, 24);
        s.text(0, F + 2, 27, "killclaude.text.short_fuse.walls", 3, "key.use", "key.sneak");
        // Whoever comes later has sticks too.
        site.sensors.add(new Site.Sensor("sticks_again", box(-6, F, 20, 6, F + 4, 24), true, 1e9, live -> live.run.party().forEach(Dynamite::fill), null));
    }

    /** Where the cart's plate is: at the top of the climb, against the end of the trench. */
    static final int PLATE_Z = 86;

    /**
     * 2. The ore cart, which here is a crate, in a trench that climbs two half steps. A blast behind it sends it on and lifts it
     * over one step, so it takes three, each set on the step the cart stands on: a blast from below a step's edge doesn't reach it.
     * It has to come to rest on the plate at the top. Nothing yet punishes too much: the old shaft behind the plate was tried, and
     * every third blast sent the cart down it.
     */
    private static void cart(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, F, 60, 12, F + 8, 92, 2), null, F, Space.Bays.STRAIGHT);
        int low = F - 3;
        s.box(-3, low - 1, 64, 3, F - 1, 89, s.look.dark);
        // It ends just past the plate, so a blast too many leaves the cart on it.
        s.clear(-1, low, 65, 1, F - 1, PLATE_Z + 1);
        // The climb: half a block at 72, another at 78, and level from there to the shaft.
        s.box(-1, low, 72, 1, low, 77, Sculpt.slab(Blocks.DEEPSLATE_BRICK_SLAB, false));
        s.box(-1, low, 78, 1, low, PLATE_Z + 1, s.look.dark);
        s.box(-1, low, PLATE_Z - 1, 1, low, PLATE_Z + 1, Blocks.CHISELED_COPPER);
        BlockState lit = s.look.light;
        site.stage("cart_lit", o -> o.box(-1, low, PLATE_Z - 1, 1, low, PLATE_Z + 1, lit));
        // Rails along it, for the look.
        for (int z = 65; z <= 88; z += 2) s.set(-2, F - 1, z, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int z = 65; z <= 88; z += 2) s.set(2, F - 1, z, Blocks.STRIPPED_SPRUCE_WOOD);
        Halls.crate(site, s, "cart", 0, low, 67);
        // A ladder out, for whoever jumps in after it.
        for (int y = low; y <= F - 1; y++) s.set(1, y, 65, Sculpt.facing(Blocks.LADDER, Direction.SOUTH));
        rack(site, s, "rack_cart", 6, 63);
        s.text(-5, F + 2, 63, "killclaude.text.short_fuse.cart", 3, "key.use");
        Halls.reset(site, s, "cart", 9, F + 1, 60, Direction.SOUTH);
        site.onSetup.add(live -> {
            if (live.facts().has("plate", "cart")) {
                live.stage("cart_lit");
                live.openDoor("cart_out");
            } else live.after(5, () -> watchCart(live, low, 0));
        });
    }

    /** The cart counts once it lies still on the plate for a second. Blown out of its trench or through the floor, it is put back. */
    private static void watchCart(LiveSite live, int low, int still) {
        java.util.UUID cart = live.bodyId("cart");
        Vec3 at = cart == null ? null : SableBridge.position(live.level, cart), speed = cart == null ? null : SableBridge.velocity(live.level, cart);
        int now = 0;
        if (at != null && speed != null) {
            Vec3 local = at.subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (local.y < low - 3 || local.y > F + 0.4 && Math.abs(local.x - 0.5) > 2 && speed.length() < 0.4) live.resetBodies("cart");
            else if (Math.abs(local.x - 0.5) < 1.6 && Math.abs(local.z - PLATE_Z - 0.5) < 1.6 && local.y > low + 0.5 && speed.length() < 0.4) now = still + 1;
        }
        if (now >= 4) {
            live.facts().mark("plate", "cart");
            live.stage("cart_lit");
            live.sound(new BlockPos(0, low + 1, PLATE_Z), net.minecraft.sounds.SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.2f, 0.6f);
            live.openDoor("cart_out");
            return;
        }
        int next = now;
        live.after(5, () -> watchCart(live, low, next));
    }

    /** 3. The cave-in: a long tunnel, and a wave comes down it. */
    private static void caveIn(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-6, F, 102, 6, F + 7, 140, 2), null, F, Space.Bays.STRAIGHT);
        for (int z = 108; z <= 134; z += 6) {
            for (int x : new int[] {-5, 5}) s.box(x, F, z, x, F + 5, z, Blocks.STRIPPED_SPRUCE_WOOD);
            s.box(-5, F + 6, z, 5, F + 6, z, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        rack(site, s, "rack_cave", 4, 104);
        s.text(-3, F + 2, 105, "killclaude.text.short_fuse.cave");
        site.fights.add(new Site.Fight("cave_in", box(-6, F, 106, 6, F + 5, 140), List.of("cave_in"), List.of("cave_out"),
                List.of(ground(-3, F, 137), ground(0, F, 138), ground(3, F, 137), ground(-4, F, 132), ground(4, F, 132), ground(0, F, 130), ground(-2, F, 134), ground(2, F, 134)),
                18, 3, false, null, null).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.NORMAL)));
    }

    private static void porch(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-8, F, 148, 8, F + 7, 160, 2), null, F, Space.Bays.STRAIGHT);
        site.supply("porch", -7, F, 154, Direction.EAST);
        site.arrival("boss", 0.5, F, 155.5, 0);
        rack(site, s, "rack_porch", 5, 151);
        site.sensors.add(new Site.Sensor("sticks_porch", box(-8, F, 148, 8, F + 5, 160), true, 1e9, live -> live.run.party().forEach(Dynamite::fill), null));
    }

    /** 4. The Stamp Mill, and sticks that never run out. */
    private static void lastRoom(Site site, Sculpt s) {
        int cz = 186;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, 18.3, F, F + 14), null, F, Space.Bays.round(0.5, cz + 0.5, 12));
        site.fights.add(new Site.Fight("mill", box(-17, F, cz - 17, 17, F + 5, cz + 17), List.of("mill_in"), List.of("mill_out"),
                List.of(ground(-14, F, cz), ground(14, F, cz), ground(0, F, cz + 14), ground(-9, F, cz + 9), ground(9, F, cz + 9), ground(-13, F, cz - 4), ground(13, F, cz + 4), Site.air(-7, F + 8, cz + 5),
                        Site.air(7, F + 8, cz + 5)), 24, 3, true, null, null));
        Vec3 middle = new Vec3(0.5, F, cz + 0.5);
        site.bosses.put("mill", new Site.Boss(EnemyEntities.STAMP_MILL.id(), middle.add(0, 0, 8), (live, boss) -> ((StampMillEntity) boss).setRoom(new StampMillEntity.Room() {
            {
                live.after(100, () -> sticks(live, (StampMillEntity) boss));
            }

            @Override
            public Vec3 centre() {
                return live.site.world(middle);
            }

            @Override
            public double radius() {
                return 17;
            }
        }), (live, round) -> live.run.say(Component.translatable("killclaude.boss.stamp_mill.round" + round)), Dynamite::fill));
    }

    /** Sticks never run out while it stands. */
    private static void sticks(LiveSite live, StampMillEntity mill) {
        if (mill.isRemoved() || mill.isFreed()) return;
        live.playersHere().forEach(Dynamite::fill);
        live.after(100, () -> sticks(live, mill));
    }
}
