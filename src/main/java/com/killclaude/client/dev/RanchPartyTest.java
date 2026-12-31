package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.playground.menu.PressPayload;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Builder;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.Sheet;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Perk;
import com.killclaude.ranch.food.Plate;
import com.killclaude.ranch.life.Hands;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Meadows;
import com.killclaude.ranch.life.Shares;
import com.killclaude.ranch.life.Toy;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.world.Playground;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Two real games on one ranch (docs/dev/PLAYGROUND.md): {@code runPlaygroundHost} and {@code runPlaygroundGuest} with {@code KC_PARTY=ranch}, for what
 * docs/RANCH.md §7 promises. Both see everybody's pets, eight up for each. The guest can pat one of the host's but not take it, takes one of their
 * own and kicks the ball, which rolls for the host too. The meadow, the kitchen and the sewing room stand as the host built them, while what the
 * guest buys, grows, sews and cooks is their own. Food cooked by the host is had by the guest, asked for first if something waits there, and paid
 * for once. The guest leaves, their pets go and the host's have all sixteen places, and comes back to it all as it was. Then they go on a run
 * together, each with their own meal and boosts. The two tell each other how far they are in chat. Each logs {@code [ranchparty] PASS} or what
 * went wrong.
 */
public final class RanchPartyTest {
    private RanchPartyTest() {}

    static final boolean ON = "ranch".equals(System.getenv("KC_PARTY"));
    private static final String ROLE = System.getProperty("killclaude.dev.playgroundParty", "");
    private static final String ADDRESS = "localhost:" + System.getProperty("killclaude.dev.lobbyPort", "25593");
    private static final int TIMEOUT = 20 * 600, STALLED = 20 * 150, SETTLE = 30;
    private static final String SAYS = "kcrp:";

    private static int ticks, step, moved, settled, patted;
    private static boolean done;
    private static Vec3 ball = Vec3.ZERO;
    private static UUID guest;
    /** What either game has said in chat, without the {@link #SAYS}. */
    private static final Set<String> HEARD = new HashSet<>();
    private static int hostScraps;
    /** Pets there were to see before the guest left, those that nap too. */
    private static int both;
    /** Buttons of the playground still to press. */
    private static final Deque<String> BUTTONS = new ArrayDeque<>();
    /** Ticks until the next one may be. */
    private static int pressing;
    /** Ticks on the title screen, after having left. */
    private static int away;

