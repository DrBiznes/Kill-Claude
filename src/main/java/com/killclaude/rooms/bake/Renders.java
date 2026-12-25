package com.killclaude.rooms.bake;

import com.killclaude.rooms.def.Marker;
import com.killclaude.rooms.shell.ShellResult;
import com.killclaude.rooms.shell.Zone;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Flat review pictures drawn from block map colours (ROOM_KIT §9c): plan, wall elevations and
 * sections. Instant and game-free, so an agent can look at a room right after a bake.
 */
public final class Renders {
    private Renders() {}

    private static final int ENVELOPE = 0xFF34343A;
    private static final int CUT = 0xFF26262B;

    public static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    /** -1 for air and blocks with no map colour. */
    private static int color(BlockState state) {
        if (state == null || state.isAir()) return -1;
        MapColor color = state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return color == MapColor.NONE ? -1 : color.col;
    }

    private static boolean seeThrough(BlockState state) {
        return state.getBlock() instanceof TransparentBlock;
    }

    private static int shade(int rgb, double factor) {
        int r = (int) Math.max(0, Math.min(255, ((rgb >> 16) & 0xFF) * factor));
        int g = (int) Math.max(0, Math.min(255, ((rgb >> 8) & 0xFF) * factor));
        int b = (int) Math.max(0, Math.min(255, (rgb & 0xFF) * factor));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int blend(int rgb, int tint, double amount) {
        int r = (int) (((rgb >> 16) & 0xFF) * (1 - amount) + ((tint >> 16) & 0xFF) * amount);
        int g = (int) (((rgb >> 8) & 0xFF) * (1 - amount) + ((tint >> 8) & 0xFF) * amount);
        int b = (int) ((rgb & 0xFF) * (1 - amount) + (tint & 0xFF) * amount);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static BufferedImage scaled(int[][] argb, int scale) {
        int w = argb.length, h = argb[0].length;
        BufferedImage image = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                for (int a = 0; a < scale; a++) {
                    for (int b = 0; b < scale; b++) image.setRGB(i * scale + a, j * scale + b, argb[i][j]);
                }
            }
        }
        return image;
    }

    /**
     * Top-down with the ceiling off. Walls are cut two blocks above the floor beside them; lower is
     * darker. North is up.
     *
     * @param overlay draw sockets and zone names (the review plan); off for the 1 px map texture
     */
    public static BufferedImage plan(Canvas c, ShellResult r, int scale, boolean overlay) {
        return plan(c, r, scale, overlay, java.util.List.of(), java.util.List.of());
    }

