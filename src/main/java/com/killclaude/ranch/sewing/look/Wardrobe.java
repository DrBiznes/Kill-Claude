package com.killclaude.ranch.sewing.look;

import static com.killclaude.ranch.sewing.look.ClothesPart.box;

import com.killclaude.ranch.sewing.look.ClothesPart.Motion;
import com.killclaude.ranch.sewing.look.OutfitLook.Stitch;
import com.killclaude.ranch.sewing.look.OutfitLook.Weave;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.GearSet;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** What every piece of clothing is made of, in every tier. */
public final class Wardrobe {
    private Wardrobe() {}

    private static final Map<GearSet, OutfitLook> OUTFITS = new EnumMap<>(Map.of(GearSet.GARDENER, new GardenClothes(), GearSet.SANDCASTLE, new SandClothes(),
            GearSet.DEPUTY, new FrontierClothes(), GearSet.SNOWBOUND, new FrostClothes(), GearSet.SCRIBE, new InkClothes()));

    /**
     * A piece that blocks can't show, made in Blockbench ({@code docs/ENEMIES.md} §8). It has the three tiers as bones, and what takes the dye hangs on
     * bones that start with {@code dye_}.
     *
     * @param colour of those while it isn't dyed
     */
    public record Model(String name, int colour) {}

    /** Null for a piece made of blocks. */
    public static @Nullable Model model(Clothes piece) {
        return switch (piece) {
            case ICE_WINGS -> new Model("clothes_ice_wings", 0xA6D6EA);
            case LEAF_CAPE -> new Model("clothes_leaf_cape", 0x7AA84A);
            case QUILL_CAP -> new Model("clothes_quill_cap", 0x465894);
            default -> null;
        };
    }

    private record Cut(Clothes piece, ClothesTier tier, boolean hung) {}

    private static final Map<Cut, List<ClothesPart>> MADE = new ConcurrentHashMap<>();

    /** As it is worn: a hat stands on y = 0, a scarf goes round the body, what is on the back leans against z = 0. Empty for a {@link #model}. */
    public static List<ClothesPart> worn(Clothes piece, ClothesTier tier) {
        return MADE.computeIfAbsent(new Cut(piece, tier, false), cut -> switch (piece.slot()) {
            case HAT -> piece.set() == null ? plain(piece) : OUTFITS.get(piece.set()).hat(tier);
            case BACK -> OUTFITS.get(piece.set()).back(tier);
            case SCARF -> round(piece, weave(piece, tier));
        });
    }

    /** A scarf on its hook: both ends hang down from y = 0, with its ornaments on them. Anything else as it is worn. */
    public static List<ClothesPart> hung(Clothes piece, ClothesTier tier) {
        return piece.slot() != Clothes.Slot.SCARF ? worn(piece, tier) : MADE.computeIfAbsent(new Cut(piece, tier, true), cut -> hanging(piece, weave(piece, tier)));
    }

    // ---- Those of no outfit ----------------------------------------------------------------------------------

