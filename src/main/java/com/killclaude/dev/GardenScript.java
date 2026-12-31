package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.OddPlaces;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The garden at the ranch with a real client, for {@link PlaygroundSelfTest}: every bed with nothing, one, three and six ripe, then each picked
 * with a real click and a line cast from the dock. Its pictures are {@code garden_*.png}. What the player had in the pantry is put back.
 */
final class GardenScript {
    private GardenScript() {}

    private static final int CX = 103, CZ = 36, G = (int) RanchGarden.bed(Ingredient.WHEAT).minY, F = G + 1;

    /** A place to look from, by the feet, and what at, in level coordinates. */
    private record View(String name, Vec3 feet, Vec3 at, boolean flying) {}

    private static final View[] NEAR = {
            view("field", CX + 18.5, F, CZ + 20.5, CX + 26, F, CZ + 20.5),
            view("orchard", CX - 4.5, F + 1, CZ + 22.8, CX - 5, F + 2.5, CZ + 31),
            view("flowers", CX + 10.5, F, CZ + 24.5, CX + 4, F, CZ + 24.5),
            view("dock", CX + 10.5, F, CZ + 33.6, CX + 10.5, G - 1, CZ + 39)};
    /** From ten blocks and more, to tell ripe from young at a glance. */
    private static final View[] FAR = {
            flight("field_far", CX + 15, F + 5, CZ + 20.5, CX + 26, F, CZ + 20.5),
            flight("orchard_far", CX + 3, F + 6, CZ + 17, CX - 7, F + 2, CZ + 32),
            flight("flowers_far", CX + 15, F + 4, CZ + 24.5, CX + 4, F, CZ + 24.5),
            flight("dock_far", CX + 10.5, F + 7, CZ + 29, CX + 10.5, G, CZ + 39),
            flight("aerial", CX + 4, F + 22, CZ + 12, CX + 6, G, CZ + 32)};

    private static volatile Pantry before;

    private static View view(String name, double x, double y, double z, double ax, double ay, double az) {
        return new View(name, new Vec3(x, y, z), new Vec3(ax, ay, az), false);
    }

    private static View flight(String name, double x, double y, double z, double ax, double ay, double az) {
        return new View(name, new Vec3(x, y, z), new Vec3(ax, ay, az), true);
    }

    static void garden(Map<String, PlacedButton> buttons) {
        then(900, p -> OddPlaces.visit(p, "ranch", true));
        // The hub is still being made when the robot is the first to go there.
        then(20, p -> {
            p.getInventory().selected = 8;
            p.connection.send(new ClientboundSetCarriedItemPacket(8));
            before = Profiles.get(p, Pantry.PART);
            check("at the ranch", HubLayout.of(p.level()) == HubLayout.LAND, p.level().dimension().location().toString());
        });
        for (int n : new int[] {0, 1, 3, 6}) {
            ripen(n);
            for (View view : NEAR) look(view, view.name + "_" + n);
            for (View view : FAR) look(view, view.name + "_" + n);
        }
        // Each bed's hologram from close by.
        ripen(3);
        look(view("", CX + 22.5, F, CZ + 17.5, CX + 25, F + 1, CZ + 17.5), "panel_wheat");
        look(view("", CX + 22.5, F, CZ + 20.5, CX + 24, F, CZ + 23.5), "panel_carrot");
        look(view("", CX + 5.5, F + 1, CZ + 29.5, CX + 1, F + 2.5, CZ + 31), "panel_apple");
        ripen(0);
        look(view("", CX + 9.5, F, CZ + 24.5, CX + 4.5, F + 0.5, CZ + 24.5), "panel_empty");
        ripen(3);
        picks(Ingredient.WHEAT, new Vec3(CX + 24.5, F, CZ + 20.5), new Vec3(CX + 24.5, F + 0.2, CZ + 18.5));
        picks(Ingredient.CARROT, new Vec3(CX + 24.5, F, CZ + 20.5), new Vec3(CX + 24.5, F + 0.1, CZ + 22.5));
        picks(Ingredient.APPLE, new Vec3(CX + 1.5, F + 1, CZ + 28.5), new Vec3(CX - 0.5, F + 2.5, CZ + 28.5));
        picks(Ingredient.DYE_FLOWER, new Vec3(CX + 8.5, F, CZ + 24.5), new Vec3(CX + 6.5, F, CZ + 24.5));
        cast();
        swimsOut();
        // The basket on the porch, filled by what was just picked, and what floats before the stove.
        Vec3 basket = RanchKitchen.BASKET, stove = RanchKitchen.STOVE_FLOOR;
        look(new View("", basket.add(1.2, 0, 1.6), basket.add(0, 0.4, 0), false), "panel_basket");
        look(new View("", stove.add(0.3, 0, 2.2), stove.add(0, 0.9, 0), false), "panel_stove");
        then(0, p -> Minecraft.getInstance().options.hideGui = false);
        then(20, p -> Profiles.change(p, Pantry.PART, x -> before));
        then(20, Playground::enter);
    }

