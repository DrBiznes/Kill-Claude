package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.playground.menu.PressPayload;
import com.killclaude.ranch.life.Hands;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Meadows;
import com.killclaude.ranch.life.Shares;
import com.killclaude.ranch.life.Toy;
import com.killclaude.subagent.Herd;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Two real games on one ranch (docs/dev/PLAYGROUND.md): {@code runPlaygroundHost} and {@code runPlaygroundGuest} with {@code KC_PARTY=ranch}. Both see
 * everybody's pets, eight up for each. The guest can pat one of the host's but not take it, takes one of their own, kicks the ball, which rolls
 * for the host too, and leaves: then their pets are gone and the host's have all sixteen places. Each logs {@code [ranchparty] PASS} or what went wrong.
 */
public final class RanchPartyTest {
    private RanchPartyTest() {}

    static final boolean ON = "ranch".equals(System.getenv("KC_PARTY"));
    private static final String ROLE = System.getProperty("killclaude.dev.playgroundParty", "");
    private static final String ADDRESS = "localhost:" + System.getProperty("killclaude.dev.lobbyPort", "25593");
    private static final int TIMEOUT = 20 * 240, SETTLE = 30;

    private static int ticks, step, settled, patted;
    private static boolean done;
    private static Vec3 ball = Vec3.ZERO;
    private static UUID guest;

    public static void init() {
        if (ON && !ROLE.isEmpty()) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (done) return;
        mc.options.pauseOnLostFocus = false;
        if (++ticks > TIMEOUT) finish(mc, "FAIL: stuck at step " + step + ", screen " + mc.screen + ", " + (mc.level == null ? "no world" : "sees " + counts(mc)));
        else if (mc.getOverlay() == null && mc.screen instanceof AccessibilityOnboardingScreen) mc.screen.onClose();
        else if (ROLE.equals("host")) host(mc);
        else guest(mc);
    }

    // ---- The host -------------------------------------------------------------------------------