    private static List<ClothesPart> plain(Clothes hat) {
        return switch (hat) {
            case STRAW -> List.of(box(Blocks.HAY_BLOCK, 0, 0.4, 0, 12.5, 0.8, 10.5), box(Blocks.HAY_BLOCK, 0, 2.2, 0, 7, 3, 6), box(Blocks.RED_WOOL, 0, 1.3, 0, 7.4, 1, 6.4).dye());
            case PARTY -> List.of(box(Blocks.PINK_WOOL, 0, 0.9, 0, 5.6, 1.8, 5.6).dye(), box(Blocks.YELLOW_WOOL, 0, 2.7, 0, 4.2, 1.8, 4.2), box(Blocks.CYAN_WOOL, 0, 4.5, 0, 2.8, 1.8, 2.8),
                    box(Blocks.PINK_WOOL, 0, 6, 0, 1.5, 1.4, 1.5).dye(), box(Blocks.WHITE_WOOL, 0, 7.3, 0, 2.1, 1.7, 2.1));
            case CROWN -> List.of(box(Blocks.GOLD_BLOCK, 0, 0.9, -3, 8, 1.8, 0.8), box(Blocks.GOLD_BLOCK, 0, 0.9, 3, 8, 1.8, 0.8), box(Blocks.GOLD_BLOCK, -3.6, 0.9, 0, 0.8, 1.8, 5.2),
                    box(Blocks.GOLD_BLOCK, 3.6, 0.9, 0, 0.8, 1.8, 5.2), box(Blocks.GOLD_BLOCK, -3.5, 2.6, -3, 1, 1.6, 0.8), box(Blocks.GOLD_BLOCK, 0, 2.9, -3, 1.4, 2.2, 0.8),
                    box(Blocks.GOLD_BLOCK, 3.5, 2.6, -3, 1, 1.6, 0.8), box(Blocks.GOLD_BLOCK, -3.5, 2.6, 3, 1, 1.6, 0.8), box(Blocks.GOLD_BLOCK, 0, 2.6, 3, 1.4, 1.6, 0.8),
                    box(Blocks.GOLD_BLOCK, 3.5, 2.6, 3, 1, 1.6, 0.8), box(Blocks.REDSTONE_BLOCK, 0, 1.1, -3.5, 1.4, 1.2, 0.6).dye(), box(Blocks.LAPIS_BLOCK, -2.5, 1, -3.5, 0.9, 0.9, 0.5),
                    box(Blocks.LAPIS_BLOCK, 2.5, 1, -3.5, 0.9, 0.9, 0.5));
            case BEANIE -> List.of(box(Blocks.WHITE_WOOL, 0, 0.7, 0, 9.4, 1.5, 7.6), box(Blocks.ORANGE_WOOL, 0, 2.5, 0, 8.4, 2.2, 6.6).dye(), box(Blocks.ORANGE_WOOL, 0, 4.1, 0, 6, 1.1, 4.8).dye(),
                    box(Blocks.WHITE_WOOL, 0, 5.6, 0, 2.6, 2.3, 2.6));
            case PROPELLER -> List.of(box(Blocks.RED_WOOL, -1.8, 1.2, 0, 3.6, 2.4, 6.2).dye(), box(Blocks.BLUE_WOOL, 1.8, 1.2, 0, 3.6, 2.4, 6.2), box(Blocks.YELLOW_WOOL, 0, 0.3, -4, 5, 0.6, 2.4),
                    box(Blocks.YELLOW_WOOL, 0, 2.7, 0, 2, 0.6, 2), box(Blocks.IRON_BLOCK, 0, 3.6, 0, 0.5, 1.6, 0.5), box(Blocks.ORANGE_WOOL, 0, 4.5, 0, 11, 0.4, 1.6).moves(Motion.SPIN));
            case TOP_HAT -> List.of(box(Blocks.BLACK_WOOL, 0, 0.4, 0, 10, 0.8, 8.4), box(Blocks.BLACK_WOOL, 0, 3.4, 0, 6.4, 5.6, 5.6), box(Blocks.ORANGE_WOOL, 0, 1.5, 0, 6.8, 1.3, 6).dye());
            default -> throw new IllegalArgumentException(hat.id());
        };
    }

    private static Weave weave(Clothes scarf, ClothesTier tier) {
        if (scarf.set() != null) return OUTFITS.get(scarf.set()).scarf(tier);
        return new Weave(switch (scarf) {
            case ORANGE -> i -> Stitch.cloth(Blocks.ORANGE_WOOL);
            case STRIPES -> i -> i % 2 == 0 ? Stitch.cloth(Blocks.RED_WOOL) : Stitch.of(Blocks.WHITE_WOOL);
            case CHECKS -> i -> i % 2 == 0 ? Stitch.cloth(Blocks.BLACK_WOOL) : Stitch.of(Blocks.LIGHT_GRAY_WOOL);
            case LEAVES -> i -> i % 3 == 1 ? Stitch.cloth(Blocks.FLOWERING_AZALEA_LEAVES) : Stitch.of(Blocks.AZALEA_LEAVES);
            case LIGHTS -> i -> new Stitch(i % 3 == 0 ? Blocks.REDSTONE_BLOCK : i % 3 == 1 ? Blocks.GOLD_BLOCK : Blocks.LAPIS_BLOCK, i % 3 == 0, true);
            case TAPE -> i -> Stitch.cloth(Blocks.YELLOW_CONCRETE);
            default -> throw new IllegalArgumentException(scarf.id());
        }, List.of());
    }

