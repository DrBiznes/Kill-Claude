package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The three magic styles photographed (docs/MAGIC.md §6): each at rest and at the moments of its casts, through your own eyes,
 * from behind and from in front as somebody else would see it, and left-handed. {@code KC_SELFTEST_ONLY=magic}, for
 * {@link PlaygroundSelfTest}; the pictures are {@code run/screenshots/magic_*.png}. It checks nothing: somebody looks.
 */
final class MagicPoseScript {
    private MagicPoseScript() {}

    /** A way of looking: its name in the file, and the camera. */
    private record View(String name, boolean back, boolean front) {}

    private static final View OWN = new View("own", false, false), BACK = new View("back", true, false), FRONT = new View("front", false, true);

    static void poses(Map<String, PlacedButton> buttons) {
        for (View view : List.of(OWN, BACK, FRONT)) {
            camera(view);
            String v = view.name();
            // The wand: at rest, casting with the button held, back at rest, and its big spell.
            hold(Wands.SPARK_WAND.get(), null);
            snap(20, v + "_wand_idle");
            press(false);
            snaps(v + "_wand_cast", 1, 2, 4, 8, 9, 15);
            release(false);
            snaps(v + "_wand_after", 3, 6, 14);
            press(true);
            snaps(v + "_wand_big", 2, 4, 9);
            release(true);
            // Every staff: at rest, a swing, the finisher, the big spell's wind-up and strike.
            for (var staff : List.of(Staffs.EMBER_WAND, Staffs.HEAVY_LOAD, Staffs.SPIN_LOCK, Staffs.FLOATING_POINT, Staffs.CUTTING_EDGE, Staffs.EXTENDED_THINKING)) {
                SpellItem item = staff.get();
                String n = v + "_" + item.spell().id;
                hold(item, null);
                snap(20, n + "_idle");
                if (item == Staffs.EXTENDED_THINKING.get()) {
                    press(false);
                    snaps(n + "_charge", 8, 32);
                    release(false);
                    snaps(n + "_release", 2);
                } else {
                    var spell = (com.killclaude.combat.spell.StaffSpell) item.spell();
                    press(false);
                    snaps(n + "_swing", 3);
                    snaps(n + "_finisher", spell.stepCooldown(0) + spell.stepCooldown(1) - 1, 3);
                    release(false);
                }
                then(30, player -> {});
                press(true);
                snaps(n + "_big", 6, 5, 4);
                release(true);
                then(70, player -> {});
            }
            // A tome with a basic attack of its own, then the ray and the great beam, a wool in the other hand.
            hold(Tomes.DARK_MODE.get(), null);
            snap(20, v + "_darkmode_idle");
            press(false);
            snaps(v + "_darkmode_basic", 3, 12);
            release(false);
            for (boolean wool : new boolean[] {false, true}) {
                String n = v + "_attention" + (wool ? "_wool" : "");
                hold(Tomes.BOOK_OF_FULL_ATTENTION.get(), wool ? new ItemStack(Items.RED_WOOL) : null);
                snap(20, n + "_idle");
                press(false);
                snaps(n + "_channel", 12);
                release(false);
                press(true);
                snaps(n + "_big", 10, 20);
                release(true);
                then(80, player -> {});
            }
        }
        // Left-handed: the same three, seen from behind and from in front.
        then(1, player -> PlaygroundSelfTest.leftHanded = true);
        for (View view : List.of(OWN, BACK, FRONT)) {
            camera(view);
            String v = "left_" + view.name();
            for (SpellItem item : List.of(Wands.SPARK_WAND.get(), Staffs.EMBER_WAND.get(), Tomes.DARK_MODE.get())) {
                String n = v + "_" + item.spell().id;
                hold(item, null);
                snap(20, n + "_idle");
                press(false);
                snaps(n + "_cast", 3);
                release(false);
                then(30, player -> {});
            }
        }
        then(1, player -> {
            PlaygroundSelfTest.leftHanded = false;
            PlaygroundSelfTest.backCamera = false;
            PlaygroundSelfTest.frontCamera = false;
        });
    }

    private static void camera(View view) {
        then(4, player -> {
            PlaygroundSelfTest.backCamera = view.back();
            PlaygroundSelfTest.frontCamera = view.front();
        });
    }

    private static void hold(SpellItem item, ItemStack other) {
        then(6, player -> {
            player.teleportTo(player.serverLevel(), 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
            player.getInventory().setItem(0, new ItemStack(item));
            player.getInventory().selected = 0;
            player.setItemInHand(InteractionHand.OFF_HAND, other == null ? ItemStack.EMPTY : other.copy());
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
            player.getCooldowns().removeCooldown(item);
            look(player, new Vec3(0.5, Playground.STAND_Y + 1.6, -5));
        });
    }

    private static void press(boolean secondary) {
        then(4, player -> ActionServer.onInput(new ArsenalInputPayload(secondary, true), player));
    }

    private static void release(boolean secondary) {
        then(1, player -> ActionServer.onInput(new ArsenalInputPayload(secondary, false), player));
    }

    private static void snap(int after, String name) {
        then(after, player -> PlaygroundSelfTest.snap = name);
    }

    /** One picture after another, each so many ticks after the one before. */
    private static void snaps(String name, int... after) {
        for (int i = 0; i < after.length; i++) snap(after[i], name + "_" + (i + 1));
    }
}
