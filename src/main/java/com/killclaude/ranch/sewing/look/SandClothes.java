package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.subagent.ClothesTier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The Sandcastle, of The Sandbox: a bucket, a towel and a shell. */
final class SandClothes implements OutfitLook {
    @Override
    public List<ClothesPart> hat(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainBucket();
            case FINE -> fineBucket();
            case GRAND -> castle();
        };
    }

    private static List<ClothesPart> plainBucket() {
        return List.of(box(Blocks.CYAN_CONCRETE, 0, 0.6, 0, 11, 1.2, 8.8).dye(), box(Blocks.CYAN_CONCRETE, 0, 3.4, 0, 9, 4.6, 7).dye(), box(Blocks.LIGHT_BLUE_CONCRETE, 0, 6, 0, 8, 0.8, 6),
                box(Blocks.RED_CONCRETE, -5.6, 4.2, 0, 0.8, 0.8, 1.4), box(Blocks.RED_CONCRETE, 5.6, 4.2, 0, 0.8, 0.8, 1.4), box(Blocks.RED_CONCRETE, 0, 8.2, 0, 11, 0.8, 0.8),
                box(Blocks.RED_CONCRETE, -5.4, 6.2, 0, 0.8, 4.4, 0.8), box(Blocks.RED_CONCRETE, 5.4, 6.2, 0, 0.8, 4.4, 0.8), box(Blocks.SANDSTONE, 2, 7, -1, 2.4, 1.6, 2.4));
    }

    /** The bucket with a band round it and, turned out on top, battlements and a flag. */
    private static List<ClothesPart> fineBucket() {
        List<ClothesPart> out = new ArrayList<>(plainBucket().subList(0, 8));
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 2.6, 0, 9.4, 1.2, 7.4));
        out.add(box(Blocks.SEA_LANTERN, 0, 2.6, -3.85, 1.5, 1.5, 0.5));
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 6.7, 0, 8.4, 0.7, 6.4));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z += 2) out.add(box(Blocks.SANDSTONE, x * 3.2, 7.65, z * 2.35, 1.8, 1.4, 1.7));
        }
        out.add(box(Blocks.SANDSTONE, 0, 7.9, 0, 3.4, 2, 2.8));
        out.add(box(Blocks.STRIPPED_OAK_LOG, 0, 10.2, 0, 0.5, 4, 0.5));
        out.add(box(Blocks.RED_WOOL, 1.4, 11.4, 0, 2.6, 1.5, 0.35).moves(Motion.FLAP));
        return List.copyOf(out);
    }

    /** The whole castle: the handle swung back to make room, a tower on each side, a keep in the middle and its flag in the wind. */
    private static List<ClothesPart> castle() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.CYAN_CONCRETE, 0, 0.6, 0, 12, 1.2, 9.4).dye());
        out.add(box(Blocks.CYAN_CONCRETE, 0, 3, 0, 9, 3.8, 7).dye());
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 5.2, 0, 10, 1, 8));
        for (int x = -1; x <= 1; x++) out.add(box(Blocks.SANDSTONE, x * 2, 6.3, -3.4, 1.2, 1.3, 1.2));
        // The gate, with a light behind it.
        out.add(box(Blocks.DARK_OAK_PLANKS, 0, 2.4, -3.6, 3, 2.6, 0.5));
        out.add(box(Blocks.OCHRE_FROGLIGHT, 0, 2.2, -3.85, 1.8, 2, 0.4).glow());
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.SANDSTONE, side * 6, 4.5, -1.6, 3, 6.8, 3));
            out.add(box(Blocks.SMOOTH_SANDSTONE, side * 6, 8.3, -1.6, 3.7, 0.9, 3.7));
            out.add(box(Blocks.CYAN_CONCRETE, side * 6, 9.3, -1.6, 2.8, 1.2, 2.8).dye());
            out.add(box(Blocks.CYAN_CONCRETE, side * 6, 10.4, -1.6, 1.5, 1.2, 1.5).dye());
            out.add(box(Blocks.OCHRE_FROGLIGHT, side * 6, 5.6, -3.2, 1.1, 1.6, 0.3).glow());
            // A smaller turret behind, and the handle.
            out.add(box(Blocks.SANDSTONE, side * 4, 6.8, 2.6, 2.2, 3, 2.2));
            out.add(box(Blocks.CYAN_CONCRETE, side * 4, 8.8, 2.6, 1.6, 1.2, 1.6).dye());
            out.add(box(Blocks.RED_CONCRETE, side * 5.6, 3.8, 2.9, 0.8, 0.8, 6));
        }
        out.add(box(Blocks.RED_CONCRETE, 0, 3.8, 5.6, 12, 0.9, 0.9));
        out.add(box(Blocks.SANDSTONE, 0, 7.4, 0, 4.4, 3.6, 4));
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 9.5, 0, 5, 0.8, 4.6));
        out.add(box(Blocks.OCHRE_FROGLIGHT, 0, 7.6, -2.1, 1.2, 1.6, 0.4).glow());
        out.add(box(Blocks.STRIPPED_OAK_LOG, 0, 11.3, 0, 0.5, 3, 0.5));
        out.add(box(Blocks.RED_WOOL, 1.9, 11.9, 0, 3.6, 1.8, 0.35).moves(Motion.FLAP));
        out.add(box(Blocks.OCHRE_FROGLIGHT, 0, 12.85, 0, 0.8, 0.3, 0.8).glow());
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.STRIPPED_OAK_LOG, side * 6, 11.8, -1.6, 0.4, 1.8, 0.4));
            out.add(box(Blocks.RED_WOOL, side * 7, 12.1, -1.6, 1.8, 1.1, 0.3).moves(Motion.BOB));
        }
        return List.copyOf(out);
    }

    @Override
    public Weave scarf(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> new Weave(SandClothes::towel, List.of());
            case FINE -> new Weave(SandClothes::towel, fineTowel());
            case GRAND -> new Weave(SandClothes::towel, grandTowel());
        };
    }

    private static Stitch towel(int i) {
        return i % 3 == 0 ? Stitch.of(Blocks.WHITE_WOOL) : i % 3 == 1 ? Stitch.cloth(Blocks.CYAN_WOOL) : Stitch.of(Blocks.YELLOW_WOOL);
    }

    /** A sandy hem, a fringe on the end and a little shell to pin it. */
    private static List<ClothesPart> fineTowel() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 3, -3.5, 11.8, 0.5, 0.8));
        for (int i = -1; i <= 1; i++) out.add(box(Blocks.WHITE_WOOL, 2.6 + i * 0.75, 0.25, -3.95, 0.45, 0.5, 0.35));
        shell(out, -3.4, 4, 1);
        out.add(box(Blocks.SEA_LANTERN, -3.4, 3.2, -4.75, 0.9, 0.9, 0.5));
        return List.copyOf(out);
    }

    /** Both ends long and fringed, a great shell with a shining pearl, a sea star and corners that fly out. */
    private static List<ClothesPart> grandTowel() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 2.9, -3.5, 12, 0.6, 0.9));
        for (int i = -1; i <= 1; i++) out.add(box(Blocks.WHITE_WOOL, 2.6 + i * 0.75, 0.25, -3.95, 0.45, 0.5, 0.35));
        // The other end.
        out.add(box(Blocks.CYAN_WOOL, -2.6, 2.7, -4, 2.2, 1.6, 0.5).dye());
        out.add(box(Blocks.YELLOW_WOOL, -2.6, 1.5, -4.05, 2.2, 0.9, 0.5));
        out.add(box(Blocks.CYAN_WOOL, -2.6, 0.75, -4, 2.2, 0.7, 0.5).dye());
        for (int i = -1; i <= 1; i++) out.add(box(Blocks.WHITE_WOOL, -2.6 + i * 0.75, 0.2, -3.95, 0.45, 0.4, 0.35));
        shell(out, -4.8, 4.1, 1.55);
        out.add(box(Blocks.SEA_LANTERN, -4.8, 3, -5, 1.5, 1.5, 0.8).glow());
        star(out, Blocks.RED_CONCRETE_POWDER, 4.6, 4.1, -4.4, 1.1);
        for (int side = -1; side <= 1; side += 2) {
            out.add(box(Blocks.CYAN_WOOL, side * 7, 3.8, 1, 0.5, 1.8, 3).turn(0, side * 25, 0).dye().moves(Motion.SWAY));
            out.add(box(Blocks.WHITE_WOOL, side * 7.7, 2.7, 2.4, 0.6, 1.6, 1.6).turn(0, side * 25, 0).moves(Motion.SWAY));
        }
        return List.copyOf(out);
    }

    /** A scallop seen from the front: three ribs out of one hinge. */
    private static void shell(List<ClothesPart> out, double x, double y, double size) {
        for (int i = -1; i <= 1; i++) {
            out.add(box(i == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.PINK_CONCRETE_POWDER, x + i * 0.75 * size, y + (i == 0 ? 0.2 * size : 0), -4.3 - (i == 0 ? 0.15 : 0),
                    size, 1.8 * size, 0.55).turn(0, 0, -i * 34));
        }
    }

    /** A sea star of five arms round a knob. */
    private static void star(List<ClothesPart> out, Block stuff, double x, double y, double z, double size) {
        out.add(box(stuff, x, y, z + 0.15, 1.2 * size, 1.2 * size, 0.8));
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(72 * i);
            out.add(box(stuff, x + Math.sin(a) * size, y + Math.cos(a) * size, z + 0.1 * i, 0.7 * size, 1.5 * size, 0.5).turn(0, 0, -72 * i));
        }
    }

    @Override
    public List<ClothesPart> back(ClothesTier tier) {
        return switch (tier) {
            case PLAIN -> plainPack();
            case FINE -> finePack();
            case GRAND -> fanShell();
        };
    }

    private static List<ClothesPart> plainPack() {
        return List.of(box(Blocks.SANDSTONE, 0, 4.4, 1.6, 8, 7.4, 2.6), box(Blocks.PINK_TERRACOTTA, 0, 4.4, 3.1, 6, 6, 0.8).dye(), box(Blocks.WHITE_TERRACOTTA, -2, 4.4, 3.7, 0.8, 5.4, 0.5),
                box(Blocks.WHITE_TERRACOTTA, 0, 4.4, 3.7, 0.8, 6, 0.5), box(Blocks.WHITE_TERRACOTTA, 2, 4.4, 3.7, 0.8, 5.4, 0.5), box(Blocks.CYAN_WOOL, -3.4, 7, 0.5, 1, 3.4, 1).dye(),
                box(Blocks.CYAN_WOOL, 3.4, 7, 0.5, 1, 3.4, 1).dye(), box(Blocks.RED_WOOL, 4.4, 9.4, 1.6, 0.6, 4, 0.6), box(Blocks.RED_WOOL, 5.4, 10.8, 1.6, 2, 1.2, 0.5));
    }

    /** The pack with a true scallop on it: ribs spreading from a hinge, a wavy rim and a pearl. */
    private static List<ClothesPart> finePack() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.SANDSTONE, 0, 4.4, 1.6, 8, 7.4, 2.6));
        for (int i = -2; i <= 2; i++) rib(out, i * 32, i % 2 == 0, 1.8, 7.4 - 0.5 * Math.abs(i), 3, 3.5 + 0.2 * (2 - Math.abs(i)) + (i > 0 ? 0.1 : 0));
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 1.7, 4, 4.6, 1.6, 1));
        out.add(box(Blocks.SEA_LANTERN, 0, 2.3, 4.7, 1.8, 1.8, 0.9));
        out.add(box(Blocks.CYAN_WOOL, -3.4, 7, 0.5, 1, 3.4, 1).dye());
        out.add(box(Blocks.CYAN_WOOL, 3.4, 7, 0.5, 1, 3.4, 1).dye());
        out.add(box(Blocks.RED_WOOL, 4.4, 9.4, 1.6, 0.6, 4, 0.6));
        out.add(box(Blocks.RED_WOOL, 5.4, 10.8, 1.6, 2, 1.2, 0.5));
        out.add(box(Blocks.YELLOW_WOOL, 5.4, 10.8, 1.6, 0.6, 1.3, 0.65));
        return List.copyOf(out);
    }

    /** A fan shell taller than its wearer, a pearl that floats before its hinge, a sea star caught on it and two pennants. */
    private static List<ClothesPart> fanShell() {
        List<ClothesPart> out = new ArrayList<>();
        out.add(box(Blocks.SANDSTONE, 0, 3.6, 1.5, 8.4, 6.4, 2.6));
        for (int i = -3; i <= 3; i++) {
            double lean = i * 23, length = 12.4 - 0.55 * Math.abs(i), z = 2.9 + 0.16 * (3 - Math.abs(i)) + (i > 0 ? 0.05 : 0);
            rib(out, lean, i % 2 == 0, 2.2, length, 4.2, z);
            // Seed pearls along the rim.
            double a = Math.toRadians(lean), far = length + 1.1;
            if (i % 2 != 0) out.add(box(Blocks.SEA_LANTERN, Math.sin(a) * far, 2.2 + Math.cos(a) * far, z, 1.1, 1.1, 1.1).glow());
        }
        // The hinge, its two ears and the pearl.
        out.add(box(Blocks.SMOOTH_SANDSTONE, 0, 1.9, 4, 6, 2.2, 1.4));
        out.add(box(Blocks.SANDSTONE, -3.8, 1.5, 3.9, 2.2, 1.6, 0.9));
        out.add(box(Blocks.SANDSTONE, 3.8, 1.5, 3.9, 2.2, 1.6, 0.9));
        out.add(box(Blocks.SEA_LANTERN, 0, 4, 5.6, 2.8, 2.8, 1.8).glow().moves(Motion.BOB));
        // Sea star, caught on one side of the fan.
        star(out, Blocks.RED_CONCRETE_POWDER, 5.4, 8.6, 4.2, 1.35);
        // The bucket's flag, grown into a pennant.
        out.add(box(Blocks.STRIPPED_OAK_LOG, -7.2, 11.8, 1.6, 0.5, 8, 0.5));
        out.add(box(Blocks.RED_WOOL, -8.9, 14.8, 1.6, 3, 1.9, 0.4).moves(Motion.SWAY));
        out.add(box(Blocks.OCHRE_FROGLIGHT, -7.2, 15.6, 1.6, 0.8, 0.8, 0.8).glow());
        return List.copyOf(out);
    }

    /** One rib of a shell, leaning by so many degrees from upright out of a hinge at x = 0, with a round lip at its end. */
    private static void rib(List<ClothesPart> out, double lean, boolean pink, double hinge, double length, double wide, double z) {
        double a = Math.toRadians(lean), sin = Math.sin(a), cos = Math.cos(a);
        Block stuff = pink ? Blocks.PINK_CONCRETE_POWDER : Blocks.SMOOTH_SANDSTONE;
        ClothesPart body = box(stuff, sin * length / 2, hinge + cos * length / 2, z, wide * (pink ? 1 : 0.75), length, 0.6).turn(0, 0, -lean);
        out.add(pink ? body.dye() : body);
        ClothesPart lip = box(stuff, sin * (length + 0.3), hinge + cos * (length + 0.3), z - 0.15, wide * (pink ? 0.65 : 0.5), 1.1, 0.55).turn(0, 0, -lean);
        out.add(pink ? lip.dye() : lip);
    }
}
