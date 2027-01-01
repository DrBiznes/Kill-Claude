package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A player has come home, and those of theirs that have time run up to them. */
record Greet(ServerPlayer player) implements Idea {
    @Override
    public String id() {
        return "greet";
    }

    @Override
    public int rest() {
        return 0;
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        return new Running(meadow, player, free);
    }

    private static final class Running extends Activity {
        private final ServerPlayer player;
        private boolean told;

        Running(Meadow meadow, ServerPlayer player, List<HomePet> with) {
            super(meadow);
            this.player = player;
            with.forEach(this::join);
        }

        @Override
        protected boolean tick() {
            if (age > 200 || player.isRemoved() || player.level() != meadow.level || !player.position().closerThan(meadow.world(HubRanch.MIDDLE), HubRanch.REACH)) return false;
            // Where the player is, or as near as one gets if that is at the fence or in the gate.
            Vec3 middle = meadow.world(HubRanch.MIDDLE), out = player.position().subtract(middle).multiply(1, 0, 1);
            double most = HubRanch.RUN - 0.3;
            Vec3 to = out.length() < most ? new Vec3(player.getX(), middle.y, player.getZ()) : middle.add(out.normalize().scale(most));
            for (HomePet pet : cast) {
                double far = pet.distanceTo(player);
                if (far > 2.6 && pet.from(to) > 0.6 && meadow.free(to)) {
                    pet.go(to, HomePet.RUN);
                    continue;
                }
                pet.stop();
                pet.turn(player.position(), 20);
                if (far < 5 && !told && meadow.speak(pet, "report")) {
                    told = true;
                    pet.showOff();
                } else if (pet.onGround() && random.nextInt(30) == 0) pet.hop(0.3);
            }
            return true;
        }

        @Override
        protected boolean without(HomePet gone) {
            return true;
        }
    }
}
