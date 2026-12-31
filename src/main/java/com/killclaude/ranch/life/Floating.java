package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A few lie on the water and do nothing at all, one in a bathing ring and one with something to drink. */
final class Floating implements Idea {
    @Override
    public String id() {
        return "floating";
    }

    @Override
    public int rest() {
        return 500;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.SWIMMING_POOL, 1);
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-8.4, 2.7, 3.7), HubRanch.MIDDLE.add(-9.3, -0.2, 8));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        List<PlaySpots.Spot> spots = PoolSide.floats(meadow);
        int many = Math.min(Math.min(free.size(), spots.size()), 4);
        if (many < 2 || !meadow.open(PoolSide.FLOATS)) return null;
        return new Running(meadow, free.subList(0, many), spots);
    }

    private static final class Running extends Activity {
        /** How long they lie there, from when the last one is in. */
        private static final int STAYS = 320;
        private final List<PoolSide.Bather> all = new ArrayList<>();
        private final List<Prop> ring = new ArrayList<>();
        private HomePet ringed, drinks;
        private Prop drink;
        private int in, out;
        private boolean told;

        Running(Meadow meadow, List<HomePet> with, List<PlaySpots.Spot> spots) {
            super(meadow);
            hold(PoolSide.FLOATS);
            for (HomePet pet : with) {
                join(pet);
                all.add(new PoolSide.Bather(meadow, pet, spots.get(all.size())));
            }
            ringed = with.get(0);
            drinks = with.get(1);
        }

        @Override
        protected boolean tick() {
            int i = 0, wet = 0, done = 0;
            for (PoolSide.Bather one : all) {
                one.tick(meadow);
                if (one.now == PoolSide.Bather.Now.IN) {
                    wet++;
                    float turned = one.yaw + (float) Math.sin(age * 0.018 + i * 2) * 55;
                    one.pet.loop("float");
                    one.stay(0.12 + Math.sin(age * 0.09 + i * 1.7) * 0.05, turned);
                    if (one.pet == ringed) ring(one.pet.position(), turned);
                    if (one.pet == drinks) drink(one.pet.position());
                    if (random.nextInt(50) == 0) PoolSide.drip(meadow, one.pet);
                } else if (one.pet == ringed && one.now == PoolSide.Bather.Now.OUT) dropRing();
                if (one.pet == drinks && one.now == PoolSide.Bather.Now.OUT) dropDrink();
                if (one.now == PoolSide.Bather.Now.DONE) done++;
                i++;
            }
            if (wet == all.size() && in == 0) in = age;
            if (in > 0 && !told && age > in + 30) {
                told = true;
                all.get(random.nextInt(all.size())).pet.say("life.float");
            }
            // One after the other they have had enough.
            if ((in > 0 && age > in + STAYS || age > 900) && out < all.size() && age % 18 == 0) {
                if (out == all.size() - 1) all.get(out).pet.say("life.float_out");
                all.get(out++).getOut(meadow);
            }
            return done < all.size() && age < 1200;
        }

        private void ring(Vec3 pet, float yaw) {
            while (ring.size() < 8) ring.add(prop(pet).block(ring.size() % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).size(0.27, 0.2, 0.27));
            double y = PoolSide.surface(meadow) + 0.1;
            for (int i = 0; i < ring.size(); i++) {
                double a = i * Math.PI / 4 + Math.toRadians(yaw);
                ring.get(i).to(new Vec3(pet.x + Math.cos(a) * 0.56, y, pet.z + Math.sin(a) * 0.56)).turn(Math.toDegrees(a), 0, 0);
            }
        }

        private void drink(Vec3 pet) {
            if (drink == null) drink = prop(pet).item(new ItemStack(Items.HONEY_BOTTLE)).size(0.8);
            drink.to(pet.add(0, 0.85, 0)).turn(age * 2, 0, 12);
        }

        private void dropRing() {
            ring.forEach(Prop::discard);
            ring.clear();
        }

        private void dropDrink() {
            if (drink != null) drink.discard();
            drink = null;
        }

        @Override
        protected boolean without(HomePet gone) {
            // Whoever is next to get out keeps its turn.
            for (int i = 0; i < out && i < all.size(); i++) if (all.get(i).pet == gone) {
                out--;
                break;
            }
            all.removeIf(one -> one.pet == gone);
            if (gone == ringed) dropRing();
            if (gone == drinks) dropDrink();
            return !all.isEmpty();
        }

        @Override
        protected void end() {
            all.forEach(one -> PoolSide.dry(meadow, one.pet));
        }
    }
}
