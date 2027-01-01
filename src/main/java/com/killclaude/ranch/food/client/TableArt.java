package com.killclaude.ranch.food.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Plate;
import com.killclaude.ranch.food.RunNote;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.subagent.Ranch;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The player's own waiting meal and their pet's treat on the long table, in their own game only, and what floats over them and over the
 * stove.
 */
final class TableArt {
    private TableArt() {}

    /** How far off the dishes are still drawn, and from where one reads about them. */
    private static final double SEEN = 24, READ = 4, AIM = 0.6;

    private static final RanchModel[] DISHES = {new RanchModel("ranch_dishes").blend(2), new RanchModel("ranch_dishes").blend(2)};
    /** What was seen on each plate last: nothing before the first look, so that what waits already is not served again. */
    private static final Plate[] WAS = new Plate[2];
    private static boolean looked;
    /** The last run the pantry knew of at the last look: a dish that is gone with a new one was eaten in it. */
    private static @Nullable UUID run;
    /** The empty dish that stays where one was eaten. */
    private static final Plate[] EATEN = new Plate[2];

    static void init() {
        NeoForge.EVENT_BUS.addListener(TableArt::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            looked = false;
            EATEN[0] = EATEN[1] = null;
        });
    }

    private static @Nullable LocalPlayer near() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Ranch.at(player) && player.position().distanceTo(HubLayout.LAND.world(RanchKitchen.MEAL)) < SEEN ? player : null;
    }

    private static @Nullable Plate waiting(boolean forPet) {
        return MyProfile.get(Pantry.PART).waiting(forPet).filter(plate -> plate.isA() != null).orElse(null);
    }

    private static Vec3 place(boolean forPet) {
        return HubLayout.LAND.world(forPet ? RanchKitchen.TREAT : RanchKitchen.MEAL);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        LocalPlayer player = near();
        if (player == null) return;
        Plate meal = waiting(false), treat = waiting(true);
        List<RunNote> runs = MyProfile.get(Pantry.PART).runs();
        RunNote last = runs.isEmpty() ? null : runs.getLast();
        RunNote news = looked && last != null && !last.run().equals(run) ? last : null;
        dish(event, false, meal, news == null ? null : news.meal().orElse(null));
        dish(event, true, treat, news == null ? null : news.treat().orElse(null));
        run = last == null ? null : last.run();
        looked = true;
        aimed(event, player, meal, treat);
        stove(event);
    }

    /** @param eaten what a run that began since the last look was served */
    private static void dish(RenderLevelStageEvent event, boolean forPet, @Nullable Plate plate, @Nullable Plate eaten) {
        int i = forPet ? 1 : 0;
        RanchModel dish = DISHES[i];
        if (!Objects.equals(plate, WAS[i])) {
            EATEN[i] = plate == null && WAS[i] != null && WAS[i].equals(eaten) ? eaten : null;
            if (EATEN[i] != null) dish.play("eaten");
            else if (looked) dish.play("serve");
            else dish.restart();
            WAS[i] = plate;
        }
        if (plate == null) plate = EATEN[i];
        if (plate == null) return;
        String food = shown(plate.isA()).id(), under = forPet ? "tin" : "plate";
        List<String> left = Stream.of(Dish.values()).map(Dish::id).filter(id -> !id.equals(food)).toList();
        dish.hide(bone -> left.contains(bone) || (bone.equals("plate") || bone.equals("tin")) && !bone.equals(under) || forPet && bone.equals("steam"))
                .draw(event, place(forPet), 180, place(forPet).add(0, 0.5, 0));
    }

    /** The signature dishes have no model of their own yet, and are served as the home dish nearest to them. */
    private static Dish shown(Dish dish) {
        return switch (dish) {
            case HONEY_CAKE -> Dish.CAKE;
            case COCONUT_ICE -> Dish.APPLE_SLICES;
            case PEAR_JAM, MULBERRY_TART -> Dish.TURNOVER;
            case HOT_COCOA -> Dish.STEW;
            default -> dish;
        };
    }

    /** What the dish under the crosshair is and gives: one panel at a time, so that two never cover each other. */
    private static void aimed(RenderLevelStageEvent event, LocalPlayer player, @Nullable Plate meal, @Nullable Plate treat) {
        Vec3 eye = player.getEyePosition(), look = player.getViewVector(1);
        Plate best = null;
        Vec3 over = null;
        double least = AIM;
        for (boolean forPet : new boolean[] {false, true}) {
            Plate plate = forPet ? treat : meal;
            Vec3 at = place(forPet).add(0, 0.2, 0), to = at.subtract(eye);
            if (plate == null || to.length() > READ) continue;
            double off = to.subtract(look.scale(Math.max(0, to.dot(look)))).length();
            if (off >= least) continue;
            least = off;
            best = plate;
            over = at.add(0, 0.45, 0);
        }
        if (best != null) Holo.panel(event, over, Holo.Panel.of(best.title()).row(best.gives()));
    }

    private static void stove(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (!(game.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !Kitchen.stoveAt(game.level, hit.getBlockPos())) return;
        // Low before the oven: above the hobs it would cover the pot's lid and the hood.
        Vec3 over = HubLayout.LAND.world(RanchKitchen.STOVE_FLOOR).add(0, 0.3, 0.75);
        Component cook = Component.empty().append(KeyCaps.of(game.options.keyUse)).append(" ").append(Component.translatable("killclaude.ranch.kitchen.open"));
        Holo.panel(event, over, Holo.Panel.of(Component.translatable("killclaude.ranch.building.kitchen")).row(cook));
    }
}
