package com.killclaude.subagent;

import com.killclaude.combat.Combat;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.run.save.SavePart;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Sprout (docs/SUBAGENTS.md §2): plants itself at its owner's feet and blooms, heals whoever stands near, and pulls one ghost back up.
 * One ghost for each branch, never in the finale; which branches have had theirs is in the run's save.
 */
final class SproutBloom implements Ability {
    private static final int WAIT = 1200, WIND_UP = 10, TICKS = 160, BLOOMS = 10, EVERY = 20;
    private static final double RANGE = 6, HEALS = 1;

    /** The places of this layer that have had their ghost stood up. */
    private static final Set<String> LIFTED = new HashSet<>();

    private int ticks, lasts;
    private double range;
    private Sheet has = Sheet.NONE;
    private Vec3 spot = Vec3.ZERO;
    private @Nullable PropEntity flower;

    static void init() {
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Began) {
                LIFTED.clear();
                run.keep(new Lifted());
            } else if (event instanceof RunEvent.Over) {
                LIFTED.clear();
            }
        });
    }

    @Override
    public int waitTicks() {
        return WAIT;
    }

    private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double range) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= range).toList();
    }

    private static boolean canLift(ServerPlayer owner) {
        Run run = RunManager.current();
        return run != null && run.canRaise(owner) && !LIFTED.contains(run.placeOf(owner));
    }

    /** A little ahead of its owner, so that the flower isn't round their head; at their feet if there is no floor or room there. */
    private static Vec3 inFront(ServerPlayer owner) {
        Vec3 at = owner.position().add(Vec3.directionFromRotation(0, owner.getYRot()).scale(2.2));
        boolean room = owner.level().noCollision(new net.minecraft.world.phys.AABB(at.x - 0.4, at.y + 0.1, at.z - 0.4, at.x + 0.4, at.y + 1.4, at.z + 0.4))
                && !owner.level().noCollision(new net.minecraft.world.phys.AABB(at.x - 0.3, at.y - 0.4, at.z - 0.3, at.x + 0.3, at.y - 0.05, at.z + 0.3));
        return room ? at : owner.position();
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        this.has = has;
        range = RANGE * has.times(Boost.SIZE);
        lasts = Math.round(TICKS * has.times(Boost.LINGER));
        if (!Ranch.at(owner) && near(owner.serverLevel(), owner.position(), range).stream().noneMatch(p -> p.getHealth() < p.getMaxHealth()) && !canLift(owner)) return false;
        spot = inFront(owner);
        ticks = -WIND_UP;
        pet.play("sprout");
        KitFx.sound(pet, SoundEvents.ROOTED_DIRT_BREAK, 1.0f, 0.8f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        pet.errand(spot.add(0, pet.getBbHeight() / 2, 0));
        if (ticks < 0) {
            ticks++;
            return true;
        }
        if (ticks == 0) flower = PropEntity.spawn(SubagentProps.FLOWER.get(), owner, spot, lasts + 5, Shape.lookOf(pet));
        if (ticks == BLOOMS) lift(owner);
        // What is over at the end of a longer bloom heals its share of a second.
        int since = ticks % EVERY == 0 ? EVERY : ticks == lasts ? ticks % EVERY : 0;
        if (ticks > 0 && since > 0) {
            for (ServerPlayer one : near(level, spot, range)) Combat.api().heal(one, HEALS * has.times(Boost.PUNCH) * since / EVERY, "subagent_sprout");
            KitFx.sound(level, spot, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.8f + 0.1f * (ticks / EVERY));
        }
        if (ticks % 4 == 0) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, spot.x, spot.y + 2.4, spot.z, 2, 1.2, 0.2, 1.2, 0);
            for (int i = 0; i < 8; i++) {
                double a = ticks * 0.05 + i * Math.PI / 4;
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x + Math.cos(a) * range, spot.y + 0.1, spot.z + Math.sin(a) * range, 1, 0, 0, 0, 0);
            }
        }
        if (++ticks <= lasts) return true;
        pet.errand(null);
        flower = null;
        return false;
    }

    private void lift(ServerPlayer owner) {
        Run run = RunManager.current();
        if (run == null || !canLift(owner)) return;
        String place = run.placeOf(owner);
        if (run.raise(owner, spot) == null) return;
        LIFTED.add(place);
        ServerLevel level = owner.serverLevel();
        for (int i = 0; i < 20; i++) level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + i * 0.15, spot.z, 1, 0.1, 0, 0.1, 0);
        KitFx.sound(level, spot, SoundEvents.TOTEM_USE, 0.4f, 1.4f);
    }

    @Override
    public void drop() {
        if (flower != null) flower.discard();
        flower = null;
    }

    private static final class Lifted implements SavePart {
        @Override
        public String id() {
            return "subagent_sprout";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            LIFTED.forEach(place -> list.add(StringTag.valueOf(place)));
            CompoundTag tag = new CompoundTag();
            tag.put("Lifted", list);
            return tag;
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            List<String> all = tag.getList("Lifted", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
            LIFTED.addAll(all);
        }
    }
}
