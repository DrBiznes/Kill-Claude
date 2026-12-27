package com.killclaude.rooms.content.onboarding;

import com.killclaude.items.Tokens;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.Garden;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/**
 * Traces of whoever lived here (docs/STORY.md §5d, docs/layers/onboarding/SITES.md §4): a lunch table for one, a fishing spot
 * over the clouds, the source, the first house Claude ever built, and five smiles that you find by looking at them.
 */
public final class Traces {
    private Traces() {}

    /** Tokens for everyone: for one smile, for the fifth on top of that, and for the best catch. */
    static final int SMILE_PAY = 2, ALL_SMILES_PAY = 20, CATCH_PAY = 5;
    private static final int CATCHES = 7;

    /**
     * @param at    the middle of it
     * @param size  from there to its edge
     * @param range from how far away it still counts as seen
     */
    public record Smile(String id, Vec3 at, double size, double range) {}

    /** What the level was built with, for the hunt. The build is the same every time. */
    private static final int HUT_X = 74, HUT_Z = 108;

    static void build(Site site, Sculpt s) {
        lunch(site, s);
        fishing(site, s);
        source(s);
        firstHouse(s);
        List<Smile> smiles = smiles(s);
        Consumer<LiveSite> before = site.onSetup;
        site.onSetup = live -> {
            if (before != null) before.accept(live);
            watch(live, smiles, new HashSet<>(), new HashSet<>());
        };
    }

    // ---- Places --------------------------------------------------------------------------------

