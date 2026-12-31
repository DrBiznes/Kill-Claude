package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The delivery one calls for a vending machine, and it comes through the barn roof. No block changes: the hole is black boards lying on the tiles,
 * and mending it is taking them away again.
 */
final class ThroughTheRoof implements Idea {
    /** The middle of the hole from the middle of the meadow: the south slope of the barn's roof, near its front. */
    static final double HOLE_EAST = 22, HOLE_SOUTH = 6;
    /** How high the tiles are there, over the meadow. */
    private static final double TILES = 12.5;

    @Override
    public String id() {
        return "through_the_roof";
    }

    @Override
    public int weight(Meadow meadow) {
        return 3;
    }

    @Override
    public int rest() {
        return 9000;
    }

    @Override
    public boolean rare() {
        return true;
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(8, 11, 17), HubRanch.MIDDLE.add(16.5, 6, 4.5));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet orders = free.stream().filter(pet -> pet.kind() == SubagentKind.DELIVERY).findFirst().orElse(null);
        if (orders == null || free.size() < 4 || !meadow.open("roof")) return null;
        return new Drop(meadow, orders, free.stream().filter(pet -> pet != orders).toList());
    }

    private static final class Drop extends Activity {
        /** Ticks after they have gathered: the call, the point, the fall, the crash, the hush, the carpenters and the end. */
        private static final int CALL = 1, POINT = 26, FALL = 70, CRASH = 100, HUSH = 108, CLIMB = 160, UP = 186, BOARD = 40, NEW = 170;
        private static final int END = UP + NEW + 70;

        private final HomePet orders;
        private final List<HomePet> menders = new ArrayList<>(), lookers = new ArrayList<>();
        private @Nullable HomePet fetcher;
        private final Vec3 middle;
        private final List<Prop> hole = new ArrayList<>();
        private @Nullable Prop shadow, can, label;
        private final Prop[] machine = new Prop[4], planks = new Prop[2];
        private int time = -1, out;

        Drop(Meadow meadow, HomePet orders, List<HomePet> others) {
            super(meadow);
            hold("roof");
            this.orders = orders;
            join(orders);
            for (HomePet pet : others) {
                if (menders.size() < 2) menders.add(pet);
                else if (fetcher == null) fetcher = pet;
                else if (lookers.size() < 5) lookers.add(pet);
                else continue;
                join(pet);
            }
            middle = meadow.world(HubRanch.MIDDLE);
        }

        private Vec3 ground(double east, double south) {
            return Together.ground(meadow, east, south);
        }

        private Vec3 orderSpot() {
            return ground(12.5, 4);
        }

        /** Where the shadow lies: on the path, well away from the barn. */
        private Vec3 wrong() {
            return ground(9, 0.5);
        }

        private Vec3 lookerSpot(int i) {
            double[][] spots = {{10.5, 2.6}, {12.8, 1.2}, {7.6, 3}, {11.4, -1.8}, {13.8, -1}};
            return ground(spots[i][0], spots[i][1]);
        }

        private Vec3 below(int i) {
            return ground(16 + i * 1.2, 9.5 - i * 0.3);
        }

        /** Where a carpenter stands on the tiles, to one side of the hole. */
        private Vec3 above(int i) {
            return middle.add(HOLE_EAST + (i == 0 ? -2.1 : 2.1), TILES - 0.5, HOLE_SOUTH + 0.7);
        }

        /** Over the tiles so far south of the hole's middle. */
        private Vec3 roof(double east, double south, double high) {
            return middle.add(HOLE_EAST + east, high, HOLE_SOUTH + south);
        }

        @Override
        protected boolean tick() {
            if (time < 0) {
                boolean there = orders.gone(orderSpot(), HomePet.RUN);
                for (int i = 0; i < lookers.size(); i++) there &= lookers.get(i).gone(lookerSpot(i), HomePet.RUN);
                for (int i = 0; i < menders.size(); i++) there &= menders.get(i).gone(below(i), HomePet.RUN);
                if (fetcher != null) there &= fetcher.gone(lookerSpot(4).add(0.6, 0, 1.4), HomePet.RUN);
                if (there || age > 280) time = 0;
                return true;
            }
            time++;
            look();
            if (time == CALL) {
                orders.turn(wrong(), 180);
                orders.act("whistle");
                orders.say("life.roof_order");
                Together.sound(meadow, orders.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.6f, Together.pitch(12));
            }
            if (time == CALL + 6) Together.sound(meadow, orders.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.6f, Together.pitch(19));
            if (time == POINT) {
                orders.turn(wrong(), 180);
                orders.act("point");
                shadow = prop(wrong().add(0, 0.03, 0)).block(Blocks.BLACK_CONCRETE).size(0.1, 0.02, 0.1);
            }
            shadow();
            fall();
            if (time == CRASH) crash();
            if (time == HUSH) {
                orders.turn(orders.position().add(-5, 0, 3), 180);
                orders.act("whistle");
                Together.noteOver(meadow, orders.position(), 14);
            }
            if (time == HUSH + 26) {
                orders.say("life.roof_hush");
                orders.act("whistle");
                Together.noteOver(meadow, orders.position(), 18);
            }
            mend();
            fetch();
            return time < END && age < 1100;
        }

        /** Where everybody looks: at the shadow, up, at the hole, at the one who ordered. */
        private void look() {
            for (int i = 0; i < lookers.size(); i++) {
                HomePet pet = lookers.get(i);
                if (time > POINT && time < CRASH) {
                    pet.turn(wrong(), 20);
                    if (time == FALL - 20 + i * 2) pet.hop(0.2);
                } else if (time >= CRASH && time < HUSH + 4) pet.turn(roof(0, 0, 0), 40);
                else if (time < CLIMB) pet.turn(orders.position(), 20);
                else if (time < UP + NEW) pet.turn(roof(0, 0, 0), 8);
                if (time == UP + NEW + 10 + i * 3) pet.act("clap");
                if (time == UP + BOARD && i == 0) pet.act("point");
            }
        }

        private void shadow() {
            if (shadow == null || time >= CRASH) return;
            double size = 0.2 + Math.min(1, (time - POINT) / 50.0) * 1.3;
            shadow.size(size, 0.02, size).turn(45, 0, 0);
            if (time % 6 == 0) Together.particles(meadow, ParticleTypes.SMOKE, wrong().add(0, 0.1, 0), 4, size / 3);
        }

        /** The machine: red below, white above, glass in front, and a whistle that goes down with it. */
        private void fall() {
            if (time < FALL || time > CRASH + 4) return;
            double t = (time - FALL) / (double) (CRASH - FALL);
            Vec3 at = roof(0, 0, TILES + 0.9 + 19 * (1 - t * t));
            if (time == FALL) {
                machine[0] = prop(at).block(Blocks.RED_CONCRETE).size(1.3, 1.1, 1.3);
                machine[1] = prop(at).block(Blocks.WHITE_CONCRETE).size(1.34, 1.1, 1.34);
                machine[2] = prop(at).block(Blocks.LIGHT_BLUE_STAINED_GLASS).size(0.1, 1.5, 0.9);
                machine[3] = prop(at).block(Blocks.RED_CONCRETE).size(1.4, 0.18, 1.4);
            }
            if (time <= CRASH) {
                // Its front is west, to the meadow.
                double yaw = Math.sin(time * 0.4) * 8;
                machine[0].to(at.add(0, -0.55, 0)).turn(yaw, 0, 0);
                machine[1].to(at.add(0, 0.55, 0)).turn(yaw, 0, 0);
                machine[2].to(at.add(-0.68, 0.25, 0)).turn(yaw, 0, 0);
                machine[3].to(at.add(0, 1.18, 0)).turn(yaw, 0, 0);
                if (time % 3 == 0) Together.sound(meadow, at.add(0, -8 * (1 - t), 0), SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.5f, Together.pitch((int) (22 - t * 18)));
            } else {
                // On through, into the barn.
                double deeper = (time - CRASH) * 0.7;
                for (int i = 0; i < 4; i++) machine[i].to(machine[i].position().add(0, -deeper, 0));
                if (time == CRASH + 4) for (Prop one : machine) one.discard();
            }
        }

        private void crash() {
            Vec3 at = roof(0, 0, TILES + 0.6);
            for (var state : new net.minecraft.world.level.block.Block[] {Blocks.DEEPSLATE_TILES, Blocks.SPRUCE_PLANKS}) {
                meadow.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state.defaultBlockState()), at.x, at.y + 0.3, at.z, 60, 1.1, 0.5, 1.1, 0.2);
            }
            Together.particles(meadow, ParticleTypes.CAMPFIRE_COSY_SMOKE, at, 8, 0.7);
            Together.particles(meadow, ParticleTypes.CLOUD, at, 20, 0.9);
            Together.sound(meadow, at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.6f, 0.6f);
            Together.sound(meadow, at, SoundEvents.BARREL_CLOSE, 0.7f, 0.5f);
            if (shadow != null) shadow.discard();
            breakIn();
        }

        /** Black boards on the tiles, step by step down the slope, and broken planks standing up round them. */
        private void breakIn() {
            black(-0.3, -1, 2.0, 1, TILES + 0.53);
            black(0.1, 0, 3.0, 1, TILES + 0.03);
            black(-0.2, 0.75, 2.4, 0.5, TILES - 0.47);
            black(0.3, 1.25, 1.6, 0.5, TILES - 0.97);
            // The faces between the steps.
            riser(0, -0.48, 2.0, TILES + 0.28);
            riser(0, 0.52, 2.4, TILES - 0.22);
            riser(0, 1.02, 1.6, TILES - 0.72);
            double[][] splinters = {{-1.6, -0.6, -35}, {-0.5, -1.6, 20}, {0.9, -1.55, -15}, {1.6, -0.2, 40}, {1.25, 1.1, 25}, {-1.5, 0.7, -30}, {0.2, 1.65, 10}};
            for (double[] one : splinters) {
                double high = TILES + (one[1] < -0.5 ? 0.95 : one[1] > 0.5 ? -0.3 : 0.45);
                hole.add(prop(roof(one[0], one[1], high)).block(Blocks.OAK_PLANKS).size(0.2, 0.95, 0.12).turn(one[2], one[1] * 20, one[2]));
            }
        }

        private void black(double east, double south, double wide, double deep, double high) {
            hole.add(prop(roof(east, south, high)).block(Blocks.BLACK_CONCRETE).size(wide, 0.06, deep));
        }

        private void riser(double east, double south, double wide, double high) {
            hole.add(prop(roof(east, south, high)).block(Blocks.BLACK_CONCRETE).size(wide, 0.5, 0.05));
        }

        private void mend() {
            if (time == CLIMB) for (HomePet pet : menders) {
                pet.carry(new ItemStack(Items.OAK_PLANKS));
                pet.act("ready");
            }
            for (int i = 0; i < menders.size(); i++) {
                HomePet pet = menders.get(i);
                if (time < CLIMB) pet.turn(time < CRASH ? wrong() : time < HUSH + 4 ? roof(0, 0, 0) : orders.position(), 20);
                else if (time == CLIMB + 2 + i * 4) {
                    Vec3 to = above(i);
                    pet.leap(to, 2.5, 20, null);
                    Together.sound(meadow, pet.position(), SoundEvents.WOOL_STEP, 0.6f, 1.4f);
                } else if (time > CLIMB + 2 + i * 4 && time < UP + NEW + 16 && !pet.leaping()) {
                    pet.hold(above(i), Together.yaw(above(i), roof(0, 0, 0)));
                    if (time > UP && time < UP + NEW - 14 && (time + i * 7) % 14 == 0) {
                        pet.carry(ItemStack.EMPTY);
                        pet.act("punch");
                        Together.sound(meadow, pet.position(), SoundEvents.WOOD_HIT, 0.7f, 0.9f + i * 0.3f);
                        Together.particles(meadow, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()), roof(i - 0.5, 0, TILES + 0.7), 6, 0.3);
                    }
                } else if (time == UP + NEW + 16 + i * 5) pet.leap(below(i), 1.5, 22, null);
            }
            // Three boards over it. The last is not straight.
            if (time == UP + BOARD) board(0, -0.45, 82, 0, 3.3);
            if (time == UP + BOARD * 2) board(-0.1, 0.35, 97, 0, 3.4);
            if (time == UP + BOARD * 3) board(0.1, 0, 48, 14, 3.5);
            if (time == UP + NEW) {
                // As good as new.
                for (Prop one : hole) one.discard();
                hole.clear();
                Together.particles(meadow, ParticleTypes.CLOUD, roof(0, 0, TILES + 0.6), 24, 1);
                Together.particles(meadow, ParticleTypes.HAPPY_VILLAGER, roof(0, 0, TILES + 1), 12, 1.1);
                Together.sound(meadow, roof(0, 0, TILES), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, Together.pitch(18));
            }
            if (time == UP + NEW + 6 && !menders.isEmpty()) menders.getFirst().say("life.roof_done");
        }

        private void board(double east, double south, float yaw, float roll, double length) {
            double high = TILES + 0.85 + hole.size() * 0.004;
            hole.add(prop(roof(east, south, high)).block(Blocks.STRIPPED_OAK_WOOD).size(0.42, 0.14, length).turn(yaw, 0, roll));
            Together.sound(meadow, roof(east, south, high), SoundEvents.WOOD_PLACE, 0.7f, 0.8f);
            Together.particles(meadow, ParticleTypes.CLOUD, roof(east, south, high), 6, 0.6);
        }

        /** One goes in by the door to see, and comes out with a can. */
        private void fetch() {
            if (fetcher == null) return;
            Vec3 inside = meadow.floor(meadow.world(RanchSpots.AISLE)).add(-1.5, 0, 0);
            if (time < HUSH + 30) {
                fetcher.turn(time < CRASH ? wrong() : orders.position(), 20);
                return;
            }
            if (out == 0) {
                if (fetcher.gone(inside, HomePet.WALK)) out = time;
                return;
            }
            if (time < UP + BOARD * 2) return;
            if (can == null) {
                can = prop(fetcher.position()).block(Blocks.RED_CONCRETE).size(0.3, 0.45, 0.3);
                label = prop(fetcher.position()).block(Blocks.WHITE_CONCRETE).size(0.32, 0.14, 0.32);
                Together.sound(meadow, fetcher.position(), SoundEvents.BOTTLE_FILL, 0.6f, 1.2f);
            }
            if (fetcher.gone(orderSpot().add(1.2, 0, -0.6), HomePet.WALK)) fetcher.turn(orders.position(), 20);
            if (time == UP + NEW + 30) fetcher.say("life.roof_can");
            can.to(fetcher.position().add(0, 1.15, 0));
            label.to(fetcher.position().add(0, 1.15, 0));
        }

        @Override
        protected void end() {
            // Nobody stays on the roof.
            for (int i = 0; i < menders.size(); i++) {
                HomePet pet = menders.get(i);
                if (pet.getY() > middle.y + 3 || pet.leaping()) {
                    pet.down();
                    pet.pop(below(i));
                }
            }
            for (HomePet pet : cast) if (pet.propped()) pet.down();
        }

        @Override
        protected boolean without(HomePet gone) {
            if (gone == orders || menders.contains(gone)) return false;
            lookers.remove(gone);
            if (gone == fetcher) {
                fetcher = null;
                if (can != null) {
                    can.discard();
                    label.discard();
                }
            }
            return true;
        }
    }
}
