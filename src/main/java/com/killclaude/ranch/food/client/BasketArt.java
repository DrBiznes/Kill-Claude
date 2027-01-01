package com.killclaude.ranch.food.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The harvest basket by the front door, in the player's own game: what their pantry has is in it, and it hops when there is more. */
final class BasketArt {
    private BasketArt() {}

    private static final double SEEN = 48, HOPS = 16;
    private static final RanchModel BASKET = new RanchModel("harvest_basket").blend(2);
    /** What there was of each at the last look from near. */
    private static final int[] WAS = new int[Ingredient.values().length];
    private static boolean looked;

    static void init() {
        NeoForge.EVENT_BUS.addListener(BasketArt::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> looked = false);
    }

    /** The model's bone for it. */
    private static String bone(Ingredient what) {
        return switch (what) {
            case WHEAT -> "wheat";
            case CARROT -> "carrots";
            case APPLE -> "apples";
            case FISH -> "fish";
            case DYE_FLOWER -> "flowers";
            // What the wild gives has no place in the basket.
            default -> "";
        };
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || HubLayout.of(game.level) != HubLayout.LAND) return;
        Vec3 floor = HubLayout.LAND.world(RanchKitchen.BASKET);
        double far = floor.distanceTo(event.getCamera().getPosition());
        if (far > SEEN || !event.getFrustum().isVisible(new AABB(floor, floor).inflate(0.5, 0, 0.5).expandTowards(0, 1, 0))) return;
        Pantry pantry = MyProfile.get(Pantry.PART);
        // It is picked far from here, so the hop waits until somebody sees it.
        if (far < HOPS) {
            boolean more = false;
            for (Ingredient one : Ingredient.values()) {
                more |= looked && pantry.count(one) > WAS[one.ordinal()];
                WAS[one.ordinal()] = pantry.count(one);
            }
            looked = true;
            if (more) BASKET.play("gain");
        }
        BASKET.hide(name -> {
            for (Ingredient one : Ingredient.values()) if (name.equals(bone(one))) return pantry.count(one) == 0;
            return false;
        }).draw(event, floor, 180, floor.add(0, 0.5, 0));
    }
}
