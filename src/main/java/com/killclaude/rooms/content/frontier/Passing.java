package com.killclaude.rooms.content.frontier;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What goes past The Heist's train, which itself stands still: the ground in bands, telegraph poles, rocks and the canyon's walls,
 * all of them pictures of blocks that slide back along the train, and the bends, where everything loose slides to the outside.
 *
 * <p>The land is one endless strip cut into pieces of {@link #PIECE} blocks. Which piece is where follows from the time alone, so
 * only the pieces near the players exist, and each looks the same whenever it is asked for.
 */
public final class Passing {
    private Passing() {}

    /** Blocks a tick: sixteen a second. */
    static final double SPEED = 0.8;
    static final int PIECE = 40, STEP = 5, NEAR = 100;
    static final int BEND_EVERY = 600, BEND_WARNS = 30, BEND_LASTS = 60;
    /** What a bend adds to a loose thing, in blocks a second every other tick, and to a player in the air, in blocks a tick. */
    static final double BEND_PUSH = 1.5, BEND_PLAYER = 0.07;
    private static final String TAG = "kc_passing";
    private static final Block[] GROUND = {Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE, Blocks.ORANGE_TERRACOTTA};
    private static final Block[] ROCK = {Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE};
    /** How many pieces are shown and how many bends have come since the game started: a robot asks. */
    public static int shown, bends;

    private record Part(Entity entity, double x, double y, double z) {}

    static void start(LiveSite live, int floor, int from, int to, List<String> loose) {
        Map<Integer, List<Part>> pieces = new HashMap<>();
        live.after(STEP, () -> step(live, floor, pieces, 0));
        live.after(BEND_EVERY / 2, () -> bend(live, floor, from, to, loose, 1));
    }

    // ---- The land -------------------------------------------------------------------------------

    private static void step(LiveSite live, int floor, Map<Integer, List<Part>> pieces, long ticks) {
        live.after(STEP, () -> step(live, floor, pieces, ticks + STEP));
        List<ServerPlayer> here = live.playersHere();
        if (here.isEmpty()) {
            pieces.values().forEach(piece -> piece.forEach(part -> part.entity().discard()));
            pieces.clear();
            shown = 0;
            return;
        }
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE, gone = ticks * SPEED;
        for (ServerPlayer player : here) {
            double z = player.getZ() - live.site.origin.getZ();
            low = Math.min(low, z);
            high = Math.max(high, z);
        }
        int first = (int) Math.floor((low - NEAR + gone) / PIECE), last = (int) Math.floor((high + NEAR + gone) / PIECE);
        pieces.entrySet().removeIf(piece -> {
            if (piece.getKey() >= first && piece.getKey() <= last) return false;
            piece.getValue().forEach(part -> part.entity().discard());
            return true;
        });
        for (int index = first; index <= last; index++) {
            double z = (double) index * PIECE - gone;
            List<Part> piece = pieces.get(index);
            if (piece == null) pieces.put(index, piece(live, floor, index, z));
            else for (Part part : piece) {
                Vec3 to = live.site.world(new Vec3(part.x(), part.y(), z + part.z()));
                part.entity().setPos(to);
                part.entity().hasImpulse = true;
            }
        }
        shown = pieces.size();
    }

    /** One piece of the land: a band of ground, a pole beside the line, a rock on each side, and the canyon's two walls. */
    private static List<Part> piece(LiveSite live, int floor, int index, double z) {
        List<Part> parts = new ArrayList<>();
        java.util.Random random = new java.util.Random(index * 0x9E3779B97F4A7C15L);
        int ground = floor - 6;
        add(live, parts, GROUND[Math.floorMod(index, GROUND.length)], 0, ground - 1, PIECE / 2.0, z, 120, 1, PIECE);
        // The pole: a post, a bar across, and it stands where an arm from the roof's edge could reach.
        add(live, parts, Blocks.STRIPPED_SPRUCE_LOG, 8, ground, 10, z, 0.5f, 14, 0.5f);
        add(live, parts, Blocks.STRIPPED_SPRUCE_LOG, 8, ground + 12.5, 10, z, 3, 0.4f, 0.4f);
        for (int side = -1; side <= 1; side += 2) {
            float wide = 4 + random.nextInt(8), tall = 3 + random.nextInt(14), deep = 4 + random.nextInt(10);
            add(live, parts, ROCK[random.nextInt(ROCK.length)], side * (16 + random.nextInt(18)), ground, 4 + random.nextInt(PIECE - 16), z, wide, tall, deep);
            if (random.nextInt(3) == 0) add(live, parts, Blocks.CACTUS, side * (10 + random.nextInt(4)), ground, random.nextInt(PIECE), z, 1, 3 + random.nextInt(3), 1);
            // The wall steps up and down from piece to piece, and has a paler band along its top.
            float high = 22 + random.nextInt(20);
            add(live, parts, Blocks.RED_TERRACOTTA, side * 56, ground, PIECE / 2.0, z, 12, high, PIECE);
            add(live, parts, Blocks.WHITE_TERRACOTTA, side * 56, ground + high, PIECE / 2.0, z, 12, 3, PIECE);
        }
        return parts;
    }

    /** A block stretched to a size, with the middle of its foot at the given place of the piece. */
    private static void add(LiveSite live, List<Part> parts, Block block, double x, double y, double along, double z, float wide, float tall, float deep) {
        CompoundTag tag = new CompoundTag(), shape = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(block.defaultBlockState()));
        shape.put("translation", LiveSite.floats(-wide / 2, 0, -deep / 2));
        shape.put("left_rotation", LiveSite.floats(0, 0, 0, 1));
        shape.put("right_rotation", LiveSite.floats(0, 0, 0, 1));
        shape.put("scale", LiveSite.floats(wide, tall, deep));
        tag.put("transformation", shape);
        tag.putInt("teleport_duration", STEP);
        tag.putFloat("view_range", 6);
        tag.putFloat("width", Math.max(wide, deep) + 2);
        tag.putFloat("height", tall + 2);
        Entity entity = live.spawnDisplay(tag, TAG, new Vec3(x, y, z + along));
        if (entity != null) parts.add(new Part(entity, x, y, along));
    }

    // ---- The bends ------------------------------------------------------------------------------

    /** A warning, then three seconds in which everything loose slides to the outside, and so does whoever is in the air. */
    private static void bend(LiveSite live, int floor, int from, int to, List<String> loose, int side) {
        live.after(BEND_EVERY, () -> bend(live, floor, from, to, loose, -side));
        List<ServerPlayer> here = live.playersHere();
        if (here.isEmpty()) return;
        for (ServerPlayer player : here) {
            if (onTrain(live, player, floor, from, to)) player.displayClientMessage(Component.translatable("killclaude.frontier.bend." + (side > 0 ? "east" : "west")), true);
            live.level.playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.5f, 0.5f);
        }
        bends++;
        for (int tick = BEND_WARNS; tick < BEND_WARNS + BEND_LASTS; tick += 2) live.after(tick, () -> {
            for (String id : loose) {
                UUID body = live.bodyId(id);
                Vec3 at = body == null ? null : SableBridge.position(live.level, body);
                // Up to the car's edge and no further: what goes over it is pushed by somebody, not by the bend.
                if (at != null && side * (at.x - live.site.origin.getX() - 0.5) < 1.6) SableBridge.addVelocity(live.level, body, new Vec3(side * BEND_PUSH, 0, 0));
            }
            for (ServerPlayer player : live.playersHere()) {
                if (player.onGround() || player.isSpectator() || !onTrain(live, player, floor, from, to)) continue;
                player.setDeltaMovement(player.getDeltaMovement().add(side * BEND_PLAYER * 2, 0, 0));
                player.hurtMarked = true;
            }
        });
    }

    private static boolean onTrain(LiveSite live, ServerPlayer player, int floor, int from, int to) {
        BlockPos at = player.blockPosition().subtract(live.site.origin);
        return at.getZ() >= from && at.getZ() <= to && at.getY() >= floor - 1 && Math.abs(at.getX()) <= 6;
    }
}