    public static void init() {
        if (!ON || ROLE.isEmpty()) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent event) -> {
            String said = event.getMessage().getString();
            int at = said.indexOf(SAYS);
            if (at >= 0) HEARD.add(said.substring(at + SAYS.length()).strip());
        });
    }

    private static void tick(Minecraft mc) {
        if (done) return;
        mc.options.pauseOnLostFocus = false;
        // The first steps wait for the other game to start.
        if (++ticks > TIMEOUT || step > 1 && ticks - moved > (ROLE.equals("host") ? STALLED : STALLED - 20 * 30)) finish(mc, "FAIL: stuck at step " + step + ", screen " + mc.screen + ", " + (mc.level == null ? "no world" : "sees " + counts(mc) + ", " + built(mc)) + ", heard " + HEARD);
        else if (mc.getOverlay() == null && mc.screen instanceof AccessibilityOnboardingScreen) mc.screen.onClose();
        else if (ROLE.equals("guest") && step > 0 && step != 20 && mc.screen instanceof DisconnectedScreen) finish(mc, "FAIL: thrown out at step " + step);
        else if (pressing > 0) pressing--;
        else if (!BUTTONS.isEmpty()) {
            // One at a time: from away it goes back to the playground first, and only the last one asked for is kept.
            PacketDistributor.sendToServer(new PressPayload(BUTTONS.poll()));
            pressing = 100;
        } else if (ROLE.equals("host")) host(mc);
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
                check(mc, with(mc, mc.player.getUUID()).isEmpty(), "the guest took one of the host's along");
                say(mc, "host:patted");
            });
            case 4 -> when(mc, "sees the guest take one of their own", () -> !with(mc, guest).isEmpty() && Meadows.all().stream().allMatch(meadow -> meadow.pet(new Shares.Who(guest, with(mc, guest))) == null), () -> say(mc, "host:took"));
            case 5 -> when(mc, "sees the ball the guest kicked roll", () -> toy(mc).distanceTo(ball) > 0.5, () -> {
                shot(mc, "ball");
                say(mc, "host:ball");
            });
            // ---- Whose levels
            case 6 -> {
                // The last one leaves them at the ranch.
                press("ranch/sewing_3");
                press("ranch/all_built");
                press("ranch/kitchen3");
                next("builds everything");
            }
            case 7 -> when(mc, "sees all of it stand", () -> allStand(mc) && looks(mc) != 0, () -> say(mc, "host:built " + looks(mc)));
            case 8 -> when(mc, "hears that the guest has levels of their own, and finds their own as they were", () -> HEARD.contains("guest:levels"), () -> {
                ServerPlayer me = server(mc, mc.player.getUUID()), them = server(mc, guest);
                Built mine = Profiles.get(me, Built.PART), theirs = Profiles.get(them, Built.PART);
                check(mc, mine.level(Building.TRAMPOLINE) == 3 && mine.level(Building.KITCHEN) == 3 && mine.level(Building.SEWING_ROOM) == 3, "the host's levels: " + mine);
                check(mc, theirs.level(Building.TRAMPOLINE) == 1 && theirs.level(Building.SPARRING_STAGE) == 0 && theirs.level(Building.KITCHEN) == 1 && theirs.level(Building.SEWING_ROOM) == 1, "the guest's levels: " + theirs);
                check(mc, mine.timber() != theirs.timber(), "one pile of timber: " + mine + theirs);
                Sheet host = Boosts.atRanch(me), other = Boosts.atRanch(them);
                check(mc, host.recharge() > other.recharge() && other.recharge() > 0 && host.punch() > 0 && other.punch() == 0, "boosts: " + host + other);
                check(mc, allStand(mc), "the meadow no longer shows the host's");
                shot(mc, "levels");
                press("ranch/grown");
            });
            // ---- The garden
            case 9 -> when(mc, "has a grown garden", () -> MyProfile.get(Pantry.PART).ripe(Ingredient.CARROT) == 6, () -> say(mc, "host:garden"));
            case 10 -> when(mc, "still has their own crops after the guest picked theirs", () -> HEARD.contains("guest:picked"), () -> {
                Pantry mine = Profiles.get(server(mc, mc.player.getUUID()), Pantry.PART), theirs = Profiles.get(server(mc, guest), Pantry.PART);
                check(mc, mine.ripe(Ingredient.CARROT) == 6 && MyProfile.get(Pantry.PART).ripe(Ingredient.CARROT) == 6, "the host's carrots are gone: " + mine);
                check(mc, theirs.ripe(Ingredient.CARROT) == 0 && theirs.count(Ingredient.CARROT) == 1, "the guest's: " + theirs);
                shot(mc, "garden");
                hostScraps = Profiles.get(server(mc, mc.player.getUUID()), Gear.PART).scraps(GearSet.GARDENER);
                say(mc, "host:gardenok");
            });
            // ---- Clothes and cloth
            case 11 -> when(mc, "has no part in what the guest sewed", () -> HEARD.contains("guest:sewn"), () -> {
                Gear mine = Profiles.get(server(mc, mc.player.getUUID()), Gear.PART), theirs = Profiles.get(server(mc, guest), Gear.PART);
                check(mc, theirs.tier(Clothes.FLOWER_CROWN) == ClothesTier.PLAIN, "the guest has no crown: " + theirs);
                check(mc, mine.tier(Clothes.FLOWER_CROWN) == null && mine.scraps(GearSet.GARDENER) == hostScraps, "the host got a crown, or paid for one: " + mine);
                press("ranch/kitchen3");
            });
            // ---- Food for a friend
            case 12 -> when(mc, "stands at the stove with a full pantry", () -> Kitchen.at(mc.player) && MyProfile.get(Pantry.PART).count(Ingredient.WHEAT) == 20, () -> {
                cook(Dish.LOAF, Optional.of(guest));
                say(mc, "host:gave");
            });
            case 13 -> when(mc, "gave a loaf", () -> HEARD.contains("guest:got"), () -> {
                pantries(mc, "a loaf given", 18, 20, Dish.LOAF, 0);
                cook(Dish.TURNOVER, Optional.of(guest));
            });
            case 14 -> when(mc, "offers a turnover, which costs nothing yet", () -> Kitchen.offers(server(mc, guest)).size() == 1, () -> {
                pantries(mc, "an offer", 18, 20, Dish.LOAF, 0);
                say(mc, "host:offered");
            });
            case 15 -> when(mc, "paid for the turnover once", () -> HEARD.contains("guest:took"), () -> {
                // The loaf is in the guest's pantry again as what it was made of.
                pantries(mc, "taken", 17, 19, Dish.TURNOVER, 2);
                cook(Dish.LOAF, Optional.empty());
            });
            case 16 -> when(mc, "has cooked for themselves", () -> meal(Dish.LOAF), () -> {
                both = pets(mc).size();
                say(mc, "host:fed");
            });
            // ---- Leaving, and coming back
            case 17 -> when(mc, "has all sixteen places after the guest has left", () -> mc.level.players().size() == 1 && up(mc, true) == 16 && up(mc, false) == 0 && pets(mc).stream().allMatch(pet -> pet.of(mc.player)), () -> {
                Meadow meadow = Meadows.all().getFirst();
                check(mc, meadow.pets().stream().noneMatch(pet -> guest.equals(pet.whose())), "a pet of the guest's was left behind");
                check(mc, allStand(mc), "the meadow no longer shows the host's");
                shot(mc, "alone");
            });
            case 18 -> when(mc, "sees the guest come back", () -> mc.getSingleplayerServer().getPlayerList().getPlayerCount() == 2 && server(mc, guest) != null && Profiles.ready(server(mc, guest)), () -> say(mc, "host:back " + looks(mc)));
            case 19 -> when(mc, "shares the places again", () -> HEARD.contains("guest:again") && shared(mc) && pets(mc).size() == both, () -> {
                // ---- A run together
                var server = mc.getSingleplayerServer();
                UUID own = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer me = server.getPlayerList().getPlayer(own), them = server.getPlayerList().getPlayer(guest);
                    check(mc, Kitchen.give(me, them, Plate.of(Dish.TURNOVER, List.of())) == Kitchen.Gave.SERVED, "no turnover for the run");
                    check(mc, RunManager.start(server, List.of(me, them), null, 1234L, null) == null, "no run");
                });
            });
            case 20 -> when(mc, "is in a run where each has their own meal and boosts", () -> {
                Run run = RunManager.current();
                return run != null && run.party().size() == 2 && run.party().stream().noneMatch(player -> Boosts.of(player).equals(Sheet.NONE));
            }, () -> {
                ServerPlayer me = server(mc, mc.player.getUUID()), them = server(mc, guest);
                Sheet host = Boosts.of(me), other = Boosts.of(them);
                check(mc, host.has(Perk.HEART.id()) && !host.has(Perk.HUNGER.id()) && host.recharge() > 0 && host.punch() > 0, "the host's: " + host);
                check(mc, other.has(Perk.HUNGER.id()) && !other.has(Perk.HEART.id()) && other.recharge() == 0 && other.punch() == 0, "the guest's: " + other);
                for (ServerPlayer one : List.of(me, them)) check(mc, Profiles.get(one, Pantry.PART).meal().isEmpty(), "the meal is still on the table");
                KillClaude.LOGGER.info("[ranchparty] in the run: host {} health {}, guest {} health {}", host, me.getMaxHealth(), other, them.getMaxHealth());
                check(mc, me.getMaxHealth() > them.getMaxHealth(), "no extra heart");
                say(mc, "host:run");
            });
            case 21 -> when(mc, "ends the run", () -> HEARD.contains("guest:ran"), () -> mc.getSingleplayerServer().execute(RunManager::quit));
            case 22 -> when(mc, "has used the meals up", () -> !RunManager.busy() && mc.getSingleplayerServer().getPlayerList().getPlayerCount() == 2, () -> {
                for (UUID id : List.of(mc.player.getUUID(), guest)) check(mc, Profiles.get(id, Pantry.PART).meal().isEmpty(), "a meal came back");
                say(mc, "host:done");
            });
            case 23 -> when(mc, "is alone again", () -> mc.getSingleplayerServer().getPlayerList().getPlayerCount() == 1, () -> finish(mc, "PASS"));
            default -> {}
        }
    }

    /** What both pantries hold after food went from the host to the guest. @param meal what waits for the guest */
    private static void pantries(Minecraft mc, String when, int hostWheat, int hostApples, Dish meal, int guestWheat) {
        Pantry mine = Profiles.get(server(mc, mc.player.getUUID()), Pantry.PART), theirs = Profiles.get(server(mc, guest), Pantry.PART);
        check(mc, mine.count(Ingredient.WHEAT) == hostWheat && mine.count(Ingredient.APPLE) == hostApples && mine.meal().isEmpty(), when + ", the host: " + mine);
        check(mc, theirs.meal().filter(plate -> plate.isA() == meal).isPresent() && theirs.count(Ingredient.WHEAT) == guestWheat && theirs.count(Ingredient.APPLE) == 0, when + ", the guest: " + theirs);
    }

    private static ServerPlayer server(Minecraft mc, UUID player) {
        return mc.getSingleplayerServer().getPlayerList().getPlayer(player);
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
                    connect(mc);
                }
            }
            case 1 -> when(mc, "goes to the ranch", () -> inPlayground(mc) && mc.level.players().size() == 2, () -> press("ranch/many"));
            case 2 -> when(mc, "sees eight of each up", () -> shared(mc), () -> shot(mc, "both"));
            // Again until the host has seen it: a pet may have walked off while the game stalled.
            // Without sneaking: it would be taken along if it were theirs.
            case 3 -> clicking(mc, "clicked one of the host's", false, "host:patted");
            case 4 -> next("on to their own");
            case 5 -> clicking(mc, "clicked one of their own", true, "host:took");
            case 6 -> {
                if (HEARD.contains("host:ball")) next("kicked the ball");
                else if (settled++ % 100 == 0) {
                    Vec3 at = toy(mc);
                    mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f".formatted(at.x + 0.3, at.y, at.z + 0.3));
                }
            }
            // ---- Whose levels
            case 7 -> when(mc, "hears that the host has built", () -> heard("host:built") != null, () -> {
                for (String key : List.of("kitchen1", "sewing_1", "rich", "bosses", "none_built")) press("ranch/" + key);
            });
            case 8 -> when(mc, "has own levels, and sees the host's stand", () -> {
                Built mine = MyProfile.get(Built.PART);
                return mine.level(Building.TRAMPOLINE) == 0 && mine.level(Building.KITCHEN) == 1 && mine.level(Building.SEWING_ROOM) == 1 && mine.timber() >= 60
                        && Ranch.at(mc.player) && allStand(mc) && Integer.toString(looks(mc)).equals(heard("host:built"));
            }, () -> PacketDistributor.sendToServer(new Builder.Buy(Building.TRAMPOLINE.id(), 1)));
            case 9 -> when(mc, "bought a trampoline, and the meadow still shows the host's", () -> MyProfile.get(Built.PART).level(Building.TRAMPOLINE) == 1 && allStand(mc), () -> {
                shot(mc, "levels");
                say(mc, "guest:levels");
            });
            // ---- The garden
            case 10 -> when(mc, "hears that the host's garden is grown", () -> HEARD.contains("host:garden"), () -> {
                press("ranch/garden_new");
                // Back to the ranch.
                press("ranch/none_built");
            });
            case 11 -> {
                Pantry mine = MyProfile.get(Pantry.PART);
                if (mine.ripe(Ingredient.CARROT) == 1 && mine.count(Ingredient.CARROT) == 0 && Ranch.at(mc.player)) {
                    Vec3 bed = HubLayout.LAND.world(RanchGarden.bed(Ingredient.CARROT).getCenter());
                    if (settled % 40 == 0) mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f 0 30".formatted(bed.x, bed.y + 1, bed.z - 1.5));
                    else if (settled % 40 == 20 && Garden.near(mc.player, Ingredient.CARROT)) PacketDistributor.sendToServer(new Garden.Pick(Ingredient.CARROT));
                    settled++;
                } else if (mine.ripe(Ingredient.CARROT) == 0 && mine.count(Ingredient.CARROT) == 1) next("picked their own carrot");
            }
            case 12 -> {
                if (++settled > 40) {
                    shot(mc, "garden");
                    next("looked at the beds");
                    say(mc, "guest:picked");
                }
            }
            // ---- Clothes and cloth
            case 13 -> when(mc, "hears that the host's garden is as it was", () -> HEARD.contains("host:gardenok"), () ->
                    PacketDistributor.sendToServer(new Sewing.Do(Sewing.Action.SEW, "", Clothes.FLOWER_CROWN.id(), ClothesTier.PLAIN.id(), "")));
            case 14 -> when(mc, "sewed a crown", () -> MyProfile.get(Gear.PART).tier(Clothes.FLOWER_CROWN) == ClothesTier.PLAIN, () -> say(mc, "guest:sewn"));
            // ---- Food from a friend
            case 15 -> when(mc, "has the host's loaf", () -> HEARD.contains("host:gave") && meal(Dish.LOAF), () -> {
                Vec3 stove = HubLayout.LAND.world(Vec3.atBottomCenterOf(RanchKitchen.STOVE.getFirst()).add(0, 0, 2));
                mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f 180 10".formatted(stove.x, stove.y, stove.z));
            });
            case 16 -> when(mc, "stands at the stove", () -> Kitchen.at(mc.player), () -> say(mc, "guest:got"));
            case 17 -> when(mc, "is offered a turnover", () -> HEARD.contains("host:offered") && meal(Dish.LOAF), () -> {
                // Twice, as a click that comes twice does.
                for (int i = 0; i < 2; i++) PacketDistributor.sendToServer(new Kitchen.Do(Kitchen.Action.TAKE, Dish.TURNOVER.id(), List.of(), Optional.of(other(mc))));
            });
            case 18 -> when(mc, "took it, and has the loaf's wheat", () -> meal(Dish.TURNOVER) && MyProfile.get(Pantry.PART).count(Ingredient.WHEAT) == 2, () -> say(mc, "guest:took"));
            // ---- Leaving, and coming back
            case 19 -> when(mc, "leaves", () -> HEARD.contains("host:fed"), () -> {
                both = pets(mc).size();
                mc.level.disconnect();
                mc.disconnect();
                mc.setScreen(new TitleScreen());
            });
            case 20 -> {
                if (mc.player != null && away > 20 * 12) next("joined again");
                else if (++away > 20 * 12 && away % 100 == 0 && !(mc.screen instanceof ConnectScreen)) connect(mc);
            }
            case 21 -> when(mc, "is back, with their own profile and the host's ranch", () -> heard("host:back") != null && mc.player != null && mc.getConnection().getOnlinePlayers().size() == 2, () -> {
                KillClaude.LOGGER.info("[ranchparty] guest lands in {}", mc.level.dimension().location());
                // The playground keeps nothing: what they have now is what their own file holds.
                Built mine = MyProfile.get(Built.PART);
                check(mc, mine.level(Building.TRAMPOLINE) == 0 && MyProfile.get(Pantry.PART).meal().isEmpty(), "the playground's copy came back: " + mine);
                press("ranch/many");
            });
            case 22 -> when(mc, "sees eight of each up again, the host's ranch and nothing twice", () -> shared(mc) && pets(mc).size() == both && Ranch.at(mc.player) && allStand(mc)
                    && Integer.toString(looks(mc)).equals(heard("host:back")), () -> {
                shot(mc, "back");
                say(mc, "guest:again");
            });
            // ---- A run together
            case 23 -> when(mc, "is in the run", () -> HEARD.contains("host:run") && mc.player != null, () -> {
                KillClaude.LOGGER.info("[ranchparty] guest in the run: health {} of {}", mc.player.getHealth(), mc.player.getMaxHealth());
                shot(mc, "run");
                say(mc, "guest:ran");
            });
            case 24 -> when(mc, "hears that it is over", () -> HEARD.contains("host:done"), () -> finish(mc, "PASS"));
            default -> {}
        }
    }

    private static void connect(Minecraft mc) {
        ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(ADDRESS), new ServerData("Kill Claude", ADDRESS, ServerData.Type.OTHER), false, null);
    }

    private static UUID other(Minecraft mc) {
        return mc.level.players().stream().map(Entity::getUUID).filter(id -> !id.equals(mc.player.getUUID())).findFirst().orElseThrow();
    }

    private static boolean meal(Dish dish) {
        return MyProfile.get(Pantry.PART).meal().filter(plate -> plate.isA() == dish).isPresent();
    }

    /** Goes to one of them and clicks it with the empty hand, as the use key does, until the host says it has seen it. */
    private static void clicking(Minecraft mc, String what, boolean mine, String until) {
        if (HEARD.contains(until)) {
            next(what);
            return;
        }
        HomePet pet = pets(mc).stream().filter(one -> one.of(mc.player) == mine && one.seen() == HomePet.Seen.UP).min(Comparator.comparingDouble(one -> one.distanceToSqr(mc.player))).orElse(null);
        if (pet == null) return;
        // Far enough apart that two clicks are never a double pat, which picks it up.
        if (settled++ % 100 == 0) mc.player.connection.sendCommand("tp @s %.2f %.2f %.2f".formatted(pet.getX(), pet.getY() + 0.1, pet.getZ() + 1.4));
        else if (settled % 100 == 10 && pet.distanceTo(mc.player) < 3) mc.gameMode.interact(mc.player, pet, InteractionHand.MAIN_HAND);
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

    /** Every building stands here as the host has it: all of it at its best. */
    private static boolean allStand(Minecraft mc) {
        if (mc.level == null) return false;
        for (Building one : Building.values()) if (RanchLook.level(mc.level, one) != Building.TOP) return false;
        return true;
    }

    /** The blocks of everything that is built, as this game sees them. 0 while some of it isn't loaded here. */
    private static int looks(Minecraft mc) {
        BlockPos origin = BlockPos.containing(HubLayout.LAND.world(Vec3.ZERO));
        int hash = 1;
        for (Building one : Building.values()) {
            RanchSites.Spot spot = RanchSites.of(one);
            for (BlockPos at : BlockPos.betweenClosed(spot.box().minX(), spot.box().minY(), spot.box().minZ(), spot.box().maxX(), spot.box().maxY(), spot.box().maxZ())) {
                if (!spot.has(at.getX(), at.getY(), at.getZ())) continue;
                BlockPos there = at.offset(origin);
                if (!mc.level.hasChunkAt(there)) return 0;
                hash = 31 * hash + BuiltInRegistries.BLOCK.getId(mc.level.getBlockState(there).getBlock());
            }
        }
        return hash;
    }

    private static String built(Minecraft mc) {
        StringBuilder all = new StringBuilder(mc.level.dimension().location() + " looks " + looks(mc));
        for (Building one : Building.values()) all.append(", ").append(one.id()).append(' ').append(RanchLook.level(mc.level, one)).append(" of own ").append(MyProfile.get(Built.PART).level(one));
        return all.toString();
    }

    private static void say(Minecraft mc, String what) {
        mc.player.connection.sendChat(SAYS + what);
    }

    /** What was said after that word, or null if it wasn't. */
    private static String heard(String word) {
        return HEARD.stream().filter(one -> one.startsWith(word + " ")).map(one -> one.substring(word.length() + 1)).findFirst().orElse(null);
    }

    private static void cook(Dish dish, Optional<UUID> who) {
        PacketDistributor.sendToServer(new Kitchen.Do(Kitchen.Action.COOK, dish.id(), List.of(), who));
    }

    private static void check(Minecraft mc, boolean so, String otherwise) {
        if (!so) finish(mc, "FAIL: " + otherwise);
    }

    private static boolean inPlayground(Minecraft mc) {
        return mc.player != null && mc.level != null && Playground.isPlayground(mc.level);
    }

    private static void press(String key) {
        BUTTONS.add(key);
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
        moved = ticks;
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
