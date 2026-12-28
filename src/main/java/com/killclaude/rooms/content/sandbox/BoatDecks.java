package com.killclaude.rooms.content.sandbox;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.deck.TippingDeck;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What happens on The Toy Boat's four decks in a run: who goes overboard, the rooms with the trunks, and a deck that calms down once it is won. */
public final class BoatDecks {
    private final LiveSite live;
    private final AABB around;

    private BoatDecks(LiveSite live, AABB around) {
        this.live = live;
        this.around = around;
    }

    /** After the decks themselves. */
    static void add(Site site, AABB around) {
        site.onSetup.add(live -> {
            BoatDecks boat = new BoatDecks(live, around);
            live.memory().put("toy_boat", boat);
            if (live.isCleared(ToyBoat.DECK)) boat.won();
            boat.again();
        });
    }

    public static BoatDecks of(LiveSite live) {
        return (BoatDecks) live.memory().get("toy_boat");
    }

    private void again() {
        live.after(1, () -> {
            tick();
            again();
        });
    }

    private void tick() {
        List<ServerPlayer> here = live.playersHere().stream().filter(p -> !p.isSpectator() && live.site.world(around).contains(p.position())).toList();
        if (here.isEmpty()) return;
        for (ServerPlayer player : here) safe(player);
        overboard();
        for (String deck : new String[] {ToyBoat.STEERAGE, ToyBoat.TRUNK}) BoatTrunks.of(live, deck).tick();
    }

    /** A deck is no ground the level would put anybody back on: here it is, on the line it turns about. */
    private void safe(ServerPlayer player) {
        if (!player.onGround()) return;
        for (String id : new String[] {ToyBoat.STEERAGE, ToyBoat.CARGO, ToyBoat.TRUNK, ToyBoat.MAIN}) {
            TippingDeck deck = TippingDeck.of(live, id);
            if (!deck.there() || !deck.holds(player.position())) continue;
            Vec3 at = deck.place(player.position());
            double x = at.x;
            // Not into the mast.
            if (id.equals(ToyBoat.MAIN) && Math.abs(x - 82.5) < 1.5) x = x < 82.5 ? 81 : 84;
            live.safeAt(player, live.site.world(new Vec3(x, Math.round(at.y) + 0.3, Sandbox.plot("wide_spot").z() + 0.5)));
        }
    }

    /** Enemies that went over the side are gone. Whoever sent them there gets nothing taken away: it counts as beaten. */
    private void overboard() {
        for (Mob mob : live.level.getEntitiesOfClass(Mob.class, live.site.world(around), m -> m.isAlive() && m instanceof KcEnemy && !(m instanceof BossEntity) && !m.isNoGravity())) {
            Vec3 at = mob.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            if (live.site.pits.stream().noneMatch(pit -> pit.contains(at.add(0, 0.1, 0)))) continue;
            live.level.sendParticles(ParticleTypes.SPLASH, mob.getX(), mob.getY() + 0.5, mob.getZ(), 40, 0.5, 0.2, 0.5, 0.2);
            live.level.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_SPLASH, mob.getSoundSource(), 0.8f, 1.2f);
            mob.kill();
        }
    }

    /** The main deck lies still for whoever walks to the wool. */
    void won() {
        TippingDeck main = TippingDeck.of(live, ToyBoat.MAIN);
        main.swell(null);
        main.still(true);
    }
}
