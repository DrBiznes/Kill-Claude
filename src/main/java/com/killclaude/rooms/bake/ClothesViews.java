package com.killclaude.rooms.bake;

import com.killclaude.KillClaude;
import com.killclaude.ranch.sewing.look.ClothesPart;
import com.killclaude.ranch.sewing.look.Wardrobe;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.GearSet;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Pictures of what Subagents wear without a game: {@code gradlew clothesViews [-Pclothes=<outfit>,...]}, an outfit being a {@link GearSet} or
 * {@code shop}. A sheet for each: Plain, Fine, Grand, and Grand dyed magenta side by side; from the front, from the side and from behind. Only whole
 * cubes come out right, which is what clothes are made of.
 */
final class ClothesViews implements DataProvider {
    static final String WHICH = System.getProperty("killclaude.views.clothes", "");
    private static final Path OUT = Path.of(System.getProperty("killclaude.bake.review", "build/room-review"), "clothes");
    private static final int CELL = 400, ACROSS = 24;
    private static final Vector3f SUN = new Vector3f(-0.45f, 0.8f, -0.4f).normalize();

    private final Map<String, int[]> textures = new HashMap<>();
    private ZipFile vanilla;

    /** @param at from a cube of one round zero to the model's pixels */
    private record Cube(Matrix4f at, int[] side, int[] top, int tint, boolean glows) {}

