package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A delivery drops a vending machine into the pond, where a friend had a quiet moment. Then the fish come and buy. One can comes out for the two on
 * the dock, and the fish leave a boot for it.
 */
final class PondMachine implements Idea {
    @Override
    public String id() {
        return "pond_machine";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 1600;
    }

    @Override
    public View view() {
        return new View(RanchSpots.DOCK.add(3.9, 2.5, 2.1), RanchSpots.DOCK.add(-0.2, 0.3, 0.8));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet orders = Stunt.one(free, SubagentKind.DELIVERY);
        if (orders == null || free.size() < 2 || !meadow.open("dock")) return null;
        Running made = new Running(meadow, orders, free.getFirst() == orders ? free.get(1) : free.getFirst());
        return made.hold("dock") ? made : null;
    }

    private static final class Running extends Chore {
        private static final int FALL = 26, CUSTOMERS = 3;

        private final HomePet orders, friend;
        /** Where they are on the dock, where the machine is, and the water there. */
        private final Vec3 caller, seat, water;
        private final PoolSide.Drops drops = new PoolSide.Drops(this::prop);
        private Prop machine, shadow, can, fish, boot;
        private Vec3 fishFrom = Vec3.ZERO;

        Running(Meadow meadow, HomePet orders, HomePet friend) {
            super(meadow);
            this.orders = orders;
            this.friend = friend;
            join(orders);
            join(friend);
            caller = ground(RanchSpots.DOCK.add(-1, 0, -0.7));
            seat = ground(RanchSpots.DOCK.add(0.55, 0, 0.35));
            water = new Vec3(seat.x - 0.4, seat.y - 1.08, seat.z + 2);
        }

        /** Nobody is left in the pond. */
        @Override
        protected void end() {
            for (HomePet pet : cast) if (pet.getZ() > seat.z + 0.3 || pet.getY() < seat.y - 0.4) pet.pop(caller);
        }

        @Override
        protected boolean work() {
            drops.tick();
            switch (step) {
                case 0 -> {
                    boolean a = post(friend, seat, 0, 420), b = post(orders, caller, 0, 420);
                    if (a) friend.loop("sit");
                    if (a && b) next(1);
                }
                case 1 -> call();
                case 2 -> land();
                case 3, 4, 5 -> sell(step - 3);
                case 6 -> forUs();
                default -> sink();
            }
            return step < 8;
        }

        private void sitting() {
            friend.hold(seat, 0);
        }

        private void call() {
            sitting();
            orders.hold(caller, yaw(caller, water));
            if (since == 6) orders.say("life.pond_machine.order");
            if (since == 24) {
                orders.perform();
                sound(SoundEvents.NOTE_BLOCK_BELL.value(), caller, 0.5f, 1.3f);
            }
            if (since == 40) shadow = prop(water.add(0, 0.06, 0)).block(Blocks.BLACK_CONCRETE);
            if (since >= 40) {
                double size = 0.15 + (since - 40) / 40.0 * 1.1;
                shadow.size(size, 0.02, size);
            }
            // It looks up, and does nothing about it.
            if (since == 60) friend.act("ready");
            if (since < 80) return;
            machine = prop(water.add(0, 17, 0)).shape("vending", orders);
            next(2);
        }