    private static void ripen(int n) {
        then(5, p -> Profiles.change(p, Pantry.PART, x -> Pantry.NONE.ripened(n)));
    }

    private static void stand(Vec3 feet, Vec3 at, boolean flying) {
        then(2, p -> {
            p.setGameMode(flying ? GameType.CREATIVE : GameType.ADVENTURE);
            p.getAbilities().flying = flying;
            p.onUpdateAbilities();
            Vec3 from = HubLayout.LAND.world(feet), d = HubLayout.LAND.world(at).subtract(from.add(0, p.getEyeHeight(), 0));
            p.teleportTo(p.serverLevel(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
    }

    private static void look(View view, String name) {
        stand(view.feet, view.at, view.flying);
        then(0, p -> Minecraft.getInstance().options.hideGui = !name.startsWith("panel"));
        then(30, p -> {});
        shot(name);
    }

    private static void shot(String name) {
        then(3, p -> Minecraft.getInstance().execute(() -> Screenshot.grab(Minecraft.getInstance().gameDirectory, "garden_" + name + ".png",
                Minecraft.getInstance().getMainRenderTarget(), message -> {})));
    }

    /** Presses the client's own right button while looking there, and lets go. */
    private static void click(Function<ServerPlayer, Vec3> at) {
        for (int i = 0; i < 4; i++) then(2, p -> PlaygroundSelfTest.look(p, at.apply(p)));
        then(6, p -> PlaygroundSelfTest.holdUse = true);
        then(2, p -> PlaygroundSelfTest.holdUse = false);
    }

    private static void picks(Ingredient what, Vec3 feet, Vec3 at) {
        then(0, p -> Minecraft.getInstance().options.hideGui = false);
        stand(feet, at, false);
        then(30, p -> {});
        click(p -> HubLayout.LAND.world(at));
        then(20, p -> {});
        then(10, p -> {
            Pantry pantry = Profiles.get(p, Pantry.PART);
            check("a click picks " + what.id(), pantry.ripe(what) == 0 && pantry.count(what) == 3, pantry.ripe(what) + " ripe, " + pantry.count(what) + " in the pantry");
        });
        shot("picked_" + what.id());
    }

    /** Put under the dock, holding forward to one side and then to the other: the planks are over its head and it has to get out from under them. */
    private static void swimsOut() {
        for (int[] way : new int[][] {{1, 30}, {-1, 34}, {1, 34}}) {
            Vec3 under = new Vec3(CX + 10.5, G - 2, CZ + way[1] + 0.5);
            stand(under, under.add(way[0] * 8, 1.62, 0), false);
            // Each step waits after what it does: the key is down for the first wait.
            then(10, p -> {});
            then(70, p -> PlaygroundSelfTest.walk = "wj");
            then(10, p -> PlaygroundSelfTest.walk = "");
            then(5, p -> {
                // From behind the keys go by the camera, which needn't look where the robot was turned: any way out will do.
                BlockPos over = BlockPos.containing(p.getX(), HubLayout.LAND.world(new Vec3(0, G + 0.5, 0)).y, p.getZ());
                Vec3 at = p.position().subtract(HubLayout.LAND.world(Vec3.ZERO));
                check("out from under the dock, " + (way[0] < 0 ? "west" : "east") + " at " + way[1], !p.level().getBlockState(over).is(Blocks.SPRUCE_PLANKS), at.toString());
            });
        }
        shot("swam_out");
    }

    private static void cast() {
        Vec3 water = new Vec3(CX + 10.5, G - 0.1, CZ + 39.5);
        stand(new Vec3(CX + 10.5, F, CZ + 34.6), water, false);
        then(30, p -> {});
        click(p -> HubLayout.LAND.world(water));
        then(8, p -> {});
        shot("cast_flying");
        then(8, p -> {});
        shot("cast_waiting");
        then(4, p -> {});
        shot("cast_dip");
        then(10, p -> {});
        shot("cast_catch");
        then(40, p -> {});
        then(10, p -> {
            Pantry pantry = Profiles.get(p, Pantry.PART);
            check("a cast catches the fish", pantry.ripe(Ingredient.FISH) == 0 && pantry.count(Ingredient.FISH) == 3, pantry.ripe(Ingredient.FISH) + " ripe, " + pantry.count(Ingredient.FISH) + " in the pantry");
        });
        shot("cast_after");
    }
}
