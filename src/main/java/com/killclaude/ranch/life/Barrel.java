package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The barrel that rolls to and fro while one of them runs on top of it. */
public final class Barrel {
    public static final double SIZE = 0.5;
    private static final double SPEED = 0.05;
    static final String PLACE = "barrel";

    private final Meadow meadow;
    private @Nullable Toy toy;
    private double along;
    private int way = 1;

    Barrel(Meadow meadow) {
        this.meadow = meadow;
    }

    static List<AABB> room() {
        // With the bales at both ends.
        return List.of(new AABB(HubRanch.BARREL.x - 0.6, HubRanch.BARREL.y, HubRanch.BARREL.z - HubRanch.BARREL_HALF - 2.1, HubRanch.BARREL.x + 0.6, HubRanch.BARREL.y + 1, HubRanch.BARREL.z + HubRanch.BARREL_HALF + 2.1));
    }

    private Vec3 beside() {
        return meadow.world(HubRanch.BARREL).add(1.1, 0, along);
    }

    void tick() {
        if (toy == null || toy.isRemoved()) toy = Toy.make(meadow.level, Toy.Kind.BARREL, meadow.world(HubRanch.BARREL));
        if (!toy.isVehicle()) return;
        along += way * SPEED;
        if (Math.abs(along) >= HubRanch.BARREL_HALF) way = along > 0 ? -1 : 1;
        toy.turn(along);
    }

    void remove() {
        if (toy != null) toy.discard();
        toy = null;
    }

    static final class Play implements Idea {
        @Override
        public String id() {
            return "barrel";
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            if (free.isEmpty() || !meadow.open(PLACE)) return null;
            return new Running(meadow, free.getFirst());
        }
    }

    private static final class Running extends Activity {
        private final HomePet pet;
        private int on;

        Running(Meadow meadow, HomePet pet) {
            super(meadow);
            hold(PLACE);
            join(pet);
            this.pet = pet;
        }

        @Override
        protected boolean tick() {
            Barrel barrel = meadow.barrel;
            if (barrel.toy == null) return false;
            if (!pet.isPassenger()) {
                if (on > 0 || !pet.gone(barrel.beside(), HomePet.RUN)) return on == 0;
                pet.sit(barrel.toy, 0);
                pet.loop("move");
            }
            // Running on top it looks where it came from.
            pet.facing(barrel.way > 0 ? 180 : 0);
            return ++on < 600;
        }
    }
}
