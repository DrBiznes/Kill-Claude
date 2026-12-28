package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPeople;
import com.killclaude.rooms.level.Levels;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.Post;
import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.hub.people.ResidentEntity;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
            then(5, player -> check(player.serverLevel().getEntities(People.RESIDENT.get(), ResidentEntity::talking).size() <= 1, "one at a time, " + version));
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
            for (String id : new String[] {"mythos", "tinkerer", "curator", "storekeeper", "lighthouse_keeper"}) portrait(id);
            then(20, player -> com.killclaude.world.Playground.enter(player));
        }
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
            who.interact(player, InteractionHand.MAIN_HAND);
            look(player, who.position().add(0, 1.4, 0));
            check(who.talking(), id + " says \"" + who.says().getString() + "\"");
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
