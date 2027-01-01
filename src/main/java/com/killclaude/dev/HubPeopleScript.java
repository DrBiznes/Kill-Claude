package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPeople;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Plot;
import com.killclaude.world.hub.people.Known;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.Post;
import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.hub.people.ResidentEntity;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The campfire and the post office in both versions of the new hub, for {@link PlaygroundSelfTest}. The address is a made-up one. */
final class HubPeopleScript {
    private HubPeopleScript() {}

    static void people(Map<String, PlacedButton> buttons) {
        for (boolean after : new boolean[] {false, true}) {
            String version = after ? "after" : "before";
            then(0, player -> player.setGameMode(GameType.ADVENTURE));
            // A button's command waits until its chunk runs, so stand in front of it as a person does.
            BlockPos front = buttons.get("people/fire_" + version).buttonPos();
            PlaygroundSelfTest.view(60, front.getX() + 0.5, com.killclaude.world.Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "people/fire_" + version, 20);
            arrive(120);
            then(80, player -> look(player, spot(player, "campfire")));
            then(5, player -> {
                for (Resident who : Resident.ALL) if (who.label().startsWith("fire_")) check(find(player, who.id()) != null, who.id() + " is at the fire, " + version);
            });
            // They talk by themselves: three pictures of a scene.
            for (int i = 0; i < 3; i++) then(75, player -> look(player, spot(player, "campfire")));
            then(5, player -> check(player.serverLevel().getEntities(People.RESIDENT.get(), ResidentEntity::speaking).size() <= 1, "one at a time, " + version));
            for (String id : new String[] {"sonnet5", "sonnet45", "haiku45"}) portrait(id);

            then(0, player -> stand(player, HubLayout.LAND.world(HubPeople.SPOTS.get("post_office").at())));
            then(90, player -> look(player, Vec3.atCenterOf(HubLayout.LAND.world(HubPeople.LETTERS))));
            then(5, player -> check(find(player, Resident.POSTMASTER) != null, "the postmaster is in, " + version));
            then(40, player -> look(player, Vec3.atCenterOf(HubLayout.LAND.world(HubPeople.HEADS.get(1)))));
            then(30, player -> click(player, HubPeople.BELL));
            then(5, player -> says(player, "invite"));
            then(5, player -> check(!letter(player), "the bell alone gives no letter"));
            then(30, player -> click(player, HubPeople.LETTERS));
            then(5, player -> says(player, "writing"));
            then(60, player -> check(letter(player), "an envelope is a letter in the bag"));
            then(5, player -> says(player, "ready"));
            then(30, player -> look(player, find(player, Resident.POSTMASTER).getEyePosition()));
            then(20, player -> Post.onUse.run());
            then(5, player -> says(player, "copied"));
            then(5, player -> check(!letter(player), "the letter is gone once the address is copied"));
            portrait("greeter");
            portrait("scorekeeper");
            for (String id : new String[] {"baker", "gardener", "librarian", "stargazer"}) {
                if (Resident.ALL.stream().anyMatch(r -> r.id().equals(id) && r.home(after))) portrait(id);
                else then(0, player -> check(find(player, id) == null, id + " isn't home, " + version));
            }
            then(20, player -> com.killclaude.world.Playground.enter(player));
        }
    }

    /** The Old Town and the small finds, each of them from in front. They are the same in both versions, so one is enough. */
    /** Old Man Mythos and those who look after what you keep, in both versions. */
    static void indoors(Map<String, PlacedButton> buttons) {
        for (String version : new String[] {"before", "after"}) {
            then(0, player -> player.setGameMode(GameType.ADVENTURE));
            BlockPos front = buttons.get("people/fire_" + version).buttonPos();
            PlaygroundSelfTest.view(60, front.getX() + 0.5, com.killclaude.world.Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "people/fire_" + version, 20);
            arrive(120);
            for (String id : new String[] {"mythos", "greeter", "scorekeeper", "baker", "gardener", "rancher", "tinkerer", "curator", "storekeeper", "lighthouse_keeper"}) portrait(id);
            // Everybody introduces themselves once, and a freed Keeper is the next thing they talk about.
            if (version.equals("before")) then(0, player -> check(Profiles.get(player, Known.PART).people().contains("curator"), "the curator has introduced himself"));
            if (version.equals("before")) {
                then(0, player -> Worlds.beaten(player.getUUID(), "terraces"));
                then(70, player -> talk(player, "lighthouse_keeper"));
                then(5, player -> check(key(player, "lighthouse_keeper").contains(".freed."), "news of the freed Keeper: " + key(player, "lighthouse_keeper")));
                then(0, player -> Profiles.change(player, Worlds.PART, old -> Worlds.NONE));
            } else {
                then(0, player -> stand(player, HubLayout.LAND.world(Levels.get(HubLayout.LAND.id(true)).join().labels.get("curator").add(-3.5, 0, 0.5))));
                then(80, player -> look(player, HubLayout.LAND.world(Levels.get(HubLayout.LAND.id(true)).join().labels.get("curator").add(-1.5, 0.3, -1.5))));
                then(5, player -> check(player.serverLevel().getEntitiesOfClass(Chicken.class, player.getBoundingBox().inflate(16)).size() == 1, "the curator has met one chicken"));
            }
            // What their houses show about them: from where, and what.
            view("lighthouse", -5, 1, 1, -3, 1.5, -2);
            view("post_office", 2.5, 1, 1, 8, 2.5, -2);
            view("workshop", 0, 1, 1, -3, 3, -1);
            view("claude_house", 15, 1, 13, 12, 0.5, 10);
            then(60, player -> { stand(player, HubLayout.LAND.world(new Vec3(3.5, 115, 103.5))); look(player, HubLayout.LAND.world(new Vec3(10, 116, 108))); });
            then(60, player -> look(player, HubLayout.LAND.world(new Vec3(10, 116, 108))));
            then(20, player -> com.killclaude.world.Playground.enter(player));
        }
    }

