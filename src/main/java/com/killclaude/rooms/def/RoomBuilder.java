package com.killclaude.rooms.def;

import com.killclaude.rooms.kit.Frame;
import com.killclaude.rooms.kit.LayerKit;
import com.killclaude.rooms.kit.Painter;
import com.killclaude.rooms.kit.Roles;
import com.killclaude.rooms.kit.Slot;
import com.killclaude.rooms.shell.ShellResult;
import com.killclaude.rooms.shell.Zone;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The bespoke pass' tools (ROOM_KIT §4a, §4c). Positions are room-local; {@code y} is where feet
 * go, so the block under a zone's floor height is its floor. Ready physics assemblies are in
 * {@link Phys}.
 */
public final class RoomBuilder {
    private final Painter p;
    public final ShellResult shell;
    private final List<Marker> markers = new ArrayList<>();
    /** Boxes (x0, y0, z0, x1, y1, z1) dressing stays out of. */
    private final List<int[]> keepClear = new ArrayList<>();
    /** Blocks placed with {@link #block}: mechanism and own blocks, exempt from the kit's block rules. */
    private final LongOpenHashSet rawBlocks = new LongOpenHashSet();
    private final Map<String, Map<String, String>> controllers = new LinkedHashMap<>();

    public RoomBuilder(Painter p, ShellResult shell) {
        this.p = p;
        this.shell = shell;
    }

    public List<Marker> markers() {
        return markers;
    }

    public List<int[]> keepClearBoxes() {
        return keepClear;
    }

    public LongOpenHashSet rawBlocks() {
        return rawBlocks;
    }

    public Map<String, Map<String, String>> controllers() {
        return controllers;
    }

    // ---- Blocks --------------------------------------------------------------------------------

    public void set(int x, int y, int z, Slot slot) {
        p.set(x, y, z, slot);
    }

