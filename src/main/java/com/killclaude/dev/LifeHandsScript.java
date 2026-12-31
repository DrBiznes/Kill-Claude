package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.SwingSeatEntity;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Meadows;
import com.killclaude.ranch.life.Swing;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.RanchStation;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What a person does with the pets at home, with the client's own buttons and a gun in hand (docs/dev/PLAYGROUND.md). Each from the eyes and from behind. */
final class LifeHandsScript {
    private LifeHandsScript() {}

    private static HomePet pet;
    private static double top;
    private static ItemStack before = ItemStack.EMPTY;

    static void hands(Map<String, PlacedButton> buttons) {
        then(40, p -> RanchStation.go(p, 20, true, there -> {}));
        // The hub is still being made when the robot is the first to go there.
        RunScripts.until("the ranch", 1600, p -> meadow(p) != null);
        then(60, p -> {
            p.server.overworld().setDayTime(6000);
            p.setGameMode(GameType.ADVENTURE);
            p.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
            PlaygroundSelfTest.closeUp = true;
        });
        fetch();
        toss();
        seesaw();
        swing();
        tower();
        then(60, p -> {
            PlaygroundSelfTest.closeUp = false;
            behind(false);
            Playground.enter(p);
        });
        then(5, p -> check("the ranch is closed", Meadows.all().isEmpty(), Meadows.all().size() + " are open"));
    }

    // ---- Fetch -------------------------------------------------------------------------------------------

    private static void fetch() {
        says("fetch");
        then(5, p -> {
            meadow(p).stopAll();
            Vec3 ball = meadow(p).ball.at();
            to(p, meadow(p).local(ball).add(-2, -0.36, 0), -90, 20);
            before = p.getMainHandItem().copy();
        });
        click(p -> meadow(p).ball.at());
        then(5, p -> check("a click with a gun in hand picks the ball up", meadow(p).ball.holder() == p, "holds: " + meadow(p).ball.holder()));
        then(15, p -> to(p, HubRanch.MIDDLE.add(-3, 0, 3), -110, -8));
        then(15, p -> behind(true));
        then(15, p -> behind(false));
        for (int i = 0; i < 3; i++) {
            int n = i;
            if (i > 0) {
                click(p -> meadow(p).ball.at());
                then(10, p -> check("picked up again", meadow(p).ball.holder() == p, "holds: " + meadow(p).ball.holder()));
            }
            then(8, p -> to(p, HubRanch.MIDDLE.add(-3, 0, 3), -110 + n * 40, -8 - n * 6));
            press();
            then(5, p -> check("another throws it", meadow(p).ball.holder() != p, "holds: " + meadow(p).ball.holder()));
            then(0, p -> behind(n == 1));
            RunScripts.until("one has it", 400, p -> meadow(p).ball.holder() instanceof HomePet);
            RunScripts.until("it is laid down", 400, p -> {
                PlaygroundSelfTest.look(p, meadow(p).ball.at());
                return meadow(p).ball.holder() == null;
            });
            then(20, p -> {
                double far = meadow(p).ball.at().distanceTo(p.position());
                behind(false);
                check("it lies at their feet", far < 2.6, far + " blocks away");
            });
        }
        then(5, p -> check("the gun wasn't fired", ItemStack.matches(before, p.getMainHandItem()), p.getMainHandItem().getComponents().toString().length() + ""));
    }

    // ---- Toss --------------------------------------------------------------------------------------------

