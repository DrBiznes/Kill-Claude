package com.killclaude.ranch.life;

import com.killclaude.subagent.Ranch;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What a click on a pet at home does, and who may (docs/RANCH.md §7). All of it is decided here, on the server. */
public final class Hands {
    private Hands() {}

    /** For robots: how often one was petted. */
    public static volatile int petted;

    static void clicked(HomePet pet, ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        boolean mine = pet.of(player);
        // A bundle is its owner's to open, and a pat has to wait until then.
        if (pet.wrapped()) {
            if (mine) {
                if (!player.isShiftKeyDown()) Ranch.clicked(player, pet.one().key(), pet.position());
            } else pet.say("life.not_yours");
        } else if (mine && !player.isShiftKeyDown()) Ranch.clicked(player, pet.one().key(), pet.position());
        else pat(pet, player);
    }

    /** Somebody is nice to it, anybody. It does nothing else. */
    static void pat(HomePet pet, ServerPlayer by) {
        petted++;
        if (pet.doing == null && !pet.nap) {
            pet.stop();
            pet.rest = 40;
            pet.turn(by.position(), 180);
            pet.hop(0.3);
        }
        pet.hearts();
        String trick = pet.one().trick();
        // Its trick now and then, if it knows one.
        if (!pet.lies) pet.act(trick != null && pet.getRandom().nextInt(3) == 0 ? trick : "wave");
        pet.say(Component.translatable("killclaude.ranch.petted." + (1 + pet.getRandom().nextInt(6))));
    }
}
