package com.killclaude.rooms.bake;

import com.killclaude.KillClaude;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Volume;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Quick pictures of a sculpted level without a game: {@code gradlew levelViews -Plevel=<id> [-Pviews=<camera>,...] [-Pranch=<1 to 3>]}. A ray
 * for every pixel, real textures, sun and shadow; signs and entities are missing. It also runs the level's checks. For
 * shaping a level; {@code -Pranch} shows the hub with everything on the ranch at that level; {@code roomShots} is what it really looks like (ROOM_KIT §9c).
 */
public final class LevelViews implements DataProvider {
    public static final String LEVEL = System.getProperty("killclaude.views.level", "");
    /** 0 for the hub as it is built, without what the host adds to the ranch. */
    private static final int RANCH = Integer.getInteger("killclaude.views.ranch", 0);
    private static final String ONLY = System.getProperty("killclaude.views.only", "");
    private static final Path OUT = Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "views");
    /** Where the textures are: ours, and the folder with the game's own. Both set by the Gradle run. */
    private static final String RESOURCES = System.getProperty("killclaude.views.resources", "src/main/resources"), GAME = System.getProperty("killclaude.views.game", "build/moddev/artifacts");
    private static final int W = 960, H = 540;
    private static final Vec3 SUN = new Vec3(0.62, 0.62, 0.48).normalize();
    private static final int SKY = 0xB9D8F0, HAZE = 0xDCE8EE;

    /** The level as plain numbers, so many threads can read it. */
    private char[] cells;
    private int x0, y0, z0, sx, sy, sz;
    private java.util.zip.ZipFile vanilla;
    /** Where everything is lost in haze. Cameras called map* look from high up, and need to see through it. */
    private double far;
    private final List<Paint> paints = new ArrayList<>();
    private final Map<String, int[]> textures = new HashMap<>();

    /** @param shape null for a whole cube */
    private record Paint(VoxelShape shape, int[] top, int[] side, int tint, boolean glows, boolean water) {}

    @Override
    public String getName() {
        return "Kill Claude level views";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            Site site = Levels.get(LEVEL).join();
            if (RANCH > 0) RanchLook.paintOn(site, RANCH);
            List<String> problems = LevelChecks.run(site);
            KillClaude.LOGGER.info("[levelViews] {}: {} problems", LEVEL, problems.size());
            problems.forEach(p -> KillClaude.LOGGER.warn("[levelViews] {}", p));
            try (var files = Files.newDirectoryStream(Path.of(GAME), "*client-extra*.jar")) {
                vanilla = new java.util.zip.ZipFile(files.iterator().next().toFile());
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            flatten(site.volume);
            for (Site.Camera camera : site.cameras) {
                if (!ONLY.isEmpty() && List.of(ONLY.split(",")).stream().noneMatch(want -> want.endsWith("*") ? camera.name().startsWith(want.substring(0, want.length() - 1)) : want.equals(camera.name()))) continue;
                far = camera.name().startsWith("map") ? 4000 : 520;
                BufferedImage image = render(camera.eye(), camera.look(), camera.fov());
                try {
                    Path file = OUT.resolve(RANCH > 0 ? LEVEL + "_ranch_" + RANCH : LEVEL.replace(":", "_")).resolve(camera.name() + ".png");
                    Files.createDirectories(file.getParent());
                    ImageIO.write(image, "png", file.toFile());
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }
            KillClaude.LOGGER.info("[levelViews] done, in {}", OUT.toAbsolutePath());
        });
    }

    private void flatten(Volume v) {
        int[] b = v.bounds();
        x0 = b[0];
        y0 = b[1];
        z0 = b[2];
        sx = b[3] - x0 + 1;
        sy = b[4] - y0 + 1;
        sz = b[5] - z0 + 1;
        cells = new char[Math.multiplyExact(Math.multiplyExact(sx, sy), sz)];
        paints.add(null);
        Map<BlockState, Character> ids = new HashMap<>();
        v.forEachSection((key, states) -> {
            int bx = SectionPos.x(key) << 4, by = SectionPos.y(key) << 4, bz = SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                if (states[i] == null || states[i].isAir() || states[i].is(net.minecraft.world.level.block.Blocks.LIGHT) || states[i].is(net.minecraft.world.level.block.Blocks.BARRIER) || states[i].is(com.killclaude.rooms.text.TextModule.BLOCK.get()) || states[i].is(com.killclaude.world.miniature.WorldTables.BLOCK.get())) continue;
                char id = ids.computeIfAbsent(states[i], state -> {
                    paints.add(paint(state));
                    return (char) (paints.size() - 1);
                });
                cells[index(bx + (i & 15) - x0, by + (i >> 8) - y0, bz + (i >> 4 & 15) - z0)] = id;
            }
        });
    }

    private int index(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    // ---- What a block looks like -----------------------------------------------------------------

    private Paint paint(BlockState state) {
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.getBlock() instanceof com.killclaude.rooms.block.TankStaveBlock) name += "_" + state.getValue(com.killclaude.rooms.block.TankStaveBlock.BAND).getSerializedName();
        String space = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        boolean water = name.equals("water");
        String base = name.replaceFirst("^waxed_", "").replaceFirst("_(slab|stairs|wall|fence_gate|fence|carpet|pane|wall_sign|sign|button|pressure_plate)$", "");
        int[] side = find(space, name + "_side", base + "_side", name, base, base + "s", base + "_planks", base + "_log", base.replaceFirst("_wood$", "_log").replaceFirst("_hyphae$", "_stem"), base + "_block",
                base.replaceFirst("smooth_(sandstone|quartz)", "$1") .replace("quartz", "quartz_block") + (base.contains("quartz") ? "_bottom" : "_top"), name + "_front", name + "_bottom", base + "_wool", name + "_stage0");
        int[] top = find(space, name + "_top", base + "_top", name + "_end");
        if (top == null || name.endsWith("_wood") || name.contains("tall_")) top = side;
        if (side == null) side = top;
        if (side == null) {
            int flat = state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col | 0xFF000000;
            side = top = new int[256];
            java.util.Arrays.fill(side, flat);
        }
        int tint = name.equals("birch_leaves") ? 0x80A755 : name.equals("grass_block") || name.endsWith("short_grass") || name.equals("tall_grass") || name.contains("fern") || name.equals("oak_leaves") ? 0x8FC75A
                : name.equals("acacia_leaves") ? 0xAEA42A : name.equals("spruce_leaves") ? 0x619961 : name.equals("dark_oak_leaves") || name.equals("vine") ? 0x7FB354 : name.equals("lily_pad") ? 0x208030 : -1;
        if (name.equals("grass_block")) side = find(space, "grass_block_side");
        boolean cube = !water && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || state.getBlock() instanceof LeavesBlock;
        return new Paint(cube || water || shape.isEmpty() ? null : shape, top, side, tint, state.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) > 9, water);
    }

    private int[] find(String space, String... names) {
        for (String name : names) {
            int[] found = textures.computeIfAbsent(space + ":" + name, k -> {
                String path = "assets/" + space + "/textures/block/" + name + ".png";
                Path own = Path.of(RESOURCES).resolve(path);
                try (InputStream in = Files.exists(own) ? Files.newInputStream(own) : vanilla.getEntry(path) == null ? null : vanilla.getInputStream(vanilla.getEntry(path))) {
                    if (in == null) return new int[0];
                    BufferedImage image = ImageIO.read(in);
                    int[] out = new int[256];
                    for (int i = 0; i < 256; i++) out[i] = image.getRGB((i & 15) * image.getWidth() / 16, (i >> 4) * Math.min(image.getWidth(), image.getHeight()) / 16);
                    return out;
                } catch (IOException e) {
                    return new int[0];
                }
            });
            if (found.length > 0) return found;
        }
        return null;
    }

    // ---- Rays ------------------------------------------------------------------------------------

    private BufferedImage render(Vec3 eye, Vec3 look, double fov) {
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Vec3 ahead = look.subtract(eye).normalize(), right = ahead.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(ahead);
        double half = Math.tan(Math.toRadians(fov / 2));
        IntStream.range(0, H).parallel().forEach(py -> {
            for (int px = 0; px < W; px++) {
                double u = (px + 0.5 - W / 2.0) / (H / 2.0) * half, v = (H / 2.0 - py - 0.5) / (H / 2.0) * half;
                image.setRGB(px, py, trace(eye, ahead.add(right.scale(u)).add(up.scale(v)).normalize()));
            }
        });
        return image;
    }

    /** The colour a ray ends at. Walks from cell to cell; what is see-through adds its own and lets it on. */
    private int trace(Vec3 eye, Vec3 dir) {
        double[] rgb = new double[3];
        double left = 1;
        double t = 0;
        double[] o = {eye.x - x0, eye.y - y0, eye.z - z0}, d = {dir.x, dir.y, dir.z};
        int[] c = {(int) Math.floor(o[0]), (int) Math.floor(o[1]), (int) Math.floor(o[2])}, size = {sx, sy, sz};
        int axis = 1, before = 0;
        while (t < 420) {
            if (inside(c, size)) {
                int id = cells[index(c[0], c[1], c[2])];
                if (id != 0) {
                    Paint paint = paints.get(id);
                    Vec3 hit = eye.add(dir.scale(t + 1e-5));
                    int face = axis;
                    boolean there = true;
                    if (paint.water) there = before == 0 || !paints.get(before).water;
                    else if (paint.shape != null) {
                        BlockPos at = new BlockPos(c[0] + x0, c[1] + y0, c[2] + z0);
                        BlockHitResult clip = paint.shape.clip(eye.add(dir.scale(Math.max(0, t - 0.01))), eye.add(dir.scale(t + 2)), at);
                        there = clip != null;
                        if (there) {
                            hit = clip.getLocation();
                            face = clip.getDirection().getAxis() == Direction.Axis.X ? 0 : clip.getDirection().getAxis() == Direction.Axis.Y ? 1 : 2;
                        }
                    }
                    if (there) {
                        int argb = texel(paint, hit, face);
                        double alpha = paint.water ? 0.55 : (argb >>> 24) / 255.0;
                        if (alpha > 0.03) {
                            double lit = 1;
                            if (!paint.glows) {
                                double toward = d[face] < 0 ? 1 : -1, sun = Math.max(0, toward * (face == 0 ? SUN.x : face == 1 ? SUN.y : SUN.z));
                                if (sun > 0 && alpha > 0.5 && dark(hit.add(SUN.scale(0.03)).add(face == 0 ? toward * 0.02 : 0, face == 1 ? toward * 0.02 : 0, face == 2 ? toward * 0.02 : 0))) sun = 0;
                                lit = (face == 1 ? toward > 0 ? 0.56 : 0.36 : face == 0 ? 0.46 : 0.5) + sun * 0.75;
                            }
                            double fog = Math.min(1, t / far), take = left * alpha;
                            for (int k = 0; k < 3; k++) {
                                int shift = 16 - 8 * k;
                                double own = Math.min(255, (argb >> shift & 255) * lit);
                                rgb[k] += take * (own * (1 - fog) + (HAZE >> shift & 255) * fog);
                            }
                            left -= take;
                            if (left < 0.04) break;
                        }
                    }
                }
                before = id;
            }
            axis = -1;
            double next = Double.MAX_VALUE;
            for (int k = 0; k < 3; k++) {
                if (d[k] == 0) continue;
                double edge = ((d[k] > 0 ? c[k] + 1 : c[k]) - o[k]) / d[k];
                if (edge < next) {
                    next = edge;
                    axis = k;
                }
            }
            t = next;
            c[axis] += d[axis] > 0 ? 1 : -1;
        }
        int sky = dir.y < 0.02 ? HAZE : SKY;
        int out = 0;
        for (int k = 0; k < 3; k++) out = out << 8 | (int) Math.min(255, rgb[k] + left * (sky >> (16 - 8 * k) & 255));
        return out;
    }

    private static int texel(Paint paint, Vec3 hit, int face) {
        double u = face == 0 ? hit.z : hit.x, v = face == 1 ? hit.z : -hit.y;
        int[] texture = face == 1 ? paint.top : paint.side;
        int argb = texture[((int) Math.floor(v * 16) & 15) << 4 | (int) Math.floor(u * 16) & 15];
        if (paint.water) return 0xFF4C9AC8;
        if (paint.tint == -1 || face != 1 && paint.top != paint.side) return argb;
        int out = argb & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) out |= (argb >> shift & 255) * (paint.tint >> shift & 255) / 255 << shift;
        return out;
    }

    private boolean inside(int[] c, int[] size) {
        return c[0] >= 0 && c[1] >= 0 && c[2] >= 0 && c[0] < size[0] && c[1] < size[1] && c[2] < size[2];
    }

    /** Whether something stands between a point and the sun. */
    private boolean dark(Vec3 from) {
        for (double t = 0; t < 90; t += 0.45) {
            Vec3 at = from.add(SUN.scale(t));
            int x = (int) Math.floor(at.x) - x0, y = (int) Math.floor(at.y) - y0, z = (int) Math.floor(at.z) - z0;
            if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return false;
            int id = cells[index(x, y, z)];
            if (id == 0) continue;
            Paint paint = paints.get(id);
            if (paint.water || paint.glows || (paint.side[136] >>> 24) < 200) continue;
            if (paint.shape == null) return true;
            Vec3 local = new Vec3(at.x - Math.floor(at.x), at.y - Math.floor(at.y), at.z - Math.floor(at.z));
            for (var box : paint.shape.toAabbs()) if (box.contains(local)) return true;
        }
        return false;
    }
}
