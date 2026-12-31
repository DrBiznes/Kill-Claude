package com.killclaude.ranch.food.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Plate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.subagent.Ranch;
import java.util.List;
import java.util.Objects;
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
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The player's own waiting meal and their pet's treat on the long table, in their own game only, and what floats over them and over the
 * stove.
 */
final class TableArt {
    private TableArt() {}

    /** How far off the dishes are still drawn, and from where one reads about them. */
    private static final double SEEN = 24, READ = 4, AIM = 0.6;
    private static final RawAnimation SERVE = RawAnimation.begin().thenPlay("serve").thenLoop("idle");

    private static final Prop[] DISHES = {new Prop("ranch_dishes", false), new Prop("ranch_dishes", false)};
    /** What was seen on each plate last: nothing before the first look, so that what waits already is not served again. */
    private static final Plate[] WAS = new Plate[2];
    private static boolean looked;

    static void init() {
        NeoForge.EVENT_BUS.addListener(TableArt::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> looked = false);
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
        dish(event, false, meal);
        dish(event, true, treat);
        looked = true;
        aimed(event, player, meal, treat);
        stove(event);
    }

    private static void dish(RenderLevelStageEvent event, boolean forPet, @Nullable Plate plate) {
        int i = forPet ? 1 : 0;
        Prop prop = DISHES[i];
        if (!Objects.equals(plate, WAS[i])) {
            prop.plays(looked ? SERVE : Prop.IDLE).restart();
            WAS[i] = plate;
        }
        if (plate == null) return;
        String food = plate.isA().id(), under = forPet ? "tin" : "plate";
        List<String> left = Stream.of(Dish.values()).map(Dish::id).filter(id -> !id.equals(food)).toList();
        prop.shows(bone -> !left.contains(bone) && (!bone.equals("plate") && !bone.equals("tin") || bone.equals(under)) && (!forPet || !bone.equals("steam")))
                .draw(event, place(forPet), place(forPet).add(0, 0.5, 0));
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
        // Between the two fires, out from under the hood.
        Vec3 over = HubLayout.LAND.world(Vec3.atBottomCenterOf(RanchKitchen.STOVE.getFirst())).add(-0.5, 2.15, 0.6);
        Component cook = Component.empty().append(KeyCaps.of(game.options.keyUse)).append(" ").append(Component.translatable("killclaude.ranch.kitchen.open"));
        Holo.panel(event, over, Holo.Panel.of(Component.translatable("killclaude.ranch.building.kitchen")).row(cook));
    }
}
