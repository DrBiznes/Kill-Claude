package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Sheet;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.ranch.sewing.SewingSpot;
import com.killclaude.ranch.sewing.look.ClothesPart;
import com.killclaude.ranch.sewing.look.Wardrobe;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesCut;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ranch's sewing room (docs/RANCH.md §5): what a piece costs and in which room, that it is paid for once, and what is kept of it. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SewingGameTests {
    private SewingGameTests() {}

    private static final String BATCH = "sewing";

    private static <T> T read(ProfilePart<T> part, String nbt) {
        try {
            return part.codec().parse(NbtOps.INSTANCE, TagParser.parseTag(nbt)).getOrThrow();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static <T> T again(ProfilePart<T> part, T value) {
        return part.codec().parse(NbtOps.INSTANCE, part.codec().encodeStart(NbtOps.INSTANCE, value).getOrThrow()).getOrThrow();
    }

    private static <T> int bytes(ProfilePart<T> part, T value) {
        return part.codec().encodeStart(JsonOps.INSTANCE, value).getOrThrow().toString().getBytes(StandardCharsets.UTF_8).length;
    }

    private static Gear gear(ServerPlayer player) {
        return Profiles.get(player, Gear.PART);
    }

    /** The sums in docs/RANCH.md §5 are these. */
    @GameTest(template = "empty", batch = BATCH)
    public static void clothesCostWhatTheDocSays(GameTestHelper helper) {
        for (GearSet set : GearSet.values()) {
            int[] cloth = new int[3], finds = new int[3], crests = new int[3];
            Gear gear = Gear.NONE.carved(set, 17, 3).plusFinds(set, 23);
            for (ClothesTier tier : ClothesTier.values()) for (Clothes piece : set.pieces()) {
                cloth[tier.ordinal()] += GearSet.cloth(piece, tier);
                finds[tier.ordinal()] += GearSet.finds(piece, tier);
                crests[tier.ordinal()] += GearSet.crests(piece, tier);
                Gear before = gear;
                gear = gear.sew(piece, tier, null);
                check(helper, gear.tier(piece) == tier, piece + " is " + gear.tier(piece) + " after sewing it " + tier);
                check(helper, before.scraps(set) - gear.scraps(set) == GearSet.cloth(piece, tier) && before.finds(set) - gear.finds(set) == GearSet.finds(piece, tier) && before.crests(set) - gear.crests(set) == GearSet.crests(piece, tier), piece + " " + tier + " took something else than its price");
                check(helper, gear.sew(piece, tier, null).equals(gear), piece + " " + tier + " is paid twice");
            }
            check(helper, List.of(cloth[0], cloth[1], cloth[2]).equals(List.of(11, 6, 0)) && List.of(finds[0], finds[1], finds[2]).equals(List.of(0, 8, 15))
                    && List.of(crests[0], crests[1], crests[2]).equals(List.of(0, 0, 3)), set + " costs other sums");
            check(helper, gear.scraps(set) == 0 && gear.finds(set) == 0 && gear.crests(set) == 0, "17 cloth, 23 of the wild and 3 crests make all of it: " + gear);
            for (Clothes piece : set.pieces()) check(helper, gear.next(piece) == null, piece + " could be raised above Grand");
        }
        // Not two steps at once, not without a crest, not with another world's cloth.
        Gear rich = Gear.NONE.carved(GearSet.GARDENER, 50, 0).carved(GearSet.SCRIBE, 50, 9);
        check(helper, rich.sew(Clothes.FLOWER_CROWN, ClothesTier.FINE, null).equals(rich), "Fine before Plain");
        Gear plain = rich.sew(Clothes.FLOWER_CROWN, ClothesTier.PLAIN, GearSet.SCRIBE);
        check(helper, plain.scraps(GearSet.SCRIBE) == 50 && plain.scraps(GearSet.GARDENER) == 45, "sewn from another world's cloth: " + plain);
        check(helper, plain.sew(Clothes.FLOWER_CROWN, ClothesTier.FINE, null).equals(plain), "Fine without the wild find");
        // The twelve plain ones, from the cloth one picks, once.
        for (Clothes piece : Clothes.shop()) {
            Gear one = Gear.NONE.carved(GearSet.SCRIBE, 2, 0).sew(piece, ClothesTier.PLAIN, GearSet.SCRIBE);
            check(helper, one.has(piece) && one.scraps(GearSet.SCRIBE) == 0 && one.next(piece) == null, piece + ": " + one);
            check(helper, rich.sew(piece, ClothesTier.PLAIN, null).equals(rich) && rich.sew(piece, ClothesTier.PLAIN, GearSet.DEPUTY).equals(rich), piece + " from no cloth");
        }
        helper.succeed();
    }

    /** Level 1 sews hats and scarves, 2 back pieces and Fine, 3 Grand, and the same click twice pays once. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theSewingRoomLimitsWhatIsSewn(GameTestHelper helper) {
        check(helper, Building.SEWING_ROOM.open(), "the sewing room isn't on sale");
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel(), UUID.randomUUID());
        Clothes hat = Clothes.FLOWER_CROWN, scarf = Clothes.VINE_SCARF, back = Clothes.LEAF_CAPE;
        Profiles.change(player, Gear.PART, gear -> gear.carved(GearSet.GARDENER, 90, 20).plusFinds(GearSet.GARDENER, 50));
        check(helper, Sewing.level(player) == 1, "it begins at level " + Sewing.level(player));
        check(helper, Sewing.sew(player, hat, ClothesTier.PLAIN, null) && Sewing.sew(player, scarf, ClothesTier.PLAIN, null) && Sewing.sew(player, Clothes.STRAW, ClothesTier.PLAIN, GearSet.GARDENER), "hats and scarves at level 1");
        int cloth = gear(player).scraps(GearSet.GARDENER);
        check(helper, cloth == 90 - 5 - 2 - 2, "they cost " + (90 - cloth));
        check(helper, !Sewing.sew(player, hat, ClothesTier.PLAIN, null) && !Sewing.sew(player, Clothes.STRAW, ClothesTier.PLAIN, GearSet.GARDENER) && gear(player).scraps(GearSet.GARDENER) == cloth, "a second click paid again");
        check(helper, !Sewing.sew(player, back, ClothesTier.PLAIN, null) && !Sewing.sew(player, hat, ClothesTier.FINE, null) && gear(player).scraps(GearSet.GARDENER) == cloth, "too much at level 1");
        Profiles.change(player, Built.PART, built -> built.at(Building.SEWING_ROOM, 2));
        check(helper, Sewing.sew(player, back, ClothesTier.PLAIN, null) && Sewing.sew(player, hat, ClothesTier.FINE, null) && !Sewing.sew(player, hat, ClothesTier.GRAND, null), "level 2");
        Profiles.change(player, Built.PART, built -> built.at(Building.SEWING_ROOM, 3));
        check(helper, Sewing.sew(player, hat, ClothesTier.GRAND, null) && gear(player).tier(hat) == ClothesTier.GRAND && gear(player).crests(GearSet.GARDENER) == 19, "level 3: " + gear(player));
        // Whoever has one from the old shop needn't pay for it.
        Herd.give(player.getUUID(), SubagentKind.FORK, SubagentSkin.CLAY);
        Profiles.change(player, Herd.PART, herd -> new Herd(herd.all(), "", List.of(), 0, List.of(Clothes.CROWN.id())));
        cloth = gear(player).scraps(GearSet.GARDENER);
        check(helper, !Sewing.sew(player, Clothes.CROWN, ClothesTier.PLAIN, GearSet.GARDENER) && gear(player).scraps(GearSet.GARDENER) == cloth, "paid for a crown that is theirs");
        // Nothing from somewhere else than the ranch.
        Gear before = gear(player);
        Sewing.did(player, Sewing.Do.sew("fork.clay", scarf, ClothesTier.FINE, null));
        check(helper, gear(player).equals(before), "sewn from far away");
        TestKit.leave(player);
        helper.succeed();
    }

    /** A flower a colour, no flower for the same colour again, for washing or for nothing on, and each pet has its own. */
    @GameTest(template = "empty", batch = BATCH)
    public static void dyesArePaidOnceAndKeptForEach(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel(), UUID.randomUUID());
        Herd.give(player.getUUID(), SubagentKind.FORK, SubagentSkin.CLAY);
        Herd.give(player.getUUID(), SubagentKind.STORM, SubagentSkin.MOSS);
        String fork = "fork.clay", storm = "storm.moss";
        for (Clothes piece : new Clothes[] {Clothes.BUCKET_HELM, Clothes.TOWEL}) {
            Profiles.change(player, Gear.PART, gear -> gear.given(piece, ClothesTier.FINE));
            for (String key : new String[] {fork, storm}) Herd.dress(player, key, piece);
        }
        check(helper, !Sewing.dye(player, fork, Clothes.Slot.HAT, DyeColor.RED), "dyed without a flower");
        Profiles.change(player, Pantry.PART, pantry -> pantry.plus(Ingredient.DYE_FLOWER, 3));
        check(helper, Sewing.dye(player, fork, Clothes.Slot.HAT, DyeColor.RED) && flowers(player) == 2, "a flower for red: " + flowers(player));
        check(helper, !Sewing.dye(player, fork, Clothes.Slot.HAT, DyeColor.RED) && flowers(player) == 2, "the same click twice: " + flowers(player));
        check(helper, !Sewing.dye(player, fork, Clothes.Slot.BACK, DyeColor.RED) && !Sewing.dye(player, "rocket.sand", Clothes.Slot.HAT, DyeColor.RED) && flowers(player) == 2, "dyed nothing: " + flowers(player));
        check(helper, Sewing.dye(player, storm, Clothes.Slot.HAT, DyeColor.WHITE) && Sewing.dye(player, storm, Clothes.Slot.SCARF, DyeColor.BLACK) && flowers(player) == 0, "two for the other: " + flowers(player));
        Outfit one = outfit(player, fork), other = outfit(player, storm);
        check(helper, one.cut().dye(Clothes.Slot.HAT) == DyeColor.RED && one.cut().dye(Clothes.Slot.SCARF) == null, "the first: " + one);
        check(helper, other.cut().dye(Clothes.Slot.HAT) == DyeColor.WHITE && other.cut().dye(Clothes.Slot.SCARF) == DyeColor.BLACK && other.cut().tier(Clothes.Slot.HAT) == ClothesTier.FINE, "the second: " + other);
        check(helper, again(Gear.PART, gear(player)).equals(gear(player)), "it comes back as something else");
        check(helper, Sewing.dye(player, storm, Clothes.Slot.HAT, null) && !Sewing.dye(player, storm, Clothes.Slot.HAT, null) && outfit(player, storm).cut().dye(Clothes.Slot.HAT) == null && outfit(player, fork).cut().dye(Clothes.Slot.HAT) == DyeColor.RED, "washed out");
        // No boost from any of it.
        Sheet bare = Boosts.atRanch(player);
        for (Clothes piece : Clothes.values()) Profiles.change(player, Gear.PART, gear -> gear.given(piece, ClothesTier.GRAND));
        for (Clothes piece : GearSet.SNOWBOUND.pieces()) Herd.dress(player, fork, piece);
        Herd.take(player, fork);
        check(helper, Outfit.whole(Clothes.FUR_HOOD, Clothes.MUFFLER, Clothes.ICE_WINGS) == GearSet.SNOWBOUND && Boosts.atRanch(player).equals(bare), "clothes give " + Boosts.atRanch(player) + " instead of " + bare);
        TestKit.leave(player);
        helper.succeed();
    }

    private static int flowers(ServerPlayer player) {
        return Profiles.get(player, Pantry.PART).count(Ingredient.DYE_FLOWER);
    }

    private static Outfit outfit(ServerPlayer player, String key) {
        return gear(player).outfit(Profiles.get(player, Herd.PART).get(key));
    }

    /** What 0.2.4 wrote stays: hats, which had cost a crest, are Fine, and the rest Plain. What a later build adds stays as well. */
    @GameTest(template = "empty", batch = BATCH)
    public static void oldClothesStay(GameTestHelper helper) {
        Gear old = read(Gear.PART, "{scraps:{terraces:4,sandbox:1},crests:{terraces:1},made:[\"vine_scarf\",\"flower_crown\",\"leaf_cape\"]}");
        check(helper, old.tier(Clothes.FLOWER_CROWN) == ClothesTier.FINE && old.tier(Clothes.VINE_SCARF) == ClothesTier.PLAIN && old.tier(Clothes.LEAF_CAPE) == ClothesTier.PLAIN && old.tier(Clothes.TOWEL) == null, "an old profile: " + old);
        check(helper, old.scraps(GearSet.GARDENER) == 4 && old.crests(GearSet.GARDENER) == 1 && again(Gear.PART, old).equals(old), "what there was to sew with: " + old);
        // Raised from there, and never made a second time.
        Gear raised = old.plusFinds(GearSet.GARDENER, 2).sew(Clothes.VINE_SCARF, ClothesTier.FINE, null);
        check(helper, raised.tier(Clothes.VINE_SCARF) == ClothesTier.FINE && raised.scraps(GearSet.GARDENER) == 3 && old.sew(Clothes.FLOWER_CROWN, ClothesTier.PLAIN, null).equals(old), "raised: " + raised);
        // The build before reads the same words: the piece itself is still in the list by its own name.
        check(helper, raised.made().contains("vine_scarf") && raised.made().contains("vine_scarf_fine"), "written: " + raised.made());
        Gear later = read(Gear.PART, "{made:[\"flower_crown\",\"flower_crown_grand\",\"moon_boots\",\"moon_boots_shiny\"],dyes:{\"fork.clay\":2147483647,\"Not a pet\":3,\"juggler.plaid\":1}}");
        check(helper, later.tier(Clothes.FLOWER_CROWN) == ClothesTier.GRAND && again(Gear.PART, later).made().contains("moon_boots_shiny"), "a later build's: " + later);
        check(helper, later.dyes().equals(Map.of("juggler.plaid", 1)), "colours nobody knows: " + later.dyes());
        helper.succeed();
    }

    /** Everything there is, Grand and dyed, on every pet there can be, still fits into the profile. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theBestClothesFitTheProfile(GameTestHelper helper) {
        Gear gear = Gear.NONE;
        for (GearSet set : GearSet.values()) gear = gear.carved(set, 999, 999);
        for (Clothes piece : Clothes.values()) gear = gear.given(piece, ClothesTier.GRAND);
        for (int i = 0; i < 100; i++) gear = gear.paid(UUID.randomUUID(), "wool.cold_storage.line_of_sight", GearSet.SNOWBOUND, 0, 0);
        List<Herd.One> all = new ArrayList<>();
        for (SubagentKind kind : SubagentKind.values()) for (SubagentSkin skin : SubagentSkin.values()) if (!skin.earned()) all.add(new Herd.One(kind.id(), skin.id(), "gold", false, "sheriff_hat", "vine_scarf", "WWWWWWWWWWWWWWWW", 9999, 9999, "scroll_pack", 9999));
        for (Herd.One one : all) for (Clothes.Slot slot : Clothes.Slot.values()) gear = gear.dyed(one.key(), slot, DyeColor.BLACK);
        check(helper, gear.dyes().size() == all.size() && again(Gear.PART, gear).equals(gear), "not everything is kept: " + gear.dyes().size() + " of " + all.size());
        for (Clothes piece : Clothes.values()) check(helper, gear.tier(piece) == (piece.set() == null ? ClothesTier.PLAIN : ClothesTier.GRAND), piece + " is " + gear.tier(piece));
        int wide = bytes(Gear.PART, gear), herd = bytes(Herd.PART, new Herd(all, "", List.of("gold", "wool", "magma"), 0, Stream.of(Clothes.shop()).map(Clothes::id).toList()));
        check(helper, wide < 23 * 1024 && herd < 23 * 1024, "the clothes take " + wide + " bytes, the pets " + herd);
        helper.succeed();
    }

    /** A piece that is a model has every tier in it, each with something for the dye, and a glow for Grand. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelsHaveAllLooks(GameTestHelper helper) {
        for (Clothes piece : Clothes.values()) {
            Wardrobe.Model model = Wardrobe.model(piece);
            if (model == null) continue;
            String at = "/assets/killclaude/", geo = read(at + "geo/entity/" + model.name() + ".geo.json"), moves = read(at + "animations/entity/" + model.name() + ".animation.json");
            for (ClothesTier tier : ClothesTier.values()) {
                check(helper, geo.matches("(?s).*\"name\":\\s*\"" + tier.id() + "\".*") && geo.matches("(?s).*\"name\":\\s*\"dye_\\w+_" + tier.id() + "\".*"), model.name() + " has no " + tier + ", or nothing to dye on it");
            }
            check(helper, moves.contains("\"idle\"") && (piece.slot() != Clothes.Slot.BACK || moves.contains("\"fly\"")), model.name() + " doesn't move");
            check(helper, SewingGameTests.class.getResource(at + "textures/entity/" + model.name() + "_glowmask.png") != null, model.name() + " doesn't glow");
        }
        helper.succeed();
    }

    private static String read(String resource) {
        try (java.io.InputStream in = SewingGameTests.class.getResourceAsStream(resource)) {
            return in == null ? "" : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return "";
        }
    }

    /** One number for three pieces, and what a whole Grand outfit is. */
    @GameTest(template = "empty", batch = BATCH)
    public static void whatIsWornIsOneNumber(GameTestHelper helper) {
        for (ClothesTier tier : ClothesTier.values()) for (DyeColor dye : DyeColor.values()) for (Clothes.Slot slot : Clothes.Slot.values()) {
            ClothesCut cut = new ClothesCut(ClothesCut.NONE.with(slot, tier).with(slot, dye).bits());
            for (Clothes.Slot other : Clothes.Slot.values()) {
                check(helper, cut.tier(other) == (other == slot ? tier : ClothesTier.PLAIN) && cut.dye(other) == (other == slot ? dye : null), slot + " " + tier + " " + dye + " is " + cut);
            }
        }
        Outfit grand = Outfit.of(GearSet.DEPUTY, ClothesTier.GRAND);
        check(helper, grand.hat() == Clothes.SHERIFF_HAT && Outfit.whole(grand.hat(), grand.scarf(), grand.back()) == GearSet.DEPUTY && grand.cut().tier(Clothes.Slot.BACK) == ClothesTier.GRAND, "a Grand outfit: " + grand);
        // Each piece has a look in each tier, and something on it takes a dye.
        for (Clothes piece : Clothes.values()) for (ClothesTier tier : ClothesTier.values()) {
            // One from Blockbench has the three looks as bones, which modelsHaveAllLooks looks at.
            if (Wardrobe.model(piece) != null) continue;
            List<ClothesPart> look = Wardrobe.hung(piece, tier);
            check(helper, !look.isEmpty() && look.stream().anyMatch(ClothesPart::dyed), piece + " " + tier + " can't be dyed");
            if (piece.set() == null || tier == ClothesTier.PLAIN) continue;
            check(helper, !look.equals(Wardrobe.hung(piece, ClothesTier.values()[tier.ordinal() - 1])), piece + " looks the same " + tier);
            if (tier == ClothesTier.GRAND) check(helper, look.stream().anyMatch(ClothesPart::glows), piece + " doesn't glow");
        }
        Language words = Language.getInstance();
        for (ClothesTier tier : ClothesTier.values()) {
            for (String key : new String[] {"tier.", "whole.", "says.tier."}) check(helper, words.has("killclaude.sewing." + key + tier.id()), "no words for " + key + tier);
        }
        for (SewingSpot spot : SewingSpot.values()) check(helper, words.has("killclaude.sewing.tab." + spot.name().toLowerCase(Locale.ROOT)), "no words for " + spot);
        helper.succeed();
    }
}
