package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The four cold-room doors of Cold Storage (docs/layers/cold_storage/README.md §2, §12):
 * thick insulated brick-red doors set in snow banks with warm flanking lamps and a big lever.
 *
 * <p>Doors in {@code openSlots} have a lift car behind them and are registered in {@link Site#slots}.
 * Shut doors (such as {@code door_north} and {@code door_high}, or any slot without a branch yet)
 * are iced over and NOT added to {@link Site#slots}, since {@link com.killclaude.layout.Layer#deal}
 * requires at least as many sealed branches as open door slots.
 */
final class ColdDoors {
    private ColdDoors() {}

    static final List<String> ALL_DOORS = List.of("door_west", "door_east", "door_north", "door_high");

    private static final BlockState HANGING_LANTERN =
            Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    private static final BlockState DOOR_LEAF = Blocks.RED_CONCRETE.defaultBlockState();

    private static final Look CAR = new Look() {
        {
            dark = roof = Mix.of(Blocks.SPRUCE_PLANKS);
            deck = Onb.DECK;
            deckRim = Mix.of(Blocks.SPRUCE_PLANKS);
            stand = Blocks.SPRUCE_LOG.defaultBlockState();
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }
    };

    static void build(Site site, Sculpt s, List<String> openSlots) {
        for (String id : ALL_DOORS) {
            coldDoor(site, s, ColdStorage.plot(id), openSlots.contains(id));
        }
    }

    private static void coldDoor(Site site, Sculpt s, Plot p, boolean open) {
        Direction front = p.faces();
        Direction back = front.getOpposite();
        Direction right = front.getClockWise();
        int fx = front.getStepX(), fz = front.getStepZ();
        int bx = back.getStepX(), bz = back.getStepZ();
        int rx = right.getStepX(), rz = right.getStepZ();

        int ox = p.x() - fx * 2;
        int oy = p.y();
        int oz = p.z() - fz * 2;
        int feet = oy + 1;

        // Sculptural snow bank hugging and framing the cold-room door (w = -8..8, depth 0..7)
        for (int w = -8; w <= 8; w++) {
            double normW = Math.abs(w) / 8.0;
            for (int d = 0; d <= 7; d++) {
                int bankH = Math.max(2, (int) Math.round(12.0 * Math.max(0.20, 1.0 - 0.72 * normW * normW) - d * 0.45));
                int px = ox + rx * w + bx * d;
                int pz = oz + rz * w + bz * d;
                for (int h = 0; h <= bankH; h++) {
                    boolean snowSurface = h >= bankH - 1 || (d == 0 && Math.abs(w) >= 5);
                    s.set(px, oy + h, pz, snowSurface ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE);
                }
            }
            if (Math.abs(w) >= 6) {
                int cheekH = Math.max(2, 10 - Math.abs(w));
                int cx = ox + rx * w + fx;
                int cz = oz + rz * w + fz;
                for (int h = 0; h <= cheekH; h++) {
                    s.set(cx, oy + h, cz, Blocks.SNOW_BLOCK);
                }
            }
        }

        // Heavy bright iron & smooth-quartz surround (w = -4..4, h = 1..10) + bold brick-red door leaf
        for (int w = -4; w <= 4; w++) {
            for (int h = 1; h <= 10; h++) {
                boolean frame = Math.abs(w) == 4 || h == 10;
                int dx = ox + rx * w;
                int dz = oz + rz * w;
                Block b;
                if (frame) {
                    boolean ironAccent = (Math.abs(w) == 4 && (h == 1 || h == 10)) || (h == 10 && Math.abs(w) == 3);
                    b = ironAccent ? Blocks.IRON_BLOCK : Blocks.SMOOTH_QUARTZ;
                } else if (w == 0 && (h == 4 || h == 5)) {
                    b = Blocks.IRON_BLOCK;
                } else if (h == 3 || h == 6 || h == 9) {
                    b = Blocks.DEEPSLATE_TILES;
                } else {
                    b = Blocks.RED_CONCRETE;
                }
                s.set(dx, oy + h, dz, b);
                if (!open) {
                    s.set(dx + bx, oy + h, dz + bz, Blocks.IRON_BLOCK);
                }
            }
        }

        // Proud doorway jambs, bright ochre lintel bar, and hanging lanterns
        for (int side : new int[] {-4, 4}) {
            int jx = ox + rx * side + fx;
            int jz = oz + rz * side + fz;
            for (int h = 1; h <= 10; h++) {
                s.set(jx, oy + h, jz, (h == 1 || h == 10) ? Blocks.IRON_BLOCK : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int w = -2; w <= 2; w++) {
            s.set(ox + fx + rx * w, oy + 10, oz + fz + rz * w, Blocks.OCHRE_FROGLIGHT);
        }
        for (int side : new int[] {-3, 3}) {
            s.set(ox + fx + rx * side, oy + 10, oz + fz + rz * side, Blocks.IRON_BLOCK);
            s.set(ox + fx + rx * side, oy + 9, oz + fz + rz * side, HANGING_LANTERN);
        }
        for (int w = -4; w <= 4; w++) {
            s.set(ox + fx + rx * w, oy + 11, oz + fz + rz * w, Blocks.SNOW_BLOCK);
        }

        // Flanking lantern brazier posts
        for (int side : new int[] {-5, 5}) {
            int px = ox + rx * side + fx * 2;
            int pz = oz + rz * side + fz * 2;
            s.set(px, oy, pz, Blocks.SNOW_BLOCK);
            s.set(px, oy + 1, pz, Blocks.SMOOTH_QUARTZ);
            s.set(px, oy + 2, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 3, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 4, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 5, pz, Blocks.OCHRE_FROGLIGHT);
            s.set(px, oy + 6, pz, Blocks.LANTERN);
        }

        // Big lever on an iron housing to the right of the door
        int lx = ox + rx * 4 + fx * 2;
        int lz = oz + rz * 4 + fz * 2;
        s.set(lx, oy, lz, Blocks.SNOW_BLOCK);
        s.set(lx, oy + 1, lz, Blocks.IRON_BLOCK);
        s.set(lx, oy + 2, lz, Blocks.IRON_BLOCK);
        s.set(lx, oy + 3, lz, Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, front));

        if (!open) {
            // Iced-over shut door (§2: "A shut one is iced over")
            iceOver(s, ox, oy, oz, fx, fz, rx, rz);
            return;
        }

        // Carve a lift car behind the door and wire the branch slot + portal + gate.
        int carX = ox + bx * 4;
        int carZ = oz + bz * 4;
        Look before = s.look;
        s.look = CAR;
        Halls.car(s, carX, carZ, oy, front);
        s.look = before;

        // Clear passage through the door leaf (w = -2..2, h = 1..4) and both sides so LevelChecks.door passes.
        for (int w = -2; w <= 2; w++) {
            for (int d = -1; d <= 2; d++) {
                int px = ox + rx * w + bx * d;
                int pz = oz + rz * w + bz * d;
                s.set(px, oy, pz, Blocks.SNOW_BLOCK);
                for (int h = 1; h <= 4; h++) {
                    s.set(px, oy + h, pz, Sculpt.AIR);
                }
            }
        }

        String gate = "gate_" + p.id();
        BlockPos a = new BlockPos(ox + rx * -2, feet, oz + rz * -2);
        BlockPos b = new BlockPos(ox + rx * 2, feet + 3, oz + rz * 2);
        site.door(gate, Math.min(a.getX(), b.getX()), feet, Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), feet + 3, Math.max(a.getZ(), b.getZ()), DOOR_LEAF, true);
        site.slots.add(p.id());
        site.portals.add(new Site.Portal(gate, box(carX - 2, feet, carZ - 2, carX + 2, feet + 2, carZ + 2), true, "wing:" + p.id()));
        BlockPos in = p.approach();
        site.arrival(gate, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, front.toYRot());
        site.labels.put(gate, new Vec3(ox + 0.5 + fx * 2.5, oy + 7.5, oz + 0.5 + fz * 2.5));

        site.stage(p.id() + "_shut", to -> iceOver(to, ox, oy, oz, fx, fz, rx, rz));
        site.onSetup.add(live -> onSetup(live, p.id()));
    }

    private static void iceOver(Sculpt s, int ox, int oy, int oz, int fx, int fz, int rx, int rz) {
        for (int w = -3; w <= 3; w++) {
            for (int h = 1; h <= 4; h++) {
                if ((Math.abs(w) + h) % 2 == 0 || h == 1) {
                    s.set(ox + fx + rx * w, oy + h, oz + fz + rz * w, Blocks.PACKED_ICE);
                }
            }
        }
    }

    private static void onSetup(LiveSite live, String slot) {
        if (live.run.wingAt(slot) == null) {
            live.stage(slot + "_shut");
        }
    }
}