    // ---- Scarves -----------------------------------------------------------------------------------------------

    /** The body is ten wide and seven deep, and a scarf goes round it under the face. */
    private static final double HALF_WIDE = 5, FRONT = -3, BACK = 4, LOW = 3.1, HIGH = 1.7;

    /** Round the body of whoever wears it, with an end hanging down in front. */
    private static List<ClothesPart> round(Clothes scarf, Weave weave) {
        List<ClothesPart> out = new ArrayList<>();
        int n = 0, along = 5, deep = 4;
        double y = LOW + HIGH / 2, wide = (HALF_WIDE * 2 + 1.4) / along, side = (BACK - FRONT) / deep;
        for (int i = 0; i < along; i++) piece(out, scarf, weave, n++, -HALF_WIDE - 0.7 + wide * (i + 0.5), y, FRONT - 0.35, wide, HIGH, 0.7);
        for (int i = 0; i < deep; i++) piece(out, scarf, weave, n++, HALF_WIDE + 0.35, y, FRONT + side * (i + 0.5), 0.7, HIGH, side);
        for (int i = 0; i < along; i++) piece(out, scarf, weave, n++, HALF_WIDE + 0.7 - wide * (i + 0.5), y, BACK + 0.35, wide, HIGH, 0.7);
        for (int i = 0; i < deep; i++) piece(out, scarf, weave, n++, -HALF_WIDE - 0.35, y, BACK - side * (i + 0.5), 0.7, HIGH, side);
        for (int i = 0; i < 3; i++) piece(out, scarf, weave, i + 1, 2.6, LOW + 0.5 - 1.25 * i, FRONT - 0.95, 2, 1.25, 0.5);
        out.addAll(weave.extras());
        return List.copyOf(out);
    }

    private static List<ClothesPart> hanging(Clothes scarf, Weave weave) {
        List<ClothesPart> out = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            piece(out, scarf, weave, i, -1.7, -1 - 1.7 * i, 0.4, 2.6, 1.7, 0.7);
            if (i < 5) piece(out, scarf, weave, i + 1, 1.7, -1 - 1.7 * i, 0.4, 2.6, 1.7, 0.7);
        }
        piece(out, scarf, weave, 0, 0, 0.3, 0.5, 6, 1.4, 0.9);
        // What it wears in front, pinned to the cloth.
        for (ClothesPart part : weave.extras()) if (part.z() < FRONT - 0.5 && Math.abs(part.x()) < HALF_WIDE) out.add(part.by(0, -7, 4));
        return List.copyOf(out);
    }

    private static void piece(List<ClothesPart> out, Clothes scarf, Weave weave, int i, double x, double y, double z, double wide, double high, double deep) {
        Stitch stitch = weave.stitches().apply(i);
        if (scarf == Clothes.LIGHTS) {
            // A wire with a bulb on every piece of it.
            out.add(box(Blocks.GREEN_WOOL, x, y, z, Math.max(wide, 0.5), 0.45, deep <= 0.5 || deep > 1 ? deep : 0.4));
            out.add(as(stitch, box(stitch.block(), x, y - 0.4, z + (z < 0 ? -0.2 : 0.2), 1, 1.1, 1)));
            return;
        }
        out.add(as(stitch, box(stitch.block(), x, y, z, wide, high, deep)));
        if (scarf == Clothes.TAPE) out.add(box(Blocks.BLACK_CONCRETE, x, y + high * 0.2, z, wide > deep ? 0.3 : deep > 1 ? wide + 0.1 : 0.3, high * 0.6, wide > deep ? deep + 0.1 : 0.3));
    }

    private static ClothesPart as(Stitch stitch, ClothesPart part) {
        if (stitch.dyed()) part = part.dye();
        return stitch.glows() ? part.glow() : part;
    }
}
