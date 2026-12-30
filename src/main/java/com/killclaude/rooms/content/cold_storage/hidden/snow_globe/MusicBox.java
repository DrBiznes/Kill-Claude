package com.killclaude.rooms.content.cold_storage.hidden.snow_globe;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The foot of The Snow Globe (docs/layers/cold_storage/README.md §4a): three drums of a music box stand in three alcoves, and the snow
 * leaves only one of them free. The small globe on the table in the middle has a key, and a turn of it moves the snow on to the next.
 * Wound up, a drum plays for as long as the lamps over it burn. While all three play, the way up is open for good.
 *
 * <p>The one with the most lamps has to be first and the one with the fewest last, and that is not the order the snow goes in:
 * whoever winds each as it comes free always loses the middle one. Server thread only.
 */
public final class MusicBox {
    /** One drum: which way its alcove lies from the table, how many lamps it burns for and the note it plays. */
    private record Drum(Direction way, int lamps, float pitch) {}

    /** In the order the snow frees them. */
    private static final List<Drum> DRUMS = List.of(new Drum(Direction.NORTH, 2, 1.5f), new Drum(Direction.EAST, 3, 1.26f), new Drum(Direction.SOUTH, 7, 1.0f));
    static final int LAMP = 69;
    private static final int RUMBLE = 30, FRONT = 12, BACK = 17, HALF = 3, TALL = 5;
    private static final BlockState SNOW = Blocks.SNOW_BLOCK.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    private final LiveSite live;
    private final BlockPos middle;
    private int free;
    private boolean shaking;
    /** The game time each drum runs down at. */
    private final long[] until = new long[DRUMS.size()];

    private MusicBox(LiveSite live, BlockPos middle) {
        this.live = live;
        this.middle = middle;
    }

    public static MusicBox of(LiveSite live) {
        return (MusicBox) live.memory().get("music_box");
    }

    /** @param middle feet of the room's middle, seven high and 19 wide each way, with the stair up behind {@code west} of it */
    static void build(Site site, Sculpt s, BlockPos middle, int top) {
        int cx = middle.getX(), feet = middle.getY(), cz = middle.getZ();
        // The stair has walls, and one door for people who come in.
        for (int side : new int[] {-3, 3}) s.box(cx - 16, feet, cz + side, cx - 5, top, cz + side, Blocks.DARK_OAK_PLANKS);
        s.box(cx - 5, feet, cz - 3, cx - 5, top, cz + 3, Blocks.DARK_OAK_PLANKS);
        for (int side : new int[] {-3, 3}) for (int x : new int[] {cx - 14, cx - 9}) s.set(x, feet + 5, cz + side, Blocks.OCHRE_FROGLIGHT);
        s.box(cx - 16, feet + 4, cz - 2, cx - 16, top, cz + 2, Blocks.DARK_OAK_PLANKS);
        Halls.gate(site, s, "globe_stair", cx - 16, feet, cz, Direction.WEST, true);

        // The table with the small globe, and its key.
        s.box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1, Blocks.DARK_OAK_PLANKS);
        s.set(cx, feet, cz, Blocks.OCHRE_FROGLIGHT);
        s.box(cx - 1, feet + 1, cz - 1, cx + 1, feet + 3, cz + 1, BuildingBlocks.CLEAR_GLASS.get());
        s.set(cx, feet + 1, cz, Blocks.SNOW_BLOCK);
        s.set(cx, feet + 2, cz, Blocks.SPRUCE_PLANKS);
        s.set(cx, feet + 3, cz, Blocks.SNOW_BLOCK);
        s.set(cx + 2, feet, cz, Blocks.GOLD_BLOCK);
        BlockPos key = middle.offset(2, 1, 0);
        lever(s, key, Direction.EAST);
        site.interacts.add(new Site.Interact("foot_key", key, (live, player) -> of(live).shake()));
        s.text(key.getX(), key.getY(), key.getZ(), "killclaude.text.snow_globe.foot_key");
        // What it is all for, read on the way in and again at the shut stair.
        s.text(cx - 17, feet, cz + 3, "killclaude.text.snow_globe.foot");

