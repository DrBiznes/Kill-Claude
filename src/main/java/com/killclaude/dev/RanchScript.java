package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.Builder;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.RanchLook;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Plate;
import com.killclaude.ranch.life.Hands;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.client.RanchBookScreen;
import com.killclaude.subagent.client.RanchLife;
import com.killclaude.world.Playground;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The ranch with a real client, for {@link PlaygroundSelfTest}: who is at home, one taken along, painted and brought back. */
final class RanchScript {
    private RanchScript() {}

    /** The one the robot walks up to. */
    private static volatile Vec3 near = Vec3.ZERO;
    /** While it is on, a floating panel and an outline stand on the meadow, as the play things will use them. */
    private static volatile boolean sample;
    private static boolean listening;

    static void ranch(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/many").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/many", 440);
        // The hub is still being made when the robot is the first to go there.
        then(700, p -> check("twenty at home", RanchLife.seen.all() == 20 && RanchLife.seen.naps() == 4, RanchLife.seen.toString()));
        then(120, p -> {});
        // The toys, the bench upstairs in the house, the barn and the fire, each from where one would stand.
        see(new Vec3(-7, 3.5, -10), HubRanch.SEESAW.subtract(HubRanch.MIDDLE), 100);
        see(new Vec3(-4, 2.5, 2), HubRanch.BARREL.subtract(HubRanch.MIDDLE), 100);
        see(new Vec3(-10, 2.5, 1), HubRanch.BALL.subtract(HubRanch.MIDDLE), 80);
        see(new Vec3(22.5, 11.6, -33.5), new Vec3(18.5, 10.5, -31.5), 40);
        see(new Vec3(12, 9, 3), new Vec3(14, 0, -14), 40);
        see(new Vec3(21, 2, 0), new Vec3(30, 0.5, -4), 40);
        see(new Vec3(-9, 1.9, 11), new Vec3(-3, 0, 6), 40);
        see(new Vec3(-3, 1.9, -6), new Vec3(-9, 1, -15), 40);
        // The two holograms that nothing at the ranch uses yet.
        then(0, p -> sample());
        see(new Vec3(-2, 1.9, -5), new Vec3(-8, 0.8, -9), 60);
        see(new Vec3(3, 1.9, 0), new Vec3(-8, 0.8, -9), 40);
        then(0, p -> sample = false);
        then(5, p -> check("somebody plays", RanchLife.seen.playing() > 0, RanchLife.seen.toString()));
        see(new Vec3(-20, 7, 9), new Vec3(0, 0, 0), 60);
        // One is taken along by a real click.
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        then(5, p -> p.setGameMode(GameType.ADVENTURE));
        for (int i = 0; i < 6; i++) {
            then(5, p -> {
                if (body(p) != null) return;
                Vec3 middle = world(Vec3.ZERO);
                RanchLife.seen.awake().stream().filter(at -> at.distanceTo(middle) < 14).min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(at -> {
                    near = at;
                    p.teleportTo(p.serverLevel(), at.x - 1.8, at.y, at.z, Set.of(), -90, 20);
                });
            });
            click(p -> body(p) != null ? null : RanchLife.seen.awake().stream().min(Comparator.comparingDouble(at -> at.distanceToSqr(near))).orElse(near).add(0, 0.35, 0));
        }
        then(20, p -> check("one comes along", body(p) != null && !herd(p).with().isEmpty() && RanchLife.seen.all() == 19, herd(p).with() + ", " + RanchLife.seen.all() + " at home"));
        // Into the gold, and with a hat and a name: what floats over it says so.
        then(5, p -> {
            String key = herd(p).with();
            Herd.allClothes(p.getUUID());
            RanchBook.did(p, new RanchBook.Do(RanchBook.Action.PAINT, key, SubagentSkin.GOLD.id()));
            RanchBook.did(p, new RanchBook.Do(RanchBook.Action.WEAR, key, Clothes.CROWN.id()));
            RanchBook.did(p, new RanchBook.Do(RanchBook.Action.NAME, key, "Biscuit"));
        });
        then(5, p -> check("painted gold, crowned and named", body(p) != null && body(p).skin() == SubagentSkin.GOLD && body(p).hat() == Clothes.CROWN && body(p).tag().equals("Biscuit"), "it is " + herd(p).all()));
        then(20, p -> {});
        for (int i = 0; i < 16; i++) then(4, p -> aim(p, q -> body(q) == null ? null : body(q).position().add(0, 0.35, 0)));
        // And back.
        for (int i = 0; i < 4; i++) {
            then(10, p -> {
                if (body(p) != null) p.teleportTo(p.serverLevel(), body(p).getX(), p.getY(), body(p).getZ() - 1.8, Set.of(), 0, 20);
            });
            click(p -> body(p) == null ? null : body(p).position().add(0, 0.35, 0));
        }
        then(20, p -> check("home again", body(p) == null && herd(p).with().isEmpty() && RanchLife.seen.all() == 20, "with " + herd(p).with() + ", " + RanchLife.seen.all() + " at home"));
        leave();
    }

    /** One play thing, or all four, at each level: how it looks by day, from a player's height and from above, and what floats over it before it is built. */
    static void play(Map<String, PlacedButton> buttons, List<Building> things) {
        BlockPos front = buttons.get("ranch/none_built").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/none_built", 440);
        arrive(p -> true, 1200);
        then(100, p -> {});
        for (Building one : things) {
            RanchSites.Spot spot = RanchSites.of(one);
            // The railway's spot is the whole belt: its halt and station are in the south.
            boolean rail = one == Building.RAILWAY;
            Vec3 middle = rail ? new Vec3(0, 0.5, 17.5) : spot.middle().subtract(HubRanch.MIDDLE), out = rail ? new Vec3(0, 0, -1) : spot.before(1).subtract(spot.before(0));
            Vec3 edge = rail ? new Vec3(0, 0, 14) : spot.before(0).subtract(HubRanch.MIDDLE), side = new Vec3(-out.z, 0, out.x);
            see(edge.add(out.scale(3)).add(0, 1.6, 0), middle.add(0, 0.5, 0), 40);
            for (int level = 1; level <= Building.TOP; level++) {
                int to = level;
                then(5, p -> Profiles.change(p, Built.PART, built -> built.at(one, to)));
                after(70, p -> check(one.id() + " " + to + " stands there", RanchLook.level(p.serverLevel(), one) == to && RanchLife.stands(one) == to, RanchLook.level(p.serverLevel(), one) + " here, " + RanchLife.stands(one) + " there"));
                // A person's eyes before it, close up, from both sides, and from above.
                see(edge.add(out.scale(6)).add(0, 1.6, 0), middle.add(0, level, 0), 60);
                see(edge.add(out.scale(1.5)).add(side.scale(2)).add(0, 2.2, 0), middle.add(0, 0.3, 0), 60);
                see(edge.add(out.scale(3)).add(side.scale(9)).add(0, 4 + level * 2, 0), middle.add(0, level, 0), 40);
                see(edge.add(out.scale(3)).add(side.scale(-9)).add(0, 4 + level * 2, 0), middle.add(0, level, 0), 40);
                if (rail) for (int seat : new int[] {0, com.killclaude.ranch.play.PlaySpots.seats(to) - 1}) {
                    // Beside the train as it goes round.
                    for (int i = 0; i < 30; i++) then(2, p -> {
                        Vec3 at = HubLayout.LAND.world(com.killclaude.ranch.play.PlaySpots.seat(to, seat, p.level().getGameTime()).feet()), in = world(Vec3.ZERO).subtract(at).multiply(1, 0, 1).normalize();
                        Vec3 eye = at.add(in.scale(3.2)).add(0, 1.4, 0), d = at.add(0, 0.3, 0).subtract(eye);
                        p.setGameMode(GameType.SPECTATOR);
                        p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
                    });
                }
            }
        }
        if (things.size() > 1) see(new Vec3(-2, 22, 26), new Vec3(0, 0, 0), 80);
        leave();
    }

    /** The most that happened since it was last asked: how high somebody was, or how far along. */
    private static double most;

    /**
     * People on the play things at their best: a held jump on the big mat, down the slide, off the high board into the water, up the ladder, the
     * stage's bell and round with the train, all with the keys and clicks of a real client.
     */
    static void use(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/all_built").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/all_built", 440);
        arrive(p -> com.killclaude.ranch.play.PlayModule.THINGS.stream().allMatch(one -> RanchLook.level(p.serverLevel(), one) == Building.TOP && RanchLife.stands(one) == Building.TOP), 1200);
        then(100, p -> {});
        then(0, p -> check("all four stand", com.killclaude.ranch.play.PlayModule.THINGS.stream().allMatch(one -> RanchLook.level(p.serverLevel(), one) == Building.TOP), ""));
        then(0, p -> listen());
        // The big mat, with the jump key held.
        stand(new Vec3(-5.5, 1.1, -10.5), 180, 35);
        then(0, p -> PlaygroundSelfTest.walk = "j");
        highest(200);
        then(0, p -> check("a held jump goes nine blocks up from the big mat", most > 9 && most < 12, "it went " + most));
        then(0, p -> PlaygroundSelfTest.walk = "");
        after(300, p -> check("and it dies down without it", p.getY() - world(Vec3.ZERO).y < 3 && p.getHealth() == p.getMaxHealth(), p.position() + ", health " + p.getHealth()));
        // Up the tower's ladder by walking against it.
        stand(new Vec3(-10.5, 0.1, -7.4), 180, 0);
        then(0, p -> PlaygroundSelfTest.walk = "w");
        highest(140);
        then(0, p -> PlaygroundSelfTest.walk = "");
        after(10, p -> check("up the ladder to the high springboard", most > 9.9, "it went " + most));
        // A real bounce on the low springboard, a jump held on its end.
        stand(new Vec3(-7.6, 5.1, -9.5), -90, 40);
        then(0, p -> PlaygroundSelfTest.walk = "j");
        highest(30);
        then(0, p -> check("the low springboard throws up too", most > 5.8, "it went " + most));
        then(0, p -> PlaygroundSelfTest.walk = "");
        // Onto the slide.
        stand(new Vec3(-12.5, 5.1, 11.4), 180, 25);
        after(8, p -> check("sits on the slide", p.isPassenger(), p.position() + ""));
        after(100, p -> check("and is let go in the pool", !p.isPassenger() && p.isInWater(), p.position() + ", on " + p.getVehicle()));
        // Off the high board: a step to the north.
        stand(new Vec3(-7.5, 11.1, 9.6), 180, 40);
        then(0, p -> PlaygroundSelfTest.walk = "w");
        after(14, p -> PlaygroundSelfTest.walk = "");
        after(50, p -> check("a dive ends in the water, unhurt", p.isInWater() && p.getHealth() == p.getMaxHealth(), p.position() + ", health " + p.getHealth()));
        // The bell.
        stand(new Vec3(8, 0, -3.4), -145, 20);
        click(p -> HubLayout.LAND.world(Vec3.atCenterOf(com.killclaude.ranch.play.Stage.BELL)));
        after(10, p -> check("a click rings the bell and the crowd cheers", com.killclaude.ranch.play.client.StageView.cheering(), ""));
        see(new Vec3(5.5, 2.6, -1), new Vec3(5.5, 2, -10), 60);
        // The train: wait on the platform till a car comes by, and click it.
        for (int i = 0; i < 3; i++) {
            then(1, p -> {
                if (!p.isPassenger()) p.setGameMode(GameType.ADVENTURE);
            });
            for (int k = 0; k < 40; k++) then(8, p -> {
                PlaygroundSelfTest.holdUse = false;
                if (p.isPassenger()) return;
                Vec3 car = car(p);
                Vec3 in = world(Vec3.ZERO).subtract(car).multiply(1, 0, 1).normalize();
                // Beside it as it goes: what a person does who runs along.
                Vec3 to = car.add(in.scale(1.6));
                p.teleportTo(p.serverLevel(), to.x, to.y + 0.2, to.z, Set.of(), 0, 0);
                PlaygroundSelfTest.holdUse = aim(p, q -> car(q).add(0, 0.5, 0));
            });
        }
        after(5, p -> check("rides in a car", p.getVehicle() instanceof com.killclaude.ranch.play.RailCarEntity, p.getVehicle() + ""));
        then(0, p -> far = p.position());
        // It may be standing at its halt, for six seconds.
        after(220, p -> check("and is taken along", p.isPassenger() && p.position().distanceTo(far) > 5, far + " to " + p.position()));
        then(0, p -> PlaygroundSelfTest.holdSneak = true);
        after(10, p -> PlaygroundSelfTest.holdSneak = false);
        after(20, p -> check("sneaking gets off", !p.isPassenger(), p.position() + ""));
        moving();
        then(0, p -> {
            for (String one : new String[] {"slime_block.fall", "bamboo_wood.hit", "player.splash", "bell.use", "note_block.bell", "chain.step", "note_block.flute"}) {
                check("the client was told to play " + one, HEARD.stream().anyMatch(id -> id.contains(one)), "");
            }
        });
        leave();
    }

    private static Vec3 far = Vec3.ZERO;

    /** The sounds the client was asked to play. Whether they sound right only a person can say. */
    private static final Set<String> HEARD = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static boolean hearing;

    private static void listen() {
        HEARD.clear();
        if (hearing) return;
        hearing = true;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> HEARD.add(event.getOriginalSound().getLocation().toString()));
    }

    /** What only a moving picture shows: a springboard swinging, and the engine leaving its halt with its whistle and its rods. */
    private static void moving() {
        // The low springboard from the side, somebody having just landed on its end.
        see(new Vec3(-4.4, 5.8, -9), new Vec3(-8.6, 4.4, -10), 40);
        then(0, p -> PlaygroundSelfTest.filming = true);
        then(0, p -> Minecraft.getInstance().execute(() -> com.killclaude.ranch.play.client.Bouncing.pushed(new com.killclaude.ranch.play.Pads.Bounce(-1, Building.TRAMPOLINE, 1,
                world(new Vec3(-8, 5, -9.5)), 1))));
        after(20, p -> PlaygroundSelfTest.filming = false);
        // Beside the engine while it still stands, and then along with it.
        arrive(p -> {
            var line = com.killclaude.ranch.play.RailLine.of(Building.TOP);
            long at = p.level().getGameTime() % line.round();
            beside(p, 0);
            return at > com.killclaude.ranch.play.RailLine.STANDS - 30 && at < com.killclaude.ranch.play.RailLine.STANDS - 10;
        }, 2400);
        then(0, p -> PlaygroundSelfTest.filming = true);
        for (int i = 0; i < 70; i++) then(1, p -> beside(p, 0));
        then(0, p -> PlaygroundSelfTest.filming = false);
    }

    /** Looking at that car from its side, inside the line. */
    private static void beside(ServerPlayer p, int number) {
        var car = com.killclaude.ranch.play.RailLine.of(Building.TOP).car(number, p.level().getGameTime() + 3);
        Vec3 at = HubLayout.LAND.world(car.feet()), in = world(Vec3.ZERO).subtract(at).multiply(1, 0, 1).normalize();
        Vec3 eye = at.add(in.scale(2.6)).add(0, 2.3, 0), d = at.add(0, 1, 0).subtract(eye);
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    /** That many ticks first, then this. {@code then} alone runs its step at once and waits afterwards. */
    private static void after(int ticks, java.util.function.Consumer<ServerPlayer> action) {
        then(ticks, p -> {});
        then(0, action);
    }

    /**
     * Waits until the player is at the ranch and their client shows it, with that there. The first one to the hub waits for it to be made,
     * which takes as long as the machine takes. It gives up after so many ticks, and the check that follows fails.
     */
    private static void arrive(java.util.function.Predicate<ServerPlayer> there, int most) {
        then(0, p -> waits(there, most));
    }

    private static void waits(java.util.function.Predicate<ServerPlayer> there, int left) {
        PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(10, p -> {
            if (com.killclaude.subagent.Ranch.at(p) && Minecraft.getInstance().screen == null && there.test(p)) return;
            if (left > 0) waits(there, left - 10);
        }));
    }

    /** The middle of the train's last car but one, in the world. */
    private static Vec3 car(ServerPlayer p) {
        return HubLayout.LAND.world(com.killclaude.ranch.play.RailLine.of(Building.TOP).car(2, p.level().getGameTime() + 2).feet());
    }

    /** In {@link #most}: the highest the player is over the meadow in so many ticks. */
    private static void highest(int ticks) {
        then(0, p -> most = 0);
        for (int i = 0; i < ticks; i++) then(1, p -> most = Math.max(most, p.getY() - world(Vec3.ZERO).y));
    }

    private static void stand(Vec3 feet, float yaw, float pitch) {
        then(5, p -> {
            PlaygroundSelfTest.closeUp = true;
            p.stopRiding();
            p.setGameMode(GameType.ADVENTURE);
            // The same places the play things are built from (PlaySpots): from the corner of the meadow's middle block, not its middle.
            Vec3 at = world(feet).add(-0.5, 0, -0.5);
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z, Set.of(), yaw, pitch);
        });
    }

    private static void leave() {
        then(40, p -> {
            PlaygroundSelfTest.closeUp = false;
            Playground.enter(p);
        });
        then(60, p -> check("nobody is left behind", RanchLife.seen.all() == 0, RanchLife.seen.all() + " still there"));
    }

    private static void sample() {
        sample = true;
        if (listening) return;
        listening = true;
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (!sample || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
            Vec3 at = world(new Vec3(-8, 0, -9));
            Holo.outline(event, List.of(new AABB(at.x - 1.5, at.y, at.z - 1.5, at.x + 1.5, at.y + 0.5, at.z + 1.5), new AABB(at.x - 1.5, at.y + 0.5, at.z - 1.5, at.x - 1.2, at.y + 1.5, at.z - 1.2)), 0xD97757);
            Holo.panel(event, at.add(0, 2, 0), Holo.Panel.of(Component.literal("Trampoline Yard")).row(Component.literal("One trampoline")).icon(new ItemStack(Items.OAK_LOG), "3").icon(new ItemStack(Items.BREAD), "12"));
        });
    }

    /** The rancher's book: a first visit with its two steps, every page of it, and everything there is to wear. */
    static void book(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/lesson").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/lesson", 440);
        then(200, p -> check("nothing learned yet", Profiles.get(p, RanchBook.LESSON) == 0 || rancher(p) != null, Profiles.get(p, RanchBook.LESSON) + ""));
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        toRancher();
        then(60, p -> check("he says hello", RanchBook.has(Profiles.get(p, RanchBook.LESSON), RanchBook.Step.WELCOMED) && rancher(p) != null, Profiles.get(p, RanchBook.LESSON) + ""));
        // A pet can walk into the way of a click. Then it is made again, as anybody would.
        for (int go = 0; go < 3; go++) click(p -> rancher(p) == null || RanchBook.has(Profiles.get(p, RanchBook.LESSON), RanchBook.Step.BOOK) ? null : rancher(p).position().add(0, 1.2, 0));
        then(40, p -> check("a click opens his book", RanchBook.has(Profiles.get(p, RanchBook.LESSON), RanchBook.Step.BOOK), Profiles.get(p, RanchBook.LESSON) + ""));
        then(20, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.TAKE, herd(p).all().get(1).key(), "")));
        then(30, p -> check("taken along from the book", body(p) != null && herd(p).with().equals(herd(p).all().get(1).key()), herd(p).with()));
        then(5, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.NAME, herd(p).all().get(2).key(), "Biscuit")));
        then(40, p -> check("one at home is named", herd(p).all().get(2).name().equals("Biscuit"), herd(p).all().get(2) + ""));
        // Something to build: a wool's and a boss's worth of timber, and the trampoline from the book.
        then(5, p -> Profiles.change(p, Built.PART, built -> built.plus(3)));
        then(10, p -> Minecraft.getInstance().execute(() -> PacketDistributor.sendToServer(new Builder.Buy(Building.TRAMPOLINE.id(), 1))));
        then(20, p -> check("the trampoline is bought", Profiles.get(p, Built.PART).level(Building.TRAMPOLINE) == 1, Profiles.get(p, Built.PART) + ""));
        // Out of what a new garden has ripe.
        then(5, p -> {
            Profiles.change(p, Pantry.PART, old -> Pantry.NONE);
            Garden.pick(p, Ingredient.WHEAT);
            Garden.pick(p, Ingredient.APPLE);
            Kitchen.cook(p, Plate.of(Dish.TURNOVER, List.of()));
        });
        // The wanted page says so when it is looked at. Then a hat from two cloth, and a dye flower for it.
        then(5, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.WANT, "", "")));
        then(5, p -> {
            Profiles.change(p, Gear.PART, old -> Gear.NONE.carved(GearSet.GARDENER, GearSet.SHOP, 0));
            Profiles.change(p, Pantry.PART, pantry -> pantry.plus(Ingredient.DYE_FLOWER, 1));
            String key = herd(p).all().get(2).key();
            Sewing.did(p, Sewing.Do.sew(key, Clothes.STRAW, ClothesTier.PLAIN, GearSet.GARDENER));
            Sewing.did(p, Sewing.Do.dye(key, Clothes.Slot.HAT, DyeColor.RED));
        });
        then(20, p -> check("and the first visit is over", RanchBook.shown().stream().allMatch(step -> RanchBook.has(Profiles.get(p, RanchBook.LESSON), step)), Profiles.get(p, RanchBook.LESSON) + ""));
        // Every page as somebody new sees it.
        then(5, p -> RanchBook.open(p));
        pages();
        then(5, p -> screen(null));
        // The one along does its thing at the training dummy.
        then(5, p -> {
            p.setGameMode(GameType.ADVENTURE);
            Vec3 dummy = HubLayout.LAND.world(HubRanch.DUMMY);
            p.teleportTo(p.serverLevel(), dummy.x + 3.5, dummy.y, dummy.z, Set.of(), 90, 10);
        });
        then(80, p -> check("there is a dummy, and it is F", com.killclaude.subagent.Ranch.dummy(p) != null && Subagents.use(p), body(p) + ""));
        for (int i = 0; i < 16; i++) then(5, p -> aim(p, q -> HubLayout.LAND.world(HubRanch.DUMMY).add(0, 0.8, 0)));
        then(40, Playground::enter);
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/everything", 440);
        then(200, p -> {});
        toRancher();
        then(20, p -> {});
        click(p -> rancher(p) == null ? null : rancher(p).position().add(0, 1.2, 0));
        then(40, p -> {
            Herd.One one = herd(p).all().getFirst();
            RanchBook.did(p, new RanchBook.Do(RanchBook.Action.TAKE, one.key(), ""));
            if (!one.hat().equals(Clothes.CROWN.id())) RanchBook.did(p, new RanchBook.Do(RanchBook.Action.WEAR, one.key(), Clothes.CROWN.id()));
            if (!one.paint().equals(SubagentSkin.GOLD.id())) RanchBook.did(p, new RanchBook.Do(RanchBook.Action.PAINT, one.key(), SubagentSkin.GOLD.id()));
        });
        then(40, p -> check("dressed and painted from the book", body(p) != null && body(p).hat() == Clothes.CROWN && body(p).skin() == SubagentSkin.GOLD, herd(p).all().getFirst() + ""));
        // Every page again, with everything there is.
        pages();
        then(5, p -> RanchBook.did(p, new RanchBook.Do(RanchBook.Action.HOME, "", "")));
        then(30, p -> check("sent home from the book", body(p) == null && herd(p).with().isEmpty(), herd(p).with()));
        then(5, p -> screen(null));
        // A pat: sneaking, a click takes nobody along.
        // They don't stand still, so a miss gets another go.
        for (int go = 0; go < 4; go++) {
            then(5, p -> {
                Vec3 pet = RanchLife.seen.awake().stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
                if (pet != null && Hands.petted == 0) p.teleportTo(p.serverLevel(), pet.x, pet.y, pet.z + 1.8, Set.of(), 180, 30);
                PlaygroundSelfTest.holdSneak = true;
            });
            then(6, p -> {});
            click(p -> Hands.petted > 0 ? null : RanchLife.seen.awake().stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).map(at -> at.add(0, 0.35, 0)).orElse(null));
        }
        then(30, p -> check("a pat takes nobody along", body(p) == null && herd(p).with().isEmpty() && Hands.petted > 0, herd(p).with() + ", petted " + Hands.petted));
        then(5, p -> PlaygroundSelfTest.holdSneak = false);
        leave();
    }

    private static com.killclaude.world.hub.people.ResidentEntity rancher(ServerPlayer p) {
        return RanchBook.rancher(p.serverLevel());
    }

    /** In front of him, close enough to click. */
    private static void toRancher() {
        for (int i = 0; i < 3; i++) {
            then(20, p -> {
                p.setGameMode(GameType.ADVENTURE);
                var rancher = rancher(p);
                if (rancher != null && rancher.distanceTo(p) > 3) p.teleportTo(p.serverLevel(), rancher.getX() + 1.6, rancher.getY(), rancher.getZ() + 1.6, Set.of(), 135, 5);
            });
        }
    }

    private static void screen(@Nullable Screen screen) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(screen));
    }

    /** Turns through the open book, long enough on each page for a picture. */
    private static void pages() {
        for (int about = 0; about < 3; about++) page(RanchBook.PETS, about);
        for (String page : new String[] {RanchBook.RANCH, "wanted", "skins"}) page(page, 0);
    }

    private static void page(String page, int about) {
        then(5, p -> Minecraft.getInstance().execute(() -> {
            if (Minecraft.getInstance().screen instanceof RanchBookScreen book) book.turn(page, about);
        }));
        then(50, p -> check("the page " + page + " is open", Minecraft.getInstance().screen instanceof RanchBookScreen, String.valueOf(Minecraft.getInstance().screen)));
    }

    /** What a wool and a boss pay, and what the board's button for the Ranch page opens, poor and rich. */
    static void materials(Map<String, PlacedButton> buttons) {
        BlockPos front = buttons.get("ranch/pay_branch").buttonPos();
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "ranch/pay_branch", 40);
        press(buttons, "ranch/pay_boss", 40);
        then(20, p -> check("a branch and a boss are cloth and a crest", !Profiles.get(p, Gear.PART).scraps().isEmpty() && !Profiles.get(p, Gear.PART).crests().isEmpty(), Profiles.get(p, Gear.PART) + ""));
        for (boolean rich : new boolean[] {false, true}) {
            if (rich) {
                press(buttons, "ranch/rich", 20);
                press(buttons, "ranch/bosses", 20);
            }
            press(buttons, "ranch/page", 440);
            page(RanchBook.RANCH, 0);
            if (rich) {
                for (int level = 1; level <= Building.TOP; level++) {
                    int next = level;
                    then(40, p -> Minecraft.getInstance().execute(() -> PacketDistributor.sendToServer(new Builder.Buy(Building.TRAMPOLINE.id(), next))));
                }
                then(5, p -> Minecraft.getInstance().execute(() -> PacketDistributor.sendToServer(new Builder.Buy(Building.TRAMPOLINE.id(), 3))));
                then(40, p -> check("built to the top for nineteen timber", Profiles.get(p, Built.PART).level(Building.TRAMPOLINE) == 3 && Profiles.get(p, Built.PART).timber() == 41, Profiles.get(p, Built.PART) + ""));
            }
            then(5, p -> screen(null));
            then(40, Playground::enter);
            PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        }
    }

    /** Looks there, presses the client's own right button and lets go. {@code at} gives null for not now. */
    private static void click(Function<ServerPlayer, Vec3> at) {
        for (int i = 0; i < 4; i++) then(1, p -> aim(p, at));
        then(1, p -> PlaygroundSelfTest.holdUse = aim(p, at));
        // Shorter than the four ticks after which a held button counts again: a second click takes the paint off.
        then(2, p -> PlaygroundSelfTest.holdUse = false);
        then(8, p -> {});
    }

    private static boolean aim(ServerPlayer p, Function<ServerPlayer, Vec3> at) {
        Vec3 there = at.apply(p);
        if (there != null) PlaygroundSelfTest.look(p, there);
        return there != null;
    }

    /** From the middle of the meadow. */
    private static Vec3 world(Vec3 from) {
        return HubLayout.LAND.world(HubRanch.MIDDLE.add(from));
    }

    private static void see(Vec3 eye, Vec3 at, int ticks) {
        then(2, p -> {
            p.setGameMode(GameType.SPECTATOR);
            Vec3 from = world(eye), d = world(at).add(0, 0.5, 0).subtract(from);
            p.teleportTo(p.serverLevel(), from.x, from.y - p.getEyeHeight(), from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
        then(ticks, p -> {});
    }

    private static Herd herd(ServerPlayer p) {
        return Profiles.get(p, Herd.PART);
    }

    private static SubagentEntity body(ServerPlayer p) {
        return Subagents.body(p);
    }
}
