package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Perk;
import com.killclaude.ranch.food.Plate;
import com.killclaude.ranch.food.client.KitchenScreen;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The ranch's kitchen with a real client, for {@link PlaygroundSelfTest}: a click on the stove, the screen in all its states, and dishes cooked with its own button. */
final class KitchenScript {
    private KitchenScript() {}

    static void kitchen(Map<String, PlacedButton> buttons) {
        go(buttons, "ranch/kitchen1");
        // By a real click, with whatever is in the hand.
        for (int i = 0; i < 5; i++) then(1, p -> PlaygroundSelfTest.look(p, stove()));
        then(1, p -> PlaygroundSelfTest.holdUse = true);
        // Long enough for a client that draws two pictures a second.
        then(15, p -> PlaygroundSelfTest.holdUse = false);
        then(60, p -> check("a click on the stove opens the kitchen", Minecraft.getInstance().screen instanceof KitchenScreen, Minecraft.getInstance().screen + ", at " + p.position() + " with the crosshair on " + PlaygroundSelfTest.crosshair));
        shown(Dish.LOAF, List.of());
        cook();
        then(40, p -> check("a loaf is cooked with the screen's button", waits(p, false, Dish.LOAF) && pantry(p).count(Ingredient.WHEAT) == 18, pantry(p) + ""));
        shown(Dish.FISH_BITES, List.of());
        cook();
        shown(Dish.TURNOVER, List.of());
        cook();
        then(40, p -> check("another in its place, and nothing is lost", waits(p, false, Dish.TURNOVER) && waits(p, true, Dish.FISH_BITES) && pantry(p).count(Ingredient.WHEAT) == 19, pantry(p) + ""));
        shown(Dish.FEAST, List.of(Perk.HEART, Perk.TOKENS));
        cook();
        then(40, p -> check("no feast in the first kitchen", waits(p, false, Dish.TURNOVER), pantry(p) + ""));
        close();
        go(buttons, "ranch/kitchen3");
        then(5, Kitchen::open);
        then(60, p -> {});
        shown(Dish.FEAST, List.of(Perk.HOTFIX));
        shown(Dish.FEAST, List.of(Perk.HOTFIX, Perk.TOKENS));
        cook();
        then(40, p -> check("the feast, with both picks", pantry(p).meal().map(Plate::perks).orElse(List.of()).equals(List.of(Perk.HOTFIX, Perk.TOKENS)), pantry(p) + ""));
        // What it looks like when somebody offers something, and with nothing at all.
        then(5, p -> KcNetwork.sendToPlayer(p, new Kitchen.Table(false, List.of(new Kitchen.Offer(UUID.randomUUID(), "Longname_Sixteen", Plate.of(Dish.STEW, List.of()))))));
        shown(Dish.STEW, List.of());
        then(5, p -> {
            KcNetwork.sendToPlayer(p, new Kitchen.Table(false, List.of()));
            Profiles.change(p, Pantry.PART, old -> Pantry.NONE);
        });
        shown(Dish.LOAF, List.of());
        close();
        then(40, Playground::enter);
    }

    private static void go(Map<String, PlacedButton> buttons, String button) {
        then(5, Playground::enter);
        BlockPos front = buttons.get(button).buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, button, 440);
        // The hub is still being made when the robot is the first to go there.
        then(500, p -> p.setGameMode(GameType.ADVENTURE));
        then(20, p -> check("in the kitchen", Kitchen.at(p), p.position() + ""));
    }

    private static Vec3 stove() {
        return Vec3.atCenterOf(HubLayout.LAND.world(RanchKitchen.STOVE.getFirst()));
    }

    private static void onScreen(Consumer<KitchenScreen> what) {
        then(2, p -> Minecraft.getInstance().execute(() -> {
            if (Minecraft.getInstance().screen instanceof KitchenScreen screen) what.accept(screen);
        }));
    }

    /** That dish, long enough for a picture. */
    private static void shown(Dish dish, List<Perk> with) {
        onScreen(screen -> screen.show(dish, with));
        then(40, p -> {});
    }

    private static void cook() {
        onScreen(KitchenScreen::cook);
        then(60, p -> {});
    }

    private static void close() {
        then(5, p -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)));
    }

    private static Pantry pantry(ServerPlayer p) {
        return Profiles.get(p, Pantry.PART);
    }

    private static boolean waits(ServerPlayer p, boolean forPet, Dish dish) {
        return pantry(p).waiting(forPet).filter(plate -> plate.isA() == dish).isPresent();
    }
}