        for (int i = 0; i < DRUMS.size(); i++) {
            Drum drum = DRUMS.get(i);
            for (int side : new int[] {-HALF - 1, HALF + 1}) wall(s, middle, drum.way, FRONT, BACK + 1, side, side, 0, top - feet, Blocks.DARK_OAK_LOG.defaultBlockState());
            wall(s, middle, drum.way, BACK + 1, BACK + 1, -HALF, HALF, 0, top - feet, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            wall(s, middle, drum.way, FRONT, FRONT + 1, -HALF, HALF, TALL, top - feet, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            // The drum lies across, with its pins, and its crank in front.
            wall(s, middle, drum.way, BACK - 1, BACK, -HALF, HALF, 1, 3, Blocks.WAXED_CUT_COPPER.defaultBlockState());
            for (int k = 0; k < 7; k++) wall(s, middle, drum.way, BACK - 1, BACK - 1, k - 3, k - 3, 1 + k * (i + 2) % 3, 1 + k * (i + 2) % 3, Blocks.GOLD_BLOCK.defaultBlockState());
            for (int side : new int[] {-HALF, HALF}) wall(s, middle, drum.way, BACK - 1, BACK, side, side, 0, 0, Blocks.DARK_OAK_LOG.defaultBlockState());
            wall(s, middle, drum.way, BACK - 1, BACK - 1, 0, 0, TALL, TALL, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            for (int lamp = 0; lamp < drum.lamps; lamp++) {
                BlockPos at = lamp(middle, drum, lamp);
                s.set(at.getX(), at.getY(), at.getZ(), bulb(false));
            }
            BlockPos crank = crank(middle, drum);
            s.set(crank.getX(), feet, crank.getZ(), Blocks.GOLD_BLOCK);
            lever(s, crank, drum.way.getOpposite());
            s.text(crank.getX(), crank.getY(), crank.getZ(), "killclaude.text.snow_globe.crank");
            int nth = i;
            site.interacts.add(new Site.Interact("foot_crank_" + i, crank, (live, player) -> of(live).wind(nth)));
        }
        site.onSetup.add(live -> {
            MusicBox box = new MusicBox(live, middle);
            live.memory().put("music_box", box);
            box.snow();
            if (live.facts().has("snow_globe", "foot")) live.openDoor("globe_stair");
        });
    }

    private static void lever(Sculpt s, BlockPos at, Direction faces) {
        s.set(at.getX(), at.getY(), at.getZ(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, faces));
    }

    private static BlockPos at(BlockPos middle, Direction way, int out, int side, int up) {
        return middle.relative(way, out).relative(way.getClockWise(), side).above(up);
    }

    private static void wall(Sculpt s, BlockPos middle, Direction way, int out0, int out1, int side0, int side1, int up0, int up1, BlockState block) {
        for (int out = out0; out <= out1; out++) for (int side = side0; side <= side1; side++) for (int up = up0; up <= up1; up++) {
            BlockPos p = at(middle, way, out, side, up);
            s.set(p.getX(), p.getY(), p.getZ(), block);
        }
    }

    private static BlockPos crank(BlockPos middle, Drum drum) {
        return at(middle, drum.way, BACK - 2, 0, 1);
    }

    private static BlockPos lamp(BlockPos middle, Drum drum, int nth) {
        return at(middle, drum.way, FRONT, nth - (drum.lamps - 1) / 2, TALL);
    }

    private static BlockState bulb(boolean lit) {
        return Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, lit);
    }

    /** Fills the front of every alcove but the free one. Whoever is inside is put out in front of it. */
    private void snow() {
        for (int i = 0; i < DRUMS.size(); i++) {
            Direction way = DRUMS.get(i).way;
            for (int out = FRONT; out <= FRONT + 1; out++) for (int side = -HALF; side <= HALF; side++) for (int up = 0; up < TALL; up++) live.set(at(middle, way, out, side, up), i == free ? AIR : SNOW);
            if (i == free) continue;
            AABB inside = live.site.world(new AABB(Vec3.atLowerCornerOf(at(middle, way, FRONT, -HALF, 0)), Vec3.atLowerCornerOf(at(middle, way, BACK, HALF, TALL))).inflate(0.5).expandTowards(1, 0, 1));
            for (ServerPlayer player : live.playersHere()) {
                if (inside.intersects(player.getBoundingBox())) live.run.teleport(player, live.site.world(Vec3.atBottomCenterOf(at(middle, way, FRONT - 2, 0, 0))), player.getYRot());
            }
        }
    }

    private void shake() {
        if (shaking) return;
        shaking = true;
        live.sound(middle, SoundEvents.RAVAGER_ROAR, 0.8f, 1.2f);
        puff(30);
        live.after(RUMBLE, () -> {
            shaking = false;
            free = (free + 1) % DRUMS.size();
            snow();
            live.sound(middle, SoundEvents.SNOW_BREAK, 2, 0.6f);
            puff(90);
        });
    }

    private void puff(int much) {
        Vec3 at = live.site.world(Vec3.atBottomCenterOf(middle.above(3)));
        live.level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, much, 8, 1.5, 8, 0.05);
    }

    private void wind(int nth) {
        if (live.facts().has("snow_globe", "foot")) return;
        boolean ran = plays(nth);
        until[nth] = live.level.getGameTime() + (long) DRUMS.get(nth).lamps * LAMP;
        live.sound(crank(middle, DRUMS.get(nth)), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 1.2f, 0.7f);
        if (!ran) play(nth);
        int playing = 0;
        for (int i = 0; i < DRUMS.size(); i++) if (plays(i)) playing++;
        int now = playing;
        live.playersHere().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.snow_globe.playing", now, DRUMS.size()), true));
        for (int i = 0; i < DRUMS.size(); i++) if (!plays(i)) return;
        live.facts().mark("snow_globe", "foot");
        live.openDoor("globe_stair");
        // Said, shown and heard: nobody in an alcove sees the stair's door.
        live.sound(middle.west(16), SoundEvents.PLAYER_LEVELUP, 2, 1.2f);
        live.sound(middle, SoundEvents.BELL_RESONATE, 2, 1);
        for (ServerPlayer player : live.playersHere()) live.run.title(player, Component.translatable("killclaude.snow_globe.foot_done"), Component.translatable("killclaude.snow_globe.foot_done.sub"));
        for (int i = 0; i < DRUMS.size(); i++) until[i] = Math.max(until[i], live.level.getGameTime() + 100);
    }

    /** A drum plays its note twice a second, and its lamps go out one by one. */
    private void play(int nth) {
        Drum drum = DRUMS.get(nth);
        long left = until[nth] - live.level.getGameTime();
        for (int lamp = 0; lamp < drum.lamps; lamp++) live.set(lamp(middle, drum, lamp), bulb(left > (long) lamp * LAMP));
        if (left <= 0) {
            live.sound(crank(middle, drum), SoundEvents.NOTE_BLOCK_BASS.value(), 1, 0.6f);
            return;
        }
        live.sound(crank(middle, drum), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, drum.pitch);
        live.after(10, () -> play(nth));
    }

    // ---- For the robot ---------------------------------------------------------------------------------

    public boolean plays(int nth) {
        return live.level.getGameTime() < until[nth];
    }

    public int free() {
        return free;
    }

    public boolean shaking() {
        return shaking;
    }
}