    /** One chair, and a sandwich cut in two. */
    private static void lunch(Site site, Sculpt s) {
        Plot p = Terraces.plot("lookout");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 3.3, p.y(), p.y()), Garden.PATH);
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) s.set(x + dx, f, z + dz, Sculpt.slab(Blocks.BIRCH_SLAB, true));
        s.set(x - 1, f, z, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.WEST, false));
        BlockPos box = new BlockPos(x, f + 1, z);
        s.set(x, f + 1, z, Sculpt.facing(Blocks.BEEHIVE, Direction.WEST));
        s.set(x + 1, f + 1, z + 1, Blocks.POTTED_OXEYE_DAISY);
        s.set(x + 1, f + 1, z, Blocks.FLOWER_POT);
        s.set(x + 3, f, z + 3, Blocks.LANTERN);
        site.interacts.add(new Site.Interact("lunch", box, (live, player) -> {
            boolean first = found(live, "lunch").add(player.getUUID());
            if (first) {
                player.heal(8);
                live.sound(box, SoundEvents.GENERIC_EAT, 1, 1);
            }
            player.displayClientMessage(Component.translatable(first ? "killclaude.trace.lunch" : "killclaude.trace.lunch.empty"), true);
        }));
        Cottage.lawn(s, x, z, p.radius(), p.y(), Blocks.PINK_TULIP);
    }

    /** A line that goes down into the clouds. */
    private static void fishing(Site site, Sculpt s) {
        Plot p = Terraces.plot("fishing_spot");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        s.set(x + 1, f, z, Sculpt.stairs(Blocks.BIRCH_STAIRS, Direction.EAST, false));
        // The rod: out from the feet, over the edge, and far down.
        int edge = x;
        while (edge > x - 16 && s.top(edge, z, f + 1, f - 4) != Integer.MIN_VALUE) edge--;
        s.set(x - 1, f, z, Cottage.TRIM);
        for (int i = x - 2; i >= edge - 2; i--) for (int y = f + Math.min(2, (x - i - 1) / 3); y <= f + Math.min(2, (x - i) / 3); y++) s.set(i, y, z, Blocks.BIRCH_FENCE);
        int tip = f + Math.min(2, (x - edge + 2) / 3);
        for (int y = tip - 1; y > 26; y--) if (s.v.isAir(edge - 2, y, z)) s.set(edge - 2, y, z, Blocks.CHAIN);
        BlockPos bucket = new BlockPos(x, f, z + 2);
        s.set(x, f, z + 2, Blocks.CAULDRON);
        s.sign(x + 1, f, z - 2, Direction.EAST, "killclaude.sign.fishing", 3);
        site.interacts.add(new Site.Interact("fishing", bucket, (live, player) -> {
            int now = live.run.ticks();
            Object last = live.memory().get("fishing_at");
            if (last != null && now - (int) last < 40) {
                player.displayClientMessage(Component.translatable("killclaude.trace.fishing.wait"), true);
                return;
            }
            int n = (int) live.memory().getOrDefault("fishing", 0);
            live.memory().put("fishing_at", now);
            live.memory().put("fishing", n + 1);
            live.sound(bucket, SoundEvents.FISHING_BOBBER_RETRIEVE, 1, 0.9f);
            player.displayClientMessage(Component.translatable("killclaude.trace.fishing." + (n % CATCHES + 1)), true);
            if (n == CATCHES - 1) live.run.party().forEach(each -> Tokens.add(each, CATCH_PAY));
        }));
    }

    /** All the water here comes from one place, and anybody may look at it. */
    private static void source(Sculpt s) {
        Plot p = Terraces.plot("spring");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        double[][] stones = {{-4, -2, 3.2}, {-2.5, -4, 4}, {0.5, -4.6, 5}, {3.3, -3.4, 3.4}};
        for (double[] at : stones) s.fill(Sdf.capsule(new Vec3(x + at[0], f - 1, z + at[1]), new Vec3(x + at[0] * 0.92, f + at[2] - 1, z + at[1] * 0.92), 0.95), Mix.patches(Blocks.CALCITE, 3, Blocks.MOSS_BLOCK, 1));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.5, p.y() - 1, p.y()), Mix.of(Blocks.CUT_SANDSTONE));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, p.y(), p.y()), Mix.of(Blocks.WATER));
        s.sign(x + 3, f, z + 3, Direction.SOUTH, "killclaude.sign.source", 2);
        s.set(x - 3, f, z + 3, Blocks.LANTERN);
        Cottage.lawn(s, x, z, p.radius(), p.y(), Blocks.LILY_OF_THE_VALLEY);
    }

    /**
     * The first thing Claude ever built (STORY §1a), signed Opus 3. Dirt, oak and a torch, and nothing else: it is bad, and it is
     * honest. The door is on the roof.
     */
    private static void firstHouse(Sculpt s) {
        int x = HUT_X, z = HUT_Z, low = Integer.MAX_VALUE, g = Integer.MIN_VALUE;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int y = s.top(x + dx, z + dz, 52, 20);
            g = Math.max(g, y);
            low = Math.min(low, y);
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            for (int y = Math.max(low, g - 6); y <= g + 4; y++) s.set(x + dx, y, z + dz, y == g ? Blocks.OAK_PLANKS.defaultBlockState() : wall || y < g || y == g + 4 ? Blocks.DIRT.defaultBlockState() : Sculpt.AIR);
        }
        int f = g + 1;
        // One corner was never finished, one block is off, and nobody can say it isn't a house.
        s.set(x - 2, f + 3, z - 2, Sculpt.AIR);
        s.set(x + 3, f, z + 1, Blocks.DIRT);
        for (int y = f; y <= f + 3; y++) s.set(x, y, z - 1, Sculpt.facing(Blocks.LADDER, Direction.SOUTH));
        s.set(x, f + 3, z, Sculpt.AIR);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            s.set(x, f + 4 + (half == DoubleBlockHalf.UPPER ? 1 : 0), z + 1, Sculpt.facing(Blocks.OAK_DOOR, Direction.SOUTH).setValue(DoorBlock.HALF, half));
        }
        s.set(x + 1, f, z + 1, Blocks.CRAFTING_TABLE);
        s.set(x + 1, f + 1, z + 1, Blocks.TORCH);
        // Steps up, because by then he had noticed.
        for (int i = 0; i < 2; i++) s.box(x - 3 - i, f, z + 2, x - 3 - i, f + 1 - i * 2 + (i == 1 ? 1 : 0), z + 2, Blocks.DIRT);
        s.set(x - 3, f + 2, z + 1, Blocks.DIRT);
        s.box(x - 3, f, z + 1, x - 3, f + 1, z + 1, Blocks.DIRT);
        oakSign(s, x - 1, f, z + 3, Direction.SOUTH, "killclaude.sign.first_house");
        oakSign(s, x - 1, f, z + 1, Direction.EAST, "killclaude.sign.first_poem");
    }

    private static void oakSign(Sculpt s, int x, int y, int z, Direction faces, String key) {
        s.sign(x, y, z, faces, key, 4);
        CompoundTag text = s.v.blockEntities().get(BlockPos.asLong(x, y, z));
        s.set(x, y, z, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, s.v.at(x, y, z).getValue(StandingSignBlock.ROTATION)));
        s.v.blockEntity(x, y, z, text);
    }

    // ---- The five smiles -----------------------------------------------------------------------

    /** Two dots and a line, in -1 to 1 both ways. */
    static boolean grin(double u, double v) {
        double au = Math.abs(u);
        if (Math.hypot((au - 0.42) / 0.15, (v - 0.36) / 0.24) < 1) return true;
        return au < 0.78 && Math.abs(v + 0.52 - 0.42 * Math.pow(au / 0.78, 2.4)) < 0.13;
    }

    private static List<Smile> smiles(Sculpt s) {
        List<Smile> out = new ArrayList<>();
        // In the cliff beside the fall, for whoever stands on the island and looks past the tower.
        out.add(onRock(s, "cliff", new Vec3(0, 58.6, 6), new Vec3(66, 74, -72), 7, 150));
        // On one of the peaks nobody can get to, for whoever sits down at the lunch table.
        out.add(onRock(s, "peak", new Vec3(-52, 40.2, 124), new Vec3(-190, 45, 96), 9, 190));
        // A flower bed on the shore that only makes sense from the tower's balcony.
        out.add(flat(s, "flowers", 20, 51, 60, 5, -1, Blocks.ROOTED_DIRT, true, 150));
        // On the bottom of the spring's pool.
        out.add(flat(s, "pool", 31, -113, 95, 4, -1, Blocks.OCHRE_FROGLIGHT, false, 24));
        // In the tiles at the top of the west chairlift.
        out.add(flat(s, "tiles", -62, -84, 100, 3, 1, Blocks.MUD_BRICKS, false, 14));
        return out;
    }

    /** Paints what a player at {@code eye} sees round {@code at}: drawn straight for that place, and stretched from any other. */
    private static Smile onRock(Sculpt s, String id, Vec3 eye, Vec3 at, double size, double range) {
        Vec3 ahead = at.subtract(eye).normalize(), right = ahead.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(ahead);
        Set<BlockPos> hit = new HashSet<>();
        Vec3 middle = Vec3.ZERO;
        double far = at.distanceTo(eye);
        for (double u = -1; u <= 1; u += 0.4 / size) {
            for (double v = -1; v <= 1; v += 0.4 / size) {
                if (!grin(u, v)) continue;
                Vec3 dir = at.add(right.scale(u * size)).add(up.scale(v * size)).subtract(eye).normalize();
                for (double t = far * 0.5; t < far + 60; t += 0.2) {
                    BlockPos p = BlockPos.containing(eye.add(dir.scale(t)));
                    if (s.v.isOpen(p.getX(), p.getY(), p.getZ()) || s.v.at(p.getX(), p.getY(), p.getZ()).is(net.minecraft.tags.BlockTags.LEAVES)) continue;
                    if (hit.add(p)) middle = middle.add(Vec3.atCenterOf(p));
                    break;
                }
            }
        }
        for (BlockPos p : hit) s.set(p.getX(), p.getY(), p.getZ(), Blocks.BROWN_TERRACOTTA);
        return new Smile(id, middle.scale(1.0 / hit.size()), size, range);
    }

    /** On the ground, the right way up for somebody who looks {@code towards} z. */
    private static Smile flat(Sculpt s, String id, int x, int z, int from, int size, int towards, Block line, boolean petals, double range) {
        int height = s.top(x, z, from, from - 25);
        for (int dx = -size; dx <= size; dx++) {
            for (int dz = -size; dz <= size; dz++) {
                if (Math.hypot(dx, dz) > size + 0.3) continue;
                int y = s.top(x + dx, z + dz, from, from - 25);
                if (y == Integer.MIN_VALUE) continue;
                double scale = size + 0.2;
                boolean mark = grin(dx / scale, -towards * dz / scale);
                if (petals) {
                    s.set(x + dx, y, z + dz, mark ? line : Blocks.MOSS_BLOCK);
                    s.set(x + dx, y + 1, z + dz, mark ? Sculpt.AIR : Blocks.PINK_PETALS.defaultBlockState().setValue(net.minecraft.world.level.block.PinkPetalsBlock.AMOUNT, 4));
                } else if (mark) {
                    s.set(x + dx, y, z + dz, line);
                }
            }
        }
        return new Smile(id, new Vec3(x + 0.5, height + 1, z + 0.5), size, range);
    }

    /** Whether somebody whose eyes are at {@code eye} and who looks along {@code look} is looking at it, with nothing in between. Level coordinates. */
    public static boolean sees(Site site, Smile smile, Vec3 eye, Vec3 look) {
        Vec3 to = smile.at().subtract(eye);
        double far = to.length();
        if (far > smile.range() || far < 0.5) return false;
        double off = Math.acos(Math.max(-1, Math.min(1, to.dot(look) / far / look.length())));
        if (off > Math.max(Math.toRadians(3), Math.atan(smile.size() * 0.8 / far))) return false;
        Vec3 step = to.scale(0.5 / far);
        for (double t = 0; t < far - smile.size() * 0.6 - 1; t += 0.5) {
            eye = eye.add(step);
            BlockPos p = BlockPos.containing(eye);
            if (!site.volume.isOpen(p.getX(), p.getY(), p.getZ())) return false;
        }
        return true;
    }

    /** Twice a second: a smile counts once somebody has looked at it for that long. */
    private static void watch(LiveSite live, List<Smile> smiles, Set<String> found, Set<String> glimpsed) {
        Set<String> now = new HashSet<>();
        for (ServerPlayer player : live.playersHere()) {
            if (player.isSpectator()) continue;
            Vec3 eye = player.getEyePosition().subtract(Vec3.atLowerCornerOf(live.site.origin)), look = player.getLookAngle();
            for (Smile smile : smiles) {
                if (found.contains(smile.id()) || !sees(live.site, smile, eye, look)) continue;
                String who = smile.id() + player.getUUID();
                now.add(who);
                if (glimpsed.contains(who)) smiledBack(live, player, smile, smiles.size(), found);
            }
        }
        if (found.size() < smiles.size()) live.after(10, () -> watch(live, smiles, found, now));
    }

    private static void smiledBack(LiveSite live, ServerPlayer player, Smile smile, int all, Set<String> found) {
        found.add(smile.id());
        boolean last = found.size() == all;
        live.run.say(Component.translatable(last ? "killclaude.trace.smile.last" : "killclaude.trace.smile", player.getDisplayName(), found.size(), all));
        live.run.party().forEach(each -> Tokens.add(each, SMILE_PAY + (last ? ALL_SMILES_PAY : 0)));
        live.level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.9f + found.size() * 0.15f);
    }

    @SuppressWarnings("unchecked")
    private static Set<UUID> found(LiveSite live, String what) {
        return (Set<UUID>) live.memory().computeIfAbsent(what, k -> new HashSet<UUID>());
    }
}