    @Override
    public String getName() {
        return "Kill Claude clothes views";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            try (var files = Files.newDirectoryStream(Path.of(System.getProperty("killclaude.views.game")), "*client-extra*.jar")) {
                vanilla = new ZipFile(files.iterator().next().toFile());
                List<String> want = List.of(WHICH.split(","));
                for (GearSet set : GearSet.values()) if (want.contains("all") || want.contains(set.id())) sheet(set);
                if (want.contains("all") || want.contains("shop")) shop();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            KillClaude.LOGGER.info("[clothesViews] done, in {}", OUT.toAbsolutePath());
        });
    }

    private void sheet(GearSet set) throws IOException {
        BufferedImage image = new BufferedImage(CELL * 4, CELL * 3, BufferedImage.TYPE_INT_RGB);
        for (int column = 0; column < 4; column++) {
            ClothesTier tier = ClothesTier.values()[Math.min(column, 2)];
            List<Cube> cubes = body();
            for (Clothes piece : set.pieces()) wear(cubes, piece, tier, column == 3 ? DyeColor.MAGENTA : null);
            float[] turns = {28, 95, 205};
            for (int row = 0; row < 3; row++) draw(image, column * CELL, row * CELL, cubes, turns[row]);
        }
        write(image, set.id());
    }

    private void shop() throws IOException {
        Clothes[] all = Clothes.shop();
        BufferedImage image = new BufferedImage(CELL * 6, CELL * 2, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < all.length; i++) {
            List<Cube> cubes = body();
            wear(cubes, all[i], ClothesTier.PLAIN, null);
            draw(image, i % 6 * CELL, i / 6 * CELL, cubes, 28);
        }
        write(image, "shop");
    }

    private static void write(BufferedImage image, String name) throws IOException {
        Files.createDirectories(OUT);
        ImageIO.write(image, "png", OUT.resolve(name + ".png").toFile());
    }

    private void wear(List<Cube> cubes, Clothes piece, ClothesTier tier, @Nullable DyeColor dye) {
        // As client/ClothesLayer puts them on one with nothing on its head or back.
        Matrix4f spot = switch (piece.slot()) {
            case HAT -> new Matrix4f().translate(0, 10, 0.5f);
            case SCARF -> new Matrix4f();
            case BACK -> new Matrix4f().translate(0, 0, 4.4f);
        };
        for (ClothesPart part : Wardrobe.worn(piece, tier)) {
            Block block = part.block(dye);
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath().replaceFirst("^waxed_", "");
            int[] side = find(name + "_side", name, name.replaceFirst("_block$", ""), name.replaceFirst("_wood$", "_log"), name + "_front", name.replaceFirst("smooth_(sandstone)", "$1_top"), "quartz_block_side");
            int[] top = find(name + "_top", name + "_end");
            if (name.equals("bookshelf")) top = find("oak_planks");
            if (side == null) {
                side = new int[256];
                Arrays.fill(side, block.defaultBlockState().getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col | 0xFF000000);
            }
            int tint = switch (name) {
                case "oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves" -> 0x48B518;
                case "birch_leaves" -> 0x80A755;
                case "spruce_leaves" -> 0x619961;
                default -> 0xFFFFFF;
            };
            cubes.add(new Cube(new Matrix4f(spot).mul(part.place(7)), side, top == null ? side : top, tint, part.glows()));
        }
    }

    /** The bare one, in clay. */
    private static List<Cube> body() {
        List<Cube> out = new ArrayList<>();
        float[][] all = {{-5, 3, -3, 10, 7, 7, 0xD97757}, {5, 5, -1, 2, 2, 2, 0xC96A4C}, {-7, 5, -1, 2, 2, 2, 0xC96A4C}, {2, 0, -3, 2, 3, 2, 0xC96A4C}, {-4, 0, -3, 2, 3, 2, 0xC96A4C},
                {2, 0, 2, 2, 3, 2, 0xC96A4C}, {-4, 0, 2, 2, 3, 2, 0xC96A4C}, {2, 6, -3.05f, 1, 2, 0.1f, 0x141413}, {-3, 6, -3.05f, 1, 2, 0.1f, 0x141413}};
        for (float[] c : all) {
            int[] flat = new int[256];
            Arrays.fill(flat, (int) c[6] | 0xFF000000);
            out.add(new Cube(new Matrix4f().translate(c[0] + c[3] / 2, c[1] + c[4] / 2, c[2] + c[5] / 2).scale(c[3], c[4], c[5]), flat, flat, 0xFFFFFF, false));
        }
        return out;
    }

    private int @Nullable [] find(String... names) {
        for (String name : names) {
            int[] found = textures.computeIfAbsent(name, k -> {
                String path = "assets/minecraft/textures/block/" + name + ".png";
                try (InputStream in = vanilla.getEntry(path) == null ? null : vanilla.getInputStream(vanilla.getEntry(path))) {
                    if (in == null) return new int[0];
                    BufferedImage image = ImageIO.read(in);
                    int[] out = new int[256];
                    for (int i = 0; i < 256; i++) out[i] = image.getRGB((i & 15) * image.getWidth() / 16, (i >> 4) * image.getWidth() / 16);
                    return out;
                } catch (IOException e) {
                    return new int[0];
                }
            });
            if (found.length > 0) return found;
        }
        return null;
    }

    /** @param turn degrees it is walked round to its left: 0 is right before its face */
    private static void draw(BufferedImage image, int x0, int y0, List<Cube> cubes, float turn) {
        Matrix4f view = new Matrix4f().rotateX((float) Math.toRadians(-20)).rotateY((float) Math.toRadians(turn));
        // From the picture's own axes to the model's: its right, its up and the way in.
        Matrix4f back = new Matrix4f(view).invert();
        // Seen from -z, so that right on the picture is -x.
        Vector3f right = back.transformDirection(new Vector3f(-1, 0, 0)), up = back.transformDirection(new Vector3f(0, 1, 0)), in = back.transformDirection(new Vector3f(0, 0, 1));
        Matrix4f[] inner = cubes.stream().map(cube -> new Matrix4f(cube.at).invert()).toArray(Matrix4f[]::new);
        Vector3f[] ways = Arrays.stream(inner).map(m -> m.transformDirection(new Vector3f(in))).toArray(Vector3f[]::new);
        IntStream.range(0, CELL).parallel().forEach(py -> {
            for (int px = 0; px < CELL; px++) {
                float u = (px + 0.5f - CELL / 2f) / CELL * ACROSS, v = (CELL / 2f - py - 0.5f) / CELL * ACROSS;
                Vector3f from = new Vector3f(right).mul(u).add(new Vector3f(up).mul(v)).add(new Vector3f(in).mul(-60)).add(0, 8, 0.5f);
                image.setRGB(x0 + px, y0 + py, trace(cubes, inner, ways, from, (px / 25 + py / 25) % 2 == 0 ? 0xA9B4A2 : 0xA2AD9B));
            }
        });
    }

    private static int trace(List<Cube> cubes, Matrix4f[] inner, Vector3f[] ways, Vector3f from, int behind) {
        List<float[]> hits = new ArrayList<>();
        for (int i = 0; i < inner.length; i++) {
            Vector3f o = inner[i].transformPosition(new Vector3f(from)), d = ways[i];
            float near = -Float.MAX_VALUE, far = Float.MAX_VALUE;
            int axis = 0, exit = 0;
            for (int k = 0; k < 3; k++) {
                float dk = d.get(k), ok = o.get(k);
                if (Math.abs(dk) < 1e-7) {
                    if (Math.abs(ok) > 0.5) far = -Float.MAX_VALUE;
                    continue;
                }
                float a = (-0.5f - ok) / dk, b = (0.5f - ok) / dk;
                if (Math.min(a, b) > near) {
                    near = Math.min(a, b);
                    axis = k;
                }
                if (Math.max(a, b) < far) {
                    far = Math.max(a, b);
                    exit = k;
                }
            }
            if (near > far) continue;
            hits.add(new float[] {near, i, axis});
            hits.add(new float[] {far, i, exit});
        }
        hits.sort((a, b) -> Float.compare(a[0], b[0]));
        double[] rgb = new double[3];
        double left = 1;
        for (float[] hit : hits) {
            int i = (int) hit[1], axis = (int) hit[2];
            Cube cube = cubes.get(i);
            Vector3f at = inner[i].transformPosition(new Vector3f(from)).add(new Vector3f(ways[i]).mul(hit[0]));
            float u = axis == 0 ? at.z : at.x, v = axis == 1 ? at.z : -at.y;
            int argb = (axis == 1 ? cube.top : cube.side)[Math.clamp((int) ((v + 0.5f) * 16), 0, 15) << 4 | Math.clamp((int) ((u + 0.5f) * 16), 0, 15)];
            double alpha = (argb >>> 24) / 255.0;
            if (alpha < 0.05) continue;
            Vector3f out = new Vector3f();
            out.setComponent(axis, ways[i].get(axis) > 0 ? -1 : 1);
            // How a face turns with its box: the inverse, the other way round.
            new Matrix4f(inner[i]).transpose().transformDirection(out).normalize();
            double lit = cube.glows ? 1.1 : 0.62 + 0.42 * Math.max(0, out.dot(SUN)), take = left * alpha;
            for (int k = 0; k < 3; k++) rgb[k] += take * Math.min(255, (argb >> 16 - 8 * k & 255) * (cube.tint >> 16 - 8 * k & 255) / 255.0 * lit);
            left -= take;
            if (left < 0.02) break;
        }
        int all = 0;
        for (int k = 0; k < 3; k++) all = all << 8 | (int) Math.min(255, rgb[k] + left * (behind >> 16 - 8 * k & 255));
        return all;
    }
}
