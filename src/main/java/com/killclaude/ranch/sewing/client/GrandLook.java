package com.killclaude.ranch.sewing.client;

import com.killclaude.subagent.CanEntity;
import com.killclaude.subagent.Dressed;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.PropEntity;
import com.killclaude.subagent.RocketEntity;
import com.killclaude.subagent.StormCloudEntity;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentProps;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * What a whole Grand outfit does to its wearer's ability (docs/RANCH.md §5): the same ability in the look of the outfit's world, for the eye
 * and nothing else. It is one layer for all ten: it watches everybody's Subagents and what they turn into, on this client alone, and adds a
 * trail, a burst where a thing appears and goes, a ring for whoever stays itself, and a tint. No ability knows of it.
 *
 * <p>Nothing here may be taken for an enemy's warning (docs/SUBAGENTS.md §2b) or cover one: no orange, ground-wave blue, parry purple or white
 * outline on a floor, everything small, in the air round the thing itself, and only so much of it.
 */
public final class GrandLook {
    private GrandLook() {}

    /** How far off it is still drawn, and the most new particles in one tick, whoever is there. */
    private static final double FAR = 48;
    private static final int MOST = 36;

    /** @param drift two that hang and fall, glint: the rare bright one, tint: what a shape's own colours are multiplied by */
    private record Theme(List<ParticleOptions> drift, ParticleOptions glint, int tint, SoundEvent sound, float pitch) {}

    private static final Map<GearSet, Theme> THEMES = new HashMap<>();

