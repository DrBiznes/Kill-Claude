package com.killclaude.ranch.food.client;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchKitchen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animation.RawAnimation;

/** The stove of the kitchen as the host's level has it, with the pot on it, for everybody, and what the two do when somebody cooks. */
final class KitchenArt {
    private KitchenArt() {}

    private static final double SEEN = 64;
    /** Ticks after somebody cooked: the stove's puffs and the pot's stirring end, and then the lid's jump. */
    private static final int COOKED = 48, DONE = COOKED + 12;
    private static final RawAnimation COOK = RawAnimation.begin().thenPlay("cook"), STIR = RawAnimation.begin().thenLoop("stir"), LID = RawAnimation.begin().thenPlay("done");

    private static final Prop STOVE = new Prop("ranch_stove", true), POT = new Prop("ranch_pot", true);
    private static long cookedAt = -DONE;

    static void init() {
        NeoForge.EVENT_BUS.addListener(KitchenArt::render);
        Kitchen.onCooking = () -> {
            Minecraft game = Minecraft.getInstance();
            if (game.level == null) return;
            cookedAt = game.level.getGameTime();
            STOVE.restart();
            POT.restart();
        };
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || HubLayout.of(game.level) != HubLayout.LAND) return;
        Vec3 floor = HubLayout.LAND.world(RanchKitchen.STOVE_FLOOR);
        if (floor.distanceTo(event.getCamera().getPosition()) > SEEN || !event.getFrustum().isVisible(new AABB(floor, floor).inflate(1.5, 0, 1.5).expandTowards(0, 3, 0))) return;
        int level = RanchLook.level(game.level, Building.KITCHEN);
        long since = game.level.getGameTime() - cookedAt;
        boolean busy = since >= 0 && since < COOKED;
        // The stove's blocks have no light of their own to give: that of the room before it.
        Vec3 before = floor.add(0, 0.5, 1);
        STOVE.shows(bone -> !bone.startsWith("level_") || bone.equals("level_" + level)).plays(busy ? COOK : Prop.IDLE).draw(event, floor, before);
        POT.plays(busy ? STIR : since >= 0 && since < DONE ? LID : Prop.IDLE).draw(event, HubLayout.LAND.world(RanchKitchen.potAt(level)), before);
    }
}