    private static void toss() {
        says("toss");
        then(2, p -> {
            pet = null;
            meadow(p).stopAll();
        });
        for (int i = 0; i < 5; i++) {
            then(4, p -> {
                if (up(p)) return;
                pet = meadow(p).idle(one -> one.of(p)).stream().filter(one -> meadow(p).free(one.position())).min(Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();
                Vec3 at = meadow(p).local(pet.position());
                to(p, new Vec3(at.x - 1.6, HubRanch.MIDDLE.y, at.z), -90, 20);
                PlaygroundSelfTest.holdSneak = true;
            });
            for (int k = 0; k < 2; k++) click(p -> up(p) ? null : pet.position().add(0, 0.4, 0));
        }
        then(10, p -> {
            PlaygroundSelfTest.holdSneak = false;
            check("two pats pick it up", up(p), pet == null ? "none" : "rides on " + pet.getVehicle());
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            then(20, p -> to(p, HubRanch.MIDDLE.add(4, 0, 4), n == 1 ? -90 : 100, n == 2 ? -40 : -8));
            then(20, p -> behind(true));
            then(n == 1 ? 0 : 20, p -> behind(n == 1));
            press();
            then(0, p -> check("a click tosses it", !up(p), "in the air: " + pet.leaping()));
            for (int k = 0; k < 30; k++) then(1, p -> PlaygroundSelfTest.look(p, pet.position()));
            RunScripts.until("it is back and asks", 400, p -> {
                PlaygroundSelfTest.look(p, pet.position().add(0, 0.4, 0));
                return pet.from(p.position()) < 2.3 && pet.loop().equals("cheer");
            });
            then(15, p -> behind(false));
            if (n == 2) continue;
            then(2, p -> PlaygroundSelfTest.holdSneak = true);
            for (int k = 0; k < 2; k++) click(p -> up(p) ? null : pet.position().add(0, 0.4, 0));
            then(5, p -> {
                PlaygroundSelfTest.holdSneak = false;
                check("up again", up(p), "rides on " + pet.getVehicle());
            });
        }
    }

    private static boolean up(ServerPlayer p) {
        return pet != null && pet.isPassenger() && pet.getVehicle().position().distanceTo(p.position()) < 4;
    }

    // ---- The seesaw --------------------------------------------------------------------------------------

    private static void seesaw() {
        says("fling");
        then(10, p -> {
            meadow(p).stopAll();
            behind(false);
            to(p, HubRanch.SEESAW.add(-2, 1.4, 0), -90, 15);
        });
        for (int i = 0; i < 2; i++) {
            int n = i;
            then(0, p -> top = 0);
            RunScripts.until("three jump and they fly", 500, p -> {
                top = Math.max(top, p.getY() - meadow(p).world(HubRanch.SEESAW).y);
                return top > 5;
            });
            for (int k = 0; k < 40; k++) then(1, p -> top = Math.max(top, p.getY() - meadow(p).world(HubRanch.SEESAW).y));
            then(10, p -> {
                check("flung off the seesaw", top > 5 && top < 9.5, top + " blocks up, health " + p.getHealth() + " of " + p.getMaxHealth());
                behind(n == 0);
            });
        }
    }

    // ---- The swing ---------------------------------------------------------------------------------------

    private static void swing() {
        says("swing");
        then(200, p -> {
            behind(false);
            to(p, Swing.SPOT.add(-5, 0, 5), -135, 10);
            check("the swing begins", meadow(p).force("swing"), "");
        });
        then(30, p -> to(p, Swing.SPOT.add(-0.55, 1.3, 0), 0, 10));
        then(60, p -> check("they sit on it", p.getVehicle() instanceof SwingSeatEntity, "on " + p.getVehicle()));
        then(60, p -> behind(true));
        then(10, p -> {
            behind(false);
            Vec3 at = SableBridge.position(meadow(p).level, meadow(p).swing.body());
            KillClaude.LOGGER.info("[selftest] the swing is at {} from its place", at.subtract(meadow(p).world(Swing.SPOT)));
            p.stopRiding();
        });
    }

    // ---- The tower ---------------------------------------------------------------------------------------

    private static void tower() {
        says("crate_tower");
        then(5, p -> {
            meadow(p).stopAll();
            to(p, meadow(p).local(meadow(p).ball.at()).add(-2, -0.36, 0), -90, 20);
        });
        click(p -> meadow(p).ball.at());
        then(2, p -> {
            check("the ball in hand", meadow(p).ball.holder() == p, "holds: " + meadow(p).ball.holder());
            meadow(p).stopAll();
            to(p, HubRanch.MIDDLE.add(2.6, 0, 1), -90, 0);
            check("the tower begins", meadow(p).force("crate_tower"), "");
        });
        RunScripts.until("four on each other", 900, p -> high(p) > 3.4);
        RunScripts.until("one on top", 300, p -> meadow(p).pets().stream().anyMatch(one -> one.getY() > p.getY() + 3.8 && !one.leaping()));
        then(20, p -> PlaygroundSelfTest.look(p, meadow(p).world(HubRanch.MIDDLE.add(8, 2.3, 1))));
        press();
        RunScripts.until("the ball brings it down", 60, p -> high(p) < 3.2);
        then(60, p -> KillClaude.LOGGER.info("[selftest] a tick of the server with six bodies: {} ms, of the ranch {} ms", p.server.getAverageTickTimeNanos() / 1.0e6, meadow(p).cost()));
    }

    /** How high the highest crate is. */
    private static double high(ServerPlayer p) {
        return PhysicsRegistry.bodies(meadow(p).level, "ranch_life/crates").stream().map(id -> SableBridge.position(meadow(p).level, id)).mapToDouble(at -> at == null ? 0 : meadow(p).local(at).y - HubRanch.MIDDLE.y).max().orElse(0);
    }

    // ---- What the robot does ------------------------------------------------------------------------------

    private static void says(String part) {
        then(0, p -> KillClaude.LOGGER.info("[selftest] {} from picture {}", part, PlaygroundSelfTest.pictures));
    }

    private static Meadow meadow(ServerPlayer p) {
        return Meadows.of(p.serverLevel());
    }

    private static void behind(boolean so) {
        PlaygroundSelfTest.backCamera = so;
    }

    private static void to(ServerPlayer p, Vec3 at, float yaw, float pitch) {
        Vec3 to = meadow(p).world(at);
        p.teleportTo(p.serverLevel(), to.x, to.y, to.z, Set.of(), yaw, pitch);
    }

    /** Looks there, presses the client's own right button and lets go. {@code at} gives null for not now. */
    private static void click(Function<ServerPlayer, Vec3> at) {
        for (int i = 0; i < 4; i++) then(1, p -> aim(p, at));
        then(1, p -> PlaygroundSelfTest.holdUse = aim(p, at));
        then(2, p -> PlaygroundSelfTest.holdUse = false);
        then(8, p -> {});
    }

    private static boolean aim(ServerPlayer p, Function<ServerPlayer, Vec3> at) {
        Vec3 there = at.apply(p);
        if (there != null) PlaygroundSelfTest.look(p, there);
        return there != null;
    }

    /** The same button, wherever they look. */
    private static void press() {
        then(2, p -> PlaygroundSelfTest.holdUse = true);
        then(3, p -> PlaygroundSelfTest.holdUse = false);
    }
}