    /** Made when first needed: some of it asks the registries. */
    private static Theme theme(GearSet set) {
        return THEMES.computeIfAbsent(set, key -> switch (key) {
            case GARDENER -> new Theme(List.of(ParticleTypes.CHERRY_LEAVES, dust(0x8FBF6A, 0.9f)), dust(0xF7C6D9, 1), 0xE4F7DA, SoundEvents.CHERRY_LEAVES_PLACE, 1.2f);
            case SANDCASTLE -> new Theme(List.of(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), dust(0xEADCAE, 1)), dust(0xFFF1E0, 0.9f), 0xFFF3D2, SoundEvents.SAND_PLACE, 1.3f);
            case DEPUTY -> new Theme(List.of(dust(0xB79B72, 1), dust(0xE3CE86, 0.8f)), new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHEAT)), 0xF0DDBB, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8f);
            case SNOWBOUND -> new Theme(List.of(ParticleTypes.SNOWFLAKE, dust(0xF2F6F7, 0.8f)), new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL)), 0xEAF6FA, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f);
            case SCRIBE -> new Theme(List.of(dust(0x211D24, 1.1f), dust(0xEFE3C4, 0.8f)), ParticleTypes.ENCHANT, 0xD8CFC4, SoundEvents.BOOK_PAGE_TURN, 1.1f);
        });
    }

    private static ParticleOptions dust(int colour, float size) {
        return new DustParticleOptions(new Vector3f(FastColor.ARGB32.red(colour) / 255f, FastColor.ARGB32.green(colour) / 255f, FastColor.ARGB32.blue(colour) / 255f), size);
    }

    /** One thing in sight that wears a whole Grand outfit. */
    private static final class Seen {
        GearSet set;
        Vec3 at;
        int ticks, last;
        boolean struck;
    }

    private static final Map<Integer, Seen> SEEN = new HashMap<>();
    private static @Nullable ClientLevel in;
    private static int now, left;

    /** For the robot: how many are drawn right now. */
    public static int count() {
        return SEEN.size();
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft game = Minecraft.getInstance();
            if (game.level != in) {
                SEEN.clear();
                in = game.level;
            }
            if (in != null && game.player != null && !game.isPaused()) tick(in, game.gameRenderer.getMainCamera().getPosition());
        });
    }

    /** The colour a shape is drawn in, as red, green and blue: white unless its pet wears a whole Grand outfit. */
    public static int tint(Dressed who) {
        GearSet set = Outfit.grand(who);
        return set == null ? 0xFFFFFF : theme(set).tint();
    }

    private static void tick(ClientLevel level, Vec3 eye) {
        now++;
        left = MOST;
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof Dressed who) || entity.distanceToSqr(eye) > FAR * FAR) continue;
            // One that is only along, or sits at the ranch, glows by its clothes and is left alone. So is one that hides while its shape is there.
            if (entity instanceof SubagentEntity pet && !(pet instanceof ForkEntity) && (!pet.busy() || pet.isInvisible())) continue;
            GearSet set = Outfit.grand(who);
            if (set == null) continue;
            Seen seen = SEEN.computeIfAbsent(entity.getId(), id -> new Seen());
            Vec3 at = middle(entity);
            boolean first = seen.at == null;
            if (first) {
                burst(level, set, at, 8, 0.10);
                sound(level, set, at, entity instanceof RocketEntity ? 0.12f : 0.4f);
            }
            draw(level, theme(set), entity, first ? at : seen.at, at, seen);
            seen.set = set;
            seen.at = at;
            seen.last = now;
            seen.ticks++;
        }
        for (Iterator<Seen> all = SEEN.values().iterator(); all.hasNext(); ) {
            Seen seen = all.next();
            if (seen.last == now) continue;
            burst(level, seen.set, seen.at, 12, 0.14);
            all.remove();
        }
    }

    /** Where it is drawn: a shield and a fireball stay with their owner. */
    private static Vec3 middle(Entity entity) {
        if (entity instanceof PropEntity prop) {
            Entity owner = prop.level().getEntity(prop.ownerId());
            if (owner != null && prop.getType() == SubagentProps.SHIELD.get()) return owner.getEyePosition().add(owner.getLookAngle().scale(1.3)).add(0, -0.2, 0);
            if (owner != null && prop.getType() == SubagentProps.FIREBALL.get()) return owner.position().add(0, 0.8, 0);
            if (prop.getType() == SubagentProps.VENDING.get()) return prop.position();
            if (prop.getType() == SubagentProps.FLOWER.get()) return prop.position().add(0, 1.3, 0);
        }
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static void draw(ClientLevel level, Theme theme, Entity entity, Vec3 from, Vec3 at, Seen seen) {
        RandomSource random = level.random;
        double moved = from.distanceTo(at), wide = Math.max(0.3, entity.getBbWidth() * 0.6);
        // A trail where it went, a point for each half block.
        if (moved > 0.15 && moved < 8) {
            int points = Math.min(4, 1 + (int) (moved * 2));
            for (int i = 0; i < points; i++) add(level, drift(theme, random), from.lerp(at, (i + random.nextDouble()) / points).offsetRandom(random, 0.35f), Vec3.ZERO);
        }
        int every = entity instanceof CanEntity ? 12 : entity instanceof RocketEntity || entity instanceof ForkEntity ? 5 : 2;
        // Round it, wider than it is, so that the thing itself stays in sight.
        if (seen.ticks % every == 0) {
            double turn = random.nextDouble() * Math.PI * 2;
            add(level, drift(theme, random), at.add(Math.cos(turn) * wide * 1.3, (random.nextDouble() - 0.2) * entity.getBbHeight(), Math.sin(turn) * wide * 1.3), new Vec3(0, 0.01, 0));
        }
        if (seen.ticks % (every * 5) == 0) add(level, theme.glint(), at.offsetRandom(random, (float) wide * 2), new Vec3(0, 0.03, 0));
        // The flower's petals come down over everybody it heals.
        if (entity.getType() == SubagentProps.FLOWER.get()) for (int i = 0; i < 2; i++) add(level, drift(theme, random), at.add((random.nextDouble() - 0.5) * 8, 1 + random.nextDouble(), (random.nextDouble() - 0.5) * 8), Vec3.ZERO);
        // The bolt has fallen: it comes down out of the cloud with it.
        if (entity instanceof StormCloudEntity cloud && cloud.struck() != 0 && !seen.struck) {
            seen.struck = true;
            for (int i = 0; i < 16; i++) add(level, drift(theme, random), at.offsetRandom(random, 1.6f), new Vec3(0, -0.25, 0));
        }
        // The one that stays itself: a ring goes out from it, at its own height and not on the floor.
        if (entity instanceof SubagentEntity pet && pet.kind() == SubagentKind.SEARCH && seen.ticks >= 10 && seen.ticks < 22) {
            double out = (seen.ticks - 9) * 0.6;
            for (int i = 0; i < 8; i++) {
                double turn = Math.PI * 2 * (i + seen.ticks * 0.37) / 8;
                add(level, drift(theme, random), at.add(Math.cos(turn) * out, 0, Math.sin(turn) * out), new Vec3(Math.cos(turn) * 0.05, 0, Math.sin(turn) * 0.05));
            }
        }
    }

    private static ParticleOptions drift(Theme theme, RandomSource random) {
        return theme.drift().get(random.nextInt(theme.drift().size()));
    }

    private static void burst(ClientLevel level, GearSet set, Vec3 at, int count, double fast) {
        Theme theme = theme(set);
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6 + 0.5, random.nextGaussian()).normalize();
            add(level, i % 4 == 0 ? theme.glint() : drift(theme, random), at.add(way.scale(0.4)), way.scale(fast));
        }
    }

    private static void sound(ClientLevel level, GearSet set, Vec3 at, float volume) {
        Theme theme = theme(set);
        level.playLocalSound(at.x, at.y, at.z, theme.sound(), SoundSource.NEUTRAL, volume, theme.pitch() + level.random.nextFloat() * 0.2f, false);
    }

    private static void add(ClientLevel level, ParticleOptions what, Vec3 at, Vec3 way) {
        if (left-- > 0) level.addParticle(what, at.x, at.y, at.z, way.x, way.y, way.z);
    }
}