        /** Down it comes, with its front to the dock, and a wave goes over whoever sits there. */
        private void land() {
            sitting();
            orders.hold(caller, yaw(caller, water));
            if (since <= FALL) {
                double k = since / (double) FALL;
                machine.to(water.add(0, -0.75 + 17 * (1 - k * k), 0)).turn(180, 0, 0);
                if (since % 4 == 0) sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), water, 0.4f, (float) Math.pow(2, 0.8 - k * 1.5));
            }
            if (since == FALL) {
                shadow.discard();
                puff(ParticleTypes.SPLASH, water.add(0, 0.2, 0), 160, 0.7, 0.1);
                puff(ParticleTypes.CLOUD, water.add(0, 0.3, 0), 14, 0.6, 0.06);
                drops.burst(water.add(0, 0.2, 0), 12, 0.13, 0.5, water.y, 0.26);
                sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, water, 0.9f, 0.7f);
                sound(SoundEvents.ANVIL_LAND, water, 0.15f, 0.7f);
            }
            if (since >= FALL) floats();
            if (since == FALL + 8) {
                friend.loop("");
                friend.act("hurt");
                puff(ParticleTypes.SPLASH, seat.add(0, 0.8, 0), 50, 0.35, 0);
            }
            if (since > FALL + 8 && since < FALL + 50 && since % 3 == 0) puff(ParticleTypes.FALLING_WATER, seat.add(0, 0.55, 0), 3, 0.25, 0);
            if (since == FALL + 26) orders.act("point");
            if (since == FALL + 34) friend.act("shake");
            if (since == FALL + 36) friend.say("life.pond_machine.wet");
            if (since >= FALL + 74) next(3);
        }

        /** Half of it looks out of the water, and it leans a little. */
        private void floats() {
            machine.to(water.add(0, -0.75 + Math.sin(age * 0.09) * 0.05, 0)).turn(180 + Math.sin(age * 0.05) * 5, 0, Math.sin(age * 0.07) * 4);
            if (age % 9 == 0) puff(ParticleTypes.BUBBLE_POP, water.add(0, 0.08, 0), 3, 0.5, 0);
        }

        /** One of the fish: up out of the water before the glass, a clunk, and it leaves with a can. */
        private void sell(int which) {
            floats();
            sitting();
            orders.hold(caller, yaw(caller, water));
            double side = which % 2 == 0 ? 1 : -1;
            Vec3 glass = water.add(side * 0.35, 0.75, -0.85);
            if (since == 4) {
                fish = prop(water).item(new ItemStack(which == 1 ? Items.COD : which == 2 ? Items.TROPICAL_FISH : Items.SALMON)).size(1.5);
                fishFrom = water.add(side * 1.5, -0.4, -0.8);
                splash(fishFrom, 18);
            }
            if (since >= 4 && since <= 34) {
                // Up to the glass and down on the other side.
                double k = (since - 4) / 30.0;
                fish.to(bow(fishFrom, fishFrom.add(-side * 2.9, 0, 0), 1.35, k)).turn(180, 0, side * (k * 150 - 75));
            }
            if (since == 18) {
                can = prop(glass).shape("can", orders).size(0.75);
                sound(SoundEvents.DISPENSER_DISPENSE, glass, 0.5f, 1.3f);
                sound(SoundEvents.NOTE_BLOCK_CHIME.value(), glass, 0.4f, 1 + which * 0.2f);
            }
            if (since > 18 && since <= 34) can.to(fish.position().add(-side * 0.3, 0.05, -0.05)).turn(since * 20, 0, 0);
            if (since == 34) {
                splash(fish.position(), 24);
                fish.discard();
                can.discard();
            }
            if (since == 26 && which == 0) friend.act("point");
            if (since == 38 && which == 0) friend.say("life.pond_machine.fish");
            if (since == 30 && which == 1) orders.act("bow");
            if (since >= (which == 0 ? 74 : which == CUSTOMERS - 1 ? 50 : 40)) next(step + 1);
        }

        private void splash(Vec3 where, int count) {
            Vec3 top = new Vec3(where.x, water.y + 0.1, where.z);
            puff(ParticleTypes.SPLASH, top, count, 0.2, 0);
            sound(SoundEvents.GENERIC_SPLASH, top, 0.35f, 1.6f);
        }

        /** The last can flies to the dock, and it is drunk at once. */
        private void forUs() {
            floats();
            sitting();
            orders.hold(caller, yaw(caller, since < 30 ? water : seat));
            Vec3 out = water.add(0, 0.6, -0.6), hand = seat.add(0, 0.42, 0.42);
            if (since == 6) {
                can = prop(out).shape("can", orders).size(0.75);
                sound(SoundEvents.DISPENSER_DISPENSE, out, 0.6f, 0.9f);
            }
            if (since >= 6 && since < 60) {
                double k = Math.min(1, (since - 6) / 18.0);
                can.to(bow(out, hand, 1, k)).turn(180, (1 - k) * -360, 0);
            }
            if (since == 24) {
                friend.act("up");
                sound(SoundEvents.ITEM_PICKUP, hand, 0.5f, 1.2f);
            }
            if (since == 46) friend.act("gulp");
            if (since >= 46 && since < 60) can.to(hand.add(0, Math.min(0.2, (since - 46) * 0.03), -0.05)).turn(180, -Math.min(70, (since - 46) * 10), 0);
            if (since == 60) {
                can.discard();
                sound(SoundEvents.GENERIC_DRINK, hand, 0.6f, 1.2f);
            }
            if (since == 70) {
                friend.loop("sit");
                friend.act("laugh");
            }
            if (since >= 96) next(7);
        }

        /** It goes down slowly. What comes up is a boot, thrown by somebody down there. */
        private void sink() {
            sitting();
            orders.hold(caller, since < 78 ? yaw(caller, water) : yaw(caller, seat));
            if (since <= 50) {
                double k = since / 50.0;
                machine.to(water.add(0, -0.75 - k * k * 1.9, 0)).turn(180 + k * 20, 0, k * 14);
                if (since % 2 == 0) puff(ParticleTypes.BUBBLE_POP, water.add(0, 0.08, 0), 6, 0.35, 0.02);
                if (since % 8 == 0) sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, water, 0.6f, 0.7f + since * 0.01f);
            }
            if (since == 50) machine.discard();
            if (since == 26) orders.act("wave");
            Vec3 lies = caller.add(0.75, 0.24, 0.25);
            if (since == 58) {
                boot = prop(water).item(new ItemStack(Items.LEATHER_BOOTS)).size(1.1);
                splash(water, 26);
            }
            if (since >= 58 && since <= 76) boot.to(bow(water, lies, 1.7, (since - 58) / 18.0)).turn(-90, 0, (since - 58) * 40);
            if (since == 76) sound(SoundEvents.WOOL_PLACE, lies, 0.8f, 0.7f);
            if (since == 84) orders.act("point");
            if (since == 88) orders.say("life.pond_machine.tip");
            if (since == 104) friend.act("clap");
            if (since >= 150) next(8);
        }
    }
}
