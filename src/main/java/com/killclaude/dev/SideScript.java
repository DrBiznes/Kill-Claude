package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.viewNow;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.camera.SideRangeStation;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.lab.TargetRange;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The view from the side (docs/CAMERA.md §3b) on the playground's SIDE VIEW strip: the pointer is put on each of seven targets, to
 * both sides, up and overhead, and a gun and a wand must hit the one it is on. Then a shot at nothing, a swing to each side, the Hookshot, a lever, the keys, a pause, the
 * inventory, and out of the view and in again. The pointer is put where the script wants it; no mouse is moved. For
 * {@link PlaygroundSelfTest}.
 */
final class SideScript {
    private SideScript() {}

    private static SideRangeStation range() {
        return (SideRangeStation) PlaygroundBuilder.layout().boards().stream().map(b -> b.station()).filter(s -> s instanceof SideRangeStation).findFirst().orElseThrow();
    }

    private static LivingEntity at(ServerPlayer player, Vec3 spot) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5, 3, 1.5), TargetRange::isTarget).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.position().distanceToSqr(spot))).orElse(null);
    }

    private static void sees(String view, String when) {
        then(2, player -> check("view: " + when, viewNow.equals(view), viewNow));
    }

    static void side(Map<String, PlacedButton> buttons) {
        then(40, player -> player.setGameMode(GameType.ADVENTURE));
        press(buttons, "player/clear_inv", 5);
        press(buttons, "side_range/go", 50);
        then(5, player -> closeUp = true);
        sees("side", "on the strip");
        then(1, player -> check("the pointer is there at once", PlaygroundSelfTest.pointerNow != null, String.valueOf(PlaygroundSelfTest.pointerNow)));

        // Floating Point's ball flies straight. The Spark Wand turns towards whoever is nearest, which says nothing about aim.
        for (String weapon : new String[] {"token_stream", "wand"}) {
            press(buttons, "side_range/targets", 20);
            then(20, player -> {
                player.getInventory().setItem(0, weapon.equals("wand") ? new ItemStack(SpellModule.FLOATING_POINT.get()) : GunBuilds.create(weapon));
                player.getInventory().selected = 0;
                player.connection.send(new ClientboundSetCarriedItemPacket(0));
            });
            then(40, ArtificeBridge::reloadForTest);
            // One into the air first: a gun just taken in hand may not fire at the first press.
            then(20, player -> {
                Vec3 eye = player.getEyePosition();
                PlaygroundSelfTest.aimAt = () -> eye.add(3, 6, 0);
            });
            then(6, player -> walk = "1f");
            then(14, player -> walk = "");
            int count = range().spots().size();
            for (int i = 0; i < count; i++) {
                int n = i;
                then(10, player -> {
                    LivingEntity target = at(player, range().spots().get(n));
                    PlaygroundSelfTest.aimAt = target == null ? null : () -> target.getBoundingBox().getCenter();
                });
                then(8, player -> {
                    LivingEntity target = at(player, range().spots().get(n));
                    Vec3 look = PlaygroundSelfTest.lookNow, to = target == null || look == null ? null : target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize();
                    double off = to == null ? 180 : Math.toDegrees(Math.acos(Math.min(1, look.dot(to))));
                    check(weapon + ": the look is on target " + n, off < 4, String.format(Locale.ROOT, "%.1f degrees off, body yaw %.0f", off, player.getYRot()));
                });
                then(4, player -> walk = "1f");
                then(weapon.equals("wand") ? 22 : 10, player -> walk = "");
            }
            then(25, player -> {
                List<Vec3> spots = range().spots();
                int hit = 0;
                StringBuilder missed = new StringBuilder();
                for (int i = 0; i < spots.size(); i++) {
                    LivingEntity target = at(player, spots.get(i));
                    if (target != null && target.hasCustomName()) hit++;
                    else missed.append(' ').append(i);
                }
                check(weapon + " hits every target the pointer was on", hit == spots.size(), hit + " of " + spots.size() + (missed.isEmpty() ? "" : ", not" + missed));
            });
        }

        // At nothing: the shot flies along the picture, not into the wall behind the pointer.
        then(10, player -> {
            Vec3 eye = player.getEyePosition();
            PlaygroundSelfTest.aimAt = () -> eye.add(-6, 3, 1.4);
        });
        then(10, player -> {
            Vec3 look = PlaygroundSelfTest.lookNow;
            check("at nothing, the look stays in the picture's plane", look != null && Math.abs(look.z) < 0.03 && look.x < -0.5 && look.y > 0.2, String.valueOf(look));
        });
        then(4, player -> walk = "1f");
        then(10, player -> walk = "");

        // A swing at somebody beside you, to the left of the picture and then to the right.
        press(buttons, "side_range/targets", 20);
        then(5, player -> {
            player.getInventory().setItem(0, new ItemStack(com.killclaude.combat.melee.MeleeModule.POINTER.get()));
            player.getInventory().selected = 0;
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
        });
        for (int n : new int[] {0, 3}) {
            then(20, player -> {
                Vec3 spot = range().spots().get(n);
                player.teleportTo(player.serverLevel(), spot.x + (n == 0 ? 2 : -2), spot.y, spot.z, player.getYRot(), 0);
                LivingEntity target = at(player, spot);
                PlaygroundSelfTest.aimAt = target == null ? null : () -> target.getBoundingBox().getCenter();
            });
            then(12, player -> walk = "1f");
            then(6, player -> walk = "");
            then(20, player -> {
                LivingEntity target = at(player, range().spots().get(n));
                check("a swing hits target " + n + " beside you", target != null && target.hasCustomName(), "");
            });
        }

        // The Hookshot, the pointer a little beside an anchor: it holds there and pulls up.
        press(buttons, "side_range/go", 20);
        double[] stood = new double[1];
        then(5, player -> {
            player.getInventory().setItem(0, new ItemStack(com.killclaude.items.ItemModule.HOOKSHOT.get()));
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
            Vec3 anchor = Vec3.atCenterOf(range().anchor());
            PlaygroundSelfTest.aimAt = () -> anchor.add(0.7, -0.4, 0);
            stood[0] = player.getY();
        });
        then(25, player -> PlaygroundSelfTest.holdUse = true);
        then(30, player -> {
            check("the Hookshot goes to the anchor by the pointer", player.getY() > stood[0] + 4, "up " + (player.getY() - stood[0]) + ", " + player.position() + " for " + range().anchor());
            PlaygroundSelfTest.holdUse = false;
        });
        then(40, player -> player.getInventory().clearContent());

        // The lever in the wall: looked at for real, and a click moves it.
        BlockPos[] lever = new BlockPos[1];
        then(10, player -> {
            lever[0] = range().lever();
            player.teleportTo(player.serverLevel(), lever[0].getX() + 2.5, player.getY(), player.getZ(), player.getYRot(), 0);
            PlaygroundSelfTest.aimAt = () -> Vec3.atCenterOf(lever[0]);
        });
        then(12, player -> check("the pointer on a lever is a look at the lever", lever[0].equals(PlaygroundSelfTest.crosshair), PlaygroundSelfTest.crosshair + " for " + lever[0]));
        then(4, player -> walk = "k");
        then(10, player -> walk = "");
        then(2, player -> check("and a click pulls it", player.serverLevel().getBlockState(lever[0]).getValue(LeverBlock.POWERED), ""));

        // The keys go by the picture: right is right, whichever way the body is turned.
        double[] was = new double[2];
        for (boolean facingLeft : new boolean[] {true, false}) {
            then(10, player -> {
                Vec3 eye = player.getEyePosition();
                PlaygroundSelfTest.aimAt = () -> eye.add(facingLeft ? 5 : -5, 0.5, 0);
                was[0] = player.getX();
                was[1] = player.getZ();
            });
            then(6, player -> walk = "d");
            then(12, player -> walk = "");
            // The camera looks south there, so the picture's right is west.
            then(2, player -> check("D walks to the picture's right, facing " + (facingLeft ? "left" : "right"), player.getX() < was[0] - 0.8 && Math.abs(player.getZ() - was[1]) < 0.3,
                    (player.getX() - was[0]) + " along, " + (player.getZ() - was[1]) + " across"));
            then(6, player -> walk = "a");
            then(12, player -> walk = "");
        }
        then(4, player -> walk = "j");
        then(14, player -> walk = "");

        // A pause and the inventory: the view and the pointer are as they were afterwards.
        Vec3[] before = new Vec3[1];
        then(10, player -> {
            Vec3 eye = player.getEyePosition();
            PlaygroundSelfTest.aimAt = () -> eye.add(-4, 4, 0);
        });
        then(10, player -> {
            before[0] = PlaygroundSelfTest.pointerNow;
            PlaygroundSelfTest.aimAt = null;
            PlaygroundSelfTest.openInventory = 6;
        });
        then(70, player -> {});
        sees("side", "after a pause");
        then(1, player -> check("the pointer is where it was after a pause", before[0] != null && PlaygroundSelfTest.pointerNow != null && before[0].distanceTo(PlaygroundSelfTest.pointerNow) < 0.5,
                before[0] + " then " + PlaygroundSelfTest.pointerNow));
        then(5, player -> PlaygroundSelfTest.openInventory = 1);
        then(25, player -> PlaygroundSelfTest.openInventory = 0);
        then(10, player -> {});
        sees("side", "after the inventory");
        then(1, player -> check("and after the inventory", before[0] != null && PlaygroundSelfTest.pointerNow != null && before[0].distanceTo(PlaygroundSelfTest.pointerNow) < 0.5,
                before[0] + " then " + PlaygroundSelfTest.pointerNow));

        // The mouse itself, as far as a robot has one: a move to the right moves the pointer right, and the player turns with it.
        then(5, player -> PlaygroundSelfTest.mouseMove = new double[] {300, -40});
        then(10, player -> check("a move of the mouse moves the pointer", before[0] != null && PlaygroundSelfTest.pointerNow != null && PlaygroundSelfTest.pointerNow.x < before[0].x - 2,
                before[0] + " then " + PlaygroundSelfTest.pointerNow));

        // Out of the place and in again.
        press(buttons, "side_range/out", 30);
        then(2, player -> check("out of the strip the view is their own", !viewNow.equals("side") && PlaygroundSelfTest.pointerNow == null, viewNow));
        press(buttons, "side_range/go", 40);
        sees("side", "and back on it");
        then(20, player -> closeUp = false);
    }
}
