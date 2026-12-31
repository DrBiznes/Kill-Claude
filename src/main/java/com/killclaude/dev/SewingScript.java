package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.ranch.sewing.SewingSpot;
import com.killclaude.ranch.sewing.SewingStation;
import com.killclaude.ranch.sewing.client.GrandLook;
import com.killclaude.ranch.sewing.client.SewingScreen;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.Subagents;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The sewing room with a real client, for {@link PlaygroundSelfTest}. Its pictures are the check of the art. */
final class SewingScript {
    private SewingScript() {}

    private static int most;

    static void sewing(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/sew").buttonPos();
        board(front);
        press(buttons, "ranch/sew", 440);
        then(400, p -> {});
        then(5, p -> check("the button opens the sewing room", screen() instanceof SewingScreen, String.valueOf(screen())));
        then(5, p -> show(null));
        // Each of the four things opens the screen, by a real right click.
        for (SewingSpot spot : SewingSpot.values()) {
            then(20, p -> {
                p.setGameMode(GameType.ADVENTURE);
                Vec3 at = Vec3.atBottomCenterOf(HubLayout.LAND.world(spot.at()));
                boolean mirror = spot == SewingSpot.MIRROR;
                p.teleportTo(p.serverLevel(), at.x + (mirror ? 0 : 1.6), at.y, at.z - (mirror ? 1.6 : 0), Set.of(), mirror ? 0 : 90, 25);
            });
            for (int i = 0; i < 6; i++) then(2, p -> PlaygroundSelfTest.look(p, Vec3.atCenterOf(HubLayout.LAND.world(spot.at()))));
            // A busy client can miss a short press, so a miss gets another go.
            for (int go = 0; go < 6; go++) {
                then(4, p -> PlaygroundSelfTest.holdUse = screen() == null);
                then(8, p -> PlaygroundSelfTest.holdUse = false);
            }
            then(10, p -> check("a click on the " + spot + " opens the screen", screen() instanceof SewingScreen, String.valueOf(screen())));
            then(5, p -> show(null));
        }
        // From the client, as a click on the screen sends it.
        then(5, p -> Sewing.open(p, SewingSpot.MACHINE));
        then(20, p -> send(Sewing.Do.sew(first(p), Clothes.FLOWER_CROWN, ClothesTier.PLAIN, null), Sewing.Do.sew(first(p), Clothes.FLOWER_CROWN, ClothesTier.PLAIN, null),
                Sewing.Do.sew(first(p), Clothes.LEAF_CAPE, ClothesTier.PLAIN, null), Sewing.Do.sew(first(p), Clothes.VINE_SCARF, ClothesTier.PLAIN, null)));
        then(30, p -> check("a hat and a scarf are sewn and on, once, and no cape at level 1", gear(p).tier(Clothes.FLOWER_CROWN) == ClothesTier.PLAIN && !gear(p).has(Clothes.LEAF_CAPE) && gear(p).scraps(GearSet.GARDENER) == 33
                && one(p).outfit().hat() == Clothes.FLOWER_CROWN && one(p).outfit().scarf() == Clothes.VINE_SCARF, gear(p) + ", " + one(p)));
        page(SewingSpot.MACHINE, 0, 0, 1);
        then(5, p -> Profiles.change(p, Built.PART, built -> built.at(Building.SEWING_ROOM, 3)));
        then(20, p -> {
            for (ClothesTier tier : ClothesTier.values()) for (Clothes piece : GearSet.GARDENER.pieces()) send(Sewing.Do.sew(first(p), piece, tier, null));
            send(Sewing.Do.dye(first(p), Clothes.Slot.HAT, DyeColor.CYAN), Sewing.Do.dye(first(p), Clothes.Slot.HAT, DyeColor.CYAN), Sewing.Do.sew(first(p), Clothes.STRAW, ClothesTier.PLAIN, GearSet.SCRIBE));
        });
        then(30, p -> check("raised to Grand for 28 cloth and 6 crests, a straw hat from the Fine Print's", GearSet.GARDENER.pieces().stream().allMatch(piece -> gear(p).tier(piece) == ClothesTier.GRAND)
                && gear(p).scraps(GearSet.GARDENER) == 12 && gear(p).crests(GearSet.GARDENER) == 3 && gear(p).scraps(GearSet.SCRIBE) == 38, gear(p) + ""));
        then(5, p -> check("dyed for one flower", gear(p).dye(first(p), Clothes.Slot.HAT) == DyeColor.CYAN && Profiles.get(p, Pantry.PART).count(Ingredient.DYE_FLOWER) == 19, Profiles.get(p, Pantry.PART) + ""));
        // It has on the straw hat now. Back to the crown.
        then(5, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.WEAR, first(p), Clothes.FLOWER_CROWN.id())));
        // Everything there is to see: nothing under the mouse, then pieces, tiers, dyes and paints.
        page(SewingSpot.MACHINE, 0, 0, 1);
        page(SewingSpot.MACHINE, 340, 90, 1);
        page(SewingSpot.MACHINE, 260, 110, 1);
        page(SewingSpot.LOOM, 0, 0, 1);
        page(SewingSpot.LOOM, 220, 105, 1);
        page(SewingSpot.POT, 0, 0, 1);
        page(SewingSpot.POT, 200, 118, 1);
        page(SewingSpot.POT, 135, 180, 1);
        page(SewingSpot.MIRROR, 0, 0, 3);
        page(SewingSpot.MIRROR, 330, 72, 1);
        then(5, p -> show(null));
        then(40, Playground::enter);
        then(60, p -> {});
    }

    /** What the art looks like in the game: the rack, and each whole Grand outfit on four abilities, so that each ability is seen in two. */
    static void grand(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/rack").buttonPos();
        rack(buttons, front);
        for (GearSet set : GearSet.values()) grand(buttons, front, set);
        then(40, Playground::enter);
        then(60, p -> {});
    }

    /** What was made in Blockbench: the room at each level, each thing in it at work, and the three pieces of clothing in every tier, plain and dyed, from both sides. */
    static void models(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/sew").buttonPos();
        board(front);
        press(buttons, "ranch/sew", 440);
        then(400, p -> show(null));
        then(5, p -> {
            show(null);
            fly(p);
            // Empty hands: a sword would hide a third of it.
            p.getInventory().clearContent();
        });
        Vec3 room = Vec3.atBottomCenterOf(SewingSpot.MACHINE.at());
        for (int level = 1; level <= Building.TOP; level++) {
            int to = level;
            then(60, p -> Profiles.change(p, Built.PART, built -> built.at(Building.SEWING_ROOM, to)));
            see(room.add(5.5, 1.9, -2.5), room.add(0, 0.5, 1.5), 30);
            see(room.add(4, 1.9, 3), room.add(0, 0.5, -2), 30);
            see(room.add(3, 1.8, -1), room.add(4, 0.8, 4), 30);
        }
        // Each at work, seen near by.
        see(room.add(2.4, 1.8, 0.8), room.add(0, 0.7, 0), 20);
        then(1, p -> PlaygroundSelfTest.closeUp = true);
        then(50, p -> Sewing.did(p, Sewing.Do.sew(first(p), Clothes.QUILL_CAP, ClothesTier.PLAIN, null)));
        see(room.add(2.6, 1.8, 2.2), room.add(0, 0.9, 3), 10);
        then(60, p -> Sewing.did(p, Sewing.Do.sew(first(p), Clothes.STRAW, ClothesTier.PLAIN, GearSet.SCRIBE)));
        see(room.add(2, 1.8, -2.4), room.add(0, 0.6, -3), 10);
        then(30, p -> Sewing.did(p, Sewing.Do.dye(first(p), Clothes.Slot.HAT, DyeColor.PINK)));
        see(room.add(4, 1.8, 1.6), room.add(4, 0.9, 4), 30);
        then(1, p -> PlaygroundSelfTest.closeUp = false);
        Vec3 middle = HubRanch.MIDDLE;
        then(10, p -> {
            p.teleportTo(p.serverLevel(), HubLayout.LAND.world(middle).x, HubLayout.LAND.world(middle).y + 3, HubLayout.LAND.world(middle).z + 4, Set.of(), 180, 20);
            for (int row = 0; row < 2; row++) {
                DyeColor dye = row == 0 ? null : DyeColor.MAGENTA;
                List<Outfit> outfits = new ArrayList<>();
                for (Clothes piece : new Clothes[] {Clothes.ICE_WINGS, Clothes.LEAF_CAPE, Clothes.QUILL_CAP}) for (ClothesTier tier : ClothesTier.values()) outfits.add(Outfit.NONE.with(piece.slot(), piece, tier, dye));
                SewingStation.row(p, HubLayout.LAND.world(middle.add(0, 0, -5 * row)), outfits);
            }
        });
        then(40, p -> {});
        for (int row = 0; row < 2; row++) for (int side : new int[] {1, -1}) for (double x : new double[] {-5.4, 0, 5.4}) see(middle.add(x, 1.9, -5 * row + 2.4 * side), middle.add(x, 0.7, -5 * row), 25);
        then(5, p -> SewingStation.clear());
        then(40, Playground::enter);
        then(60, p -> {});
    }

    private static void fly(ServerPlayer p) {
        p.getServer().overworld().setDayTime(6000);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
    }

    private static void board(BlockPos front) {
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
    }

    /** All the pieces side by side, from the front, near by, and from behind. */
    private static void rack(Map<String, PlacedButton> buttons, BlockPos front) {
        then(40, Playground::enter);
        board(front);
        press(buttons, "ranch/rack", 440);
        then(400, p -> {});
        then(20, SewingScript::fly);
        Vec3 middle = HubRanch.MIDDLE;
        for (double x : new double[] {-3, 0, 3}) see(middle.add(x, 2.6, 2.2), middle.add(x, 0.2, -1.8), 40);
        for (double x : new double[] {-3, 0, 3}) see(middle.add(x, 2.6, -5.8), middle.add(x, 0.2, -1.8), 40);
        then(20, Playground::enter);
        then(60, p -> {});
        board(front);
        press(buttons, "ranch/rack", 20);
    }

    /** One whole Grand outfit and four of the ten abilities, one after another at the dummy. */
    private static void grand(Map<String, PlacedButton> buttons, BlockPos front, GearSet set) {
        then(20, Playground::enter);
        board(front);
        press(buttons, "ranch/grand_" + set.id(), 300);
        then(2, p -> {
            p.getServer().overworld().setDayTime(6000);
            PlaygroundSelfTest.walk = "v";
        });
        then(2, p -> PlaygroundSelfTest.walk = "");
        for (int i = 0; i < 4; i++) {
            SubagentKind kind = SubagentKind.values()[(set.ordinal() * 4 + i) % SubagentKind.values().length];
            then(5, p -> {
                most = 0;
                p.setGameMode(GameType.ADVENTURE);
                Vec3 dummy = HubLayout.LAND.world(HubRanch.DUMMY);
                p.teleportTo(p.serverLevel(), dummy.x + 6, dummy.y, dummy.z, Set.of(), 90, 5);
                Herd herd = Profiles.get(p, Herd.PART);
                Herd.One one = herd.all().stream().filter(o -> o.isA() == kind).findFirst().orElseThrow();
                RanchBook.did(p, new RanchBook.Do(RanchBook.Action.TAKE, one.key(), ""));
            });
            for (int t = 0; t < 8; t++) then(3, p -> PlaygroundSelfTest.look(p, HubLayout.LAND.world(HubRanch.DUMMY).add(0, 0.8, 0)));
            then(0, p -> PlaygroundSelfTest.closeUp = true);
            then(1, p -> check(set + " " + kind + " is called", Subagents.use(p), Subagents.body(p) + ""));
            for (int t = 0; t < 12; t++) then(5, p -> most = Math.max(most, GrandLook.count()));
            then(0, p -> PlaygroundSelfTest.closeUp = false);
            then(20, p -> check(set + " shows on " + kind, most > 0, most + " things of it seen"));
            then(kind == SubagentKind.FORK || kind == SubagentKind.SPROUT ? 120 : 60, p -> {});
        }
        then(5, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.HOME, "", "")));
        then(2, p -> PlaygroundSelfTest.walk = "v");
        then(2, p -> PlaygroundSelfTest.walk = "");
    }

    private static void see(Vec3 eye, Vec3 at, int ticks) {
        then(2, p -> {
            p.getServer().overworld().setDayTime(6000);
            Vec3 from = HubLayout.LAND.world(eye), d = HubLayout.LAND.world(at).subtract(from);
            p.teleportTo(p.serverLevel(), from.x, from.y - p.getEyeHeight(), from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
        then(ticks, p -> {});
    }

    /** That page with the mouse there, long enough for so many pictures. */
    private static void page(SewingSpot page, int mouseX, int mouseY, int pictures) {
        then(5, p -> Minecraft.getInstance().execute(() -> {
            if (screen() instanceof SewingScreen open) open.turn(page, mouseX, mouseY);
        }));
        for (int i = 0; i < pictures; i++) then(50, p -> check("the page " + page + " is open", screen() instanceof SewingScreen, String.valueOf(screen())));
    }

    private static void send(Sewing.Do... what) {
        Minecraft.getInstance().execute(() -> {
            for (Sewing.Do one : what) PacketDistributor.sendToServer(one);
        });
    }

    private static @Nullable Screen screen() {
        return Minecraft.getInstance().screen;
    }

    private static void show(@Nullable Screen screen) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(screen));
    }

    private static Gear gear(ServerPlayer p) {
        return Profiles.get(p, Gear.PART);
    }

    private static Herd.One one(ServerPlayer p) {
        return Profiles.get(p, Herd.PART).all().getFirst();
    }

    private static String first(ServerPlayer p) {
        return one(p).key();
    }
}
