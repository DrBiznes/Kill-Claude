package com.killclaude.rooms.content.sandbox.built.pyramid;

import com.killclaude.combat.StruckBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.show.Show;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The keys of The Buried Pyramid in a run: which are found, and which lock each is in. The pocket is the whole party's. Server thread only.
 */
public final class Keys extends Show {
    private static final String KEY = "pyramid_keys";
    /** Between two turns of one lock, so that a click and a blow don't undo each other. */
    private static final int REST = 8;

    private final Set<String> turned = new HashSet<>();
    private final Map<String, Integer> restsUntil = new HashMap<>();
    private final AABB house;
    private int great;

    private Keys(LiveSite live, AABB house) {
        super(live);
        this.house = house;
    }

    static void start(LiveSite live, AABB house) {
        Keys keys = new Keys(live, house);
        live.memory().put(KEY, keys);
        for (KeyGate gate : Pyramid.GATES) for (BlockPos face : gate.faces()) keys.reach(face, () -> keys.turn(gate));
        for (BlockPos lock : Pyramid.GREAT) keys.reach(lock, keys::fill);
        for (int i = 0; i < Pyramid.STANDS.size(); i++) {
            int key = i;
            if (keys.found(i)) continue;
            live.show("pyr_key_" + i, new ItemStack(Items.TRIAL_KEY), Vec3.atCenterOf(Pyramid.STANDS.get(i)).add(0, 1.2, 0), 1.1f);
            live.onClick(Pyramid.STANDS.get(i), player -> keys.find(key));
        }
        if (live.facts().has(Pyramid.ID, "great")) live.openDoor(Pyramid.GREAT_GATE);
        live.play(keys);
    }

    public static Keys of(LiveSite live) {
        return (Keys) live.memory().get(KEY);
    }

    private void reach(BlockPos lock, Runnable turn) {
        java.util.function.Consumer<ServerPlayer> action = player -> turn.run();
        site.onClick(lock, action);
        StruckBlocks.put(site.level, site.site.world(lock), action);
    }

    // ---- Asked by the robot and the boss ------------------------------------------------------------------

    /** Keys nobody has put in a lock. */
    public int pocket() {
        int found = 0;
        for (int i = 0; i < Pyramid.STANDS.size(); i++) if (found(i)) found++;
        return found - turned.size() - great;
    }

    public boolean isOpen(String gate) {
        return Pyramid.gate(gate).open(turned.contains(gate));
    }

    private boolean found(int key) {
        return site.facts().has(Pyramid.ID, "key_" + key);
    }

    // ---- What players do ----------------------------------------------------------------------------------

    private void find(int key) {
        if (found(key)) return;
        site.facts().mark(Pyramid.ID, "key_" + key);
        site.hide("pyr_key_" + key);
        BlockPos at = Pyramid.STANDS.get(key);
        site.sound(at, SoundEvents.PLAYER_LEVELUP, 1f, 1.5f);
        particles(ParticleTypes.WAX_ON, Vec3.atCenterOf(at).add(0, 1.2, 0), 16, 0.4, 1);
        tell();
    }

    private boolean rests(String lock) {
        if (t < restsUntil.getOrDefault(lock, 0)) return true;
        restsUntil.put(lock, t + REST);
        return false;
    }

    private void turn(KeyGate gate) {
        if (rests(gate.id())) return;
        BlockPos lock = gate.faces().getFirst();
        if (!turned.contains(gate.id())) {
            if (pocket() <= 0) {
                site.sound(lock, SoundEvents.CHEST_LOCKED, 1f, 1.2f);
                tell();
                return;
            }
            turned.add(gate.id());
        } else turned.remove(gate.id());
        set(gate);
        tell();
    }

    private void set(KeyGate gate) {
        boolean in = turned.contains(gate.id()), open = gate.open(in);
        for (BlockPos face : gate.faces()) site.set(face, in ? Pyramid.FULL : Pyramid.EMPTY);
        site.sound(gate.faces().getFirst(), in ? SoundEvents.VAULT_INSERT_ITEM : SoundEvents.VAULT_EJECT_ITEM, 1.3f, 1f);
        if (Pyramid.TRAPS.contains(gate.id()) && open) {
            // Whoever stands on it sees it coming.
            for (BlockPos cell : site.site.doors.get(gate.id()).cells()) site.set(cell, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            site.after(12, () -> {
                if (isOpen(gate.id())) site.openDoor(gate.id());
            });
        } else if (open) site.openDoor(gate.id());
        else site.shutDoor(gate.id());
    }

    /** The great gate wants all three at once, and gives them back. */
    private void fill() {
        if (site.facts().has(Pyramid.ID, "great") || rests("great")) return;
        BlockPos first = Pyramid.GREAT.getFirst();
        if (pocket() <= 0) {
            // With nothing left to put in, everything comes out again.
            while (great > 0) site.set(Pyramid.GREAT.get(--great), Pyramid.EMPTY);
            site.sound(first, SoundEvents.CHEST_LOCKED, 1f, 0.8f);
            tell();
            return;
        }
        site.set(Pyramid.GREAT.get(great++), Pyramid.FULL);
        site.sound(first, SoundEvents.VAULT_INSERT_ITEM, 1.3f, 0.8f + great * 0.15f);
        if (great == Pyramid.GREAT.size()) {
            great = 0;
            site.facts().mark(Pyramid.ID, "great");
            site.openDoor(Pyramid.GREAT_GATE);
            site.sound(first, SoundEvents.VAULT_OPEN_SHUTTER, 2f, 0.7f);
        }
        tell();
    }

    /** All keys come out, and everybody goes back to the way in of the rooms. */
    void reset() {
        for (String id : Set.copyOf(turned)) {
            turned.remove(id);
            set(Pyramid.gate(id));
        }
        while (great > 0) site.set(Pyramid.GREAT.get(--great), Pyramid.EMPTY);
        for (ServerPlayer player : site.playersHere()) if (in(player, Pyramid.PUZZLE)) site.run.teleport(player, site.site.world(Pyramid.PUZZLE_IN), -90);
        tell();
    }

    private boolean in(ServerPlayer player, AABB box) {
        return box.contains(player.position().subtract(Vec3.atLowerCornerOf(site.site.origin)));
    }

    private void tell() {
        Component text = Component.translatable("killclaude.pyramid.keys", pocket());
        for (ServerPlayer player : site.playersHere()) if (in(player, house)) player.displayClientMessage(text, true);
    }

    @Override
    protected boolean play() {
        if (t % 5 == 0) {
            for (int i = 0; i < Pyramid.STANDS.size(); i++) {
                if (found(i)) continue;
                Vec3 at = Vec3.atCenterOf(Pyramid.STANDS.get(i));
                AABB near = new AABB(at, at).inflate(1.7, 2, 1.7);
                if (site.playersHere().stream().anyMatch(p -> !p.isSpectator() && in(p, near))) find(i);
            }
        }
        if (t % 40 == 0 && found(0)) tell();
        return false;
    }

    @Override
    public void end() {
        super.end();
        for (KeyGate gate : Pyramid.GATES) for (BlockPos face : gate.faces()) StruckBlocks.remove(site.level, site.site.world(face));
        for (BlockPos lock : Pyramid.GREAT) StruckBlocks.remove(site.level, site.site.world(lock));
    }
}