    private static void host(Minecraft mc) {
        switch (step) {
            case 0 -> when(mc, "asks for friends", () -> inPlayground(mc), () -> {
                mc.setScreen(new PauseScreen(true));
                for (var widget : List.copyOf(mc.screen.children())) {
                    if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals("killclaude.lobby.invite.open")) button.onPress();
                }
                if (!mc.getSingleplayerServer().isPublished()) finish(mc, "FAIL: the playground isn't open to friends");
                mc.setScreen(null);
            });
            case 1 -> when(mc, "goes to the ranch", () -> inPlayground(mc) && mc.level.players().size() == 2, () -> {
                patted = Hands.petted;
                press("ranch/many");
            });
            case 2 -> when(mc, "sees eight of each up", () -> shared(mc), () -> {
                guest = mc.level.players().stream().map(Entity::getUUID).filter(id -> !id.equals(mc.player.getUUID())).findFirst().orElseThrow();
                ball = toy(mc);
                shot(mc, "both");
            });
            case 3 -> when(mc, "sees the guest pat one of theirs, and nobody taken", () -> Hands.petted > patted, () -> {
                if (!with(mc, mc.player.getUUID()).isEmpty()) finish(mc, "FAIL: the guest took one of the host's along");
            });
            case 4 -> when(mc, "sees the guest take one of their own", () -> !with(mc, guest).isEmpty() && Meadows.all().stream().allMatch(meadow -> meadow.pet(new Shares.Who(guest, with(mc, guest))) == null), () -> {});
            case 5 -> when(mc, "sees the ball the guest kicked roll", () -> toy(mc).distanceTo(ball) > 0.5, () -> shot(mc, "ball"));
            case 6 -> when(mc, "has all sixteen places after the guest has left", () -> mc.level.players().size() == 1 && up(mc, true) == 16 && up(mc, false) == 0 && pets(mc).stream().allMatch(pet -> pet.of(mc.player)), () -> {
                Meadow meadow = Meadows.all().getFirst();
                if (meadow.pets().stream().anyMatch(pet -> guest.equals(pet.whose()))) finish(mc, "FAIL: a pet of the guest's was left behind");
                shot(mc, "alone");
                finish(mc, "PASS");
            });
            default -> {}
        }
    }

    /** Whom that player has along, as the server says. */
    private static String with(Minecraft mc, UUID player) {
        var there = mc.getSingleplayerServer().getPlayerList().getPlayer(player);
        return there == null ? "" : Profiles.get(there, Herd.PART).with();
    }

    // ---- The guest ------------------------------------------------------------------------------

    private static void guest(Minecraft mc) {
        switch (step) {
            case 0 -> {
                if (mc.player != null) next("joined");
                else if (mc.getOverlay() == null && ticks % 100 == 0 && (mc.screen instanceof TitleScreen || mc.screen instanceof DisconnectedScreen)) {
                    ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(ADDRESS), new ServerData("Kill Claude", ADDRESS, ServerData.Type.OTHER), false, null);
                }
            }
            case 1 -> when(mc, "goes to the ranch", () -> inPlayground(mc) && mc.level.players().size() == 2, () -> press("ranch/many"));
            case 2 -> when(mc, "sees eight of each up", () -> shared(mc), () -> shot(mc, "both"));
            // Without sneaking: it would be taken along if it were theirs.
            case 3 -> clicking(mc, "clicked one of the host's", false);
            case 4 -> {
                if (++settled > 60) next("lets the host look");
            }
            case 5 -> clicking(mc, "clicked one of their own", true);
            case 6 -> {
                if (settled++ == 0) {
                    Vec3 at = toy(mc);
                    mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f".formatted(at.x + 0.3, at.y, at.z + 0.3));
                } else if (settled > 100) next("kicked the ball");
            }
            case 7 -> {
                if (++settled > 60) finish(mc, "PASS");
            }
            default -> {}
        }
    }

    /** Goes to one of them and clicks it with the empty hand, as the use key does. */
    private static void clicking(Minecraft mc, String what, boolean mine) {
        HomePet pet = pets(mc).stream().filter(one -> one.of(mc.player) == mine && one.seen() == HomePet.Seen.UP).min(Comparator.comparingDouble(one -> one.distanceToSqr(mc.player))).orElse(null);
        if (pet == null) return;
        if (settled++ % 20 == 0) mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f".formatted(pet.getX(), pet.getY() + 0.1, pet.getZ() + 1.4));
        else if (settled % 20 == 8 && pet.distanceTo(mc.player) < 3) {
            mc.gameMode.interact(mc.player, pet, InteractionHand.MAIN_HAND);
            next(what);
        }
    }

    // ---- Both -----------------------------------------------------------------------------------

    private static List<HomePet> pets(Minecraft mc) {
        List<HomePet> all = new ArrayList<>();
        if (mc.level != null) for (Entity one : mc.level.entitiesForRendering()) if (one instanceof HomePet pet) all.add(pet);
        return all;
    }

    private static int up(Minecraft mc, boolean mine) {
        return (int) pets(mc).stream().filter(pet -> pet.of(mc.player) == mine && pet.seen() != HomePet.Seen.NAP).count();
    }

    private static boolean shared(Minecraft mc) {
        return mc.level != null && mc.level.players().size() == 2 && up(mc, true) == 8 && up(mc, false) == 8;
    }

    private static String counts(Minecraft mc) {
        return pets(mc).size() + " pets, up: " + up(mc, true) + " of their own, " + up(mc, false) + " of others";
    }

    private static Vec3 toy(Minecraft mc) {
        for (Entity one : mc.level.entitiesForRendering()) if (one instanceof Toy toy && toy.kind() == Toy.Kind.BALL) return toy.position();
        return Vec3.ZERO;
    }

    private static boolean inPlayground(Minecraft mc) {
        return mc.player != null && mc.level != null && Playground.isPlayground(mc.level);
    }

    private static void press(String key) {
        PacketDistributor.sendToServer(new PressPayload(key));
    }

    /** Once it has been so for a while. */
    private static void when(Minecraft mc, String what, BooleanSupplier so, Runnable then) {
        settled = so.getAsBoolean() ? settled + 1 : 0;
        if (settled < SETTLE) return;
        next(what + " (" + counts(mc) + ")");
        then.run();
    }

    private static void next(String what) {
        KillClaude.LOGGER.info("[ranchparty] ok {}: {}", ROLE, what);
        settled = 0;
        step++;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "ranch_" + ROLE + "_" + name + ".png", mc.getMainRenderTarget(), message -> {});
    }

    private static void finish(Minecraft mc, String result) {
        if (done) return;
        done = true;
        KillClaude.LOGGER.info("[ranchparty] {} {}", ROLE, result);
        mc.stop();
    }
}