    /** Both corners are included. */
    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Slot slot) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.set(x, y, z, slot);
            }
        }
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.air(x, y, z);
            }
        }
    }

    /** A mechanism block or one of our own blocks: the same in every skin. Not for decoration. */
    public void block(int x, int y, int z, BlockState state) {
        p.set(x, y, z, state);
        rawBlocks.add(BlockPos.asLong(x, y, z));
    }

    /** A kit stair you climb by walking in direction {@code up}. */
    public void stairs(int x, int y, int z, Direction up) {
        p.set(x, y, z, p.kit.stairs().defaultBlockState().setValue(StairBlock.FACING, up));
    }

    /**
     * Places one of the kit's props. ({@code x}, {@code y}, {@code z}) is its left end as you look at
     * it, on the floor.
     *
     * @param facing the way the prop faces: away from the wall behind it
     */
    public void prop(Roles.Prop role, int x, int y, int z, Direction facing) {
        int[] size = LayerKit.propSize(role);
        Frame frame = p.frame(x, y, z, facing.getCounterClockWise(), facing, size[0], size[2]);
        p.kit.prop(role, frame);
    }

    /** Dressing stays out of this box. Both corners are included. */
    public void keepClear(int x0, int y0, int z0, int x1, int y1, int z1) {
        keepClear.add(new int[] {Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1)});
    }

    // ---- Markers -------------------------------------------------------------------------------

    private Marker marker(String kind, int x, int y, int z) {
        Marker marker = new Marker(kind, x, y, z);
        markers.add(marker);
        return marker;
    }

    /** Where the Pacer may put an enemy. Ground by default; chain {@code .air()} or {@code .turret()}. Dressing keeps off it. */
    public Marker spawn(int x, int y, int z) {
        keepClear(x - 1, y, z - 1, x + 1, y + 2, z + 1);
        return marker(Marker.SPAWN, x, y, z).ground();
    }

    /** Where a chest may stand; the Pacer rolls what is in it. Chain {@code .hide()} for one off the obvious route. */
    public Marker chest(int x, int y, int z) {
        keepClear(x, y, z, x, y + 1, z);
        return marker(Marker.CHEST, x, y, z);
    }

    public Marker pickup(int x, int y, int z) {
        keepClear(x, y, z, x, y + 1, z);
        return marker(Marker.PICKUP, x, y, z);
    }

    /** A named position a controller is bound to. */
    public Marker anchor(String name, int x, int y, int z) {
        Marker marker = marker(Marker.ANCHOR, x, y, z);
        marker.name = name;
        return marker;
    }

    /**
     * A sign with authored text, and its marker. It hangs on the block behind it if there is one,
     * otherwise it stands on the floor.
     *
     * @param facing the way the text faces
     */
    public Marker hintSign(int x, int y, int z, Direction facing, String translationKey) {
        Direction back = facing.getOpposite();
        boolean wall = !p.canvas.isOpen(x + back.getStepX(), y, z + back.getStepZ());
        p.set(x, y, z, wall
                ? Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing)
                : Blocks.BIRCH_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(facing)));
        p.canvas.blockEntity(x, y, z, signText(translationKey));
        rawBlocks.add(BlockPos.asLong(x, y, z));
        keepClear(x, y, z, x + facing.getStepX(), y + 1, z + facing.getStepZ());
        Marker marker = marker(Marker.HINT_SIGN, x, y, z);
        marker.facing = facing;
        marker.data.put("key", translationKey);
        return marker;
    }

    /**
     * The room's reset button: a stone button on the wall behind it. It must have a block to sit on;
     * the validator checks.
     *
     * @param facing the way the button faces: away from that wall
     */
    public Marker resetButton(int x, int y, int z, Direction facing) {
        p.set(x, y, z, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, facing));
        rawBlocks.add(BlockPos.asLong(x, y, z));
        keepClear(x, y - 1, z, x + facing.getStepX() * 2, y + 1, z + facing.getStepZ() * 2);
        Marker marker = marker(Marker.RESET_BUTTON, x, y, z);
        marker.facing = facing;
        return marker;
    }

    /** The ledge a player comes back to after falling into this pit zone (ROOMS §6a). */
    public Marker pit(Zone pit, String ledgeName, int x, int y, int z) {
        keepClear(x - 1, y, z - 1, x + 1, y + 1, z + 1);
        Marker marker = marker(Marker.RESPAWN, x, y, z);
        marker.name = ledgeName;
        marker.data.put("zone", pit.name);
        return marker;
    }

    /**
     * A viewpoint for the review shots ({@code gradlew roomShots}). Both positions are blocks; the
     * camera sits in the middle of the first and looks at the middle of the second.
     */
    public Marker camera(String name, int x, int y, int z, int lookX, int lookY, int lookZ) {
        Marker marker = marker(Marker.CAMERA, x, y, z);
        marker.name = name;
        marker.data.put("look", List.of(lookX, lookY, lookZ));
        return marker;
    }

    // ---- Physics (ROOM_KIT §5a). Most rooms use the ready pieces in Phys. -----------------------

    /** Hand-marked routes for the reachability check: {x0, y0, z0, x1, y1, z1}, standing block to standing block. */
    private final List<int[]> routes = new ArrayList<>();

    public List<int[]> routes() {
        return routes;
    }

    /**
     * Tells the reachability check that a player standing at the first position can get to the
     * second by a move it does not model: riding a lift, climbing a crate they pushed there.
     * One way. Positions are where feet go.
     */
    public void route(int x0, int y0, int z0, int x1, int y1, int z1) {
        routes.add(new int[] {x0, y0, z0, x1, y1, z1});
    }

    /**
     * Marks the blocks in a box as one physics body: exactly the blocks that are there when the room
     * is baked. Build them first. Loose (dynamic) with a mass of half a unit per block unless chained
     * otherwise. Both corners are included.
     */
    public Marker body(String name, int x0, int y0, int z0, int x1, int y1, int z1) {
        Marker marker = marker(Marker.BODY, Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1));
        marker.name = name;
        marker.data.put("to", List.of(Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1)));
        marker.data.put("motion", "dynamic");
        keepClear(x0, y0, z0, x1, y1, z1);
        return marker;
    }

    /**
     * Pins a body to the world with a hinge through the middle of a block of the body. Hinges to the
     * world are the only joint so far.
     *
     * @param axis the axis the body turns around
     */
    public Marker hinge(String body, int x, int y, int z, Direction.Axis axis) {
        Marker marker = marker(Marker.JOINT, x, y, z);
        marker.name = body + "_hinge";
        marker.data.put("type", "hinge");
        marker.data.put("body", body);
        marker.data.put("axis", axis.getName());
        return marker;
    }

    /**
     * Sends a kinematic body back and forth for ever between two offsets from where it was built,
     * waiting {@code dwell} seconds at each end. A vertical run is a lift.
     *
     * @param speed average blocks per second while moving
     */
    public Marker shuttle(String body, double fromX, double fromY, double fromZ, double toX, double toY, double toZ, double speed, double dwell) {
        Marker at = markers.stream().filter(m -> m.is(Marker.BODY) && body.equals(m.name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("shuttle(): no body named '" + body + "'"));
        Marker marker = marker(Marker.PATH, at.x, at.y, at.z);
        marker.name = body + "_path";
        marker.data.put("type", "shuttle");
        marker.data.put("body", body);
        marker.data.put("from", List.of(fromX, fromY, fromZ));
        marker.data.put("to", List.of(toX, toY, toZ));
        marker.data.put("speed", speed);
        marker.data.put("dwell", dwell);
        return marker;
    }

    /** A roll in [0, 1) that is the same in every skin (ROOM_KIT §5): for anything that places blocks by chance. */
    public double shapeRoll(int x, int y, int z, int salt) {
        return p.shapeRoll(x, y, z, salt);
    }

    public boolean isOpen(int x, int y, int z) {
        return p.canvas.isOpen(x, y, z);
    }

    /** A kit slab, in the top or the bottom half of its block. The same shape in every skin. */
    public void slab(int x, int y, int z, boolean top) {
        p.set(x, y, z, p.kit.slab().defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
    }

    /** Binds a puzzle controller (ROOM_KIT §4d) to this room. Chain {@code .bind(role, anchorName)}. */
    public Binding controller(String id) {
        return new Binding(controllers.computeIfAbsent(id, k -> new LinkedHashMap<>()));
    }

    public static final class Binding {
        private final Map<String, String> binds;

        private Binding(Map<String, String> binds) {
            this.binds = binds;
        }

        /** Hands the controller a named anchor, never a raw position. */
        public Binding bind(String role, String anchorName) {
            binds.put(role, anchorName);
            return this;
        }
    }

    /** Sign data with one translated line on the front, waxed so it can't be edited. */
    public static CompoundTag signText(String translationKey) {
        CompoundTag tag = new CompoundTag();
        tag.put("front_text", signSide("{\"translate\":\"" + translationKey + "\"}"));
        tag.put("back_text", signSide("\"\""));
        tag.putBoolean("is_waxed", true);
        return tag;
    }

    private static CompoundTag signSide(String secondLine) {
        ListTag messages = new ListTag();
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf(secondLine));
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf("\"\""));
        CompoundTag side = new CompoundTag();
        side.put("messages", messages);
        side.putString("color", "black");
        side.putBoolean("has_glowing_text", false);
        return side;
    }
}