    /**
     * The review plan with markers and the critical path drawn on. Marker colours: spawns red
     * (ground), pink (air) and dark red (turret); chests gold, hidden ones brown; pickups green; the
     * reset button blue; respawn ledges cyan; hint signs white; anchors grey; cameras black. The
     * path from {@code in} to {@code out} is a green line.
     */
    public static BufferedImage plan(Canvas c, ShellResult r, int scale, boolean overlay, java.util.List<Marker> markers, java.util.List<int[]> path) {
        int[][] px = new int[c.sizeX()][c.sizeZ()];
        for (int x = c.minX(); x <= c.maxX(); x++) {
            for (int z = c.minZ(); z <= c.maxZ(); z++) {
                Zone zone = r.zoneAt(x, z);
                int from, base;
                if (zone != null) {
                    from = zone.ceiling() - 1;
                    base = zone.floor() - 1;
                } else {
                    from = Integer.MIN_VALUE;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            Zone near = r.zoneAt(x + dx, z + dz);
                            if (near != null) from = Math.max(from, near.floor() + 2);
                        }
                    }
                    if (from == Integer.MIN_VALUE) {
                        px[x - c.minX()][z - c.minZ()] = overlay ? ENVELOPE : 0;
                        continue;
                    }
                    base = from - 3;
                }
                int tint = -1, found = 0xFF000000;
                for (int y = from; y >= c.minY(); y--) {
                    BlockState state = c.get(x, y, z);
                    int rgb = color(state);
                    if (rgb == -1) continue;
                    if (seeThrough(state)) {
                        tint = rgb;
                        continue;
                    }
                    found = shade(rgb, Math.max(0.4, Math.min(1.12, 0.84 + 0.045 * (y - base))));
                    break;
                }
                px[x - c.minX()][z - c.minZ()] = tint == -1 ? found : blend(found, tint, 0.35);
            }
        }
        BufferedImage image = scaled(px, scale);
        if (!overlay) return image;
        Graphics2D g = image.createGraphics();
        try {
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, scale + 3)));
            for (ShellResult.Socket socket : r.sockets) {
                int sx = (socket.x() - c.minX()) * scale, sz = (socket.z() - c.minZ()) * scale;
                g.setColor(new Color(0xFF8A00));
                g.fillRect(sx - scale, sz - scale, scale * 3, scale * 3);
                g.setColor(Color.BLACK);
                g.drawString(socket.name(), sx - scale + 2, sz + scale / 2 + 2);
            }
            for (ShellResult.ZoneArea area : r.areas) {
                g.setColor(new Color(0x2060C0));
                g.drawString(area.zone.name + " y" + area.zone.floor(), (area.minX - c.minX()) * scale + 3 * scale, (area.minZ - c.minZ()) * scale + 4 * scale);
            }
            g.setColor(new Color(0x18A040));
            g.setStroke(new java.awt.BasicStroke(Math.max(1f, scale / 5f)));
            for (int i = 1; i < path.size(); i++) {
                int[] a = path.get(i - 1), b = path.get(i);
                g.drawLine((a[0] - c.minX()) * scale + scale / 2, (a[2] - c.minZ()) * scale + scale / 2,
                        (b[0] - c.minX()) * scale + scale / 2, (b[2] - c.minZ()) * scale + scale / 2);
            }
            for (Marker marker : markers) {
                // A physics body: its box in magenta (driven ones in violet), its sweep volume as a thin outline.
                if (marker.is(Marker.BODY)) {
                    g.setColor(new Color(marker.dynamic() ? 0xE020C0 : 0x7030E0));
                    int[] sweep = marker.sweepBox(), box = marker.box();
                    g.setStroke(new java.awt.BasicStroke(1f));
                    if (sweep != null) {
                        g.drawRect((sweep[0] - c.minX()) * scale, (sweep[2] - c.minZ()) * scale, (sweep[3] - sweep[0] + 1) * scale - 1, (sweep[5] - sweep[2] + 1) * scale - 1);
                    }
                    g.setStroke(new java.awt.BasicStroke(Math.max(2f, scale / 4f)));
                    g.drawRect((box[0] - c.minX()) * scale + 1, (box[2] - c.minZ()) * scale + 1, (box[3] - box[0] + 1) * scale - 3, (box[5] - box[2] + 1) * scale - 3);
                    continue;
                }
                if (marker.is(Marker.PATH)) continue;
                int colour = switch (marker.kind) {
                    case Marker.SPAWN -> marker.mode().equals("air") ? 0xFF70B0 : marker.mode().equals("turret") ? 0x901010 : 0xE02020;
                    case Marker.CHEST -> marker.hidden() ? 0x8A5A20 : 0xE0A800;
                    case Marker.PICKUP -> 0x20B020;
                    case Marker.RESET_BUTTON -> 0x2050E0;
                    case Marker.RESPAWN -> 0x00B0C0;
                    case Marker.HINT_SIGN -> 0xFFFFFF;
                    case Marker.CAMERA -> 0x000000;
                    case Marker.JOINT -> 0xE020C0;
                    default -> 0x808080;
                };
                int mx = (marker.x - c.minX()) * scale, mz = (marker.z - c.minZ()) * scale, inset = Math.max(1, scale / 5);
                g.setColor(Color.BLACK);
                g.fillOval(mx + inset - 1, mz + inset - 1, scale - 2 * inset + 2, scale - 2 * inset + 2);
                g.setColor(new Color(colour));
                g.fillOval(mx + inset, mz + inset, scale - 2 * inset, scale - 2 * inset);
            }
        } catch (RuntimeException e) {
            // No fonts on this machine: the plan is still useful without labels.
        } finally {
            g.dispose();
        }
        return image;
    }

    /**
     * A flat view of the walls on one side of the room, seen from inside. For each column it starts at
     * the play-volume block nearest that side and looks outward, so recesses, alcoves and window
     * boxes show as darker the deeper they go. Floors and ceilings appear as a dark cut.
     */
    public static BufferedImage elevation(Canvas c, ShellResult r, Direction side, int scale) {
        boolean alongX = side.getAxis() == Direction.Axis.Z;
        int span = alongX ? c.sizeX() : c.sizeZ();
        int[][] px = new int[span][c.sizeY()];
        // Seen from inside: looking north or east, the lower coordinate is on the left.
        boolean flip = side == Direction.SOUTH || side == Direction.WEST;
        for (int i = 0; i < span; i++) {
            int a = (alongX ? c.minX() : c.minZ()) + i;
            // The play-volume block of this column that is nearest the wall.
            int near = Integer.MIN_VALUE;
            int lo = alongX ? c.minZ() : c.minX(), hi = alongX ? c.maxZ() : c.maxX();
            boolean towardsLow = side == Direction.NORTH || side == Direction.WEST;
            for (int b = towardsLow ? lo : hi; towardsLow ? b <= hi : b >= lo; b += towardsLow ? 1 : -1) {
                if (r.zoneAt(alongX ? a : b, alongX ? b : a) != null) {
                    near = b;
                    break;
                }
            }
            int col = flip ? span - 1 - i : i;
            if (near == Integer.MIN_VALUE) continue;
            for (int y = c.maxY(); y >= c.minY(); y--) {
                int tint = -1, found = 0;
                for (int step = 0; step <= 8; step++) {
                    int x = (alongX ? a : near) + side.getStepX() * step, z = (alongX ? near : a) + side.getStepZ() * step;
                    BlockState state = c.get(x, y, z);
                    if (state == null) break;
                    int rgb = color(state);
                    if (rgb == -1) continue;
                    if (seeThrough(state)) {
                        tint = rgb;
                        continue;
                    }
                    found = step == 0 ? CUT : shade(rgb, Math.max(0.35, 1.08 - 0.14 * (step - 1)));
                    break;
                }
                px[col][c.maxY() - y] = found != 0 && tint != -1 && found != CUT ? blend(found, tint, 0.35) : found;
            }
        }
        return scaled(px, scale);
    }

    /**
     * Every skin of one room in one picture, for comparing them at a glance: a row per skin with its
     * name, the north and south elevations side by side, in the order the room lists its layers.
     */
    public static BufferedImage skins(java.util.List<Reskin.Skin> skins, int scale) {
        int gap = scale, label = Math.max(18, scale * 2);
        java.util.List<BufferedImage[]> rows = new java.util.ArrayList<>();
        int width = 0, height = 0;
        for (Reskin.Skin skin : skins) {
            BufferedImage north = elevation(skin.canvas(), skin.shell(), Direction.NORTH, scale);
            BufferedImage south = elevation(skin.canvas(), skin.shell(), Direction.SOUTH, scale);
            rows.add(new BufferedImage[] {north, south});
            width = Math.max(width, north.getWidth() + gap + south.getWidth());
            height += label + Math.max(north.getHeight(), south.getHeight()) + gap;
        }
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(ENVELOPE));
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            int y = 0;
            for (int i = 0; i < rows.size(); i++) {
                BufferedImage[] row = rows.get(i);
                try {
                    g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, label - 6));
                    g.setColor(Color.WHITE);
                    g.drawString(skins.get(i).layer() + "   (north wall, south wall)", 4, y + label - 5);
                } catch (RuntimeException e) {
                    // No fonts on this machine: the rows are still in layer order.
                }
                y += label;
                g.drawImage(row[0], 0, y, null);
                g.drawImage(row[1], row[0].getWidth() + gap, y, null);
                y += Math.max(row[0].getHeight(), row[1].getHeight()) + gap;
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /**
     * A cut through the room. Blocks in the cut plane are dark; behind them is what you would see
     * looking on (north for a cut along x, west for a cut along z).
     *
     * @param alongX true: the plane {@code z = at}, x across the picture. false: the plane {@code x = at}, z across
     */
    public static BufferedImage section(Canvas c, boolean alongX, int at, int scale) {
        int span = alongX ? c.sizeX() : c.sizeZ();
        int[][] px = new int[span][c.sizeY()];
        for (int i = 0; i < span; i++) {
            int a = (alongX ? c.minX() : c.minZ()) + i;
            for (int y = c.maxY(); y >= c.minY(); y--) {
                int found = 0, tint = -1;
                for (int step = 0; step <= 64; step++) {
                    int x = alongX ? a : at - step, z = alongX ? at - step : a;
                    BlockState state = c.get(x, y, z);
                    if (state == null) break;
                    int rgb = color(state);
                    if (rgb == -1) continue;
                    if (step > 0 && seeThrough(state)) {
                        tint = rgb;
                        continue;
                    }
                    found = step == 0 ? CUT : shade(rgb, Math.max(0.45, 0.95 - 0.02 * step));
                    break;
                }
                px[i][c.maxY() - y] = found != 0 && tint != -1 && found != CUT ? blend(found, tint, 0.35) : found;
            }
        }
        return scaled(px, scale);
    }
}