    /** @param x,y,z from the plot's middle on the ground: where to stand, then where to look */
    private static void view(String plot, double x, double y, double z, double ax, double ay, double az) {
        Plot p = Homestead.plot(plot);
        Vec3 middle = new Vec3(p.x() + 0.5, p.y(), p.z() + 0.5);
        then(50, player -> stand(player, HubLayout.LAND.world(middle.add(x, y, z))));
        then(50, player -> look(player, HubLayout.LAND.world(middle.add(ax, ay, az))));
    }

    private static void talk(ServerPlayer player, String id) {
        find(player, id).interact(player, InteractionHand.MAIN_HAND);
    }

    private static String key(ServerPlayer player, String id) {
        return find(player, id).says().getContents() instanceof TranslatableContents line ? line.getKey() : "";
    }

    static void oldTown(Map<String, PlacedButton> buttons) {
        then(0, player -> player.setGameMode(GameType.ADVENTURE));
        BlockPos front = buttons.get("people/fire_after").buttonPos();
        PlaygroundSelfTest.view(60, front.getX() + 0.5, com.killclaude.world.Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "people/fire_after", 20);
        arrive(120);
        for (String id : new String[] {"archivist", "claude_2", "opus_3", "sonnet_35", "opus_35", "sonnet_37", "haiku", "opus_4", "claudius", "bridge", "lost", "fisher"}) portrait(id);
        then(40, player -> check(find(player, Resident.UNSEEN) == null || find(player, Resident.UNSEEN).isInvisible(), "nobody sees Opus 3.5"));
    }

    /** The land is worked out and put down first, which takes a slow machine a while: looks again every second, this many times at most. */
    private static void arrive(int tries) {
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> again(player, tries)));
    }

    private static void again(ServerPlayer player, int tries) {
        if (find(player, "sonnet45") != null) return;
        if (tries == 0) check(false, "nobody came to the campfire");
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> again(p, tries - 1)));
    }

    private static void check(boolean ok, String what) {
        PlaygroundSelfTest.check("people", ok, what);
    }

    private static Vec3 spot(ServerPlayer player, String plot) {
        ResidentEntity one = find(player, "sonnet45"), other = find(player, "sonnet5");
        return one == null || other == null ? player.getEyePosition().add(1, 0, 0) : one.position().add(other.position()).scale(0.5).add(-1, 1, 0);
    }

    /** From in front, asked something, with the bubble up. */
    private static void portrait(String id) {
        then(60, player -> {
            Vec3 label = Levels.get(HubLayout.LAND.id(false)).join().labels.get(Resident.ALL.stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow().label());
            float yaw = Resident.ALL.stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow().yaw();
            Vec3 at = HubLayout.LAND.world(label), front = at.add(Vec3.directionFromRotation(0, yaw).scale(switch (id) {
                case "fisher" -> -2.6; // before him is only water
                case "lighthouse_keeper" -> 1.7; // and there the tower's wall
                default -> 2.6;
            }));
            stand(player, front);
            look(player, at.add(0, 1.4, 0));
        });
        then(70, player -> {
            ResidentEntity who = find(player, id);
            check(who != null, id + " is there");
            if (who == null) return;
            // The keeper opens his log instead, unless you sneak to chat.
            player.setShiftKeyDown(id.equals("lighthouse_keeper"));
            who.interact(player, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            look(player, who.position().add(0, 1.4, 0));
            // Whoever has a desk may open it in place of talking: the scorekeeper does once he has met you.
            boolean desk = !who.talking() && com.killclaude.world.hub.people.People.DESKS.containsKey(id);
            check(who.talking() || desk, desk ? id + " opens a desk" : id + " says \"" + who.says().getString() + "\"");
        });
    }

    private static void stand(ServerPlayer player, Vec3 at) {
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), player.getYRot(), 0);
    }

    private static ResidentEntity find(ServerPlayer player, String id) {
        return player.serverLevel().getEntities(People.RESIDENT.get(), r -> r.role().equals(id)).stream().findFirst().orElse(null);
    }

    private static boolean letter(ServerPlayer player) {
        return player.getInventory().hasAnyMatching(s -> s.is(Post.LETTER.get()));
    }

    private static void says(ServerPlayer player, String event) {
        ResidentEntity who = find(player, Resident.POSTMASTER);
        String key = who != null && who.says().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : "nothing";
        check(key.contains("." + event + "."), "the postmaster's " + event + ": " + key);
    }

    private static void click(ServerPlayer player, BlockPos local) {
        BlockPos at = HubLayout.LAND.world(local);
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.EAST, at, false));
    }
}
